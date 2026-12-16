package restaurant;

// Утилита для потокобезопасного вывода логов с временной меткой [MM:SS.mmm] от старта смены
public class Logger {
    private static volatile long startTimeMs = System.currentTimeMillis();

    // Сброс таймера в момент открытия ресторана
    public static void reset() {
        startTimeMs = System.currentTimeMillis();
    }

    public static synchronized void log(String message) {
        long elapsed = Math.max(0, System.currentTimeMillis() - startTimeMs);
        long minutes = elapsed / 60000;
        long seconds = (elapsed % 60000) / 1000;
        long millis = elapsed % 1000;

        System.out.printf("[%02d:%02d.%03d] %s%n", minutes, seconds, millis, message);
    }
}
