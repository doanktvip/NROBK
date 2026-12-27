package nro.network;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.function.Consumer;

/**
 * Xử lý bắt tay gửi khóa XOR (cmd -27) khớp Session_ME.cs::getKey().
 */
public final class KeyHandler {

    private static final Logger LOG = LoggerFactory.getLogger(KeyHandler.class);

    private final String secondaryIp;
    private final int secondaryPort;
    private final boolean connectSecondary;
    private final Consumer<GameSession> onHandshakeComplete;

    public KeyHandler() {
        this("", 0, false, null);
    }

    public KeyHandler(String secondaryIp, int secondaryPort, boolean connectSecondary) {
        this(secondaryIp, secondaryPort, connectSecondary, null);
    }

    public KeyHandler(
            String secondaryIp,
            int secondaryPort,
            boolean connectSecondary,
            Consumer<GameSession> onHandshakeComplete) {
        this.secondaryIp = secondaryIp != null ? secondaryIp : "";
        this.secondaryPort = secondaryPort;
        this.connectSecondary = connectSecondary;
        this.onHandshakeComplete = onHandshakeComplete;
    }

    public void sendKey(GameSession session) {
        if (session == null || session.isKeySent()) {
            return;
        }
        byte[] encodedKey = session.sessionKey().encodeForHandshake();
        try (Message msg = new Message(SessionKey.HANDSHAKE_CMD)) {
            msg.writer().writeByte(encodedKey.length);
            msg.writer().write(encodedKey);
            msg.writer().writeUTF(secondaryIp);
            msg.writer().writeInt(secondaryPort);
            msg.writer().writeByte(connectSecondary ? 1 : 0);
            session.completeHandshake(msg);
            if (onHandshakeComplete != null) {
                onHandshakeComplete.accept(session);
            }
        } catch (IOException e) {
            LOG.warn("Failed to send handshake key to session={}", session.id(), e);
            session.disconnect();
        }
    }
}
