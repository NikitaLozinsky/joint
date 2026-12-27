package org.milk13.joint.client.texts;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.ConnectionProblem;
import org.milk13.joint.client.core.Disconnect;
import org.milk13.joint.protocol.ErrorCodes;

class MessagesTest {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\d+}");

    private final Messages english = Messages.forChoice("en");
    private final Messages russian = Messages.forChoice("ru");

    @Test
    void bothLanguagesHaveTheSameKeysAndPlaceholders() throws IOException {
        Properties en = load("messages.properties");
        Properties ru = load("messages_ru.properties");

        assertThat(ru.stringPropertyNames()).as("keys of the Russian file").isEqualTo(en.stringPropertyNames());
        for (String key : en.stringPropertyNames()) {
            assertThat(placeholders(ru.getProperty(key))).as("placeholders of %s", key)
                    .isEqualTo(placeholders(en.getProperty(key)));
            assertThat(ru.getProperty(key)).as("text of %s", key).isNotBlank();
            if (!placeholders(en.getProperty(key)).isEmpty()) {
                // MessageFormat would swallow a single apostrophe and everything quoted by it.
                assertThat(en.getProperty(key) + ru.getProperty(key)).as("apostrophe in %s", key).doesNotContain("'");
            }
        }
    }

    @Test
    void choosesTheLanguageAndNeverFallsBackToTheSystemLanguage() {
        assertThat(english.get("login.password")).isEqualTo("Password");
        assertThat(russian.get("login.password")).isEqualTo("Пароль");
        assertThat(english.language()).isEqualTo("en");
        assertThat(russian.language()).isEqualTo("ru");

        Locale before = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("ru-RU"));
            assertThat(Messages.forChoice(Messages.SYSTEM).get("login.password")).isEqualTo("Пароль");
            assertThat(Messages.forChoice("en").get("login.password")).as("explicit English on a Russian system")
                    .isEqualTo("Password");
            Locale.setDefault(Locale.GERMANY);
            assertThat(Messages.forChoice(Messages.SYSTEM).language()).as("other systems get English").isEqualTo("en");
            assertThat(Messages.forChoice(null).language()).isEqualTo("en");
        } finally {
            Locale.setDefault(before);
        }
    }

    @Test
    void insertsArgumentsAsPlainText() {
        assertThat(english.get("server.unreachable", "localhost:27346", "Connection refused"))
                .isEqualTo("Cannot reach localhost:27346: Connection refused");
        assertThat(english.get("server.version", "lab:18080", 1, 2)).contains("version 1,").contains("version 2.");
        assertThat(russian.get("tui.searching", 12345L)).as("no digit grouping").contains("(12345 с)");
        assertThat(english.get("no.such.key")).isEqualTo("!no.such.key!");
    }

    @Test
    void countsNounsByTheRulesOfTheLanguage() {
        assertThat(english.plural("members", 1)).isEqualTo("1 member");
        assertThat(english.plural("members", 2)).isEqualTo("2 members");
        assertThat(english.plural("members", 11)).isEqualTo("11 members");
        assertThat(russian.plural("members", 1)).isEqualTo("1 участник");
        assertThat(russian.plural("members", 3)).isEqualTo("3 участника");
        assertThat(russian.plural("members", 5)).isEqualTo("5 участников");
        assertThat(russian.plural("members", 11)).isEqualTo("11 участников");
        assertThat(russian.plural("members", 21)).isEqualTo("21 участник");
        assertThat(russian.plural("members", 112)).isEqualTo("112 участников");
        assertThat(russian.plural("unread", 22)).isEqualTo("22 непрочитанных сообщения");
    }

    @Test
    void translatesErrorCodesAndKeepsUsefulDetails() {
        assertThat(russian.error(ErrorCodes.FORBIDDEN, "You are not a member of this chat"))
                .isEqualTo("У вас нет прав на это действие");
        assertThat(russian.error(ErrorCodes.BAD_REQUEST, "Message text must not be empty"))
                .isEqualTo("Запрос отклонён (Message text must not be empty)");
        assertThat(english.error("some_new_code", "Explained by the server")).isEqualTo("Explained by the server");
        assertThat(english.error("some_new_code", null)).isEqualTo("Unknown error");
        assertThat(english.error("some_new_code", "\u2003")).isEqualTo("Unknown error");
        assertThat(russian.error(new ApiException(ErrorCodes.USERNAME_TAKEN, "Username is already taken")))
                .isEqualTo("Это имя пользователя уже занято");
        assertThat(english.error(new java.util.concurrent.ExecutionException(new IOException("Connection refused"))))
                .isEqualTo("Cannot reach the server: Connection refused");
    }

    @Test
    void everyConnectionProblemAndErrorCodeHasAText() {
        for (ConnectionProblem problem : ConnectionProblem.values()) {
            assertThat(english.problem(problem)).doesNotStartWith("!");
            assertThat(russian.problem(problem)).doesNotStartWith("!");
        }
        assertThat(russian.problem(new Disconnect(ConnectionProblem.NO_ANSWER, "no pong for 10 s")))
                .isEqualTo("Сервер не отвечает (no pong for 10 s)");
        assertThat(english.problem(new Disconnect(ConnectionProblem.NO_ANSWER, "\u2003")))
                .isEqualTo(english.problem(ConnectionProblem.NO_ANSWER));
        assertThat(english.problem((Disconnect) null)).isEqualTo("Not connected");
        for (String code : new String[] {ErrorCodes.BAD_REQUEST, ErrorCodes.UNAUTHORIZED, ErrorCodes.FORBIDDEN,
                ErrorCodes.NOT_FOUND, ErrorCodes.USERNAME_TAKEN, ErrorCodes.RATE_LIMITED, ErrorCodes.TOO_LARGE, ErrorCodes.INTERNAL_ERROR}) {
            assertThat(english.has("error." + code)).as(code).isTrue();
        }
    }

    private static Properties load(String name) throws IOException {
        Properties properties = new Properties();
        try (InputStream in = Messages.class.getResourceAsStream(name);
             Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }

    private static Set<String> placeholders(String text) {
        Set<String> found = new TreeSet<>();
        Matcher matcher = PLACEHOLDER.matcher(text);
        while (matcher.find()) {
            found.add(matcher.group());
        }
        return found;
    }
    @org.junit.jupiter.api.Test
    void discoveryExplainsTheActualReportAndEveryEntryModeInBothLanguages() {
        var result = new org.milk13.joint.client.core.ServerDiscovery.Result(java.util.List.of(),
                java.util.List.of(new org.milk13.joint.client.core.ServerDiscovery.InterfaceReport("wifi", "10.0.0.2",
                        java.util.List.of(), java.util.List.of(), "blocked")), java.util.List.of(), java.util.List.of());
        for (String language : java.util.List.of("en", "ru")) {
            var messages = Messages.forChoice(language);
            assertThat(messages.discoverySummary(result, false)).contains(messages.get("discovery.scanOff"),
                    messages.get("discovery.announcementsUnavailable"), messages.get("discovery.reportCounts", 0, 1));
            assertThat(messages.discoverySummary(result, true)).doesNotContain(messages.get("discovery.scanOff"));
            for (String mode : java.util.List.of("open", "approval", "invite", "closed", "future"))
                assertThat(messages.discoveryRegistration(mode)).doesNotContain("!").isNotBlank();
        }
    }

}
