package com.farmbuilder;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/**
 * Lo poco que depende del cargador o del cliente. Cada cargador lo rellena en su inicio (el cliente, solo en el cliente).
 * En un servidor dedicado los ganchos del cliente se quedan sin hacer nada.
 */
public final class Platform {
    /** Envía un paquete del cliente al servidor. */
    public static Consumer<CustomPacketPayload> sendToServer = payload -> {};
    /** Abre el menú del libro de granjas (cliente). */
    public static Consumer<ItemStack> openFarmBook = stack -> {};

    private Platform() {}
}
