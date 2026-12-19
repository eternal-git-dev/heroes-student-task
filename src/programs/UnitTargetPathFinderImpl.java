package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private static final int CELLS = WIDTH * HEIGHT;

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        if (attackUnit == null || targetUnit == null
                || !inside(attackUnit) || !inside(targetUnit)) {
            return List.of();
        }
        int x = attackUnit.getxCoordinate();
        int y = attackUnit.getyCoordinate();
        int tx = targetUnit.getxCoordinate();
        int ty = targetUnit.getyCoordinate();
        if (x == tx && y == ty) {
            return List.of(new Edge(x, y));
        }

        int[] blocked = new int[HEIGHT];
        if (existingUnitList != null) {
            for (Unit unit : existingUnitList) {
                if (unit != null && unit.isAlive() && inside(unit)) {
                    blocked[unit.getyCoordinate()] |= 1 << unit.getxCoordinate();
                }
            }
        }
        blocked[ty] &= ~(1 << tx);
        blocked[y] &= ~(1 << x);

        // Прямой маршрут достигает нижней границы по расстоянию Чебышёва.
        if (clear(x, y, tx, ty, blocked)) {
            List<Edge> path = new ArrayList<>();
            path.add(new Edge(x, y));
            while (x != tx || y != ty) {
                x += Integer.compare(tx, x);
                y += Integer.compare(ty, y);
                path.add(new Edge(x, y));
            }
            return path;
        }
        return bfs(y * WIDTH + x, ty * WIDTH + tx, blocked);
    }

    private static boolean inside(Unit unit) {
        return unit.getxCoordinate() >= 0 && unit.getxCoordinate() < WIDTH
                && unit.getyCoordinate() >= 0 && unit.getyCoordinate() < HEIGHT;
    }

    private static boolean clear(int x, int y, int tx, int ty, int[] blocked) {
        while (x != tx || y != ty) {
            x += Integer.compare(tx, x);
            y += Integer.compare(ty, y);
            if ((blocked[y] & (1 << x)) != 0) {
                return false;
            }
        }
        return true;
    }

    private static List<Edge> bfs(int start, int goal, int[] occupied) {
        int[] parent = new int[CELLS];
        int[] queue = new int[CELLS];
        int head = 0;
        int tail = 0;
        queue[tail++] = start;
        // Посещённые клетки тоже закрываем при добавлении в очередь.
        occupied[start / WIDTH] |= 1 << (start % WIDTH);
        while (head < tail) {
            int current = queue[head++];
            int x = current % WIDTH;
            int y = current / WIDTH;
            for (int ny = Math.max(y - 1, 0); ny <= Math.min(y + 1, HEIGHT - 1); ny++) {
                for (int nx = Math.max(x - 1, 0); nx <= Math.min(x + 1, WIDTH - 1); nx++) {
                    int bit = 1 << nx;
                    if ((occupied[ny] & bit) != 0) {
                        continue;
                    }
                    int next = ny * WIDTH + nx;
                    parent[next] = current;
                    if (next == goal) {
                        return restore(start, goal, parent);
                    }
                    occupied[ny] |= bit;
                    queue[tail++] = next;
                }
            }
        }
        return List.of();
    }

    private static List<Edge> restore(int start, int goal, int[] parent) {
        List<Edge> path = new ArrayList<>();
        for (int at = goal; at != start; at = parent[at]) {
            path.add(new Edge(at % WIDTH, at / WIDTH));
        }
        path.add(new Edge(start % WIDTH, start / WIDTH));
        Collections.reverse(path);
        return path;
    }
}
