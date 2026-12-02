package com.farmbuilder.client;

import com.farmbuilder.Platform;
import com.farmbuilder.farm.FarmEntities;
import com.farmbuilder.farm.FarmPlan;
import com.farmbuilder.farm.FarmTemplate;
import com.farmbuilder.farm.FarmTemplates;
import com.farmbuilder.item.FarmBookItem;
import com.farmbuilder.network.SelectFarmPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;

/**
 * Menú del libro de granjas: lista de granjas a la izquierda; a la derecha, tamaños, producción, dónde construirla,
 * medidas, materiales y mobs. "Elegir" guarda la granja en el libro (se manda al servidor).
 */
public class FarmBookScreen extends Screen {
    private static final int LIST_W = 220, ROW_H = 20;
    private final List<FarmTemplates.FarmType> types = FarmTemplates.types();
    private int selected;
    private String size;
    private int scroll;

    public FarmBookScreen(ItemStack book) {
        super(Component.translatable("farmbuilder.book.title"));
        String current = FarmBookItem.selectedTemplate(book);
        if (current != null) {
            for (int i = 0; i < types.size(); i++) if (types.get(i).id().equals(FarmTemplates.typeOf(current))) selected = i;
            size = FarmTemplates.sizeOf(current);
        } else {
            size = types.get(0).defaultSize();
        }
    }

    private int visibleRows() {
        return Math.max(4, (height - 60) / ROW_H);
    }

    @Override
    protected void init() {
        clearWidgets();
        int rows = visibleRows();
        scroll = Math.max(0, Math.min(scroll, types.size() - rows));
        int x0 = 12, y0 = 34;
        for (int i = scroll; i < Math.min(types.size(), scroll + rows); i++) {
            final int idx = i;
            Component label = types.get(i).name();
            if (types.get(i).isCustom()) label = Component.literal("✦ ").append(label);
            if (i == selected) label = Component.literal("▶ ").append(label).withStyle(ChatFormatting.YELLOW);
            addRenderableWidget(Button.builder(label, b -> {
                selected = idx;
                if (!types.get(idx).sizes().contains(size)) size = types.get(idx).defaultSize();
                init();
            }).bounds(x0, y0 + (i - scroll) * ROW_H, LIST_W, ROW_H - 2).build());
        }
        if (types.size() > rows) {
            addRenderableWidget(Button.builder(Component.literal("▲"), b -> { scroll--; init(); }).bounds(x0 + LIST_W + 2, y0, 16, 16).build());
            addRenderableWidget(Button.builder(Component.literal("▼"), b -> { scroll++; init(); })
                    .bounds(x0 + LIST_W + 2, y0 + (rows - 1) * ROW_H, 16, 16).build());
        }
        int px = x0 + LIST_W + 26;
        List<String> sizes = types.get(selected).sizes();
        for (int i = 0; i < sizes.size(); i++) {
            String s = sizes.get(i);
            Component label = Component.translatable("farmbuilder.size." + s);
            if (s.equals(size)) label = Component.literal("● ").append(label).withStyle(ChatFormatting.YELLOW);
            addRenderableWidget(Button.builder(label, b -> { size = s; init(); }).bounds(px + i * 92, 54, 88, 18).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("farmbuilder.book.choose").withStyle(ChatFormatting.GREEN), b -> {
            Platform.sendToServer.accept(new SelectFarmPayload(types.get(selected).id(), size));
            onClose();
        }).bounds(width - 112, height - 28, 100, 20).build());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        if (mouseX < 12 + LIST_W + 20) {
            scroll -= (int) Math.signum(dy);
            init();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, dx, dy);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, 12, 0xFFD27F);
        FarmTemplates.FarmType type = types.get(selected);
        String id = FarmTemplates.templateId(type.id(), size);
        FarmTemplate t = FarmTemplates.get(id);
        int px = 12 + LIST_W + 26, w = width - px - 14, y = 34;
        g.drawString(font, type.name().copy().withStyle(ChatFormatting.BOLD), px, y, 0xFFFFFF);
        if (type.isCustom()) g.drawString(font, Component.translatable("farmbuilder.book.custom", type.id()), px, y + 10, 0x9999FF);
        y = 80;
        y = text(g, Component.translatable("farmbuilder.book.rate", type.rate(size)), px, y, w, 0x7FDBFF);
        y = text(g, Component.translatable("farmbuilder.book.dims", t.sizeX(), t.sizeY(), t.sizeZ()), px, y, w, 0xDDDDDD);
        y = text(g, Component.translatable("farmbuilder.book.workers", FarmTemplates.workers(id)), px, y, w, 0xDDDDDD);
        y = text(g, type.where(), px, y, w, 0xAAAAAA) + 4;
        g.drawString(font, Component.translatable("farmbuilder.book.materials").withStyle(ChatFormatting.GOLD), px, y, 0xFFFFFF);
        y += 11;
        int col = 0, colW = Math.max(150, w / 2);
        int startY = y;
        for (Map.Entry<Item, Integer> e : FarmPlan.billOfMaterials(t).entrySet()) {
            if (y > height - 50) { // segunda columna
                if (col == 1) break;
                col = 1;
                y = startY;
            }
            g.renderFakeItem(new ItemStack(e.getKey()), px + col * colW, y - 4);
            g.drawString(font, e.getValue() + " × " + new ItemStack(e.getKey()).getHoverName().getString(), px + col * colW + 18, y, 0xFFFFFF);
            y += 16;
        }
        y = Math.max(y, startY) + 4;
        Map<FarmTemplate.EntityKind, Integer> mobs = FarmPlan.mobsNeeded(t);
        if (!mobs.isEmpty() && y < height - 40) {
            StringBuilder sb = new StringBuilder();
            mobs.forEach((k, n) -> sb.append(sb.length() == 0 ? "" : ", ").append(n).append(" × ").append(FarmEntities.describe(k).getString()));
            text(g, Component.translatable("farmbuilder.book.mobs", sb.toString()), px, y, w, 0xE0A0FF);
        }
        g.drawString(font, Component.translatable("farmbuilder.book.hint"), 12, height - 22, 0x999999);
    }

    private int text(GuiGraphics g, Component c, int x, int y, int w, int color) {
        for (FormattedCharSequence line : font.split(FormattedText.composite(c), w)) {
            g.drawString(font, line, x, y, color);
            y += 10;
        }
        return y + 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
