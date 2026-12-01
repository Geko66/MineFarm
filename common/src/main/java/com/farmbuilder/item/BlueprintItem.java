package com.farmbuilder.item;

import com.farmbuilder.ModContent;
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
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.Map;

/**
 * Plano de un tipo de granja.
 * Clic derecho al aire: cambia el tamaño (pequeña / mediana / grande).
 * Clic derecho en un bloque: coloca el constructor ahí (la granja se extiende hacia donde miras).
 * Agachado + clic derecho en un bloque: tamaño, ritmo estimado, materiales, mobs y contorno con partículas.
 */
public class BlueprintItem extends Item {
    private static final String SIZE_KEY = "FarmSize";
    private final String farmType;

    public BlueprintItem(String farmType, Properties properties) {
        super(properties);
        this.farmType = farmType;
    }

    public String farmType() {
        return farmType;
    }

    /** Tamaño elegido en este plano (o el primero disponible). */
    public String size(ItemStack stack) {
        FarmTemplates.FarmType type = FarmTemplates.type(farmType);
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        String size = data == null ? "" : data.copyTag().getString(SIZE_KEY);
        return type.sizes().contains(size) ? size : type.defaultSize();
    }

    public String templateId(ItemStack stack) {
        return FarmTemplates.templateId(farmType, size(stack));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        FarmTemplates.FarmType type = FarmTemplates.type(farmType);
        if (type.sizes().size() > 1) {
            if (!level.isClientSide) {
                List<String> sizes = type.sizes();
                String next = sizes.get((sizes.indexOf(size(stack)) + 1) % sizes.size());
                CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(SIZE_KEY, next));
                String id = FarmTemplates.templateId(farmType, next);
                FarmTemplate t = FarmTemplates.get(id);
                player.displayClientMessage(Component.translatable("farmbuilder.msg.size", FarmTemplates.displayName(id),
                        t.sizeX(), t.sizeY(), t.sizeZ(), Component.translatable("farmbuilder.rate." + id)).withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        String id = templateId(ctx.getItemInHand());
        FarmTemplate template = FarmTemplates.get(id);
        if (player == null || template == null) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;

        Direction facing = ctx.getHorizontalDirection();
        BlockPos builderPos = ctx.getClickedPos();
        if (!level.getBlockState(builderPos).canBeReplaced()) builderPos = builderPos.relative(ctx.getClickedFace());

        if (player.isShiftKeyDown()) {
            showInfo(player, id, template);
            if (player instanceof ServerPlayer sp && level instanceof ServerLevel sl) outline(sl, sp, template, builderPos, facing);
            return InteractionResult.SUCCESS;
        }

        if (!level.getBlockState(builderPos).canBeReplaced()) {
            player.displayClientMessage(Component.translatable("farmbuilder.msg.no_space").withStyle(ChatFormatting.RED), false);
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
        if (!creative && !takeBuilder(player.getInventory())) {
            player.displayClientMessage(Component.translatable("farmbuilder.msg.need_builder").withStyle(ChatFormatting.RED), false);
            return InteractionResult.FAIL;
        }

        level.setBlock(builderPos, ModContent.FARM_BUILDER.defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(builderPos) instanceof FarmBuilderBlockEntity be) {
            be.configure(id, facing, creative);
        }
        player.displayClientMessage(Component.translatable(creative ? "farmbuilder.msg.placed_creative" : "farmbuilder.msg.placed",
                FarmTemplates.displayName(id)).withStyle(ChatFormatting.GREEN), false);
        String dimension = FarmTemplates.type(farmType).dimension();
        if (!level.dimension().location().getPath().equals(dimension.equals("overworld") ? "overworld" : "the_" + dimension)) {
            player.displayClientMessage(Component.translatable("farmbuilder.msg.wrong_dimension." + dimension).withStyle(ChatFormatting.YELLOW), false);
        }
        return InteractionResult.CONSUME;
    }

    private static boolean takeBuilder(Inventory inventory) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(ModContent.FARM_BUILDER_ITEM)) {
                inventory.removeItem(i, 1);
                return true;
            }
        }
        return false;
    }

    private void showInfo(Player player, String id, FarmTemplate t) {
        player.displayClientMessage(Component.translatable("farmbuilder.msg.info", FarmTemplates.displayName(id), t.sizeX(), t.sizeY(), t.sizeZ())
                .withStyle(ChatFormatting.GOLD), false);
        player.displayClientMessage(Component.translatable("farmbuilder.msg.rate", Component.translatable("farmbuilder.rate." + id))
                .withStyle(ChatFormatting.AQUA), false);
        player.displayClientMessage(Component.translatable("farmbuilder.where." + farmType).withStyle(ChatFormatting.GRAY), false);
        for (Map.Entry<Item, Integer> e : FarmPlan.billOfMaterials(t).entrySet()) {
            player.displayClientMessage(Component.translatable("farmbuilder.msg.material",
                    e.getValue(), new ItemStack(e.getKey()).getHoverName()), false);
        }
        for (Map.Entry<FarmTemplate.EntityKind, Integer> e : FarmPlan.mobsNeeded(t).entrySet()) {
            player.displayClientMessage(Component.translatable("farmbuilder.msg.mob", e.getValue(),
                    FarmEntities.describe(e.getKey()), FarmEntities.CAPTURE_RADIUS).withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
    }

    /** Dibuja las 12 aristas de la caja de la granja (solo las ve quien usa el plano). */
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
        String id = templateId(stack);
        tooltip.add(Component.translatable("farmbuilder.tooltip.size", Component.translatable("farmbuilder.size." + size(stack)))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("farmbuilder.tooltip.rate", Component.translatable("farmbuilder.rate." + id)).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("farmbuilder.where." + farmType).withStyle(ChatFormatting.DARK_GRAY));
        if (FarmTemplates.type(farmType).sizes().size() > 1) {
            tooltip.add(Component.translatable("farmbuilder.tooltip.blueprint.size").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("farmbuilder.tooltip.blueprint.use").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("farmbuilder.tooltip.blueprint.info").withStyle(ChatFormatting.GRAY));
    }
}
