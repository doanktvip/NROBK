package nro;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import nro.app.admin.LocalAdminApi;
import nro.db.codec.JsonCodec;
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
    void clanFlagsAndPowerLimitsReloadEndpointsAreRegistered() throws Exception {
        for (String path : new String[]{"/api/admin/reload/clan-flags", "/api/admin/reload/power-limits"}) {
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
