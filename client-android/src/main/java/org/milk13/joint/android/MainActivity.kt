package org.milk13.joint.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.milk13.joint.android.ui.theme.JointTheme
import org.milk13.joint.client.core.Messenger
import org.milk13.joint.client.core.ProbeResult.Decision
import org.milk13.joint.client.texts.Messages
import org.milk13.joint.protocol.BuildInfo
import org.milk13.joint.protocol.ChatKinds
import org.milk13.joint.protocol.Fingerprints
import org.milk13.joint.protocol.ProtocolConstants
import org.milk13.joint.protocol.ProtocolConstants.RegistrationModes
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
            val state by session.uiState.collectAsState()
            JointTheme(themeChoice = state.themeChoice) {
                JointRootScreen(state = state, session = session)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun JointRootScreen(state: JointUiState, session: JointSession) {
    val m = state.messages
    if (state.screen == Screen.SETTINGS) {
        BackHandler(onBack = session::closeSettings)
    } else if (state.screen == Screen.TRUST) {
        BackHandler(onBack = session::cancelPendingTrust)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        val title = when (state.screen) {
                            Screen.SERVER -> "Joint"
                            Screen.TRUST -> m.get("trust.confirm.title")
                            Screen.AUTH -> state.serverInfo?.name() ?: "Joint"
                            Screen.CHAT -> "#${ChatKinds.GENERAL}"
                            Screen.SETTINGS -> m.get("settings.title")
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.testTag("topBarTitle"),
                        )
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
                        } else if (state.screen != Screen.SETTINGS) {
                            Text(
                                text = BuildInfo.current().full(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    if (!state.signedIn && state.screen != Screen.SETTINGS) {
                        TextButton(
                            onClick = session::openSettings,
                            modifier = Modifier.testTag("navSettings"),
                        ) {
                            Text(m.get("settings.title"))
                        }
                    } else if (state.screen == Screen.SETTINGS && !state.signedIn) {
                        TextButton(
                            onClick = session::closeSettings,
                            modifier = Modifier.testTag("closeSettings"),
                        ) {
                            Text(m.get("settings.close"))
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (state.signedIn) {
                NavigationBar(modifier = Modifier.testTag("bottomNav")) {
                    NavigationBarItem(
                        selected = state.screen == Screen.CHAT,
                        onClick = session::openChatTab,
                        icon = { Text("#", fontWeight = FontWeight.Bold) },
                        label = { Text(m.get("nav.chats")) },
                        modifier = Modifier.testTag("navChats"),
                    )
                    NavigationBarItem(
                        selected = state.screen == Screen.SETTINGS,
                        onClick = session::openSettings,
                        icon = { Text("*", fontWeight = FontWeight.Bold) },
                        label = { Text(m.get("settings.title")) },
                        modifier = Modifier.testTag("navSettings"),
                    )
                }
            }
        },
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (state.screen) {
                Screen.SERVER -> ServerScreen(state = state, session = session)
                Screen.TRUST -> TrustScreen(state = state, session = session)
                Screen.AUTH -> AuthScreen(state = state, session = session)
                Screen.CHAT -> ChatScreen(state = state, session = session)
                Screen.SETTINGS -> SettingsScreen(state = state, session = session)
            }
        }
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.joint_logo),
                contentDescription = "Joint",
                modifier = Modifier
                    .size(56.dp)
                    .testTag("brandLogo"),
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(text = m.get("server.title"), style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = m.buildVersion(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (state.savedSessions.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = m.get("server.savedAccounts"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            for (saved in state.savedSessions) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${saved.username} · ${saved.address.name()}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = saved.address.typed(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = { session.resumeSavedSession(saved.accountKey) },
                            modifier = Modifier.testTag("resume_${saved.accountKey}"),
                        ) {
                            Text(m.get("login.logIn"))
                        }
                    }
                }
            }
        }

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
            modifier = Modifier
                .fillMaxWidth()
                .testTag("addressInput"),
        )
        if (state.serverError != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = state.serverError,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("serverError"),
            )
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { session.connectToServer(state.addressInput) },
            enabled = !state.serverBusy && state.addressInput.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("connectButton"),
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
private fun TrustScreen(state: JointUiState, session: JointSession) {
    val eval = state.pendingTrust ?: return
    val m = state.messages
    val target = eval.resolved.authority()
    val decision = eval.decision

    val titleKey = when (decision) {
        Decision.CONFIRM_CERTIFICATE, Decision.TRUSTED -> "trust.confirm.title"
        Decision.TLS_AVAILABLE -> "trust.tlsAvailable.title"
        Decision.CERTIFICATE_CHANGED -> "trust.changed.title"
        Decision.CONFIRM_HTTP -> "trust.http.title"
        Decision.DOWNGRADE -> "trust.downgrade.title"
        Decision.UNREACHABLE -> "trust.confirm.title"
    }
    val bodyKey = when (decision) {
        Decision.CONFIRM_CERTIFICATE, Decision.TRUSTED -> "trust.confirm.body"
        Decision.TLS_AVAILABLE -> "trust.tlsAvailable.body"
        Decision.CERTIFICATE_CHANGED -> "trust.changed.body"
        Decision.CONFIRM_HTTP -> "trust.http.body"
        Decision.DOWNGRADE -> "trust.downgrade.body"
        Decision.UNREACHABLE -> "trust.confirm.body"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("trustScreen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = m.get(titleKey),
            style = MaterialTheme.typography.headlineSmall,
            color = if (decision == Decision.DOWNGRADE || decision == Decision.CERTIFICATE_CHANGED) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.testTag("trustTitle"),
        )
        Text(
            text = m.get(bodyKey, target),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.testTag("trustBody"),
        )

        if (decision == Decision.CERTIFICATE_CHANGED && eval.savedFingerprint != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = m.get("trust.fingerprint.previous"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = Fingerprints.display(eval.savedFingerprint),
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("trustPreviousFp"),
                    )
                }
            }
        }

        if (eval.probe.certSha256() != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = m.get("trust.fingerprint.current"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = Fingerprints.display(eval.probe.certSha256()),
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("trustCurrentFp"),
                    )
                }
            }
        }

        if (eval.expired) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = m.get("trust.expired", eval.expiredDateUtc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier
                        .padding(12.dp)
                        .testTag("trustExpired"),
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        if (!eval.blocked) {
            val confirmKey = when (decision) {
                Decision.CERTIFICATE_CHANGED -> "trust.acceptChanged"
                Decision.CONFIRM_HTTP -> "trust.acceptHttp"
                else -> "trust.accept"
            }
            Button(
                onClick = session::confirmPendingTrust,
                colors = if (decision == Decision.CERTIFICATE_CHANGED) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trustConfirm"),
            ) {
                Text(m.get(confirmKey))
            }
        }
        OutlinedButton(
            onClick = session::cancelPendingTrust,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("trustCancel"),
        ) {
            Text(m.get("action.cancel"))
        }
    }
}

