package com.violet_tactics;
import java.util.ArrayList;

import com.fasterxml.jackson.databind.JsonNode;

public class Skill {
    public String target;
    public String name;
    public int DMG;
    public int times;
    public int cost;
    public Object[] energies;
    public String description;
    public String script;
    public String animation;

    public Skill(String targetType, String newName, int newDMG, int newTimes, int newCost, Object[] newEnergies, String newDescription, String newScript, String newAnimation) {
        this.target = targetType;
        this.name = newName;
        this.DMG = newDMG;
        this.times = newTimes;
        this.cost = newCost;
        this.energies = newEnergies;
        this.description = newDescription;
        this.script = newScript;
        this.animation = newAnimation;
    }

    public Skill(JsonNode skillNode) {
        ArrayList<String> energies = new ArrayList<>();
        for (JsonNode energyNode : skillNode.path("energies")) {
            energies.add(energyNode.asText());
        }
        this.target = skillNode.path("target").asText();
        this.name = skillNode.path("name").asText();
        this.DMG = skillNode.path("damage").asInt();
        this.times = skillNode.path("times").asInt();
        this.cost = skillNode.path("cost").asInt();
        this.energies = energies.toArray();
        this.description = skillNode.path("description").asText();
        this.script = skillNode.path("script").asText();
        this.animation = skillNode.path("animation").asText();
        this.animation = (this.animation.length() > 0) ? this.animation : "defaultAttack";
    }
}