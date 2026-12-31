package nro.domain.boss;

/**
 * Boss IDs aligned 1-1 with {@code nrobakhi_common.boss_template.id} ({@code -1..-154}).
 * Runtime-only clones and sub-variants without dedicated {@code boss_template} rows use
 * IDs {@code <= -1000} so they never collide with DB template IDs.
 */
public class BossID {

    //========================WORLD & MAIN TASK (DB: -1..-71)========================
    public static final int TAU_PAY_PAY_DONG_NAM_KARIN = -1;
    public static final int SU = -2;
    public static final int MAI = -3;
    public static final int PILAP = -4;

    public static final int KUKU = -5;
    public static final int MAP_DAU_DINH = -6;
    public static final int RAMBO = -7;

    public static final int SO_4 = -8;
    public static final int SO_3 = -9;
    public static final int SO_2 = -10;
    public static final int SO_1 = -11;
    public static final int TIEU_DOI_TRUONG = -12;

    public static final int FIDE = -13; // FIDE_DAI_CA_1
    public static final int FIDE_DAI_CA_2 = -14;
    public static final int FIDE_DAI_CA_3 = -15;

    public static final int ANDROID_19 = -16;
    public static final int DR_KORE = -17;
    public static final int ANDROID_15 = -18;
    public static final int ANDROID_14 = -19;
    public static final int ANDROID_13 = -20;

    public static final int POC = -21;
    public static final int PIC = -22;
    public static final int KING_KONG = -23;

    public static final int XEN_BO_HUNG = -24; // XEN_BO_HUNG_1
    public static final int XEN_BO_HUNG_2 = -25;
    public static final int XEN_BO_HUNG_3 = -26;
    public static final int XEN_CON_1 = -27;   // XEN_CON
    public static final int SIEU_BO_HUNG = -28; // SIEU_BO_HUNG_1
    public static final int SIEU_BO_HUNG_2 = -29;

    public static final int COOLER = -30;
    public static final int COOLER_2 = -31;
    public static final int FROST_1 = -32;
    public static final int FROST_2 = -33;
    public static final int FROST_3 = -34;
    public static final int CHILL_1 = -35;
    public static final int CHILL_2 = -36;
    public static final int CUMBER = -37;
    public static final int SUPER_CUMBER = -38;

    public static final int SO_4_NM = -39;
    public static final int SO_3_NM = -40;
    public static final int SO_2_NM = -41;
    public static final int SO_1_NM = -42;
    public static final int TIEU_DOI_TRUONG_NM = -43;

    public static final int BLACK_GOKU = -44;
    public static final int SUPER_BLACK_GOKU = -45;

    public static final int BUJIN = -46;
    public static final int KOGU = -47;
    public static final int ZANGYA = -48;
    public static final int BIDO = -49;
    public static final int BOJACK = -50;
    public static final int SUPER_BOJACK = -51;

    public static final int SOI_BASIL = -52;
    public static final int SOI_LAVENDER = -53;
    public static final int SOI_BERGAMO = -54;
    public static final int DUONG_TANG = -55;
    public static final int TON_NGO_KHONG = -56;
    public static final int TRU_BAT_GIOI = -57;
    public static final int SA_TANG = -58;
    public static final int DORAEMON = -59;
    public static final int XUKA = -60;
    public static final int NOBITA = -61;
    public static final int XEKO = -62;
    public static final int CHAIEN = -63;

    public static final int CADIC_M = -64;
    public static final int BABY = -65;
    public static final int BABY_2 = -66;
    public static final int BABY_3 = -67;
    public static final int JIREN = -68;
    public static final int SUPER_JIREN = -69;

    public static final int BROLY = -70;
    public static final int SUPER_BROLY = -71;

    //========================MINI BOSS (DB: -72..-75)========================
    public static final int AN_TROM = -72;
    public static final int O_DO1 = -73;         // O_DO_MINI
    public static final int XINBATO_MINI = -74;
    public static final int SOI_HEC_QUYN1 = -75; // SOI_HEC_QUYN_MINI

    //========================DOANH TRAI / BDKB / CDRD / KGHD (DB: -76..-87)========================
    public static final int TRUNG_UY_TRANG = -76;
    public static final int TRUNG_UY_THEP = -77;
    public static final int TRUNG_UY_XANH_LO = -78;
    public static final int NINJA_AO_TIM = -79;
    public static final int NINJA_AO_TIM_CLONE = -80;
    public static final int ROBOT_VE_SI = -81;
    public static final int TRUNG_UY_XANH_LO_BDKB = -82;
    public static final int SAIBAMEN = -83;
    public static final int NADIC = -84;
    public static final int CADICH = -85;
    public static final int DR_LYCHEE = -86;
    public static final int HATCHIYACK = -87;

    //========================MABU 12H & MABU 2H (DB: -88..-102)========================
    public static final int DRABURA = -88;
    public static final int BUI_BUI = -89;
    public static final int BUI_BUI_2 = -90;
    public static final int YA_CON = -91;
    public static final int DRABURA_2 = -92;
    public static final int GOKU = -93;
    public static final int CADIC = -94;
    public static final int MABU_12H = -95;
    public static final int DRABURA_3 = -96;
    public static final int MABU = -97;
    public static final int SUPERBU = -98;
    public static final int BU_TENK = -99;
    public static final int BU_HAN = -100;
    public static final int KID_BU = -101;
    public static final int SUPER_BU_BUNG = -102;

