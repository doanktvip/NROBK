package nro.domain.charm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import nro.consts.ConstOption;
import nro.domain.item.Item.ItemOption;
import nro.domain.item.ItemService;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import nro.domain.player.system.Template.ItemTemplate;

/**
 * Cầu nối Data-Driven giữa hệ thống Bùa ({@code item_template.type = 20}) với pipeline {@code StatCalculator}:
 * <ul>
 *   <li>Trả về toàn bộ {@link ItemOption} của các bùa đang có hiệu lực (đọc 100% từ {@code item_template_option},
 *       không chứa hằng số số học hay fallback hardcode).</li>
 *   <li>Cung cấp các hàm kiểm tra cơ chế boolean cho 4 bùa đặc biệt ({@code 216, 217, 218, 219})
 *       và trạng thái Bùa Đệ Tử ({@code 522, 671}).</li>
 * </ul>
 */
public final class CharmEffectService {

    private static final Function<Integer, List<ItemOption>> DEFAULT_OPTION_PROVIDER = itemId -> {
        ItemTemplate tpl = ItemService.gI().getTemplate(itemId.shortValue());
        if (tpl == null || tpl.itemOptions == null) {
            return Collections.emptyList();
        }
        return tpl.itemOptions;
    };

    private static volatile Function<Integer, List<ItemOption>> optionProvider = DEFAULT_OPTION_PROVIDER;

    private CharmEffectService() {
    }

    /** Ghi đè nguồn đọc {@code ItemTemplate.itemOptions} phục vụ unit test. */
    public static void setOptionProvider(Function<Integer, List<ItemOption>> provider) {
        optionProvider = (provider != null) ? provider : DEFAULT_OPTION_PROVIDER;
    }

    public static void resetOptionProvider() {
        optionProvider = DEFAULT_OPTION_PROVIDER;
    }

    /**
     * Gom toàn bộ {@link ItemOption} hợp lệ (bỏ qua {@link ConstOption#EMPTY_OPTION}) của các bùa
     * cá nhân và bang hội đang có hiệu lực trên {@code player} để đổ trực tiếp vào {@code StatCalculator}.
     * <p>
     * Trả về danh sách rỗng nếu {@code player == null} hoặc {@code player.isPet}
     * (vì bùa nằm trên nhân vật chính/bang hội và {@code opt 51} tự nạp vào {@code master.nPoint.tlTNSMPet}).
     */
    public static List<ItemOption> getActiveCharmOptions(Player player) {
        if (player == null || player.isPet) {
            return Collections.emptyList();
        }
        List<ItemOption> activeOptions = new ArrayList<>();
        for (CharmType type : CharmType.values()) {
            boolean active = (type.scope == CharmScope.PERSONAL)
                    ? CharmService.gI().hasPersonalCharm(player, type)
                    : CharmService.gI().hasClanCharm(player, type);
            if (!active) {
                continue;
            }
            List<ItemOption> options = optionProvider.apply(type.itemId);
            if (options == null || options.isEmpty()) {
                continue;
            }
            for (ItemOption opt : options) {
                if (opt != null && opt.optionTemplate != null
                        && opt.optionTemplate.id != ConstOption.EMPTY_OPTION) {
                    activeOptions.add(opt);
                }
            }
        }
        return activeOptions;
    }

    /** Giới hạn sát thương từ quái để Bùa Bất Tử (217) giữ lại tối thiểu 1 HP. */
    public static long applyImmortalClamp(Player target, boolean isMobAttack, long damage) {
        if (isMobAttack && target != null && target.nPoint != null
                && CharmService.gI().hasPersonalCharm(target, CharmType.BAT_TU)
                && damage >= target.nPoint.hp) {
            return Math.max(0L, target.nPoint.hp - 1L);
        }
        return damage;
    }

    /** Kiểm tra đang ở trạng thái 1 HP được bảo vệ bởi Bùa Bất Tử (217). */
    public static boolean isImmortalAtOneHp(Player plAtt) {
        return plAtt != null && plAtt.nPoint != null
                && CharmService.gI().hasPersonalCharm(plAtt, CharmType.BAT_TU)
                && plAtt.nPoint.hp <= 1L;
    }

    /** Kiểm tra giảm/không tốn thể lực: Pet dùng Bùa Đệ Tử (522/671), Player dùng Bùa Dẻo Dai (218). */
    public static boolean hasUnlimitedStamina(Player player) {
        if (player == null) {
            return false;
        }
        if (player.isPet) {
            return CharmService.gI().hasPetCharm(((Pet) player).master);
        }
        return CharmService.gI().hasPersonalCharm(player, CharmType.DEO_DAI);
    }

    /** Kiểm tra Bùa Oai Hùng (216): Quái Thủ Lĩnh sợ, đánh yếu như quái thường. */
    public static boolean isLeaderMobFeared(Player player) {
        return CharmService.gI().hasPersonalCharm(player, CharmType.OAI_HUNG);
    }

    /** Kiểm tra Bùa Thu Hút (219): tự lấy {@code master} nếu là {@link Pet}. */
    public static boolean canAutoLoot(Player player) {
        if (player == null) {
            return false;
        }
        Player owner = player.isPet ? ((Pet) player).master : player;
        return CharmService.gI().hasPersonalCharm(owner, CharmType.THU_HUT);
    }

    /** Kiểm tra đệ tử được phép tự đánh khi sư phụ đứng yên nhờ Bùa Đệ Tử (522/671). */
    public static boolean canPetAutoAttackWhenMasterIdle(Player master) {
        return CharmService.gI().hasPetCharm(master);
    }
}
