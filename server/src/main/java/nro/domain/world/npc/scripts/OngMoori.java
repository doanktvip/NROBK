package nro.domain.world.npc.scripts;

public class OngMoori extends HomeElderNpc {

    public OngMoori(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    protected String getMasterGreetingText() {
        return "Con cố gắng theo Trưởng Lão Guru học thành tài, đừng lo lắng cho ta.";
    }
}
