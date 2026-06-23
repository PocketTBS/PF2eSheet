package com.example.pf2sheet.model.character;

import java.util.HashMap;
import java.util.Map;

public class PlayerCharacter {

    // ── Identidad ─────────────────────────────────────────────
    private String name        = "";
    private String playerName  = "";
    private String className   = "";
    private String ancestryName= "";
    private String heritage    = "";
    private String background  = "";
    private String alignment   = "";
    private String deity       = "";
    private String size        = "Medium";
    private int    level       = 1;

    // ── Ability Scores (valor base, ej: 16 para STR) ──────────
    // Claves: "str", "dex", "con", "int", "wis", "cha"
    private Map<String, Integer> abilityScores = new HashMap<>(Map.of(
            "str", 10,
            "dex", 10,
            "con", 10,
            "int", 10,
            "wis", 10,
            "cha", 10
    ));

    // ── Hit Points ────────────────────────────────────────────
    private int maxHp       = 0;
    private int currentHp   = 0;
    private int temporaryHp = 0;

    // ── Proficiencias ─────────────────────────────────────────
    // 0=Untrained, 1=Trained, 2=Expert, 3=Master, 4=Legendary

    // Saves: claves "fortitude", "reflex", "will"
    private Map<String, Integer> saveProficiencies = new HashMap<>(Map.of(
            "fortitude", 0,
            "reflex",    0,
            "will",      0
    ));

    // Perception
    private int perceptionProficiency = 0;

    // Skills: claves en minúscula sin espacios
    // ej: "acrobatics", "arcana", "athletics", "crafting",
    //     "deception", "diplomacy", "intimidation", "medicine",
    //     "nature", "occultism", "performance", "religion",
    //     "society", "stealth", "survival", "thievery"
    private Map<String, Integer> skillProficiencies = new HashMap<>();

    // Clase de armadura
    private int armorProficiency = 0; // proficiencia en la armadura equipada

    // ── Fórmulas core de PF2E ─────────────────────────────────

    /**
     * Modificador de habilidad.
     * Fórmula PF2E: (score - 10) / 2  (división entera)
     * Ej: STR 16 → +3,  DEX 8 → -1
     */
    public int getAbilityModifier(String ability) {
        int score = abilityScores.getOrDefault(ability.toLowerCase(), 10);
        return (score - 10) / 2;
    }

    /**
     * Bonus de proficiencia.
     * Fórmula PF2E:
     *   Untrained (0) → 0
     *   Trained  (1)  → nivel + 2
     *   Expert   (2)  → nivel + 4
     *   Master   (3)  → nivel + 6
     *   Legendary(4)  → nivel + 8
     */
    public int getProficiencyBonus(int rank) {
        if (rank <= 0) return 0;
        return level + (rank * 2);
    }

    /**
     * Bonus total de una skill.
     * Fórmula: modificador de habilidad + bonus de proficiencia
     * Ej: Athletics (STR) con STR 16 (+3) y Trained en nivel 3
     *     → +3 + (3+2) = +8
     */
    public int getSkillBonus(String skill, String keyAbility) {
        int rank = skillProficiencies.getOrDefault(skill.toLowerCase(), 0);
        return getAbilityModifier(keyAbility) + getProficiencyBonus(rank);
    }

    /**
     * Bonus total de un saving throw.
     * Fórmula: modificador de habilidad + bonus de proficiencia
     * Saves en PF2E:  Fortitude=CON, Reflex=DEX, Will=WIS
     */
    public int getSaveBonus(String save, String keyAbility) {
        int rank = saveProficiencies.getOrDefault(save.toLowerCase(), 0);
        return getAbilityModifier(keyAbility) + getProficiencyBonus(rank);
    }

    /**
     * Bonus de Perception.
     * Fórmula: modificador WIS + bonus de proficiencia
     */
    public int getPerceptionBonus() {
        return getAbilityModifier("wis") + getProficiencyBonus(perceptionProficiency);
    }

    // ── Getters y Setters ─────────────────────────────────────

    public String getName()          { return name; }
    public void setName(String v)    { this.name = v; }

    public String getPlayerName()          { return playerName; }
    public void setPlayerName(String v)    { this.playerName = v; }

    public String getClassName()          { return className; }
    public void setClassName(String v)    { this.className = v; }

    public String getAncestryName()          { return ancestryName; }
    public void setAncestryName(String v)    { this.ancestryName = v; }

    public String getHeritage()          { return heritage; }
    public void setHeritage(String v)    { this.heritage = v; }

    public String getBackground()          { return background; }
    public void setBackground(String v)    { this.background = v; }

    public String getAlignment()          { return alignment; }
    public void setAlignment(String v)    { this.alignment = v; }

    public String getDeity()          { return deity; }
    public void setDeity(String v)    { this.deity = v; }

    public String getSize()          { return size; }
    public void setSize(String v)    { this.size = v; }

    public int getLevel()          { return level; }
    public void setLevel(int v)    { this.level = v; }

    public int getMaxHp()          { return maxHp; }
    public void setMaxHp(int v)    { this.maxHp = v; }

    public int getCurrentHp()          { return currentHp; }
    public void setCurrentHp(int v)    { this.currentHp = v; }

    public int getTemporaryHp()          { return temporaryHp; }
    public void setTemporaryHp(int v)    { this.temporaryHp = v; }

    public int getPerceptionProficiency()       { return perceptionProficiency; }
    public void setPerceptionProficiency(int v) { this.perceptionProficiency = v; }

    public int getArmorProficiency()       { return armorProficiency; }
    public void setArmorProficiency(int v) { this.armorProficiency = v; }

    public Map<String, Integer> getAbilityScores()        { return abilityScores; }
    public void setAbilityScores(Map<String, Integer> v)  { this.abilityScores = v; }

    public Map<String, Integer> getSkillProficiencies()       { return skillProficiencies; }
    public void setSkillProficiencies(Map<String, Integer> v) { this.skillProficiencies = v; }

    public Map<String, Integer> getSaveProficiencies()       { return saveProficiencies; }
    public void setSaveProficiencies(Map<String, Integer> v) { this.saveProficiencies = v; }
}