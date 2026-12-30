package org.milk13.joint.android

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.milk13.joint.client.core.ApiException
import org.milk13.joint.client.core.AuthClient
import org.milk13.joint.client.core.Disconnect
import org.milk13.joint.client.core.Messenger
import org.milk13.joint.client.core.ProbeResult
import org.milk13.joint.client.core.ProbeResult.Decision
import org.milk13.joint.client.core.ServerAddress
import org.milk13.joint.client.core.transport.Transport
import org.milk13.joint.client.okhttp.OkHttpTransport
import org.milk13.joint.client.texts.Messages
import org.milk13.joint.protocol.ChatKinds
import org.milk13.joint.protocol.ProtocolConstants
import org.milk13.joint.protocol.api.ServerInfo
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

enum class Screen {
    SERVER,
    TRUST,
    AUTH,
    CHAT,
    SETTINGS,
}

object ThemeModes {
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"
}

data class JointUiState(
    val screen: Screen = Screen.SERVER,
    val returnScreen: Screen = Screen.SERVER,
    val languageChoice: String = Messages.SYSTEM,
    val themeChoice: String = ThemeModes.SYSTEM,
    val messages: Messages = Messages.forChoice(Messages.SYSTEM),
    val savedSessions: List<SavedSessionMeta> = emptyList(),
    val addressInput: String = "",
    val serverAddress: ServerAddress? = null,
    val serverInfo: ServerInfo? = null,
    val serverFingerprint: String? = null,
    val pendingTrust: AndroidTrustEvaluation? = null,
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
    val signedIn: Boolean = false,
)

/**
 * Application-scoped session state (cards 13.1 & 13.2, D13 / C6 / A7 / A8 / A10).
 *
 * <p>All REST/WebSocket traffic uses [OkHttpTransport.withPins] backed by [ServerTrustStore], so
 * tokens and passwords are never sent to an unverified, changed, or downgraded server.
 */
