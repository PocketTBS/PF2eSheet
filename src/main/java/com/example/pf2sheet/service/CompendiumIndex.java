package com.example.pf2sheet.service;

import com.example.pf2sheet.model.Compendium.CompendiumEntry;
import com.example.pf2sheet.model.Compendium.CompendiumEntry.Category;
import com.example.pf2sheet.util.JsonMapper;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Construye el índice del compendio al arrancar la app.
 *
 * Lee SOLO los campos _id, name, type y level de cada JSON
 * (los demás campos se ignoran) para construir un índice liviano
 * en memoria. El contenido completo de cada JSON se lee solo
 * cuando el usuario lo solicita explícitamente (lazy loading).
 *
 * Al terminar el escaneo tendrás ~14k entradas de ~150 bytes cada una
 * ≈ ~2MB en memoria total para el índice completo.
 */
public class CompendiumIndex {

    private static final String BASE = "data/pf2e";

    // Índice principal: id → entry
    private final Map<String, CompendiumEntry> byId = new HashMap<>();

    // Índices secundarios para búsqueda rápida
    private final Map<String, List<CompendiumEntry>> byName     = new HashMap<>();
    private final Map<Category, List<CompendiumEntry>> byCategory = new EnumMap<>(Category.class);

    // Para saber si ya está construido
    private boolean built = false;

    // ── Construcción del índice ───────────────────────────────

    /**
     * Escanea todos los archivos JSON y construye el índice.
     * Llamar UNA sola vez al inicio de la app.
     */
    public void build() {
        if (built) return;

        long start = System.currentTimeMillis();

        scanFolder("classes",          Category.CLASS,           null);
        scanFolder("class-features",   Category.CLASS_FEATURE,   null);
        scanFolder("ancestries",       Category.ANCESTRY,        null);
        scanFolder("ancestry-features",Category.ANCESTRY_FEATURE,null);
        scanFolder("heritages",        Category.HERITAGE,        null);
        scanFolder("backgrounds",      Category.BACKGROUND,      null);
        scanFolder("conditions",       Category.CONDITION,       null);
        scanFolder("deities",          Category.DEITY,           null);

        // Feats organizados por subcarpeta
        scanFolder("feats/ancestry",   Category.FEAT_ANCESTRY,   null);
        scanFolder("feats/general",    Category.FEAT_GENERAL,    null);
        scanFolder("feats/skill",      Category.FEAT_SKILL,      null);
        scanFolder("feats/archetype",  Category.FEAT_ARCHETYPE,  null);
        scanFolder("feats/miscellaneous", Category.FEAT_MISC,    null);
        scanFolder("feats/mythic",     Category.FEAT_MYTHIC,     null);
        scanFeatsByClass(); // feats/class/{clase}/level-{n}/

        // Hechizos
        scanFolder("spells/spells",    Category.SPELL,           null);
        scanFolder("spells/focus",     Category.FOCUS_SPELL,     null);
        scanFolder("spells/rituals",   Category.RITUAL,          null);

        // Equipment (todos los tipos juntos; el subtype viene del JSON)
        scanFolder("equipment",        Category.EQUIPMENT,       null);

        // Actions (basic + skill son las más importantes para la hoja)
        scanFolder("actions/basic",    Category.ACTION,          "basic");
        scanFolder("actions/skill",    Category.ACTION,          "skill");
        scanFolder("actions/class",    Category.ACTION,          "class");
        scanFolder("actions/ancestry", Category.ACTION,          "ancestry");
        scanFolder("actions/archetype",Category.ACTION,          "archetype");

        built = true;

        long ms = System.currentTimeMillis() - start;
        System.out.printf("[CompendiumIndex] Indexadas %d entradas en %dms%n", byId.size(), ms);
    }

    // ── Escaneo genérico ──────────────────────────────────────

    private void scanFolder(String relPath, Category category, String forcedSubtype) {
        String fullPath = BASE + "/" + relPath;
        try {
            List<Path> jsonFiles = listJsonFiles(fullPath);
            for (Path file : jsonFiles) {
                String resourcePath = fullPath + "/" + file.getFileName();
                indexFile(resourcePath, category, forcedSubtype);
            }
        } catch (Exception e) {
            System.err.println("[CompendiumIndex] No se pudo escanear: " + fullPath + " → " + e.getMessage());
        }
    }

