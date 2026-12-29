package nro.domain.world.npc;

import nro.app.GameScheduler;
import nro.consts.ConstNpc;
import nro.consts.ConstPlayer;
import nro.domain.common.Service;
import nro.domain.player.PetService;
import nro.domain.player.Player;
import nro.domain.world.map.ChangeMapService;
import nro.network.Message;
import nro.utils.Logger;
import nro.utils.Util;

public class MabuEgg {

    public static final long DEFAULT_TIME_DONE = 864_000_000L;
    public static final int FAST_HATCH_FULL_RUBY_COST = 10_000;

    private Player player;
    public long lastTimeCreate;
    public long timeDone;

    private final short id = ConstNpc.QUA_TRUNG;
    private volatile boolean opening;

    public MabuEgg(Player player, long lastTimeCreate, long timeDone) {
        this.player = player;
        this.lastTimeCreate = lastTimeCreate;
        this.timeDone = timeDone;
    }

    public static void createMabuEgg(Player player) {
        player.mabuEgg = new MabuEgg(player, System.currentTimeMillis(), DEFAULT_TIME_DONE);
    }

    public void sendMabuEgg() {
        if (this.player == null || this.player.getSession() == null
                || this.player.zone == null || this.player.zone.map == null
                || this.player.zone.map.mapId != (21 + this.player.gender)) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-122);
            msg.writer().writeShort(this.id);
            msg.writer().writeByte(1);
            msg.writer().writeShort(4664);
            msg.writer().writeByte(0);
            msg.writer().writeInt(this.getSecondDone());
            this.player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(MabuEgg.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public int getSecondDone() {
        long remainingSec = (lastTimeCreate + timeDone - System.currentTimeMillis()) / 1000L;
        return remainingSec > 0 ? (int) Math.min(remainingSec, Integer.MAX_VALUE) : 0;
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

    public void finishNow() {
        this.timeDone = 0L;
        this.sendMabuEgg();
    }

    public void openEgg(int gender) {
        if (this.player == null || this.opening) {
            return;
        }
        if (this.player.pet == null) {
            if (this.player.getSession() != null) {
                Service.gI().sendThongBao(this.player, "Yêu cầu phải có đệ tử");
            }
            return;
        }
        if (!isReadyToOpen()) {
            if (this.player.getSession() != null) {
                Service.gI().sendThongBao(this.player, "Trứng chưa đủ thời gian để nở");
            }
            return;
        }
        int validGender = (gender == ConstPlayer.TRAI_DAT
                || gender == ConstPlayer.NAMEC
                || gender == ConstPlayer.XAYDA)
                ? gender
                : this.player.gender;
        this.opening = true;
        Player owner = this.player;
        destroyEgg();
        GameScheduler.schedule("mabu-egg-open", () -> {
            try {
                if (owner.beforeDispose || owner.getSession() == null || owner.zone == null) {
                    return;
                }
                if (owner.pet != null) {
                    PetService.gI().changeMabuPet(owner, validGender);
                } else {
                    PetService.gI().createMabuPet(owner, validGender);
                }
                ChangeMapService.gI().changeMapInYard(owner, owner.gender * 7, -1, Util.nextInt(300, 500));
            } catch (Exception e) {
                Logger.logException(MabuEgg.class, e);
            }
        }, 4000L);
    }

    public void destroyEgg() {
        if (this.player == null) {
            return;
        }
        if (this.player.getSession() != null) {
            Message msg = null;
            try {
                msg = new Message(-117);
                msg.writer().writeByte(101);
                this.player.sendMessage(msg);
            } catch (Exception e) {
                Logger.logException(MabuEgg.class, e);
            } finally {
                if (msg != null) {
                    msg.cleanup();
                }
            }
        }
        this.player.mabuEgg = null;
    }

    public void subTimeDone(int d, int h, int m, int s) {
        long deltaMs = (d * 24L * 60L * 60L * 1000L)
                + (h * 60L * 60L * 1000L)
                + (m * 60L * 1000L)
                + (s * 1000L);
        this.timeDone -= deltaMs;
        if (this.timeDone < 0L) {
            this.timeDone = 0L;
        }
        if (this.player != null && this.player.getSession() != null) {
            this.sendMabuEgg();
        }
    }

    public void dispose() {
        this.player = null;
    }
}
