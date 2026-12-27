package nro.protocol;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import nro.data.DataRegistry;
import nro.data.DataSnapshot;
import nro.data.model.BgItemTemplate;
import nro.data.model.Caption;
import nro.data.model.ImgByName;
import nro.data.model.MapTemplate;
import nro.data.model.MobTemplate;
import nro.data.model.NClassTemplate;
import nro.data.model.NpcTemplate;
import nro.data.model.SkillTemplate;
import nro.network.GameSession;
import nro.network.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Xử lý chuỗi khởi tạo dữ liệu Client (`-28`) và trả tài nguyên tĩnh (`-67`, `-66`, `-74`, `-32`, `11`, `12`)
 * đọc từ thư mục `server.data.dir`.
 */
public final class GameDataPresenter {

    public static final byte VS_DATA = 1;
    public static final byte VS_MAP = 3; // khớp layer_mode cuối gói NRmap trong Controller.cs
    public static final byte VS_SKILL = 1;

    private static final Logger LOG = LoggerFactory.getLogger(GameDataPresenter.class);

    private static final long[] DEFAULT_EXPS = {
            0L, 1_500L, 15_000L, 40_000L, 90_000L, 170_000L, 340_000L, 700_000L,
            1_500_000L, 15_000_000L, 150_000_000L, 1_500_000_000L, 5_000_000_000L,
            10_000_000_000L, 40_000_000_000L, 50_010_000_000L, 60_010_000_000L,
            70_010_000_000L, 80_010_000_000L, 100_010_000_000L
    };

    private final DataRegistry registry;
    private final ItemDataPresenter itemDataPresenter;
    private final Path dataDir;

    public GameDataPresenter(DataRegistry registry, ItemDataPresenter itemDataPresenter, Path dataDir) {
        this.registry = Objects.requireNonNull(registry, "DataRegistry must not be null");
        this.itemDataPresenter = Objects.requireNonNull(itemDataPresenter, "ItemDataPresenter must not be null");
        this.dataDir = Objects.requireNonNull(dataDir, "dataDir must not be null");
    }

    public void sendDataVersion(GameSession session) {
        Message msg = new Message(-28);
        try {
            msg.writer().writeByte(4);
            msg.writer().writeByte(VS_DATA);
            msg.writer().writeByte(VS_MAP);
            msg.writer().writeByte(VS_SKILL);
            msg.writer().writeByte(ItemDataPresenter.VS_ITEM);
            msg.writer().writeByte(0);
            msg.writer().writeByte(DEFAULT_EXPS.length);
            for (long exp : DEFAULT_EXPS) {
                msg.writer().writeLong(exp);
            }
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to send data version to session={}", session.id(), e);
        }
    }

    public void sendUpdateData(GameSession session) {
        Message msg = new Message(-87);
        try {
            msg.writer().writeByte(VS_DATA);
            writeAssetChunk(msg, dataDir.resolve("update_data/dart"));
            writeAssetChunk(msg, dataDir.resolve("update_data/arrow"));
            writeAssetChunk(msg, dataDir.resolve("update_data/effect"));
            writeAssetChunk(msg, dataDir.resolve("update_data/image"));
            writeAssetChunk(msg, dataDir.resolve("update_data/part"));
            writeAssetChunk(msg, dataDir.resolve("update_data/skill"));
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to send updateData to session={}", session.id(), e);
        }
    }

    public void sendUpdateMap(GameSession session) {
        DataSnapshot snap = registry.snapshot();
        List<MapTemplate> maps = new ArrayList<>(snap.maps().values());
        maps.sort(Comparator.comparingInt(MapTemplate::id));
        List<NpcTemplate> npcs = new ArrayList<>(snap.npcs().values());
        npcs.sort(Comparator.comparingInt(NpcTemplate::id));
        List<MobTemplate> mobs = new ArrayList<>(snap.mobs().values());
        mobs.sort(Comparator.comparingInt(MobTemplate::id));

        Message msg = new Message(-28);
        try {
            msg.writer().writeByte(6);
            msg.writer().writeByte(VS_MAP);

            msg.writer().writeByte(maps.size());
            for (MapTemplate m : maps) {
                msg.writer().writeUTF(m.name());
            }

            msg.writer().writeByte(npcs.size());
            for (NpcTemplate npc : npcs) {
                msg.writer().writeUTF(npc.name());
                msg.writer().writeShort(npc.head());
                msg.writer().writeShort(npc.body());
                msg.writer().writeShort(npc.leg());
                msg.writer().writeByte(0); // menu count
            }

            msg.writer().writeByte(mobs.size());
            for (MobTemplate mob : mobs) {
                msg.writer().writeByte(mob.type());
                msg.writer().writeUTF(mob.name());
                msg.writer().writeInt(100);
                msg.writer().writeByte(mob.rangeMove());
                msg.writer().writeByte(mob.speed());
                msg.writer().writeByte(mob.dartType());
            }

            // layer_mode theo đúng Controller.cs::createMap() dòng 4491
            for (NpcTemplate npc : npcs) {
                msg.writer().writeByte(npc.layerMode());
            }
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to send updateMap to session={}", session.id(), e);
        }
    }

