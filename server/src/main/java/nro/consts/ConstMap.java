package nro.consts;
public class ConstMap {

    public static final int TILE_TOP = 2;

    // Standard map_template.type (0..5), aligned 1-1 with database/schema/nrobakhi_common.sql & AdminMapRepository::MAP_TYPES
    public static final byte MAP_NORMAL = 0;
    public static final byte MAP_OFFLINE = 1;
    public static final byte MAP_CLAN = 2;
    public static final byte MAP_EVENT = 3;
    public static final byte MAP_CLAN_DUNGEON = 4;
    public static final byte MAP_SOLO_DUNGEON = 5;

    public static boolean isDoanhTrai(int mapId) {
        return mapId >= 53 && mapId <= 62;
    }

    public static boolean isBanDoKhoBau(int mapId) {
        return mapId >= 135 && mapId <= 138;
    }

    public static boolean isConDuongRanDoc(int mapId) {
        return mapId >= 141 && mapId <= 144;
    }

    public static boolean isKhiGasHuyDiet(int mapId) {
        return (mapId >= 147 && mapId <= 149) || mapId == 151 || mapId == 152;
    }

    public static boolean isBlackBallWar(int mapId) {
        return mapId >= 85 && mapId <= 91;
    }

    public static boolean isMaBu12H(int mapId) {
        return mapId >= 114 && mapId <= 120;
    }

    public static boolean isMaBu14H(int mapId) {
        return mapId == 127 || mapId == 128;
    }

    public static boolean isTayKarin(int mapId) {
        return mapId == 146;
    }

