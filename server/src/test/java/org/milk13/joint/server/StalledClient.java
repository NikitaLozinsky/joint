package org.milk13.joint.server;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import org.milk13.joint.protocol.JsonCodec;
import org.milk13.joint.protocol.message.AuthPayload;
import org.milk13.joint.protocol.message.Envelope;

/**
 * A WebSocket client that logs in and then never reads again, like a client on a stalled
 * network or a frozen device. Written with a raw socket (RFC 6455) because normal clients
 * always keep reading.
 */
final class StalledClient implements AutoCloseable {

    private final Socket socket;

    private StalledClient(Socket socket) {
        this.socket = socket;
    }

    static StalledClient connect(int port, String token) throws IOException {
        Socket socket = new Socket();
        // A tiny receive buffer: the client's side of the connection fills up quickly.
        socket.setReceiveBufferSize(1024);
        socket.connect(new java.net.InetSocketAddress(InetAddress.getLoopbackAddress(), port));
        OutputStream out = socket.getOutputStream();
        String key = Base64.getEncoder().encodeToString("stalled-client-1".getBytes(StandardCharsets.US_ASCII));
        out.write(("GET /ws HTTP/1.1\r\nHost: localhost\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
                + "Sec-WebSocket-Key: " + key + "\r\nSec-WebSocket-Version: 13\r\n\r\n")
                .getBytes(StandardCharsets.US_ASCII));
        out.flush();
        readHandshakeResponse(socket.getInputStream());

        if (token != null) {
            String auth = new JsonCodec().encode(Envelope.of(new AuthPayload(token)));
            out.write(maskedTextFrame(auth));
            out.flush();
        }
        return new StalledClient(socket);
    }

    /**
     * Starts reading again and returns true if the server has closed the connection within the
     * timeout (all still-buffered messages are skipped).
     */
    boolean serverClosedWithin(java.time.Duration timeout) throws IOException {
        socket.setSoTimeout((int) timeout.toMillis());
        InputStream in = socket.getInputStream();
        byte[] buffer = new byte[64 * 1024];
        long deadline = System.nanoTime() + timeout.toNanos();
        try {
            while (System.nanoTime() < deadline) {
                if (in.read(buffer) == -1) {
                    return true;
                }
            }
            return false;
        } catch (java.net.SocketTimeoutException e) {
            return false;
        } catch (java.net.SocketException e) {
            return true; // connection reset by the server
        }
    }

    /** Reads one small, unmasked server frame without automatically responding to ping. */
    record Frame(int opcode, byte[] payload) {}

    Frame nextFrame(Duration timeout) throws IOException {
        socket.setSoTimeout(Math.toIntExact(timeout.toMillis()));
        DataInputStream in = new DataInputStream(socket.getInputStream());
        int header = in.readUnsignedByte();
        int length = in.readUnsignedByte();
        if ((header & 0xf0) != 0x80 || length >= 127) {
            throw new IOException("Expected a small, final server frame");
        }
        byte[] payload = new byte[length == 126 ? in.readUnsignedShort() : length];
        in.readFully(payload);
        return new Frame(header & 15, payload);
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }

    private static void readHandshakeResponse(InputStream in) throws IOException {
        // The response ends with an empty line: \r\n\r\n.
        int matched = 0;
        byte[] end = {'\r', '\n', '\r', '\n'};
        while (matched < end.length) {
            int c = in.read();
            if (c == -1) {
                throw new IOException("Connection closed during the handshake");
            }
            matched = (c == end[matched]) ? matched + 1 : (c == '\r' ? 1 : 0);
        }
    }

    /** Client-to-server frames must be masked (RFC 6455, section 5.3). */
    private static byte[] maskedTextFrame(String text) {
        byte[] payload = text.getBytes(StandardCharsets.UTF_8);
        byte[] mask = {1, 2, 3, 4};
        ByteArrayOutputStream frame = new ByteArrayOutputStream();
        frame.write(0x81); // FIN + text
        if (payload.length < 126) {
            frame.write(0x80 | payload.length);
        } else {
            frame.write(0x80 | 126);
            frame.write(payload.length >> 8);
            frame.write(payload.length);
        }
        frame.writeBytes(mask);
        for (int i = 0; i < payload.length; i++) {
            frame.write(payload[i] ^ mask[i % 4]);
        }
        return frame.toByteArray();
    }
}
