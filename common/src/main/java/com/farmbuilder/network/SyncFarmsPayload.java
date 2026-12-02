package com.farmbuilder.network;

import com.farmbuilder.FarmBuilder;
import com.farmbuilder.farm.FarmJson;
import com.farmbuilder.farm.FarmTemplates;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Del servidor al cliente: las granjas de datapacks (id + JSON). Se manda siempre al entrar y tras /reload, aunque esté
 * vacío, para que el cliente olvide las de otro servidor. El cliente las vuelve a validar con el mismo lector.
 */
public record SyncFarmsPayload(List<Entry> farms) implements CustomPacketPayload {
    /** Por debajo del límite de 1 MiB de un paquete del servidor. */
    public static final int MAX_TOTAL_CHARS = 600_000;
    private static final int MAX_FARMS = 256;

    public record Entry(String id, String json) {
        static final StreamCodec<ByteBuf, Entry> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(256), Entry::id,
                ByteBufCodecs.stringUtf8(MAX_TOTAL_CHARS), Entry::json,
                Entry::new);
    }

    public static final Type<SyncFarmsPayload> TYPE = new Type<>(FarmBuilder.id("sync_farms"));
    public static final StreamCodec<ByteBuf, SyncFarmsPayload> CODEC = StreamCodec.composite(
            Entry.CODEC.apply(ByteBufCodecs.list(MAX_FARMS)), SyncFarmsPayload::farms,
            SyncFarmsPayload::new);

    public static SyncFarmsPayload of(Map<String, String> farms) {
        List<Entry> list = new ArrayList<>();
        farms.forEach((id, json) -> { if (list.size() < MAX_FARMS) list.add(new Entry(id, json)); });
        return new SyncFarmsPayload(List.copyOf(list));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** En el cliente: sustituye las granjas de datapacks por las del servidor. */
    public static void handle(SyncFarmsPayload payload) {
        Map<String, JsonObject> sources = new LinkedHashMap<>();
        List<String> errors = new ArrayList<>();
        for (Entry e : payload.farms()) {
            try {
                sources.put(e.id(), JsonParser.parseString(e.json()).getAsJsonObject());
            } catch (RuntimeException ex) {
                errors.add(e.id() + ": " + ex.getMessage());
            }
        }
        FarmTemplates.setCustom(FarmJson.parseAll(sources, errors));
        errors.forEach(err -> FarmBuilder.LOGGER.warn("[Farm Builder] granja del servidor no válida: {}", err));
    }
}
