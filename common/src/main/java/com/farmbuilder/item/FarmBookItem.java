package com.farmbuilder.item;

import com.farmbuilder.Platform;
import com.farmbuilder.block.FarmBuilderBlockEntity;
import com.farmbuilder.farm.FarmEntities;
import com.farmbuilder.farm.FarmPlan;
import com.farmbuilder.farm.FarmTemplate;
import com.farmbuilder.farm.FarmTemplates;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Libro de granjas.
 * Clic derecho al aire: menú con todas las granjas y tamaños (producción, materiales, mobs); la elegida se guarda aquí.
 * Clic derecho en un constructor de granjas: le asigna la granja elegida, que crece hacia donde miras.
 * Agachado + clic derecho en un constructor: información y contorno de la granja con partículas.
 */
public class FarmBookItem extends Item {
    private static final String TYPE_KEY = "FarmType", SIZE_KEY = "FarmSize";

    public FarmBookItem(Properties properties) {
        super(properties);
    }

    /** Plantilla elegida en este libro, o null si aún no se ha elegido ninguna. */
    @Nullable
    public static String selectedTemplate(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag tag = data.copyTag();
        FarmTemplates.FarmType type = FarmTemplates.type(tag.getString(TYPE_KEY));
        if (type == null || !type.sizes().contains(tag.getString(SIZE_KEY))) return null;
        return FarmTemplates.templateId(type.id(), tag.getString(SIZE_KEY));
    }

    public static void select(ItemStack stack, String farmType, String size) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putString(TYPE_KEY, farmType);
            tag.putString(SIZE_KEY, size);
        });
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) Platform.openFarmBook.accept(stack);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (player == null || !(level.getBlockEntity(ctx.getClickedPos()) instanceof FarmBuilderBlockEntity builder)) {
            // Fuera de un constructor el libro se abre igual.
            if (level.isClientSide) Platform.openFarmBook.accept(ctx.getItemInHand());
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        String id = selectedTemplate(ctx.getItemInHand());
        if (id == null) {
            player.displayClientMessage(Component.translatable("farmbuilder.msg.choose_first").withStyle(ChatFormatting.YELLOW), false);
            return InteractionResult.FAIL;
        }
        FarmTemplate template = FarmTemplates.get(id);
        if (template == null) { // granja de un datapack que ya no está
            player.displayClientMessage(Component.translatable("farmbuilder.msg.choose_first").withStyle(ChatFormatting.YELLOW), false);
            return InteractionResult.FAIL;
        }
        Direction facing = ctx.getHorizontalDirection();
        BlockPos builderPos = ctx.getClickedPos();

        if (player.isShiftKeyDown()) {
            showInfo(player, id, template);
            if (player instanceof ServerPlayer sp && level instanceof ServerLevel sl) outline(sl, sp, template, builderPos, facing);
            return InteractionResult.SUCCESS;
        }
        if (builder.isStarted()) {
            player.displayClientMessage(Component.translatable("farmbuilder.msg.already_building").withStyle(ChatFormatting.RED), false);
            return InteractionResult.FAIL;
        }
        BlockPos obstruction = FarmPlan.findObstruction(level, template, builderPos, facing);
        if (obstruction != null) {
            player.displayClientMessage(Component.translatable("farmbuilder.msg.obstructed",
                    obstruction.getX(), obstruction.getY(), obstruction.getZ()).withStyle(ChatFormatting.RED), false);
            if (player instanceof ServerPlayer sp && level instanceof ServerLevel sl) outline(sl, sp, template, builderPos, facing);
            return InteractionResult.FAIL;
        }
        boolean creative = player.getAbilities().instabuild;
        builder.configure(id, facing, creative);
        player.displayClientMessage(Component.translatable(creative ? "farmbuilder.msg.placed_creative" : "farmbuilder.msg.placed",
                FarmTemplates.displayName(id)).withStyle(ChatFormatting.GREEN), false);
        String dimension = FarmTemplates.type(FarmTemplates.typeOf(id)).dimension();
        if (!level.dimension().location().getPath().equals(dimension.equals("overworld") ? "overworld" : "the_" + dimension)) {
            player.displayClientMessage(Component.translatable("farmbuilder.msg.wrong_dimension." + dimension).withStyle(ChatFormatting.YELLOW), false);
        }
        return InteractionResult.CONSUME;
    }

    private static void showInfo(Player player, String id, FarmTemplate t) {
        player.displayClientMessage(Component.translatable("farmbuilder.msg.info", FarmTemplates.displayName(id), t.sizeX(), t.sizeY(), t.sizeZ())
                .withStyle(ChatFormatting.GOLD), false);
        player.displayClientMessage(Component.translatable("farmbuilder.msg.rate", FarmTemplates.rate(id))
                .withStyle(ChatFormatting.AQUA), false);
        for (Map.Entry<Item, Integer> e : FarmPlan.billOfMaterials(t).entrySet()) {
            player.displayClientMessage(Component.translatable("farmbuilder.msg.material", e.getValue(), new ItemStack(e.getKey()).getHoverName()), false);
        }
        for (Map.Entry<FarmTemplate.EntityKind, Integer> e : FarmPlan.mobsNeeded(t).entrySet()) {
            player.displayClientMessage(Component.translatable("farmbuilder.msg.mob", e.getValue(), FarmEntities.describe(e.getKey()),
                    FarmEntities.CAPTURE_RADIUS).withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
    }

    /** Dibuja las 12 aristas de la caja de la granja (solo las ve quien usa el libro). */
    private static void outline(ServerLevel level, ServerPlayer player, FarmTemplate t, BlockPos builderPos, Direction facing) {
        BlockPos[] box = FarmPlan.worldBounds(t, builderPos, facing);
        double x0 = box[0].getX(), y0 = box[0].getY(), z0 = box[0].getZ();
        double x1 = box[1].getX() + 1, y1 = box[1].getY() + 1, z1 = box[1].getZ() + 1;
        double step = Math.max(0.5, Math.max(x1 - x0, Math.max(y1 - y0, z1 - z0)) / 64.0);
        for (double x = x0; x <= x1; x += step)
            for (double[] c : new double[][]{{y0, z0}, {y1, z0}, {y0, z1}, {y1, z1}}) particle(level, player, x, c[0], c[1]);
        for (double y = y0; y <= y1; y += step)
            for (double[] c : new double[][]{{x0, z0}, {x1, z0}, {x0, z1}, {x1, z1}}) particle(level, player, c[0], y, c[1]);
        for (double z = z0; z <= z1; z += step)
            for (double[] c : new double[][]{{x0, y0}, {x1, y0}, {x0, y1}, {x1, y1}}) particle(level, player, c[0], c[1], z);
    }

    private static void particle(ServerLevel level, ServerPlayer player, double x, double y, double z) {
        level.sendParticles(player, ParticleTypes.HAPPY_VILLAGER, true, x, y, z, 1, 0, 0, 0, 0);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String id = selectedTemplate(stack);
        if (id != null) {
            tooltip.add(Component.translatable("farmbuilder.tooltip.selected", FarmTemplates.displayName(id)).withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("farmbuilder.tooltip.rate", FarmTemplates.rate(id)).withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.translatable("farmbuilder.tooltip.none_selected").withStyle(ChatFormatting.YELLOW));
        }
        tooltip.add(Component.translatable("farmbuilder.tooltip.book.open").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("farmbuilder.tooltip.book.assign").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("farmbuilder.tooltip.book.info").withStyle(ChatFormatting.GRAY));
    }
}
