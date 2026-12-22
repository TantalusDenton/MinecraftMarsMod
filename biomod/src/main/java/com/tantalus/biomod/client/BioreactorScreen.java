package com.tantalus.biomod.client;

import com.tantalus.biomod.cell.Formula;
import com.tantalus.biomod.reactor.BioreactionRecipe;
import com.tantalus.biomod.reactor.BioreactorBlockEntity;
import com.tantalus.biomod.reactor.BioreactorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class BioreactorScreen extends AbstractContainerScreen<BioreactorMenu> {
    public BioreactorScreen(BioreactorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 226;
        imageHeight = 240;
    }

    @Override protected void init() {
        super.init();
        button("<", 8, 24, 16, 0);
        button(">", 202, 24, 16, 1);
        button("Run / stop", 142, 72, 76, 2);
    }

    private void button(String label, int x, int y, int width, int action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action))
                .bounds(leftPos + x, topPos + y, width, 16).build());
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF2A1722);
        g.fill(leftPos + 4, topPos + 4, leftPos + imageWidth - 4, topPos + 20, 0xFF5B2A40);
        for (var slot : menu.slots) {
            int color = slot.index == BioreactorBlockEntity.CATALYST ? 0xFFB08A3C : 0xFF8A6A7A;
            g.fill(leftPos + slot.x - 1, topPos + slot.y - 1, leftPos + slot.x + 17, topPos + slot.y + 17, color);
            g.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0xFF3A2430);
        }
        BioreactionRecipe r = menu.reaction();
        g.fill(leftPos + 116, topPos + 116, leftPos + 142, topPos + 122, 0xFF14090F);
        if (r != null) g.fill(leftPos + 116, topPos + 116, leftPos + 116 + 26 * Math.min(menu.progress(), r.ticks()) / r.ticks(), topPos + 122, 0xFF6BD68A);
        g.fill(leftPos + 8, topPos + 82, leftPos + 136, topPos + 88, 0xFF14090F);
        g.fill(leftPos + 8, topPos + 82, leftPos + 8 + 128 * menu.atp() / BioreactorBlockEntity.ATP_MAX, topPos + 88, 0xFFE9B44C);
    }

    @Override protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 8, 0xFFFFD9E4, false);
        BioreactionRecipe r = menu.reaction();
        g.drawString(font, "Inventory", 32, 147, 0xFFD9C3CC, false);
        if (r == null) return;
        String page = (menu.index() + 1) + "/" + menu.count();
        g.drawString(font, page, 218 - font.width(page), 8, 0xFFD9C3CC, false);
        g.drawCenteredString(font, font.plainSubstrByWidth(r.title(), 172), 113, 28, 0xFFFFFFFF);
        int y = 44;
        var lines = font.split(Component.literal(Formula.pretty(r.equation()) + (r.schematic() ? "  (schematic)" : "")), 210);
        for (int i = 0; i < Math.min(2, lines.size()); i++, y += 10) g.drawString(font, lines.get(i), 8, y, 0xFFA5E7D0, false);
        String change = r.atp() == 0 ? "" : "  (" + (r.atp() > 0 ? "+" : "") + r.atp() + " per batch)";
        g.drawString(font, menu.atp() + " ATP" + change, 8, 71, 0xFFE9B44C, false);
        g.drawString(font, "Feed", 14, 92, 0xFFD9C3CC, false);
        g.drawString(font, "Catalyst", 82, 100, 0xFFD9C3CC, false);
        g.drawString(font, "Products", 145, 92, 0xFFD9C3CC, false);
        var problem = menu.problem();
        Component status = Component.translatable("reactor.biomod." + (problem == BioreactorBlockEntity.Problem.NONE && !menu.enabled() ? "ready"
                : problem.name().toLowerCase(Locale.ROOT)));
        g.drawString(font, status, 94 + 9 - font.width(status) / 2, 134, problem == BioreactorBlockEntity.Problem.NONE ? 0xFF6BD68A : 0xFFFF9C7A, false);
        if (mouseX >= leftPos + 8 && mouseX < leftPos + 218 && mouseY >= topPos + 42 && mouseY < topPos + 70) {
            List<Component> tip = new ArrayList<>();
            r.feeds().forEach(f -> tip.add(Component.literal(f.count() + " x ").append(name(f.ingredient().getItems()))));
            if (!r.catalyst().isEmpty()) tip.add(Component.literal("Catalyst: ").append(name(r.catalyst().getItems())));
            r.results().forEach(s -> tip.add(Component.literal("Makes " + s.getCount() + " x ").append(s.getHoverName())));
            if (!r.note().isEmpty()) font.getSplitter().splitLines(r.note(), 200, net.minecraft.network.chat.Style.EMPTY)
                    .forEach(t -> tip.add(Component.literal(t.getString())));
            g.renderComponentTooltip(font, tip, mouseX - leftPos, mouseY - topPos);
        }
    }

    private static Component name(ItemStack[] options) {
        if (options.length == 0) return Component.literal("?");
        var text = options[0].getHoverName().copy();
        for (int i = 1; i < Math.min(4, options.length); i++) text.append(" or ").append(options[i].getHoverName());
        return text;
    }

    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g);
        super.render(g, x, y, partial);
        renderTooltip(g, x, y);
    }
}
