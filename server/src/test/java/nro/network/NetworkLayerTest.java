package nro.network;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkLayerTest {

    @Test
    void messageWritesAndReadsPrimitivesAccurately() throws IOException {
        byte[] payload;
        try (Message out = new Message(42)) {
            out.writer().writeByte(7);
            out.writer().writeShort(1234);
            out.writer().writeInt(987_654_321);
            out.writer().writeLong(123_456_789_012L);
            out.writer().writeUTF("Ngọc Rồng Bá Khí");
            payload = out.getData();
        }

        try (Message in = new Message((byte) 42, payload)) {
            assertEquals((byte) 42, in.command());
            assertEquals(7, in.reader().readByte());
            assertEquals(1234, in.reader().readShort());
            assertEquals(987_654_321, in.reader().readInt());
            assertEquals(123_456_789_012L, in.reader().readLong());
            assertEquals("Ngọc Rồng Bá Khí", in.reader().readUTF());
        }
    }

    @Test
    void sessionKeyHandshakeAndTwoWayXorRoundTripMatchesUnityClient() {
        byte[] raw = "NroBaKhiKey!2026".getBytes(StandardCharsets.UTF_8);
        SessionKey serverKey = new SessionKey(raw);

        byte[] wireEncoded = serverKey.encodeForHandshake();
        byte[] clientDecoded = SessionKey.decodeFromHandshake(wireEncoded);
        assertArrayEquals(raw, clientDecoded);

        SessionKey clientKey = new SessionKey(clientDecoded);
        byte[] plain = "Xin chao Ngoc Rong Ba Khi - test wrap around key length 1234567890!".getBytes(StandardCharsets.UTF_8);

        byte[] cipher = new byte[plain.length];
        for (int i = 0; i < plain.length; i++) {
            cipher[i] = serverKey.writeKey(plain[i]);
        }
        byte[] decrypted = new byte[plain.length];
        for (int i = 0; i < cipher.length; i++) {
            decrypted[i] = clientKey.readKey(cipher[i]);
        }
        assertArrayEquals(plain, decrypted);
    }

    @Test
    void encryptedFrameAndLargeCommandEncodingMatchClientProtocol() throws IOException {
        byte[] raw = new byte[]{11, 22, 33, 44, 55, 66, 77, 88};
        SessionKey senderKey = new SessionKey(raw);
        SessionKey receiverKey = new SessionKey(raw);

        // 1. Standard encrypted frame
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (Message out = new Message(-29)) {
            out.writer().writeUTF("hello");
            GameSession.writeFrame(new DataOutputStream(baos), out, senderKey, true);
        }
        try (Message in = GameSession.readFrame(
                new DataInputStream(new ByteArrayInputStream(baos.toByteArray())), receiverKey, true)) {
            assertEquals((byte) -29, in.command());
            assertEquals("hello", in.reader().readUTF());
        }

        // 2. Large command (cmd = 12, matching PRJ_2Tab_550K Session_ME.cs)
        assertTrue(SessionKey.isLargeCommand((byte) 12));
        assertTrue(SessionKey.isLargeCommand((byte) -32));
        assertFalse(SessionKey.isLargeCommand((byte) -29));

        ByteArrayOutputStream largeOut = new ByteArrayOutputStream();
        byte[] body = new byte[300];
        for (int i = 0; i < body.length; i++) {
            body[i] = (byte) (i & 0xFF);
        }
        try (Message out = new Message(12)) {
            out.writer().write(body);
            GameSession.writeFrame(new DataOutputStream(largeOut), out, senderKey, true);
        }

        // Decode exactly as Unity Session_ME.cs::readMessage2()
        DataInputStream dis = new DataInputStream(new ByteArrayInputStream(largeOut.toByteArray()));
        byte cmd = receiverKey.readKey(dis.readByte());
        assertEquals((byte) 12, cmd);
        int b1 = receiverKey.readKey(dis.readByte()) + 128;
        int b2 = receiverKey.readKey(dis.readByte()) + 128;
        int b3 = receiverKey.readKey(dis.readByte()) + 128;
        int decodedLen = (b3 * 256 + b2) * 256 + b1;
        assertEquals(300, decodedLen);

        byte[] decodedBody = new byte[decodedLen];
        dis.readFully(decodedBody);
        for (int i = 0; i < decodedBody.length; i++) {
            decodedBody[i] = receiverKey.readKey(decodedBody[i]);
        }
        assertArrayEquals(body, decodedBody);
    }

    @Test
    void sessionManagerEnforcesMaxPerIpAndMaxPlayers() {
        SessionManager manager = new SessionManager(2, 3);
        PacketDispatcher dispatcher = new PacketDispatcher();

        GameSession s1 = new GameSession(1, "10.0.0.1", SessionKey.generateRandom(), dispatcher);
        GameSession s2 = new GameSession(2, "10.0.0.1", SessionKey.generateRandom(), dispatcher);
        GameSession s3 = new GameSession(3, "10.0.0.1", SessionKey.generateRandom(), dispatcher);
        GameSession s4 = new GameSession(4, "10.0.0.2", SessionKey.generateRandom(), dispatcher);
        GameSession s5 = new GameSession(5, "10.0.0.3", SessionKey.generateRandom(), dispatcher);

        assertTrue(manager.tryRegister(s1));
        assertTrue(manager.tryRegister(s2));
        assertFalse(manager.tryRegister(s3)); // exceeds maxPerIp=2
        assertTrue(manager.tryRegister(s4));
        assertFalse(manager.tryRegister(s5)); // exceeds maxPlayers=3

        assertEquals(3, manager.activeCount());
        assertEquals(2, manager.countForIp("10.0.0.1"));

        manager.unregister(s1);
        assertEquals(2, manager.activeCount());
        assertEquals(1, manager.countForIp("10.0.0.1"));
        assertTrue(manager.tryRegister(s3));
    }

    @Test
    void packetDispatcherRoutesRegisteredCommandsSafely() {
        PacketDispatcher dispatcher = new PacketDispatcher();
        AtomicInteger hits = new AtomicInteger(0);
        AtomicReference<String> receivedText = new AtomicReference<>();

        dispatcher.register(-29, (session, msg) -> {
            hits.incrementAndGet();
            receivedText.set(msg.reader().readUTF());
        });

        GameSession session = new GameSession(10, "127.0.0.1", SessionKey.generateRandom(), dispatcher);

        byte[] payload;
        try (Message out = new Message(-29)) {
            out.writer().writeUTF("ping");
            payload = out.getData();
        } catch (IOException e) {
            throw new AssertionError(e);
        }

        try (Message in = new Message((byte) -29, payload)) {
            dispatcher.dispatch(session, in);
        }
        assertEquals(1, hits.get());
        assertEquals("ping", receivedText.get());

        // Unregistered cmd must not throw
        try (Message unknown = new Message((byte) 99, new byte[0])) {
            dispatcher.dispatch(session, unknown);
        }
        assertEquals(1, hits.get());
    }

    @Test
    void rejectsSendBeforeHandshakeAndOversizedUnencryptedFrame() {
        PacketDispatcher dispatcher = new PacketDispatcher();
        GameSession detached = new GameSession(99, "127.0.0.1", SessionKey.generateRandom(), dispatcher);
        assertFalse(detached.sendMessage(new Message(10)));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Message oversized = new Message(-27)) {
            oversized.writer().write(new byte[256]);
            assertThrows(IOException.class, () ->
                    GameSession.writeFrame(new DataOutputStream(out), oversized, SessionKey.generateRandom(), false));
        } catch (IOException e) {
            throw new AssertionError(e);
        }

        // Gói mã hóa chuẩn 2-byte (cmd = -28) vượt 65.535 byte phải bị chặn ngay, không cắt cụt âm thầm
        ByteArrayOutputStream out16 = new ByteArrayOutputStream();
        try (Message over16Bit = new Message(-28)) {
            over16Bit.writer().write(new byte[65_536]);
            IOException ex = assertThrows(IOException.class, () ->
                    GameSession.writeFrame(new DataOutputStream(out16), over16Bit, SessionKey.generateRandom(), true));
            assertTrue(ex.getMessage().contains("exceeds 16-bit frame limit"));
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void realTcpLoopbackHandshakeAndEncryptedPacketsMatchUnityClient() throws Exception {
        byte[] expectedLargePayload = new byte[400];
        for (int i = 0; i < expectedLargePayload.length; i++) {
            expectedLargePayload[i] = (byte) ((i * 31 + 7) & 0xFF);
        }

        PacketDispatcher dispatcher = new PacketDispatcher();
        dispatcher.register(50, (session, msg) -> {
            String text = msg.reader().readUTF();

            Message standardReply = new Message(51);
            standardReply.writer().writeUTF("echo:" + text);
            assertTrue(session.sendMessage(standardReply));

            Message largeReply = new Message(12);
            largeReply.writer().write(expectedLargePayload);
            assertTrue(session.sendMessage(largeReply));
        });

        SessionManager manager = new SessionManager(5, 10);
        KeyHandler keyHandler = new KeyHandler("127.0.0.1", 14445, false);

        try (NetworkServer server = new NetworkServer("127.0.0.1", 0, manager, keyHandler, dispatcher)) {
            server.start();
            int port = server.boundPort();
            assertTrue(port > 0);

            try (Socket client = new Socket("127.0.0.1", port)) {
                client.setSoTimeout(5_000);
                DataOutputStream out = new DataOutputStream(client.getOutputStream());
                DataInputStream in = new DataInputStream(client.getInputStream());

                // 1. Gửi -27 bắt tay (unencrypted, khớp Session_ME.cs::doConnect)
                out.writeByte(-27);
                out.writeShort(0);
                out.flush();

                // 2. Đọc gói -27 trả về (unencrypted) & giải vòng XOR key[j + 1] ^= key[j]
                byte handshakeCmd = in.readByte();
                assertEquals(SessionKey.HANDSHAKE_CMD, handshakeCmd);
                byte s1 = in.readByte();
                byte s2 = in.readByte();
                int handshakeSize = (s1 & 0xFF00) | (s2 & 0xFF);
                byte[] handshakeBody = new byte[handshakeSize];
                in.readFully(handshakeBody);

                DataInputStream hsReader = new DataInputStream(new ByteArrayInputStream(handshakeBody));
                byte keyLen = hsReader.readByte();
                byte[] key = new byte[keyLen];
                hsReader.readFully(key);
                for (int j = 0; j < key.length - 1; j++) {
                    key[j + 1] ^= key[j];
                }
                assertEquals("127.0.0.1", hsReader.readUTF());
                assertEquals(14445, hsReader.readInt());
                assertEquals(0, hsReader.readByte());

                SessionKey clientKey = new SessionKey(key);

                // 3. Gửi 1 gói mã hóa cmd=50 lên PacketDispatcher
                ByteArrayOutputStream reqBuf = new ByteArrayOutputStream();
                try (DataOutputStream reqWriter = new DataOutputStream(reqBuf)) {
                    reqWriter.writeUTF("Ngọc Rồng Bá Khí");
                }
                byte[] reqData = reqBuf.toByteArray();
                out.writeByte(clientKey.writeKey((byte) 50));
                out.writeByte(clientKey.writeKey((byte) (reqData.length >> 8)));
                out.writeByte(clientKey.writeKey((byte) (reqData.length & 0xFF)));
                for (byte b : reqData) {
                    out.writeByte(clientKey.writeKey(b));
                }
                out.flush();

                // 4. Đọc gói thường trả về cmd=51 (2-byte encrypted length)
                byte replyCmd1 = clientKey.readKey(in.readByte());
                assertEquals((byte) 51, replyCmd1);
                int r1Len = ((clientKey.readKey(in.readByte()) & 0xFF) << 8)
                        | (clientKey.readKey(in.readByte()) & 0xFF);
                byte[] r1Data = new byte[r1Len];
                in.readFully(r1Data);
                for (int i = 0; i < r1Data.length; i++) {
                    r1Data[i] = clientKey.readKey(r1Data[i]);
                }
                try (DataInputStream r1In = new DataInputStream(new ByteArrayInputStream(r1Data))) {
                    assertEquals("echo:Ngọc Rồng Bá Khí", r1In.readUTF());
                }

                // 5. Đọc gói lớn trả về cmd=12 (3-byte offset-128 length, khớp Session_ME.cs::readMessage2)
                byte replyCmd2 = clientKey.readKey(in.readByte());
                assertEquals((byte) 12, replyCmd2);
                int b1 = clientKey.readKey(in.readByte()) + 128;
                int b2 = clientKey.readKey(in.readByte()) + 128;
                int b3 = clientKey.readKey(in.readByte()) + 128;
                int r2Len = (b3 * 256 + b2) * 256 + b1;
                assertEquals(expectedLargePayload.length, r2Len);

                byte[] r2Data = new byte[r2Len];
                in.readFully(r2Data);
                for (int i = 0; i < r2Data.length; i++) {
                    r2Data[i] = clientKey.readKey(r2Data[i]);
                }
                assertArrayEquals(expectedLargePayload, r2Data);
            }

            // 6. Xác nhận gói lạ gửi trước khi bắt tay bị ngắt kết nối ngay
            try (Socket badClient = new Socket("127.0.0.1", port)) {
                badClient.setSoTimeout(3_000);
                DataOutputStream out = new DataOutputStream(badClient.getOutputStream());
                out.writeByte(99);
                out.writeShort(0);
                out.flush();
                assertEquals(-1, badClient.getInputStream().read());
            }
        }
    }
}