    public void sendUpdateSkill(GameSession session) {
        DataSnapshot snap = registry.snapshot();
        List<NClassTemplate> classes = new ArrayList<>(snap.nClasses().values());
        classes.sort(Comparator.comparingInt(NClassTemplate::id));

        Message msg = new Message(-28);
        try {
            msg.writer().writeByte(7);
            msg.writer().writeByte(VS_SKILL);
            msg.writer().writeByte(0); // sOptionTemplates count
            msg.writer().writeByte(classes.size());
            for (NClassTemplate nc : classes) {
                msg.writer().writeUTF(nc.name());
                List<SkillTemplate> templates = snap.skillsByClass().getOrDefault(nc.id(), List.of());
                msg.writer().writeByte(templates.size());
                for (SkillTemplate st : templates) {
                    msg.writer().writeByte(st.id());
                    msg.writer().writeUTF(st.name());
                    msg.writer().writeByte(st.maxPoint());
                    msg.writer().writeByte(st.manaUseType());
                    msg.writer().writeByte(st.type());
                    msg.writer().writeShort(st.iconId());
                    msg.writer().writeUTF(st.damInfo());
                    msg.writer().writeUTF(st.damInfo()); // description
                    writeSkillLevels(msg, st.skillsJson());
                }
            }
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to send updateSkill to session={}", session.id(), e);
        }
    }

    public void sendUpdateItem(GameSession session) {
        itemDataPresenter.sendUpdateItem(session);
    }

    /**
     * Gửi toàn bộ nội dung file `map/tile_set_info` (`cmd = -82`).
     */
    public void sendTileSetInfo(GameSession session) {
        if (session == null || !session.isConnected()) {
            return;
        }
        Message msg = buildTileSetInfoMessage();
        if (msg != null) {
            session.sendMessage(msg);
        }
    }

    Message buildTileSetInfoMessage() {
        Path path = dataDir.resolve("map/tile_set_info");
        byte[] bytes = readFileOrWarn(path);
        if (bytes.length == 0) {
            return null;
        }
        Message msg = new Message(-82);
        try {
            msg.writer().write(bytes);
            return msg;
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to build tileSetInfo (-82)", e);
            return null;
        }
    }

    /**
     * Gửi bảng version icon nhỏ (`cmd = -77`, maxSmallVersion = 32767).
     */
    public void sendSmallVersion(GameSession session) {
        if (session == null || !session.isConnected()) {
            return;
        }
        Message msg = buildSmallVersionMessage();
        if (msg != null) {
            session.sendMessage(msg);
        }
    }

    Message buildSmallVersionMessage() {
        final int maxSmallVersion = 32_767;
        Message msg = new Message(-77);
        try {
            msg.writer().writeShort(maxSmallVersion);
            msg.writer().write(new byte[maxSmallVersion]);
            return msg;
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to build smallVersion (-77)", e);
            return null;
        }
    }

    /**
     * Gửi version đạo cụ cảnh nền (`cmd = -93`).
     */
    public void sendBgItemVersion(GameSession session) {
        if (session == null || !session.isConnected()) {
            return;
        }
        Message msg = buildBgItemVersionMessage();
        if (msg != null) {
            session.sendMessage(msg);
        }
    }

    Message buildBgItemVersionMessage() {
        List<BgItemTemplate> bgItems = sortedBgItems();
        Message msg = new Message(-93);
        try {
            msg.writer().writeShort(bgItems.size());
            for (BgItemTemplate bg : bgItems) {
                msg.writer().writeByte(bg.id());
            }
            return msg;
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to build bgItemVersion (-93)", e);
            return null;
        }
    }

