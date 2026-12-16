package restaurant;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.Semaphore;

// Управление кухонным оборудованием с помощью Semaphore
public class KitchenEquipment {
    private final Map<EquipmentType, Semaphore> equipmentMap = new EnumMap<>(EquipmentType.class);
    private final Map<EquipmentType, Integer> capacityMap = new EnumMap<>(EquipmentType.class);

    public KitchenEquipment() {
        // Задаем количество единиц каждого вида оборудования на кухне
        registerEquipment(EquipmentType.STOVE, 2);
        registerEquipment(EquipmentType.OVEN, 1);
        registerEquipment(EquipmentType.GRILL, 2);
        registerEquipment(EquipmentType.FRYER, 1);
        registerEquipment(EquipmentType.COLD_STATION, 2);
        registerEquipment(EquipmentType.COFFEE_MACHINE, 1);
        registerEquipment(EquipmentType.BLENDER, 1);
    }

    private void registerEquipment(EquipmentType type, int count) {
        // true в конструкторе Semaphore включает честную очередь (FIFO)
        equipmentMap.put(type, new Semaphore(count, true));
        capacityMap.put(type, count);
    }

    // Занять единицу оборудования (если все заняты, поток ожидает)
    public void acquire(EquipmentType type) throws InterruptedException {
        equipmentMap.get(type).acquire();
    }

    // Освободить оборудование после приготовления блюда
    public void release(EquipmentType type) {
        equipmentMap.get(type).release();
    }

    // Получить количество единиц оборудования данного типа
    public int getCapacity(EquipmentType type) {
        return capacityMap.getOrDefault(type, 0);
    }

    // Вывод конфигурации кухни перед началом смены
    public void printEquipmentInfo() {
        System.out.println("Оборудование на кухне (лимиты Semaphore):");
        for (Map.Entry<EquipmentType, Integer> entry : capacityMap.entrySet()) {
            System.out.println("  - " + entry.getKey().getTitle() + ": " + entry.getValue() + " шт.");
        }
    }
}
