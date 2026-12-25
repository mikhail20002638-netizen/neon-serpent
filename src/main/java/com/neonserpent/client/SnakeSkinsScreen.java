package com.neonserpent.client;

import com.neonserpent.game.SnakeGame;
import com.neonserpent.game.SnakeGame.SnakeSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;

/** Dedicated screen for viewing, unlocking and equipping snake skins. */
public final class SnakeSkinsScreen extends Screen {
    private static final int PANEL = 0xF40A1019;
    private static final int INNER = 0xFF101D29;
    private static final int CYAN = 0xFF38E8D0;
    private static final int WHITE = 0xFFF0F6FA;
    private static final int MUTED = 0xFF9BAFBE;
    private static final int LIME = 0xFFB7F36B;
    private static final int PURPLE = 0xFFB18AFF;
    private static final int MAGMA = 0xFFFF784F;

    private final Screen parent;
    private final SnakeGame game = SnakeGame.get();
    private HitBox classicButton = HitBox.EMPTY;
    private HitBox magmaButton = HitBox.EMPTY;
    private HitBox enderButton = HitBox.EMPTY;
    private HitBox backButton = HitBox.EMPTY;

    public SnakeSkinsScreen(Screen parent) {
        super(Component.literal("Neon Serpent - Skins"));
        this.parent = parent;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.fill(0, 0, width, height, 0xD900050B);

        int panelWidth = Math.max(280, Math.min(600, width - 24));
        int panelHeight = Math.max(220, Math.min(360, height - 24));
        int panelX = (width - panelWidth) / 2;
        int panelY = (height - panelHeight) / 2;

        graphics.fill(panelX - 2, panelY - 2, panelX + panelWidth + 2,
            panelY + panelHeight + 2, 0x8838E8D0);
        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, PANEL);
        graphics.fill(panelX + 1, panelY + 1, panelX + panelWidth - 1,
            panelY + panelHeight - 1, INNER);

        graphics.drawString(font, "SNAKE SKINS", panelX + 18, panelY + 12, CYAN, false);
        String best = "BEST: " + game.bestScore();
        graphics.drawString(font, best, panelX + panelWidth - 18 - font.width(best),
            panelY + 12, PURPLE, false);
        graphics.fill(panelX + 16, panelY + 31, panelX + panelWidth - 16,
            panelY + 32, 0x6638E8D0);

        int listTop = panelY + 42;
        int buttonY = panelY + panelHeight - 29;
        int rowHeight = Math.max(34, (buttonY - listTop - 8) / 3);
        int rowWidth = panelWidth - 32;
        int rowX = panelX + 16;

        classicButton = drawSkinRow(graphics, SnakeSkin.CLASSIC, rowX, listTop,
            rowWidth, rowHeight, mouseX, mouseY, Blocks.SEA_LANTERN, Blocks.WARPED_WART_BLOCK);
        magmaButton = drawSkinRow(graphics, SnakeSkin.MAGMA, rowX, listTop + rowHeight,
            rowWidth, rowHeight, mouseX, mouseY, Blocks.MAGMA_BLOCK, Blocks.NETHER_BRICKS);
        enderButton = drawSkinRow(graphics, SnakeSkin.ENDER, rowX, listTop + rowHeight * 2,
            rowWidth, rowHeight, mouseX, mouseY, Blocks.CRYING_OBSIDIAN, Blocks.PURPUR_BLOCK);

