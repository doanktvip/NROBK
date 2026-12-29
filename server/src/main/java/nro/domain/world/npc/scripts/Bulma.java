package nro.domain.world.npc.scripts;

import nro.consts.ConstPlayer;

public class Bulma extends PlanetShopNpc {

    public Bulma(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    protected byte getAllowedGender() {
        return ConstPlayer.TRAI_DAT;
    }

    @Override
    protected String getShopTag() {
        return "BUNMA";
    }

    @Override
    protected String getGreetingText() {
        return "Cậu cần trang bị gì cứ đến chỗ tôi nhé";
    }

    @Override
    protected String getWrongGenderText() {
        return "Xin lỗi cưng, chị chỉ bán đồ cho người Trái Đất";
    }
}
