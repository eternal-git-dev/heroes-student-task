package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int TYPE_LIMIT = 11;
    private static final int HEIGHT = 21;
    private static final int CAPACITY = 3 * HEIGHT;
    private static final int FRONT_SIZE = 14;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        Army army = new Army();
        if (unitList == null || maxPoints <= 0) {
            return army;
        }

        List<Unit> candidates = new ArrayList<>();
        for (Unit unit : unitList) {
            if (unit != null && unit.getCost() > 0 && unit.getCost() <= maxPoints) {
                candidates.add(unit);
            }
        }
        candidates.sort(GeneratePresetImpl::compareEfficiency);

        Map<String, Integer> counts = new HashMap<>();
        int remaining = maxPoints;
        for (Unit template : candidates) {
            int free = CAPACITY - army.getUnits().size();
            if (free == 0) {
                break;
            }
            String type = template.getUnitType();
            int used = counts.getOrDefault(type, 0);
            int amount = Math.min(free, Math.min(TYPE_LIMIT - used, remaining / template.getCost()));
            for (int i = 1; i <= amount; i++) {
                army.getUnits().add(copy(template, used + i));
            }
            counts.put(type, used + amount);
            remaining -= amount * template.getCost();
        }
        army.setPoints(maxPoints - remaining);
        deploy(army.getUnits());
        return army;
    }

    private static int compareEfficiency(Unit a, Unit b) {
        // Сравниваем дроби без округления и без переполнения int.
        int attack = Long.compare((long) b.getBaseAttack() * a.getCost(),
                                  (long) a.getBaseAttack() * b.getCost());
        if (attack != 0) {
            return attack;
        }
        int health = Long.compare((long) b.getHealth() * a.getCost(),
                                  (long) a.getHealth() * b.getCost());
        return health != 0 ? health : Integer.compare(a.getCost(), b.getCost());
    }

    private static Unit copy(Unit template, int number) {
        return new Unit(template.getUnitType() + " " + number, template.getUnitType(),
                template.getHealth(), template.getBaseAttack(), template.getCost(),
                template.getAttackType(), copyBonuses(template.getAttackBonuses()),
                copyBonuses(template.getDefenceBonuses()), 0, 0);
    }

    private static Map<String, Double> copyBonuses(Map<String, Double> source) {
        return source == null ? new HashMap<>() : new HashMap<>(source);
    }

    private static void deploy(List<Unit> units) {
        // Ближний бой занимает позиции с начала списка клеток, лучники с конца.
        int front = 0;
        int rear = CAPACITY - 1;
        for (Unit unit : units) {
            boolean ranged = "Archer".equalsIgnoreCase(unit.getUnitType())
                    || "Range combat".equalsIgnoreCase(unit.getAttackType())
                    || "Ranged combat".equalsIgnoreCase(unit.getAttackType());
            int slot = ranged ? rear-- : front++;
            if (slot < FRONT_SIZE) {
                // На x=2 оставляем проходы y=1,4,...,19 для второго ряда.
                unit.setxCoordinate(2);
                unit.setyCoordinate(3 * (slot / 2) + 2 * (slot % 2));
            } else if (slot < FRONT_SIZE + HEIGHT) {
                unit.setxCoordinate(1);
                unit.setyCoordinate(slot - FRONT_SIZE);
            } else if (slot < 2 * HEIGHT) {
                unit.setxCoordinate(2);
                unit.setyCoordinate(1 + 3 * (slot - FRONT_SIZE - HEIGHT));
            } else {
                unit.setxCoordinate(0);
                int index = CAPACITY - 1 - slot;
                unit.setyCoordinate((2 * index) % HEIGHT);
            }
        }
    }
}
