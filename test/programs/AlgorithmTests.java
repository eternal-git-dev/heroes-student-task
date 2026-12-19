package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.Program;

import java.util.*;

public final class AlgorithmTests {
    private static final GeneratePresetImpl GENERATOR = new GeneratePresetImpl();
    private static final SuitableForAttackUnitsFinderImpl FINDER = new SuitableForAttackUnitsFinderImpl();
    private static final UnitTargetPathFinderImpl PATHS = new UnitTargetPathFinderImpl();
    private static int checks;

    public static void main(String[] args) throws Exception {
        presets();
        targets();
        routes();
        battles();
        stress();
        System.out.println("OK: " + checks + " checks");
    }

    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) {
            throw new AssertionError(message);
        }
    }

    private static Unit unit(String name, int hp, int attack, int cost, int x, int y) {
        return new Unit(name, name, hp, attack, cost, "Close combat",
                new HashMap<>(), new HashMap<>(), x, y);
    }

    private static Unit at(int x, int y) {
        return unit("Unit", 10, 2, 20, x, y);
    }

    private static void presets() {
        Unit knight = unit("Knight", 30, 5, 50, 0, 0);
        knight.getAttackBonuses().put("Pikeman", 0.25);
        List<Unit> types = List.of(unit("Swordsman", 20, 4, 40, 0, 0),
                unit("Archer", 10, 2, 20, 0, 0), knight, unit("Pikeman", 15, 3, 30, 0, 0));
        check(GENERATOR.generate(List.of(), 100).getUnits().isEmpty(), "empty input");
        check(GENERATOR.generate(List.of(knight, knight), 2000).getUnits().size() == 11, "duplicate");
        for (int budget = -1; budget <= 1600; budget++) {
            Army army = GENERATOR.generate(types, budget);
            Set<String> names = new HashSet<>();
            Set<Integer> cells = new HashSet<>();
            Map<String, Integer> counts = new HashMap<>();
            int cost = 0;
            for (Unit u : army.getUnits()) {
                cost += u.getCost();
                check(u.isAlive() && names.add(u.getName()), "duplicate name");
                check(counts.merge(u.getUnitType(), 1, Integer::sum) <= 11, "type limit");
                int x = u.getxCoordinate();
                int y = u.getyCoordinate();
                check(x >= 0 && x < 3 && y >= 0 && y < 21 && cells.add(x * 21 + y), "deployment");
            }
            check(cost == army.getPoints() && cost <= Math.max(budget, 0), "budget " + budget);
        }
        Army army = GENERATOR.generate(types, 1500);
        check(army.getPoints() == 1500 && army.getUnits().size() == 43, "game preset");
        Unit first = army.getUnits().get(0);
        check(first != knight && first.getUnitType().equals("Knight"), "health tie-break");
        check(first.getAttackBonuses().equals(knight.getAttackBonuses()), "bonus values");
        first.getAttackBonuses().clear();
        check(!knight.getAttackBonuses().isEmpty(), "independent bonuses");
        Unit high = unit("High", 1, 21, 100, 0, 0);
        Unit low = unit("Low", 300, 10, 50, 0, 0);
        check(GENERATOR.generate(List.of(low, high), 100).getUnits().get(0).getUnitType()
                .equals("High"), "attack precedes health");
        List<Unit> many = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            many.add(unit("T" + i, 1, 1, 1, 0, 0));
        }
        var full = GENERATOR.generate(many, 1000).getUnits();
        check(full.size() == 63 && full.stream().map(u -> u.getxCoordinate() * 21
                + u.getyCoordinate()).distinct().count() == 63, "full zone");
    }

    private static void targets() {
        for (boolean left : List.of(false, true)) {
            int x = left ? 0 : 26;
            int dx = left ? 1 : -1;
            Unit back = at(x, 5);
            Unit center = at(x + dx, 5);
            Unit front = at(x + 2 * dx, 5);
            Unit other = at(x, 6);
            List<List<Unit>> rows = List.of(List.of(front), List.of(back, other), List.of(center));
            check(FINDER.getSuitableUnits(rows, left).equals(List.of(front, other)), "front");
            center.setAlive(false);
            check(FINDER.getSuitableUnits(rows, left).equals(List.of(front, back, other)), "gap");
            front.setAlive(false);
            back.setAlive(false);
            other.setAlive(false);
            check(FINDER.getSuitableUnits(rows, left).isEmpty(), "dead");
        }
        check(FINDER.getSuitableUnits(List.of(List.of(), List.of()), false).isEmpty(), "empty rows");
    }

    private static void routes() {
        Unit a = at(0, 0);
        Unit b = at(26, 20);
        check(PATHS.getTargetPath(a, a, List.of()).size() == 1, "same cell");
        check(PATHS.getTargetPath(a, b, List.of(a, b)).size() == 27, "diagonal");
        check(PATHS.getTargetPath(at(-1, 0), b, List.of()).isEmpty(), "outside");
        List<Unit> wall = new ArrayList<>();
        for (int y = 0; y < 21; y++) {
            wall.add(at(1, y));
        }
        check(PATHS.getTargetPath(a, b, wall).isEmpty(), "wall");
        wall.get(20).setAlive(false);
        check(PATHS.getTargetPath(a, b, wall).size() == 46, "only gate");
        Random rng = new Random(710843);
        for (int sample = 0; sample < 1000; sample++) {
            int start = rng.nextInt(567);
            int end = rng.nextInt(567);
            Unit from = at(start % 27, start / 27);
            Unit to = at(end % 27, end / 27);
            boolean[] blocked = new boolean[567];
            List<Unit> units = new ArrayList<>(List.of(from, to));
            for (int i = 0; i < 567; i++) {
                if (i != start && i != end && rng.nextInt(100) < sample % 85) {
                    units.add(at(i % 27, i / 27));
                    blocked[i] = true;
                }
            }
            List<Edge> path = PATHS.getTargetPath(from, to, units);
            int distance = dijkstra(start, end, blocked);
            check(path.size() == distance + 1, "distance for sample " + sample);
            if (path.isEmpty()) {
                continue;
            }
            int prev = start;
            for (int j = 0; j < path.size(); j++) {
                int x = path.get(j).getX();
                int y = path.get(j).getY();
                int step = Math.max(Math.abs(prev % 27 - x), Math.abs(prev / 27 - y));
                check(x >= 0 && x < 27 && y >= 0 && y < 21 && !blocked[y * 27 + x]
                        && step == (j == 0 ? 0 : 1), "step " + sample);
                prev = y * 27 + x;
            }
            check(prev == end, "endpoint");
        }
        System.out.println("Paths: 1000 maps matched Dijkstra");
    }

    private record Node(int cell, int distance) {}

    private static int dijkstra(int start, int end, boolean[] blocked) {
        PriorityQueue<Node> queue = new PriorityQueue<>(Comparator.comparingInt(Node::distance));
        int[] dist = new int[567];
        Arrays.fill(dist, Integer.MAX_VALUE);
        dist[start] = 0;
        queue.add(new Node(start, 0));
        while (!queue.isEmpty()) {
            Node n = queue.remove();
            if (n.cell == end) {
                return n.distance;
            }
            for (int offset : new int[]{-28, -27, -26, -1, 1, 26, 27, 28}) {
                int v = n.cell + offset;
                if (v >= 0 && v < 567 && !blocked[v] && Math.abs(v % 27 - n.cell % 27) <= 1
                        && n.distance + 1 < dist[v]) {
                    dist[v] = n.distance + 1;
                    queue.add(new Node(v, dist[v]));
                }
            }
        }
        return -1;
    }

    private interface Attack {
        Unit run() throws InterruptedException;
    }

    private static void behavior(Unit actor, Attack action) {
        actor.setProgram(new Program(actor, null, null, null) {
            @Override
            public Unit attack() throws InterruptedException {
                return action.run();
            }
        });
    }

    private static Unit hit(Unit target, int damage) {
        target.setHealth(target.getHealth() - damage);
        target.setAlive(target.getHealth() > 0);
        return target;
    }

    private static void battles() throws Exception {
        List<String> log = new ArrayList<>();
        SimulateBattleImpl sim = new SimulateBattleImpl();
        var field = SimulateBattleImpl.class.getDeclaredField("printBattleLog");
        field.setAccessible(true);
        field.set(sim, (com.battle.heroes.army.programs.PrintBattleLog)
                (a, t) -> log.add(a.getName() + (t == null ? "-" : t.getName())));
        Unit a = unit("A", 3, 5, 1, 0, 0);
        Unit b = unit("B", 3, 4, 1, 0, 1);
        Unit c = unit("C", 3, 2, 1, 0, 2);
        Unit x = unit("X", 1, 8, 1, 26, 0);
        Unit y = unit("Y", 3, 7, 1, 26, 1);
        behavior(a, () -> hit(x, 1));
        behavior(b, () -> { throw new AssertionError("dead turn"); });
        behavior(c, () -> hit(y, 3));
        behavior(x, () -> { throw new AssertionError("dead turn"); });
        behavior(y, () -> hit(b, 3));
        var player = new Army(List.of(c, b, a));
        var cpu = new Army(List.of(x, y));
        sim.simulate(player, new Army());
        check(log.isEmpty(), "empty army");
        sim.simulate(player, cpu);
        check(log.equals(List.of("AX", "YB", "CY")), "alternation / killed before turn");
        check(player.getUnits().equals(List.of(c, b, a)), "preserve roster");
        log.clear();
        x.setAlive(true);
        x.setHealth(4);
        behavior(a, () -> { c.setBaseAttack(10); return hit(x, 1); });
        behavior(c, () -> hit(x, 1));
        behavior(x, () -> null);
        sim.simulate(player, cpu);
        check(log.equals(List.of("AX", "X-", "CX", "CX", "X-", "AX")), "resort and extra turns");
        log.clear();
        x.setAlive(true);
        x.setHealth(2);
        behavior(a, () -> null);
        behavior(c, () -> c);
        sim.simulate(player, cpu);
        check(log.equals(List.of("CC", "X-", "A-")), "stalemate");
        log.clear();
        behavior(c, () -> { c.setAlive(false); return hit(x, 2); });
        sim.simulate(player, cpu);
        check(!c.isAlive() && !x.isAlive() && log.equals(List.of("CX")), "simultaneous deaths");
        log.clear();
        x.setAlive(true);
        x.setHealth(1);
        behavior(a, () -> { throw new InterruptedException("test"); });
        try {
            sim.simulate(player, cpu);
            throw new AssertionError("interruption swallowed");
        } catch (InterruptedException expected) {
            check(log.isEmpty(), "unfinished attack");
        }
    }

    private static void stress() throws Exception {
        int count = 50_000;
        Unit boss = unit("Boss", count, 10, 1, 0, 0);
        behavior(boss, () -> null);
        List<Unit> troops = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Unit u = unit("P" + i, 1, i % 17, 1, 0, 0);
            behavior(u, () -> hit(boss, 1));
            troops.add(u);
        }
        long begin = System.nanoTime();
        new SimulateBattleImpl().simulate(new Army(troops), new Army(List.of(boss)));
        check(!boss.isAlive() && boss.getHealth() == 0, "stress result");
        System.out.printf(Locale.ROOT, "Battle: %d vs 1, %.1f ms%n", count, (System.nanoTime() - begin) / 1e6);
    }
}
