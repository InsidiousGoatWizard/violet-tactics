package com.violet_tactics;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import javafx.application.Platform;
import javafx.scene.web.WebEngine;
import com.violet_tactics.TurnHandler;
import com.violet_tactics.CombatUnit;

public class JavaBridge {

    private static final String JS_CHARACTER_DIR = "/com/js-characters/";
    private static final String CHARACTER_DIR = "/com/characters/";
    private static final Map<String, String> JS_CHARACTER_JSONS = fetchJSONs(JS_CHARACTER_DIR);
    private static final Map<String, String> CHARACTER_JSONS = fetchJSONs(CHARACTER_DIR);
    private final WebEngine engine;

    // region Bridge shi

    public JavaBridge(WebEngine engine) {
        this.engine = engine;
    }

    public void addTP(String side, double amount) {
        // SIDE = 'l' || 'r'
        Runnable update = () -> engine.executeScript("adjustTP('" + side + "', " + amount + ", 'add')");
        TurnHandler.TPs[(side.equals("l"))?0:1] += amount;
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }

    public void setUnitFocus(int unitID, boolean focus) {
        Runnable update = () -> engine.executeScript("setUnitFocus('" + unitID + "', " + focus +")");
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }

    public void setSingleUnitFocus(int unitID, boolean focus) {
        Runnable update = () -> engine.executeScript("setSingleUnitFocus('" + unitID + "', " + focus +")");
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }

    public void arrangeUnits() {
        Runnable update = () -> engine.executeScript("arrangeUnits()");
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }

    public void denySkill() {
        Runnable update = () -> engine.executeScript("denySkill()");
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }

    public void allowTurnPass() {
        Runnable update = () -> engine.executeScript("allowTurnPass()");
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }

    public void denyTurnPass() {
        Runnable update = () -> engine.executeScript("denyTurnPass()");
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }

    public void setCrosshairSource(boolean isSupport) {
        Runnable update = () -> engine.executeScript("setCrosshairSource("+isSupport+")");
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }

    public void setWinningGridStyle(boolean isSethWinning) {
        Runnable update = () -> engine.executeScript("setWinningGridStyle("+isSethWinning+")");
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }

    public void resetMenuButtons() {
        Runnable update = () -> engine.executeScript("resetMenuButtons()");
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }

    public void spawnCharacter(String name, String team) throws IOException {
        if (!JS_CHARACTER_JSONS.containsKey(name)) {throw new IllegalArgumentException("Unknown character: " + name);}
        if (!CHARACTER_JSONS.containsKey(name)) {throw new IllegalArgumentException("Unknown character: " + name);}
        int unitID = TurnHandler.allUnits.size();
        Runnable spawn = () -> engine.executeScript("window.spawnCharacterFromJava('" + name + "', '" + team + "', '"+ unitID +"')");
        TurnHandler.allUnits.add(new CombatUnit(getCharacterJson(name, false), unitID, team));

        if (Platform.isFxApplicationThread()) {
            spawn.run();
        } else {
            Platform.runLater(spawn);
        }
    }

    public void setCharacterHealth(int unitID) {
        Runnable update = () -> engine.executeScript("setCharacterHP('"+unitID+"', '"+TurnHandler.allUnits.get(unitID).getHealth()[0]+"', '"+TurnHandler.allUnits.get(unitID).getHealth()[1]+"')");
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }

    public void damageCharacter(CombatUnit target, Skill attack) {
        target.damage(attack.DMG);
        setCharacterHealth(target.getID());
    }

    public String packStringArray(Object[] s) {
        String res = "";
        int c = 0;
        for (Object str : s) {
            res += (str + ((c < s.length-1) ? ", " : ""));
            c++;
        }
        return res;
    }
    
    public void setCards(Skill skill, Skill nextSkill) {
        String setCardsScript = 
            "setAttackCard('currAttack', '"+skill.name+"', '"+skill.DMG+"', '"+skill.times+"', '"+skill.cost+"', '"+packStringArray(skill.energies)+"', '"+skill.description+"'); "+
            "setAttackCard('nextAttack', '"+nextSkill.name+"', '"+nextSkill.DMG+"', '"+nextSkill.times+"', '"+nextSkill.cost+"', '"+packStringArray(nextSkill.energies)+"', '"+nextSkill.description+"')";
        Runnable update = () -> engine.executeScript(setCardsScript);
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }

