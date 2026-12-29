package nro.domain.world.npc.scripts;

import nro.consts.ConstPlayer;

public class Appule extends PlanetShopNpc {

    public Appule(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    protected byte getAllowedGender() {
        return ConstPlayer.XAYDA;
    }

    @Override
    protected String getShopTag() {
        return "APPULE";
    }

    @Override
    protected String getGreetingText() {
        return "Ngươi cần trang bị gì cứ đến chỗ ta nhé";
    }

    @Override
    protected String getWrongGenderText() {
        return "Về hành tinh hạ đẳng của ngươi mà mua đồ cùi nhé. Tại đây ta chỉ bán đồ cho người Xayda thôi";
    }
}
