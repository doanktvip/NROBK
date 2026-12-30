package nro.network;

import java.net.Socket;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.channels.Selector;
import java.nio.channels.SelectionKey;
import java.util.Iterator;
import java.util.Set;
import nro.network.contract.INetwork;
import nro.network.contract.IServerClose;
import nro.network.contract.ISession;
import nro.network.contract.ISessionAcceptHandler;
import nro.utils.Logger;

public class Network implements INetwork, Runnable {

    private static Network instance;
    private int port = -1;
    private ServerSocketChannel serverSocketChannel;
    private Class sessionClone = Session.class;
    private boolean start;
    private boolean randomKey;
    private IServerClose serverClose;
    private ISessionAcceptHandler acceptHandler;
    private Thread loopServer;
    private Selector selector;

    public static Network gI() {
        if (instance == null) {
            instance = new Network();
        }
        return instance;
    }

    private Network() {
    }

    @Override
    public INetwork init() {
        try {
            this.selector = Selector.open();
        } catch (IOException ex) {
            Logger.error(ex.toString());
        }
        this.loopServer = new Thread((Runnable) this, "Network");
        return this;
    }

    @Override
    public INetwork start(int port) throws Exception {
        if (port < 0) {
            throw new Exception("Please initialize the server port!");
        }
        if (this.acceptHandler == null) {
            throw new Exception("AcceptHandler has not been initialized!");
        }
        if (!ISession.class.isAssignableFrom(this.sessionClone)) {
            throw new Exception("The session clone type is invalid!");
        }
        try {
            this.port = port;
            this.serverSocketChannel = ServerSocketChannel.open();
            this.serverSocketChannel.configureBlocking(false);
            this.serverSocketChannel.socket().setReuseAddress(true);
            this.serverSocketChannel.socket().bind(new InetSocketAddress(port));
            this.serverSocketChannel.register(this.selector, 16);
        } catch (IOException ex) {
            Logger.logException(Network.class, ex, "Error initializing server at port " + port);
            System.exit(0);
        }
        this.start = true;
        this.loopServer.start();
        Logger.success("Server initialized and listening on port " + this.port + "\n");
        return this;
    }

    public void stopAccepting() {
        this.start = false;
        if (this.serverSocketChannel != null) {
            try {
                this.serverSocketChannel.close();
            } catch (IOException ex) {
                Logger.logException(Network.class, ex, "Error closing serverSocketChannel");
            }
        }
        if (this.selector != null) {
            try {
                this.selector.wakeup();
            } catch (Exception ex) {
                Logger.logException(Network.class, ex, "Error waking selector");
            }
        }
    }

    @Override
    public INetwork close() {
        stopAccepting();
        if (this.serverClose != null) {
            this.serverClose.serverClose();
        }
        return this;
    }

    @Override
    public INetwork dispose() {
        this.acceptHandler = null;
        this.loopServer = null;
        this.serverSocketChannel = null;
        return this;
    }

    @Override
    public INetwork setAcceptHandler(ISessionAcceptHandler handler) {
        this.acceptHandler = handler;
        return this;
    }

    @Override
    public void run() {
        while (this.start) {
            try {
                int numKeys = this.selector.select(500);
                if (numKeys == 0) {
                    continue;
                }

                Set<SelectionKey> selectedKeys = this.selector.selectedKeys();
                Iterator<SelectionKey> iterator = selectedKeys.iterator();

                while (iterator.hasNext()) {
                    SelectionKey key = iterator.next();
                    iterator.remove();

                    if (!key.isValid() || !key.isAcceptable()) {
                        continue;
                    }

                    ServerSocketChannel server = (ServerSocketChannel) key.channel();
                    SocketChannel channel = server.accept();
                    if (channel == null) {
                        continue;
                    }
                    Socket socket = channel.socket();
                    String remoteIp = ((InetSocketAddress) socket.getRemoteSocketAddress()).getAddress().getHostAddress();
                    if (!this.acceptHandler.canAccept(remoteIp)) {
                        try {
                            socket.close();
                        } catch (IOException closeEx) {
                            Logger.logException(Network.class, closeEx, "Error closing rejected socket");
                        }
                        continue;
                    }
                    ISession session = null;
                    boolean collectorStarted = false;
                    try {
                        socket.setTcpNoDelay(true);
                        session = SessionFactory.gI().cloneSession(this.sessionClone, socket);
                        this.acceptHandler.sessionInit(session);
                        collectorStarted = true;
                        if (session.isConnected()) {
                            SessionManager.gI().putSession(session);
                        }
                    } catch (Exception initEx) {
                        Logger.logException(Network.class, initEx, "Error initializing accepted session for IP " + remoteIp);
                        if (!collectorStarted) {
                            try {
                                socket.close();
                            } catch (IOException closeEx) {
                                Logger.logException(Network.class, closeEx, "Error closing failed socket");
                            }
                            this.acceptHandler.onAcceptFailed(remoteIp);
                        } else if (session != null) {
                            session.disconnect();
                        }
                    }
                }
            } catch (IOException ex) {
                Logger.error("IOException in Network loop: " + ex.getMessage());
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            } catch (Exception ex2) {
                Logger.error("Exception in Network loop: " + ex2.toString());
            }
        }
    }

    @Override
    public INetwork setDoSomeThingWhenClose(IServerClose serverClose) {
        this.serverClose = serverClose;
        return this;
    }

    @Override
    public INetwork randomKey(boolean isRandom) {
        this.randomKey = isRandom;
        return this;
    }

    @Override
    public boolean isRandomKey() {
        return this.randomKey;
    }

    @Override
    public INetwork setTypeSessioClone(Class clazz) throws Exception {
        this.sessionClone = clazz;
        return this;
    }

    @Override
    public ISessionAcceptHandler getAcceptHandler() throws Exception {
        if (this.acceptHandler == null) {
            throw new Exception("AcceptHandler has not been initialized!");
        }
        return this.acceptHandler;
    }

    @Override
    public void stopConnect() {
        this.start = false;
    }
}