    /**
     * Gửi danh sách mẫu đạo cụ cảnh nền (`cmd = -31`).
     */
    public void sendDataItemBG(GameSession session) {
        if (session == null || !session.isConnected()) {
            return;
        }
        Message msg = buildDataItemBGMessage();
        if (msg != null) {
            session.sendMessage(msg);
        }
    }

    Message buildDataItemBGMessage() {
        List<BgItemTemplate> bgItems = sortedBgItems();
        Message msg = new Message(-31);
        try {
            msg.writer().writeShort(bgItems.size());
            for (BgItemTemplate bg : bgItems) {
                msg.writer().writeShort(bg.imageId());
                msg.writer().writeByte(bg.layer());
                msg.writer().writeShort(bg.dx());
                msg.writer().writeShort(bg.dy());
                msg.writer().writeByte(0);
            }
            return msg;
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to build dataItemBG (-31)", e);
            return null;
        }
    }

    private List<BgItemTemplate> sortedBgItems() {
        List<BgItemTemplate> bgItems = new ArrayList<>(registry.snapshot().bgItems().values());
        bgItems.sort(Comparator.comparingInt(BgItemTemplate::id));
        return bgItems;
    }

    /**
     * Trả bảng danh hiệu sức mạnh (`cmd = -41`) khớp `Controller.cs:2303`.
     */
    public void sendUpdateCaption(GameSession session, byte gender) {
        List<Caption> captions = new ArrayList<>(registry.snapshot().captions());
        captions.sort(Comparator.comparingInt(Caption::id));
        Message msg = new Message(-41);
        try {
            msg.writer().writeByte(captions.size());
            for (Caption c : captions) {
                String label = switch (gender) {
                    case 1 -> c.namek();
                    case 2 -> c.saiya();
                    default -> c.earth();
                };
                msg.writer().writeUTF(label != null ? label : "");
            }
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to send updateCaption (-41) to session={}", session.id(), e);
        }
    }

    public void sendIcon(GameSession session, int iconId) {
        if (session == null || !session.isConnected()) {
            return;
        }
        Message msg = buildIconMessage(session.zoomLevel(), iconId);
        if (msg != null) {
            session.sendMessage(msg);
        }
    }

    Message buildIconMessage(byte preferredZoom, int iconId) {
        byte[] bytes = readZoomFallback("icon", iconId + ".png", preferredZoom);
        if (bytes.length == 0) {
            LOG.warn("Missing icon={} in all zoom folders under {}", iconId, dataDir.resolve("icon").toAbsolutePath());
            return null;
        }
        Message msg = new Message(-67);
        try {
            msg.writer().writeInt(iconId);
            msg.writer().writeInt(bytes.length);
            msg.writer().write(bytes);
            return msg;
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to build icon={}", iconId, e);
            return null;
        }
    }

    public void sendEffectData(GameSession session, int effectId) {
        Path effDataPath = dataDir.resolve("effdata/DataEffect_" + effectId);
        Path effImgPath = dataDir.resolve("effect/x" + session.zoomLevel() + "/ImgEffect_" + effectId + ".png");
        byte[] effData = readFileOrWarn(effDataPath);
        byte[] effImg = readFileOrWarn(effImgPath);
        if (effData.length == 0 || effImg.length == 0) {
            return;
        }
        Message msg = new Message(-66);
        try {
            msg.writer().writeShort(effectId);
            msg.writer().writeInt(effData.length);
            msg.writer().write(effData);
            msg.writer().writeByte(0);
            msg.writer().writeInt(effImg.length);
            msg.writer().write(effImg);
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to send effectData={} to session={}", effectId, session.id(), e);
        }
    }

    public void sendBgItem(GameSession session, int bgId) {
        Path path = dataDir.resolve("item_bg_temp/x" + session.zoomLevel() + "/" + bgId + ".png");
        byte[] bytes = readFileOrWarn(path);
        Message msg = new Message(-32);
        try {
            msg.writer().writeShort(bgId);
            msg.writer().writeInt(bytes.length);
            msg.writer().write(bytes);
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to send bgItem={} to session={}", bgId, session.id(), e);
        }
    }

