package nro.domain.item.use;


import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import nro.app.Manager;
import nro.consts.ConstItem;
import nro.consts.ConstMap;
import nro.consts.ConstNpc;
import nro.consts.ConstPlayer;
import nro.consts.ConstTaskBadges;
import nro.db.repository.common.ItemRepository;
import nro.domain.boss.Boss;
import nro.domain.boss.BossID;
import nro.domain.boss.mini.SoiHecQuyn;
import nro.domain.combine.CombineService;
import nro.domain.common.Service;
import nro.domain.dungeon.NgocRongNamecService;
import nro.domain.event.ChatGlobalService;
import nro.domain.event.shenron.Shenron_Service;
import nro.domain.event.shenron.SummonDragon;
import nro.domain.item.DropRateResolver;
import nro.domain.item.InventoryService;
import nro.domain.item.Item.ItemOption;
import nro.domain.item.Item;
import nro.domain.item.ItemService;
import nro.domain.item.ItemTime;
import nro.domain.item.ItemTimeService;
import nro.domain.item.RewardService;
import nro.domain.item.UseItem;
import nro.domain.player.Inventory;
import nro.domain.player.PetService;
import nro.domain.player.Player;
import nro.domain.player.PlayerService;
import nro.domain.player.RadarService;
import nro.domain.player.radar.Card;
import nro.domain.player.radar.RadarCard;
import nro.domain.skill.Skill;
import nro.domain.task.BadgesTaskService;
import nro.domain.task.TaskService;
import nro.domain.trade.Input;
import nro.domain.trade.TransactionService;
import nro.domain.world.map.ChangeMapService;
import nro.domain.world.map.ItemMap;
import nro.domain.world.map.ItemMapService;
import nro.domain.world.map.MapService;
import nro.domain.world.map.Zone;
import nro.domain.world.npc.DuaHauEgg;
import nro.domain.world.npc.MabuEgg;
import nro.domain.world.npc.NpcService;
import nro.network.Message;
import nro.network.MySession;
import nro.utils.Logger;
import nro.utils.SkillUtil;
import nro.utils.Util;
import static java.awt.SystemColor.text;
import static nro.app.Manager.isTopSukienChanged;

public class SkillBookUseHandler {
    private static final SkillBookUseHandler INSTANCE = new SkillBookUseHandler();

    public static SkillBookUseHandler gI() {
        return INSTANCE;
    }

    public void learnSkill(Player pl, Item item) {
        Message msg;
        try {
            if (item.template.gender == pl.gender || item.template.gender == 3) {
                String[] subName = item.template.name.split("");
                byte level = Byte.parseByte(subName[subName.length - 1]);
                Skill curSkill = SkillUtil.getSkillByItemID(pl, item.template.id);
                if (curSkill.point == 7) {
                    Service.gI().sendThongBao(pl, "Kỹ năng đã đạt tối đa!");
                } else {
                    if (curSkill.point == 0) {
                        if (level == 1) {//Hoc skill moi
                            curSkill = SkillUtil.createSkill(SkillUtil.getTempSkillSkillByItemID(item.template.id), level);
                            SkillUtil.setSkill(pl, curSkill);
                            InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                            msg = Service.gI().messageSubCommand((byte) 23);
                            msg.writer().writeShort(curSkill.skillId);
                            pl.sendMessage(msg);
                            msg.cleanup();
                        } else { // neu chua hoc ma hoc lv cao
                            Skill skillNeed = SkillUtil.createSkill(SkillUtil.getTempSkillSkillByItemID(item.template.id), level);
                            Service.gI().sendThongBao(pl, "Vui lòng học " + skillNeed.template.name + " cấp " + skillNeed.point + " trước!");
                        }
                    } else {
                        if (curSkill.point + 1 == level) {
                            curSkill = SkillUtil.createSkill(SkillUtil.getTempSkillSkillByItemID(item.template.id), level);
                            pl.BoughtSkill.add((int) item.template.id);
                            //LoggerFactory.getLogger(SkillBookUseHandler.class).info("{}", (Object) (curSkill.template.name + " - " + curSkill.point));
                            SkillUtil.setSkill(pl, curSkill);
                            InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                            msg = Service.gI().messageSubCommand((byte) 62);
                            msg.writer().writeShort(curSkill.skillId);
                            pl.sendMessage(msg);
                            msg.cleanup();
                        } else {
                            Service.gI().sendThongBao(pl, "Vui lòng học " + curSkill.template.name + " cấp " + (curSkill.point + 1) + " trước!");
                        }
                    }
                    InventoryService.gI().sendItemBags(pl);
                }
            } else {
                Service.gI().sendThongBao(pl, "Không thể thực hiện");
            }
        } catch (Exception e) {
            Logger.logException(UseItem.class, e);
        }
    }

    public void upSkillPet(Player pl, Item item) {
        if (pl.pet == null) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
            return;
        }
        try {
            switch (item.template.id) {
                case 402: //skill 1
                    if (SkillUtil.upSkillPet(pl.pet.playerSkill.skills, 0)) {
                        Service.gI().chatJustForMe(pl, pl.pet, "Cám ơn sư phụ");
                        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                    } else {
                        Service.gI().sendThongBao(pl, "Không thể thực hiện");
                    }
                    break;
                case 403: //skill 2
                    if (SkillUtil.upSkillPet(pl.pet.playerSkill.skills, 1)) {
                        Service.gI().chatJustForMe(pl, pl.pet, "Cám ơn sư phụ");
                        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                    } else {
                        Service.gI().sendThongBao(pl, "Không thể thực hiện");
                    }
                    break;
                case 404: //skill 3
                    if (SkillUtil.upSkillPet(pl.pet.playerSkill.skills, 2)) {
                        Service.gI().chatJustForMe(pl, pl.pet, "Cám ơn sư phụ");
                        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                    } else {
                        Service.gI().sendThongBao(pl, "Không thể thực hiện");
                    }
                    break;
                case 759: //skill 4
                    if (SkillUtil.upSkillPet(pl.pet.playerSkill.skills, 3)) {
                        Service.gI().chatJustForMe(pl, pl.pet, "Cám ơn sư phụ");
                        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                    } else {
                        Service.gI().sendThongBao(pl, "Không thể thực hiện");
                    }
                    break;

            }

        } catch (Exception e) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
        }
    }

}
