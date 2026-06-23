package com.example.pf2sheet.model.Compendium;

/**
 * Entrada liviana del índice del compendio.
 * Solo guarda los metadatos necesarios para buscar y filtrar
 * SIN cargar el JSON completo en memoria.
 *
 * Cuando el usuario necesita el detalle completo, se lee el archivo
 * solo en ese momento (carga lazy).
 */
public class CompendiumEntry {

    public enum Category {
        CLASS, CLASS_FEATURE,
        ANCESTRY, ANCESTRY_FEATURE, HERITAGE,
        BACKGROUND,
        FEAT_CLASS, FEAT_ANCESTRY, FEAT_GENERAL, FEAT_SKILL,
        FEAT_ARCHETYPE, FEAT_MISC, FEAT_MYTHIC,
        SPELL, FOCUS_SPELL, RITUAL,
        EQUIPMENT,
        ACTION,
        CONDITION,
        DEITY
    }

    private final String id;         // _id del JSON  (ej: "8zn3cD6GSmoo1LW4")
    private final String name;       // name del JSON (ej: "Fighter")
    private final String slug;       // name en minúsculas/sin espacios para buscar
    private final Category category;
    private final String resourcePath; // ruta dentro de resources (ej: "data/pf2e/classes/fighter.json")

    // Metadatos extra para filtrar sin abrir el JSON
    private final int level;        // level del feat/spell/item (-1 si no aplica)
    private final String subtype;   // para feats: nombre de clase; para equipment: tipo (weapon, armor…)

    public CompendiumEntry(String id, String name, Category category,
                           String resourcePath, int level, String subtype) {
        this.id = id;
        this.name = name;
        this.slug = name.toLowerCase().trim().replaceAll("\\s+", "-");
        this.category = category;
        this.resourcePath = resourcePath;
        this.level = level;
        this.subtype = subtype != null ? subtype : "";
    }

    // ── Getters ──────────────────────────────────────────────

    public String getId()           { return id; }
    public String getName()         { return name; }
    public String getSlug()         { return slug; }
    public Category getCategory()   { return category; }
    public String getResourcePath() { return resourcePath; }
    public int getLevel()           { return level; }
    public String getSubtype()      { return subtype; }

    @Override
    public String toString() {
        return "[" + category + "] " + name + " (lv" + level + ") → " + resourcePath;
    }
}