    // public void setCards(Skill nextSkill, int i) {
    public void setCards(Skill nextSkill) {
        // String cardID = (i % 2 == 0) ? "nextAttack" : "currAttack";
        String cardID = "nextAttack";
        String setCardsScript = 
            "setAttackCard('"+cardID+"', '"+nextSkill.name+"', '"+nextSkill.DMG+"', '"+nextSkill.times+"', '"+nextSkill.cost+"', '"+packStringArray(nextSkill.energies)+"', '"+nextSkill.description+"')";
        Runnable update = () -> engine.executeScript(setCardsScript);
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }

    public void loopCardsOf(CombatUnit john, int index) {
        Skill[] skills = john.getSkills();
        setCards(skills[index]);
        // setCards(skills[index], index);

        // int nextCardIndex = index+1;
        // if (nextCardIndex >= skills.length) {nextCardIndex = 0;}
        // setCards(skills[nextCardIndex]);
    }
 
    public void setInitiativeDisplay(String name) {
        Runnable update = () -> engine.executeScript("setInitiativeDisplay('"+name+"')");
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }

    public void addEffectIndicator(int characterID, String type, String text) {
        Runnable update = () -> engine.executeScript("addEffectIndicator('"+characterID+"', '"+type+"', '"+text+"')");
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }

    public void target(String targetMode, int id) {
        Runnable update = () -> engine.executeScript("target('"+targetMode+"', '"+id+"')");
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }
    
    public void setCharacterAttackAnimation(CombatUnit john, Skill skill) {
        Runnable update = () -> engine.executeScript("setAnimationByID('"+john.getID()+"', '"+skill.animation+"')");
        if (Platform.isFxApplicationThread()) {
            update.run();
        } else {Platform.runLater(update);}
    }

    public void log(String msg) {
        System.out.println("[JAVASCRIPT] "+msg);
    }

    // region JSON shi

    private static Map<String, String> fetchJSONs(String DIR) {
        InputStream index = JavaBridge.class.getResourceAsStream(
            DIR + "index.txt"
        );
        if (index == null) {
            throw new IllegalStateException("Missing character index");
        }

        Map<String, String> jsonPaths = new java.util.LinkedHashMap<>();

        try (var reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(index, StandardCharsets.UTF_8))) {
            String name;

            while ((name = reader.readLine()) != null) {
                name = name.trim();
                if (name.isEmpty()) continue;

                if (!name.matches("[A-Za-z0-9_-]+")) {
                    throw new IllegalStateException("Invalid character name: " + name);
                }

                String path = DIR + name + ".json";
                if (JavaBridge.class.getResource(path) == null) {
                    throw new IllegalStateException("Missing character JSON: " + path);
                }

                jsonPaths.put(name, path);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read character index", e);
        }

        for (String key : jsonPaths.keySet()) {
            System.out.println(key);
            System.out.println(jsonPaths.get(key));
        }

        return Map.copyOf(jsonPaths);
    }

    public String getCharacterJson(String name, boolean readJS) {
        String path = (readJS ? JS_CHARACTER_JSONS : CHARACTER_JSONS).get(name);
        if (path == null) {
            throw new IllegalArgumentException("Unknown character: " + name);
        }

        try (InputStream input = JavaBridge.class.getResourceAsStream(path)) {
            if (input == null) {
                throw new IllegalStateException("Missing resource: " + path);
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + path, e);
        }
    }

    public String getResourceUrl(String path, String allowedPrefix) {
        if (!path.startsWith(allowedPrefix) || path.contains("..")) {
            throw new IllegalArgumentException("Invalid resource path: " + path);
        }

        URL resource = JavaBridge.class.getResource(path);
        if (resource == null) {
            throw new IllegalArgumentException("Missing resource: " + path);
        }
        return resource.toExternalForm();
    }
}