package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.List;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {
    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;

    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        List<Unit> targets = new ArrayList<>();
        if (unitsByRow == null) {
            return targets;
        }

        // Для каждого y биты 0..26 обозначают занятые позиции x.
        int[] occupied = new int[HEIGHT];
        for (List<Unit> row : unitsByRow) {
            if (row == null) {
                continue;
            }
            for (Unit unit : row) {
                if (unit != null && unit.isAlive()) {
                    occupied[unit.getyCoordinate()] |= 1 << unit.getxCoordinate();
                    targets.add(unit);
                }
            }
        }

        int direction = isLeftArmyTarget ? 1 : -1;
        targets.removeIf(unit -> {
            int neighbor = unit.getxCoordinate() + direction;
            return neighbor >= 0 && neighbor < WIDTH
                    && (occupied[unit.getyCoordinate()] & (1 << neighbor)) != 0;
        });
        return targets;
    }
}
