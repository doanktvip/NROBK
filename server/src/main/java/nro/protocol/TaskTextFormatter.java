package nro.protocol;

import java.util.Map;

/**
 * Thay thế toàn bộ placeholder `{token}` trong tên/mô tả/notify nhiệm vụ theo hành tinh:
 * `0` (Trái Đất), `1` (Namếc), `2` (Xayda).
 */
public final class TaskTextFormatter {

    private static final Map<String, String[]> TOKENS = Map.ofEntries(
            Map.entry("{elder}", new String[]{"Ông Gôhan", "Ông Moori", "Ông Paragus"}),
            Map.entry("{village}", new String[]{"Làng Aru", "Làng Mori", "Làng Kakarot"}),
            Map.entry("{cliff_map}", new String[]{"Vách núi Aru", "Vách núi Moori", "Vách núi Kakarot"}),
            Map.entry("{food_map}", new String[]{"Đồi hoa cúc", "Đồi nấm tím", "Đồi hoang"}),
            Map.entry("{master}", new String[]{"Quy Lão Kamê", "Trưởng Lão Guru", "Vua Vegeta"}),
            Map.entry("{master_map}", new String[]{"Đảo Kamê", "Đảo Guru", "Vách núi đen"}),
            Map.entry("{shop_npc}", new String[]{"Bunma", "Dende", "Appule"}),
            Map.entry("{map_500}", new String[]{"Đồi hoa cúc", "Đồi nấm tím", "Đồi hoang"}),
            Map.entry("{mob_500}", new String[]{"Khủng long", "Lợn lòi", "Quỷ đất"}),
            Map.entry("{map_fly_600}", new String[]{"Thung lũng tre", "Thị trấn Moori", "Làng Plant"}),
            Map.entry("{mob_fly_600}", new String[]{"Thằn lằn bay", "Phi long", "Quỷ bay"}),
            Map.entry("{map_1000}", new String[]{"Rừng nấm", "Thung lũng Namếc", "Rừng nguyên sinh"}),
            Map.entry("{mob_1000}", new String[]{"Khủng long mẹ", "Lợn lòi mẹ", "Quỷ đất mẹ"}),
            Map.entry("{mob_3000}", new String[]{"Heo rừng", "Heo da xanh", "Heo xayda"}),
            Map.entry("{map_12000}", new String[]{"Rừng xương", "Đảo Guru", "Vách núi đen"}),
            Map.entry("{mob_12000}", new String[]{"Bulon", "Ukulele", "Quỷ mập"})
    );

    private TaskTextFormatter() {
    }

    public static String format(int gender, String text) {
        if (text == null || text.isEmpty() || text.indexOf('{') < 0) {
            return text != null ? text : "";
        }
        int idx = (gender >= 0 && gender <= 2) ? gender : 0;
        String result = text;
        for (Map.Entry<String, String[]> entry : TOKENS.entrySet()) {
            if (result.contains(entry.getKey())) {
                result = result.replace(entry.getKey(), entry.getValue()[idx]);
            }
        }
        return result;
    }
}