@Composable
private fun AuthScreen(state: JointUiState, session: JointSession) {
    val m = state.messages
    var username by rememberSaveable { mutableStateOf(state.username) }
    var password by remember { mutableStateOf("") }
    var invite by remember { mutableStateOf("") }
    val registrationMode = state.serverInfo?.registration()
    val closed = RegistrationModes.CLOSED == registrationMode
    val inviteRequired = RegistrationModes.INVITE == registrationMode

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.joint_logo),
                contentDescription = "Joint",
                modifier = Modifier.size(48.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "${m.get("login.title")} · ${state.serverInfo?.name().orEmpty()}",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = state.serverAddress?.typed().orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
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
            modifier = Modifier
                .fillMaxWidth()
                .testTag("usernameInput"),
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
            modifier = Modifier
                .fillMaxWidth()
                .testTag("passwordInput"),
        )
        if (inviteRequired) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = invite,
                onValueChange = { invite = it },
                label = { Text(m.get("login.inviteCode")) },
                placeholder = { Text(m.get("login.invitePrompt")) },
                singleLine = true,
                enabled = !state.authBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inviteCodeInput"),
            )
        }
        if (closed) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = m.get("login.registrationClosed"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (state.authError != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = state.authError,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("authError"),
            )
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = { session.authenticate(username, password, register = false) },
            enabled = !state.authBusy,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("loginButton"),
        ) {
            Text(if (state.authBusy) m.get("login.wait") else m.get("login.logIn"))
        }
        if (!closed) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { session.authenticate(username, password, register = true, invite = invite) },
                enabled = !state.authBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("registerButton"),
            ) {
                Text(m.get("login.register"))
            }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = session::backToServer,
            enabled = !state.authBusy,
            modifier = Modifier.testTag("otherServerButton"),
        ) {
            Text(m.get("login.otherServer"))
        }
    }
}

