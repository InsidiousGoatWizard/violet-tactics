package com.violet_tactics;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Queue;
import java.util.PriorityQueue;

public class TurnHandler {
    private final JavaBridge bridge;

    public static ArrayList<CombatUnit> allUnits = new ArrayList<>();
    public static ArrayList<CombatUnit> currentTeamList = new ArrayList<>();
    public static int turnCounter = 0;
    public static int unitCounter = 0;
    public static int subTurnCounter = 0;
    public static int currentCharacterAttackIndex = 0;
    public static String currentTeam = "l";
    public static Queue<AttackRequest> attackQueue = new PriorityQueue<>(java.util.Comparator
        .comparingInt((AttackRequest rq) -> rq.index)
        .thenComparingInt(rq -> rq.team.equals("l") ? 1 : 0)
    );
    public static ArrayList<AttackRequest> attackRequestHistory = new ArrayList<>();

    public record AttackRequest(String team, int index, Skill attack, int targetID) {};

    public TurnHandler(JavaBridge bridge) {
        this.bridge = bridge;
    }

    public int getCurrentUnitID() {
        return currentTeamList.get(unitCounter).getID();
    }

    public void phoneSignal() {
        attackQueue.addAll(attackRequestHistory);
        attackRequestHistory.clear();
        if (turnCounter % 2 == 1) {
            attackQueue.clear();
        }
        nextTurn();
    }

    public void nextTurn() {
        turnCounter++;
        currentTeam = (turnCounter % 2 == 1) ? "l" : "r";
        currentTeamList.clear();
        for (CombatUnit unit : allUnits) {
            if (unit.getTeam().equals(currentTeam)) {
                currentTeamList.add(unit);
            }
        }
        bridge.addTP(currentTeam, 10);
        unitCounter = 0;
        nextUnit();
    }

    public void pickTarget(CombatUnit currentUnit, Skill skill) {
        bridge.target(skill.target, currentUnit.getID());
    }

    public void requestNewAttack(CombatUnit currentUnit, int target) {
        System.out.println("began request");
        Skill currentSkill = currentUnit.getSkills()[currentCharacterAttackIndex];
        AttackRequest newAttackRequest = new AttackRequest(currentTeam, unitCounter, currentSkill, target);
        if (attackRequestHistory.size() > unitCounter) {attackRequestHistory.remove(unitCounter);}
        attackRequestHistory.add(unitCounter, newAttackRequest);
        System.out.println("succesfully requested "+newAttackRequest);
    }
    
    public void passAttackRequest(int target) {
        System.out.println("passed request");
        CombatUnit currentUnit = currentTeamList.get(unitCounter);
        requestNewAttack(currentUnit, target);
        if (++unitCounter >= currentTeamList.size()) {
            unitCounter = 0;
        }
        nextUnit();
    }

    public void cancelTargetting() {
        CombatUnit currentUnit = currentTeamList.get(unitCounter);
        bridge.setUnitFocus(currentUnit.getID(), true);
    }
    
    public void actionSelected(String selectedButton) {
        CombatUnit currentUnit = currentTeamList.get(unitCounter);
        System.out.println(currentUnit);
        boolean isEventBlocking = false;
        switch (selectedButton) {
            case "attackBtn" -> {
                isEventBlocking = true;
                Skill currentSkill = currentUnit.getSkills()[currentCharacterAttackIndex];
                pickTarget(currentUnit, currentSkill);
            }
            default -> {}
        }
        if (!isEventBlocking) {
            if (++unitCounter >= currentTeamList.size()) {
                unitCounter = 0;
            }
            nextUnit();
        }
    }

    public void cardIteration() {
        CombatUnit currentUnit = currentTeamList.get(unitCounter);
        Skill[] attackArray = currentUnit.getSkills();
        if (++currentCharacterAttackIndex >= attackArray.length) {currentCharacterAttackIndex = 0;}
        bridge.loopCardsOf(currentUnit, currentCharacterAttackIndex);
    }

    public void nextUnit() {
        bridge.resetMenuButtons();
        currentCharacterAttackIndex = 0;
        CombatUnit currentUnit = currentTeamList.get(unitCounter);
        // System.out.println("TURN COUNTER: "+turnCounter);
        // System.out.println("UNIT COUNTER: "+unitCounter);
        // System.out.println("CURRENT: "+currentUnit+", "+currentUnit.getID());
        // System.out.println(Arrays.toString(currentUnit.getSkills()));
        bridge.setInitiativeDisplay(currentUnit.getName());
        bridge.setUnitFocus(currentUnit.getID(), true);
        bridge.setCards(currentUnit.getSkills()[0], currentUnit.getSkills()[1]);
    }

    public void testRun() throws IOException {
        bridge.spawnCharacter("kris", "l");
        bridge.spawnCharacter("kris", "r");
        bridge.spawnCharacter("kris", "l");
        bridge.spawnCharacter("kris", "r");
    }
}
