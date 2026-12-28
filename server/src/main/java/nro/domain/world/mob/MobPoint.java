package nro.domain.world.mob;

import nro.utils.Util;

public class MobPoint {

    public final Mob mob;
    public long hp;
    public long maxHp;
    public long dame;
    public int def;
    public int dodge;

    public MobPoint(Mob mob) {
        this.mob = mob;
    }

    public long getHpFull() {
        return maxHp;
    }

    public void setHpFull(long hp) {
        maxHp = hp;
    }

    public long gethp() {
        return hp;
    }

    public void sethp(long hp) {
        if (hp < 0) {
            this.hp = 0;
        } else {
            this.hp = hp;
        }
    }

    public long getDameAttack() {
        if (this.dame != 0) {
            long variance = this.dame / 100;
            return variance > 0 ? this.dame + Util.nextLong(-variance, variance) : this.dame;
        }
        long base = this.getHpFull() * Util.nextInt(mob.pDame - 1, mob.pDame + 1) / 100;
        long delta = (long) mob.level * 10;
        return delta > 0 ? base + Util.nextLong(-delta, delta) : base;
    }
}
