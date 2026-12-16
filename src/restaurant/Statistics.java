package restaurant;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

// Потокобезопасный сбор и вывод итоговой статистики работы ресторана
public class Statistics {
    private final AtomicInteger totalOrdersCreated = new AtomicInteger(0);
    private final List<Order> completedOrders = Collections.synchronizedList(new ArrayList<>());

    // Статистика по каждому повару
    private final Map<String, ChefStats> chefStatsMap = new ConcurrentHashMap<>();

    // Статистика по каждому виду кухонного оборудования
    private final Map<EquipmentType, EquipmentStats> equipmentStatsMap = new EnumMap<>(EquipmentType.class);

    public static class ChefStats {
        int ordersCompleted = 0;
        long activeWorkTimeMs = 0; // время работы над заказами (включая ожидание оборудования)
        long pureCookTimeMs = 0;   // чистое время готовки
        long totalShiftTimeMs = 0; // общее время смены повара
    }

    public static class EquipmentStats {
        int usages = 0;            // сколько раз оборудование использовалось
        int waitCount = 0;         // сколько раз повару пришлось ждать (ожидание >= 10 мс)
        long totalWaitTimeMs = 0;  // суммарное время простоя поваров в ожидании этого оборудования
        long maxWaitTimeMs = 0;    // максимальное разовое ожидание
        long totalBusyTimeMs = 0;  // суммарное время готовки на этом оборудовании
    }

    public Statistics() {
        for (EquipmentType type : EquipmentType.values()) {
            equipmentStatsMap.put(type, new EquipmentStats());
        }
    }

    public void registerChef(String chefName) {
        chefStatsMap.putIfAbsent(chefName, new ChefStats());
    }

    public void recordOrderCreated() {
        totalOrdersCreated.incrementAndGet();
    }

    public void recordOrderCompleted(String chefName, Order order, long activeTimeMs, long pureCookTimeMs) {
        completedOrders.add(order);
        ChefStats stats = chefStatsMap.get(chefName);
        if (stats != null) {
            synchronized (stats) {
                stats.ordersCompleted++;
                stats.activeWorkTimeMs += activeTimeMs;
                stats.pureCookTimeMs += pureCookTimeMs;
            }
        }
    }

    public void recordChefShiftTime(String chefName, long shiftTimeMs) {
        ChefStats stats = chefStatsMap.get(chefName);
        if (stats != null) {
            synchronized (stats) {
                stats.totalShiftTimeMs = shiftTimeMs;
            }
        }
    }

    public void recordEquipmentUsage(EquipmentType type, long waitTimeMs, long busyTimeMs) {
        EquipmentStats stats = equipmentStatsMap.get(type);
        if (stats != null) {
            synchronized (stats) {
                stats.usages++;
                if (waitTimeMs >= 10) {
                    stats.waitCount++;
                }
                stats.totalWaitTimeMs += waitTimeMs;
                if (waitTimeMs > stats.maxWaitTimeMs) {
                    stats.maxWaitTimeMs = waitTimeMs;
                }
                stats.totalBusyTimeMs += busyTimeMs;
            }
        }
    }

