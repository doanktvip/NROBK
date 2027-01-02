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
import nro.consts.ConstOption;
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
import nro.domain.item.ItemTimeEffectService;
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
import nro.domain.world.npc.MagicTree;
import nro.domain.world.npc.NpcService;
import nro.network.Message;
import nro.network.MySession;
import nro.utils.Logger;
import nro.utils.SkillUtil;
import nro.utils.Util;
import static java.awt.SystemColor.text;
import static nro.app.Manager.isTopSukienChanged;

public class BuffAndCharmUseHandler {
    private final java.util.Random rand = new java.util.Random();
    private static final BuffAndCharmUseHandler INSTANCE = new BuffAndCharmUseHandler();

    public static BuffAndCharmUseHandler gI() {
        return INSTANCE;
    }

    public void changePet(Player player, Item item) {
        if (player.pet != null) {
            int gender = player.pet.gender + 1;
            if (gender > 2) {
                gender = 0;
            }
            PetService.gI().changeNormalPet(player, gender);
            InventoryService.gI().subQuantityItemsBag(player, item, 1);
        } else {
            Service.gI().sendThongBao(player, "Không thể thực hiện");
        }
    }

    public void changePetRamdom(Player player, Item item) {
        if (item.template.id != 1795) {
            Service.gI().sendThongBao(player, "Vật phẩm không hợp lệ!");
            return;
        }

        if (!item.hasOption(250, 3000)) {
            Service.gI().sendThongBao(player, "Cần ít nhất 3000 sức mạnh Kilis để mở!");
            return;
        }

        if (player.pet == null || player.pet.typePet != 1 || player.pet.nPoint.power < 40_000_000_000L) {
            Service.gI().sendThongBao(player, "Cần có đệ Mabư đạt 40 tỷ sức mạnh để thực hiện!");
            return;
        }

        int[] petTypes = {2, 3, 4};
        int randomType = petTypes[rand.nextInt(petTypes.length)];
        switch (randomType) {
            case 2:
                PetService.gI().createUubPet(player);
                break;
            case 3:
                PetService.gI().createKidBeerPet(player);
                break;
            case 4:
                PetService.gI().createJirenPet(player);
                break;
        }

        InventoryService.gI().removeItemBag(player, item);
        InventoryService.gI().sendItemBags(player);

        Service.gI().sendThongBao(player, "Bạn đã nhận được đệ tử mới!");
    }

    public void eatGrapes(Player pl, Item item) {
        int percentCurrentStatima = pl.nPoint.stamina * 100 / pl.nPoint.maxStamina;
        if (percentCurrentStatima > 50) {
            Service.gI().sendThongBao(pl, "Thể lực vẫn còn trên 50%");
            return;
        } else if (item.template.id == 211) {
            pl.nPoint.stamina = pl.nPoint.maxStamina;
            Service.gI().sendThongBao(pl, "Thể lực của bạn đã được hồi phục 100%");
        } else if (item.template.id == 212) {
            pl.nPoint.stamina += (pl.nPoint.maxStamina * 20 / 100);
            Service.gI().sendThongBao(pl, "Thể lực của bạn đã được hồi phục 20%");
        }
        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
        InventoryService.gI().sendItemBags(pl);
        PlayerService.gI().sendCurrentStamina(pl);
    }

    public void useItemTime(Player pl, Item item) {
        if (pl == null || item == null || !item.isNotNullItem()) {
            return;
        }
        if (!ItemTimeEffectService.gI().activateBuff(pl, item.template.id)) {
            return;
        }
        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
        InventoryService.gI().sendItemBags(pl);
    }

    public void useTDLT(Player pl, Item item) {
        if (pl.itemTime.hasSystemTimer(ItemTime.SYS_TDLT)) {
            ItemTimeService.gI().turnOffTDLT(pl, item);
        } else {
            ItemTimeService.gI().turnOnTDLT(pl, item);
        }
    }

