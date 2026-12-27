package nro.network;

import nro.domain.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Quản lý một kết nối TCP của Client với hàng đợi gửi giới hạn dung lượng và luồng ảo đọc/ghi tách bạch.
 */
public final class GameSession implements AutoCloseable {

    public static final int DEFAULT_SEND_QUEUE_CAPACITY = 4096;
    public static final int SOCKET_READ_TIMEOUT_MS = 120_000;

    private static final Logger LOG = LoggerFactory.getLogger(GameSession.class);
    private static final int IO_BUFFER_SIZE = 8192;

    private final long id;
    private final Socket socket;
    private final String remoteIp;
    private final SessionKey sessionKey;
    private final KeyHandler keyHandler;
    private final PacketDispatcher dispatcher;
    private final Consumer<GameSession> onDisconnect;
    private final BlockingQueue<Message> sendQueue;
    private final AtomicBoolean connected = new AtomicBoolean(true);
    private final AtomicBoolean initialTaskPopupSent = new AtomicBoolean(false);
    private final Object writeLock = new Object();

    private volatile boolean keySent;
    private volatile int accountId = -1;
    private volatile String username = "";
    private volatile byte zoomLevel = 2;
    private volatile String clientVersion = "";
    private volatile Player player;
    private DataInputStream dis;
    private DataOutputStream dos;
    private Thread readerThread;
    private Thread writerThread;

    public GameSession(
            long id,
            Socket socket,
            SessionKey sessionKey,
            KeyHandler keyHandler,
            PacketDispatcher dispatcher,
            Consumer<GameSession> onDisconnect) {
        this(id, socket, sessionKey, keyHandler, dispatcher, onDisconnect, DEFAULT_SEND_QUEUE_CAPACITY);
    }

    public GameSession(
            long id,
            Socket socket,
            SessionKey sessionKey,
            KeyHandler keyHandler,
            PacketDispatcher dispatcher,
            Consumer<GameSession> onDisconnect,
            int sendQueueCapacity) {
        this.id = id;
        this.socket = Objects.requireNonNull(socket, "socket must not be null");
        this.remoteIp = resolveRemoteIp(socket);
        this.sessionKey = Objects.requireNonNull(sessionKey, "sessionKey must not be null");
        this.keyHandler = Objects.requireNonNull(keyHandler, "keyHandler must not be null");
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher must not be null");
        this.onDisconnect = onDisconnect;
        this.sendQueue = new LinkedBlockingQueue<>(Math.max(16, sendQueueCapacity));
    }

    /**
     * Constructor hỗ trợ kiểm thử (không mở socket thật).
     */
    GameSession(long id, String remoteIp, SessionKey sessionKey, PacketDispatcher dispatcher) {
        this.id = id;
        this.socket = null;
        this.remoteIp = remoteIp != null ? remoteIp : "127.0.0.1";
        this.sessionKey = Objects.requireNonNull(sessionKey, "sessionKey must not be null");
        this.keyHandler = new KeyHandler();
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher must not be null");
        this.onDisconnect = null;
        this.sendQueue = new LinkedBlockingQueue<>(DEFAULT_SEND_QUEUE_CAPACITY);
    }

    public long id() {
        return id;
    }

    public String remoteIp() {
        return remoteIp;
    }

    public SessionKey sessionKey() {
        return sessionKey;
    }

    public boolean isConnected() {
        return connected.get();
    }

    public boolean isKeySent() {
        return keySent;
    }

    public void markKeySent() {
        this.keySent = true;
    }

    public int accountId() {
        return accountId;
    }

    public void setAccount(int accountId, String username) {
        this.accountId = accountId;
        this.username = username != null ? username : "";
    }

    public String username() {
        return username;
    }

    public byte zoomLevel() {
        return zoomLevel;
    }

    public void setZoomLevel(byte zoomLevel) {
        this.zoomLevel = (zoomLevel >= 1 && zoomLevel <= 4) ? zoomLevel : 2;
    }

    public String clientVersion() {
        return clientVersion;
    }

    public void setClientVersion(String clientVersion) {
        this.clientVersion = clientVersion != null ? clientVersion : "";
    }

    public Player player() {
        return player;
    }

    public void bindPlayer(Player player) {
        this.player = player;
        if (player != null) {
            player.bindSession(this);
        }
    }

    public void unbindPlayer() {
        Player current = this.player;
        this.player = null;
        if (current != null) {
            current.unbindSession();
        }
    }

    public boolean tryMarkInitialTaskPopupSent() {
        return initialTaskPopupSent.compareAndSet(false, true);
    }

