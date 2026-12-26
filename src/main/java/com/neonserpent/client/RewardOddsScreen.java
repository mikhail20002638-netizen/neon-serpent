package com.neonserpent.client;

import com.neonserpent.game.SnakeGame;
import com.neonserpent.game.SnakeGame.RewardOdds;
import com.neonserpent.game.SnakeGame.RewardPool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;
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
    private int page;
    private HitBox previousButton = HitBox.EMPTY;
    private HitBox nextButton = HitBox.EMPTY;
    private HitBox backButton = HitBox.EMPTY;
    private HitBox poolButton = HitBox.EMPTY;
    private int selectedPool;

    public RewardOddsScreen(Screen parent) {
        super(Component.literal("Neon Serpent - Reward Odds"));
        this.parent = parent;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.fill(0, 0, width, height, 0xD900050B);

        int panelWidth = Math.max(240, Math.min(680, width - 24));
        int panelHeight = Math.max(180, Math.min(520, height - 16));
        int panelX = (width - panelWidth) / 2;
        int panelY = (height - panelHeight) / 2;

        graphics.fill(panelX - 2, panelY - 2, panelX + panelWidth + 2, panelY + panelHeight + 2, 0x8838E8D0);
        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, PANEL);
        graphics.fill(panelX + 1, panelY + 1, panelX + panelWidth - 1, panelY + panelHeight - 1, INNER);

        RewardPool[] pools = RewardPool.values();
        RewardPool selected = pools[selectedPool];
        List<RewardOdds> rewards = SnakeGame.rewardOddsTable(selected);
        int left = panelX + 16;

        // Food that appears directly on the playfield has its own spawn-rate section.
        graphics.drawString(font, "FIELD FOOD SPAWN", panelX + 18, panelY + 8, CYAN, false);
        int foodHeaderY = panelY + 21;
        int foodPointsCenter = panelX + panelWidth - 90;
        int foodChanceCenter = panelX + panelWidth - 39;
        graphics.fill(left, foodHeaderY - 3, panelX + panelWidth - 16, foodHeaderY + 11, 0xFF1B3040);
        graphics.drawString(font, "ITEM", left + 30, foodHeaderY, WHITE, false);
        graphics.drawCenteredString(font, "POINTS", foodPointsCenter, foodHeaderY, PURPLE);
        graphics.drawCenteredString(font, "SPAWN", foodChanceCenter, foodHeaderY, LIME);

        SnakeGame.FoodType[] foodTypes = SnakeGame.FoodType.values();
        int foodRowsY = panelY + 36;
        for (int i = 0; i < foodTypes.length; i++) {
            SnakeGame.FoodType type = foodTypes[i];
            int rowY = foodRowsY + i * 12;
            graphics.fill(left, rowY, panelX + panelWidth - 16, rowY + 11,
                (i & 1) == 0 ? 0x55304759 : 0x33203343);

            ItemStack icon = switch (type) {
                case APPLE -> net.minecraft.world.item.Items.APPLE.getDefaultInstance();
                case GOLDEN_APPLE -> net.minecraft.world.item.Items.GOLDEN_APPLE.getDefaultInstance();
                case ENERGY_CRYSTAL -> net.minecraft.world.item.Items.END_CRYSTAL.getDefaultInstance();
            };
            Matrix3x2fStack foodPose = graphics.pose();
            foodPose.pushMatrix();
            foodPose.translate(left + 7, rowY + 1);
            foodPose.scale(0.65f, 0.65f);
            graphics.renderFakeItem(icon, 0, 0);
            foodPose.popMatrix();

            int foodNameWidth = Math.max(24, foodPointsCenter - 25 - (left + 30));
            String foodName = fitText(icon.getHoverName().getString(), foodNameWidth);
            graphics.drawString(font, foodName, left + 30, rowY + 2, WHITE, false);
            graphics.drawCenteredString(font, "+" + type.points(), foodPointsCenter, rowY + 2, PURPLE);
            graphics.fill(panelX + panelWidth - 63, rowY + 1, panelX + panelWidth - 17, rowY + 11,
                0x4438E8D0);
            graphics.drawCenteredString(font, type.spawnChance() + "%", foodChanceCenter, rowY + 2, LIME);
        }

        graphics.fill(left, panelY + 74, panelX + panelWidth - 16, panelY + 75, 0x8838E8D0);
        String rewardHeading = switch (selected) {
            case STANDARD -> "STANDARD REWARDS // BEFORE 300";
            case SUPER -> "SUPER REWARDS // 300+ POINTS";
            case BOSS -> "BOSS WAVE BONUS";
        };
        graphics.drawString(font, fitText(rewardHeading, Math.max(40, panelWidth - 174)),
            panelX + 18, panelY + 79, selected == RewardPool.SUPER ? LIME : CYAN, false);
        String poolLabel = switch (selected) {
            case STANDARD -> "POOL: NORMAL";
            case SUPER -> "POOL: SUPER";
            case BOSS -> "POOL: BOSS";
        };
        poolButton = new HitBox(panelX + panelWidth - 150, panelY + 75, 134, 18);
        drawSmallButton(graphics, poolButton, poolLabel,
            poolButton.contains(mouseX, mouseY), true);

        int amountRight = panelX + panelWidth - 112;
        int chanceRight = panelX + panelWidth - 20;
        int amountCenter = (panelX + panelWidth - 180 + amountRight) / 2;
        int chanceCenter = (panelX + panelWidth - 102 + chanceRight) / 2;
        int headerY = panelY + 99;
        graphics.fill(left, headerY - 3, panelX + panelWidth - 16, headerY + 12, 0xFF1B3040);
        graphics.drawString(font, "ITEM", left + 30, headerY, WHITE, false);
        graphics.drawCenteredString(font, "COUNT", amountCenter, headerY, PURPLE);
        graphics.drawCenteredString(font, "CHANCE", chanceCenter, headerY, LIME);

        int rowsY = headerY + 16;
        int buttonY = panelY + panelHeight - 27;
        int availableRowsHeight = Math.max(12, buttonY - rowsY - 15);
        int rowHeight = Math.max(12, Math.min(17, availableRowsHeight / Math.max(1, rewards.size())));
        int pageSize = Math.max(1, availableRowsHeight / rowHeight);
        int pageCount = Math.max(1, (rewards.size() + pageSize - 1) / pageSize);
        page = Math.max(0, Math.min(page, pageCount - 1));

        int first = page * pageSize;
        int last = Math.min(rewards.size(), first + pageSize);
        for (int i = first; i < last; i++) {
            RewardOdds reward = rewards.get(i);
            int rowY = rowsY + (i - first) * rowHeight;
            int rowBottom = rowY + rowHeight - 1;
            graphics.fill(left, rowY, panelX + panelWidth - 16, rowBottom,
                ((i - first) & 1) == 0 ? 0x55304759 : 0x33203343);
            graphics.fill(left, rowBottom, panelX + panelWidth - 16, rowBottom + 1, 0x332E5363);

            ItemStack icon = reward.item().getDefaultInstance();
            Matrix3x2fStack pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(left + 7, rowY + 1);
            pose.scale(0.75f, 0.75f);
            graphics.renderFakeItem(icon, 0, 0);
            pose.popMatrix();

            int itemMaxWidth = Math.max(20, panelX + panelWidth - 190 - (left + 30));
            String itemName = fitText(icon.getHoverName().getString(), itemMaxWidth);
            int textY = rowY + Math.max(1, (rowHeight - 8) / 2);
            graphics.drawString(font, itemName, left + 30, textY, WHITE, false);

            String amount = reward.minAmount() == reward.maxAmount()
                ? reward.minAmount() + "x"
                : reward.minAmount() + "-" + reward.maxAmount() + "x";
            graphics.drawCenteredString(font, amount, amountCenter, textY, PURPLE);
            graphics.fill(panelX + panelWidth - 96, rowY + 1, chanceRight, rowBottom, 0x4438E8D0);
            graphics.drawCenteredString(font, reward.chance() + "%", chanceCenter, textY, LIME);
        }

        int navWidth = Math.min(64, Math.max(48, (panelWidth - 150) / 3));
        int buttonHeight = 20;
        previousButton = new HitBox(panelX + 18, buttonY, navWidth, buttonHeight);
        backButton = new HitBox(panelX + (panelWidth - 112) / 2, buttonY, 112, buttonHeight);
        nextButton = new HitBox(panelX + panelWidth - navWidth - 18, buttonY, navWidth, buttonHeight);

        drawSmallButton(graphics, previousButton, "PREV", previousButton.contains(mouseX, mouseY), page > 0);
        drawSmallButton(graphics, nextButton, "NEXT", nextButton.contains(mouseX, mouseY), page + 1 < pageCount);
        drawSmallButton(graphics, backButton, "BACK TO GAME", backButton.contains(mouseX, mouseY), true);
        String pageLabel = "PAGE " + (page + 1) + " / " + pageCount;
        graphics.drawCenteredString(font, pageLabel, panelX + panelWidth / 2,
            buttonY - 13, MUTED);
    }

    private String fitText(String value, int maxWidth) {
        if (font.width(value) <= maxWidth) {
            return value;
        }
        String shortened = value;
        while (!shortened.isEmpty() && font.width(shortened + "...") > maxWidth) {
            shortened = shortened.substring(0, shortened.length() - 1);
        }
        return shortened.isEmpty() ? value : shortened + "...";
    }

    private void drawSmallButton(GuiGraphics graphics, HitBox box, String label,
                                 boolean hovered, boolean enabled) {
        int border = !enabled ? 0xFF354651 : hovered ? CYAN : 0xFF476171;
        int fill = !enabled ? 0x22131D25 : hovered ? 0x4438E8D0 : 0x33203443;
        int textColor = !enabled ? 0xFF647784 : hovered ? CYAN : WHITE;
        graphics.fill(box.x(), box.y(), box.x() + box.width(), box.y() + box.height(), fill);
        graphics.fill(box.x(), box.y(), box.x() + box.width(), box.y() + 1, border);
        graphics.fill(box.x(), box.y() + box.height() - 1, box.x() + box.width(), box.y() + box.height(), border);
        graphics.drawCenteredString(font, label, box.x() + box.width() / 2,
            box.y() + 6, textColor);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_1) {
            if (poolButton.contains(click.x(), click.y())) {
                selectedPool = (selectedPool + 1) % SnakeGame.RewardPool.values().length;
                page = 0;
                return true;
            }
            if (previousButton.contains(click.x(), click.y()) && page > 0) {
                page--;
                return true;
            }
            if (nextButton.contains(click.x(), click.y())) {
                page++;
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
            return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
        }
    }
}
