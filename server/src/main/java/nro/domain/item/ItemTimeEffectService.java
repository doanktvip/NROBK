package nro.domain.item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import nro.app.Manager;
import nro.consts.ConstItem;
import nro.consts.ConstOption;
import nro.domain.common.Service;
import nro.domain.item.Item.ItemOption;
import nro.domain.player.Player;
import nro.domain.player.system.Template.ItemTemplate;

/**
 * Data-Driven service for timed consumable buffs ({@code nrobakhi_common.item_buff_template}),
 * symmetric to {@link nro.domain.charm.CharmEffectService}.
 * <p>
 * Reads all stat bonuses dynamically from {@code item_template_option} and icons from {@code item_template.icon_id},
 * enforces exclusive {@code buff_group} replacement, and filters HP/KI/Attack options shared to fused pets.
 */
public final class ItemTimeEffectService {

    /** HP / KI / Attack option IDs shared from master to pet during fusion. */
    private static final Set<Integer> FUSION_SHARED_OPTION_IDS = Set.of(
            ConstOption.ATTACK_FLAT,      // 0
            ConstOption.ATTACK_PERCENT,   // 1
            ConstOption.HP_FLAT,          // 7
            ConstOption.HP_PERCENT,       // 8
            ConstOption.KI_FLAT,          // 9
            ConstOption.KI_PERCENT,       // 10
            ConstOption.HP_KI_FLAT,       // 11
            ConstOption.HP_KI_PERCENT,    // 12
            ConstOption.SD_HP_KI_PERCENT  // 110
    );

    private static final Function<Integer, List<ItemOption>> DEFAULT_OPTION_PROVIDER = itemId -> {
        ItemTemplate tpl = ItemService.gI().getTemplate(itemId.shortValue());
        if (tpl == null || tpl.itemOptions == null) {
            return Collections.emptyList();
        }
        return tpl.itemOptions;
    };

    private static final Function<Integer, ItemBuffTemplate> DEFAULT_BUFF_TEMPLATE_PROVIDER =
            itemId -> Manager.ITEM_BUFF_TEMPLATES.get(itemId);

    private static final Function<Integer, Integer> DEFAULT_ICON_PROVIDER = itemId -> {
        ItemTemplate tpl = ItemService.gI().getTemplate(itemId.shortValue());
        return tpl != null ? (int) tpl.iconID : 0;
    };

    private static volatile Function<Integer, List<ItemOption>> optionProvider = DEFAULT_OPTION_PROVIDER;
    private static volatile Function<Integer, ItemBuffTemplate> buffTemplateProvider = DEFAULT_BUFF_TEMPLATE_PROVIDER;
    private static volatile Function<Integer, Integer> iconProvider = DEFAULT_ICON_PROVIDER;

    private static final ItemTimeEffectService INSTANCE = new ItemTimeEffectService();

    private ItemTimeEffectService() {
    }

    public static ItemTimeEffectService gI() {
        return INSTANCE;
    }

    public static void setOptionProvider(Function<Integer, List<ItemOption>> provider) {
        optionProvider = (provider != null) ? provider : DEFAULT_OPTION_PROVIDER;
    }

    public static void setBuffTemplateProvider(Function<Integer, ItemBuffTemplate> provider) {
        buffTemplateProvider = (provider != null) ? provider : DEFAULT_BUFF_TEMPLATE_PROVIDER;
    }

    public static void setIconProvider(Function<Integer, Integer> provider) {
        iconProvider = (provider != null) ? provider : DEFAULT_ICON_PROVIDER;
    }

    public static void resetProviders() {
        optionProvider = DEFAULT_OPTION_PROVIDER;
        buffTemplateProvider = DEFAULT_BUFF_TEMPLATE_PROVIDER;
        iconProvider = DEFAULT_ICON_PROVIDER;
    }

    public static ItemBuffTemplate getBuffTemplate(int itemId) {
        return buffTemplateProvider.apply(itemId);
    }

    public static boolean isRegisteredBuff(int itemId) {
        ItemBuffTemplate tpl = buffTemplateProvider.apply(itemId);
        return tpl != null && tpl.active();
    }

    public static int resolveIconId(int itemId) {
        Integer icon = iconProvider.apply(itemId);
        return icon != null ? icon : 0;
    }

