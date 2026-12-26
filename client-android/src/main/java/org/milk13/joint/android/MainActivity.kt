package org.milk13.joint.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.milk13.joint.android.ui.theme.JointTheme
import org.milk13.joint.client.core.Messenger
import org.milk13.joint.client.texts.Messages
import org.milk13.joint.protocol.BuildInfo
import org.milk13.joint.protocol.ChatKinds
import org.milk13.joint.protocol.ProtocolConstants
import org.milk13.joint.protocol.Roles
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.max

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val session = (application as JointApp).session
        setContent {
            JointTheme {
                val state by session.uiState.collectAsState()
                JointRootScreen(state = state, session = session)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JointRootScreen(state: JointUiState, session: JointSession) {
    val m = state.messages
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        val title = when (state.screen) {
                            Screen.SERVER -> "Joint"
                            Screen.AUTH -> state.serverInfo?.name() ?: "Joint"
                            Screen.CHAT -> "#${ChatKinds.GENERAL}"
                        }
                        Text(text = title, style = MaterialTheme.typography.titleMedium)
                        if (state.screen == Screen.CHAT) {
                            val roleLabel = state.role?.let { m.get("role.$it") } ?: ""
                            val sub = if (roleLabel.isNotEmpty()) {
                                "${state.username} · $roleLabel"
                            } else {
                                state.username
                            }
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Text(
                                text = BuildInfo.current().full(),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                },
                actions = {
                    LanguageToggle(
                        currentChoice = state.languageChoice,
                        onSelect = session::setLanguage,
                    )
                    if (state.screen == Screen.CHAT) {
                        TextButton(onClick = session::logout) {
                            Text(m.get("settings.logout"))
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (state.screen) {
                Screen.SERVER -> ServerScreen(state = state, session = session)
                Screen.AUTH -> AuthScreen(state = state, session = session)
                Screen.CHAT -> ChatScreen(state = state, session = session)
            }
        }
    }
}

@Composable
private fun LanguageToggle(currentChoice: String, onSelect: (String) -> Unit) {
    val nextChoice = when (currentChoice) {
        "ru" -> "en"
        "en" -> Messages.SYSTEM
        else -> "ru"
    }
    val label = when (currentChoice) {
        "ru" -> "RU"
        "en" -> "EN"
        else -> "SYS"
    }
    TextButton(onClick = { onSelect(nextChoice) }) {
        Text(label)
    }
}

@Composable
private fun ServerScreen(state: JointUiState, session: JointSession) {
    val m = state.messages
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = m.get("server.title"), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(6.dp))
        Text(
            text = m.buildVersion(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = state.addressInput,
            onValueChange = session::updateAddressInput,
            label = { Text(m.get("server.manual")) },
            placeholder = { Text("192.0.2.10:27346") },
            supportingText = { Text(m.get("server.addressPrompt")) },
            singleLine = true,
            enabled = !state.serverBusy,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = { session.connectToServer(state.addressInput) },
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.serverError != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = state.serverError,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { session.connectToServer(state.addressInput) },
            enabled = !state.serverBusy && state.addressInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                if (state.serverBusy) {
                    m.get("server.checking", state.addressInput.trim())
                } else {
                    m.get("server.connect")
                },
            )
        }
    }
}

@Composable
private fun AuthScreen(state: JointUiState, session: JointSession) {
    val m = state.messages
    var username by rememberSaveable { mutableStateOf(state.username) }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "${m.get("login.title")} · ${state.serverInfo?.name().orEmpty()}",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = state.serverAddress?.typed().orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.serverAddress?.secure() == false) {
            Spacer(Modifier.height(10.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Text(
                    text = m.get("login.unencrypted"),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text(m.get("login.username")) },
            supportingText = { Text(m.get("login.usernameRule")) },
            singleLine = true,
            enabled = !state.authBusy,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(m.get("login.password")) },
            supportingText = { Text(m.get("login.passwordRule")) },
            singleLine = true,
            enabled = !state.authBusy,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = { session.authenticate(username, password, register = false) },
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.authError != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = state.authError,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = { session.authenticate(username, password, register = false) },
            enabled = !state.authBusy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (state.authBusy) m.get("login.wait") else m.get("login.logIn"))
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = { session.authenticate(username, password, register = true) },
            enabled = !state.authBusy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(m.get("login.register"))
        }
        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = session::backToServer,
            enabled = !state.authBusy,
        ) {
            Text(m.get("login.otherServer"))
        }
    }
}

