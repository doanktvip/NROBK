package nro.domain.combine;

import nro.consts.ConstFont;
import nro.consts.ConstNpc;
import nro.domain.player.system.Template;
import nro.domain.item.Item;
import nro.domain.player.Player;
import nro.domain.item.InventoryService;
import nro.domain.common.Service;
import nro.domain.skill.SkillService;
import nro.domain.skill.Skill;
import nro.utils.SkillUtil;
import nro.utils.Util;

/**
 *
 * @author By Mr Blue
 */

public class HocTuyetKy {

    private static final String RECIPE_CODE = "hoc_tuyet_ky";
    private static final int ITEM_BI_KIP_ID = 1229;
    private static final long DEFAULT_GOLD = 10_000_000L;

    public static void showInfoCombine(Player player) {
        Item biKipTuyetKy = InventoryService.gI().findItem(player.inventory.itemsBag, ITEM_BI_KIP_ID);
        int quantityBiKipTuyetKy = (biKipTuyetKy != null) ? biKipTuyetKy.quantity : 0;
        int gem = player.inventory.getGem();
        long gold = player.inventory.gold;
        int skillId = getSkillIdByGender(player.gender);
        Skill curSkill = SkillUtil.getSkillbyId(player, skillId);
        int nextPoint = (curSkill != null && curSkill.point > 0) ? curSkill.point + 1 : 1;

        if (nextPoint > 7) {
            Service.gI().sendServerMessage(player, "Kỹ năng đã đạt tối đa!");
            return;
        }

        Template.SkillTemplate skillTemplate = SkillUtil.findSkillTemplate(skillId);
        StringBuilder text = new StringBuilder();
        text.append(ConstFont.BOLD_GREEN)
            .append("Qua sẽ dạy ngươi tuyệt kỹ ")
            .append(skillTemplate.name)
            .append(" ")
            .append(nextPoint)
            .append("\n");

        int defaultBiKip = (nextPoint == 1) ? 9999 : 999;
        int defaultGem = (nextPoint == 1) ? 99 : 0;
        int requiredBiKip = CombineRecipeResolver.materialQty(RECIPE_CODE, nextPoint, ITEM_BI_KIP_ID, defaultBiKip);
        int requiredGem = CombineRecipeResolver.gemCost(RECIPE_CODE, nextPoint, defaultGem);
        long requiredGold = CombineRecipeResolver.goldCost(RECIPE_CODE, nextPoint, DEFAULT_GOLD);

        appendRequirement(text, "Bí kíp tuyệt kỹ", quantityBiKipTuyetKy, requiredBiKip);
        appendRequirement(text, "Giá vàng", gold, requiredGold);
        if (requiredGem > 0) {
            appendRequirement(text, "Giá ngọc", gem, requiredGem);
        }

        if (quantityBiKipTuyetKy < requiredBiKip || gold < requiredGold || gem < requiredGem) {
            CombineService.gI().whis.createOtherMenu(player, ConstNpc.IGNORE_MENU, text.toString(), "Từ chối");
            return;
        }

        CombineService.gI().whis.createOtherMenu(player, ConstNpc.HOC_TUYET_KY, text.toString(), "Đồng ý", "Từ chối");
    }

    public static void hocTuyetKy(Player player) {
        Item biKipTuyetKy = InventoryService.gI().findItem(player.inventory.itemsBag, ITEM_BI_KIP_ID);
        int quantityBiKipTuyetKy = (biKipTuyetKy != null) ? biKipTuyetKy.quantity : 0;
        int gem = player.inventory.getGem();
        long gold = player.inventory.gold;
        int skillId = getSkillIdByGender(player.gender);
        Skill curSkill = SkillUtil.getSkillbyId(player, skillId);
        int nextPoint = (curSkill != null && curSkill.point > 0) ? curSkill.point + 1 : 1;

        if (nextPoint > 7) {
            return;
        }

        int defaultBiKip = (nextPoint == 1) ? 9999 : 999;
        int defaultGem = (nextPoint == 1) ? 99 : 0;
        int requiredBiKip = CombineRecipeResolver.materialQty(RECIPE_CODE, nextPoint, ITEM_BI_KIP_ID, defaultBiKip);
        int requiredGem = CombineRecipeResolver.gemCost(RECIPE_CODE, nextPoint, defaultGem);
        long requiredGold = CombineRecipeResolver.goldCost(RECIPE_CODE, nextPoint, DEFAULT_GOLD);

        if (quantityBiKipTuyetKy < requiredBiKip || gold < requiredGold || gem < requiredGem) {
            return;
        }

        Template.SkillTemplate skillTemplate = SkillUtil.findSkillTemplate(skillId);
        Skill nextSkill = SkillUtil.createSkill(skillTemplate.id, nextPoint);
        SkillUtil.setSkill(player, nextSkill);

        if (requiredGem > 0) {
            player.inventory.subGem(requiredGem);
        }
        player.inventory.gold -= requiredGold;
        InventoryService.gI().subQuantityItemsBag(player, biKipTuyetKy, requiredBiKip);

        CombineService.gI().whis.npcChat(player, "Bư cô lô, ba cô la, bư ra bư zô...");
        CombineService.gI().sendEffSuccessVip(player, skillTemplate.iconId);
        Service.gI().sendMoney(player);
        InventoryService.gI().sendItemBags(player);
    }

    private static int getSkillIdByGender(int gender) {
        switch (gender) {
            case 0:
                return Skill.SUPER_KAME;
            case 1:
                return Skill.MA_PHONG_BA;
            default:
                return Skill.LIEN_HOAN_CHUONG;
        }
    }

    private static void appendRequirement(StringBuilder text, String label, long current, long required) {
        text.append((current < required) ? ConstFont.BOLD_RED : ConstFont.BOLD_BLUE)
            .append(label)
            .append(": ")
            .append(current)
            .append("/")
            .append(required)
            .append("\n");
    }
}