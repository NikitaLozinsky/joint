package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import com.googlecode.lanterna.screen.TerminalScreen;
import com.googlecode.lanterna.terminal.Terminal;
import com.googlecode.lanterna.terminal.ansi.UnixLikeTerminal.CtrlCBehaviour;
import com.googlecode.lanterna.terminal.ansi.UnixTerminal;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Handler;
import java.util.logging.LogManager;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
import org.milk13.joint.client.core.Disconnect;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.ClientStore.Profile;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.jvm.ClientTransports;
import org.milk13.joint.client.jvm.ServerFollower;
import org.milk13.joint.client.okhttp.OkHttpTransport;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.client.texts.Messages;
import org.milk13.joint.protocol.api.AuthResponse;

/**
 * The terminal client in full-screen mode: a chat list on the left, the open chat on the right,
 * an input field at the bottom of it, and a line of key hints at the bottom of the screen.
 *
 * <p><b>Threads.</b> One UI thread (the one that calls {@link #run}) reads the keys, changes the
 * views and draws. Everything else (the {@link Messenger}'s events and the answers of requests)
 * is handed to it with {@link #post}, so the views need no locks. Each loop draws the whole
 * frame into Lanterna's back buffer; Lanterna then sends only the cells that changed.
 *
 * <p><b>Flow.</b> With one saved account the chats are shown at once, with several the saved
 * accounts are offered first (decision D10); without any, the server choice and the login come
 * first. F3 in the chats goes back to the saved accounts. Logging out removes only that account
 * and leads to the other saved accounts or, with none left, to the login; a session the server no
 * longer accepts leads to the login with the user name filled in. Leaving with Esc keeps the
 * session for the next start.
 */
public final class ScreenClient {

    /** Smaller than this, the screen shows only a note to enlarge the window. */
    static final int MIN_COLUMNS = 44;
    static final int MIN_ROWS = 12;
    private static final long TOAST_MILLIS = 4_000;
    private static final int MAX_CAPTURED_LOG = 64 * 1024;

    private record Toast(String text, Paint paint, long until) {
    }

