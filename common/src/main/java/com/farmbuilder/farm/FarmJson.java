package com.farmbuilder.farm;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Lee una granja de datapack ({@code data/<espacio>/farmbuilder/farms/<nombre>.json}). Formato:
 * <pre>
 * {
 *   "name": "Caña manual",                 // obligatorio
 *   "where": "Cualquier bioma",            // opcional
 *   "dimension": "overworld",              // overworld | nether | end (por defecto overworld)
 *   "sizes": {                             // al menos uno de small, medium, large
 *     "small": {
 *       "rate": "~120 cañas/h",            // opcional
 *       "origin": [-1, 0, 0],              // opcional: posición local del primer carácter de la primera capa
 *       "palette": { "#": "minecraft:glass", "H": "minecraft:hopper[facing=east]" },
 *       "layers": [ ["###", "#H#"], ... ], // de abajo arriba; cada fila es una z (hacia delante), cada carácter una x (a la derecha)
 *       "entities": [ { "pos": [1, 1, 1], "kind": "villager" } ]  // opcional; pos en las mismas coordenadas que las capas
 *     }
 *   }
 * }
 * </pre>
 * El constructor queda delante de la fila 0, en la columna 0 (más el origen). "." y " " son aire (se despeja).
 * Los bloques se escriben mirando al norte y se giran con la granja.
 */
public final class FarmJson {
    /** Límites para que un datapack no pueda pedir una obra desmesurada. */
    public static final int MAX_SIDE = 96, MAX_BLOCKS = 120_000;
    private static final Set<String> DIMENSIONS = Set.of("overworld", "nether", "end");

    private FarmJson() {}

    public static FarmTemplates.FarmType parse(String id, JsonObject json) {
        String name = string(json, "name", null);
        if (name.isBlank()) throw new IllegalArgumentException("\"name\" está vacío");
        String where = string(json, "where", "");
        String dimension = string(json, "dimension", "overworld").toLowerCase(Locale.ROOT);
        if (!DIMENSIONS.contains(dimension)) throw new IllegalArgumentException("dimensión desconocida: " + dimension);
        if (!json.has("sizes") || !json.get("sizes").isJsonObject()) throw new IllegalArgumentException("falta \"sizes\"");
        JsonObject sizes = json.getAsJsonObject("sizes");

        Map<String, FarmTemplate> templates = new LinkedHashMap<>();
        Map<String, String> rates = new LinkedHashMap<>();
        for (String size : FarmTemplates.SIZES) { // siempre en orden pequeña, mediana, grande
            if (!sizes.has(size)) continue;
            JsonObject s = object(sizes.get(size), "sizes." + size);
            try {
                templates.put(size, template(FarmTemplates.templateId(id, size), s));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(size + ": " + e.getMessage());
            }
            rates.put(size, string(s, "rate", ""));
        }
        for (String key : sizes.keySet()) {
            if (!FarmTemplates.SIZES.contains(key)) throw new IllegalArgumentException("tamaño desconocido: " + key + " (small, medium, large)");
        }
        if (templates.isEmpty()) throw new IllegalArgumentException("\"sizes\" no tiene ningún tamaño");
        return new FarmTemplates.FarmType(id, List.copyOf(templates.keySet()), dimension, templates::get,
                new FarmTemplates.CustomInfo(name, where, Map.copyOf(rates)));
    }

    private static FarmTemplate template(String templateId, JsonObject s) {
        int[] origin = {0, 0, 0};
        if (s.has("origin")) origin = ints(s.get("origin"), "origin");

        Map<Character, BlockState> palette = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> e : object(s.get("palette"), "palette").entrySet()) {
            if (e.getKey().length() != 1) throw new IllegalArgumentException("la paleta usa un carácter por bloque: \"" + e.getKey() + "\"");
            char c = e.getKey().charAt(0);
            if (c == '.' || c == ' ') throw new IllegalArgumentException("\".\" y \" \" están reservados para el aire");
            palette.put(c, block(e.getValue().getAsString()));
        }