    public static boolean isClanMap(int mapId) {
        return mapId == 153;
    }
// DataMap
    public static final int LANG_ARU = 0;
    public static final int DOI_HOA_CUC = 1;
    public static final int THUNG_LUNG_TRE = 2;
    public static final int RUNG_NAM = 3;
    public static final int RUNG_XUONG = 4;
    public static final int DAO_KAME = 5;
    public static final int DONG_KARIN = 6;
    public static final int LANG_MORI = 7;
    public static final int DOI_NAM_TIM = 8;
    public static final int THI_TRAN_MOORI = 9;
    public static final int THUNG_LUNG_NAMEC = 10;
    public static final int THUNG_LUNG_MAIMA = 11;
    public static final int VUC_MAIMA = 12;
    public static final int DAO_GURU = 13;
    public static final int LANG_KAKAROT = 14;
    public static final int DOI_HOANG = 15;
    public static final int LANG_PLANT = 16;
    public static final int RUNG_NGUYEN_SINH = 17;
    public static final int RUNG_THONG_XAYDA = 18;
    public static final int THANH_PHO_VEGETA = 19;
    public static final int VACH_NUI_DEN = 20;
    public static final int NHA_GOHAN = 21;
    public static final int NHA_MOORI = 22;
    public static final int NHA_BROLY = 23;
    public static final int TRAM_TAU_VU_TRU = 24;
    public static final int TRAM_TAU_VU_TRU_25 = 25;
    public static final int TRAM_TAU_VU_TRU_26 = 26;
    public static final int RUNG_BAMBOO = 27;
    public static final int RUNG_DUONG_XI = 28;
    public static final int NAM_KAME = 29;
    public static final int DAO_BULONG = 30;
    public static final int NUI_HOA_VANG = 31;
    public static final int NUI_HOA_TIM = 32;
    public static final int NAM_GURU = 33;
    public static final int DONG_NAM_GURU = 34;
    public static final int RUNG_CO = 35;
    public static final int RUNG_DA = 36;
    public static final int THUNG_LUNG_DEN = 37;
    public static final int BO_VUC_DEN = 38;
    public static final int VACH_NUI_ARU = 39; // Nơi bắt đầu (Trái Đất)
    public static final int VACH_NUI_MOORI = 40; // Nơi bắt đầu (Namếc)
    public static final int VUC_PLANT = 41; // Nơi bắt đầu (Xayda)
    public static final int VACH_NUI_ARU_42 = 42;
    public static final int VACH_NUI_MOORI_43 = 43;
    public static final int VACH_NUI_KAKAROT = 44;
    public static final int THAN_DIEN = 45;
    public static final int THAP_KARIN = 46;
    public static final int RUNG_KARIN = 47;
    public static final int HANH_TINH_KAIO = 48;
    public static final int PHONG_TAP_THOI_GIAN = 49;
    public static final int THANH_DIA_KAIO = 50;
    public static final int DAU_TRUONG = 51;
    public static final int DAI_HOI_VO_THUAT = 52;
    public static final int TUONG_THANH_1 = 53;
    public static final int TANG_3 = 54;
    public static final int TANG_1 = 55;
    public static final int TANG_2 = 56;
    public static final int TANG_4 = 57;
    public static final int TUONG_THANH_2 = 58;
    public static final int TUONG_THANH_3 = 59;
    public static final int TRAI_DOC_NHAN_1 = 60;
    public static final int TRAI_DOC_NHAN_2 = 61;
    public static final int TRAI_DOC_NHAN_3 = 62;
    public static final int TRAI_LINH_FIDE = 63;
    public static final int NUI_DAY_LEO = 64;
    public static final int NUI_CAY_QUY = 65;
    public static final int TRAI_QUY_GIA = 66;
    public static final int VUC_CHET = 67;
    public static final int THUNG_LUNG_NAPPA = 68;
    public static final int VUC_CAM = 69;
    public static final int NUI_APPULE = 70;
    public static final int CAN_CU_RASPBERRY = 71;
    public static final int THUNG_LUNG_RASPBERRY = 72;
    public static final int THUNG_LUNG_CHET = 73;
    public static final int DOI_CAY_FIDE = 74;
    public static final int KHE_NUI_TU_THAN = 75;
    public static final int NUI_DA = 76;
    public static final int RUNG_DA_77 = 77;
    public static final int LANH_DIA_FIZE = 78;
    public static final int NUI_KHI_DO = 79;
    public static final int NUI_KHI_VANG = 80;
    public static final int HANG_QUY_CHIM = 81;
    public static final int NUI_KHI_DEN = 82;
    public static final int HANG_KHI_DEN = 83;
    public static final int SIEU_THI = 84;
    public static final int HANH_TINH_M_2 = 85;
    public static final int HANH_TINH_POLARIS = 86;
    public static final int HANH_TINH_CRETACEOUS = 87;
    public static final int HANH_TINH_MONMAASU = 88;
    public static final int HANH_TINH_RUDEEZE = 89;
    public static final int HANH_TINH_GELBO = 90;
    public static final int HANH_TINH_TIGERE = 91;
    public static final int THANH_PHO_PHIA_DONG = 92;
    public static final int THANH_PHO_PHIA_NAM = 93;
    public static final int DAO_BALE = 94;
    public static final int CAO_NGUYEN = 96;
    public static final int THANH_PHO_PHIA_BAC = 97;
    public static final int NGON_NUI_PHIA_BAC = 98;
    public static final int THUNG_LUNG_PHIA_BAC = 99;
    public static final int THI_TRAN_GINDER = 100;
    public static final int NHA_BUNMA = 102;
    public static final int VO_DAI_XEN_BO_HUNG = 103;
    public static final int SAN_SAU_SIEU_THI = 104;
    public static final int CANH_DONG_TUYET = 105;
    public static final int RUNG_TUYET = 106;
    public static final int NUI_TUYET = 107;
    public static final int DONG_SONG_BANG = 108;
    public static final int RUNG_BANG = 109;
    public static final int HANG_BANG = 110;
    public static final int DONG_NAM_KARIN = 111;
    public static final int VO_DAI_HAT_MIT = 112;
    public static final int DAI_HOI_VO_THUAT_113 = 113;
    public static final int CONG_PHI_THUYEN = 114;
    public static final int PHONG_CHO = 115;
    public static final int THANH_DIA_KAIO_116 = 116;
    public static final int CUA_AI_1 = 117;
    public static final int CUA_AI_2 = 118;
    public static final int CUA_AI_3 = 119;
    public static final int PHONG_CHI_HUY = 120;
    public static final int NGU_HANH_SON = 122;
    public static final int NGU_HANH_SON_123 = 123;
    public static final int NGU_HANH_SON_124 = 124;
    public static final int THANH_PHO_SANTA = 126;
    public static final int CONG_PHI_THUYEN_127 = 127;
    public static final int BUNG_MABU = 128;
    public static final int DAI_HOI_VO_THUAT_129 = 129;
    public static final int HANH_TINH_YARDART = 131;
    public static final int HANH_TINH_YARDART_2 = 132;
    public static final int HANH_TINH_YARDART_3 = 133;
    public static final int DONG_HAI_TAC = 135;
    public static final int HANG_BACH_TUOC = 136;
    public static final int DONG_KHO_BAU = 137;
    public static final int CANG_HAI_TAC = 138;
    public static final int HANH_TINH_POTAUFEU = 139;
    public static final int HANG_DONG_POTAUFEU = 140;
    public static final int CON_DUONG_RAN_DOC = 141;
    public static final int CON_DUONG_RAN_DOC_142 = 142;
    public static final int CON_DUONG_RAN_DOC_143 = 143;
    public static final int HOANG_MAC = 144;
    public static final int VO_DAI_SIEU_CAP = 145;
    public static final int TAY_KARIN = 146;
    public static final int SA_MAC = 147;
    public static final int LAU_DAI_LYCHEE = 148;
    public static final int THANH_PHO_SANTA_149 = 149;
    public static final int LOI_DAI = 150;
    public static final int HANH_TINH_BONG_TOI = 151;
    public static final int VUNG_DAT_BANG_GIA = 152;
    public static final int LANH_DIA_BANG_HOI = 153;
    public static final int HANH_TINH_BILL = 154;
    public static final int HANH_TINH_NGUC_TU = 155;
    public static final int TAY_THANH_DIA = 156;
    public static final int DONG_THANH_DIA = 157;
    public static final int BAC_THANH_DIA = 158;
    public static final int NAM_THANH_DIA = 159;
    public static final int KHU_HANG_DONG = 160;
    public static final int BIA_RUNG_NGUYEN_THUY = 161;
    public static final int RUNG_NGUYEN_THUY = 162;
    public static final int LANG_PLANT_NGUYEN_THUY = 163;
    public static final int TRANH_NGOC_NAMEC = 164;
    public static final int MAP_BOSS = 165;
    public static final int HANH_TINH_NGUC_TU_166 = 166;
    public static final int DIA_NGUC_TANG_1 = 167;
    public static final int DIA_NGUC_TANG_2 = 168;
    public static final int KHU_LUYEN_TAP_169 = 169;
    public static final int KHU_LUYEN_TAP_170 = 170;
    public static final int KHU_LUYEN_TAP_171 = 171;
    public static final int DIA_NGUC_TANG_3 = 172;
    public static final int DIA_NGUC_TANG_4 = 173;
    public static final int CANH_DONG_TUYET_2 = 174;
    public static final int RUNG_TUYET_2 = 175;
    public static final int NUI_TUYET_2 = 176;
    public static final int DONG_SONG_BANG_2 = 177;
    public static final int RUNG_BANG_2 = 178;
    public static final int KHU_VUC_THAM_HIEM = 179;
    public static final int PHONG_THI_NGHIEM_MYUU = 180;
    public static final int VINH_HA_LONG = 181;
    public static final int VOI_CHIN_NGA = 182;
    public static final int RUNG_NGUYEN_SINH_183 = 183;
    public static final int RUNG_NGUYEN_SINH_184 = 184;
    public static final int GA_CHIN_CUA = 185;
    public static final int NGUA_CHIN_LMAO = 186;
    public static final int RUNG_NGUYEN_SINH_187 = 187;
    public static final int SA_MAC_HOANG_VU = 188;
    public static final int TAY_THANH_DIA_189 = 189;
    public static final int DONG_THANH_DIA_190 = 190;
    public static final int BAC_THANH_DIA_191 = 191;
    public static final int NAM_THANH_DIA_192 = 192;
    public static final int THAO_NGUYEN_NGU_HANH_SON = 193;
    public static final int HANH_TINH_CEREAL = 194;
    public static final int MANH_DAT_BO_HOANG = 195;
    public static final int VACH_NUI_CEREAL = 196;
    public static final int THI_TRAN_CEREAL = 197;
    public static final int RUNG_CEREAL = 198;
    public static final int THANH_PHO_SUGAR = 199;
    public static final int NGOAI_O_SUGAR = 200;
    public static final int THANH_PHO_NAT = 201;
    public static final int TRAM_HUY_DIET_TRAI_DAT = 202;
    public static final int TRAM_HUY_DIET_NAMEC = 203;
    public static final int MAP_DU_PHONG_205 = 205;
    public static final int HANH_TINH_CHET = 206;
    public static final int LANH_DIA_SON_TINH = 207;
    public static final int LANH_DIA_THUY_TINH = 208;
    public static final int RUNG_RAM = 209;
    public static final int VUC_THAM_HUY_DIET = 210;
    public static final int KHU_RUNG_HUY_DIET = 211;
    public static final int KHU_RUNG_VO_SI_XD = 213;
    public static final int KHU_RUNG_VO_SI_NM = 214;
    public static final int KHU_RUNG_VO_SI_TD = 215;
    public static final int DONG_NAM_KARIN_216 = 216;
    public static final int VACH_NUI_VAMCHAR = 217;
    public static final int CANH_DONG_THIEN_SU = 218;
    public static final int BAI_BIEN_KAME = 219;
    public static final int CUNG_TRANG = 220;
    public static final int THUNG_LUNG_MAIMA_221 = 221;
    public static final int VUC_MAIMA_222 = 222;
    public static final int DAO_GURU_223 = 223;
    public static final int LANG_KAKAROT_224 = 224;
    public static final int DOI_HOANG_225 = 225;
    public static final int LANG_PLANT_226 = 226;
    public static final int RUNG_NGUYEN_SINH_227 = 227;
    public static final int RUNG_THONG_XAYDA_228 = 228;
    public static final int THANH_PHO_VEGETA_229 = 229;
    public static final int VACH_NUI_DEN_230 = 230;
    public static final int TRAM_TAU_VU_TRU_231 = 231;
    public static final int TRAM_TAU_VU_TRU_232 = 232;
    public static final int TRAM_TAU_VU_TRU_233 = 233;
    public static final int RUNG_BAMBOO_234 = 234;
    public static final int RUNG_DUONG_XI_235 = 235;
    public static final int NAM_KAME_236 = 236;
    public static final int DAO_BULONG_237 = 237;
    public static final int NUI_HOA_VANG_238 = 238;
    public static final int NUI_HOA_TIM_239 = 239;
    public static final int NAM_GURU_240 = 240;
    public static final int DONG_NAM_GURU_241 = 241;
    public static final int RUNG_CO_242 = 242;
    public static final int RUNG_DA_243 = 243;
    public static final int THUNG_LUNG_DEN_244 = 244;
    public static final int BO_VUC_DEN_245 = 245;
    public static final int VACH_NUI_ARU_246 = 246;
    public static final int VACH_NUI_MOORI_247 = 247;
    public static final int VACH_NUI_KAKAROT_248 = 248;
    //type change map
    public static final int CHANGE_CAPSULE = 500;
    public static final int CHANGE_BLACK_BALL = 501;
    public static final int CHANGE_MAP_MA_BU = 502;

}
