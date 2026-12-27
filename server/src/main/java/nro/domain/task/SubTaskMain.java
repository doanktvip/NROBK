package nro.domain.task;

import java.util.Arrays;

/**
 * Data-driven model for a single step in {@code task_sub_template}.
 * Supports scalar IDs, arrays of IDs, and per-planet maps ({@code {"0":..., "1":..., "2":...}})
 * parsed from {@code task_sub_template.by_planet}.
 */
public class SubTaskMain {

    private static final int[] EMPTY_IDS = new int[0];

    public short count;

    public int step;

    public String name;

    public short maxCount;

    public long rawMaxCount;

    public String notify;

    public String npcSay;

    public byte npcId;

    public short mapId;

    public String objectiveType;

    public String byPlanetJson;

    public int[][] npcIdsByPlanet = {EMPTY_IDS, EMPTY_IDS, EMPTY_IDS};

    public int[][] mapIdsByPlanet = {EMPTY_IDS, EMPTY_IDS, EMPTY_IDS};

    public int[][] targetIdsByPlanet = {EMPTY_IDS, EMPTY_IDS, EMPTY_IDS};

    public int[][] bossIdsByPlanet = {EMPTY_IDS, EMPTY_IDS, EMPTY_IDS};

    public int[][] itemIdsByPlanet = {EMPTY_IDS, EMPTY_IDS, EMPTY_IDS};

    public int[][] hintMapIdsByPlanet = {EMPTY_IDS, EMPTY_IDS, EMPTY_IDS};

    public int[][] hintNpcIdsByPlanet = {EMPTY_IDS, EMPTY_IDS, EMPTY_IDS};

    public int[][] openMapIdsByPlanet = {EMPTY_IDS, EMPTY_IDS, EMPTY_IDS};

    public int[][] openNpcIdsByPlanet = {EMPTY_IDS, EMPTY_IDS, EMPTY_IDS};

    public long requiredPower = -1L;

    public long requiredDamage = -1L;

    public double dropRate = -1.0;

    public String dungeonCode;

    public boolean clanShare;

    public boolean requireWin;

    public int minLevel;

    public int minMembers;

    public int[] phases = EMPTY_IDS;

    public SubTaskMain() {
        this.npcId = -1;
        this.mapId = -1;
    }

    public SubTaskMain(SubTaskMain stm) {
        this.count = 0;
        this.step = stm.step;
        this.name = stm.name;
        this.maxCount = stm.maxCount;
        this.rawMaxCount = stm.rawMaxCount;
        this.npcId = stm.npcId;
        this.mapId = stm.mapId;
        this.notify = stm.notify;
        this.npcSay = stm.npcSay;
        this.objectiveType = stm.objectiveType;
        this.byPlanetJson = stm.byPlanetJson;
        this.npcIdsByPlanet = copyMatrix(stm.npcIdsByPlanet);
        this.mapIdsByPlanet = copyMatrix(stm.mapIdsByPlanet);
        this.targetIdsByPlanet = copyMatrix(stm.targetIdsByPlanet);
        this.bossIdsByPlanet = copyMatrix(stm.bossIdsByPlanet);
        this.itemIdsByPlanet = copyMatrix(stm.itemIdsByPlanet);
        this.hintMapIdsByPlanet = copyMatrix(stm.hintMapIdsByPlanet);
        this.hintNpcIdsByPlanet = copyMatrix(stm.hintNpcIdsByPlanet);
        this.openMapIdsByPlanet = copyMatrix(stm.openMapIdsByPlanet);
        this.openNpcIdsByPlanet = copyMatrix(stm.openNpcIdsByPlanet);
        this.requiredPower = stm.requiredPower;
        this.requiredDamage = stm.requiredDamage;
        this.dropRate = stm.dropRate;
        this.dungeonCode = stm.dungeonCode;
        this.clanShare = stm.clanShare;
        this.requireWin = stm.requireWin;
        this.minLevel = stm.minLevel;
        this.minMembers = stm.minMembers;
        this.phases = Arrays.copyOf(stm.phases, stm.phases.length);
    }

    private static int[][] copyMatrix(int[][] src) {
        int[][] out = new int[src.length][];
        for (int i = 0; i < src.length; i++) {
            out[i] = src[i] != null ? Arrays.copyOf(src[i], src[i].length) : EMPTY_IDS;
        }
        return out;
    }

    private static int[] idsForPlanet(int[][] matrix, int planet) {
        if (matrix == null || planet < 0 || planet >= matrix.length || matrix[planet] == null) {
            return EMPTY_IDS;
        }
        return matrix[planet];
    }

    private static boolean contains(int[] ids, int value) {
        for (int id : ids) {
            if (id == value) {
                return true;
            }
        }
        return false;
    }

    public int getNpcIdForPlanet(int planet) {
        int[] ids = idsForPlanet(npcIdsByPlanet, planet);
        return ids.length > 0 ? ids[0] : npcId;
    }

    public int getMapIdForPlanet(int planet) {
        int[] ids = idsForPlanet(mapIdsByPlanet, planet);
        return ids.length > 0 ? ids[0] : mapId;
    }

    public boolean hasObjective(String type) {
        return objectiveType != null && objectiveType.equalsIgnoreCase(type);
    }

    public boolean hasMapRestriction(int planet) {
        return idsForPlanet(mapIdsByPlanet, planet).length > 0;
    }

    public boolean matchesMap(int planet, int targetMapId) {
        int[] ids = idsForPlanet(mapIdsByPlanet, planet);
        return ids.length == 0 || contains(ids, targetMapId);
    }

    public boolean matchesExplicitMap(int planet, int targetMapId) {
        int[] ids = idsForPlanet(mapIdsByPlanet, planet);
        return ids.length > 0 && contains(ids, targetMapId);
    }

    public boolean matchesNpc(int planet, int targetNpcId) {
        int[] ids = idsForPlanet(npcIdsByPlanet, planet);
        if (ids.length > 0) {
            return contains(ids, targetNpcId);
        }
        return npcId >= 0 && npcId == targetNpcId;
    }

    public boolean matchesTarget(int planet, int targetId) {
        int[] ids = idsForPlanet(targetIdsByPlanet, planet);
        return ids.length > 0 && contains(ids, targetId);
    }

    public boolean matchesBoss(int planet, int bossId) {
        int[] bIds = idsForPlanet(bossIdsByPlanet, planet);
        if (bIds.length > 0) {
            return contains(bIds, bossId);
        }
        int[] tIds = idsForPlanet(targetIdsByPlanet, planet);
        return tIds.length > 0 && contains(tIds, bossId);
    }

    public boolean matchesItem(int planet, int targetItemId) {
        int[] ids = idsForPlanet(itemIdsByPlanet, planet);
        return ids.length > 0 && contains(ids, targetItemId);
    }

    public long getPowerThreshold() {
        if (requiredPower > 0) {
            return requiredPower;
        }
        return rawMaxCount > 1 ? rawMaxCount : maxCount;
    }

    public long getDamageThreshold() {
        if (requiredDamage > 0) {
            return requiredDamage;
        }
        return rawMaxCount > 1 ? rawMaxCount : maxCount;
    }
}
