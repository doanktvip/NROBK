package nro.domain.world.npc.scripts;

import nro.consts.ConstPlayer;

public class Dende extends PlanetShopNpc {

    public Dende(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    protected byte getAllowedGender() {
        return ConstPlayer.NAMEC;
    }

    @Override
    protected String getShopTag() {
        return "DENDE";
    }

    @Override
    protected String getGreetingText() {
        return "Anh cần trang bị gì cứ đến chỗ em nhé";
    }

    @Override
    protected String getWrongGenderText() {
        return "Xin lỗi anh, em chỉ bán đồ cho dân tộc Namếc";
    }
}
