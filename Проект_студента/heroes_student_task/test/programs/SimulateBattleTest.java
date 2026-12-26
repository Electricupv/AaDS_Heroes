package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Program;
import com.battle.heroes.army.programs.computer.ComputerSwordsmanProgram;
import com.battle.heroes.army.programs.user.UserSwordsmanProgram;
import com.battle.heroes.util.GameSpeedUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(5)
class SimulateBattleTest {
    private final List<String> log = new ArrayList<>();
    private final SimulateBattleImpl battle = new SimulateBattleImpl((unit, target) ->
            log.add(unit.getName() + ":" + (target == null ? "-" : target.getName())));

    private static Unit unit(String name, int attack) {
        return new Unit(name, "Swordsman", 6, attack, 40, "Close combat", Map.of(), Map.of(), 0, 0);
    }

    private interface Action {
        Unit attack() throws InterruptedException;
    }

    private static void onTurn(Unit attacker, Action action) {
        attacker.setProgram(new Program(attacker, null, null, null) {
            @Override
            public Unit attack() throws InterruptedException {
                return action.attack();
            }
        });
    }

    private static Unit kill(Unit target) {
        target.setAlive(false);
        return target;
    }

    @Test
    void skipsKilledUnitsAndStopsAtLastDeath() throws InterruptedException {
        Unit first = unit("A", 10);
        Unit second = unit("B", 6);
        Unit reserve = unit("C", 1);
        Unit killed = unit("X", 9);
        Unit survivor = unit("Y", 4);
        onTurn(first, () -> kill(killed));
        onTurn(survivor, () -> kill(first));
        onTurn(second, () -> kill(survivor));
        Army players = new Army(List.of(reserve, second, first));
        battle.simulate(players, new Army(List.of(survivor, killed)));
        assertEquals(List.of("A:X", "Y:A", "B:Y"), log);
        assertEquals(List.of(reserve, second, first), players.getUnits());
    }

    @Test
    void stopsWhenLastAttackerDiesTogetherWithTarget() throws InterruptedException {
        Unit attacker = unit("A", 10);
        Unit target = unit("X", 8);
        Unit survivor = unit("Y", 6);
        onTurn(attacker, () -> {
            kill(attacker);
            return kill(target);
        });
        onTurn(survivor, () -> null);
        battle.simulate(new Army(List.of(attacker)), new Army(List.of(target, survivor)));
        assertEquals(List.of("A:X"), log);
        assertTrue(survivor.isAlive());
    }

    @Test
    void handlesLargeArmies() throws InterruptedException {
        int size = 10_000;
        Random random = new Random(42);
        List<Unit> players = new ArrayList<>();
        List<Unit> computers = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            Unit player = unit("A" + i, random.nextInt(100) + 1);
            Unit computer = unit("X" + i, random.nextInt(100) + 1);
            onTurn(player, () -> kill(computer));
            onTurn(computer, () -> null);
            players.add(player);
            computers.add(computer);
        }
        battle.simulate(new Army(players), new Army(computers));
        assertTrue(computers.stream().noneMatch(Unit::isAlive));
        assertTrue(players.stream().allMatch(Unit::isAlive));
    }

    @Test
    void finishesUnequalQueuesAndSortsAgainNextRound() throws InterruptedException {
        Unit weak = unit("A", 1);
        Unit strong = unit("B", 7);
        Unit enemy = unit("X", 9);
        onTurn(enemy, () -> {
            weak.setBaseAttack(12);
            strong.setHealth(3);
            return strong;
        });
        onTurn(strong, () -> null);
        onTurn(weak, () -> log.size() == 3 ? kill(enemy) : weak);
        battle.simulate(new Army(List.of(weak, strong)), new Army(List.of(enemy)));
        assertEquals(List.of("X:B", "B:-", "A:A", "A:X"), log);
    }

    @Test
    void logsSkippedTurnsAndStopsOnStalemate() throws InterruptedException {
        Unit player = unit("A", 3);
        Unit computer = unit("X", 3);
        onTurn(player, () -> null);
        onTurn(computer, () -> computer);
        battle.simulate(new Army(List.of(player)), new Army(List.of(computer)));
        assertEquals(List.of("A:-", "X:X"), log);
    }

    @Test
    void noTurnsAgainstAnEmptyOrDeadArmy() throws InterruptedException {
        Army alive = new Army(List.of(unit("A", 4)));
        battle.simulate(alive, new Army());
        battle.simulate(new Army(List.of(kill(unit("X", 10)))), alive);
        assertTrue(log.isEmpty());
    }

    @Test
    void propagatesInterruptionWithoutLoggingAnUnfinishedTurn() {
        Unit player = unit("A", 4);
        onTurn(player, () -> { throw new InterruptedException(); });
        assertThrows(InterruptedException.class, () -> battle.simulate(
                new Army(List.of(player)), new Army(List.of(unit("X", 1)))));
        assertTrue(log.isEmpty());
    }

    @Test
    void realMeleeProgramsUseBothFindersAndReturnToTheirPositions() throws InterruptedException {
        Unit player = unit("A", 3);
        player.setxCoordinate(26);
        Unit computer = unit("X", 4);
        Army right = new Army(List.of(player));
        Army left = new Army(List.of(computer));
        var speed = new GameSpeedUtil(0);
        var targets = new SuitableForAttackUnitsFinderImpl();
        var paths = new UnitTargetPathFinderImpl();
        player.setProgram(new UserSwordsmanProgram(player, right, left, speed, targets, paths));
        computer.setProgram(new ComputerSwordsmanProgram(computer, left, right, speed, targets, paths));
        battle.simulate(right, left);
        assertEquals(List.of("X:A", "A:X", "X:A"), log);
        assertFalse(player.isAlive());
        assertTrue(computer.isAlive());
        assertEquals(26, player.getxCoordinate());
        assertEquals(0, computer.getxCoordinate());
    }
}
