package com.farmbuilder;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Constantes comunes del mod. Sin dependencias de ningún cargador. */
public final class FarmBuilder {
    public static final String MOD_ID = "farmbuilder";
    public static final Logger LOGGER = LoggerFactory.getLogger("FarmBuilder");

    private FarmBuilder() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
