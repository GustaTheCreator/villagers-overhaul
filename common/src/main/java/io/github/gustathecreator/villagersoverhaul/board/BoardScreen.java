package io.github.gustathecreator.villagersoverhaul.board;

import io.github.gustathecreator.villagersoverhaul.Constants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Town Hall board: stats on parchment on the left, needed items and the donation slot on the right. */
public final class BoardScreen extends AbstractContainerScreen<BoardMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/gui/town_hall_board.png");
    private static final int INK = 0x4A2F14;
    private static final int LEFT = 15;
    private static final int TOP = 15;
    private static final int LINE = 12;
    private static final float SCALE = 0.68f;

    public BoardScreen(BoardMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 256;
        imageHeight = 190;
        inventoryLabelY = 10000; // hidden: the texture has no label for it
        titleLabelX = 10000;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        g.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, font.plainSubstrByWidth(title.getString(), 108), LEFT, 14, 0x6B3E1A, false);
        g.pose().pushPose();
        g.pose().scale(SCALE, SCALE, 1);
        for (int i = 0; i < BoardMenu.STATS; i++) {
            g.drawString(font, font.plainSubstrByWidth(menu.text(BoardMenu.NEEDS + i).getString(), (int) (110 / SCALE)),
                    (int) (LEFT / SCALE), (int) ((TOP + 13 + i * LINE) / SCALE), INK, false);
        }
        g.pose().popPose();
        g.drawString(font, Component.translatable("villagers_overhaul.board.needs"), 137, 11, 0x404040, false);
        g.drawString(font, Component.translatable("villagers_overhaul.board.donate"), 137, 93, 0x404040, false);
        for (int i = 0; i < BoardMenu.NEEDS; i++) {
            if (!menu.needStack(i).isEmpty()) {
                g.drawString(font, menu.text(i), BoardMenu.needX(i) + 19, BoardMenu.needY(i) + 4, 0x404040, false);
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
    }
}
