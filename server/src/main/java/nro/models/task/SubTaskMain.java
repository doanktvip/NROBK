package nro.models.task;

import java.util.Arrays;

/**
 *
 * @author By Mr Blue
 *
 */
public class SubTaskMain {

    public short count;

    public int step;

    public String name;

    public short maxCount;

    public String notify;

    public byte npcId;

    public short mapId;

    public String objectiveType;

    public String byPlanetJson;

    public int[] npcIdsByPlanet = {-1, -1, -1};

    public int[] mapIdsByPlanet = {-1, -1, -1};

    public int[] targetIdsByPlanet = {-1, -1, -1};

    public int[] itemIdsByPlanet = {-1, -1, -1};

    public SubTaskMain() {
        this.npcId = -1;
        this.mapId = -1;
    }

    public SubTaskMain(SubTaskMain stm) {
        this.count = 0;
        this.step = stm.step;
        this.name = stm.name;
        this.maxCount = stm.maxCount;
        this.npcId = stm.npcId;
        this.mapId = stm.mapId;
        this.notify = stm.notify;
        this.objectiveType = stm.objectiveType;
        this.byPlanetJson = stm.byPlanetJson;
        this.npcIdsByPlanet = Arrays.copyOf(stm.npcIdsByPlanet, stm.npcIdsByPlanet.length);
        this.mapIdsByPlanet = Arrays.copyOf(stm.mapIdsByPlanet, stm.mapIdsByPlanet.length);
        this.targetIdsByPlanet = Arrays.copyOf(stm.targetIdsByPlanet, stm.targetIdsByPlanet.length);
        this.itemIdsByPlanet = Arrays.copyOf(stm.itemIdsByPlanet, stm.itemIdsByPlanet.length);
    }

    public int getNpcIdForPlanet(int planet) {
        if (planet >= 0 && planet < npcIdsByPlanet.length && npcIdsByPlanet[planet] >= 0) {
            return npcIdsByPlanet[planet];
        }
        return npcId;
    }

    public int getMapIdForPlanet(int planet) {
        if (planet >= 0 && planet < mapIdsByPlanet.length && mapIdsByPlanet[planet] >= 0) {
            return mapIdsByPlanet[planet];
        }
        return mapId;
    }
}
