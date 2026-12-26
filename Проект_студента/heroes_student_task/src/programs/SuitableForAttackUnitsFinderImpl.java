package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.List;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {

    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        // Библиотека группирует по x, но заслонять друг друга могут только юниты с одинаковым y.
        Unit[] front = new Unit[Battlefield.HEIGHT];
        for (List<Unit> row : unitsByRow) {
            for (Unit unit : row) {
                if (unit == null || !unit.isAlive()) {
                    continue;
                }
                int y = unit.getyCoordinate();
                Unit current = front[y];
                if (current == null || (isLeftArmyTarget
                        ? unit.getxCoordinate() > current.getxCoordinate()
                        : unit.getxCoordinate() < current.getxCoordinate())) {
                    front[y] = unit;
                }
            }
        }

        // Программы атаки перемешивают результат через Collections.shuffle.
        List<Unit> targets = new ArrayList<>();
        for (Unit unit : front) {
            if (unit != null) {
                targets.add(unit);
            }
        }
        return targets;
    }
}
