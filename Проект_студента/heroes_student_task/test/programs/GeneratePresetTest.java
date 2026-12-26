package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GeneratePresetTest {
    private final GeneratePresetImpl generator = new GeneratePresetImpl();

    private static Unit template(String type, int health, int attack, int cost) {
        return new Unit(type, type, health, attack, cost, "Close combat",
                Map.of("bonus", 1.5), Map.of(), 0, 0);
    }

    @Test
    void respectsBothRatiosAndUsesRemainderOnCheaperUnits() {
        Unit strong = template("A", 1, 7, 10);
        Unit healthy = template("B", 15, 6, 10);
        Unit cheap = template("C", 5, 3, 5);
        Army army = generator.generate(List.of(cheap, healthy, strong), 125);
        assertEquals(125, army.getPoints());
        assertEquals(13, army.getUnits().size());
        assertEquals("A", army.getUnits().get(10).getUnitType());
        assertEquals("B", army.getUnits().get(11).getUnitType());
        assertEquals("C", army.getUnits().get(12).getUnitType());
    }

    @Test
    void fillsGameBudgetWithDistinctUnitsInDeploymentArea() {
        List<Unit> templates = List.of(template("Knight", 30, 5, 50),
                template("Swordsman", 20, 4, 40), template("Pikeman", 15, 3, 30),
                template("Archer", 10, 2, 20));
        Army army = generator.generate(templates, 1500);
        assertEquals(1500, army.getPoints());
        assertEquals(army.getPoints(), army.getUnits().stream().mapToInt(Unit::getCost).sum());
        assertEquals(42, army.getUnits().size());
        Set<String> names = new HashSet<>();
        Set<Integer> cells = new HashSet<>();
        for (Unit unit : army.getUnits()) {
            assertTrue(unit.isAlive());
            assertTrue(names.add(unit.getName()));
            assertTrue(unit.getxCoordinate() >= 0 && unit.getxCoordinate() <= 2);
            assertTrue(unit.getyCoordinate() >= 0 && unit.getyCoordinate() <= 20);
            assertTrue(cells.add(3 * unit.getyCoordinate() + unit.getxCoordinate()));
        }
        for (Unit type : templates) {
            long count = army.getUnits().stream().filter(u -> u.getUnitType().equals(type.getUnitType())).count();
            assertEquals(type.getUnitType().equals("Archer") ? 9 : 11, count);
        }
    }

    @Test
    void doesNotShareStateOrExceedLimitWithDuplicateTemplate() {
        Unit type = template("A", 12, 5, 10);
        Army army = generator.generate(List.of(type, type), 300);
        assertEquals(11, army.getUnits().size());
        Unit first = army.getUnits().get(0);
        first.setHealth(0);
        first.getAttackBonuses().clear();
        assertEquals(12, type.getHealth());
        assertEquals(type.getAttackBonuses(), army.getUnits().get(1).getAttackBonuses());
        assertNotSame(first.getDefenceBonuses(), type.getDefenceBonuses());
    }

    @Test
    void emptyOrInsufficientBudget() {
        assertTrue(generator.generate(List.of(), 1500).getUnits().isEmpty());
        assertTrue(generator.generate(List.of(template("A", 1, 1, 10)), 9).getUnits().isEmpty());
        assertEquals(0, generator.generate(List.of(template("A", 1, 1, 10)), 0).getPoints());
    }
}