    public void sendImgByName(GameSession session, String name) {
        if (name == null || name.isBlank() || name.contains("..") || name.contains("/") || name.contains("\\")) {
            return;
        }
        ImgByName meta = registry.snapshot().imgByNames().get(name);
        int nFrame = meta != null ? meta.nFrame() : 1;
        byte[] bytes = readFileSafe(dataDir.resolve("img_by_name/x" + session.zoomLevel() + "/" + name + ".png"));
        if (bytes.length == 0) {
            return;
        }
        Message msg = new Message(66);
        try {
            msg.writer().writeUTF(name);
            msg.writer().writeByte(nFrame);
            msg.writer().writeInt(bytes.length);
            msg.writer().write(bytes);
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to send imgByName={} to session={}", name, session.id(), e);
        }
    }

    public void sendMobTemplateAsset(GameSession session, int mobId) {
        if (session == null || !session.isConnected()) {
            return;
        }
        Message msg = buildMobTemplateMessage(session.zoomLevel(), mobId);
        if (msg != null) {
            session.sendMessage(msg);
        }
    }

    Message buildMobTemplateMessage(byte preferredZoom, int mobId) {
        byte[] mobBytes = readZoomFallback("mob", String.valueOf(mobId), preferredZoom);
        if (mobBytes.length == 0) {
            LOG.warn("Missing mob asset={} in all zoom folders under {}", mobId, dataDir.resolve("mob").toAbsolutePath());
            return null;
        }
        Message msg = new Message(11);
        try {
            msg.writer().writeByte(mobId);
            msg.writer().write(mobBytes);
            return msg;
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to build mob asset={}", mobId, e);
            return null;
        }
    }

    private byte[] readZoomFallback(String folder, String fileName, byte preferredZoom) {
        byte[] zoomOrder = {preferredZoom, 2, 4, 3, 1};
        for (int i = 0; i < zoomOrder.length; i++) {
            byte z = zoomOrder[i];
            boolean seen = false;
            for (int j = 0; j < i; j++) {
                if (zoomOrder[j] == z) {
                    seen = true;
                    break;
                }
            }
            if (seen || z < 1 || z > 4) {
                continue;
            }
            Path candidate = dataDir.resolve(folder + "/x" + z + "/" + fileName);
            if (Files.isRegularFile(candidate)) {
                byte[] data = readFileSafe(candidate);
                if (data.length > 0) {
                    return data;
                }
            }
        }
        return new byte[0];
    }

    public void sendMapTileTemplate(GameSession session, int mapId) {
        Path path = dataDir.resolve("map/tile_map_data/" + mapId);
        byte[] tileBytes = readFileOrWarn(path);
        if (tileBytes.length == 0) {
            return;
        }
        Message msg = new Message(-28);
        try {
            msg.writer().writeByte(10);
            msg.writer().write(tileBytes);
            session.sendMessage(msg);
            LOG.info("Sent map tile mapId={} ({} bytes) to session={}", mapId, tileBytes.length, session.id());
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to send map tile={} to session={}", mapId, session.id(), e);
        }
    }

    public void sendImageSourceVersion(GameSession session) {
        int resVersion = resolveResVersion(session.zoomLevel());
        Message msg = new Message(-74);
        try {
            msg.writer().writeByte(0);
            msg.writer().writeInt(resVersion);
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to send image source version to session={}", session.id(), e);
        }
    }

    public void sendResourceSize(GameSession session) {
        List<Path> files = listResourceFiles(session.zoomLevel());
        int count = Math.min(files.size(), Short.MAX_VALUE);
        Message msg = new Message(-74);
        try {
            msg.writer().writeByte(1);
            msg.writer().writeShort(count);
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to send resource size to session={}", session.id(), e);
            return;
        }
        if (count == 0) {
            sendResourceDone(session, resolveResVersion(session.zoomLevel()));
        }
    }

    public void sendAllResources(GameSession session) {
        List<Path> files = listResourceFiles(session.zoomLevel());
        int resVersion = files.isEmpty() ? 1 : files.size();
        int sentCount = 0;
        for (Path file : files) {
            if (!session.isConnected()) {
                return;
            }
            byte[] bytes = readFileSafe(file);
            if (bytes.length == 0) {
                continue;
            }
            Message msg = new Message(-74);
            try {
                msg.writer().writeByte(2);
                msg.writer().writeUTF(file.getFileName().toString());
                msg.writer().writeInt(bytes.length);
                msg.writer().write(bytes);
                if (!session.sendMessage(msg)) {
                    return;
                }
                sentCount++;
            } catch (IOException e) {
                msg.close();
                LOG.warn("Failed to send resource file {} to session={}", file.getFileName(), session.id(), e);
            }
        }
        LOG.info("Sent {} resource files (x{}) to session={}", sentCount, session.zoomLevel(), session.id());
        sendResourceDone(session, resVersion);
    }

