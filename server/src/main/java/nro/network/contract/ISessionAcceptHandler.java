package nro.network.contract;


public interface ISessionAcceptHandler {
    default boolean canAccept(String ip) {
        return true;
    }

    default void onAcceptFailed(String ip) {
    }

    public void sessionInit(ISession var1);

    public void sessionDisconnect(ISession var1);
}

