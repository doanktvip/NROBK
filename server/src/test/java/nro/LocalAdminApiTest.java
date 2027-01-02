package nro;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import nro.app.Manager;
import nro.app.admin.LocalAdminApi;
import nro.consts.ConstPlayer;
import nro.db.codec.JsonCodec;
import nro.db.repository.common.BossRepository;
import nro.db.repository.common.MapRepository;
import nro.domain.boss.AppearType;
import nro.domain.boss.BossData;
import nro.domain.boss.BossStatus;
import nro.domain.boss.manager.BossBucketType;
import nro.domain.boss.manager.BossRegistry;
import nro.domain.world.map.Map;
import nro.domain.world.map.Zone;
import nro.domain.world.mob.Mob;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LocalAdminApiTest {

    private static final String TEST_SECRET = "unit-test-secret-0123456789abcdef";

    private LocalAdminApi api;
    private HttpClient http;
    private String baseUrl;

    @BeforeEach
    void setUp() throws Exception {
        api = new LocalAdminApi(true, "127.0.0.1", 0, TEST_SECRET);
        api.start();
        http = HttpClient.newHttpClient();
        baseUrl = "http://127.0.0.1:" + api.getBoundPort();
    }

    @AfterEach
    void tearDown() {
        if (api != null) {
            api.stop();
        }
    }

    @Test
    void rejectsMissingOrWrongSecretWith401() throws Exception {
        HttpRequest noSecret = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/admin/health"))
                .GET()
                .build();
        HttpResponse<String> r1 = http.send(noSecret, HttpResponse.BodyHandlers.ofString());
        assertEquals(401, r1.statusCode());
        assertFalse(JsonCodec.parseObject(r1.body()).get("ok").getAsBoolean());

        HttpRequest wrongSecret = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/admin/health"))
                .header("X-Admin-Secret", "wrong-secret")
                .GET()
                .build();
        HttpResponse<String> r2 = http.send(wrongSecret, HttpResponse.BodyHandlers.ofString());
        assertEquals(401, r2.statusCode());
    }

    @Test
    void healthEndpointReturnsValidJsonMatchingServerHealthService() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/admin/health"))
                .header("X-Admin-Secret", TEST_SECRET)
                .GET()
                .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, res.statusCode());

        JsonObject root = JsonCodec.parseObject(res.body());
        assertTrue(root.get("ok").getAsBoolean());
        JsonObject data = root.getAsJsonObject("data");
        assertNotNull(data);
        assertTrue(data.has("online_players"));
        assertTrue(data.has("rate_exp_server"));
        assertTrue(data.has("max_player"));
        assertTrue(data.has("maintenance_running"));
        assertTrue(data.has("vs_item"));
        assertTrue(data.has("uptime_ms"));
        assertTrue(data.has("memory_used_mb"));
        assertTrue(data.has("memory_max_mb"));
        assertTrue(data.has("server_id"));
    }

    @Test
    void unknownEndpointReturns404() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/admin/does-not-exist"))
                .header("X-Admin-Secret", TEST_SECRET)
                .GET()
                .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        assertEquals(404, res.statusCode());
        assertFalse(JsonCodec.parseObject(res.body()).get("ok").getAsBoolean());
    }

    @Test
    void reloadEndpointsAreRegisteredAndEnforcePost() throws Exception {
        for (String path : new String[]{
            "/api/admin/reload/clan-flags",
            "/api/admin/reload/power-limits",
            "/api/admin/reload/map-mobs"
        }) {
            HttpRequest getReq = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .header("X-Admin-Secret", TEST_SECRET)
                    .GET()
                    .build();
            HttpResponse<String> res = http.send(getReq, HttpResponse.BodyHandlers.ofString());
            assertEquals(405, res.statusCode(), "Expected 405 Method Not Allowed on GET " + path);
        }
    }

    @Test
    void applyMapMobsRowsHotReloadsStatsAndGuardsMismatchSafely() {
        Map testMap = new Map(
                999, "Test Map", (byte) 0, (byte) 1, (byte) 0, (byte) 0, (byte) 0,
                new int[][]{{0}}, new int[]{0}, 0, 15, List.of()
        );
        Zone zone = new Zone(testMap, 0, 15);
        testMap.zones.add(zone);

        Mob fullHpMob = new Mob();
        fullHpMob.id = 0;
        fullHpMob.tempId = 5;
        fullHpMob.level = 1;
        fullHpMob.point.setHpFull(1000L);
        fullHpMob.point.sethp(1000L);
        fullHpMob.point.dame = 50L;
        zone.mobs.add(fullHpMob);

        Mob damagedMob = new Mob();
        damagedMob.id = 1;
        damagedMob.tempId = 6;
        damagedMob.level = 2;
        damagedMob.point.setHpFull(2000L);
        damagedMob.point.sethp(800L);
        damagedMob.point.dame = 100L;
        zone.mobs.add(damagedMob);

        Manager.MAPS.add(testMap);
        try {
            List<MapRepository.MobSpawnRow> rows = List.of(
                    new MapRepository.MobSpawnRow(5, 10, 5000L, 350L, 25, 95, "cap_percent", 12.5, (short) 100, (short) 200, 7500),
                    new MapRepository.MobSpawnRow(6, 12, 600L, 0L, -5, -10, "", -2.0, (short) 150, (short) 200, -100),
                    new MapRepository.MobSpawnRow(7, 15, 9000L, 500L, 10, 10, "normal", 0.0, (short) 200, (short) 200, 3000)
            );

            int updated = Manager.applyMapMobsRows(Collections.singletonMap(999, rows));
            assertEquals(2, updated);

            assertEquals((byte) 10, fullHpMob.level);
            assertEquals(5000L, fullHpMob.point.getHpFull());
            assertEquals(5000L, fullHpMob.point.hp);
            assertEquals(350L, fullHpMob.point.dame);
            assertEquals(25, fullHpMob.point.def);
            assertEquals(80, fullHpMob.point.dodge);
            assertEquals("cap_percent", fullHpMob.damageMode);
            assertEquals(12.5, fullHpMob.damageCapValue);
            assertEquals(7500, fullHpMob.respawnMs);

            assertEquals((byte) 12, damagedMob.level);
            assertEquals(600L, damagedMob.point.getHpFull());
            assertEquals(600L, damagedMob.point.hp);
            assertEquals(0L, damagedMob.point.dame);
            assertEquals(0, damagedMob.point.def);
            assertEquals(0, damagedMob.point.dodge);
            assertEquals("normal", damagedMob.damageMode);
            assertEquals(0.0, damagedMob.damageCapValue);
            assertEquals(0, damagedMob.respawnMs);
        } finally {
            Manager.MAPS.remove(testMap);
        }
    }

    @Test
    void syncAccountDeduplicatesByIdempotencyKey() throws Exception {
        String payload = "{\"account_id\":999999,\"vnd_delta\":50000,\"idempotency_key\":\"topup-tx-42\"}";
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/admin/player/sync-account"))
                .header("X-Admin-Secret", TEST_SECRET)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();

        HttpResponse<String> first = http.send(req, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, first.statusCode());
        JsonObject firstRoot = JsonCodec.parseObject(first.body());
        assertTrue(firstRoot.get("ok").getAsBoolean());
        assertFalse(firstRoot.getAsJsonObject("data").get("duplicate").getAsBoolean());

        HttpResponse<String> second = http.send(req, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, second.statusCode());
        JsonObject secondRoot = JsonCodec.parseObject(second.body());
        assertTrue(secondRoot.get("ok").getAsBoolean());
        assertTrue(secondRoot.getAsJsonObject("data").get("duplicate").getAsBoolean());
    }

    @Test
    void bossRespawnEndpointValidatesAndForcesImmediateRespawn() throws Exception {
        int activeBossId = -60501;
        int inactiveBossId = -60502;
        try {
            BossData sample = BossData.builder()
                    .name("RespawnApiBoss")
                    .gender(ConstPlayer.XAYDA)
                    .outfit(new short[]{100, 101, 102, -1, -1, -1})
                    .dame(1000L)
                    .hp(new long[]{100_000L})
                    .mapJoin(new int[]{6})
                    .skillTemp(new int[][]{{0, 1}})
                    .secondsRest(600)
                    .typeAppear(AppearType.DEFAULT_APPEAR)
                    .build();
            BossRepository.BossTemplateMeta activeMeta = new BossRepository.BossTemplateMeta(
                    activeBossId, "RESPAWN_API_ON", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "WORLD", true, AppearType.DEFAULT_APPEAR);
            BossRepository.BossTemplateMeta inactiveMeta = new BossRepository.BossTemplateMeta(
                    inactiveBossId, "RESPAWN_API_OFF", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "WORLD", false, AppearType.DEFAULT_APPEAR);

            BossRepository.replaceCachesAtomic(
                    java.util.Map.of(activeBossId, List.of(sample), inactiveBossId, List.of(sample)),
                    java.util.Map.of(activeBossId, activeMeta, inactiveBossId, inactiveMeta),
                    java.util.Map.of()
            );
            Manager.BOSS_TEMPLATES = new ConcurrentHashMap<>(java.util.Map.of(activeBossId, List.of(sample)));

            // 1. GET -> 405
            HttpRequest getReq = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/admin/boss/respawn"))
                    .header("X-Admin-Secret", TEST_SECRET)
                    .GET()
                    .build();
            assertEquals(405, http.send(getReq, HttpResponse.BodyHandlers.ofString()).statusCode());

            // 2. Missing boss_id -> 400
            HttpRequest missingReq = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/admin/boss/respawn"))
                    .header("X-Admin-Secret", TEST_SECRET)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{}"))
                    .build();
            assertEquals(400, http.send(missingReq, HttpResponse.BodyHandlers.ofString()).statusCode());

            // 3. Unknown boss -> 404
            HttpRequest notFoundReq = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/admin/boss/respawn"))
                    .header("X-Admin-Secret", TEST_SECRET)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"boss_id\":-999999}"))
                    .build();
            assertEquals(404, http.send(notFoundReq, HttpResponse.BodyHandlers.ofString()).statusCode());

            // 4. Inactive boss -> 400
            HttpRequest inactiveReq = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/admin/boss/respawn"))
                    .header("X-Admin-Secret", TEST_SECRET)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"boss_id\":" + inactiveBossId + "}"))
                    .build();
            assertEquals(400, http.send(inactiveReq, HttpResponse.BodyHandlers.ofString()).statusCode());

            // 5. Active boss (none spawned yet) -> 200 & spawns 1 in RESPAWN status
            HttpRequest firstRespawn = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/admin/boss/respawn"))
                    .header("X-Admin-Secret", TEST_SECRET)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"boss_id\":" + activeBossId + "}"))
                    .build();
            HttpResponse<String> firstRes = http.send(firstRespawn, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, firstRes.statusCode());
            JsonObject firstData = JsonCodec.parseObject(firstRes.body()).getAsJsonObject("data");
            assertEquals(0, firstData.get("respawned").getAsInt());
            assertEquals(1, firstData.get("spawned").getAsInt());
            assertEquals(1, BossRegistry.gI().bucket(BossBucketType.WORLD).getBosses().size());
            assertEquals(BossStatus.RESPAWN, BossRegistry.gI().bucket(BossBucketType.WORLD).getBoss(0).bossStatus);

            // 6. Active boss (already exists, put back to REST) -> 200 & forces existing to RESPAWN with idempotency_key
            BossRegistry.gI().bucket(BossBucketType.WORLD).getBoss(0).changeStatus(BossStatus.REST);
            HttpRequest idempotentReq = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/admin/boss/respawn"))
                    .header("X-Admin-Secret", TEST_SECRET)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"boss_id\":" + activeBossId + ",\"idempotency_key\":\"boss-respawn-key-1\"}"))
                    .build();
            HttpResponse<String> secondRes = http.send(idempotentReq, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, secondRes.statusCode());
            JsonObject secondData = JsonCodec.parseObject(secondRes.body()).getAsJsonObject("data");
            assertFalse(secondData.get("duplicate").getAsBoolean());
            assertEquals(1, secondData.get("respawned").getAsInt());
            assertEquals(0, secondData.get("spawned").getAsInt());
            assertEquals(BossStatus.RESPAWN, BossRegistry.gI().bucket(BossBucketType.WORLD).getBoss(0).bossStatus);

            // 7. Duplicate idempotency_key -> 200 with duplicate=true
            HttpResponse<String> dupRes = http.send(idempotentReq, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, dupRes.statusCode());
            assertTrue(JsonCodec.parseObject(dupRes.body()).getAsJsonObject("data").get("duplicate").getAsBoolean());
        } finally {
            BossRegistry.gI().clearAll();
            BossRepository.replaceCachesAtomic(java.util.Map.of(), java.util.Map.of(), java.util.Map.of());
            Manager.BOSS_TEMPLATES = new ConcurrentHashMap<>();
        }
    }

    @Test
    void emptyConfiguredSecretRejectsAllRequests() throws Exception {
        LocalAdminApi unconfigured = new LocalAdminApi(true, "127.0.0.1", 0, "");
        unconfigured.start();
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:" + unconfigured.getBoundPort() + "/api/admin/health"))
                    .header("X-Admin-Secret", "")
                    .GET()
                    .build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            assertEquals(401, res.statusCode());
        } finally {
            unconfigured.stop();
        }
    }
}