    /**
     * Activates a registered timed buff from {@code item_buff_template} on {@code player}.
     * <ul>
     *   <li>If {@code buffGroup != "NONE"}, removes any other active buff in the same group and turns off its old icon.</li>
     *   <li>Refreshes {@code expireAt = now + durationSec * 1000L}.</li>
     *   <li>Sends the buff icon packet ({@code -106}) and recalculates stats if {@code notifyClient} is true.</li>
     * </ul>
     *
     * @return {@code true} if the item was a valid active buff template and was activated.
     */
    public boolean activateBuff(Player player, int itemId) {
        return activateBuff(player, itemId, true);
    }

    public boolean activateBuff(Player player, int itemId, boolean notifyClient) {
        if (player == null || player.itemTime == null) {
            return false;
        }
        ItemBuffTemplate spec = buffTemplateProvider.apply(itemId);
        if (spec == null || !spec.active() || spec.durationSec() <= 0) {
            return false;
        }

        long now = System.currentTimeMillis();
        if (spec.isExclusiveGroup()) {
            List<Integer> toRemove = new ArrayList<>();
            for (Map.Entry<Integer, Long> entry : player.itemTime.getActiveBuffsSnapshot().entrySet()) {
                int existingId = entry.getKey();
                if (existingId == itemId) {
                    continue;
                }
                ItemBuffTemplate existingSpec = buffTemplateProvider.apply(existingId);
                if (existingSpec != null && spec.buffGroup().equals(existingSpec.buffGroup())) {
                    toRemove.add(existingId);
                }
            }
            for (int oldId : toRemove) {
                player.itemTime.removeBuff(oldId);
                if (notifyClient) {
                    int oldIcon = resolveIconId(oldId);
                    if (oldIcon > 0) {
                        ItemTimeService.gI().removeItemTime(player, oldIcon);
                    }
                    if (oldId == ConstItem.TUI_CHUOT_PHAT_TAI) {
                        Service.gI().sendLuckyMouse(player, false);
                    }
                }
            }
        }

        player.itemTime.setBuffExpireAt(itemId, now + spec.durationMillis());

        if (notifyClient) {
            int newIcon = resolveIconId(itemId);
            if (newIcon > 0) {
                ItemTimeService.gI().sendItemTime(player, newIcon, spec.durationSec());
            }
            if (itemId == ConstItem.TUI_CHUOT_PHAT_TAI) {
                Service.gI().sendLuckyMouse(player, true);
            }
            Service.gI().point(player);
        }
        return true;
    }

    /**
     * Collects all valid {@link ItemOption}s from every currently active buff on {@code player}.
     * Utility items without stat options (e.g., {@code #379}, {@code #1635}) are skipped cleanly.
     */
    public static List<ItemOption> getActiveBuffOptions(Player player) {
        if (player == null || player.isPet || player.itemTime == null) {
            return Collections.emptyList();
        }
        long now = System.currentTimeMillis();
        List<ItemOption> result = new ArrayList<>();
        for (Map.Entry<Integer, Long> entry : player.itemTime.getActiveBuffsSnapshot().entrySet()) {
            Long expireAt = entry.getValue();
            if (expireAt == null || expireAt <= now) {
                continue;
            }
            List<ItemOption> opts = optionProvider.apply(entry.getKey());
            if (opts == null || opts.isEmpty()) {
                continue;
            }
            for (ItemOption opt : opts) {
                if (opt != null && opt.optionTemplate != null
                        && opt.optionTemplate.id != ConstOption.EMPTY_OPTION) {
                    result.add(opt);
                }
            }
        }
        return result;
    }

    /**
     * Filters only HP/KI/Attack options ({@code 0, 1, 7, 8, 9, 10, 11, 12, 110}) from active buffs
     * on {@code master} to share with a fused pet.
     */
    public static List<ItemOption> getActiveFusionSharedOptions(Player master) {
        List<ItemOption> all = getActiveBuffOptions(master);
        if (all.isEmpty()) {
            return Collections.emptyList();
        }
        List<ItemOption> shared = new ArrayList<>();
        for (ItemOption opt : all) {
            if (opt != null && opt.optionTemplate != null
                    && FUSION_SHARED_OPTION_IDS.contains(opt.optionTemplate.id)) {
                shared.add(opt);
            }
        }
        return shared;
    }
}
