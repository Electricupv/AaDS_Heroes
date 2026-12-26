package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static programs.Battlefield.WIDTH;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int UNVISITED = -1;
    private static final int BLOCKED = -2;

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        if (!Battlefield.contains(attackUnit.getxCoordinate(), attackUnit.getyCoordinate())
                || !Battlefield.contains(targetUnit.getxCoordinate(), targetUnit.getyCoordinate())) {
            return List.of();
        }
        int start = index(attackUnit);
        int goal = index(targetUnit);
        int[] parent = new int[WIDTH * Battlefield.HEIGHT];
        Arrays.fill(parent, UNVISITED);
        for (Unit unit : existingUnitList) {
            if (unit.isAlive() && Battlefield.contains(unit.getxCoordinate(), unit.getyCoordinate())) {
                parent[index(unit)] = BLOCKED;
            }
        }
        parent[goal] = UNVISITED;
        parent[start] = start;

        // BFS: каждая клетка попадает в очередь только при первом посещении.
        int[] queue = new int[parent.length];
        int head = 0;
        int tail = 0;
        queue[tail++] = start;
        while (head < tail && parent[goal] == UNVISITED) {
            int cell = queue[head++];
            int x = cell % WIDTH;
            int y = cell / WIDTH;
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int nx = x + dx;
                    int ny = y + dy;
                    if (!Battlefield.contains(nx, ny)) {
                        continue;
                    }
                    int next = ny * WIDTH + nx;
                    if (parent[next] == UNVISITED) {
                        parent[next] = cell;
                        queue[tail++] = next;
                    }
                }
            }
        }

        if (parent[goal] == UNVISITED) {
            return List.of();
        }
        List<Edge> path = new ArrayList<>();
        for (int cell = goal; cell != start; cell = parent[cell]) {
            path.add(new Edge(cell % WIDTH, cell / WIDTH));
        }
        path.add(new Edge(start % WIDTH, start / WIDTH));
        Collections.reverse(path);
        return path;
    }

    private static int index(Unit unit) {
        return unit.getyCoordinate() * WIDTH + unit.getxCoordinate();
    }
}
