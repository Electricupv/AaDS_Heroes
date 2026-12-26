package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BattlefieldTest {
    private final SuitableForAttackUnitsFinderImpl targets = new SuitableForAttackUnitsFinderImpl();
    private final UnitTargetPathFinderImpl paths = new UnitTargetPathFinderImpl();

    private static Unit unit(int x, int y) {
        return new Unit("Unit", "Knight", 30, 5, 50, "Close combat", Map.of(), Map.of(), x, y);
    }

    @Test
    void leftTargetsHaveMaximalXEvenAcrossGaps() {
        Unit front = unit(2, 0);
        Unit exposed = unit(0, 20);
        Unit dead = unit(1, 20);
        dead.setAlive(false);
        List<List<Unit>> columns = List.of(List.of(exposed, unit(0, 0)), List.of(dead), List.of(front));
        List<Unit> result = targets.getSuitableUnits(columns, true);
        assertEquals(Set.of(front, exposed), Set.copyOf(result));
        assertEquals(2, result.size());
        result.clear();
        assertEquals(2, columns.get(0).size());
    }

    @Test
    void rightTargetsHaveMinimalXRegardlessOfInputOrder() {
        Unit front = unit(24, 4);
        Unit exposed = unit(26, 5);
        List<List<Unit>> columns = List.of(List.of(unit(26, 4), exposed), List.of(front), List.of(unit(25, 4)));
        assertEquals(Set.of(front, exposed), Set.copyOf(targets.getSuitableUnits(columns, false)));
        assertTrue(targets.getSuitableUnits(List.of(List.of(), List.of(), List.of()), false).isEmpty());
    }

    @Test
    void diagonalPathIncludesBothEndpoints() {
        Unit start = unit(1, 2);
        Unit goal = unit(0, 0);
        List<Edge> path = paths.getTargetPath(start, goal, List.of(start, goal, unit(1, 1)));
        assertEquals(3, path.size());
        assertCell(path.get(0), 1, 2);
        assertCell(path.get(1), 0, 1);
        assertCell(path.get(2), 0, 0);
    }

    @Test
    void wallForcesShortestDetourAndDeadUnitOpensGap() {
        Unit start = unit(0, 0);
        Unit goal = unit(2, 0);
        List<Unit> wall = new ArrayList<>();
        for (int y = 0; y < 21; y++) {
            wall.add(unit(1, y));
        }
        assertTrue(paths.getTargetPath(start, goal, wall).isEmpty());
        wall.get(3).setAlive(false);
        List<Edge> path = paths.getTargetPath(start, goal, wall);
        assertEquals(7, path.size());
        assertCell(path.get(3), 1, 3);
        for (int i = 1; i < path.size(); i++) {
            Edge before = path.get(i - 1);
            Edge after = path.get(i);
            assertEquals(1, Math.max(Math.abs(before.getX() - after.getX()), Math.abs(before.getY() - after.getY())));
            assertFalse(wall.stream().anyMatch(u -> u.isAlive() && u.getxCoordinate() == after.getX()
                    && u.getyCoordinate() == after.getY()));
        }
    }

    @Test
    void handlesBordersAndZeroLengthRoute() {
        Unit corner = unit(26, 20);
        assertEquals(27, paths.getTargetPath(unit(0, 0), corner, List.of()).size());
        List<Edge> path = paths.getTargetPath(corner, corner, List.of(corner));
        assertEquals(1, path.size());
        assertCell(path.get(0), 26, 20);
        assertTrue(paths.getTargetPath(corner, unit(27, 0), List.of()).isEmpty());
    }

    private static void assertCell(Edge cell, int x, int y) {
        assertEquals(x, cell.getX());
        assertEquals(y, cell.getY());
    }
}
