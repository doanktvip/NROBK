package nro.domain.boss.manager;

import java.util.List;
import java.util.Set;
import nro.consts.MapType;
import nro.db.repository.common.BossRepository;
import nro.domain.boss.AppearType;
import nro.domain.boss.Boss;
import nro.domain.boss.BossData;
import nro.domain.boss.BossStatus;
import nro.domain.event.EventManager;
import nro.domain.world.map.Map;
import nro.domain.world.map.MapService;
import nro.utils.Logger;

public class BossSyncService {

    public static final Set<String> AUTO_SPAWN_GROUPS = Set.of("WORLD", "MAIN_TASK", "MINI", "BROLY");
    public static byte ratioReward = 10;

    private static volatile BossSyncService instance;

    private BossSyncService() {
    }

    public static BossSyncService gI() {
        BossSyncService current = instance;
        if (current == null) {
            synchronized (BossSyncService.class) {
                current = instance;
                if (current == null) {
                    current = new BossSyncService();
                    instance = current;
                }
            }
        }
        return current;
    }

    public void loadBoss() {
        int spawnedCount = 0;
        for (BossRepository.BossTemplateMeta meta : BossRepository.getAllBossMeta()) {
            if (!isAutoSpawnEligible(meta)) {
                continue;
            }
            int targetCount = Math.max(1, meta.maxAlive());
            for (int i = 0; i < targetCount; i++) {
                if (BossFactory.gI().createBoss(meta.id()) != null) {
                    spawnedCount++;
                }
            }
        }
        Logger.success("Loaded " + spawnedCount + " world/task/mini/broly bosses from boss_template.\n");
    }

    /**
     * Reconciles active world bosses with {@link BossRepository} after a hot-reload from WebBaKhi:
     * removes resting bosses that were disabled ({@code is_active = 0}) and spawns missing instances
     * for newly enabled bosses or increased {@code max_alive}.
     */
    public synchronized void syncWorldBossesWithDb() {
        for (BossRepository.BossTemplateMeta meta : BossRepository.getAllBossMeta()) {
            boolean hasEventCode = meta.eventCode() != null && !meta.eventCode().isBlank();
            boolean eventInactive = hasEventCode && !EventManager.isEventActive(meta.eventCode());
            if (!meta.active() || eventInactive) {
                for (Boss existing : BossRegistry.gI().findAllById(meta.id())) {
                    existing.despawnAndDetachPermanently();
                }
                continue;
            }
            if (!isAutoSpawnEligible(meta)) {
                continue;
            }
            int desired = Math.max(1, meta.maxAlive());
            if (hasEventCode) {
                List<Boss> existing = BossRegistry.gI().findAllById(meta.id());
                int current = existing.size();
                if (current > desired) {
                    for (int i = desired; i < current; i++) {
                        existing.get(i).despawnAndDetachPermanently();
                    }
                } else {
                    for (int i = current; i < desired; i++) {
                        BossFactory.gI().createBoss(meta.id());
                    }
                }
            } else {
                int current = BossRegistry.gI().countActiveInstances(meta.id());
                if (current > desired) {
                    BossRegistry.gI().removeExcessRestingBossesById(meta.id(), current - desired);
                } else {
                    for (int i = current; i < desired; i++) {
                        BossFactory.gI().createBoss(meta.id());
                    }
                }
            }
        }
    }

    public record ForceRespawnResult(int bossId, int respawnedCount, int spawnedCount, int totalActive) {
    }

    /**
     * Forces immediate respawn of all existing instances of {@code bossId} across all buckets
     * (and spawns missing instances up to {@code max_alive} if none or fewer exist).
     * Only auto-spawn-eligible bosses ({@link #isAutoSpawnEligible}) are allowed.
     *
     * @return {@link ForceRespawnResult}, or {@code null} if {@code bossId} is missing, inactive,
     *         or not eligible for manual force-respawn.
     */
    public synchronized ForceRespawnResult forceRespawnBoss(int bossId) {
        BossRepository.BossTemplateMeta meta = BossRepository.getBossMeta(bossId);
        if (meta == null || !isAutoSpawnEligible(meta)) {
            return null;
        }

        int desired = Math.max(1, meta.maxAlive());
        List<Boss> existing = BossRegistry.gI().findAllById(bossId);
        int respawned = 0;
        for (int i = 0; i < existing.size(); i++) {
            if (i < desired) {
                existing.get(i).prepareForForceRespawn();
                respawned++;
            } else {
                existing.get(i).despawnAndDetachPermanently();
            }
        }

        int spawned = 0;
        for (int i = existing.size(); i < desired; i++) {
            Boss created = BossFactory.gI().createBoss(bossId);
            if (created != null) {
                created.changeStatus(BossStatus.RESPAWN);
                spawned++;
            }
        }

        return new ForceRespawnResult(bossId, respawned, spawned, respawned + spawned);
    }

    public static boolean isAutoSpawnEligible(BossRepository.BossTemplateMeta meta) {
        if (meta == null
                || !meta.active()
                || meta.typeAppear() != AppearType.DEFAULT_APPEAR) {
            return false;
        }
        if (meta.eventCode() != null && !meta.eventCode().isBlank()) {
            if (!EventManager.isEventActive(meta.eventCode())) {
                return false;
            }
            return !pointsOnlyToNonWorldMaps(meta.id());
        }
        if (meta.bossGroup() == null || !AUTO_SPAWN_GROUPS.contains(meta.bossGroup())) {
            return false;
        }
        return !pointsOnlyToNonWorldMaps(meta.id());
    }

    private static boolean pointsOnlyToNonWorldMaps(int bossId) {
        List<BossData> phases = BossRepository.getBossData(bossId);
        if (phases.isEmpty()) {
            return false;
        }
        int[] mapJoin = phases.get(0).getMapJoin();
        if (mapJoin == null || mapJoin.length == 0) {
            return false;
        }
        boolean foundAnyMap = false;
        for (int mapId : mapJoin) {
            Map map = MapService.gI().getMapById(mapId);
            if (map == null) {
                return false;
            }
            foundAnyMap = true;
            if (map.mapType != MapType.SOLO_DUNGEON && map.mapType != MapType.OFFLINE) {
                return false;
            }
        }
        return foundAnyMap;
    }
}
