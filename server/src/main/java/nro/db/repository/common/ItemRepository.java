package nro.db.repository.common;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.DataOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import nro.consts.ConstPlayer;
import nro.db.codec.JsonCodec;
import nro.domain.item.Item.ItemOption;
import nro.domain.player.intrinsic.Intrinsic;
import nro.domain.player.radar.OptionCard;
import nro.domain.player.radar.RadarCard;
import nro.domain.player.system.Template.ArrHead2Frames;
import nro.domain.player.system.Template.BgItem;
import nro.domain.player.system.Template.HeadAvatar;
import nro.domain.player.system.Template.ItemOptionTemplate;
import nro.domain.player.system.Template.ItemTemplate;
import nro.domain.player.system.Template.Part;
import nro.domain.player.system.Template.PartDetail;

/**
 * Repository for common item/asset/limit/reward tables in {@code nrobakhi_common}:
 * {@code part}, {@code bg_item_template}, {@code array_head_2_frames}, {@code head_avatar},
 * {@code intrinsic}, {@code item_option_template}, {@code item_template}, {@code item_template_option},
 * {@code img_by_name}, {@code radar}, {@code power_limit}, {@code reward_black_ball}.
 */
public final class ItemRepository {

    private static final String SELECT_PARTS = "SELECT id, type, data FROM part";
    private static final String SELECT_BG_ITEMS = "SELECT id, image_id, layer, dx, dy FROM bg_item_template";
    private static final String SELECT_ARR_HEAD_2_FRAMES = "SELECT id, data FROM array_head_2_frames";
    private static final String SELECT_HEAD_AVATAR = "SELECT head_id, avatar_id FROM head_avatar";
    private static final String SELECT_INTRINSICS = "SELECT id, name, param_from, param_to, icon, gender FROM intrinsic ORDER BY id";
    private static final String SELECT_ITEM_OPTIONS = "SELECT id, name, type FROM item_option_template ORDER BY id ASC";
    private static final String SELECT_ITEM_TEMPLATES_PAGE =
            "SELECT id, type, gender, name, description, level, icon_id, part, is_up_to_up, head, body, leg "
            + "FROM item_template ORDER BY id ASC LIMIT ? OFFSET ?";
    private static final String SELECT_ITEM_TEMPLATE_OPTIONS = "SELECT item_id, option_id, param FROM item_template_option";
    private static final String SELECT_IMG_BY_NAME = "SELECT name, n_frame FROM img_by_name";
    private static final String SELECT_RADAR =
            "SELECT id, iconId, rank, max, type, mob_id, body, name, info, options, `require`, require_level, aura_id FROM radar";
    private static final String SELECT_POWER_LIMIT =
            "SELECT id, power, hp, mp, damage, defense, critical FROM power_limit ORDER BY id ASC";
    private static final String SELECT_REWARD_BLACK_BALL =
            "SELECT id, star, name, reward, param FROM reward_black_ball ORDER BY star ASC, id ASC";
    private static final String SELECT_CAPTIONS =
            "SELECT id, power, earth, saiya, namek FROM caption ORDER BY id ASC";

    private static final String SELECT_ITEM_BOX_DROPS =
            "SELECT id, box_item_id, group_code, reward_type, item_id, gender, quantity_min, quantity_max, "
            + "rate_pct, options_json, is_broadcast, sort_order, note, is_active "
            + "FROM item_box_drop_template WHERE is_active = 1 ORDER BY box_item_id, sort_order, id";

    private ItemRepository() {
    }

    public record PowerLimitTemplate(
            int id,
            long power,
            int hp,
            int mp,
            int damage,
            int defense,
            int critical
    ) {
    }

    public record BlackBallRewardTemplate(
            int id,
            byte star,
            String name,
            int optionId,
            int param
    ) {
    }

    public record CaptionTemplate(
            int id,
            long power,
            String earth,
            String saiya,
            String namek
    ) {
    }

    public record ItemBoxDropTemplate(
            int id,
            int boxItemId,
            String groupCode,
            int rewardType,
            Integer itemId,
            byte gender,
            long quantityMin,
            long quantityMax,
            double ratePct,
            String optionsJson,
            boolean broadcast,
            int sortOrder,
            String note,
            boolean active
    ) {
    }

