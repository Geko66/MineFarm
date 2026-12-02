package com.farmbuilder.client;

import com.farmbuilder.block.FarmBuilderBlockEntity;
import com.farmbuilder.farm.FarmPlan;
import com.farmbuilder.farm.FarmTemplate;
import com.farmbuilder.farm.FarmTemplates;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Vista previa: dibuja en fantasma (translúcido y azulado) los bloques de la granja que aún faltan, y encima del
 * constructor un letrero con el estado de la obra. A medida que el minion construye, el fantasma se va "rellenando".
 */
public class BuilderRenderer implements BlockEntityRenderer<FarmBuilderBlockEntity> {
    private static final int MAX_GHOSTS = 6000;
    private static final float ALPHA = 0.42f;

    private record Ghost(BlockPos offset, BlockState state) {}

    private record Cache(String templateId, long time, int step, List<Ghost> ghosts) {}

    private final BlockRenderDispatcher blocks;
    private final Font font;
    private final Map<FarmBuilderBlockEntity, Cache> cache = new WeakHashMap<>();

    public BuilderRenderer(BlockEntityRendererProvider.Context ctx) {
        this.blocks = ctx.getBlockRenderDispatcher();
        this.font = ctx.getFont();
    }

    @Override
    public void render(FarmBuilderBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = be.getLevel();
        if (level == null) return;
        if (!be.hasFarm()) {
            label(be, pose, buffers);
            return;
        }

        Cache c = cache.get(be);
        long now = level.getGameTime();
        if (c == null || !c.templateId().equals(be.templateId()) || c.step() != be.currentStep() || now - c.time() > 20) {
            c = new Cache(be.templateId(), now, be.currentStep(), ghosts(be, level));
            cache.put(be, c);
        }
        MultiBufferSource ghostBuffers = renderType -> new GhostVertexConsumer(buffers.getBuffer(RenderType.translucent()), ALPHA);
        for (Ghost g : c.ghosts()) {
            pose.pushPose();
            pose.translate(g.offset().getX(), g.offset().getY(), g.offset().getZ());
            blocks.renderSingleBlock(g.state(), pose, ghostBuffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        label(be, pose, buffers); // al final: así los bloques fantasma no lo tapan
    }

    /** Bloques de la plantilla que aún no están puestos en el mundo, con su desplazamiento respecto al constructor. */
    private static List<Ghost> ghosts(FarmBuilderBlockEntity be, Level level) {
        FarmTemplate t = FarmTemplates.get(be.templateId());
        Rotation rot = FarmPlan.rotationFor(be.facing());
        BlockPos origin = be.getBlockPos();
        List<Ghost> out = new ArrayList<>();
        for (Map.Entry<BlockPos, BlockState> e : t.blocks().entrySet()) {
            BlockPos world = FarmPlan.toWorld(origin, be.facing(), e.getKey());
            BlockState target = e.getValue().rotate(rot);
            BlockState current = level.getBlockState(world);
            if (current == target || (current.is(target.getBlock()) && current.getBlock() instanceof CrossCollisionBlock)) continue;
            BlockState shown = displayed(target);
            if (shown == null) continue;
            out.add(new Ghost(world.subtract(origin), shown));
            if (out.size() >= MAX_GHOSTS) break;
        }
        return out;
    }

    /** Lo que se dibuja en el fantasma: el agua y la lava como cristal teñido; cofres y camas (sin modelo) aproximados. */
    private static BlockState displayed(BlockState target) {
        if (target.is(Blocks.WATER)) return Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
        if (target.is(Blocks.LAVA)) return Blocks.ORANGE_STAINED_GLASS.defaultBlockState();
        if (target.getRenderShape() == RenderShape.MODEL) return target;
        if (target.is(Blocks.CHEST)) return Blocks.BARREL.defaultBlockState();
        if (target.getBlock() instanceof BedBlock) return Blocks.RED_WOOL.defaultBlockState();
        return null;
    }

    private void label(FarmBuilderBlockEntity be, PoseStack pose, MultiBufferSource buffers) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.distanceToSqr(be.getBlockPos().getCenter()) > 64 * 64) return;
        Component text = be.statusMessage();
        pose.pushPose();
        pose.translate(0.5, 2.6, 0.5);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(0.04f, -0.04f, 0.04f);
        List<net.minecraft.util.FormattedCharSequence> lines = font.split(text, 320);
        int y = -lines.size() * 10;
        for (var line : lines) {
            float x = -font.width(line) / 2f;
            font.drawInBatch(line, x, y, 0xFFFFFFFF, false, pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, 0x80000000, LightTexture.FULL_BRIGHT);
            y += 10;
        }
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(FarmBuilderBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 160;
    }

    /** NeoForge recorta por esta caja; la granja entera tiene que verse aunque el constructor quede fuera de pantalla. */
    public AABB getRenderBoundingBox(FarmBuilderBlockEntity be) {
        return new AABB(Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY);
    }
}
