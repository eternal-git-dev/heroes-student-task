import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.*;
import com.battle.heroes.army.programs.computer.*;
import com.battle.heroes.army.programs.user.*;
import com.battle.heroes.loader.ClassLoader;
import com.battle.heroes.util.GameSpeedUtil;

import java.util.HashMap;
import java.util.List;

// Запускается из каталога игры. В classpath присутствует только основной JAR игры.
public class GameCheck {
    private static Unit type(String name, int hp, int attack, int cost) {
        return new Unit(name, name, hp, attack, cost, name.equals("Archer") ? "Ranged combat"
                : "Close combat", new HashMap<>(), new HashMap<>(), 0, 0);
    }

    private static void bind(Army own, Army other, boolean player,
                             SuitableForAttackUnitsFinder finder, UnitTargetPathFinder paths) {
        GameSpeedUtil speed = new GameSpeedUtil(0);
        for (Unit u : own.getUnits()) {
            if (player) {
                u.setxCoordinate(26 - u.getxCoordinate());
            }
            Program program = switch (u.getUnitType()) {
                case "Knight" -> player ? new UserKnightProgram(u, own, other, speed, finder, paths)
                        : new ComputerKnightProgram(u, own, other, speed, finder, paths);
                case "Pikeman" -> player ? new UserPikemanProgram(u, own, other, speed, finder, paths)
                        : new ComputerPikemanProgram(u, own, other, speed, finder, paths);
                case "Swordsman" -> player ? new UserSwordsmanProgram(u, own, other, speed, finder, paths)
                        : new ComputerSwordsmanProgram(u, own, other, speed, finder, paths);
                case "Archer" -> player ? new UserArcherProgram(u, own, other, speed)
                        : new ComputerArcherProgram(u, own, other, speed);
                default -> throw new AssertionError(u.getUnitType());
            };
            u.setProgram(program);
        }
    }

    public static void main(String[] args) throws Exception {
        GeneratePreset generator = ClassLoader.getGeneratePreset();
        SimulateBattle simulator = ClassLoader.getSimulateBattle();
        var finder = ClassLoader.getSuitableForAttackUnitsFinder();
        var paths = ClassLoader.getUnitTargetPathFinder();
        for (Object impl : List.of(generator, simulator, finder, paths)) {
            if (!impl.getClass().getPackageName().equals("programs")) {
                throw new AssertionError("Unexpected plugin: " + impl.getClass());
            }
        }
        var logger = simulator.getClass().getDeclaredField("printBattleLog");
        logger.setAccessible(true);
        int[] turns = {0};
        logger.set(simulator, (PrintBattleLog) (actor, target) -> turns[0]++);
        List<Unit> types = List.of(type("Knight", 30, 5, 50), type("Swordsman", 20, 4, 40),
                type("Pikeman", 15, 3, 30), type("Archer", 10, 2, 20));
        int wins = 0;
        int runs = 20;
        for (int i = 0; i < runs; i++) {
            Army computer = generator.generate(types, 1500);
            Army player = generator.generate(types, 1500);
            bind(computer, player, false, finder, paths);
            bind(player, computer, true, finder, paths);
            int before = turns[0];
            simulator.simulate(player, computer);
            boolean computerAlive = computer.getUnits().stream().anyMatch(Unit::isAlive);
            boolean playerAlive = player.getUnits().stream().anyMatch(Unit::isAlive);
            if (computerAlive == playerAlive || turns[0] == before) {
                throw new AssertionError("Unfinished battle " + i);
            }
            if (computerAlive) {
                wins++;
            }
        }
        System.out.printf("OK: %d battles, %d logged turns, %d computer wins%n", runs, turns[0], wins);
    }
}
