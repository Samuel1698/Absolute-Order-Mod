package io.github.marcsanzdev.chestseparators.client.ui;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** A small modal over the existing container; no screen/menu replacement or extra packets. */
final class LegacyShulkerUpgradeDialog {
    private final ChestSeparatorsEditor editor;
    private boolean open;

    LegacyShulkerUpgradeDialog(ChestSeparatorsEditor editor) {
        this.editor = editor;
    }

    boolean isOpen() { return open; }
    void open() { open = true; }
    void close() { open = false; }

    private record Bounds(int x, int y, int width, int height, int buttonWidth, int buttonY,
            List<FormattedCharSequence> lines) {
        int upgradeX() { return x + 12; }
        int cancelX() { return x + width - 12 - buttonWidth; }
    }

    private Bounds bounds() {
        var font = Minecraft.getInstance().font;
        int width = Math.max(120, Math.min(238, editor.screen.width - 16));
        var lines = font.split(Component.translatable("gui.chestseparators.upgrade_shulker_body"), width - 24);
        int height = 58 + lines.size() * 11;
        int x = (editor.screen.width - width) / 2;
        int y = (editor.screen.height - height) / 2;
        return new Bounds(x, y, width, height, (width - 32) / 2, y + height - 28, lines);
    }

    void render(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        if (!open) return;
        var b = bounds();
        var font = Minecraft.getInstance().font;
        context.fill(0, 0, editor.screen.width, editor.screen.height, 0xAA000000);
        UiTheme.panel(context, b.x(), b.y(), b.width(), b.height());
        int center = b.x() + b.width() / 2;
        context.centeredText(font, Component.translatable("tooltip.chestseparators.upgrade_shulker"),
                center, b.y() + 10, UiTheme.TEXT);
        int lineY = b.y() + 26;
        for (var line : b.lines()) {
            context.centeredText(font, line, center, lineY, UiTheme.TEXT);
            lineY += 11;
        }
        drawButton(context, b.upgradeX(), b.buttonY(), b.buttonWidth(), mouseX, mouseY,
                "button.chestseparators.upgrade_shulker");
        drawButton(context, b.cancelX(), b.buttonY(), b.buttonWidth(), mouseX, mouseY,
                "button.chestseparators.cancel");
    }

    private void drawButton(GuiGraphicsExtractor context, int x, int y, int width,
            int mouseX, int mouseY, String label) {
        UiTheme.button(context, x, y, width, 18, editor.isHovering(x, y, width, 18, mouseX, mouseY), false);
        context.centeredText(Minecraft.getInstance().font, Component.translatable(label),
                x + width / 2, y + 5, UiTheme.TEXT);
    }

    void click(double mouseX, double mouseY, int button) {
        if (!open || button != 0) return;
        var b = bounds();
        if (editor.isHovering(b.upgradeX(), b.buttonY(), b.buttonWidth(), 18, mouseX, mouseY)) {
            editor.confirmLegacyUpgradeDialog();
        } else if (editor.isHovering(b.cancelX(), b.buttonY(), b.buttonWidth(), 18, mouseX, mouseY)) {
            editor.cancelLegacyUpgradeDialog();
            editor.playCloseSound();
        }
    }
}
