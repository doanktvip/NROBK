package nro.domain.player;

/**
 * Tiền tệ nhân vật lưu trong cột JSON `data_inventory`:
 * [gold, gem, ruby, capsule_bang, diem_nap, diem_san_boss].
 */
public final class PlayerCurrency {

    private long gold;
    private int gem;
    private int ruby;
    private int capsuleBang;
    private int diemNap;
    private int diemSanBoss;

    public PlayerCurrency(long gold, int gem, int ruby, int capsuleBang, int diemNap, int diemSanBoss) {
        this.gold = Math.max(0L, gold);
        this.gem = Math.max(0, gem);
        this.ruby = Math.max(0, ruby);
        this.capsuleBang = Math.max(0, capsuleBang);
        this.diemNap = Math.max(0, diemNap);
        this.diemSanBoss = Math.max(0, diemSanBoss);
    }

    public static PlayerCurrency defaultNew() {
        return new PlayerCurrency(2_000L, 20, 0, 0, 0, 0);
    }

    public long gold() {
        return gold;
    }

    public int gem() {
        return gem;
    }

    public int ruby() {
        return ruby;
    }

    public int capsuleBang() {
        return capsuleBang;
    }

    public int diemNap() {
        return diemNap;
    }

    public int diemSanBoss() {
        return diemSanBoss;
    }

    public synchronized void addGold(long delta) {
        if (delta > 0) {
            this.gold = Math.min(2_000_000_000L, this.gold + delta);
        }
    }

    public synchronized void addGem(int delta) {
        if (delta > 0) {
            this.gem = (int) Math.min(Integer.MAX_VALUE, (long) this.gem + delta);
        }
    }

    public synchronized void addRuby(int delta) {
        if (delta > 0) {
            this.ruby = (int) Math.min(Integer.MAX_VALUE, (long) this.ruby + delta);
        }
    }
}