    private final Screen screen;
    private final Canvas canvas;
    private final ClientStore store;
    private final org.milk13.joint.client.core.DiscoverySearch discovery;
    private final OkHttpTransport transport;
    private final boolean captureLog;
    private final BlockingQueue<Runnable> tasks = new LinkedBlockingQueue<>();
    private final ExecutorService background = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "joint-tui-request");
        thread.setDaemon(true);
        return thread;
    });
    private volatile Messages messages;

    // --- used only on the UI thread -----------------------------------------------------------
    private View base;
    private final Deque<View> dialogs = new ArrayDeque<>();
    private Toast toast;
    private boolean quit;
    private boolean redrawAll;
    private Messenger messenger;
    /** The account of {@link #messenger}. */
    private Profile profile;
    private ByteArrayOutputStream capturedLog;

    /**
     * @param terminal   the terminal to draw on: the real one ({@link #openTerminal()}) or, in
     *                   tests, a virtual one
     * @param captureLog whether warnings of libraries (written to the standard error stream)
     *                   are collected while the screen is shown, instead of being drawn over it
     */
    public ScreenClient(Terminal terminal, ClientStore store, Messages messages, boolean captureLog) throws IOException {
        this(terminal, store, messages, captureLog, new org.milk13.joint.client.core.ServerDiscovery());
    }

    ScreenClient(Terminal terminal, ClientStore store, Messages messages, boolean captureLog,
                 org.milk13.joint.client.core.DiscoverySearch discovery) throws IOException {
        this.discovery = discovery;
        this.screen = new TerminalScreen(terminal);
        this.canvas = new Canvas(screen);
        this.store = store;
        this.transport = ClientTransports.create(store);
        this.messages = messages;
        this.captureLog = captureLog;
    }

    /**
     * Whether the full-screen mode can run here: a real terminal on standard input and output,
     * a terminal type other than "dumb", and not Windows (Lanterna drives Unix terminals; on
     * Windows the line mode is used).
     */
    public static boolean available() {
        if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
            return false;
        }
        java.io.Console console = System.console();
        if (console == null) {
            return false;
        }
        // From Java 22 on, there may be a console object without a terminal behind it.
        try {
            Method isTerminal = java.io.Console.class.getMethod("isTerminal");
            if (!(Boolean) isTerminal.invoke(console)) {
                return false;
            }
        } catch (ReflectiveOperationException e) {
            // Java 21: a console exists only for a terminal
        }
        String term = System.getenv("TERM");
        return term != null && !term.isBlank() && !term.equals("dumb") && Files.exists(Path.of("/dev/tty"));
    }

    /** The terminal of this process, in UTF-8 whatever the locale says. */
    public static Terminal openTerminal() throws IOException {
        return new QuietTerminal(System.in, System.out, StandardCharsets.UTF_8);
    }

    /**
     * Shows the client until the user leaves (Esc, Ctrl+C, end of input).
     *
     * @param givenServer the server named on the command line, or {@code null}
     */
    public void run(ServerAddress givenServer) throws IOException {
        PrintStream originalError = System.err;
        try (transport) {
            try {
                openInitialView(givenServer);
                if (captureLog) captureLog();
                screen.startScreen();
                try {
                    loop();
                } finally {
                    screen.stopScreen();
                }
            } finally {
                if (captureLog) System.setErr(originalError);
                if (messenger != null) messenger.closeAndWait(3_000);
                if (base != null) base.closed();
            }
        } finally {
            background.shutdownNow();
        }
    }

    private void openInitialView(ServerAddress givenServer) {
        List<Profile> accounts = givenServer == null ? store.accounts() : store.accountsOn(givenServer);
        if (accounts.size() == 1) {
            continueWith(accounts.get(0));
        } else if (accounts.size() > 1) {
            showAccounts(null);
        } else {
            ServerView servers = new ServerView(this, givenServer == null);
            show(servers);
            if (givenServer != null) {
                servers.connect(givenServer);
            }
        }
    }

    /** What to print in the normal terminal after the screen has closed. */
    public String farewell() {
        Optional<Profile> last = store.lastAccount().filter(Profile::usable);
        String bye = last.isPresent()
                ? messages.get("screen.bye", last.get().username(), last.get().address())
                : messages.get("screen.byeSignedOut");
        String log = capturedLog == null ? "" : capturedLog.toString(StandardCharsets.UTF_8).strip();
        return log.isEmpty() ? bye : bye + "\n" + messages.get("screen.logFollows") + "\n" + log;
    }

    // --- the loop ------------------------------------------------------------------------------

    private void loop() throws IOException {
        boolean dirty = true;
        long nextTick = 0;
        while (!quit) {
            List<KeyStroke> keys = new ArrayList<>();
            KeyStroke key;
            while (keys.size() < 4096 && (key = screen.pollInput()) != null) {
                keys.add(key);
            }
            for (int i = 0; i < keys.size() && !quit; i++) {
                dispatch(keys.get(i), i + 1 < keys.size());
                dirty = true;
            }
            Runnable task;
            while (!quit && (task = tasks.poll()) != null) {
                task.run();
                dirty = true;
            }
            if (quit) {
                break;
            }
            TerminalSize resized = screen.doResizeIfNecessary();
            if (resized != null) {
                dirty = true;
                redrawAll = true;
            }
            long now = System.currentTimeMillis();
            if (now >= nextTick) {
                // Once a second: countdowns, the end of a toast, the date after midnight.
                dirty = true;
                nextTick = now + 1_000 - now % 1_000;
            }
            if (dirty) {
                draw();
                screen.refresh(redrawAll ? Screen.RefreshType.COMPLETE : Screen.RefreshType.DELTA);
                redrawAll = false;
                dirty = false;
            }
            if (keys.isEmpty()) {
                try {
                    Runnable waiting = tasks.poll(15, TimeUnit.MILLISECONDS);
                    if (waiting != null) {
                        waiting.run();
                        dirty = true;
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    quit = true;
                }
            }
        }
    }

    private void dispatch(KeyStroke key, boolean more) {
        if (key.getKeyType() == KeyType.EOF) {
            quit = true;
            return;
        }
        if (Keys.ctrl(key, 'c')) {
            quit = true;
            return;
        }
        if (Keys.plain(key, KeyType.F2)) {
            toggleLanguage();
            return;
        }
        View target = dialogs.isEmpty() ? base : dialogs.peekLast();
        if (target != null) {
            target.key(key, more);
        }
    }

    private void draw() {
        canvas.begin();
        int width = canvas.width();
        int height = canvas.height();
        if (width < MIN_COLUMNS || height < MIN_ROWS) {
            List<String> lines = Cells.wrap(messages.get("screen.tooSmall", MIN_COLUMNS, MIN_ROWS), Math.max(1, width - 2));
            int top = Math.max(0, (height - lines.size()) / 2);
            for (int i = 0; i < lines.size(); i++) {
                canvas.textCentered(0, top + i, width, lines.get(i), Paint.WARNING);
            }
            canvas.finish();
            return;
        }
        int rows = height - 1;
        if (base != null) {
            base.render(canvas, rows);
        }
        if (!dialogs.isEmpty()) {
            canvas.cursor(null);
            for (View dialog : dialogs) {
                dialog.render(canvas, rows);
            }
        }
        View top = dialogs.isEmpty() ? base : dialogs.peekLast();
        drawHints(rows, top == null ? List.of() : top.hints());
        canvas.finish();
    }

    /**
     * The bottom line: a toast if there is one, otherwise the key hints that fit. The last two
     * hints (help, leave) are always kept; the others are left out from the end.
     */
    private void drawHints(int row, List<View.Hint> hints) {
        int width = canvas.width();
        if (toast != null && System.currentTimeMillis() < toast.until()) {
            // A long note takes the row above as well (for the few seconds it is shown).
            List<String> lines = Cells.wrap(toast.text(), width - 2);
            if (lines.size() > 1) {
                canvas.fill(0, row - 1, width, 1, Paint.TEXT);
                canvas.text(1, row - 1, lines.get(0), toast.paint());
                canvas.text(1, row, Cells.fit(String.join(" ", lines.subList(1, lines.size())), width - 2), toast.paint());
            } else {
                canvas.text(1, row, lines.get(0), toast.paint());
            }
            return;
        }
        toast = null;
        // " │ " between the hints, or two spaces if that leaves fewer hints out.
        String separator = " │ ";
        List<View.Hint> shown = fitHints(hints, width - 2, separator.length());
        if (shown.size() < hints.size()) {
            List<View.Hint> tighter = fitHints(hints, width - 2, 2);
            if (tighter.size() > shown.size()) {
                shown = tighter;
                separator = "  ";
            }
        }
        int x = 1;
        for (View.Hint hint : shown) {
            if (x > 1) {
                x = canvas.text(x, row, separator, Paint.MUTED);
            }
            x = canvas.text(x, row, hint.keys(), Paint.KEY);
            x = canvas.text(x, row, " " + hint.action(), Paint.TEXT);
        }
    }

    /**
     * The hints that fit into {@code room} cells, in their order; one that does not fit is left
     * out and the next ones are tried. The last two (help, quit) are always kept.
     */
    static List<View.Hint> fitHints(List<View.Hint> hints, int room, int separator) {
        int kept = Math.min(2, hints.size());
        int keptWidth = 0;
        for (int i = hints.size() - kept; i < hints.size(); i++) {
            keptWidth += hintWidth(hints.get(i)) + separator;
        }
        List<View.Hint> shown = new ArrayList<>();
        int used = 0;
        for (int i = 0; i < hints.size(); i++) {
            View.Hint hint = hints.get(i);
            boolean last = i >= hints.size() - kept;
            int needed = hintWidth(hint) + (shown.isEmpty() ? 0 : separator);
            if (last) {
                if (used + needed <= room) {
                    shown.add(hint);
                    used += needed;
                }
                continue;
            }
            if (used + needed + keptWidth <= room) {
                shown.add(hint);
                used += needed;
            }
        }
        return shown;
    }

    private static int hintWidth(View.Hint hint) {
        return Cells.width(hint.keys()) + 1 + Cells.width(hint.action());
    }

    // --- for the views ---------------------------------------------------------------------------

    Messages messages() {
        return messages;
    }

    ClientStore store() {
        return store;
    }

    org.milk13.joint.client.core.DiscoverySearch discovery() { return discovery; }

    Transport transport() {
        return transport;
    }

    /** Runs a task on the UI thread soon; may be called from any thread. */
    void post(Runnable task) {
        tasks.add(task);
    }

    /** Runs blocking work (a request) on a background thread; the result is handed to the UI thread. */
    <T> java.util.concurrent.Future<?> background(Callable<T> work, Consumer<T> onResult, Consumer<Throwable> onFailure) {
        return background.submit(() -> {
            try {
                T result = work.call();
                post(() -> onResult.accept(result));
            } catch (Exception e) {
                post(() -> onFailure.accept(e));
            }
        });
    }

    /** Hands the outcome of an asynchronous request to the UI thread. */
    <T> void when(CompletableFuture<T> request, Consumer<T> onResult, Consumer<Throwable> onFailure) {
        request.whenComplete((result, failure) -> post(() -> {
            if (failure != null) {
                onFailure.accept(failure);
            } else {
                onResult.accept(result);
            }
        }));
    }

    /** A short note in the hint line for a few seconds. */
    void toast(String text, Paint paint) {
        toast = new Toast(text, paint, System.currentTimeMillis() + TOAST_MILLIS);
    }

    void info(String text) {
        toast(text, Paint.OK);
    }

    void error(String text) {
        toast(text, Paint.ERROR);
    }

    /** Replaces the screen (and closes all dialogs). */
    void show(View view) {
        while (!dialogs.isEmpty()) {
            dialogs.removeLast().closed();
        }
        if (base != null) {
            base.closed();
        }
        base = view;
        redrawAll = true;
    }

    void open(View dialog) {
        dialogs.addLast(dialog);
    }

    void close(View dialog) {
        if (dialogs.remove(dialog)) {
            dialog.closed();
        }
    }

    /** Closes the dialogs of a kind, for example when the user's role no longer allows them. */
    void closeDialogs(Class<? extends View> kind) {
        for (View dialog : new ArrayList<>(dialogs)) {
            if (kind.isInstance(dialog)) {
                close(dialog);
            }
        }
    }

    void quit() {
        quit = true;
    }

    void toggleLanguage() {
        setLanguage("ru".equals(messages.language()) ? "en" : "ru");
    }

    /** Switches the language at once and remembers it for the next start. */
    void setLanguage(String language) {
        store.saveSettings(store.settings().withLanguage(language));
        messages = Messages.forChoice(language);
        info(messages.get("tui.languageChanged"));
        redrawAll = true;
    }

    // --- sessions --------------------------------------------------------------------------------

    /** The server choice (after "other server" or when the saved server cannot be used). */
    void showServers() {
        closeSession();
        show(new ServerView(this, true));
    }

    /**
     * @param username the name to fill in (a saved account whose session has ended), or {@code null}
     * @param notice   why the login is shown, or {@code null}
     */
    void showLogin(ServerAddress server, String username, String notice) {
        closeSession();
        show(new LoginView(this, server, username, notice));
    }

    /** The saved accounts; with none, the server choice. The session shown until now stays saved. */
    void showAccounts(String notice) {
        closeSession();
        if (store.accounts().isEmpty()) {
            showServers();
        } else {
            show(new AccountsView(this, notice));
        }
    }

    /** A saved account: the chats without the password, or the login with its name if its session has ended. */
    void continueWith(Profile account) {
        if (!account.usable()) {
            showLogin(account.address(), account.username(), messages.get("login.sessionEnded"));
            return;
        }
        store.touch(account);
        startChat(account);
    }

    /** The login or registration succeeded: the account is saved (never the password) and the chats shown. */
    void loggedIn(ServerAddress server, AuthResponse response) {
        startChat(store.saveAccount(server, response.username(), response.token(), response.expiresAt()));
    }

    /** Connects with a saved account and shows the chats. */
    private void startChat(Profile account) {
        closeSession();
        ChatView view = new ChatView(this);
        SessionEvents events = new SessionEvents(view);
        Messenger next = ServerFollower.messenger(store, transport, account, events);
        events.owner = next;
        view.attach(next);
        messenger = next;
        profile = account;
        show(view);
        next.start();
    }

    /** Closes the connection of the shown account, if any; its session stays valid and saved. */
    private void closeSession() {
        Messenger current = messenger;
        messenger = null;
        profile = null;
        if (current != null) {
            current.close();
        }
    }

    /** The server no longer accepts the session: back to the login for the same server and user. */
    void sessionEnded(Messenger ended) {
        if (ended != messenger) {
            return;
        }
        Profile account = profile;
        closeSession();
        if (account != null) {
            store.forgetToken(account);
        }
        showLogin(ended.server(), ended.username(), messages.get("login.sessionEnded"));
    }

    /** Ends the session here and on the server and removes this account only; then the other accounts or the login. */
    void logout() {
        Messenger current = messenger;
        Profile account = profile;
        if (current == null) {
            return;
        }
        info(messages.get("login.wait"));
        messenger = null;
        profile = null;
        Runnable next = () -> {
            store.removeAccount(account);
            if (store.accounts().isEmpty()) {
                showLogin(current.server(), null, messages.get("tui.loggedOut"));
            } else {
                showAccounts(messages.get("accounts.loggedOut",
                        messages.get("accounts.row", account.server().name(), account.username())));
            }
        };
        // Messenger.logout() never fails; the session is ended locally in any case.
        when(current.logout(), done -> next.run(), failure -> next.run());
    }

    static boolean same(ServerAddress a, ServerAddress b) {
        return a.sameServer(b);
    }

    /**
     * Hands the messenger's events (its own thread) to the chat view on the UI thread. Events of a
     * messenger that is no longer the current one (after logging out) are dropped.
     */
    private final class SessionEvents implements Messenger.Listener {

        private final ChatView view;
        private volatile Messenger owner;

        SessionEvents(ChatView view) {
            this.view = view;
        }

        private void deliver(Runnable event) {
            post(() -> {
                if (owner != null && owner == messenger) {
                    event.run();
                }
            });
        }

        @Override
        public void onStateChanged(Messenger.State state, Disconnect problem) {
            deliver(() -> view.onStateChanged(state));
        }

        @Override
        public void onChatsChanged() {
            deliver(view::onChatsChanged);
        }

        @Override
        public void onMessagesChanged(long chatId) {
            // Wakes the UI thread up; the view reads the conversation when it draws.
            deliver(() -> view.onMessagesChanged(chatId));
        }

        @Override
        public void onRoleChanged() {
            deliver(view::onRoleChanged);
        }

        @Override
        public void onProblem(String code, String message) {
            deliver(() -> view.onProblem(code, message));
        }
    }

    // --- the terminal --------------------------------------------------------------------------

    /**
     * Collects what libraries write to the standard error stream (and to java.util.logging)
     * while the screen is shown; {@link #farewell()} prints it afterwards.
     */
    private void captureLog() {
        capturedLog = new ByteArrayOutputStream();
        OutputStream bounded = new OutputStream() {
            @Override
            public synchronized void write(int b) {
                if (capturedLog.size() < MAX_CAPTURED_LOG) {
                    capturedLog.write(b);
                }
            }

            @Override
            public synchronized void write(byte[] b, int off, int len) {
                int room = MAX_CAPTURED_LOG - capturedLog.size();
                if (room > 0) {
                    capturedLog.write(b, off, Math.min(len, room));
                }
            }
        };
        PrintStream stream = new PrintStream(bounded, true, StandardCharsets.UTF_8);
        System.setErr(stream);
        LogManager.getLogManager().reset();
        Handler handler = new Handler() {
            private final SimpleFormatter formatter = new SimpleFormatter();

            @Override
            public void publish(LogRecord record) {
                if (isLoggable(record)) {
                    stream.print(formatter.format(record));
                }
            }

            @Override
            public void flush() {
                stream.flush();
            }

            @Override
            public void close() {
                flush();
            }
        };
        handler.setLevel(java.util.logging.Level.WARNING);
        Logger.getLogger("").addHandler(handler);
    }

    /**
     * Lanterna's Unix terminal, with the keys that would otherwise stop or freeze the program
     * passed to it as keys: Ctrl+C (as Lanterna does), Ctrl+Z, Ctrl+\ and Ctrl+S/Ctrl+Q (flow
     * control). The terminal's own settings are restored when the program ends.
     *
     * <p>It also writes each drawn character as a whole: Lanterna 3.1.5 encodes a string one Java
     * {@code char} at a time, which turns an emoji (two chars, a surrogate pair) into "??".
     */
    private static final class QuietTerminal extends UnixTerminal {

        private final Charset charset;

        QuietTerminal(InputStream input, OutputStream output, Charset charset) throws IOException {
            super(input, output, charset, CtrlCBehaviour.TRAP);
            this.charset = charset;
            getInputDecoder().addProfile(() -> List.of(new ModifiedKeys()));
        }

        // Shift+Enter differs from Enter only with the kitty keyboard protocol (ModifiedKeys).
        @Override
        public void enterPrivateMode() throws IOException {
            super.enterPrivateMode();
            writeToTerminal(ModifiedKeys.ENABLE.getBytes(StandardCharsets.US_ASCII));
            flush();
        }

        @Override
        public void exitPrivateMode() throws IOException {
            writeToTerminal(ModifiedKeys.DISABLE.getBytes(StandardCharsets.US_ASCII));
            super.exitPrivateMode();
        }

        @Override
        public void putString(String string) throws IOException {
            StringBuilder printable = new StringBuilder(string.length());
            for (int i = 0; i < string.length(); i++) {
                char c = string.charAt(i);
                if (!Character.isISOControl(c)) {
                    printable.append(c);
                }
            }
            writeToTerminal(printable.toString().getBytes(charset));
        }

        @Override
        protected void keyStrokeSignalsEnabled(boolean enabled) throws IOException {
            super.keyStrokeSignalsEnabled(enabled);
            if (!enabled) {
                runSTTYCommand("-ixon", "susp", "undef", "quit", "undef");
            }
        }
    }
}
