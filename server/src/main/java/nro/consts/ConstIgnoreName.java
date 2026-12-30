package nro.consts;

import java.util.Locale;

/**
 * Danh sách tên nhân vật và từ khóa bị cấm đặt khi tạo/đổi tên nhân vật.
 */
public final class ConstIgnoreName {

    private ConstIgnoreName() {
    }

    /**
     * Tên bị cấm khớp chính xác (không phân biệt hoa/thường):
     * quyền quản trị, thương hiệu server, tên NPC/Boss/nhân vật chính.
     */
    public static final String[] IGNORE_NAME = {
        // Quản trị, hệ thống, thương hiệu
        "admin", "admins", "admingm", "gamemaster", "moderator", "staff",
        "owner", "founder", "developer", "system", "server", "support",
        "hotro", "cskh", "quantri", "quanly", "bqtgame", "hethong",
        "thongbao", "sukien", "giftcode", "nrobakhi", "bakhi", "ngocrong",
        "dragonball", "chuberong", "teamobi", "testacc", "tester", "botgame",
        // NPC, Boss, nhân vật cốt truyện (tránh giả mạo)
        "songoku", "kakarot", "vegeta", "cadic", "gohan", "onggohan",
        "picolo", "piccolo", "bulma", "bunma", "dende", "appule",
        "santa", "quylao", "karin", "thanmeo", "thuongde", "mrpopo",
        "whis", "beerus", "berus", "broly", "frieza", "cooler",
        "mabu", "superbu", "zamasu", "jiren", "blackgoku", "trunks",
        "krillin", "yamcha", "zeno", "daishinkan", "bahatmit", "lytieunuong",
        "rongthan", "shenron", "porunga", "paragus", "moori", "calick",
        "drbrief", "drgero", "android17", "android18", "android19", "android20",
        "arale", "bardock", "raditz", "nappa", "ginyu", "zarbon",
        "dodoria", "dabura", "babidi", "toppo", "kefla", "gogeta", "vegito"
    };

    /**
     * Từ khóa bị cấm xuất hiện bên trong tên (không phân biệt hoa/thường):
     * mạo danh BQT, lừa đảo/hack, ngôn từ thô tục/phản cảm.
     */
    public static final String[] FORBIDDEN_KEYWORDS = {
        // Mạo danh BQT, lừa đảo, gian lận
        "admin", "nrobakhi", "bakhi", "gamemaster", "quantri", "cskh",
        "hotro", "luadao", "scam", "hack", "cheat", "dupe",
        "buggame", "modmenu", "autofarm", "banacc", "napthe", "napgame",
        // Ngôn từ thô tục, phản cảm (VN & EN)
        "ditme", "ditcon", "ditnhau", "dume", "dumay", "duconme",
        "duma", "clmm", "concho", "sucvat", "matday", "cailon",
        "conlon", "lontrau", "daubuoi", "concu", "caicu", "buoi",
        "chich", "xoac", "fuck", "shit", "bitch", "pussy",
        "dick", "cock", "porn", "hentai", "xxx", "sex",
        "nude", "whore", "slut", "nigger", "faggot", "rape"
    };

    /**
     * Kiểm tra tên nhân vật có nằm trong danh sách cấm hoặc chứa từ khóa cấm không.
     */
    public static boolean isForbiddenName(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            return true;
        }
        String normalized = rawName.trim().toLowerCase(Locale.ROOT);
        for (String ignored : IGNORE_NAME) {
            if (normalized.equals(ignored)) {
                return true;
            }
        }
        for (String keyword : FORBIDDEN_KEYWORDS) {
            if (normalized.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}
