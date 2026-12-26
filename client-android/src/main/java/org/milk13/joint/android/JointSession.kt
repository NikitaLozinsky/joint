package org.milk13.joint.android

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.milk13.joint.client.core.ApiException
import org.milk13.joint.client.core.AuthClient
import org.milk13.joint.client.core.Disconnect
import org.milk13.joint.client.core.JointApi
import org.milk13.joint.client.core.Messenger
import org.milk13.joint.client.core.ServerAddress
import org.milk13.joint.client.core.transport.Transport
import org.milk13.joint.client.okhttp.OkHttpTransport
import org.milk13.joint.client.texts.Messages
import org.milk13.joint.protocol.ChatKinds
import org.milk13.joint.protocol.ProtocolConstants
import org.milk13.joint.protocol.api.ServerInfo
import java.io.IOException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

enum class Screen {
    SERVER,
    AUTH,
    CHAT,
}

data class JointUiState(
    val screen: Screen = Screen.SERVER,
    val languageChoice: String = Messages.SYSTEM,
    val messages: Messages = Messages.forChoice(Messages.SYSTEM),
    val addressInput: String = "",
    val serverAddress: ServerAddress? = null,
    val serverInfo: ServerInfo? = null,
    val serverBusy: Boolean = false,
    val serverError: String? = null,
    val username: String = "",
    val authBusy: Boolean = false,
    val authError: String? = null,
    val connectionState: Messenger.State = Messenger.State.OFFLINE,
    val disconnect: Disconnect? = null,
    val nextRetryAtMillis: Long = 0L,
    val role: String? = null,
    val generalChatId: Long? = null,
    val conversation: Messenger.Conversation = Messenger.Conversation(emptyList(), false, false),
    val problemBanner: String? = null,
)

/**
 * Application-scoped session state (D13 / A7 / A8). Survives Activity rotation and keeps the auth
 * token in process memory only. Network calls run on [ioExecutor]; per-session [Messenger.Listener]
 * instances guard against stale callbacks from replaced/closed sessions, and [stateLock]
 * synchronizes cross-thread session transitions with [MutableStateFlow] updates.
 */