    /**
     * Los feats de clase tienen una estructura anidada:
     * feats/class/{nombre-clase}/level-{n}/{feat}.json
     * El subtype del feat es el nombre de la clase.
     */
    private void scanFeatsByClass() {
        String base = BASE + "/feats/class";
        try {
            List<Path> classDirs = listSubdirectories(base);
            for (Path classDir : classDirs) {
                String className = classDir.getFileName().toString();
                // Cada subdirectorio es level-1, level-2, etc.
                List<Path> levelDirs = listSubdirectories(base + "/" + className);
                for (Path levelDir : levelDirs) {
                    String levelName = levelDir.getFileName().toString();
                    String subPath = base + "/" + className + "/" + levelName;
                    List<Path> jsonFiles = listJsonFiles(subPath);
                    for (Path file : jsonFiles) {
                        String resourcePath = subPath + "/" + file.getFileName();
                        indexFile(resourcePath, Category.FEAT_CLASS, className);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[CompendiumIndex] Error escaneando feats/class: " + e.getMessage());
        }
    }

    /**
     * Lee SOLO los campos mínimos del JSON para construir la entrada del índice.
     * No deserializa el objeto completo — solo _id, name, type, y level si existe.
     */
    private void indexFile(String resourcePath, Category category, String subtype) {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) return;

            JsonNode root = JsonMapper.getInstance().readTree(is);

            String id   = JsonMapper.getText(root, "_id");
            String name = JsonMapper.getText(root, "name");

            if (id.isEmpty() || name.isEmpty()) return;

            // Nivel del item (feats, spells, equipment tienen level)
            int level = JsonMapper.getInt(root, -1, "system", "level", "value");

            // Para equipment, el subtype es el type del JSON (weapon, armor, etc.)
            String finalSubtype = subtype;
            if (category == Category.EQUIPMENT && subtype == null) {
                finalSubtype = JsonMapper.getText(root, "type");
            }

            CompendiumEntry entry = new CompendiumEntry(
                    id, name, category, resourcePath, level, finalSubtype
            );

            register(entry);

        } catch (IOException e) {
            // Silencioso — algunos _folders.json están vacíos
        }
    }

    private void register(CompendiumEntry entry) {
        byId.put(entry.getId(), entry);

        byName.computeIfAbsent(entry.getSlug(), k -> new ArrayList<>()).add(entry);

        byCategory.computeIfAbsent(entry.getCategory(), k -> new ArrayList<>()).add(entry);
    }

    // ── Consultas ─────────────────────────────────────────────

    public Optional<CompendiumEntry> findById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    public List<CompendiumEntry> findByName(String name) {
        String slug = name.toLowerCase().trim().replaceAll("\\s+", "-");
        return byName.getOrDefault(slug, Collections.emptyList());
    }

    public List<CompendiumEntry> findByCategory(Category category) {
        return byCategory.getOrDefault(category, Collections.emptyList());
    }

    /**
     * Busca feats de una clase específica, opcionalmente filtrado por nivel máximo.
     * Ej: findClassFeats("fighter", 4) → feats de Fighter de nivel 1 a 4
     */
    public List<CompendiumEntry> findClassFeats(String className, int maxLevel) {
        return findByCategory(Category.FEAT_CLASS).stream()
                .filter(e -> e.getSubtype().equalsIgnoreCase(className))
                .filter(e -> maxLevel < 0 || e.getLevel() <= maxLevel)
                .sorted(Comparator.comparingInt(CompendiumEntry::getLevel))
                .collect(Collectors.toList());
    }

    /**
     * Busca equipment por tipo.
     * Tipos válidos: "weapon", "armor", "shield", "backpack", "consumable", etc.
     */
    public List<CompendiumEntry> findEquipmentByType(String type) {
        return findByCategory(Category.EQUIPMENT).stream()
                .filter(e -> e.getSubtype().equalsIgnoreCase(type))
                .sorted(Comparator.comparing(CompendiumEntry::getName))
                .collect(Collectors.toList());
    }

    /**
     * Búsqueda por texto parcial en el nombre.
     * Ej: search("slice", FEAT_CLASS) → "Double Slice", "Dual Slice"…
     */
    public List<CompendiumEntry> search(String query, Category category) {
        String q = query.toLowerCase().trim();
        Stream<CompendiumEntry> stream = category != null
                ? findByCategory(category).stream()
                : byId.values().stream();

        return stream
                .filter(e -> e.getSlug().contains(q) || e.getName().toLowerCase().contains(q))
                .sorted(Comparator.comparing(CompendiumEntry::getName))
                .limit(50) // máximo 50 resultados para no saturar la UI
                .collect(Collectors.toList());
    }

    public int size() { return byId.size(); }
    public boolean isBuilt() { return built; }

    // ── Utilidades de filesystem ──────────────────────────────

    private List<Path> listJsonFiles(String resourceFolder) throws IOException, URISyntaxException {
        return listEntries(resourceFolder, false);
    }

    private List<Path> listSubdirectories(String resourceFolder) throws IOException, URISyntaxException {
        return listEntries(resourceFolder, true);
    }

    private List<Path> listEntries(String resourceFolder, boolean dirsOnly)
            throws IOException, URISyntaxException {

        URL url = getClass().getClassLoader().getResource(resourceFolder);
        if (url == null) return Collections.emptyList();

        // Soporte para ejecutar tanto desde IDE (file://) como desde JAR
        URI uri = url.toURI();
        Path folderPath;

        if ("jar".equals(uri.getScheme())) {
            // Dentro de un JAR: necesitamos abrir el FileSystem del JAR
            try {
                FileSystem fs = FileSystems.getFileSystem(URI.create("jar:" + uri.toString().split("!")[0] + "!/"));
                folderPath = fs.getPath(resourceFolder);
            } catch (FileSystemNotFoundException e) {
                FileSystem fs = FileSystems.newFileSystem(uri, Collections.emptyMap());
                folderPath = fs.getPath(resourceFolder);
            }
        } else {
            folderPath = Paths.get(uri);
        }

        try (Stream<Path> entries = Files.list(folderPath)) {
            return entries
                    .filter(p -> dirsOnly
                            ? Files.isDirectory(p)
                            : p.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .collect(Collectors.toList());
        }
    }
}