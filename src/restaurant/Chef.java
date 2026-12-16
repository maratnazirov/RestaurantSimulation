package restaurant;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

// Поток-потребитель (Consumer): повар берет заказы из очереди и готовит их
public class Chef implements Runnable {
    private final String name;
    private final BlockingQueue<Order> orderQueue;
    private final KitchenEquipment equipment;
    private final AtomicBoolean waitersFinished;
    private final Statistics statistics;

    public Chef(String name,
                BlockingQueue<Order> orderQueue,
                KitchenEquipment equipment,
                AtomicBoolean waitersFinished,
                Statistics statistics) {
        this.name = name;
        this.orderQueue = orderQueue;
        this.equipment = equipment;
        this.waitersFinished = waitersFinished;
        this.statistics = statistics;
    }

    @Override
    public void run() {
        long shiftStart = System.currentTimeMillis();
        statistics.registerChef(name);
        Logger.log("[" + name + "] приступил к работе на кухне.");

        try {
            // Повар работает, пока официанты не закончили ИЛИ пока в очереди есть заказы
            while (!waitersFinished.get() || !orderQueue.isEmpty()) {
                // Ждем заказ максимум 300 мс, чтобы регулярно проверять условие закрытия
                Order order = orderQueue.poll(300, TimeUnit.MILLISECONDS);
                if (order == null) {
                    continue;
                }

                order.markStartCooking();
                long orderWorkStart = System.currentTimeMillis();
                long pureCookTime = 0;

                Logger.log("[" + name + "] взял Заказ #" + order.getId()
                        + " от " + order.getWaiterName()
                        + " (" + order.getDishesSummary()
                        + "; расчетное время готовки: " + order.getEstimatedCookTimeMs() + " мс)");

                // Готовим каждое блюдо из состава заказа по очереди
                for (Dish dish : order.getDishes()) {
                    EquipmentType eq = dish.getEquipment();
                    Logger.log("[" + name + "] запрашивает [" + eq.getTitle()
                            + "] для блюда '" + dish.getName() + "' (Заказ #" + order.getId() + ")");

                    // Замеряем время ожидания освобождения семафора оборудования
                    long waitStart = System.currentTimeMillis();
                    equipment.acquire(eq);
                    long waitTimeMs = System.currentTimeMillis() - waitStart;
                    long cookDuration = 0;

                    try {
                        if (waitTimeMs >= 10) {
                            Logger.log("[" + name + "] получил [" + eq.getTitle()
                                    + "] после ожидания " + waitTimeMs + " мс и готовит '"
                                    + dish.getName() + "' (" + dish.getCookTimeMs() + " мс)...");
                        } else {
                            Logger.log("[" + name + "] готовит '" + dish.getName()
                                    + "' на [" + eq.getTitle() + "] (" + dish.getCookTimeMs() + " мс)...");
                        }
                        long cookStart = System.currentTimeMillis();
                        Thread.sleep(dish.getCookTimeMs());
                        cookDuration = System.currentTimeMillis() - cookStart;
                        pureCookTime += cookDuration;
                    } finally {
                        // Гарантированно освобождаем оборудование
                        equipment.release(eq);
                        statistics.recordEquipmentUsage(eq, waitTimeMs, cookDuration);
                    }
                }

                order.markFinished();
                long orderWorkEnd = System.currentTimeMillis();
                long activeTime = orderWorkEnd - orderWorkStart;

                statistics.recordOrderCompleted(name, order, activeTime, pureCookTime);
                Logger.log("[" + name + "] ЗАВЕРШИЛ Заказ #" + order.getId()
                        + " (ожидание в очереди: " + order.getQueueWaitTimeMs() + " мс)");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        long shiftEnd = System.currentTimeMillis();
        statistics.recordChefShiftTime(name, shiftEnd - shiftStart);
        Logger.log("[" + name + "] закончил смену и ушел домой.");
    }
}
