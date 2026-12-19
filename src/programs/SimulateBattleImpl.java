package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SimulateBattleImpl implements SimulateBattle {
    // GameScreen устанавливает поле по имени через reflection.
    private PrintBattleLog printBattleLog = (attacker, target) -> {};

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        Side player = new Side(playerArmy);
        Side computer = new Side(computerArmy);
        while (player.alive > 0 && computer.alive > 0) {
            player.prepare();
            computer.prepare();
            long before = player.health() + computer.health();
            while (player.alive > 0 && computer.alive > 0) {
                boolean acted = takeTurn(player, computer);
                if (player.alive == 0 || computer.alive == 0) {
                    return;
                }
                boolean replied = takeTurn(computer, player);
                if (!acted && !replied) {
                    break;
                }
            }
            // В библиотеке нет лечения. Без потерь здоровья тупиковый бой повторялся бы.
            if (player.health() + computer.health() == before) {
                return;
            }
        }
    }

    private boolean takeTurn(Side own, Side enemy) throws InterruptedException {
        Unit attacker = own.next();
        if (attacker == null) {
            return false;
        }
        Unit target = attacker.getProgram().attack();
        printBattleLog.printBattleLog(attacker, target);
        if (!attacker.isAlive()) {
            own.alive--;
        }
        // Некоторые программы возвращают самого бойца, если путь закрыт.
        if (target != null && target != attacker && !target.isAlive() && target.getProgram() != null) {
            enemy.alive--;
        }
        return true;
    }

    private static final class Side {
        private final List<Unit> order = new ArrayList<>();
        private int alive;
        private int cursor;

        Side(Army army) {
            if (army != null && army.getUnits() != null) {
                for (Unit unit : army.getUnits()) {
                    if (unit != null && unit.isAlive() && unit.getProgram() != null) {
                        order.add(unit);
                    }
                }
            }
            alive = order.size();
        }

        void prepare() {
            order.removeIf(unit -> !unit.isAlive());
            order.sort(Comparator.comparingInt(Unit::getBaseAttack).reversed());
            cursor = 0;
        }

        long health() {
            long sum = 0;
            for (Unit unit : order) {
                if (unit.isAlive()) {
                    sum += unit.getHealth();
                }
            }
            return sum;
        }

        Unit next() {
            // За раунд курсор проходит список только один раз, включая погибших.
            while (cursor < order.size()) {
                Unit candidate = order.get(cursor++);
                if (candidate.isAlive()) {
                    return candidate;
                }
            }
            return null;
        }
    }
}
