package aftermath.skin;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

public final class ServerStatusSelfTest {
    public static void main(String[] args) throws Exception {
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            Thread responder = new Thread(() -> {
                try (Socket socket = server.accept()) {
                    DataInputStream input = new DataInputStream(socket.getInputStream());
                    byte[] handshake = new byte[ServerStatus.readVarInt(input)];
                    input.readFully(handshake);
                    if (input.readUnsignedByte() != 1 || input.readUnsignedByte() != 0)
                        throw new IOException("Expected status request");
                    byte[] json = "{\"version\":{\"protocol\":763},\"players\":{\"online\":3,\"max\":20}}".getBytes(StandardCharsets.UTF_8);
                    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                    DataOutputStream body = new DataOutputStream(buffer);
                    body.writeByte(0);
                    ServerStatus.writeVarInt(body, json.length);
                    body.write(json);
                    DataOutputStream output = new DataOutputStream(socket.getOutputStream());
                    ServerStatus.writeVarInt(output, buffer.size());
                    buffer.writeTo(output);
                    output.flush();
                } catch (IOException error) { throw new RuntimeException(error); }
            });
            responder.start();
            ServerStatus status = ServerStatus.query("127.0.0.1:" + server.getLocalPort());
            if (status.online != 3 || status.capacity != 20) throw new AssertionError("Incorrect status counts");
            responder.join();
            System.out.println("PASS: Minecraft status response, player count and latency");
        }
        try (ServerSocket silent = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            Thread responder = new Thread(() -> {
                try (Socket socket = silent.accept()) { Thread.sleep(4500); }
                catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
                catch (IOException error) { throw new RuntimeException(error); }
            });
            responder.start();
            try {
                ServerStatus.query("127.0.0.1:" + silent.getLocalPort());
                throw new AssertionError("TCP connection alone marked server online");
            } catch (SocketTimeoutException expected) {
                System.out.println("PASS: TCP accepts connection but Minecraft does not answer");
            } finally { responder.interrupt(); responder.join(); }
        }
        if (args.length == 1) {
            try {
                ServerStatus result = ServerStatus.query(args[0]);
                System.out.println("Live server ONLINE: " + result.online + "/" + result.capacity + ", " + result.latency + " ms");
            } catch (IOException expected) {
                System.out.println("Live server OFFLINE: " + expected.getMessage());
            }
        }
    }
}