class JointSession internal constructor(
    initialLanguage: String,
    private val transport: Transport = OkHttpTransport(),
    private val saveLanguage: (String) -> Unit,
) {

    constructor(context: Context) : this(
        initialLanguage = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, Messages.SYSTEM) ?: Messages.SYSTEM,
        saveLanguage = { choice ->
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LANGUAGE, choice)
                .apply()
        },
    )

    private val stateLock = Any()
    private val ioExecutor: ExecutorService = Executors.newSingleThreadExecutor { task ->
        Thread(task, "joint-android-io").apply { isDaemon = true }
    }

    @Volatile
    private var messenger: Messenger? = null

    @Volatile
    private var openedChatId: Long? = null

    @Volatile
    private var serverAttemptGen: Long = 0L

    @Volatile
    private var authAttemptGen: Long = 0L

    @Volatile
    private var sessionGen: Long = 0L

    private val _uiState = MutableStateFlow(
        JointUiState(
            languageChoice = initialLanguage,
            messages = Messages.forChoice(initialLanguage),
        ),
    )
    val uiState: StateFlow<JointUiState> = _uiState.asStateFlow()

    fun setLanguage(choice: String) {
        val normalized = if (choice == "en" || choice == "ru") choice else Messages.SYSTEM
        saveLanguage(normalized)
        _uiState.update {
            it.copy(
                languageChoice = normalized,
                messages = Messages.forChoice(normalized),
            )
        }
    }

    fun updateAddressInput(value: String) {
        _uiState.update { it.copy(addressInput = value, serverError = null) }
    }

    fun connectToServer(rawAddress: String) {
        val attemptId: Long
        val parsed: ServerAddress
        synchronized(stateLock) {
            if (_uiState.value.serverBusy) return
            val currentMessages = _uiState.value.messages
            parsed = try {
                ServerAddress.parse(rawAddress)
            } catch (_: IllegalArgumentException) {
                _uiState.update {
                    it.copy(serverError = currentMessages.get("server.badAddress", rawAddress.trim()))
                }
                return
            }
            attemptId = ++serverAttemptGen
            _uiState.update {
                it.copy(
                    addressInput = rawAddress,
                    serverBusy = true,
                    serverError = null,
                )
            }
        }

        ioExecutor.execute {
            try {
                val info = JointApi(transport, parsed, null).serverInfo()
                onServerCheckSuccess(attemptId, parsed, info)
            } catch (_: ApiException) {
                onServerCheckError(attemptId) { m -> m.get("server.notJoint", parsed.typed()) }
            } catch (e: IOException) {
                val detail = e.message ?: e.javaClass.simpleName
                onServerCheckError(attemptId) { m -> m.get("server.unreachable", parsed.typed(), detail) }
            } catch (e: Exception) {
                onServerCheckError(attemptId) { m -> m.error(e) }
            }
        }
    }

    internal fun onServerCheckSuccess(attemptId: Long, parsed: ServerAddress, info: ServerInfo) {
        synchronized(stateLock) {
            if (attemptId != serverAttemptGen || _uiState.value.screen != Screen.SERVER) {
                return
            }
            if (info.protocolVersion() != ProtocolConstants.PROTOCOL_VERSION) {
                val m = _uiState.value.messages
                _uiState.update {
                    it.copy(
                        serverBusy = false,
                        serverError = m.get(
                            "server.version",
                            parsed.typed(),
                            info.protocolVersion(),
                            ProtocolConstants.PROTOCOL_VERSION,
                        ),
                    )
                }
                return
            }
            _uiState.update {
                it.copy(
                    screen = Screen.AUTH,
                    serverAddress = parsed,
                    serverInfo = info,
                    serverBusy = false,
                    serverError = null,
                    authError = null,
                )
            }
        }
    }

    internal fun onServerCheckError(attemptId: Long, messageFor: (Messages) -> String) {
        synchronized(stateLock) {
            if (attemptId != serverAttemptGen || _uiState.value.screen != Screen.SERVER) {
                return
            }
            val m = _uiState.value.messages
            _uiState.update {
                it.copy(
                    serverBusy = false,
                    serverError = messageFor(m),
                )
            }
        }
    }

    fun backToServer() {
        synchronized(stateLock) {
            serverAttemptGen++
            authAttemptGen++
            closeMessengerLocked()
            _uiState.update {
                it.copy(
                    screen = Screen.SERVER,
                    serverBusy = false,
                    serverError = null,
                    authBusy = false,
                    authError = null,
                    problemBanner = null,
                )
            }
        }
    }

    fun authenticate(username: String, password: String, register: Boolean) {
        val attemptId: Long
        val address: ServerAddress
        val trimmedUser = username.trim()
        synchronized(stateLock) {
            if (_uiState.value.authBusy || _uiState.value.screen != Screen.AUTH) return
            val m = _uiState.value.messages
            if (trimmedUser.isEmpty() || password.isEmpty()) {
                _uiState.update { it.copy(authError = m.get("login.empty")) }
                return
            }
            address = _uiState.value.serverAddress ?: return
            attemptId = ++authAttemptGen
            _uiState.update { it.copy(authBusy = true, authError = null) }
        }

        ioExecutor.execute {
            try {
                val authClient = AuthClient(transport, address)
                val response = if (register) {
                    authClient.register(trimmedUser, password)
                } else {
                    authClient.login(trimmedUser, password)
                }
                onAuthSuccess(attemptId, address, response.username(), response.token())
            } catch (e: Exception) {
                onAuthError(attemptId, e)
            }
        }
    }

    internal fun onAuthSuccess(attemptId: Long, address: ServerAddress, username: String, token: String) {
        val created: Messenger
        synchronized(stateLock) {
            if (attemptId != authAttemptGen ||
                _uiState.value.screen != Screen.AUTH ||
                _uiState.value.serverAddress != address
            ) {
                return
            }
            created = startMessengerLocked(address, username, token).first
        }
        created.start()
    }

    internal fun onAuthError(attemptId: Long, error: Exception) {
        synchronized(stateLock) {
            if (attemptId != authAttemptGen || _uiState.value.screen != Screen.AUTH) {
                return
            }
            val latestMessages = _uiState.value.messages
            _uiState.update {
                it.copy(
                    authBusy = false,
                    authError = latestMessages.error(error),
                )
            }
        }
    }

    internal fun attachSessionForTest(
        address: ServerAddress,
        username: String,
        token: String,
    ): Pair<Messenger, Messenger.Listener> {
        synchronized(stateLock) {
            return startMessengerLocked(address, username, token)
        }
    }

    private fun startMessengerLocked(
        address: ServerAddress,
        username: String,
        token: String,
    ): Pair<Messenger, Messenger.Listener> {
        closeMessengerLocked()
        val generation = ++sessionGen
        val listener = SessionListener(generation)
        val created = Messenger(transport, address, username, token, listener)
        listener.bind(created)
        messenger = created
        openedChatId = null
        _uiState.update {
            it.copy(
                screen = Screen.CHAT,
                username = username,
                authBusy = false,
                authError = null,
                connectionState = created.state(),
                disconnect = created.problem(),
                nextRetryAtMillis = created.nextRetryAtMillis(),
                role = created.role(),
                generalChatId = null,
                conversation = Messenger.Conversation(emptyList(), false, false),
                problemBanner = null,
            )
        }
        return created to listener
    }

    private inner class SessionListener(
        private val generation: Long,
    ) : Messenger.Listener {

        @Volatile
        private var owner: Messenger? = null

        fun bind(target: Messenger) {
            owner = target
        }

        private fun activeIfCurrent(): Messenger? {
            if (generation != sessionGen) return null
            val current = messenger ?: return null
            val expected = owner ?: return null
            return if (current === expected) current else null
        }

        override fun onStateChanged(state: Messenger.State, problem: Disconnect?) {
            var toOpen: Pair<Messenger, Long>? = null
            synchronized(stateLock) {
                val active = activeIfCurrent() ?: return
                _uiState.update {
                    it.copy(
                        connectionState = state,
                        disconnect = problem,
                        nextRetryAtMillis = active.nextRetryAtMillis(),
                    )
                }
                if (state == Messenger.State.ONLINE) {
                    toOpen = ensureGeneralChatOpenedLocked(active)
                }
            }
            toOpen?.let { (active, chatId) -> active.openChat(chatId) }
        }

        override fun onChatsChanged() {
            var toOpen: Pair<Messenger, Long>? = null
            synchronized(stateLock) {
                val active = activeIfCurrent() ?: return
                toOpen = ensureGeneralChatOpenedLocked(active)
            }
            toOpen?.let { (active, chatId) -> active.openChat(chatId) }
        }

        override fun onMessagesChanged(chatId: Long) {
            synchronized(stateLock) {
                val active = activeIfCurrent() ?: return
                if (chatId != openedChatId) return
                _uiState.update {
                    it.copy(conversation = active.conversation(chatId))
                }
            }
        }

        override fun onRoleChanged() {
            synchronized(stateLock) {
                val active = activeIfCurrent() ?: return
                _uiState.update { it.copy(role = active.role()) }
            }
        }

        override fun onProblem(code: String, message: String) {
            synchronized(stateLock) {
                if (activeIfCurrent() == null) return
                val m = _uiState.value.messages
                _uiState.update { it.copy(problemBanner = m.error(code, message)) }
            }
        }
    }

    private fun ensureGeneralChatOpenedLocked(active: Messenger): Pair<Messenger, Long>? {
        val general = active.chats().firstOrNull { it.kind() == ChatKinds.GENERAL } ?: return null
        val id = general.id()
        val shouldOpen = openedChatId != id
        if (shouldOpen) {
            openedChatId = id
        }
        _uiState.update {
            it.copy(
                generalChatId = id,
                conversation = active.conversation(id),
                problemBanner = null,
            )
        }
        return if (shouldOpen) active to id else null
    }

    fun sendMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val (active, chatId) = synchronized(stateLock) {
            messenger to openedChatId
        }
        if (active != null && chatId != null) {
            active.send(chatId, trimmed)
        }
    }

    fun retryMessage(localId: String) {
        synchronized(stateLock) { messenger }?.retry(localId)
    }

    fun dismissMessage(localId: String) {
        synchronized(stateLock) { messenger }?.dismiss(localId)
    }

    fun loadOlder() {
        val (active, chatId) = synchronized(stateLock) {
            messenger to openedChatId
        }
        if (active != null && chatId != null) {
            active.loadOlder(chatId)
        }
    }

    fun reconnectNow() {
        synchronized(stateLock) { messenger }?.reconnectNow()
    }

    fun dismissProblemBanner() {
        _uiState.update { it.copy(problemBanner = null) }
    }

    fun returnToLoginAfterSignOut() {
        synchronized(stateLock) {
            authAttemptGen++
            closeMessengerLocked()
            _uiState.update {
                it.copy(
                    screen = Screen.AUTH,
                    authBusy = false,
                    authError = null,
                    generalChatId = null,
                    conversation = Messenger.Conversation(emptyList(), false, false),
                    problemBanner = null,
                )
            }
        }
    }

    fun logout() {
        val active: Messenger?
        synchronized(stateLock) {
            authAttemptGen++
            sessionGen++
            active = messenger
            messenger = null
            openedChatId = null
            _uiState.update {
                it.copy(
                    screen = Screen.AUTH,
                    authBusy = false,
                    authError = null,
                    generalChatId = null,
                    conversation = Messenger.Conversation(emptyList(), false, false),
                    problemBanner = null,
                )
            }
        }
        if (active != null) {
            ioExecutor.execute {
                try {
                    active.logout()
                } catch (_: Exception) {
                }
                try {
                    active.closeAndWait(2_000)
                } catch (_: Exception) {
                    active.close()
                }
            }
        }
    }

    private fun closeMessengerLocked() {
        sessionGen++
        val active = messenger
        messenger = null
        openedChatId = null
        if (active != null) {
            ioExecutor.execute {
                try {
                    active.closeAndWait(2_000)
                } catch (_: Exception) {
                    active.close()
                }
            }
        }
    }

    fun shutdown() {
        synchronized(stateLock) {
            serverAttemptGen++
            authAttemptGen++
            closeMessengerLocked()
        }
        ioExecutor.execute {
            try {
                (transport as? AutoCloseable)?.close()
            } catch (_: Exception) {
            }
        }
        ioExecutor.shutdown()
    }

    companion object {
        private const val PREFS_NAME = "joint_prefs"
        private const val KEY_LANGUAGE = "language"
    }
}