    private void sendResourceDone(GameSession session, int resVersion) {
        Message msg = new Message(-74);
        try {
            msg.writer().writeByte(3);
            msg.writer().writeInt(resVersion);
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to send resource done (-74/3) to session={}", session.id(), e);
        }
    }

    private int resolveResVersion(byte zoomLevel) {
        int count = listResourceFiles(zoomLevel).size();
        return count > 0 ? count : 1;
    }

    private List<Path> listResourceFiles(byte zoomLevel) {
        Path resDir = dataDir.resolve("res/x" + zoomLevel);
        if (!Files.isDirectory(resDir)) {
            return List.of();
        }
        try (Stream<Path> stream = Files.list(resDir)) {
            return stream
                    .filter(Files::isRegularFile)
                    .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                    .toList();
        } catch (IOException e) {
            LOG.warn("Failed to list resource dir {}", resDir, e);
            return List.of();
        }
    }

    private static void writeSkillLevels(Message msg, String skillsJson) throws IOException {
        if (skillsJson == null || skillsJson.isBlank()) {
            msg.writer().writeByte(0);
            return;
        }
        try {
            JsonElement parsed = JsonParser.parseString(skillsJson);
            if (!parsed.isJsonArray()) {
                msg.writer().writeByte(0);
                return;
            }
            JsonArray arr = parsed.getAsJsonArray();
            List<JsonObject> validSkills = new ArrayList<>(arr.size());
            for (JsonElement el : arr) {
                if (el == null || el.isJsonNull()) {
                    continue;
                }
                if (el.isJsonObject()) {
                    validSkills.add(el.getAsJsonObject());
                } else if (el.isJsonPrimitive()) {
                    JsonElement inner = JsonParser.parseString(el.getAsString());
                    if (inner != null && inner.isJsonObject()) {
                        validSkills.add(inner.getAsJsonObject());
                    }
                }
            }
            msg.writer().writeByte(validSkills.size());
            for (JsonObject obj : validSkills) {
                msg.writer().writeShort(jsonInt(obj, "id", 0));
                msg.writer().writeByte(jsonInt(obj, "point", 1));
                msg.writer().writeLong(jsonLong(obj, "power_require", 0L));
                msg.writer().writeShort(jsonInt(obj, "mana_use", 0));
                msg.writer().writeInt(jsonInt(obj, "cool_down", 1000));
                msg.writer().writeShort(jsonInt(obj, "dx", 50));
                msg.writer().writeShort(jsonInt(obj, "dy", 50));
                msg.writer().writeByte(jsonInt(obj, "max_fight", 1));
                msg.writer().writeShort(jsonInt(obj, "damage", 100));
                msg.writer().writeShort(jsonInt(obj, "price", 0));
                msg.writer().writeUTF(jsonStr(obj, "info", ""));
            }
        } catch (RuntimeException e) {
            msg.writer().writeByte(0);
        }
    }

    private static int jsonInt(JsonObject obj, String key, int fallback) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsInt() : fallback;
    }

    private static long jsonLong(JsonObject obj, String key, long fallback) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsLong() : fallback;
    }

    private static String jsonStr(JsonObject obj, String key, String fallback) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsString() : fallback;
    }

    private static void writeAssetChunk(Message msg, Path path) throws IOException {
        byte[] bytes = readFileOrWarn(path);
        msg.writer().writeInt(bytes.length);
        if (bytes.length > 0) {
            msg.writer().write(bytes);
        }
    }

    private static byte[] readFileOrWarn(Path path) {
        if (!Files.isRegularFile(path)) {
            LOG.warn("Missing asset file: {}", path.toAbsolutePath());
            return new byte[0];
        }
        return readFileSafe(path);
    }

    private static byte[] readFileSafe(Path path) {
        try {
            if (Files.isRegularFile(path)) {
                return Files.readAllBytes(path);
            }
        } catch (IOException e) {
            LOG.debug("Could not read asset file {}", path, e);
        }
        return new byte[0];
    }
}
