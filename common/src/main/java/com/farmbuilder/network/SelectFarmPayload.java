package com.farmbuilder.network;

import com.farmbuilder.FarmBuilder;
import com.farmbuilder.farm.FarmTemplates;
import com.farmbuilder.item.FarmBookItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** Del cliente al servidor: la granja y el tamaño elegidos en el menú del libro de granjas. */
public record SelectFarmPayload(String farmType, String size) implements CustomPacketPayload {
    public static final Type<SelectFarmPayload> TYPE = new Type<>(FarmBuilder.id("select_farm"));
    public static final StreamCodec<ByteBuf, SelectFarmPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SelectFarmPayload::farmType,
            ByteBufCodecs.STRING_UTF8, SelectFarmPayload::size,
            SelectFarmPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** En el hilo del servidor: guarda la elección en el libro que el jugador tiene en la mano. */
    public static void handle(ServerPlayer player, SelectFarmPayload payload) {
        FarmTemplates.FarmType type = FarmTemplates.type(payload.farmType());
        if (type == null || !type.sizes().contains(payload.size())) return; // nunca nos fiamos del cliente
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof FarmBookItem) {
                FarmBookItem.select(stack, payload.farmType(), payload.size());
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("farmbuilder.msg.selected",
                        FarmTemplates.displayName(FarmTemplates.templateId(payload.farmType(), payload.size()))), true);
                return;
            }
        }
    }
}
