package restaurant;

import java.util.List;

// Заказ, который создает официант и готовит повар
public class Order {
    private final int id;
    private final String waiterName;
    private final List<Dish> dishes;

    private final long createdTime;
    private long startCookingTime;
    private long finishTime;

    public Order(int id, String waiterName, List<Dish> dishes) {
        this.id = id;
        this.waiterName = waiterName;
        this.dishes = dishes;
        this.createdTime = System.currentTimeMillis();
    }

    public int getId() {
        return id;
    }

    public String getWaiterName() {
        return waiterName;
    }

    public List<Dish> getDishes() {
        return dishes;
    }

    // Суммарное время готовки всех блюд заказа (без учета ожидания оборудования)
    public int getEstimatedCookTimeMs() {
        int sum = 0;
        for (Dish dish : dishes) {
            sum += dish.getCookTimeMs();
        }
        return sum;
    }

    public void markStartCooking() {
        this.startCookingTime = System.currentTimeMillis();
    }

    public void markFinished() {
        this.finishTime = System.currentTimeMillis();
    }

    // Время ожидания заказа в очереди (до начала готовки)
    public long getQueueWaitTimeMs() {
        return startCookingTime - createdTime;
    }

    // Полное время ожидания клиента (от создания заказа до его выдачи)
    public long getTotalWaitTimeMs() {
        return finishTime - createdTime;
    }

    public String getDishesSummary() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < dishes.size(); i++) {
            sb.append(dishes.get(i).getName());
            if (i < dishes.size() - 1) {
                sb.append(", ");
            }
        }
        return sb.toString();
    }
}
