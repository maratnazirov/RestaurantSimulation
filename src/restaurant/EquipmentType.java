package restaurant;

// Виды кухонного оборудования, доступ к которому ограничен через Semaphore
public enum EquipmentType {
    STOVE("Плита"),
    OVEN("Духовка"),
    GRILL("Гриль"),
    FRYER("Фритюрница"),
    COLD_STATION("Холодный цех"),
    COFFEE_MACHINE("Кофемашина"),
    BLENDER("Блендер");

    private final String title;

    EquipmentType(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
