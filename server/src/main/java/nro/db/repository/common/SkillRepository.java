package nro.db.repository.common;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import nro.consts.ConstPlayer;
import nro.db.codec.JsonCodec;
import nro.domain.player.system.Template.SkillTemplate;
import nro.domain.skill.NClass;
import nro.domain.skill.Skill;

/**
 * Repository for {@code nrobakhi_common.nclass} and {@code nrobakhi_common.skill_template}.
 */
public final class SkillRepository {

    private static final String SELECT_NCLASS =
            "SELECT id, name FROM nclass ORDER BY id";

    private static final String SELECT_SKILL_TEMPLATES =
            "SELECT nclass_id, id, name, max_point, mana_use_type, type, icon_id, dam_info, skills "
            + "FROM skill_template ORDER BY nclass_id, slot";

    private SkillRepository() {
    }

    public static List<NClass> loadSkills(Connection commonCon) throws SQLException {
        Map<Integer, NClass> classById = new LinkedHashMap<>();

        // Load planet/class names from nclass table first
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_NCLASS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                NClass nc = new NClass();
                nc.classId = rs.getInt("id");
                nc.name = rs.getString("name");
                classById.put(nc.classId, nc);
            }
        }

        // Load skill_template and attach to corresponding NClass
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_SKILL_TEMPLATES);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int classId = rs.getInt("nclass_id");
                NClass nClass = classById.computeIfAbsent(classId, id -> {
                    NClass created = new NClass();
                    created.classId = id;
                    created.name = id == ConstPlayer.TRAI_DAT ? "Trái Đất"
                            : id == ConstPlayer.NAMEC ? "Namếc" : "Xayda";
                    return created;
                });

                SkillTemplate skillTemplate = new SkillTemplate();
                skillTemplate.classId = (byte) classId;
                skillTemplate.id = rs.getByte("id");
                skillTemplate.name = rs.getString("name");
                skillTemplate.maxPoint = rs.getByte("max_point");
                skillTemplate.manaUseType = rs.getByte("mana_use_type");
                skillTemplate.type = rs.getByte("type");
                skillTemplate.iconId = rs.getShort("icon_id");
                skillTemplate.damInfo = rs.getString("dam_info");
                nClass.skillTemplatess.add(skillTemplate);

                String rawSkills = rs.getString("skills");
                if (rawSkills != null && !rawSkills.isBlank()) {
                    String normalized = rawSkills
                            .replaceAll("\\[\"", "[")
                            .replaceAll("\"\\[", "[")
                            .replaceAll("\"\\]", "]")
                            .replaceAll("\\]\"", "]")
                            .replaceAll("\\}\",\"\\{", "},{");
                    JsonArray arr = JsonCodec.parseArray(normalized);
                    for (JsonElement el : arr) {
                        JsonObject dts = el.isJsonObject() ? el.getAsJsonObject()
                                : (el.isJsonPrimitive() ? JsonCodec.parseObject(el.getAsString()) : null);
                        if (dts == null || dts.isEmpty()) {
                            continue;
                        }
                        Skill skill = new Skill();
                        skill.template = skillTemplate;
                        skill.skillId = (short) JsonCodec.getInt(dts.get("id"), 0);
                        skill.point = (byte) JsonCodec.getInt(dts.get("point"), 0);
                        skill.powRequire = JsonCodec.getLong(dts.get("power_require"), 0L);
                        skill.manaUse = JsonCodec.getInt(dts.get("mana_use"), 0);
                        skill.coolDown = JsonCodec.getInt(dts.get("cool_down"), 0);
                        skill.dx = JsonCodec.getInt(dts.get("dx"), 0);
                        skill.dy = JsonCodec.getInt(dts.get("dy"), 0);
                        skill.maxFight = JsonCodec.getInt(dts.get("max_fight"), 0);
                        skill.damage = (short) JsonCodec.getInt(dts.get("damage"), 0);
                        skill.price = (short) JsonCodec.getInt(dts.get("price"), 0);
                        skill.moreInfo = JsonCodec.getString(dts.get("info"), "");
                        skillTemplate.skillss.add(skill);
                    }
                }
            }
        }
        return new ArrayList<>(classById.values());
    }
}
