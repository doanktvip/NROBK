package nro.domain.player;

/**
 * Chỉ số 14 phần tử nhân vật lưu trong cột JSON `data_point`:
 * [0:limitPower, 1:power, 2:tiemNang, 3:stamina, 4:maxStamina, 5:hpg, 6:mpg,
 *  7:dameg, 8:defg, 9:critg, 10:critDragon, 11:nangDong, 12:hp, 13:mp].
 */
public final class PlayerStats {

    private byte limitPower;
    private long power;
    private long tiemNang;
    private short stamina;
    private short maxStamina;
    private long hpg;
    private long mpg;
    private long dameg;
    private long defg;
    private byte critg;
    private byte critDragon;
    private int nangDong;
    private long hp;
    private long mp;

    public PlayerStats(
            byte limitPower,
            long power,
            long tiemNang,
            short stamina,
            short maxStamina,
            long hpg,
            long mpg,
            long dameg,
            long defg,
            byte critg,
            byte critDragon,
            int nangDong,
            long hp,
            long mp) {
        this.limitPower = limitPower;
        this.power = Math.max(0L, power);
        this.tiemNang = Math.max(0L, tiemNang);
        this.stamina = stamina;
        this.maxStamina = maxStamina;
        this.hpg = Math.max(1L, hpg);
        this.mpg = Math.max(1L, mpg);
        this.dameg = Math.max(1L, dameg);
        this.defg = Math.max(0L, defg);
        this.critg = critg;
        this.critDragon = critDragon;
        this.nangDong = nangDong;
        this.hp = Math.max(1L, hp);
        this.mp = Math.max(0L, mp);
    }

    public static PlayerStats defaultForGender(int gender) {
        long baseHp = gender == 0 ? 200L : (gender == 1 ? 100L : 100L);
        long baseMp = gender == 1 ? 200L : 100L;
        long baseDame = gender == 2 ? 15L : 12L;
        return new PlayerStats(
                (byte) 0, 2000L, 2000L, (short) 1000, (short) 1000,
                baseHp, baseMp, baseDame, 0L, (byte) 0, (byte) 0, 0, baseHp, baseMp
        );
    }

    public byte limitPower() { return limitPower; }
    public long power() { return power; }
    public long tiemNang() { return tiemNang; }
    public short stamina() { return stamina; }
    public short maxStamina() { return maxStamina; }
    public long hpg() { return hpg; }
    public long mpg() { return mpg; }
    public long dameg() { return dameg; }
    public long defg() { return defg; }
    public byte critg() { return critg; }
    public byte critDragon() { return critDragon; }
    public int nangDong() { return nangDong; }
    public long hp() { return hp; }
    public long mp() { return mp; }
    public byte speed() { return 6; }

    public synchronized void addPower(long delta) {
        if (delta > 0) {
            this.power = Math.min(Long.MAX_VALUE - 1, this.power + delta);
        }
    }

    public synchronized void addTiemNang(long delta) {
        if (delta > 0) {
            this.tiemNang = Math.min(Long.MAX_VALUE - 1, this.tiemNang + delta);
        }
    }
}