class JointSession internal constructor(
    initialLanguage: String,
    initialTheme: String = ThemeModes.SYSTEM,
    private val trustStore: ServerTrustStore? = null,
    private val transport: Transport = if (trustStore != null) {
        OkHttpTransport.withPins { uri -> trustStore.fingerprintFor(uri) }
    } else {
        OkHttpTransport()
    },
    private val vault: TokenVault? = null,
    private val probeFn: (String) -> ProbeResult = OkHttpTransport::probe,
    private val autoStartRestored: Boolean = true,
    private val saveLanguage: (String) -> Unit,
    private val saveTheme: (String) -> Unit = {},
) {

    constructor(context: Context) : this(
        initialLanguage = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, Messages.SYSTEM) ?: Messages.SYSTEM,
        initialTheme = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME, ThemeModes.SYSTEM) ?: ThemeModes.SYSTEM,
        trustStore = ServerTrustStore(context),
        vault = TokenVault(context),
        saveLanguage = { choice ->
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LANGUAGE, choice)
                .apply()
        },
        saveTheme = { choice ->
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_THEME, choice)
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

    /** If non-null, confirming [Screen.TRUST] resumes this saved account rather than opening [Screen.AUTH]. */
    @Volatile
    private var pendingResumeAccountKey: String? = null

    private val _uiState = MutableStateFlow(
        JointUiState(
            languageChoice = normalizeLanguage(initialLanguage),
            themeChoice = normalizeTheme(initialTheme),
            messages = Messages.forChoice(normalizeLanguage(initialLanguage)),
            savedSessions = vault?.savedSessions().orEmpty(),
        ),
    )
    val uiState: StateFlow<JointUiState> = _uiState.asStateFlow()

    init {
        restoreActiveSessionIfAny()
    }

    private fun restoreActiveSessionIfAny() {
        val tokenVault = vault ?: return
        val restored = tokenVault.loadActiveSession()
        val toStart: Messenger? = synchronized(stateLock) {
            when (restored) {
                is RestoreResult.None -> {
                    _uiState.update { it.copy(savedSessions = tokenVault.savedSessions()) }
                    null
                }
                is RestoreResult.KeyLost -> {
                    val m = _uiState.value.messages
                    _uiState.update {
                        it.copy(
                            screen = Screen.SERVER,
                            returnScreen = Screen.SERVER,
                            signedIn = false,
                            addressInput = restored.lastAddress?.typed().orEmpty(),
                            serverAddress = null,
                            serverFingerprint = null,
                            serverError = m.get("login.sessionEnded"),
                            savedSessions = tokenVault.savedSessions(),
                        )
                    }
                    null
                }
                is RestoreResult.Restored -> {
                    val session = restored.session
                    // Do not silently restore an unpinned HTTPS session if trust metadata was cleared.
                    if (session.address.secure() && trustStore != null && trustStore.savedFingerprint(session.address) == null) {
                        _uiState.update {
                            it.copy(
                                screen = Screen.SERVER,
                                signedIn = false,
                                addressInput = session.address.typed(),
                                savedSessions = tokenVault.savedSessions(),
                            )
                        }
                        null
                    } else {
                        val pair = startMessengerLocked(session.address, session.username, session.token)
                        _uiState.update {
                            it.copy(
                                addressInput = session.address.typed(),
                                savedSessions = tokenVault.savedSessions(),
                            )
                        }
                        pair.first
                    }
                }
            }
        }
        if (toStart != null && autoStartRestored) {
            toStart.start()
        }
    }

    fun setLanguage(choice: String) {
        val normalized = normalizeLanguage(choice)
        saveLanguage(normalized)
        _uiState.update {
            it.copy(
                languageChoice = normalized,
                messages = Messages.forChoice(normalized),
            )
        }
    }

    fun setTheme(choice: String) {
        val normalized = normalizeTheme(choice)
        saveTheme(normalized)
        _uiState.update { it.copy(themeChoice = normalized) }
    }

    fun openSettings() {
        synchronized(stateLock) {
            val current = _uiState.value.screen
            if (current == Screen.SETTINGS) return
            val currentAddr = _uiState.value.serverAddress
            _uiState.update {
                it.copy(
                    screen = Screen.SETTINGS,
                    returnScreen = current,
                    serverFingerprint = currentAddr?.let { addr -> trustStore?.savedFingerprint(addr) },
                    savedSessions = vault?.savedSessions().orEmpty(),
                )
            }
        }
    }

    fun closeSettings() {
        synchronized(stateLock) {
            if (_uiState.value.screen != Screen.SETTINGS) return
            val target = _uiState.value.returnScreen.takeIf { it != Screen.SETTINGS }
                ?: if (_uiState.value.signedIn) Screen.CHAT else Screen.SERVER
            _uiState.update { it.copy(screen = target) }
        }
    }

    fun openChatTab() {
        synchronized(stateLock) {
            if (!_uiState.value.signedIn) return
            _uiState.update { it.copy(screen = Screen.CHAT, returnScreen = Screen.CHAT) }
        }
    }

    /** Opens [Screen.AUTH] for the currently trusted server so the user can add or sign into another account. */
    fun addAccountOnCurrentServer() {
        synchronized(stateLock) {
            val addr = _uiState.value.serverAddress ?: return
            authAttemptGen++
            closeMessengerLocked()
            _uiState.update {
                it.copy(
                    screen = Screen.AUTH,
                    returnScreen = Screen.AUTH,
                    signedIn = false,
                    username = "",
                    authBusy = false,
                    authError = null,
                    problemBanner = null,
                    savedSessions = vault?.savedSessions().orEmpty(),
                )
            }
        }
    }

    fun updateAddressInput(value: String) {
        _uiState.update { it.copy(addressInput = value, serverError = null) }
    }

    /**
     * Switches to a saved account: when [trustStore] is present, verifies trust via an anonymous
     * C6 probe before sending the saved token (never sending the token to a changed/downgraded server).
     */
    fun resumeSavedSession(accountKey: String) {
        val tokenVault = vault ?: return
        val restored = synchronized(stateLock) { tokenVault.loadSession(accountKey) }
        when (restored) {
            is RestoreResult.KeyLost -> {
                synchronized(stateLock) {
                    val m = _uiState.value.messages
                    _uiState.update {
                        it.copy(
                            screen = Screen.SERVER,
                            signedIn = false,
                            addressInput = restored.lastAddress?.typed().orEmpty(),
                            serverError = m.get("login.sessionEnded"),
                            savedSessions = tokenVault.savedSessions(),
                        )
                    }
                }
                return
            }
            is RestoreResult.None -> {
                _uiState.update { it.copy(savedSessions = tokenVault.savedSessions()) }
                return
            }
            is RestoreResult.Restored -> {
                val session = restored.session
                if (trustStore == null) {
                    val toStart = synchronized(stateLock) {
                        tokenVault.setActiveAccount(session.accountKey)
                        val pair = startMessengerLocked(session.address, session.username, session.token)
                        _uiState.update {
                            it.copy(
                                addressInput = session.address.typed(),
                                savedSessions = tokenVault.savedSessions(),
                            )
                        }
                        pair.first
                    }
                    if (autoStartRestored) toStart.start()
                    return
                }
                // Run anonymous C6 trust check before switching and sending the saved token.
                val attemptId: Long
                synchronized(stateLock) {
                    attemptId = ++serverAttemptGen
                    pendingResumeAccountKey = session.accountKey
                    _uiState.update {
                        it.copy(
                            addressInput = session.address.typed(),
                            serverBusy = true,
                            serverError = null,
                        )
                    }
                }
                ioExecutor.execute {
                    val eval = trustStore.evaluate(session.address, probeFn)
                    onTrustEvaluated(attemptId, session.address.authority(), eval, resumeAccount = session)
                }
            }
        }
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
            pendingResumeAccountKey = null
            _uiState.update {
                it.copy(
                    addressInput = rawAddress,
                    serverBusy = true,
                    serverError = null,
                )
            }
        }

        ioExecutor.execute {
            if (trustStore != null) {
                try {
                    val eval = trustStore.evaluate(rawAddress, probeFn)
                    onTrustEvaluated(attemptId, parsed.authority(), eval, resumeAccount = null)
                } catch (e: Exception) {
                    onServerCheckError(attemptId) { m -> m.error(e) }
                }
            } else {
                // Unit-test path without a trust store.
                val probe = probeFn(parsed.authority())
                val info = probe.info()
                if (probe.reachable() && info != null) {
                    onServerCheckSuccess(attemptId, parsed, info)
                } else {
                    onServerCheckError(attemptId) { m ->
                        m.get("server.unreachable", parsed.typed(), probe.failure().orEmpty())
                    }
                }
            }
        }
    }

    internal fun onTrustEvaluated(
        attemptId: Long,
        authority: String,
        eval: AndroidTrustEvaluation,
        resumeAccount: RestoredSession?,
    ) {
        val toStart: Messenger? = synchronized(stateLock) {
            if (attemptId != serverAttemptGen) return
            if (eval.decision == Decision.UNREACHABLE) {
                val m = _uiState.value.messages
                val failure = eval.probe.failure()
                val text = if (ApiException::class.java.simpleName == failure) {
                    m.get("server.notJoint", authority)
                } else {
                    m.get("server.unreachable", authority, failure.orEmpty())
                }
                pendingResumeAccountKey = null
                _uiState.update { it.copy(serverBusy = false, serverError = text) }
                return
            }
            if (eval.protocolMismatch) {
                val m = _uiState.value.messages
                pendingResumeAccountKey = null
                _uiState.update {
                    it.copy(
                        serverBusy = false,
                        serverError = m.get(
                            "server.version",
                            authority,
                            eval.probe.info().protocolVersion(),
                            ProtocolConstants.PROTOCOL_VERSION,
                        ),
                    )
                }
                return
            }
            if (eval.requiresPrompt) {
                // Never send password or token before explicit confirmation (C6).
                _uiState.update {
                    it.copy(
                        screen = Screen.TRUST,
                        returnScreen = _uiState.value.screen.takeIf { s -> s != Screen.TRUST } ?: Screen.SERVER,
                        serverBusy = false,
                        serverError = null,
                        pendingTrust = eval,
                    )
                }
                return
            }
            // Decision == TRUSTED && !expired
            proceedAfterTrustLocked(eval.resolved, eval.probe.info(), resumeAccount)
        }
        if (toStart != null && autoStartRestored) {
            toStart.start()
        }
    }

    /** Explicit user confirmation on [Screen.TRUST]. Refuses [Decision.DOWNGRADE]. */
    fun confirmPendingTrust() {
        val toStart: Messenger? = synchronized(stateLock) {
            val eval = _uiState.value.pendingTrust ?: return
            if (eval.blocked) return
            val accepted = try {
                trustStore?.accept(eval) ?: eval.resolved
            } catch (e: RuntimeException) {
                _uiState.update {
                    it.copy(
                        screen = Screen.SERVER,
                        pendingTrust = null,
                        serverError = _uiState.value.messages.error(e),
                    )
                }
                return
            }
            val resumeKey = pendingResumeAccountKey
            pendingResumeAccountKey = null
            val resumed = if (resumeKey != null) {
                (vault?.loadSession(resumeKey) as? RestoreResult.Restored)?.session
            } else {
                null
            }
            proceedAfterTrustLocked(accepted, eval.probe.info(), resumed)
        }
        if (toStart != null && autoStartRestored) {
            toStart.start()
        }
    }

    /** Cancels [Screen.TRUST] without modifying [ServerTrustStore] or [TokenVault]. */
    fun cancelPendingTrust() {
        synchronized(stateLock) {
            if (_uiState.value.screen != Screen.TRUST) return
            pendingResumeAccountKey = null
            val back = _uiState.value.returnScreen.takeIf { it != Screen.TRUST } ?: Screen.SERVER
            _uiState.update {
                it.copy(
                    screen = back,
                    pendingTrust = null,
                    serverBusy = false,
                )
            }
        }
    }

    /** Test helper to display a specific [AndroidTrustEvaluation] (e.g., expired cert) in Compose UI. */
    internal fun showTrustForTest(eval: AndroidTrustEvaluation) {
        synchronized(stateLock) {
            _uiState.update {
                it.copy(
                    screen = Screen.TRUST,
                    returnScreen = Screen.SERVER,
                    pendingTrust = eval,
                    serverBusy = false,
                )
            }
        }
    }

    private fun proceedAfterTrustLocked(
        address: ServerAddress,
        info: ServerInfo?,
        resumeAccount: RestoredSession?,
    ): Messenger? {
        if (resumeAccount != null) {
            vault?.setActiveAccount(resumeAccount.accountKey)
            val pair = startMessengerLocked(address, resumeAccount.username, resumeAccount.token)
            _uiState.update {
                it.copy(
                    serverInfo = info ?: it.serverInfo,
                    pendingTrust = null,
                    serverBusy = false,
                    serverError = null,
                    savedSessions = vault?.savedSessions().orEmpty(),
                )
            }
            return pair.first
        }
        _uiState.update {
            it.copy(
                screen = Screen.AUTH,
                returnScreen = Screen.AUTH,
                serverAddress = address,
                serverInfo = info,
                serverFingerprint = trustStore?.savedFingerprint(address),
                pendingTrust = null,
                serverBusy = false,
                serverError = null,
                authError = null,
                savedSessions = vault?.savedSessions().orEmpty(),
            )
        }
        return null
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
            val resolved = parsed.withName(info.name())
            _uiState.update {
                it.copy(
                    screen = Screen.AUTH,
                    returnScreen = Screen.AUTH,
                    serverAddress = resolved,
                    serverInfo = info,
                    serverFingerprint = trustStore?.savedFingerprint(resolved),
                    serverBusy = false,
                    serverError = null,
                    authError = null,
                )
            }
        }
    }

    internal fun onServerCheckError(attemptId: Long, messageFor: (Messages) -> String) {
        synchronized(stateLock) {
            if (attemptId != serverAttemptGen) {
                return
            }
            pendingResumeAccountKey = null
            val m = _uiState.value.messages
            _uiState.update {
                it.copy(
                    serverBusy = false,
                    serverError = messageFor(m),
                )
            }
        }
    }

    /** Leaves the active chat/auth screen to pick or add another server, keeping saved sessions intact. */
    fun backToServer() {
        synchronized(stateLock) {
            serverAttemptGen++
            authAttemptGen++
            pendingResumeAccountKey = null
            closeMessengerLocked()
            vault?.clearActiveMarker()
            _uiState.update {
                it.copy(
                    screen = Screen.SERVER,
                    returnScreen = Screen.SERVER,
                    signedIn = false,
                    pendingTrust = null,
                    serverBusy = false,
                    serverError = null,
                    authBusy = false,
                    authError = null,
                    problemBanner = null,
                    savedSessions = vault?.savedSessions().orEmpty(),
                )
            }
        }
    }

    fun authenticate(username: String, password: String, register: Boolean, invite: String? = null) {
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
                    authClient.register(trimmedUser, password, invite)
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
            vault?.saveSession(address, username, token)
            created = startMessengerLocked(address, username, token).first
            _uiState.update { it.copy(savedSessions = vault?.savedSessions().orEmpty()) }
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
            vault?.saveSession(address, username, token)
            val pair = startMessengerLocked(address, username, token)
            _uiState.update { it.copy(savedSessions = vault?.savedSessions().orEmpty()) }
            return pair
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
                returnScreen = Screen.CHAT,
                signedIn = true,
                serverAddress = address,
                serverFingerprint = trustStore?.savedFingerprint(address),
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
                if (state == Messenger.State.SIGNED_OUT) {
                    vault?.removeAccount(active.server(), active.username())
                }
                _uiState.update {
                    it.copy(
                        connectionState = state,
                        disconnect = problem,
                        nextRetryAtMillis = active.nextRetryAtMillis(),
                        savedSessions = vault?.savedSessions().orEmpty(),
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
            val currentAddr = _uiState.value.serverAddress
            val currentUser = _uiState.value.username
            if (currentAddr != null && currentUser.isNotBlank()) {
                vault?.removeAccount(currentAddr, currentUser)
            }
            closeMessengerLocked()
            _uiState.update {
                it.copy(
                    screen = if (currentAddr != null) Screen.AUTH else Screen.SERVER,
                    returnScreen = if (currentAddr != null) Screen.AUTH else Screen.SERVER,
                    signedIn = false,
                    authBusy = false,
                    authError = null,
                    generalChatId = null,
                    conversation = Messenger.Conversation(emptyList(), false, false),
                    problemBanner = null,
                    savedSessions = vault?.savedSessions().orEmpty(),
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
            val currentAddr = active?.server() ?: _uiState.value.serverAddress
            val currentUser = active?.username() ?: _uiState.value.username
            if (currentAddr != null && currentUser.isNotBlank()) {
                vault?.removeAccount(currentAddr, currentUser)
            } else {
                vault?.clearActiveMarker()
            }
            _uiState.update {
                it.copy(
                    screen = if (currentAddr != null) Screen.AUTH else Screen.SERVER,
                    returnScreen = if (currentAddr != null) Screen.AUTH else Screen.SERVER,
                    signedIn = false,
                    authBusy = false,
                    authError = null,
                    generalChatId = null,
                    conversation = Messenger.Conversation(emptyList(), false, false),
                    problemBanner = null,
                    savedSessions = vault?.savedSessions().orEmpty(),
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
        const val PREFS_NAME = "joint_prefs"
        const val KEY_LANGUAGE = "language"
        const val KEY_THEME = "theme"

        internal fun normalizeLanguage(choice: String?): String =
            if (choice == "en" || choice == "ru") choice else Messages.SYSTEM

        internal fun normalizeTheme(choice: String?): String =
            when (choice) {
                ThemeModes.LIGHT, ThemeModes.DARK -> choice
                else -> ThemeModes.SYSTEM
            }
    }
}
