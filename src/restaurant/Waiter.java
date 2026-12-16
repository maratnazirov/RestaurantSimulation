package restaurant;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

// Поток-производитель (Producer): официант принимает и добавляет заказы в очередь
public class Waiter implements Runnable {
    private final String name;
    private final BlockingQueue<Order> orderQueue;
    private final List<Dish> menu;
    private final AtomicBoolean restaurantOpen;
    private final AtomicInteger orderIdGenerator;
    private final Statistics statistics;
    private final Random random = new Random();

    public Waiter(String name,
                  BlockingQueue<Order> orderQueue,
                  List<Dish> menu,
                  AtomicBoolean restaurantOpen,
                  AtomicInteger orderIdGenerator,
                  Statistics statistics) {
        this.name = name;
        this.orderQueue = orderQueue;
        this.menu = menu;
        this.restaurantOpen = restaurantOpen;
        this.orderIdGenerator = orderIdGenerator;
        this.statistics = statistics;
    }

    @Override
    public void run() {
        Logger.log("[" + name + "] вышел на смену.");
        try {
            while (restaurantOpen.get()) {
                // Случайная пауза между приемом заказов (от 600 до 1600 мс)
                int delay = 600 + random.nextInt(1000);
                Thread.sleep(delay);

                // Проверяем, не закрылся ли ресторан за время ожидания клиента
                if (!restaurantOpen.get()) {
                    break;
                }

                // Формируем заказ из 1-3 случайных блюд из меню
                int dishCount = 1 + random.nextInt(3);
                List<Dish> selectedDishes = new ArrayList<>();
                for (int i = 0; i < dishCount; i++) {
                    Dish randomDish = menu.get(random.nextInt(menu.size()));
                    selectedDishes.add(randomDish);
                }

                int orderId = orderIdGenerator.incrementAndGet();
                Order order = new Order(orderId, name, selectedDishes);

                Logger.log("[" + name + "] принял Заказ #" + orderId
                        + " (" + order.getDishesSummary() + "). Передает на кухню (в очереди: "
                        + orderQueue.size() + ")...");

                // put() автоматически блокирует поток, если очередь заполнена до предела
                orderQueue.put(order);
                statistics.recordOrderCreated();

                Logger.log("[" + name + "] добавил Заказ #" + orderId + " в очередь кухни.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        Logger.log("[" + name + "] прекратил прием новых заказов (ресторан закрыт).");
    }
}
