package com.violet_tactics;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Queue;
import java.util.PriorityQueue;

public class TurnHandler {
    private final JavaBridge bridge;

    public static ArrayList<CombatUnit> allUnits = new ArrayList<>();
    public static ArrayList<CombatUnit> currentTeamList = new ArrayList<>();
    public static int[] TPs = {5, 5};
    public static int turnCounter = 0;
    public static int unitCounter = 0;
    public static int subTurnCounter = 0;
    public static int currentCharacterAttackIndex = 0;
    public static String currentTeam = "l";
    public static Queue<AttackRequest> attackQueue = new PriorityQueue<>(java.util.Comparator
        .comparingInt((AttackRequest rq) -> rq.casterIndex)
        .thenComparingInt(rq -> rq.team.equals("l") ? 0 : 1)
    );
    public static ArrayList<AttackRequest> attackRequestHistory = new ArrayList<>();

    @FunctionalInterface
    public interface AttackEffect {
        void apply();
    }

    public record AttackRequest(String team, int casterIndex, CombatUnit caster, Skill attack, int targetID) {};

    public TurnHandler(JavaBridge bridge) {
        this.bridge = bridge;
    }

    public int getCurrentUnitID() {
        return currentTeamList.get(unitCounter).getID();
    }

    public CombatUnit getUnitByID(int ID) {
        return allUnits.get(ID);
    }

    public String getWinningTeam() {
        int lCounter = 0;
        int lSize = 0;
        int rCounter = 0;
        int rSize = 0;
        for (CombatUnit unit : allUnits) {
            if (unit.getTeam().equals("l")) {
                lCounter += unit.getHealth()[1];
                lSize++;
            }
            else {
                rCounter += unit.getHealth()[1];
                rSize++;
            }
        }
        return (lCounter/Math.min(lSize, 1) >= rCounter/Math.min(rSize, 1)) ? "l" : "r";
    }

    public void phoneSignal() {
        attackQueue.addAll(attackRequestHistory);
        attackRequestHistory.clear();
        if (turnCounter % 2 == 0 && !attackQueue.isEmpty()) {     
            bridge.denyTurnPass();
            executeAttacks();
        } else {
            nextTurn();
        }
    }

    public void nextTurn() {
        bridge.setWinningGridStyle(getWinningTeam().equals("l"));
        turnCounter++;
        currentTeam = (turnCounter % 2 == 1) ? "l" : "r";
        currentTeamList.clear();
        for (CombatUnit unit : allUnits) {
            if (unit.getTeam().equals(currentTeam)) {
                currentTeamList.add(unit);
            }
        }
        bridge.addTP(currentTeam, 1);
        unitCounter = 0;
        nextUnit();
    }
    
    public void executeAttacks() {
        if (attackQueue.isEmpty()) {
            nextTurn();
            return;
        }
        AttackRequest processedRequest = attackQueue.poll();

        System.out.println("EXECUTION:");

        Skill attack = processedRequest.attack;
        CombatUnit caster = processedRequest.caster;
        CombatUnit target = getUnitByID(processedRequest.targetID);
        
        System.out.println(attack.animation);

        bridge.setUnitFocus(caster.getID(), true);
        bridge.setSingleUnitFocus(target.getID(), true);
        bridge.setCharacterAttackAnimation(caster, attack);
        
        for (int i = 0; i < attack.times; i++) {
            bridge.damageCharacter(target, attack);
            if (attack.DMG != 0) {bridge.addEffectIndicator(target.getID(), (attack.DMG > 0) ? "damage" : "heal", String.valueOf(attack.DMG));}
        }

        System.out.println(processedRequest);
    }

    public void skillAnimationEnd() {
        executeAttacks();
    }

    public void pickTarget(CombatUnit currentUnit, Skill skill) {
        bridge.setCrosshairSource(skill.target.equals("ally"));
        bridge.target(skill.target, currentUnit.getID());
    }

    public void requestNewAttack(CombatUnit currentUnit, int target) {
        System.out.println("began request");
        Skill currentSkill = currentUnit.getSkills()[currentCharacterAttackIndex];
        bridge.addTP(currentTeam, -currentSkill.cost);
        AttackRequest newAttackRequest = new AttackRequest(currentTeam, unitCounter, currentUnit, currentSkill, target);
        attackRequestHistory.add(unitCounter, newAttackRequest);
        System.out.println("succesfully requested "+newAttackRequest);
    }
    
    public void requestGuard(CombatUnit currentUnit) {
        System.out.println("began request");
        Skill guardSkill = new Skill("self", "Guard", 0, 0, 0, new String[]{"colorless"}, "", "", "guard");
        AttackRequest newAttackRequest = new AttackRequest(currentTeam, unitCounter, currentUnit, guardSkill, currentUnit.getID());
        if (attackRequestHistory.size() > unitCounter) {
            bridge.addTP(currentTeam, attackRequestHistory.get(unitCounter).attack.cost);
            attackRequestHistory.remove(unitCounter);
        }
        attackRequestHistory.add(unitCounter, newAttackRequest);
        System.out.println("succesfully requested "+newAttackRequest);
    }
    
    public void passAttackRequest(int target) {
        System.out.println("passed request");
        CombatUnit currentUnit = currentTeamList.get(unitCounter);
        requestNewAttack(currentUnit, target);
        if (++unitCounter >= currentTeamList.size()) {
            bridge.allowTurnPass();
            // unitCounter = 0;
        } else {
            nextUnit();
        }
    }

    public void cancelTargetting() {
        CombatUnit currentUnit = currentTeamList.get(unitCounter);
        bridge.setUnitFocus(currentUnit.getID(), true);
    }
    
    public void actionSelected(String selectedButton) {
        CombatUnit currentUnit = currentTeamList.get(unitCounter);
        System.out.println(currentUnit);
        boolean isEventBlocking = false;
        boolean previous = false;
        switch (selectedButton) {
            case "attackBtn" -> {
                isEventBlocking = true;
                Skill currentSkill = currentUnit.getSkills()[currentCharacterAttackIndex];
                if (currentSkill.cost <= TPs[currentUnit.getTeamIndex()]) {pickTarget(currentUnit, currentSkill);}
                else {bridge.denySkill();}
            }
            case "guardBtn" -> {
                requestGuard(currentUnit);
            }
            case "previous" -> {
                previous = true;
            }
            default -> {}
        }
        if (previous) {
            if (--unitCounter <= 0) {
                unitCounter = 0;
            }
            nextUnit();
        } else if (!isEventBlocking) {
            if (++unitCounter >= currentTeamList.size()) {
                bridge.allowTurnPass();
                // unitCounter = 0;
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
        if (attackRequestHistory.size() > unitCounter) {
            bridge.addTP(currentTeam, attackRequestHistory.get(unitCounter).attack.cost);
            attackRequestHistory.remove(unitCounter);
        }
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
        bridge.spawnCharacter("kris", "l");
        bridge.spawnCharacter("kris", "r");
        bridge.spawnCharacter("kris", "l");
        bridge.spawnCharacter("kris", "r");
    }
}
