package nro.domain.world.npc.scripts;

public class OngGohan extends HomeElderNpc {

    public OngGohan(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    protected String getMasterGreetingText() {
        return "Con cố gắng theo Quy Lão Kame học thành tài, đừng lo lắng cho ta.";
    }
}
