package nro.domain.world.npc;

import nro.consts.ConstNpc;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.domain.item.Item;
import nro.domain.item.ItemService;
import nro.domain.player.Player;
import nro.domain.world.map.ChangeMapService;
import nro.network.Message;
import nro.utils.Logger;
import nro.utils.Util;

public class LinhThuEgg {

    public static final int MAP_ID = 84;
    public static final short EGG_ICON_ID = 9676;
    public static final long DEFAULT_TIME_DONE = 86_400_000L;
    public static final int FAST_HATCH_FULL_RUBY_COST = 5_000;
    public static final long NGOC_HON_REDUCE_MS = 3_600_000L;

    public static final int[] LINH_THU_ITEM_IDS = {
        1393, 1394, 1404, 1405, 1406, 1407, 1408, 1409, 1410, 1411, 1828, 1829, 1830
    };

    private Player player;
    public long lastTimeCreate;
    public long timeDone;

    private final short id = ConstNpc.TRUNG_LINH_THU;
    private volatile boolean opening;

    public LinhThuEgg(Player player, long lastTimeCreate, long timeDone) {
        this.player = player;
        this.lastTimeCreate = lastTimeCreate;
        this.timeDone = timeDone;
    }

    public static void createLinhThuEgg(Player player) {
        if (player == null) {
            return;
        }
        player.linhThuEgg = new LinhThuEgg(player, System.currentTimeMillis(), DEFAULT_TIME_DONE);
    }

    public void sendLinhThuEgg() {
        if (this.player == null || this.player.getSession() == null
                || this.player.zone == null || this.player.zone.map == null
                || this.player.zone.map.mapId != MAP_ID) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-122);
            msg.writer().writeShort(this.id);
            msg.writer().writeByte(1);
            msg.writer().writeShort(EGG_ICON_ID);
            msg.writer().writeByte(0);
            msg.writer().writeInt(this.getSecondDone());
            this.player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(LinhThuEgg.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public int getSecondDone() {
        long remainingSec = (this.lastTimeCreate + this.timeDone - System.currentTimeMillis()) / 1000L;
        return remainingSec > 0L ? (int) Math.min(remainingSec, Integer.MAX_VALUE) : 0;
    }

    public boolean isReadyToOpen() {
        return getSecondDone() == 0;
    }

    public int getRemainingFastHatchRubyCost() {
        long remainMs = (this.lastTimeCreate + this.timeDone) - System.currentTimeMillis();
        if (remainMs <= 0L) {
            return 0;
        }
        int scaled = (int) Math.ceil((double) FAST_HATCH_FULL_RUBY_COST * (double) remainMs / (double) DEFAULT_TIME_DONE);
        return Math.max(1, Math.min(FAST_HATCH_FULL_RUBY_COST, scaled));
    }

    public void subTimeDone(long deltaMs) {
        if (deltaMs <= 0L) {
            return;
        }
        this.timeDone -= deltaMs;
        if (this.timeDone < 0L) {
            this.timeDone = 0L;
        }
        if (this.player != null && this.player.getSession() != null) {
            this.sendLinhThuEgg();
        }
    }

    public void finishNow() {
        this.timeDone = 0L;
        this.sendLinhThuEgg();
    }

    public void openEgg() {
        Player owner = this.player;
        if (owner == null || this.opening) {
            return;
        }
        if (!isReadyToOpen()) {
            if (owner.getSession() != null) {
                Service.gI().sendThongBao(owner, "Trứng Linh Thú chưa đủ thời gian để nở");
            }
            return;
        }
        if (InventoryService.gI().getCountEmptyBag(owner) < 1) {
            if (owner.getSession() != null) {
                Service.gI().sendThongBao(owner, "Hành trang đã đầy, cần ít nhất 1 ô trống để nở Trứng Linh Thú");
            }
            return;
        }
        this.opening = true;
        int rewardId = LINH_THU_ITEM_IDS[Util.nextInt(0, LINH_THU_ITEM_IDS.length - 1)];
        Item linhThu = ItemService.gI().createNewItem((short) rewardId);
        InventoryService.gI().addItemBag(owner, linhThu);
        InventoryService.gI().sendItemBags(owner);
        String itemName = (linhThu.template != null && linhThu.template.name != null)
                ? linhThu.template.name
                : ("Linh Thú #" + rewardId);
        if (owner.getSession() != null) {
            Service.gI().sendThongBao(owner, "Chúc mừng bạn đã nở được " + itemName + "!");
        }
        destroyEgg();
    }

    public void destroyEgg() {
        Player owner = this.player;
        if (owner == null) {
            return;
        }
        owner.linhThuEgg = null;
        this.player = null;
        if (owner.getSession() != null
                && owner.zone != null
                && owner.zone.map != null
                && owner.zone.map.mapId == MAP_ID) {
            ChangeMapService.gI().changeMapInYard(owner, MAP_ID, owner.zone.zoneId, owner.location.x);
        }
    }

    public void dispose() {
        this.player = null;
    }
}
