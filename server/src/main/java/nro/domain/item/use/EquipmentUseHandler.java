package nro.domain.item.use;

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

public class EquipmentUseHandler {
    private static final EquipmentUseHandler INSTANCE = new EquipmentUseHandler();

    public static EquipmentUseHandler gI() {
        return INSTANCE;
    }

    public void getItem(MySession session, Message msg) {
        Player player = session.player;
        if (player == null) {
            return;
        }
        TransactionService.gI().cancelTrade(player);
        try {
            int type = msg.reader().readByte();
            int index = msg.reader().readByte();
            if (index == -1) {
                return;
            }
            switch (type) {
                case UseItem.ITEM_BOX_TO_BODY_OR_BAG:
                    InventoryService.gI().itemBoxToBodyOrBag(player, index);
                    TaskService.gI().checkDoneTaskGetItemBox(player);
                    break;
                case UseItem.ITEM_BAG_TO_BOX:
                    InventoryService.gI().itemBagToBox(player, index);
                    break;
                case UseItem.ITEM_BODY_TO_BOX:
                    InventoryService.gI().itemBodyToBox(player, index);
                    break;
                case UseItem.ITEM_BAG_TO_BODY:
                    InventoryService.gI().itemBagToBody(player, index);
                    break;
                case UseItem.ITEM_BODY_TO_BAG:
                    InventoryService.gI().itemBodyToBag(player, index);
                    break;
                case UseItem.ITEM_BAG_TO_PET_BODY:
                    InventoryService.gI().itemBagToPetBody(player, index);
                    break;
                case UseItem.ITEM_BODY_PET_TO_BAG:
                    InventoryService.gI().itemPetBodyToBag(player, index);
                    break;
            }
            if (player.setClothes != null) {
                player.setClothes.setup();
            }
            if (player.pet != null) {
                player.pet.setClothes.setup();
            }
            player.setClanMember();
            Service.gI().sendFlagBag(player);
            Service.gI().point(player);
            Service.gI().sendSpeedPlayer(player, -1);
        } catch (Exception e) {
            Logger.logException(UseItem.class, e);

        }
    }

    public Item finditem(Player player, int iditem) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && item.template.id == iditem) {
                return item;
            }
        }
        return null;
    }

    public void UseCard(Player pl, Item item) {
        RadarCard radarTemplate = RadarService.gI().RADAR_TEMPLATE.stream().filter(c -> c.Id == item.template.id).findFirst().orElse(null);
        if (radarTemplate == null) {
            return;
        }
        if (radarTemplate.Require != -1) {
            RadarCard radarRequireTemplate = RadarService.gI().RADAR_TEMPLATE.stream().filter(r -> r.Id == radarTemplate.Require).findFirst().orElse(null);
            if (radarRequireTemplate == null) {
                return;
            }
            Card cardRequire = pl.Cards.stream().filter(r -> r.Id == radarRequireTemplate.Id).findFirst().orElse(null);
            if (cardRequire == null || cardRequire.Level < radarTemplate.RequireLevel) {
                Service.gI().sendThongBao(pl, "Bạn cần sưu tầm " + radarRequireTemplate.Name + " ở cấp độ " + radarTemplate.RequireLevel + " mới có thể sử dụng thẻ này");
                return;
            }
        }
        Card card = pl.Cards.stream().filter(r -> r.Id == item.template.id).findFirst().orElse(null);
        if (card == null) {
            Card newCard = new Card(item.template.id, (byte) 1, radarTemplate.Max, (byte) -1, radarTemplate.Options);
            pl.Cards.add(newCard);
            RadarService.gI().RadarSetAmount(pl, newCard.Id, newCard.Amount, newCard.MaxAmount);
            RadarService.gI().RadarSetLevel(pl, newCard.Id, newCard.Level);
            InventoryService.gI().subQuantityItemsBag(pl, item, 1);
            InventoryService.gI().sendItemBags(pl);
        } else {
            if (card.Level >= 2) {
                Service.gI().sendThongBao(pl, "Thẻ này đã đạt cấp tối đa");
                return;
            }
            card.Amount++;
            if (card.Amount >= card.MaxAmount) {
                card.Amount = 0;
                if (card.Level == -1) {
                    card.Level = 1;
                } else {
                    card.Level++;
                }
                Service.gI().point(pl);
            }
            RadarService.gI().RadarSetAmount(pl, card.Id, card.Amount, card.MaxAmount);
            RadarService.gI().RadarSetLevel(pl, card.Id, card.Level);
            InventoryService.gI().subQuantityItemsBag(pl, item, 1);
            InventoryService.gI().sendItemBags(pl);
        }
    }

}
