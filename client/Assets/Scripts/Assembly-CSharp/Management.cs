public class Management
{
    public static bool isLogo = true;

#if NRO_DEV
    public static string IpServer = "Ba Khi S1:127.0.0.1:14445:0,0,0";
    public static string LinkWeb = "http://localhost";
#else
    // TODO: Set your production game server host and web portal URL before release build
    public static string IpServer = "Ba Khi S1:game.nrobakhi.com:14445:0,0,0";
    public static string LinkWeb = "https://nrobakhi.com";
#endif

    public static readonly string SceneName = "NROL";

    public static TabType tab = TabType.Tab1;
}
