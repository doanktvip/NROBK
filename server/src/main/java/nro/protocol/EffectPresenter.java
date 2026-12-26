package nro.protocol;

import nro.network.GameSession;
import nro.network.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * Khung Presenter Hiệu ứng nhân vật (Chân Thiên Tử / EffChar / Hào quang — cmd = -128)
 * khớp `Controller2.cs::readInfoEffChar()` dòng 1198-1230.
 */
public final class EffectPresenter {

    private static final Logger LOG = LoggerFactory.getLogger(EffectPresenter.class);

    public void sendCharEffect(
            GameSession session,
            int playerId,
            int effectId,
            int layer,
            int loop,
            int loopCount,
            int isStand) {
        if (session == null || !session.isConnected()) {
            return;
        }
        Message msg = new Message(-128);
        try {
            msg.writer().writeByte(0); // addEffChar
            msg.writer().writeInt(playerId);
            msg.writer().writeShort(effectId);
            msg.writer().writeByte(layer);
            msg.writer().writeByte(loop);
            msg.writer().writeShort(loopCount);
            msg.writer().writeByte(isStand);
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to send charEffect={} for player={}", effectId, playerId, e);
        }
    }

    public void removeCharEffect(GameSession session, int playerId, int effectId) {
        if (session == null || !session.isConnected()) {
            return;
        }
        Message msg = new Message(-128);
        try {
            msg.writer().writeByte(1); // removeEffChar
            msg.writer().writeInt(playerId);
            msg.writer().writeShort(effectId);
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to remove charEffect={} for player={}", effectId, playerId, e);
        }
    }

    public void clearCharEffects(GameSession session, int playerId) {
        if (session == null || !session.isConnected()) {
            return;
        }
        Message msg = new Message(-128);
        try {
            msg.writer().writeByte(2); // clear all
            msg.writer().writeInt(playerId);
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to clear charEffects for player={}", playerId, e);
        }
    }
}