    public void printReport(long totalSimulationTimeMs, KitchenEquipment equipment) {
        System.out.println("\n===============================================================================");
        System.out.println("                       ИТОГОВЫЙ ОТЧЕТ РАБОТЫ РЕСТОРАНА                         ");
        System.out.println("===============================================================================");
        System.out.printf("Общее время симуляции: %.2f сек.%n", totalSimulationTimeMs / 1000.0);
        System.out.println("Всего принято заказов: " + totalOrdersCreated.get());
        System.out.println("Всего выполнено заказов: " + completedOrders.size());

        if (!completedOrders.isEmpty()) {
            long sumQueueWait = 0;
            long maxQueueWait = 0;
            long minQueueWait = Long.MAX_VALUE;

            long sumTotalWait = 0;
            long maxTotalWait = 0;
            long minTotalWait = Long.MAX_VALUE;

            synchronized (completedOrders) {
                for (Order o : completedOrders) {
                    long qWait = o.getQueueWaitTimeMs();
                    long tWait = o.getTotalWaitTimeMs();

                    sumQueueWait += qWait;
                    if (qWait > maxQueueWait) maxQueueWait = qWait;
                    if (qWait < minQueueWait) minQueueWait = qWait;

                    sumTotalWait += tWait;
                    if (tWait > maxTotalWait) maxTotalWait = tWait;
                    if (tWait < minTotalWait) minTotalWait = tWait;
                }
            }

            int count = completedOrders.size();
            System.out.println("\n--- Время ожидания заказов ---");
            System.out.printf("В очереди (до начала готовки): среднее = %.2f с | мин = %.2f с | макс = %.2f с%n",
                    (sumQueueWait / (double) count) / 1000.0,
                    minQueueWait / 1000.0,
                    maxQueueWait / 1000.0);
            System.out.printf("Полное (от приема до выдачи):  среднее = %.2f с | мин = %.2f с | макс = %.2f с%n",
                    (sumTotalWait / (double) count) / 1000.0,
                    minTotalWait / 1000.0,
                    maxTotalWait / 1000.0);
        }

        System.out.println("\n--- Статистика загрузки поваров ---");
        List<String> chefNames = new ArrayList<>(chefStatsMap.keySet());
        // Сортируем поваров по номеру (Повар-1, Повар-2, ..., Повар-10)
        chefNames.sort(Comparator.comparingInt(Statistics::extractNumber));

        for (String name : chefNames) {
            ChefStats s = chefStatsMap.get(name);
            double loadPercent = 0.0;
            if (s.totalShiftTimeMs > 0) {
                loadPercent = (s.activeWorkTimeMs * 100.0) / s.totalShiftTimeMs;
                if (loadPercent > 100.0) loadPercent = 100.0;
            }
            long waitEqTimeMs = Math.max(0, s.activeWorkTimeMs - s.pureCookTimeMs);
            System.out.printf("%-10s | Заказов: %2d | Готовка: %5.2f с | Ждал обор.: %5.2f с | Загрузка: %5.1f%%%n",
                    name,
                    s.ordersCompleted,
                    s.pureCookTimeMs / 1000.0,
                    waitEqTimeMs / 1000.0,
                    loadPercent);
        }

        System.out.println("\n--- Статистика оборудования (узкие места Semaphore) ---");
        List<EquipmentType> sortedEquipment = new ArrayList<>(equipmentStatsMap.keySet());
        // Сортируем по убыванию суммарного ожидания, чтобы узкие места были сверху
        sortedEquipment.sort((a, b) -> Long.compare(
                equipmentStatsMap.get(b).totalWaitTimeMs,
                equipmentStatsMap.get(a).totalWaitTimeMs
        ));

        long totalAllEquipmentWaitMs = 0;
        for (EquipmentType type : sortedEquipment) {
            EquipmentStats e = equipmentStatsMap.get(type);
            totalAllEquipmentWaitMs += e.totalWaitTimeMs;
            int limit = equipment.getCapacity(type);
            System.out.printf("%-14s (лимит: %d) | Исп.: %2d | Ожиданий: %2d | Сумм. простой: %5.2f с | Макс: %4.2f с | В работе: %5.2f с%n",
                    type.getTitle(),
                    limit,
                    e.usages,
                    e.waitCount,
                    e.totalWaitTimeMs / 1000.0,
                    e.maxWaitTimeMs / 1000.0,
                    e.totalBusyTimeMs / 1000.0);
        }

        System.out.printf("Суммарный простой поваров в ожидании всего оборудования: %.2f сек.%n",
                totalAllEquipmentWaitMs / 1000.0);

        if (!sortedEquipment.isEmpty()) {
            EquipmentType topBottleneck = sortedEquipment.get(0);
            EquipmentStats topStats = equipmentStatsMap.get(topBottleneck);
            if (topStats.totalWaitTimeMs >= 10) {
                System.out.printf("Главное узкое место кухни: %s (суммарное ожидание %.2f с, макс. %.2f с)%n",
                        topBottleneck.getTitle(),
                        topStats.totalWaitTimeMs / 1000.0,
                        topStats.maxWaitTimeMs / 1000.0);
            } else {
                System.out.println("Узких мест не выявлено: повара не ждали освобождения оборудования.");
            }
        }
        System.out.println("===============================================================================");
    }

    private static int extractNumber(String name) {
        int dashIndex = name.lastIndexOf('-');
        if (dashIndex != -1 && dashIndex + 1 < name.length()) {
            try {
                return Integer.parseInt(name.substring(dashIndex + 1));
            } catch (NumberFormatException ignored) {
            }
        }
        return 0;
    }
}