        if (!s.has("layers") || !s.get("layers").isJsonArray()) throw new IllegalArgumentException("falta \"layers\"");
        JsonArray layers = s.getAsJsonArray("layers");
        if (layers.isEmpty() || layers.size() > MAX_SIDE) throw new IllegalArgumentException("de 1 a " + MAX_SIDE + " capas");
        FarmTemplate.Builder b = FarmTemplate.builder(templateId);
        int solid = 0;
        for (int y = 0; y < layers.size(); y++) {
            JsonArray rows = layers.get(y).getAsJsonArray();
            if (rows.size() > MAX_SIDE) throw new IllegalArgumentException("capa " + y + ": más de " + MAX_SIDE + " filas");
            for (int z = 0; z < rows.size(); z++) {
                String row = rows.get(z).getAsString();
                if (row.length() > MAX_SIDE) throw new IllegalArgumentException("capa " + y + ", fila " + z + ": más de " + MAX_SIDE + " columnas");
                for (int x = 0; x < row.length(); x++) {
                    char c = row.charAt(x);
                    int lx = x + origin[0], ly = y + origin[1], lz = z + origin[2];
                    if (c == '.' || c == ' ') {
                        b.air(lx, ly, lz, lx, ly, lz);
                        continue;
                    }
                    BlockState state = palette.get(c);
                    if (state == null) throw new IllegalArgumentException("capa " + y + ", fila " + z + ": \"" + c + "\" no está en la paleta");
                    if (state.isAir()) b.air(lx, ly, lz, lx, ly, lz);
                    else b.set(lx, ly, lz, state);
                    if (!state.isAir() && ++solid > MAX_BLOCKS) throw new IllegalArgumentException("más de " + MAX_BLOCKS + " bloques");
                }
            }
        }
        if (s.has("entities")) {
            for (JsonElement el : s.getAsJsonArray("entities")) {
                JsonObject o = object(el, "entities[]");
                int[] p = ints(o.get("pos"), "entities[].pos");
                FarmTemplate.EntityKind kind;
                try {
                    kind = FarmTemplate.EntityKind.valueOf(string(o, "kind", null).toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException("tipo de mob desconocido: " + o.get("kind"));
                }
                b.entity(p[0] + origin[0], p[1] + origin[1], p[2] + origin[2], kind);
            }
        }
        FarmTemplate t = b.build();
        if (t.blocks().isEmpty()) throw new IllegalArgumentException("no tiene ningún bloque");
        if (t.sizeX() > MAX_SIDE || t.sizeY() > MAX_SIDE || t.sizeZ() > MAX_SIDE) {
            throw new IllegalArgumentException("mide más de " + MAX_SIDE + " bloques por lado");
        }
        // El constructor está en (0, 0, -1): la granja no puede ocupar su sitio ni quedar detrás de él.
        if (t.min().getZ() < 0) throw new IllegalArgumentException("ninguna fila puede quedar detrás del constructor (z < 0)");
        return t;
    }

    /** Bloque de la paleta. Se rechazan los que no se pueden romper (bedrock, bloques de comandos, barreras...) y los generadores. */
    static BlockState block(String text) {
        BlockState state;
        try {
            state = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false).blockState();
        } catch (CommandSyntaxException e) {
            throw new IllegalArgumentException("bloque no válido \"" + text + "\": " + e.getMessage());
        }
        if (state.getBlock().defaultDestroyTime() < 0 || state.is(Blocks.SPAWNER) || state.is(Blocks.TRIAL_SPAWNER)
                || state.is(Blocks.VAULT) || state.is(Blocks.REINFORCED_DEEPSLATE)) {
            throw new IllegalArgumentException("bloque no permitido: " + text);
        }
        return state;
    }

    private static JsonObject object(JsonElement el, String what) {
        if (el == null || !el.isJsonObject()) throw new IllegalArgumentException("\"" + what + "\" debe ser un objeto");
        return el.getAsJsonObject();
    }

    private static String string(JsonObject o, String key, String fallback) {
        if (!o.has(key)) {
            if (fallback == null) throw new IllegalArgumentException("falta \"" + key + "\"");
            return fallback;
        }
        return o.get(key).getAsString();
    }

    private static int[] ints(JsonElement el, String what) {
        if (el == null || !el.isJsonArray() || el.getAsJsonArray().size() != 3) {
            throw new IllegalArgumentException("\"" + what + "\" debe ser [x, y, z]");
        }
        JsonArray a = el.getAsJsonArray();
        int[] r = new int[3];
        for (int i = 0; i < 3; i++) {
            r[i] = a.get(i).getAsInt();
            if (Math.abs(r[i]) > MAX_SIDE) throw new IllegalArgumentException("\"" + what + "\" fuera de rango");
        }
        return r;
    }

    /** Lee varias granjas; las que tienen errores se descartan y se devuelven en {@code errors}. */
    public static List<FarmTemplates.FarmType> parseAll(Map<String, JsonObject> sources, List<String> errors) {
        List<FarmTemplates.FarmType> out = new ArrayList<>();
        for (Map.Entry<String, JsonObject> e : sources.entrySet()) {
            try {
                out.add(parse(e.getKey(), e.getValue()));
            } catch (RuntimeException ex) { // IllegalArgumentException, o JSON con tipos equivocados
                errors.add(e.getKey() + ": " + ex.getMessage());
            }
        }
        return out;
    }
}