    public void usePorata2(Player pl) {
        if (pl.pet == null || pl.fusion.typeFusion == 4) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
        } else {
            if (pl.fusion.typeFusion == ConstPlayer.NON_FUSION) {
                pl.pet.fusion2(true);
            } else {
                pl.pet.unFusion();
            }
        }
    }

    public void usePorata3(Player pl) {
        if (pl.pet == null || pl.fusion.typeFusion == 4) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
        } else {
            if (pl.fusion.typeFusion == ConstPlayer.NON_FUSION) {
                pl.pet.fusion3(true);
            } else {
                pl.pet.unFusion();
            }
        }
    }

    public void usePorata(Player pl) {
        if (pl.pet == null || pl.fusion.typeFusion == 4) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
        } else {
            if (pl.fusion.typeFusion == ConstPlayer.NON_FUSION) {
                pl.pet.fusion(true);
            } else {
                pl.pet.unFusion();
            }
        }
    }

    public static int resolvePeaHealAmount(Item pea) {
        if (pea == null) {
            return 0;
        }
        int heal = findPeaHealInOptions(pea.itemOptions);
        if (heal > 0) {
            return heal;
        }
        if (pea.template != null) {
            return findPeaHealInOptions(pea.template.itemOptions);
        }
        return 0;
    }

    private static int findPeaHealInOptions(List<Item.ItemOption> options) {
        if (options == null || options.isEmpty()) {
            return 0;
        }
        int legacyFallback = 0;
        for (Item.ItemOption io : options) {
            if (io == null || io.optionTemplate == null) {
                continue;
            }
            if (io.optionTemplate.id == ConstOption.RESTORE_HP_KI_FLAT) {
                return io.param;
            }
            if (legacyFallback == 0) {
                if (io.optionTemplate.id == 2) {
                    legacyFallback = io.param * 1000;
                } else if (io.optionTemplate.id == 48) {
                    legacyFallback = io.param;
                }
            }
        }
        return legacyFallback;
    }

    private static final long EAT_PEA_COOLDOWN_MS = 20_000L;

    public void eatPea(Player player) {
        if (!Util.canDoWithTime(player.lastTimeEatPea, EAT_PEA_COOLDOWN_MS)) {
            long remainMs = (player.lastTimeEatPea + EAT_PEA_COOLDOWN_MS) - System.currentTimeMillis();
            long remainSec = Math.max(1L, (remainMs + 999L) / 1000L);
            Service.gI().sendThongBao(player, "Vui lòng chờ " + remainSec + " giây nữa để dùng đậu thần.");
            return;
        }
        player.lastTimeEatPea = System.currentTimeMillis();
        Item pea = null;
        for (Item item : player.inventory.itemsBag) {
            if (MagicTree.isPeaItem(item)) {
                pea = item;
                break;
            }
        }
        if (pea != null) {
            int hpKiHoiPhuc = resolvePeaHealAmount(pea);
            int lvPea = MagicTree.getPeaLevel(pea.template.id);
            if (lvPea <= 0) {
                lvPea = 1;
            }
            player.nPoint.setHp(player.nPoint.hp + hpKiHoiPhuc);
            player.nPoint.setMp(player.nPoint.mp + hpKiHoiPhuc);
            PlayerService.gI().sendInfoHpMp(player);
            Service.gI().sendInfoPlayerEatPea(player);
            if (player.pet != null && player.zone != null && player.zone.equals(player.pet.zone) && !player.pet.isDie()) {
                int statima = 100 * lvPea;
                player.pet.nPoint.stamina += statima;
                if (player.pet.nPoint.stamina > player.pet.nPoint.maxStamina) {
                    player.pet.nPoint.stamina = player.pet.nPoint.maxStamina;
                }
                player.pet.nPoint.setHp(player.pet.nPoint.hp + hpKiHoiPhuc);
                player.pet.nPoint.setMp(player.pet.nPoint.mp + hpKiHoiPhuc);
                Service.gI().sendInfoPlayerEatPea(player.pet);
                Service.gI().chatJustForMe(player, player.pet, "Cám ơn sư phụ");
            }

            InventoryService.gI().subQuantityItemsBag(player, pea, 1);
            InventoryService.gI().sendItemBags(player);
        }
    }

    public void useFastChangeZone(Player pl, Item item) {
        if (pl == null || pl.itemTime == null || item == null) {
            return;
        }
        if (pl.itemTime.hasSystemTimer(ItemTime.SYS_FAST_CHANGE_ZONE)) {
            ItemTimeService.gI().turnOffFastChangeZone(pl, item);
        } else {
            ItemTimeService.gI().turnOnFastChangeZone(pl, item);
        }
    }

}
