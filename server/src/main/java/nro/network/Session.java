package nro.network;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.atomic.AtomicBoolean;
import nro.network.contract.IKeySessionHandler;
import nro.network.contract.IMessageHandler;
import nro.network.contract.IMessageSendCollect;
import nro.network.contract.ISession;
import nro.utils.Logger;
import nro.utils.StringUtil;

public class Session implements ISession {

    private static final int SOCKET_TIMEOUT_MS = 15 * 60 * 1000;
    private static ISession instance;
    private static int ID_INIT;

    private final int id = ID_INIT++;
    private final Socket socket;
    private final String ip;
    private byte[] KEYS = "NRO".getBytes();
    private boolean sentKey;
    private volatile boolean connected;
    private final AtomicBoolean disconnected = new AtomicBoolean(false);

    private Sender sender;
    private Collector collector;
    private final Thread tSender;
    private final Thread tCollector;

    private IKeySessionHandler keyHandler;

    public static ISession gI() throws Exception {
        if (instance == null) {
            throw new Exception("Instance has not been initialized!");
        }
        return instance;
    }

    protected Session() {
        this.socket = null;
        this.ip = "127.0.0.1";
        this.connected = true;
        this.tSender = null;
        this.tCollector = null;
    }

    public Session(Socket socket) {
        this.socket = socket;
        this.connected = true;

        try {
            this.socket.setSendBufferSize(64 * 1024);
            this.socket.setReceiveBufferSize(64 * 1024);
            this.socket.setSoTimeout(SOCKET_TIMEOUT_MS);
        } catch (SocketException ex) {
            Logger.logException(Session.class, ex, "Failed to configure socket options");
        }

        this.ip = ((InetSocketAddress) socket.getRemoteSocketAddress()).getAddress().getHostAddress();

        this.sender = new Sender(this, socket);
        this.collector = new Collector(this, socket);

        this.tSender = new Thread(this.sender, "Sender - IP : " + ip);
        this.tCollector = new Thread(this.collector, "Collector - IP : " + ip);
    }

    @Override
    public ISession start() {
        this.tSender.start();
        this.tCollector.start();
        return this;
    }

    @Override
    public ISession startSend() {
        this.tSender.start();
        return this;
    }

    @Override
    public ISession startCollect() {
        this.tCollector.start();
        return this;
    }

    @Override
    public ISession setSendCollect(IMessageSendCollect collect) {
        this.sender.setSend(collect);
        this.collector.setCollect(collect);
        return this;
    }

    @Override
    public ISession setMessageHandler(IMessageHandler handler) {
        this.collector.setMessageHandler(handler);
        return this;
    }

    @Override
    public ISession setKeyHandler(IKeySessionHandler handler) {
        this.keyHandler = handler;
        return this;
    }

    @Override
    public void sendMessage(Message msg) {
        if (this.isConnected() && msg != null) {
            this.sender.sendMessage(msg);
        }
    }

    @Override
    public void doSendMessage(Message msg) throws Exception {
        this.sender.doSendMessage(msg);
    }

    @Override
    public void sendKey() throws Exception {
        if (this.keyHandler == null) {
            throw new Exception("Key handler has not been initialized!");
        }
        if (Network.gI().isRandomKey()) {
            this.KEYS = StringUtil.randomText(7).getBytes();
        }
        this.keyHandler.sendKey(this);
    }

    @Override
    public void setSentKey(boolean sent) {
        this.sentKey = sent;
    }

    @Override
    public boolean sentKey() {
        return this.sentKey;
    }

    @Override
    public boolean isConnected() {
        return this.connected;
    }

    @Override
    public long getID() {
        return this.id;
    }

    @Override
    public String getIP() {
        return this.ip;
    }

    @Override
    public byte[] getKey() {
        return this.KEYS;
    }

    @Override
    public int getNumMessages() {
        return this.isConnected() ? this.sender.getNumMessages() : -1;
    }

    public boolean isDisconnected() {
        return this.disconnected.get();
    }

    /**
     * Hook invoked at most once when {@link #disconnect()} transitions from connected to disconnected.
     */
    protected void onDisconnect() {
    }

    @Override
    public void disconnect() {
        if (!this.disconnected.compareAndSet(false, true)) {
            return;
        }
        this.connected = false;
        this.sentKey = false;

        try {
            onDisconnect();
        } catch (Exception ignored) {
            // Subclass cleanup errors must not prevent socket close/dispose
        }

        if (this.sender != null) {
            this.sender.close();
        }
        if (this.collector != null) {
            this.collector.close();
        }

        if (this.socket != null) {
            try {
                this.socket.close();
            } catch (IOException ignored) {
            }
        }

        this.dispose();
    }

    @Override
    public void dispose() {
        if (this.sender != null) {
            this.sender.dispose();
        }
        if (this.collector != null) {
            this.collector.dispose();
        }

        if (this.tSender != null && this.tSender.isAlive()) {
            this.tSender.interrupt();
        }
        if (this.tCollector != null && this.tCollector.isAlive()) {
            this.tCollector.interrupt();
        }

        SessionManager.gI().removeSession(this);
    }
}