    public static List<Part> loadAndWriteParts(Connection commonCon) throws SQLException, IOException {
        List<Part> parts = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_PARTS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Part part = new Part();
                part.id = rs.getShort("id");
                part.type = rs.getByte("type");
                String raw = rs.getString("data");
                if (raw != null) {
                    JsonArray dataArray = JsonCodec.parseArray(raw.replaceAll("\\\"", ""));
                    for (JsonElement el : dataArray) {
                        JsonArray pd = el.isJsonArray() ? el.getAsJsonArray() : JsonCodec.parseArray(el.toString());
                        if (pd.size() >= 3) {
                            part.partDetails.add(new PartDetail(
                                    (short) JsonCodec.getInt(pd.get(0), 0),
                                    (byte) JsonCodec.getInt(pd.get(1), 0),
                                    (byte) JsonCodec.getInt(pd.get(2), 0)));
                        }
                    }
                }
                parts.add(part);
            }
        }
        try (DataOutputStream dos = new DataOutputStream(new FileOutputStream("data/update_data/part"))) {
            dos.writeShort(parts.size());
            for (Part part : parts) {
                dos.writeByte(part.type);
                for (PartDetail partDetail : part.partDetails) {
                    dos.writeShort(partDetail.iconId);
                    dos.writeByte(partDetail.dx);
                    dos.writeByte(partDetail.dy);
                }
            }
            dos.flush();
        }
        return parts;
    }

    public static List<BgItem> loadBgItems(Connection commonCon) throws SQLException {
        List<BgItem> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_BG_ITEMS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                BgItem bgItem = new BgItem();
                bgItem.id = rs.getInt("id");
                bgItem.layer = rs.getByte("layer");
                bgItem.dx = rs.getShort("dx");
                bgItem.dy = rs.getShort("dy");
                bgItem.idImage = rs.getShort("image_id");
                list.add(bgItem);
            }
        }
        return list;
    }

    public static List<ArrHead2Frames> loadArrHead2Frames(Connection commonCon) throws SQLException {
        List<ArrHead2Frames> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_ARR_HEAD_2_FRAMES);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ArrHead2Frames item = new ArrHead2Frames();
                JsonArray arr = JsonCodec.parseArray(rs.getString("data"));
                for (JsonElement el : arr) {
                    item.frames.add(JsonCodec.getInt(el, 0));
                }
                list.add(item);
            }
        }
        return list;
    }

    public static List<HeadAvatar> loadHeadAvatars(Connection commonCon) throws SQLException {
        List<HeadAvatar> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_HEAD_AVATAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new HeadAvatar(rs.getInt("head_id"), rs.getInt("avatar_id")));
            }
        }
        return list;
    }

    public static List<Intrinsic> loadIntrinsics(Connection commonCon,
                                                 List<Intrinsic> td,
                                                 List<Intrinsic> nm,
                                                 List<Intrinsic> xd) throws SQLException {
        List<Intrinsic> all = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_INTRINSICS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Intrinsic intrinsic = new Intrinsic();
                intrinsic.id = rs.getByte("id");
                intrinsic.name = rs.getString("name");
                intrinsic.paramFrom1 = rs.getShort("param_from");
                intrinsic.paramTo1 = rs.getShort("param_to");
                intrinsic.paramFrom2 = 0;
                intrinsic.paramTo2 = 0;
                intrinsic.icon = rs.getShort("icon");
                intrinsic.gender = rs.getByte("gender");
                switch (intrinsic.gender) {
                    case ConstPlayer.TRAI_DAT -> td.add(intrinsic);
                    case ConstPlayer.NAMEC -> nm.add(intrinsic);
                    case ConstPlayer.XAYDA -> xd.add(intrinsic);
                    default -> {
                        td.add(intrinsic);
                        nm.add(intrinsic);
                        xd.add(intrinsic);
                    }
                }
                all.add(intrinsic);
            }
        }
        return all;
    }

    public static List<ItemOptionTemplate> loadItemOptionTemplates(Connection commonCon,
                                                                   Map<Integer, ItemOptionTemplate> outMap) throws SQLException {
        List<ItemOptionTemplate> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_ITEM_OPTIONS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ItemOptionTemplate optionTemp = new ItemOptionTemplate();
                optionTemp.id = rs.getInt("id");
                optionTemp.name = rs.getString("name");
                optionTemp.type = rs.getInt("type");
                list.add(optionTemp);
                outMap.put(optionTemp.id, optionTemp);
            }
        }
        return list;
    }

    public static List<ItemTemplate> loadItemTemplates(Connection commonCon,
                                                       Map<Integer, ItemTemplate> outMap,
                                                       Map<Integer, ItemOptionTemplate> optionMap) throws SQLException {
        List<ItemTemplate> list = new ArrayList<>();
        int batchSize = 750;
        int offset = 0;
        while (true) {
            try (PreparedStatement ps = commonCon.prepareStatement(SELECT_ITEM_TEMPLATES_PAGE)) {
                ps.setInt(1, batchSize);
                ps.setInt(2, offset);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        break;
                    }
                    do {
                        ItemTemplate itemTemp = new ItemTemplate();
                        itemTemp.id = rs.getShort("id");
                        itemTemp.type = rs.getByte("type");
                        itemTemp.gender = rs.getByte("gender");
                        itemTemp.name = rs.getString("name");
                        itemTemp.description = rs.getString("description");
                        itemTemp.level = rs.getByte("level");
                        itemTemp.iconID = rs.getShort("icon_id");
                        itemTemp.part = rs.getShort("part");
                        itemTemp.isUpToUp = rs.getBoolean("is_up_to_up");
                        itemTemp.strRequire = 0;
                        itemTemp.gold = 0;
                        itemTemp.gem = 0;
                        itemTemp.head = rs.getInt("head");
                        itemTemp.body = rs.getInt("body");
                        itemTemp.leg = rs.getInt("leg");
                        list.add(itemTemp);
                        outMap.put((int) itemTemp.id, itemTemp);
                    } while (rs.next());
                }
            }
            offset += batchSize;
        }

        loadItemTemplateOptions(commonCon, outMap, optionMap);
        return list;
    }

    /**
     * Nạp lại bảng {@code item_template_option} vào danh sách {@code itemOptions} của từng {@link ItemTemplate}
     * hiện có (thay thế nguyên danh sách để an toàn với các luồng đọc đồng thời khi hot-reload).
     */
    public static int loadItemTemplateOptions(Connection commonCon,
                                              Map<Integer, ItemTemplate> itemTemplateMap,
                                              Map<Integer, ItemOptionTemplate> optionMap) throws SQLException {
        Map<Integer, List<ItemOption>> grouped = new HashMap<>();
        int count = 0;
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_ITEM_TEMPLATE_OPTIONS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int itemId = rs.getShort("item_id");
                int optionId = rs.getInt("option_id");
                ItemOptionTemplate optTpl = optionMap.get(optionId);
                if (optTpl != null && itemTemplateMap.containsKey(itemId)) {
                    grouped.computeIfAbsent(itemId, k -> new ArrayList<>())
                            .add(new ItemOption(optTpl, rs.getInt("param")));
                    count++;
                }
            }
        }
        for (ItemTemplate tpl : itemTemplateMap.values()) {
            List<ItemOption> next = grouped.getOrDefault((int) tpl.id, Collections.emptyList());
            tpl.itemOptions = new ArrayList<>(next);
        }
        return count;
    }

    public static Map<String, Byte> loadImagesByName(Connection commonCon) throws SQLException {
        Map<String, Byte> map = new LinkedHashMap<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_IMG_BY_NAME);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("name"), rs.getByte("n_frame"));
            }
        }
        return map;
    }

    public static List<RadarCard> loadRadarTemplates(Connection commonCon) throws SQLException {
        List<RadarCard> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_RADAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                RadarCard rd = new RadarCard();
                rd.Id = rs.getShort("id");
                rd.IconId = rs.getShort("iconId");
                rd.Rank = rs.getByte("rank");
                rd.Max = rs.getByte("max");
                rd.Type = rs.getByte("type");
                rd.Template = rs.getShort("mob_id");
                rd.Name = rs.getString("name");
                rd.Info = rs.getString("info");
                JsonArray bodyArr = JsonCodec.parseArray(rs.getString("body"));
                for (JsonElement el : bodyArr) {
                    if (el.isJsonObject()) {
                        JsonObject ob = el.getAsJsonObject();
                        rd.Head = (short) JsonCodec.getInt(ob.get("head"), -1);
                        rd.Body = (short) JsonCodec.getInt(ob.get("body"), -1);
                        rd.Leg = (short) JsonCodec.getInt(ob.get("leg"), -1);
                        rd.Bag = (short) JsonCodec.getInt(ob.get("bag"), -1);
                    }
                }
                rd.Options.clear();
                JsonArray optArr = JsonCodec.parseArray(rs.getString("options"));
                for (JsonElement el : optArr) {
                    if (el.isJsonObject()) {
                        JsonObject ob = el.getAsJsonObject();
                        rd.Options.add(new OptionCard(
                                JsonCodec.getInt(ob.get("id"), 0),
                                (short) JsonCodec.getInt(ob.get("param"), 0),
                                (byte) JsonCodec.getInt(ob.get("activeCard"), 0)));
                    }
                }
                rd.Require = rs.getShort("require");
                rd.RequireLevel = rs.getShort("require_level");
                rd.AuraId = rs.getShort("aura_id");
                list.add(rd);
            }
        }
        return list;
    }

    /**
     * Group A: Load {@code power_limit} table.
     */
    public static List<PowerLimitTemplate> loadPowerLimits(Connection commonCon) throws SQLException {
        List<PowerLimitTemplate> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_POWER_LIMIT);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new PowerLimitTemplate(
                        rs.getInt("id"),
                        rs.getLong("power"),
                        rs.getInt("hp"),
                        rs.getInt("mp"),
                        rs.getInt("damage"),
                        rs.getInt("defense"),
                        rs.getInt("critical")
                ));
            }
        }
        return list;
    }

    /**
     * Group A: Load {@code reward_black_ball} table.
     */
    public static List<BlackBallRewardTemplate> loadBlackBallRewards(Connection commonCon) throws SQLException {
        List<BlackBallRewardTemplate> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_REWARD_BLACK_BALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new BlackBallRewardTemplate(
                        rs.getInt("id"),
                        rs.getByte("star"),
                        rs.getString("name"),
                        rs.getInt("reward"),
                        rs.getInt("param")
                ));
            }
        }
        return list;
    }

    /**
     * Load {@code caption} table ordered by {@code id ASC}.
     */
    public static List<CaptionTemplate> loadCaptions(Connection commonCon) throws SQLException {
        List<CaptionTemplate> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_CAPTIONS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new CaptionTemplate(
                        rs.getInt("id"),
                        rs.getLong("power"),
                        rs.getString("earth"),
                        rs.getString("saiya"),
                        rs.getString("namek")
                ));
            }
        }
        return list;
    }

    /**
     * Group C: Load {@code item_box_drop_template} grouped by {@code box_item_id}.
     */
    public static Map<Integer, List<ItemBoxDropTemplate>> loadItemBoxDropTemplates(Connection commonCon) throws SQLException {
        Map<Integer, List<ItemBoxDropTemplate>> byBox = new LinkedHashMap<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_ITEM_BOX_DROPS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int rawItemId = rs.getInt("item_id");
                Integer itemId = rs.wasNull() ? null : rawItemId;
                ItemBoxDropTemplate tpl = new ItemBoxDropTemplate(
                        rs.getInt("id"),
                        rs.getInt("box_item_id"),
                        rs.getString("group_code"),
                        rs.getInt("reward_type"),
                        itemId,
                        rs.getByte("gender"),
                        rs.getLong("quantity_min"),
                        rs.getLong("quantity_max"),
                        rs.getDouble("rate_pct"),
                        rs.getString("options_json"),
                        rs.getBoolean("is_broadcast"),
                        rs.getInt("sort_order"),
                        rs.getString("note"),
                        rs.getBoolean("is_active")
                );
                byBox.computeIfAbsent(tpl.boxItemId(), k -> new ArrayList<>()).add(tpl);
            }
        }
        return byBox;
    }
}
