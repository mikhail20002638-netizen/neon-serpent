package com.neonserpent.client;

import com.neonserpent.game.SnakeGame;
import com.neonserpent.game.SnakeGame.ItemStackReward;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Dedicated, readable reward odds screen. */
public final class RewardOddsScreen extends Screen {
    private static final int PANEL = 0xF40A1019;
    private static final int INNER = 0xFF101D29;
    private static final int CYAN = 0xFF38E8D0;
    private static final int WHITE = 0xFFF0F6FA;
    private static final int MUTED = 0xFF9BAFBE;
    private static final int LIME = 0xFFB7F36B;
    private static final int PURPLE = 0xFFB18AFF;

    private final Screen parent;
    private HitBox backButton = HitBox.EMPTY;

    public RewardOddsScreen(Screen parent) {
        super(Component.literal("Neon Serpent - Reward Odds"));
        this.parent = parent;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.fill(0, 0, width, height, 0xD900050B);

        int panelWidth = Math.max(240, Math.min(620, width - 32));
        int panelHeight = Math.max(220, Math.min(520, height - 24));
        int panelX = (width - panelWidth) / 2;
        int panelY = (height - panelHeight) / 2;

        graphics.fill(panelX - 2, panelY - 2, panelX + panelWidth + 2, panelY + panelHeight + 2, 0x8838E8D0);
        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, PANEL);
        graphics.fill(panelX + 1, panelY + 1, panelX + panelWidth - 1, panelY + panelHeight - 1, INNER);

        graphics.drawString(font, "REWARD DROP RATES", panelX + 20, panelY + 14, CYAN, false);
        graphics.drawString(font, "20 possible rewards  |  total chance: 100%", panelX + 20, panelY + 29, MUTED, false);
        graphics.fill(panelX + 18, panelY + 46, panelX + panelWidth - 18, panelY + 47, 0x8838E8D0);

        int left = panelX + 18;
        int amountRight = panelX + panelWidth - 118;
        int chanceRight = panelX + panelWidth - 24;
        int amountCenter = (panelX + panelWidth - 186 + amountRight) / 2;
        int chanceCenter = (panelX + panelWidth - 108 + chanceRight) / 2;
        int headerY = panelY + 55;
        graphics.fill(left, headerY - 3, panelX + panelWidth - 18, headerY + 14, 0xFF1B3040);
        graphics.drawString(font, "ITEM", left + 34, headerY, WHITE, false);
        graphics.drawCenteredString(font, "COUNT", amountCenter, headerY, PURPLE);
        graphics.drawCenteredString(font, "CHANCE", chanceCenter, headerY, LIME);

        List<ItemStackReward> rewards = SnakeGame.rewardTable();
        int rowHeight = Math.max(12, Math.min(17, (panelHeight - 134) / Math.max(1, rewards.size())));
        int rowsY = headerY + 18;
        for (int i = 0; i < rewards.size(); i++) {
            ItemStackReward reward = rewards.get(i);
            int rowY = rowsY + i * rowHeight;
            int rowBottom = rowY + rowHeight - 1;

            graphics.fill(left, rowY, panelX + panelWidth - 18, rowBottom,
                (i & 1) == 0 ? 0x55304759 : 0x33203343);
            graphics.fill(left, rowBottom, panelX + panelWidth - 18, rowBottom + 1, 0x332E5363);

            ItemStack icon = reward.item().getDefaultInstance();
            graphics.renderFakeItem(icon, left + 7, rowY + Math.max(0, (rowHeight - 16) / 2));
            String itemName = icon.getHoverName().getString();
            graphics.drawString(font, itemName, left + 34, rowY + Math.max(1, (rowHeight - 8) / 2), WHITE, false);

            String amount = reward.amount() + "x";
            graphics.drawCenteredString(font, amount, amountCenter, rowY + Math.max(1, (rowHeight - 8) / 2), PURPLE);

            int pillLeft = panelX + panelWidth - 100;
            graphics.fill(pillLeft, rowY + 1, chanceRight, rowBottom, 0x4438E8D0);
            String chance = reward.chance() + "%";
            graphics.drawCenteredString(font, chance, chanceCenter, rowY + Math.max(1, (rowHeight - 8) / 2), LIME);
        }

        int buttonWidth = 148;
        int buttonHeight = 22;
        backButton = new HitBox(panelX + (panelWidth - buttonWidth) / 2,
            panelY + panelHeight - 34, buttonWidth, buttonHeight);
        boolean hovered = backButton.contains(mouseX, mouseY);
        int border = hovered ? CYAN : 0xFF476171;
        graphics.fill(backButton.x(), backButton.y(), backButton.x() + backButton.width(),
            backButton.y() + backButton.height(), hovered ? 0x4438E8D0 : 0x33203443);
        graphics.fill(backButton.x(), backButton.y(), backButton.x() + backButton.width(),
            backButton.y() + 1, border);
        graphics.fill(backButton.x(), backButton.y() + backButton.height() - 1,
            backButton.x() + backButton.width(), backButton.y() + backButton.height(), border);
        graphics.drawCenteredString(font, "BACK TO GAME",
            backButton.x() + backButton.width() / 2, backButton.y() + 7, hovered ? CYAN : WHITE);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_1 && backButton.contains(click.x(), click.y())) {
            returnToGame();
            return true;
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
            return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
        }
    }
}