        backButton = new HitBox(panelX + (panelWidth - 112) / 2, buttonY, 112, 20);
        drawButton(graphics, backButton, "BACK TO GAME",
            backButton.contains(mouseX, mouseY), CYAN, true);
    }

    private HitBox drawSkinRow(GuiGraphics graphics, SnakeSkin skin, int x, int y,
                               int rowWidth, int rowHeight, int mouseX, int mouseY,
                               net.minecraft.world.level.block.Block head,
                               net.minecraft.world.level.block.Block body) {
        boolean unlocked = game.isSkinUnlocked(skin);
        boolean equipped = game.selectedSkin() == skin;
        int bottom = y + rowHeight - 3;
        int base = equipped ? 0x6650DCCB : unlocked ? 0x55304759 : 0x33202A34;
        graphics.fill(x, y, x + rowWidth, bottom, base);
        graphics.fill(x, y, x + rowWidth, y + 1,
            equipped ? CYAN : unlocked ? 0x664A7586 : 0x44374654);

        drawPreview(graphics, head.asItem().getDefaultInstance(), x + 8, y + 4);
        drawPreview(graphics, body.asItem().getDefaultInstance(), x + 31, y + 4);

        int buttonWidth = 76;
        HitBox action = new HitBox(x + rowWidth - buttonWidth - 8,
            y + Math.max(4, (rowHeight - 20) / 2), buttonWidth, 20);
        int textX = x + 60;
        int textMax = Math.max(24, action.x() - textX - 10);
        graphics.drawString(font, skin.displayName(), textX, y + 5,
            equipped ? LIME : unlocked ? WHITE : MUTED, false);

        String unlockText = skin.unlockScore() == 0
            ? "AVAILABLE FROM START"
            : unlocked ? "UNLOCKED // BEST " + skin.unlockScore()
                       : "LOCKED // NEED BEST " + skin.unlockScore();
        graphics.drawString(font, fitText(unlockText, textMax), textX, y + 18,
            unlocked ? PURPLE : MUTED, false);

        String actionLabel = equipped ? "EQUIPPED" : unlocked ? "EQUIP" : "LOCKED";
        drawButton(graphics, action, actionLabel, action.contains(mouseX, mouseY),
            equipped ? LIME : unlocked ? CYAN : MUTED, unlocked);
        return action;
    }

    private void drawPreview(GuiGraphics graphics, ItemStack stack, int x, int y) {
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(0.9f, 0.9f);
        graphics.renderFakeItem(stack, 0, 0);
        pose.popMatrix();
    }

    private String fitText(String value, int maxWidth) {
        if (font.width(value) <= maxWidth) {
            return value;
        }
        String shortened = value;
        while (!shortened.isEmpty() && font.width(shortened + "...") > maxWidth) {
            shortened = shortened.substring(0, shortened.length() - 1);
        }
        return shortened.isEmpty() ? "" : shortened + "...";
    }

    private void drawButton(GuiGraphics graphics, HitBox box, String label,
                            boolean hovered, int accent, boolean enabled) {
        int border = enabled ? (hovered ? accent : 0xFF527083) : 0xFF354651;
        int fill = !enabled ? 0x22131D25 : hovered ? 0x5545B8C0 : 0x33203443;
        int text = !enabled ? 0xFF647784 : hovered ? accent : WHITE;
        graphics.fill(box.x(), box.y(), box.x() + box.width(), box.y() + box.height(), fill);
        graphics.fill(box.x(), box.y(), box.x() + box.width(), box.y() + 1, border);
        graphics.fill(box.x(), box.y() + box.height() - 1,
            box.x() + box.width(), box.y() + box.height(), border);
        graphics.drawCenteredString(font, label, box.x() + box.width() / 2,
            box.y() + (box.height() - 8) / 2, text);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_1) {
            if (classicButton.contains(click.x(), click.y())) {
                game.selectSkin(SnakeSkin.CLASSIC);
                return true;
            }
            if (magmaButton.contains(click.x(), click.y())) {
                game.selectSkin(SnakeSkin.MAGMA);
                return true;
            }
            if (enderButton.contains(click.x(), click.y())) {
                game.selectSkin(SnakeSkin.ENDER);
                return true;
            }
            if (backButton.contains(click.x(), click.y())) {
                returnToGame();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            returnToGame();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void onClose() {
        returnToGame();
    }

    private void returnToGame() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    private record HitBox(int x, int y, int width, int height) {
        private static final HitBox EMPTY = new HitBox(-10_000, -10_000, 0, 0);

        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX <= x + width
                && mouseY >= y && mouseY <= y + height;
        }
    }
}
