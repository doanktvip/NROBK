package nro.domain.player;

import lombok.Getter;
import lombok.Setter;

/**
 * Persisted state mapped 1-1 to {@code nrobakhi_sv1.player.data_luyentap}.
 *
 * @author By Mr Blue
 */
public class Traning {

    @Setter
    @Getter
    private int top;

    @Setter
    @Getter
    private int topWhis;

    @Setter
    @Getter
    private int time;

    @Setter
    @Getter
    private long lastTime;

    @Setter
    @Getter
    private int lastTop;

    @Setter
    @Getter
    private long lastRewardTime;

    public int levelLuyenTap;
    public boolean isThachDau;
    public int tnsmLuyenTap;
    public boolean dangKyTapTuDong;
    public long lastTimeOffline;
    public int mapIdDangTapTuDong;
    public int lastMapOffline;
    public int lastZoneOffline;
    public int lastXOffline;
    public String thongBaoTapTuDong;
    public boolean teleTapTuDong;
    public int autoTrainState = 0;

    public void dispose() {
        this.thongBaoTapTuDong = null;
    }
}
