package aftermath.skin;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Minecraft Java status ping (the same endpoint used by the multiplayer list). */
final class ServerStatus {
    private static final int TIMEOUT = 3500;
    private static final int MAX_PACKET = 1024 * 1024;
    private static final Pattern PROTOCOL = Pattern.compile("\"protocol\"\\s*:\\s*(-?\\d+)");
    private static final Pattern ONLINE = Pattern.compile("\"online\"\\s*:\\s*(\\d+)");
    private static final Pattern MAX = Pattern.compile("\"max\"\\s*:\\s*(\\d+)");

    final int online, capacity;
    final long latency;

    private ServerStatus(int online, int capacity, long latency) {
        this.online = online;
        this.capacity = capacity;
        this.latency = latency;
    }

    static ServerStatus query(String address) throws IOException, URISyntaxException {
        URI uri = new URI("minecraft://" + address.trim());
        String host = uri.getHost();
        int port = uri.getPort() == -1 ? 25565 : uri.getPort();
        if (host == null || uri.getUserInfo() != null || uri.getQuery() != null ||
                uri.getFragment() != null || !uri.getPath().isEmpty() || port < 1 || port > 65535)
            throw new IOException("Некорректный адрес сервера");
        byte[] hostBytes = host.getBytes(StandardCharsets.UTF_8);
        if (hostBytes.length > 255) throw new IOException("Слишком длинный адрес сервера");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream handshake = new DataOutputStream(bytes);
        writeVarInt(handshake, 0);
        writeVarInt(handshake, 763); // Minecraft 1.20.1
        writeVarInt(handshake, hostBytes.length);
        handshake.write(hostBytes);
        handshake.writeShort(port);
        writeVarInt(handshake, 1); // STATUS, no login

        long started = System.nanoTime();
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), TIMEOUT);
            socket.setSoTimeout(TIMEOUT);
            DataOutputStream output = new DataOutputStream(socket.getOutputStream());
            writeVarInt(output, bytes.size());
            bytes.writeTo(output);
            output.writeByte(1);
            output.writeByte(0);
            output.flush();

            DataInputStream input = new DataInputStream(socket.getInputStream());
            int packetLength = readVarInt(input);
            if (packetLength < 3 || packetLength > MAX_PACKET) throw new IOException("Некорректный пакет статуса");
            // Read with a total deadline, even if a server sends data very slowly.
            byte[] packet = new byte[packetLength];
            long deadline = System.nanoTime() + TIMEOUT * 1_000_000L;
            for (int offset = 0; offset < packet.length;) {
                long remaining = (deadline - System.nanoTime()) / 1_000_000L;
                if (remaining <= 0) throw new SocketTimeoutException("Ожидание статуса сервера");
                socket.setSoTimeout((int) remaining);
                int count = input.read(packet, offset, packet.length - offset);
                if (count < 0) throw new EOFException("Сервер закрыл соединение");
                offset += count;
            }
            DataInputStream body = new DataInputStream(new ByteArrayInputStream(packet));
            if (readVarInt(body) != 0) throw new IOException("Неизвестный пакет статуса");
            int length = readVarInt(body);
            if (length <= 0 || length != body.available()) throw new IOException("Некорректная длина статуса");
            byte[] jsonBytes = new byte[length];
            body.readFully(jsonBytes);
            String json = new String(jsonBytes, StandardCharsets.UTF_8).trim();
            if (!json.startsWith("{") || !json.endsWith("}") || !PROTOCOL.matcher(json).find())
                throw new IOException("Minecraft не вернул статус");
            return new ServerStatus(number(ONLINE, json), number(MAX, json),
                    (System.nanoTime() - started) / 1_000_000L);
        }
    }

    private static int number(Pattern pattern, String json) {
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) return -1;
        try { return Integer.parseInt(matcher.group(1)); }
        catch (NumberFormatException invalid) { return -1; }
    }

    static void writeVarInt(DataOutputStream output, int value) throws IOException {
        while ((value & ~127) != 0) {
            output.writeByte((value & 127) | 128);
            value >>>= 7;
        }
        output.writeByte(value);
    }

    static int readVarInt(DataInputStream input) throws IOException {
        int result = 0;
        for (int shift = 0; shift < 35; shift += 7) {
            int value = input.readUnsignedByte();
            if (shift == 28 && (value & 240) != 0) throw new IOException("Некорректный VarInt");
            result |= (value & 127) << shift;
            if ((value & 128) == 0) return result;
        }
        throw new IOException("Некорректный VarInt");
    }
}
