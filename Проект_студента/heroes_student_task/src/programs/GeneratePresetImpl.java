package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int MAX_PER_TYPE = 11;
    private static final int CAPACITY = Battlefield.DEPLOYMENT_WIDTH * Battlefield.HEIGHT;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        List<Unit> templates = new ArrayList<>(unitList);
        templates.removeIf(unit -> unit.getCost() <= 0 || unit.getCost() > maxPoints);
        templates.sort(GeneratePresetImpl::compareEfficiency);

        Army army = new Army();
        List<Unit> units = army.getUnits();
        Set<String> selectedTypes = new HashSet<>();
        int spent = 0;
        for (Unit template : templates) {
            if (units.size() == CAPACITY || spent == maxPoints) {
                break;
            }
            if (!selectedTypes.add(template.getUnitType())) {
                continue;
            }
            int affordable = (maxPoints - spent) / template.getCost();
            int count = Math.min(affordable, Math.min(MAX_PER_TYPE, CAPACITY - units.size()));
            for (int i = 1; i <= count; i++) {
                units.add(createUnit(template, i, units.size()));
            }
            spent += count * template.getCost();
        }
        army.setPoints(spent);
        return army;
    }

    private static int compareEfficiency(Unit a, Unit b) {
        // Сравниваем дроби без округления и переполнения int.
        int attack = Long.compare((long) b.getBaseAttack() * a.getCost(),
                                  (long) a.getBaseAttack() * b.getCost());
        if (attack != 0) {
            return attack;
        }
        int health = Long.compare((long) b.getHealth() * a.getCost(),
                                  (long) a.getHealth() * b.getCost());
        return health != 0 ? health : Integer.compare(b.getBaseAttack(), a.getBaseAttack());
    }

    private static Unit createUnit(Unit template, int number, int slot) {
        // Чётные линии заполняем от фронта, нечётные — от тыла, оставляя проходы.
        int evenLines = (Battlefield.HEIGHT + 1) / 2;
        int evenSlots = evenLines * Battlefield.DEPLOYMENT_WIDTH;
        int x;
        int y;
        if (slot < evenSlots) {
            x = Battlefield.DEPLOYMENT_WIDTH - 1 - slot / evenLines;
            y = 2 * (slot % evenLines);
        } else {
            int oddLines = Battlefield.HEIGHT / 2;
            x = (slot - evenSlots) / oddLines;
            y = 2 * ((slot - evenSlots) % oddLines) + 1;
        }
        return new Unit(template.getUnitType() + " " + number, template.getUnitType(),
                template.getHealth(), template.getBaseAttack(), template.getCost(), template.getAttackType(),
                new HashMap<>(template.getAttackBonuses()), new HashMap<>(template.getDefenceBonuses()), x, y);
    }
}