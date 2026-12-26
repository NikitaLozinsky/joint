package org.milk13.joint.client.okhttp;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Proxy;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import javax.net.SocketFactory;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import org.milk13.joint.client.core.transport.HeartbeatTimeoutException;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.client.core.transport.WebSocketChannel;

/** Shared JVM/Android transport. Its owner must close it when the client session ends. */
public final class OkHttpTransport implements Transport, AutoCloseable {
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private final OkHttpClient client;
    private final Set<Channel> channels = ConcurrentHashMap.newKeySet();
    private final Set<okhttp3.Call> calls = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean closed = new AtomicBoolean();

    public OkHttpTransport() {
        this(Duration.ofSeconds(15), null, null);
    }

    /** OkHttp notices an unanswered ping within one to two intervals. */
    public OkHttpTransport(Duration pingInterval) {
        this(pingInterval, null, null);
    }

    /** Android may supply both facilities from the same selected Network. */
    public OkHttpTransport(SocketFactory sockets, Function<String, List<InetAddress>> names) {
        this(Duration.ofSeconds(15), sockets, names);
    }

    public OkHttpTransport(Duration pingInterval, SocketFactory sockets,
                           Function<String, List<InetAddress>> names) {
        if (pingInterval.toMillis() <= 0) throw new IllegalArgumentException("Positive ping interval required");
        OkHttpClient.Builder builder = new OkHttpClient.Builder()
                .proxy(Proxy.NO_PROXY)
                .followRedirects(false)
                .followSslRedirects(false)
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .pingInterval(pingInterval.toMillis(), TimeUnit.MILLISECONDS);
        if (sockets != null) builder.socketFactory(sockets);
        if (names != null) builder.dns(host -> names.apply(host));
        client = builder.build();
    }

    @Override
    public HttpResult request(String method, URI uri, Map<String, String> headers, String jsonBody, Duration timeout)
            throws IOException, InterruptedException {
        checkOpen();
        if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
        Request.Builder request = new Request.Builder().url(uri.toString());
        headers.forEach(request::header);
        RequestBody body = jsonBody == null ? null : RequestBody.create(jsonBody, JSON);
        if (body == null && "POST".equals(method)) body = RequestBody.create("", JSON);
        request.method(method, body);
        okhttp3.Call call;
        synchronized (this) {
            checkOpen();
            call = client.newCall(request.build());
            call.timeout().timeout(timeout.toMillis(), TimeUnit.MILLISECONDS);
            calls.add(call);
        }
        try (Response response = call.execute()) {
            return new HttpResult(response.code(), response.body().string());
        } finally {
            calls.remove(call);
        }
    }

    @Override
    public WebSocketChannel openWebSocket(URI uri, Duration timeout, WebSocketChannel.Listener listener)
            throws IOException, InterruptedException {
        checkOpen();
        Request request = new Request.Builder().url(uri.toString()).build();
        Channel channel = new Channel(listener);
        synchronized (this) {
            checkOpen();
            channels.add(channel);
            channel.socket = client.newWebSocket(request, channel.adapter);
        }
        try {
            if (!channel.opened.await(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                channel.abort();
                throw new IOException("Timed out opening WebSocket");
            }
        } catch (InterruptedException failure) {
            channel.abort();
            throw failure;
        }
        if (channel.openFailure != null) throw channel.openFailure;
        return channel;
    }

    private void checkOpen() throws IOException {
        if (closed.get()) throw new IOException("Transport is closed");
    }

    @Override
    public void close() {
        List<Channel> openChannels;
        List<okhttp3.Call> activeCalls;
        synchronized (this) {
            if (!closed.compareAndSet(false, true)) return;
            openChannels = new ArrayList<>(channels);
            activeCalls = new ArrayList<>(calls);
        }
        for (Channel channel : openChannels) channel.abort();
        for (okhttp3.Call call : activeCalls) call.cancel();
        client.dispatcher().cancelAll();
        client.dispatcher().executorService().shutdownNow();
        client.connectionPool().evictAll();
    }

    private final class Channel implements WebSocketChannel {
        private final WebSocketChannel.Listener listener;
        private final CountDownLatch opened = new CountDownLatch(1);
        private volatile IOException openFailure;
        private volatile WebSocket socket;
        private volatile boolean open;
        private boolean finished;

        Channel(WebSocketChannel.Listener listener) { this.listener = listener; }

        @Override
        public synchronized void send(String text) throws IOException {
            if (!open || !socket.send(text)) throw new IOException("WebSocket did not accept the message");
        }

        @Override
        public synchronized void close() {
            if (!open) return;
            open = false;
            if (!socket.close(1000, "bye")) abort();
        }

        @Override
        public synchronized void abort() {
            if (socket != null) socket.cancel();
            fail(new IOException("WebSocket aborted"));
        }

        @Override
        public boolean isOpen() { return open; }

        private synchronized void fail(Throwable error) {
            if (finished) return;
            finished = true;
            open = false;
            channels.remove(this);
            if (opened.getCount() != 0) {
                openFailure = error instanceof IOException io ? io : new IOException(error);
                opened.countDown();
            }
            listener.onFailure(error);
        }

        private final WebSocketListener adapter = new WebSocketListener() {
            @Override
            public void onOpen(WebSocket webSocket, Response response) {
                synchronized (Channel.this) {
                    if (finished) { webSocket.cancel(); return; }
                    socket = webSocket;
                    open = true;
                    opened.countDown();
                }
            }

            @Override
            public void onMessage(WebSocket webSocket, String text) {
                synchronized (Channel.this) {
                    if (!finished) listener.onText(text);
                }
            }

            @Override
            public void onClosing(WebSocket webSocket, int code, String reason) {
                synchronized (Channel.this) {
                    open = false;
                    webSocket.close(code == 1005 ? 1000 : code, reason);
                }
            }

            @Override
            public void onClosed(WebSocket webSocket, int code, String reason) {
                synchronized (Channel.this) {
                    if (finished) return;
                    finished = true;
                    open = false;
                    channels.remove(Channel.this);
                    listener.onClosed(code, reason);
                }
            }

            @Override
            public void onFailure(WebSocket webSocket, Throwable error, Response response) {
                if (opened.getCount() == 0 && error instanceof SocketTimeoutException
                        && error.getMessage() != null && error.getMessage().contains("ping")) {
                    error = new HeartbeatTimeoutException(error.getMessage());
                }
                fail(error);
            }
        };
    }
}