    public void start() throws IOException {
        if (socket == null) {
            throw new IllegalStateException("Cannot start a detached test session");
        }
        socket.setTcpNoDelay(true);
        socket.setSoTimeout(SOCKET_READ_TIMEOUT_MS);
        this.dis = new DataInputStream(new BufferedInputStream(socket.getInputStream(), IO_BUFFER_SIZE));
        this.dos = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream(), IO_BUFFER_SIZE));

        this.writerThread = Thread.ofVirtual()
                .name("session-" + id + "-writer")
                .start(this::writeLoop);
        this.readerThread = Thread.ofVirtual()
                .name("session-" + id + "-reader")
                .start(this::readLoop);
    }

    public boolean sendMessage(Message message) {
        if (message == null) {
            return false;
        }
        if (!isConnected() || !keySent) {
            message.close();
            return false;
        }
        if (!sendQueue.offer(message)) {
            LOG.warn("Send queue full for session={} ({}), disconnecting slow client", id, remoteIp);
            message.close();
            disconnect();
            return false;
        }
        return true;
    }

    void completeHandshake(Message message) throws IOException {
        synchronized (writeLock) {
            if (keySent) {
                return;
            }
            if (dos == null) {
                throw new IOException("Session output stream is not initialized");
            }
            writeFrame(dos, message, sessionKey, false);
            this.keySent = true;
        }
    }

    private void readLoop() {
        try {
            while (isConnected()) {
                Message msg = readFrame(dis, sessionKey, keySent);
                try (msg) {
                    if (!keySent) {
                        if (msg.command() != SessionKey.HANDSHAKE_CMD) {
                            LOG.warn("Rejected pre-handshake packet cmd={} from session={} ({})",
                                    msg.command(), id, remoteIp);
                            disconnect();
                            return;
                        }
                        keyHandler.sendKey(this);
                    } else {
                        dispatcher.dispatch(this, msg);
                    }
                }
            }
        } catch (SocketTimeoutException e) {
            LOG.info("Session {} ({}) timed out after {} ms, disconnecting", id, remoteIp, SOCKET_READ_TIMEOUT_MS);
        } catch (EOFException | SocketException e) {
            LOG.debug("Session {} ({}) closed connection: {}", id, remoteIp, e.getMessage());
        } catch (IOException e) {
            if (isConnected()) {
                LOG.warn("I/O error reading from session={} ({}): {}", id, remoteIp, e.getMessage());
            }
        } finally {
            disconnect();
        }
    }

    private void writeLoop() {
        try {
            while (isConnected()) {
                Message msg = sendQueue.take();
                try (msg) {
                    synchronized (writeLock) {
                        writeFrame(dos, msg, sessionKey, keySent);
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            if (isConnected()) {
                LOG.debug("I/O error writing to session={} ({}): {}", id, remoteIp, e.getMessage());
            }
        } finally {
            disconnect();
        }
    }

    public static Message readFrame(DataInputStream in, SessionKey key, boolean encrypted) throws IOException {
        byte cmd = in.readByte();
        if (encrypted) {
            cmd = key.readKey(cmd);
        }

        int size;
        if (encrypted) {
            byte b1 = in.readByte();
            byte b2 = in.readByte();
            size = ((key.readKey(b1) & 0xFF) << 8) | (key.readKey(b2) & 0xFF);
        } else {
            size = in.readUnsignedShort();
        }

        if (size < 0 || size > Message.MAX_INBOUND_PAYLOAD_SIZE) {
            throw new IOException("Invalid inbound payload size: " + size + " for cmd=" + cmd);
        }

        byte[] data = new byte[size];
        if (size > 0) {
            in.readFully(data);
            if (encrypted) {
                for (int i = 0; i < data.length; i++) {
                    data[i] = key.readKey(data[i]);
                }
            }
        }
        return new Message(cmd, data);
    }

    public static void writeFrame(DataOutputStream out, Message msg, SessionKey key, boolean encrypted) throws IOException {
        byte cmd = msg.command();
        byte[] data = msg.getData();
        int size = data.length;

        if (!encrypted && size >= 256) {
            throw new IOException("Unencrypted frame payload size must be < 256 (Session_ME.cs limit), got: " + size);
        }

        if (encrypted) {
            out.writeByte(key.writeKey(cmd));
        } else {
            out.writeByte(cmd);
        }

        if (encrypted && SessionKey.isLargeCommand(cmd)) {
            out.writeByte(key.writeKey((byte) ((size & 0xFF) - 128)));
            out.writeByte(key.writeKey((byte) (((size >> 8) & 0xFF) - 128)));
            out.writeByte(key.writeKey((byte) (((size >> 16) & 0xFF) - 128)));
        } else if (encrypted) {
            if (size > 65_535) {
                String err = "Packet cmd=" + cmd + " exceeds 16-bit frame limit: " + size + " bytes";
                LOG.error(err);
                throw new IOException(err);
            }
            out.writeByte(key.writeKey((byte) (size >> 8)));
            out.writeByte(key.writeKey((byte) (size & 0xFF)));
        } else {
            out.writeShort(size);
        }

        if (size > 0) {
            if (encrypted) {
                byte[] cipher = new byte[size];
                for (int i = 0; i < size; i++) {
                    cipher[i] = key.writeKey(data[i]);
                }
                out.write(cipher);
            } else {
                out.write(data);
            }
        }
        out.flush();
    }

    public void disconnect() {
        if (!connected.compareAndSet(true, false)) {
            return;
        }
        Message pending;
        while ((pending = sendQueue.poll()) != null) {
            pending.close();
        }
        if (writerThread != null) {
            writerThread.interrupt();
        }
        if (socket != null && !socket.isClosed()) {
            try {
                socket.close();
            } catch (IOException e) {
                LOG.debug("Error closing socket for session={}", id, e);
            }
        }
        if (onDisconnect != null) {
            onDisconnect.accept(this);
        }
    }

    @Override
    public void close() {
        disconnect();
    }

    private static String resolveRemoteIp(Socket socket) {
        if (socket.getRemoteSocketAddress() instanceof InetSocketAddress inet && inet.getAddress() != null) {
            return inet.getAddress().getHostAddress();
        }
        return "unknown";
    }
}
