package restaurant;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== СИМУЛЯЦИЯ РАБОТЫ РЕСТОРАНА (Producer-Consumer) ===");
        int waitersCount = readPositiveInt(scanner, "Введите количество официантов (например, 3): ");
        int chefsCount = readPositiveInt(scanner, "Введите количество поваров (например, 3): ");
        int queueCapacity = readPositiveInt(scanner, "Введите вместимость очереди заказов (например, 5): ");
        int workSeconds = readPositiveInt(scanner, "Введите время работы ресторана в секундах (например, 10): ");

        // Меню ресторана (14 блюд): у каждого блюда свое время приготовления и нужное оборудование
        List<Dish> menu = Arrays.asList(
                new Dish("Борщ", 750, EquipmentType.STOVE),
                new Dish("Паста Карбонара", 850, EquipmentType.STOVE),
                new Dish("Пицца Маргарита", 1100, EquipmentType.OVEN),
                new Dish("Запеченный лосось", 1000, EquipmentType.OVEN),
                new Dish("Стейк Рибай", 950, EquipmentType.GRILL),
                new Dish("Бургер с говядиной", 700, EquipmentType.GRILL),
                new Dish("Картофель фри", 450, EquipmentType.FRYER),
                new Dish("Куриные крылышки", 650, EquipmentType.FRYER),
                new Dish("Салат Цезарь", 500, EquipmentType.COLD_STATION),
                new Dish("Греческий салат", 400, EquipmentType.COLD_STATION),
                new Dish("Капучино", 350, EquipmentType.COFFEE_MACHINE),
                new Dish("Эспрессо", 250, EquipmentType.COFFEE_MACHINE),
                new Dish("Ягодный смузи", 350, EquipmentType.BLENDER),
                new Dish("Молочный коктейль", 400, EquipmentType.BLENDER)
        );

        // Общая очередь ограниченной вместимости
        BlockingQueue<Order> orderQueue = new ArrayBlockingQueue<>(queueCapacity);
        KitchenEquipment equipment = new KitchenEquipment();
        Statistics statistics = new Statistics();

        AtomicBoolean restaurantOpen = new AtomicBoolean(true);
        AtomicBoolean waitersFinished = new AtomicBoolean(false);
        AtomicInteger orderIdGenerator = new AtomicInteger(0);

        List<Thread> waiterThreads = new ArrayList<>();
        List<Thread> chefThreads = new ArrayList<>();

        System.out.println();
        equipment.printEquipmentInfo();
        System.out.println("Блюд в меню: " + menu.size());
        System.out.println();

        // Сбрасываем таймер логов в момент открытия ресторана
        Logger.reset();
        long simStart = System.currentTimeMillis();
        Logger.log(">>> РЕСТОРАН ОТКРЫТ! Время приема заказов: " + workSeconds + " сек. <<<");

        // Запускаем потоки поваров
        for (int i = 1; i <= chefsCount; i++) {
            Chef chef = new Chef("Повар-" + i, orderQueue, equipment, waitersFinished, statistics);
            Thread t = new Thread(chef, "Chef-" + i);
            chefThreads.add(t);
            t.start();
        }

        // Запускаем потоки официантов
        for (int i = 1; i <= waitersCount; i++) {
            Waiter waiter = new Waiter("Официант-" + i, orderQueue, menu, restaurantOpen, orderIdGenerator, statistics);
            Thread t = new Thread(waiter, "Waiter-" + i);
            waiterThreads.add(t);
            t.start();
        }

        // Ждем заданное время работы ресторана
        try {
            Thread.sleep(workSeconds * 1000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Закрываем ресторан для новых заказов
        Logger.log(">>> РЕСТОРАН ЗАКРЫВАЕТСЯ! Новые заказы не принимаются, кухня доделывает оставшиеся... <<<");
        restaurantOpen.set(false);

        // Ждем, пока все официанты завершат работу (передадут уже принятые заказы)
        for (Thread t : waiterThreads) {
            try {
                t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        // Сообщаем поварам, что новых заказов больше не будет
        waitersFinished.set(true);

        // Ждем, пока повара приготовят все оставшиеся заказы из очереди
        for (Thread t : chefThreads) {
            try {
                t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        long simEnd = System.currentTimeMillis();
        Logger.log(">>> ВСЕ ЗАКАЗЫ ВЫПОЛНЕНЫ. РЕСТОРАН ПОЛНОСТЬЮ ЗАКРЫТ. <<<");

        // Выводим итоговую статистику
        statistics.printReport(simEnd - simStart, equipment);
        scanner.close();
    }

    private static int readPositiveInt(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                int value = Integer.parseInt(line);
                if (value > 0) {
                    return value;
                }
                System.out.println("Ошибка: введите число больше 0.");
            } catch (NumberFormatException e) {
                System.out.println("Ошибка: введите целое число.");
            }
        }
    }
}
