package com.farmbuilder.farm;

import com.farmbuilder.FarmBuilder;
import com.farmbuilder.network.SyncFarmsPayload;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Lee las granjas de los datapacks (carpeta farmbuilder/farms de cada espacio de nombres) en cada carga o /reload.
 * Las válidas se añaden al catálogo y se guardan en texto para mandarlas a los clientes (el menú del libro y la vista
 * previa las necesitan); las que tienen errores se avisan en el registro y se ignoran.
 */
public class FarmDataLoader extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "farmbuilder/farms";
    private static final Gson GSON = new Gson();
    private static volatile SyncFarmsPayload lastSync = new SyncFarmsPayload(List.of());

    public FarmDataLoader() {
        super(GSON, DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, JsonObject> sources = new TreeMap<>(); // orden estable para el menú
        List<String> errors = new ArrayList<>();
        files.forEach((rl, el) -> {
            if (el.isJsonObject()) sources.put(rl.toString(), el.getAsJsonObject());
            else errors.add(rl + ": no es un objeto JSON");
        });
        List<FarmTemplates.FarmType> types = FarmJson.parseAll(sources, errors);
        Map<String, String> valid = new LinkedHashMap<>();
        List<FarmTemplates.FarmType> kept = new ArrayList<>();
        int chars = 0;
        for (FarmTemplates.FarmType t : types) {
            String text = GSON.toJson(sources.get(t.id()));
            if (chars + text.length() > SyncFarmsPayload.MAX_TOTAL_CHARS) {
                errors.add(t.id() + ": no cabe en el paquete para los clientes (demasiadas granjas o muy grandes)");
                continue;
            }
            chars += text.length();
            valid.put(t.id(), text);
            kept.add(t);
        }
        FarmTemplates.setCustom(kept);
        lastSync = SyncFarmsPayload.of(valid);
        errors.forEach(e -> FarmBuilder.LOGGER.warn("[Farm Builder] granja de datapack descartada: {}", e));
        if (!kept.isEmpty()) FarmBuilder.LOGGER.info("[Farm Builder] {} granja(s) de datapacks cargadas", kept.size());
    }

    /** Paquete con las granjas de datapacks actuales, para mandarlo al entrar un jugador o tras /reload. */
    public static SyncFarmsPayload syncPayload() {
        return lastSync;
    }
}