@Composable
private fun ChatScreen(state: JointUiState, session: JointSession) {
    val m = state.messages
    var draft by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val lines = state.conversation.lines()

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            listState.animateScrollToItem(lines.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        ConnectionStatusBar(state = state, session = session)

        if (state.problemBanner != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = state.problemBanner,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = session::dismissProblemBanner) {
                        Text("OK")
                    }
                }
            }
        }

        if (state.connectionState == Messenger.State.SIGNED_OUT) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(m.get("login.sessionEnded"), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = session::returnToLoginAfterSignOut) {
                        Text(m.get("login.logIn"))
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.conversation.hasOlder) {
                item(key = "load-older") {
                    TextButton(
                        onClick = session::loadOlder,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(m.get("chat.older"))
                    }
                }
            }

            if (lines.isEmpty()) {
                item(key = "empty-state") {
                    val emptyText = when {
                        !state.conversation.loaded && state.connectionState != Messenger.State.ONLINE ->
                            m.get("chat.waitingForConnection")
                        !state.conversation.loaded -> m.get("chat.loading")
                        else -> m.get("chat.empty")
                    }
                    Text(
                        text = emptyText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            } else {
                items(
                    items = lines,
                    key = { it.messageId()?.toString() ?: it.localId() ?: "${it.author()}-${it.sentAt()}" },
                ) { line ->
                    MessageRow(
                        line = line,
                        ownUsername = state.username,
                        messages = m,
                        onRetry = { line.localId()?.let(session::retryMessage) },
                        onDismiss = { line.localId()?.let(session::dismissMessage) },
                    )
                }
            }
        }

        val canWrite = Roles.canWriteTo(state.role, ChatKinds.GENERAL)
        if (!canWrite && state.role != null) {
            Text(
                text = m.get("chat.guestReadOnly"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
            )
        } else {
            val tooLong = draft.length > ProtocolConstants.MAX_MESSAGE_LENGTH
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            ) {
                if (draft.length > ProtocolConstants.MAX_MESSAGE_LENGTH - 200) {
                    Text(
                        text = m.get("chat.tooLong", draft.length, ProtocolConstants.MAX_MESSAGE_LENGTH),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (tooLong) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = {
                            Text(
                                if (state.connectionState == Messenger.State.ONLINE) {
                                    m.get("chat.messagePrompt")
                                } else {
                                    m.get("chat.messagePromptOffline")
                                },
                            )
                        },
                        maxLines = 4,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (!tooLong && draft.isNotBlank() && state.generalChatId != null) {
                                session.sendMessage(draft)
                                draft = ""
                            }
                        },
                        enabled = !tooLong && draft.isNotBlank() && state.generalChatId != null,
                    ) {
                        Text(m.get("chat.send"))
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectionStatusBar(state: JointUiState, session: JointSession) {
    val m = state.messages
    val statusText = when (state.connectionState) {
        Messenger.State.ONLINE -> m.get("state.online")
        Messenger.State.CONNECTING -> m.get("state.connecting")
        Messenger.State.OFFLINE -> {
            val reason = state.disconnect?.let { m.problem(it) } ?: m.get("state.offline")
            val retrySec = if (state.nextRetryAtMillis > 0L) {
                max(1L, (state.nextRetryAtMillis - System.currentTimeMillis() + 999L) / 1000L)
            } else {
                0L
            }
            if (retrySec > 0L) {
                "$reason · ${m.get("state.retryIn", retrySec)}"
            } else {
                reason
            }
        }
        Messenger.State.SIGNED_OUT -> m.get("login.sessionEnded")
        Messenger.State.CLOSED -> m.problem(state.disconnect)
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f),
            )
            if (state.connectionState == Messenger.State.OFFLINE) {
                TextButton(onClick = session::reconnectNow) {
                    Text(m.get("state.reconnect"))
                }
            }
        }
    }
}

@Composable
private fun MessageRow(
    line: Messenger.Line,
    ownUsername: String,
    messages: Messages,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isMine = line.author() == ownUsername
    val authorLabel = if (isMine) messages.get("chat.you") else line.author()
    val timeText = remember(line.sentAt()) { formatTime(line.sentAt()) }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isMine) {
                MaterialTheme.colorScheme.surfaceVariant
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = authorLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(text = line.text(), style = MaterialTheme.typography.bodyMedium)

            when (line.delivery()) {
                Messenger.Delivery.SENDING -> {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = messages.get("chat.sending"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Messenger.Delivery.FAILED -> {
                    Spacer(Modifier.height(4.dp))
                    val reason = messages.error(line.failureCode(), line.failureMessage())
                    Text(
                        text = messages.get("chat.notSent", reason),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Row {
                        TextButton(onClick = onRetry) {
                            Text(messages.get("chat.retry"))
                        }
                        TextButton(onClick = onDismiss) {
                            Text(messages.get("chat.delete"))
                        }
                    }
                }
                Messenger.Delivery.DELIVERED -> Unit
            }
        }
    }
}

private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private fun formatTime(instant: Instant?): String {
    if (instant == null) return ""
    return TIME_FORMATTER.format(instant.atZone(ZoneId.systemDefault()))
}
