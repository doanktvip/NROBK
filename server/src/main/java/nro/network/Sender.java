package nro.network;

import java.net.Socket;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.concurrent.BlockingDeque;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.TimeUnit;
import lombok.NonNull;
import nro.network.contract.IMessageSendCollect;
import nro.network.contract.ISession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Sender implements Runnable {

    private static final Logger LOG = LoggerFactory.getLogger(Sender.class);

    @NonNull
    private ISession session;
    @NonNull
    private BlockingDeque<Message> messages;
    private DataOutputStream dos;
    private IMessageSendCollect sendCollect;

    public Sender(@NonNull ISession session, @NonNull Socket socket) {
        if (session == null) {
            throw new NullPointerException("session is marked non-null but is null");
        }
        if (socket == null) {
            throw new NullPointerException("socket is marked non-null but is null");
        }
        try {
            this.session = session;
            this.messages = new LinkedBlockingDeque<Message>();
            this.setSocket(socket);
        } catch (Exception exception) {
            LOG.warn("Failed to initialize Sender for session {}", session.getIP(), exception);
        }
    }

    public Sender setSocket(@NonNull Socket socket) {
        if (socket == null) {
            throw new NullPointerException("socket is marked non-null but is null");
        }
        try {
            this.dos = new DataOutputStream(socket.getOutputStream());
        } catch (IOException iOException) {
            LOG.warn("Failed to open output stream for session {}", session != null ? session.getIP() : "unknown", iOException);
        }
        return this;
    }

    @Override
    public void run() {
        try {
            while (this.session != null && this.session.isConnected()) {
                while (this.messages != null && !this.messages.isEmpty()) {
                    Message message = this.messages.poll(5L, TimeUnit.SECONDS);
                    if (message == null) {
                        continue;
                    }
                    this.doSendMessage(message);
                    message.cleanup();
                }
                TimeUnit.MILLISECONDS.sleep(10L);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOG.debug("Sender interrupted for session {}", session != null ? session.getIP() : "unknown");
        } catch (Exception exception) {
            LOG.debug("Sender loop stopped for session {}: {}", session != null ? session.getIP() : "unknown", exception.getMessage());
        }
    }

    public synchronized void doSendMessage(Message message) throws Exception {
        this.sendCollect.doSendMessage(this.session, this.dos, message);
    }

    public void sendMessage(Message msg) {
        if (msg == null || this.session == null || this.messages == null) {
            return;
        }
        try {
            if (this.session.isConnected()) {
                this.messages.add(msg);
            }
        } catch (Exception exception) {
            LOG.warn("Failed to enqueue message cmd={} for session {}", msg.command, session.getIP(), exception);
        }
    }

    public void setSend(IMessageSendCollect sendCollect) {
        this.sendCollect = sendCollect;
    }

    public int getNumMessages() {
        return this.messages.size();
    }

    public void close() {
        if (this.messages != null) {
            this.messages.clear();
        }
        if (this.dos != null) {
            try {
                this.dos.close();
            } catch (IOException iOException) {
                LOG.debug("Error closing Sender output stream: {}", iOException.getMessage());
            }
        }
    }

    public void dispose() {
        this.session = null;
        this.messages = null;
        this.sendCollect = null;
        this.dos = null;
    }
}
