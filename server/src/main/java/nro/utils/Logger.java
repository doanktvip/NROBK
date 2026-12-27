package nro.utils;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import nro.app.GameScheduler;
import org.slf4j.LoggerFactory;

/**
 * Color-compatible logging facade backed by SLF4J + Logback.
 */
public class Logger {

    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("NroBaKhi");

    public static final String RESET = "\033[0m";
    public static final String BLACK = "\033[0;30m";
    public static final String RED = "\033[0;31m";
    public static final String GREEN = "\033[0;32m";
    public static final String YELLOW = "\033[0;33m";
    public static final String BLUE = "\033[0;34m";
    public static final String PURPLE = "\033[0;35m";
    public static final String CYAN = "\033[0;36m";
    public static final String WHITE = "\033[0;37m";
    public static final String PINK = "\033[95m";

    public static final String BLACK_BOLD = "\033[1;30m";
    public static final String RED_BOLD = "\033[1;31m";
    public static final String GREEN_BOLD = "\033[1;32m";
    public static final String YELLOW_BOLD = "\033[1;33m";
    public static final String BLUE_BOLD = "\033[1;34m";
    public static final String PURPLE_BOLD = "\033[1;35m";
    public static final String CYAN_BOLD = "\033[1;36m";
    public static final String WHITE_BOLD = "\033[1;37m";

    public static final String BLACK_UNDERLINED = "\033[4;30m";
    public static final String RED_UNDERLINED = "\033[4;31m";
    public static final String GREEN_UNDERLINED = "\033[4;32m";
    public static final String YELLOW_UNDERLINED = "\033[4;33m";
    public static final String BLUE_UNDERLINED = "\033[4;34m";
    public static final String PURPLE_UNDERLINED = "\033[4;35m";
    public static final String CYAN_UNDERLINED = "\033[4;36m";
    public static final String WHITE_UNDERLINED = "\033[4;37m";

    public static final String BLACK_BACKGROUND = "\033[40m";
    public static final String RED_BACKGROUND = "\033[41m";
    public static final String GREEN_BACKGROUND = "\033[42m";
    public static final String YELLOW_BACKGROUND = "\033[43m";
    public static final String BLUE_BACKGROUND = "\033[44m";
    public static final String PURPLE_BACKGROUND = "\033[45m";
    public static final String CYAN_BACKGROUND = "\033[46m";
    public static final String WHITE_BACKGROUND = "\033[47m";

    public static final String BLACK_BRIGHT = "\033[0;90m";
    public static final String RED_BRIGHT = "\033[0;91m";
    public static final String GREEN_BRIGHT = "\033[0;92m";
    public static final String YELLOW_BRIGHT = "\033[0;93m";
    public static final String BLUE_BRIGHT = "\033[0;94m";
    public static final String PURPLE_BRIGHT = "\033[0;95m";
    public static final String CYAN_BRIGHT = "\033[0;96m";
    public static final String WHITE_BRIGHT = "\033[0;97m";

    public static final String BLACK_BOLD_BRIGHT = "\033[1;90m";
    public static final String RED_BOLD_BRIGHT = "\033[1;91m";
    public static final String GREEN_BOLD_BRIGHT = "\033[1;92m";
    public static final String YELLOW_BOLD_BRIGHT = "\033[1;93m";
    public static final String BLUE_BOLD_BRIGHT = "\033[1;94m";
    public static final String PURPLE_BOLD_BRIGHT = "\033[1;95m";
    public static final String CYAN_BOLD_BRIGHT = "\033[1;96m";
    public static final String WHITE_BOLD_BRIGHT = "\033[1;97m";

    public static final String BLACK_BACKGROUND_BRIGHT = "\033[0;100m";
    public static final String RED_BACKGROUND_BRIGHT = "\033[0;101m";
    public static final String GREEN_BACKGROUND_BRIGHT = "\033[0;102m";
    public static final String YELLOW_BACKGROUND_BRIGHT = "\033[0;103m";
    public static final String BLUE_BACKGROUND_BRIGHT = "\033[0;104m";
    public static final String PURPLE_BACKGROUND_BRIGHT = "\033[0;105m";
    public static final String CYAN_BACKGROUND_BRIGHT = "\033[0;106m";
    public static final String WHITE_BACKGROUND_BRIGHT = "\033[0;107m";

    private static String stripTrailingNewline(String text) {
        if (text == null) {
            return "";
        }
        return text.endsWith("\n") ? text.substring(0, text.length() - 1) : text;
    }

    public static void log(String text) {
        LOG.info("{}", stripTrailingNewline(text));
    }

    public static void logln(String text) {
        LOG.info("{}", text);
    }

    public static void log(String color, String text) {
        LOG.info("{}{}{}", color, stripTrailingNewline(text), RESET);
    }

    public static void logln(String color, String text) {
        LOG.info("{}{}{}", color, text, RESET);
    }

    public static void success(String text) {
        LOG.info("{}{}{}", GREEN, stripTrailingNewline(text), RESET);
    }

    public static void ThongBao(String text) {
        LOG.info("{}{}{}", BLACK, stripTrailingNewline(text), RESET);
    }

    public static void successln(String text) {
        LOG.info("{}{}{}", GREEN, text, RESET);
    }

    public static void warning(String text) {
        LOG.warn("{}{}{}", YELLOW, stripTrailingNewline(text), RESET);
    }

    public static void warningln(String text) {
        LOG.warn("{}{}{}", YELLOW, text, RESET);
    }

    public static void error(String text) {
        LOG.error("{}{}{}", RED, stripTrailingNewline(text), RESET);
    }

    public static void errorln(String text) {
        LOG.error("{}{}{}", RED, text, RESET);
    }

    public static void primary(String text) {
        LOG.info("{}{}{}", BLUE, stripTrailingNewline(text), RESET);
    }

    public static void primaryln(String text) {
        LOG.info("{}{}{}", BLUE, text, RESET);
    }

    public static void logException(Class<?> clazz, Throwable ex, String... log) {
        org.slf4j.Logger target = clazz != null ? LoggerFactory.getLogger(clazz) : LOG;
        String msg = (log != null && log.length > 0 && log[0] != null) ? log[0] : "Unhandled exception";
        target.error(msg, ex);
    }

    public static void fileLog(String playerName, String string) {
        GameScheduler.runVirtual("file-log-" + playerName, () -> {
            try {
                SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy + HH:mm:ss");
                String timeNow = formatter.format(new Date());
                String logEntry = timeNow + " + " + string;
                writeFile("log/" + playerName + "_log.txt", logEntry);
            } catch (IOException e) {
                LOG.warn("Failed to write player log file for {}", playerName, e);
            }
        });
    }

    private static void writeFile(String filePath, String content) throws IOException {
        File file = new File(filePath);
        file.getParentFile().mkdirs();
        try (FileWriter fw = new FileWriter(file, true);
             BufferedWriter bw = new BufferedWriter(fw);
             PrintWriter out = new PrintWriter(bw)) {
            out.println(content);
        }
    }
}
