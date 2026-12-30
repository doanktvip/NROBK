package nro.network;

import java.net.Socket;
import java.io.DataInputStream;
import java.io.IOException;
import nro.network.contract.IMessageHandler;
import nro.network.contract.IMessageSendCollect;
import nro.network.contract.ISession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Collector
        implements Runnable {

    private static final Logger LOG = LoggerFactory.getLogger(Collector.class);

    private ISession session;
    private DataInputStream dis;
    private IMessageSendCollect collect;
    private IMessageHandler messageHandler;

    public Collector(ISession session, Socket socket) {
        this.session = session;
        this.setSocket(socket);
    }

    public Collector setSocket(Socket socket) {
        if (socket == null) {
            return this;
        }
        try {
            this.dis = new DataInputStream(socket.getInputStream());
        } catch (IOException iOException) {
            LOG.warn("Failed to open input stream for session {}", session != null ? session.getIP() : "unknown", iOException);
        }
        return this;
    }

    @Override
    public void run() {
        ISession currentSession = this.session;
        try {
            while (this.session != null && this.session.isConnected()) {
                Message msg = this.collect.readMessage(this.session, this.dis);
                if (msg.command == -27) {
                    this.session.sendKey();
                } else {
                    this.messageHandler.onMessage(this.session, msg);
                }
                msg.cleanup();
            }
        } catch (Exception exception) {
            LOG.debug("Collector loop ended for session {}: {}",
                    currentSession != null ? currentSession.getIP() : "unknown", exception.getMessage());
        }
        ISession sessionToClose = this.session != null ? this.session : currentSession;
        if (sessionToClose != null) {
            try {
                Network.gI().getAcceptHandler().sessionDisconnect(sessionToClose);
            } catch (Exception exception) {
                LOG.warn("Error handling sessionDisconnect callback for session {}", sessionToClose.getIP(), exception);
            }
            sessionToClose.disconnect();
        }
    }

    public void setCollect(IMessageSendCollect collect) {
        this.collect = collect;
    }

    public void setMessageHandler(IMessageHandler handler) {
        this.messageHandler = handler;
    }

    public void close() {
        if (this.dis != null) {
            try {
                this.dis.close();
            } catch (IOException iOException) {
                LOG.debug("Error closing Collector input stream: {}", iOException.getMessage());
            }
        }
    }

    public void dispose() {
        this.session = null;
        this.dis = null;
        this.collect = null;
    }
}