    //========================DAI HOI VO THUAT 23 & VO DAI BHM (DB: -103..-119)========================
    public static final int SOI_HEC_QUYN = -103;
    public static final int O_DO = -104;
    public static final int XINBATO = -105;
    public static final int CHA_PA = -106;
    public static final int PON_PUT = -107;
    public static final int CHAN_XU = -108;
    public static final int YAMCHA = -109;
    public static final int JACKY_CHUN = -110;
    public static final int THIEN_XIN_HANG = -111;
    public static final int THIEN_XIN_HANG_CLONE = -112;
    public static final int LIU_LIU = -113;
    public static final int POCOLO = -114;
    public static final int DRACULA = -115;
    public static final int NGUOI_VO_HINH = -116;
    public static final int BONG_BANG = -117;
    public static final int VUA_QUY_SA_TANG = -118;
    public static final int THO_DAU_BAC = -119;

    //========================YARDART (DB: -120..-123)========================
    public static final int TAP_SU = -120;
    public static final int TAN_BINH = -121;
    public static final int CHIEN_BINH = -122;
    public static final int DOI_TRUONG = -123;

    //========================THAP KARIN & TRAINING (DB: -124..-132)========================
    public static final int TAUPAYPAY = -124;
    public static final int KARIN = -125;
    public static final int YAJIRO = -126;
    public static final int MRPOPO = -127;
    public static final int THUONG_DE = -128;
    public static final int KHI_BUBBLES = -129;
    public static final int THAN_VU_TRU = -130;
    public static final int TO_SU_KAIO = -131;
    public static final int WHIS = -132;

    //========================BOSS 21H & EVENTS (DB: -133..-154)========================
    public static final int GOLDEN_FRIEZA = -133;
    public static final int RONG_NHI_1 = -134;
    public static final int RONG_NHI_2 = -135;
    public static final int RONG_NHI_3 = -136;
    public static final int RONG_NHI_4 = -137;
    public static final int RONG_NHI_5 = -138;
    public static final int RONG_NHI_6 = -139;
    public static final int RONG_NHI_7 = -140;
    public static final int KHIDOT = -141;
    public static final int NGUYETTHAN = -142;
    public static final int NHATTHAN = -143;
    public static final int THO_DAI_CA = -144;
    public static final int MATROI = -145;
    public static final int DOI = -146;
    public static final int BIMA = -147;
    public static final int SON_TINH = -148;
    public static final int THUY_TINH = -149;
    public static final int ONG_GIA_NOEL = -150;
    public static final int LAN_CON = -151;
    public static final int KOJIRO = -152;
    public static final int MUSASHI = -153;
    public static final int MIU_MIU = -154;

    //========================RUNTIME-ONLY CLONES & SUB-VARIANTS (<= -1000, NO DB COLLISION)========================
    public static final int NINJA_AO_TIM1 = -1001;
    public static final int NINJA_AO_TIM2 = -1002;
    public static final int NINJA_AO_TIM3 = -1003;
    public static final int NINJA_AO_TIM4 = -1004;
    public static final int NINJA_AO_TIM5 = -1005;
    public static final int NINJA_AO_TIM6 = -1006;

    public static final int XEN_CON_2 = -1012;
    public static final int XEN_CON_3 = -1013;
    public static final int XEN_CON_4 = -1014;
    public static final int XEN_CON_5 = -1015;
    public static final int XEN_CON_6 = -1016;
    public static final int XEN_CON_7 = -1017;

    public static final int TAP_SU_0 = -1020;
    public static final int TAP_SU_1 = -1021;
    public static final int TAP_SU_2 = -1022;
    public static final int TAP_SU_3 = -1023;
    public static final int TAP_SU_4 = -1024;
    public static final int TAN_BINH_5 = -1025;
    public static final int TAN_BINH_0 = -1026;
    public static final int TAN_BINH_1 = -1027;
    public static final int TAN_BINH_2 = -1028;
    public static final int TAN_BINH_3 = -1029;
    public static final int TAN_BINH_4 = -1030;
    public static final int CHIEN_BINH_5 = -1031;
    public static final int CHIEN_BINH_0 = -1032;
    public static final int CHIEN_BINH_1 = -1033;
    public static final int CHIEN_BINH_2 = -1034;
    public static final int CHIEN_BINH_3 = -1035;
    public static final int CHIEN_BINH_4 = -1036;
    public static final int DOI_TRUONG_5 = -1037;

    public static final int THIEN_XIN_HANG_CLONE1 = -1041;
    public static final int THIEN_XIN_HANG_CLONE2 = -1042;
    public static final int THIEN_XIN_HANG_CLONE3 = -1043;
    public static final int TAU_PAY_PAY = -1044;
    public static final int PO_CO_LO = -1045;

    public static final int DEATH_BEAM_1 = -1051;
    public static final int DEATH_BEAM_2 = -1052;
    public static final int DEATH_BEAM_3 = -1053;
    public static final int DEATH_BEAM_4 = -1054;
    public static final int DEATH_BEAM_5 = -1055;
    public static final int HAKAI = -1056;

    public static final int TDST = -1060;
    public static final int HIT = -1061;
    public static final int Virut = -1062;
    public static final int MAT_TROI = -1063;
    public static final int TAU_PAIPAI = -1064;
    public static final int RONG_NHI = -1065;
    public static final int GAU_TUONG_CUOP = -1066;

    public static boolean isNinjaAoTimClone(long bossId) {
        return bossId <= NINJA_AO_TIM1 && bossId >= NINJA_AO_TIM6;
    }
}
