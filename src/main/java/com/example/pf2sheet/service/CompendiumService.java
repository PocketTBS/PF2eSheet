package com.example.pf2sheet.service;

import com.example.pf2sheet.model.compendium.CompendiumEntry;
import com.example.pf2sheet.model.compendium.CompendiumEntry.Category;
import com.example.pf2sheet.util.JsonMapper;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;

/**
 * Servicio principal del compendio.
 * Singleton que combina el índice liviano con la carga lazy del contenido.
 *
 * FLUJO:
 *   1. Al arrancar la app → build() escanea rutas y construye el índice (~2MB RAM)
 *   2. Cuando el usuario necesita el detalle de algo → load(entry) lee ese JSON
 *   3. Los JSONs leídos se cachean para no releerlos del disco
 *
 * USO DESDE UN CONTROLLER:
 *   CompendiumService cs = CompendiumService.getInstance();
 *   List<CompendiumEntry> feats = cs.findClassFeats("fighter", 4);
 *   JsonNode featDetail = cs.load(feats.get(0));
 *   String desc = featDetail.path("system").path("description").path("value").asText();
 */
public class CompendiumService {

    private static CompendiumService instance;

    private final CompendiumIndex index = new CompendiumIndex();

    // Caché de JSONs completos ya leídos: resourcePath → JsonNode
    private final Map<String, JsonNode> cache = new LinkedHashMap<>(256, 0.75f, true) {
        // LRU: máximo 500 JSONs en caché al mismo tiempo
        // Si el usuario navega mucho, los más viejos se descartan automáticamente
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, JsonNode> eldest) {
            return size() > 500;
        }
    };

    private CompendiumService() {}

    public static CompendiumService getInstance() {
        if (instance == null) {
            instance = new CompendiumService();
        }
        return instance;
    }

    // ── Inicialización ────────────────────────────────────────

    /**
     * Construye el índice. Llamar UNA vez al arrancar la app,
     * idealmente en un hilo de fondo para no bloquear la UI.
     *
     * Ejemplo de uso en PF2Application.java:
     *   Thread indexThread = new Thread(() -> CompendiumService.getInstance().initialize());
     *   indexThread.setDaemon(true);
     *   indexThread.start();
     */
    public void initialize() {
        index.build();
    }

    public boolean isReady() {
        return index.isBuilt();
    }

    public int totalEntries() {
        return index.size();
    }

    // ── Carga lazy de contenido completo ─────────────────────

    /**
     * Carga el JSON completo de una entrada del compendio.
     * Si ya fue leído antes, lo devuelve desde caché.
     *
     * @return JsonNode con el contenido completo, o JsonNode vacío si falla
     */
    public JsonNode load(CompendiumEntry entry) {
        return cache.computeIfAbsent(entry.getResourcePath(), path -> {
            try (InputStream is = getClass().getClassLoader().getResourceAsStream(path)) {
                if (is == null) return JsonMapper.getInstance().readTree("{}");
                return JsonMapper.getInstance().readTree(is);
            } catch (IOException e) {
                System.err.println("[CompendiumService] Error leyendo: " + path);
                try { return JsonMapper.getInstance().readTree("{}"); }
                catch (IOException ex) { return null; }
            }
        });
    }

    /**
     * Carga por ID directamente.
     * @return Optional vacío si el ID no existe en el índice
     */
    public Optional<JsonNode> loadById(String id) {
        return index.findById(id).map(this::load);
    }

    // ── Accesos al índice ─────────────────────────────────────

    public List<CompendiumEntry> getAllClasses() {
        return index.findByCategory(Category.CLASS);
    }

    public List<CompendiumEntry> getAllAncestries() {
        return index.findByCategory(Category.ANCESTRY);
    }

    public List<CompendiumEntry> getAllBackgrounds() {
        return index.findByCategory(Category.BACKGROUND);
    }

    public List<CompendiumEntry> getAllHeritages() {
        return index.findByCategory(Category.HERITAGE);
    }

    public List<CompendiumEntry> getAllConditions() {
        return index.findByCategory(Category.CONDITION);
    }

    public List<CompendiumEntry> getAllDeities() {
        return index.findByCategory(Category.DEITY);
    }

    /**
     * Feats de clase disponibles para un personaje.
     * @param className  nombre de la clase (ej: "fighter")
     * @param maxLevel   nivel máximo del personaje actual (-1 = todos)
     */
    public List<CompendiumEntry> getClassFeats(String className, int maxLevel) {
        return index.findClassFeats(className, maxLevel);
    }

    public List<CompendiumEntry> getAncestryFeats() {
        return index.findByCategory(Category.FEAT_ANCESTRY);
    }

    public List<CompendiumEntry> getGeneralFeats() {
        return index.findByCategory(Category.FEAT_GENERAL);
    }

    public List<CompendiumEntry> getSkillFeats() {
        return index.findByCategory(Category.FEAT_SKILL);
    }

    public List<CompendiumEntry> getSpells() {
        return index.findByCategory(Category.SPELL);
    }

    public List<CompendiumEntry> getFocusSpells() {
        return index.findByCategory(Category.FOCUS_SPELL);
    }

    /** Equipment filtrado por tipo: "weapon", "armor", "shield", "backpack", etc. */
    public List<CompendiumEntry> getEquipmentByType(String type) {
        return index.findEquipmentByType(type);
    }

    /** Búsqueda por texto en una categoría. Devuelve máx 50 resultados. */
    public List<CompendiumEntry> search(String query, Category category) {
        return index.search(query, category);
    }

    /** Búsqueda global en todo el compendio */
    public List<CompendiumEntry> searchAll(String query) {
        return index.search(query, null);
    }

    // ── Helpers para leer campos comunes del JSON cargado ─────

    /**
     * Dado un entry de clase, devuelve los datos relevantes para la hoja:
     * HP por nivel, proficiencias de saves, habilidad clave, etc.
     */
    public ClassSummary loadClassSummary(CompendiumEntry classEntry) {
        JsonNode root = load(classEntry);
        JsonNode sys  = root.path("system");

        ClassSummary s = new ClassSummary();
        s.name        = classEntry.getName();
        s.hpPerLevel  = sys.path("hp").asInt(8);
        s.perception  = sys.path("perception").asInt(1);
        s.spellcasting = sys.path("spellcasting").asInt(0);

        // Habilidad clave: puede ser una lista ["str","dex"]
        JsonNode keyAbility = sys.path("keyAbility").path("value");
        if (keyAbility.isArray()) {
            keyAbility.forEach(n -> s.keyAbilities.add(n.asText()));
        }

        // Proficiencias de saves (1=T, 2=E)
        JsonNode saves = sys.path("savingThrows");
        s.saveProficiencies.put("fortitude", saves.path("fortitude").asInt(1));
        s.saveProficiencies.put("reflex",    saves.path("reflex").asInt(1));
        s.saveProficiencies.put("will",      saves.path("will").asInt(1));

        // Skills extra que concede la clase (más INT mod)
        s.additionalSkills = sys.path("trainedSkills").path("additional").asInt(0);

        return s;
    }

    /** Resumen de los datos de clase relevantes para la hoja */
    public static class ClassSummary {
        public String name = "";
        public int hpPerLevel = 8;
        public int perception = 1;
        public int spellcasting = 0;
        public int additionalSkills = 0;
        public List<String> keyAbilities = new ArrayList<>();
        public Map<String, Integer> saveProficiencies = new HashMap<>();
    }
}