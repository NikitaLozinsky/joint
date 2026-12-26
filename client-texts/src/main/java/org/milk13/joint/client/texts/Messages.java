package org.milk13.joint.client.texts;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.Properties;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.ConnectionProblem;
import org.milk13.joint.client.core.Disconnect;
import org.milk13.joint.protocol.BuildInfo;

/**
 * The texts of the desktop and terminal clients, in English and Russian
 * ({@code messages.properties} and {@code messages_ru.properties} next to this class).
 *
 * <p>The language is the user's saved choice, or with {@code "system"} the language of the
 * operating system: Russian if that is the system language, otherwise English. Error codes of
 * the server ({@link org.milk13.joint.protocol.ErrorCodes}) stay the same in every language;
 * only what the user reads is translated, see {@link #error}.
 */
public final class Messages {

    /** Follow the operating system's language. */
    public static final String SYSTEM = "system";

    private static final Properties ENGLISH = load("messages.properties", null);
    private static final Properties RUSSIAN = load("messages_ru.properties", ENGLISH);

    private final String language;
    private final Locale locale;
    private final Properties texts;

    private Messages(String language) {
        this.language = language;
        this.locale = "ru".equals(language) ? Locale.forLanguageTag("ru") : Locale.ENGLISH;
        this.texts = "ru".equals(language) ? RUSSIAN : ENGLISH;
    }

    private static Properties load(String name, Properties defaults) {
        InputStream input = Messages.class.getResourceAsStream(name);
        if (input == null) {
            throw new MissingResourceException("Missing text resource " + name, Messages.class.getName(), name);
        }
        Properties properties = new Properties(defaults);
        try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read text resource " + name, e);
        }
        return properties;
    }

    /**
     * @param choice {@code "en"}, {@code "ru"}, or anything else (for example
     *               {@link #SYSTEM}) for the language of the operating system
     */
    public static Messages forChoice(String choice) {
        if ("en".equals(choice) || "ru".equals(choice)) {
            return new Messages(choice);
        }
        return new Messages(systemLanguage());
    }

    /** {@code "ru"} if the operating system is set to Russian, otherwise {@code "en"}. */
    public static String systemLanguage() {
        return "ru".equals(Locale.getDefault().getLanguage()) ? "ru" : "en";
    }

    /** {@code "en"} or {@code "ru"}: the language these texts are in. */
    public String language() {
        return language;
    }

    public Locale locale() {
        return locale;
    }

    /** "0.7.1 · build 61 · 47357e5 (2026-11-19)": which build is running (BuildInfo). */
    public String buildText() {
        BuildInfo build = BuildInfo.current();
        if (!build.known()) {
            return build.version();
        }
        return get("app.build", build.version(), build.build(), build.commit(), build.date());
    }

    /** "Version 0.7.1 · build 61 · 47357e5 (2026-11-19)", for the start screens. */
    public String buildVersion() {
        return get("app.version", buildText());
    }

    /**
     * The text for a key; {@code {0}}, {@code {1}}, ... in it are replaced by the arguments.
     * A missing key is shown as {@code !key!}, so that it is noticed and nothing crashes.
     */
    public String get(String key, Object... arguments) {
        String pattern = texts.getProperty(key);
        if (pattern == null) {
            return "!" + key + "!";
        }
        if (arguments.length == 0) {
            return pattern;
        }
        // Arguments are inserted as plain text: no digit grouping for ports, ids and counters.
        Object[] texts = new Object[arguments.length];
        for (int i = 0; i < arguments.length; i++) {
            texts[i] = String.valueOf(arguments[i]);
        }
        return new MessageFormat(pattern, locale).format(texts);
    }

    /** Human explanation of the actual discovery report; raw method diagnostics stay available separately. */
    public String discoverySummary(org.milk13.joint.client.core.ServerDiscovery.Result result, boolean subnetScan) {
        StringBuilder text = new StringBuilder(get("discovery.help"));
        if (!subnetScan) text.append("\n\n").append(get("discovery.scanOff"));
        if (result != null) {
            if (result.interfaces().isEmpty()) text.append("\n\n").append(get("discovery.noInterfaces"));
            else if (result.interfaces().stream().anyMatch(report -> report.error() != null))
                text.append("\n\n").append(get("discovery.announcementsUnavailable"));
            text.append("\n\n").append(get("discovery.reportCounts", result.servers().size(), result.interfaces().size()));
        }
        return text.toString();
    }

    public String discoveryRegistration(String mode) {
        return get("discovery.registration." + ("open".equals(mode) || "approval".equals(mode)
                || "invite".equals(mode) || "closed".equals(mode) ? mode : "unknown"));
    }

    public boolean has(String key) {
        return texts.getProperty(key) != null;
    }

    /**
     * A counted noun: chooses between the keys {@code base.one}, {@code base.few} and
     * {@code base.many} by the rules of the language (English: 1 member, 2 members; Russian:
     * 1 участник, 2 участника, 5 участников). The count is argument {@code {0}}.
     */
    public String plural(String base, int count) {
        String form;
        if ("ru".equals(language)) {
            int lastTwo = Math.abs(count) % 100;
            int last = lastTwo % 10;
            if (last == 1 && lastTwo != 11) {
                form = "one";
            } else if (last >= 2 && last <= 4 && (lastTwo < 12 || lastTwo > 14)) {
                form = "few";
            } else {
                form = "many";
            }
        } else {
            form = Math.abs(count) == 1 ? "one" : "many";
        }
        return get(base + "." + form, count);
    }

    /**
     * What to tell the user about an error the server reported.
     *
     * @param code     one of {@link org.milk13.joint.protocol.ErrorCodes}, or a client-side code
     *                 such as {@code offline}
     * @param fallback the server's English message, shown for codes without a translation and
     *                 for {@code bad_request}, whose message says what exactly is wrong
     */
    public String error(String code, String fallback) {
        String key = "error." + code;
        if (code != null && has(key)) {
            String text = get(key);
            boolean addDetail = "bad_request".equals(code) || "not_found".equals(code);
            return addDetail && hasText(fallback) ? text + " (" + fallback + ")" : text;
        }
        return hasText(fallback) ? fallback : get("error.unknown");
    }

    /** {@link #error} for an exception of a request: the server's refusal or a network problem. */
    public String error(Throwable failure) {
        Throwable cause = failure;
        while (cause.getCause() != null && !(cause instanceof ApiException)
                && (cause instanceof java.util.concurrent.CompletionException
                || cause instanceof java.util.concurrent.ExecutionException)) {
            cause = cause.getCause();
        }
        if (cause instanceof ApiException api) {
            return error(api.code(), api.getMessage());
        }
        String detail = cause.getMessage() != null ? cause.getMessage() : cause.getClass().getSimpleName();
        return get("error.network", detail);
    }

    /** Why there is no connection, for example "Connection lost". */
    public String problem(ConnectionProblem problem) {
        return get("problem." + problem.name());
    }

    /** {@link #problem(ConnectionProblem)} followed by the technical detail in brackets. */
    public String problem(Disconnect disconnect) {
        if (disconnect == null) {
            return get("problem.none");
        }
        String text = problem(disconnect.problem());
        return hasText(disconnect.detail()) ? text + " (" + disconnect.detail() + ")" : text;
    }

    private static boolean hasText(String text) {
        return text != null && text.codePoints().anyMatch(cp -> !Character.isWhitespace(cp));
    }
}
