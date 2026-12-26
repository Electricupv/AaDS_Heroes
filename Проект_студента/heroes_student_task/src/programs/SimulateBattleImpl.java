package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SimulateBattleImpl implements SimulateBattle {
    // Игра устанавливает это поле по имени через reflection.
    private PrintBattleLog printBattleLog;

    public SimulateBattleImpl() {
    }

    SimulateBattleImpl(PrintBattleLog printBattleLog) {
        this.printBattleLog = printBattleLog;
    }

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        TurnQueue player = new TurnQueue(playerArmy);
        TurnQueue computer = new TurnQueue(computerArmy);
        while (player.startRound() && computer.startRound()) {
            boolean playerTurn = player.firstAttack() >= computer.firstAttack();
            boolean attacked = false;
            while (player.hasNext() || computer.hasNext()) {
                TurnQueue acting = playerTurn ? player : computer;
                TurnQueue defending = playerTurn ? computer : player;
                playerTurn = !playerTurn;
                if (!acting.hasNext()) {
                    continue;
                }

                Unit unit = acting.next();
                Unit target = unit.getProgram().attack();
                printBattleLog.printBattleLog(unit, target);
                // Атакующий тоже может погибнуть в свой ход, в том числе одновременно с целью.
                if (!unit.isAlive()) {
                    acting.alive--;
                }
                // При отсутствии пути программа ближнего боя возвращает самого атакующего.
                if (target != null && target != unit) {
                    attacked = true;
                    if (!target.isAlive()) {
                        defending.alive--;
                    }
                }
                if (acting.alive == 0 || defending.alive == 0) {
                    return;
                }
            }
            if (!attacked) {
                return;
            }
        }
    }

    private static final class TurnQueue {
        private final List<Unit> units;
        private int cursor;
        private int alive;

        TurnQueue(Army army) {
            // Исходный список нужен игре для отображения в том числе погибших юнитов.
            units = new ArrayList<>(army.getUnits());
        }

        boolean startRound() {
            units.removeIf(unit -> !unit.isAlive());
            units.sort(Comparator.comparingInt(Unit::getBaseAttack).reversed());
            cursor = 0;
            alive = units.size();
            return alive > 0;
        }

        int firstAttack() {
            return units.get(0).getBaseAttack();
        }

        boolean hasNext() {
            // Гибель не расходует ход стороны: сразу сдвигаемся к следующему живому.
            while (cursor < units.size() && !units.get(cursor).isAlive()) {
                cursor++;
            }
            return cursor < units.size();
        }

        Unit next() {
            return units.get(cursor++);
        }
    }
}