@Composable
private fun SettingsScreen(state: JointUiState, session: JointSession) {
    val m = state.messages
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("settingsScreen"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = m.get("settings.language"),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.languageChoice == Messages.SYSTEM,
                    onClick = { session.setLanguage(Messages.SYSTEM) },
                    label = { Text(m.get("settings.language.system")) },
                    modifier = Modifier.testTag("lang_system"),
                )
                FilterChip(
                    selected = state.languageChoice == "en",
                    onClick = { session.setLanguage("en") },
                    label = { Text(m.get("settings.language.en")) },
                    modifier = Modifier.testTag("lang_en"),
                )
                FilterChip(
                    selected = state.languageChoice == "ru",
                    onClick = { session.setLanguage("ru") },
                    label = { Text(m.get("settings.language.ru")) },
                    modifier = Modifier.testTag("lang_ru"),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = m.get("settings.theme"),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.themeChoice == ThemeModes.SYSTEM,
                    onClick = { session.setTheme(ThemeModes.SYSTEM) },
                    label = { Text(m.get("settings.theme.system")) },
                    modifier = Modifier.testTag("theme_system"),
                )
                FilterChip(
                    selected = state.themeChoice == ThemeModes.LIGHT,
                    onClick = { session.setTheme(ThemeModes.LIGHT) },
                    label = { Text(m.get("settings.theme.light")) },
                    modifier = Modifier.testTag("theme_light"),
                )
                FilterChip(
                    selected = state.themeChoice == ThemeModes.DARK,
                    onClick = { session.setTheme(ThemeModes.DARK) },
                    label = { Text(m.get("settings.theme.dark")) },
                    modifier = Modifier.testTag("theme_dark"),
                )
            }
        }

        if (state.signedIn && state.serverAddress != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = m.get("settings.account"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = m.get("settings.accountLine", state.username, state.serverAddress.toString()),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.testTag("settingsAccountLine"),
                    )
                    Text(
                        text = m.get("settings.logoutHint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = m.get("trust.settings.title"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = state.serverFingerprint?.let { Fingerprints.display(it) }
                            ?: m.get("trust.settings.none"),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = if (state.serverFingerprint != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        modifier = Modifier.testTag("settingsFingerprint"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = session::addAccountOnCurrentServer,
                            modifier = Modifier.testTag("addAccountButton"),
                        ) {
                            Text(m.get("accounts.otherAccount"))
                        }
                        OutlinedButton(
                            onClick = session::backToServer,
                            modifier = Modifier.testTag("switchServerButton"),
                        ) {
                            Text(m.get("settings.switchAccount"))
                        }
                    }
                    Button(
                        onClick = session::logout,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("logoutButton"),
                    ) {
                        Text(m.get("settings.logout"))
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = m.get("settings.version"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = m.buildText(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
            .imePadding()
            .testTag("chatScreen"),
    ) {
        ConnectionStatusBar(state = state, session = session)

        if (state.serverAddress?.secure() == false) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("unencryptedBadge"),
            ) {
                Text(
                    text = m.get("trust.badge.http"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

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
                MaterialTheme.colorScheme.primaryContainer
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
