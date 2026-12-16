package restaurant;

// Класс блюда в меню ресторана
public class Dish {
    private final String name;
    private final int cookTimeMs;
    private final EquipmentType equipment;

    public Dish(String name, int cookTimeMs, EquipmentType equipment) {
        this.name = name;
        this.cookTimeMs = cookTimeMs;
        this.equipment = equipment;
    }

    public String getName() {
        return name;
    }

    public int getCookTimeMs() {
        return cookTimeMs;
    }

    public EquipmentType getEquipment() {
        return equipment;
    }

    @Override
    public String toString() {
        return name + " (" + cookTimeMs + " мс, " + equipment.getTitle() + ")";
    }
}
