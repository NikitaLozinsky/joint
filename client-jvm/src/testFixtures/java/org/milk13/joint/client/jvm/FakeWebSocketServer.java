package org.milk13.joint.client.jvm;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.milk13.joint.client.core.ServerAddress;

/**
 * A minimal WebSocket server for tests (RFC 6455, text frames only). It accepts one connection
 * on localhost, completes the handshake and then runs a script, so tests can make the "server"
 * misbehave in ways the real server never does (invalid JSON, closing at once, ...).
 */
public final class FakeWebSocketServer implements AutoCloseable {

    /** What the fake server does after the handshake. */
    public interface Script {
        void run(Connection connection) throws Exception;
    }

    private static final String WEBSOCKET_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";

    private final ServerSocket serverSocket;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final Future<?> task;
    private volatile Socket activeSocket;
    private volatile boolean closing;

    public FakeWebSocketServer(Script script) throws IOException {
        serverSocket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
        task = executor.submit(() -> {
            try (Socket socket = serverSocket.accept()) {
                activeSocket = socket;
                if (closing) {
                    return null;
                }
                socket.setSoTimeout(5000);
                Connection connection = new Connection(socket);
                connection.handshake();
                script.run(connection);
            } catch (SocketException e) {
                if (!closing) {
                    throw e;
                }
            }
            return null;
        });
    }

    public ServerAddress address() {
        return new ServerAddress("fake", "127.0.0.1", serverSocket.getLocalPort());
    }

    @Override
    public void close() throws IOException {
        closing = true;
        serverSocket.close();
        Socket socket = activeSocket;
        if (socket != null) {
            socket.close();
        }
        executor.shutdownNow();
        try {
            task.get(3, TimeUnit.SECONDS);
            if (!executor.awaitTermination(3, TimeUnit.SECONDS)) {
                throw new IOException("Fake WebSocket server did not stop");
            }
        } catch (ExecutionException e) {
            throw new IOException("Fake WebSocket script failed", e.getCause());
        } catch (TimeoutException e) {
            throw new IOException("Fake WebSocket script did not stop", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted stopping fake WebSocket server", e);
        }
    }

    /** The server side of one WebSocket connection. */
    public static final class Connection {

        private final Socket socket;
        private final DataInputStream in;
        private final OutputStream out;

        Connection(Socket socket) throws IOException {
            this.socket = socket;
            this.in = new DataInputStream(socket.getInputStream());
            this.out = socket.getOutputStream();
        }

        void handshake() throws IOException {
            String key = null;
            String line;
            while (!(line = readHttpLine(in)).isEmpty()) {
                if (line.toLowerCase().startsWith("sec-websocket-key:")) {
                    key = line.substring(line.indexOf(':') + 1).trim();
                }
            }
            String response = "HTTP/1.1 101 Switching Protocols\r\n"
                    + "Upgrade: websocket\r\nConnection: Upgrade\r\n"
                    + "Sec-WebSocket-Accept: " + acceptKey(key) + "\r\n\r\n";
            out.write(response.getBytes(StandardCharsets.US_ASCII));
            out.flush();
        }

        /** Reads one text message, including continuations (client frames are masked). */
        public String readText() throws IOException {
            ByteArrayOutputStream message = new ByteArrayOutputStream();
            boolean first = true;
            while (true) {
                int firstByte = in.readUnsignedByte();
                int opcode = firstByte & 0x0F;
                if (opcode != (first ? 1 : 0)) {
                    throw new IOException("Expected text/continuation frame, got opcode " + opcode);
                }
                int second = in.readUnsignedByte();
                long length = second & 0x7F;
                if (length == 126) {
                    length = in.readUnsignedShort();
                } else if (length == 127) {
                    length = in.readLong();
                }
                if (length < 0 || length > 1024 * 1024 - message.size()) {
                    throw new IOException("Test WebSocket message exceeds 1 MiB");
                }
                byte[] mask = new byte[4];
                if ((second & 0x80) == 0) {
                    throw new IOException("Client frame is not masked");
                }
                in.readFully(mask);
                byte[] payload = new byte[(int) length];
                in.readFully(payload);
                for (int i = 0; i < payload.length; i++) {
                    payload[i] ^= mask[i % 4];
                }
                message.write(payload);
                if ((firstByte & 0x80) != 0) {
                    return message.toString(StandardCharsets.UTF_8);
                }
                first = false;
            }
        }

        public void sendText(String text) throws IOException {
            sendFrame(0x81, text.getBytes(StandardCharsets.UTF_8));
        }

        /** Sends one text message split into two frames (text frame + continuation frame). */
        public void sendFragmentedText(String first, String second) throws IOException {
            sendFrame(0x01, first.getBytes(StandardCharsets.UTF_8));  // FIN=0, opcode 1 (text)
            sendFrame(0x80, second.getBytes(StandardCharsets.UTF_8)); // FIN=1, opcode 0 (continuation)
        }

        public void sendEmptyClose() throws IOException {
            sendFrame(0x88, new byte[0]);
        }

        public void sendClose(int code) throws IOException {
            sendFrame(0x88, new byte[] {(byte) (code >> 8), (byte) code});
        }

        /** Keeps the connection open until the client closes it (or the test ends). */
        public void waitForClientToClose() throws IOException {
            while (in.read() != -1) {
                // discard
            }
        }

        public void closeSocket() throws IOException {
            socket.close();
        }

        private void sendFrame(int firstByte, byte[] payload) throws IOException {
            ByteArrayOutputStream frame = new ByteArrayOutputStream();
            frame.write(firstByte);
            if (payload.length < 126) {
                frame.write(payload.length);
            } else {
                frame.write(126);
                frame.write(payload.length >> 8);
                frame.write(payload.length);
            }
            frame.write(payload);
            out.write(frame.toByteArray());
            out.flush();
        }

        private static String readHttpLine(InputStream in) throws IOException {
            StringBuilder line = new StringBuilder();
            int c;
            while ((c = in.read()) != -1 && c != '\n') {
                if (c != '\r') {
                    line.append((char) c);
                }
            }
            return line.toString();
        }

        private static String acceptKey(String key) {
            try {
                byte[] sha1 = MessageDigest.getInstance("SHA-1")
                        .digest((key + WEBSOCKET_GUID).getBytes(StandardCharsets.US_ASCII));
                return Base64.getEncoder().encodeToString(sha1);
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException(e);
            }
        }
    }
}
