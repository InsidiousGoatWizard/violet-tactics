package com.violet_tactics;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;

public class CombatUnit {
    private String name;
    private int maxHp;
    private int hp;
    private int id;
    private String team;
    private ArrayList<Skill> unitSkills = new ArrayList<>();

    public CombatUnit(String iniName, int iniHp, int newID, String newTeam, Skill[] skills) {
        this.name = iniName;
        this.maxHp = iniHp;
        this.hp = maxHp;
        this.id = newID;
        this.team = newTeam;
        this.unitSkills = new ArrayList<>(Arrays.asList(skills));
    }

    public CombatUnit(String characterJson, int newID, String newTeam) throws IOException {
        ObjectMapper objectMapper = new ObjectMapper();
        JsonNode characterJSON = objectMapper.readTree(characterJson);
        this.name = characterJSON.get("name").asText();
        this.hp = characterJSON.get("hp").asInt();
        this.maxHp = characterJSON.get("maxHp").asInt();
        this.id = newID;
        this.team = newTeam;
        ArrayList<Skill> skills = new ArrayList<>();
        JsonNode skillsNode = characterJSON.path("skills");
        for (JsonNode skillNode : skillsNode) {
            skills.add(new Skill(skillNode));
        }
        this.unitSkills = skills;
    }

    public String getName() {
        return String.valueOf(name.charAt(0)).toUpperCase()+name.substring(1);
    }

    public int getID() {
        return this.id;
    }

    public int[] getHealth() {
        return new int[]{this.maxHp, this.hp};
    }

    public String getTeam() {
        return this.team;
    }

    public int getTeamIndex() {
        return (this.team.equals("l")) ? 0 : 1;
    }

    public Skill[] getSkills() {
        Skill[] res = new Skill[this.unitSkills.size()];
        for (int i = 0; i < res.length; i++) {
            res[i] = this.unitSkills.get(i);
        }
        return res;
    }

    public void damage(int damage) {
        this.hp -= damage;
    }
}