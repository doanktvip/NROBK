
package nro.network.contract;

import nro.network.Message;

public interface IMessageHandler {
    public void onMessage(ISession var1, Message var2) throws Exception;
}

