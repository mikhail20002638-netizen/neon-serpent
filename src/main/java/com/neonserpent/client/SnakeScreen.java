package com.neonserpent.client;

import com.neonserpent.game.SnakeGame;
import com.neonserpent.game.SnakeGame.Cell;
import com.neonserpent.game.SnakeGame.Direction;
import com.neonserpent.game.SnakeGame.Mode;
import com.neonserpent.game.SnakeGame.FoodType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.lwjgl.glfw.GLFW;
import org.joml.Matrix3x2fStack;

import java.util.List;

/** Custom cyberpunk arcade screen. */
public final class SnakeScreen extends Screen {
    private static final int PANEL_BG = 0xF40A1019;
    private static final int PANEL_INNER = 0xFF0C1722;
    private static final int BOARD_BG = 0xFF07111A;
    private static final int CYAN = 0xFF38E8D0;
    private static final int CYAN_SOFT = 0x8838E8D0;
    private static final int PURPLE = 0xFFB18AFF;
    private static final int MUTED = 0xFF8196A8;
    private static final int WHITE = 0xFFEAF5FA;
    private static final int LIME = 0xFFB7F36B;

    private static final ItemStack HEAD_BLOCK = Blocks.SEA_LANTERN.asItem().getDefaultInstance();
    private static final ItemStack BODY_BLOCK = Blocks.WARPED_WART_BLOCK.asItem().getDefaultInstance();
    private static final ItemStack APPLE_ITEM = Items.APPLE.getDefaultInstance();
    private static final ItemStack GOLDEN_APPLE_ITEM = Items.GOLDEN_APPLE.getDefaultInstance();
    private static final ItemStack ENERGY_CRYSTAL_ITEM = Items.AMETHYST_SHARD.getDefaultInstance();
    private static final ItemStack RELIC_ITEM = Items.NETHER_STAR.getDefaultInstance();

    private final SnakeGame game = SnakeGame.get();
    private HitBox startButton = HitBox.EMPTY;
    private HitBox newGameButton = HitBox.EMPTY;

    public SnakeScreen() {
        super(Component.literal("Neon Serpent"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.fill(0, 0, width, height, 0xA900050B);
        Layout layout = calculateLayout();
        startButton = layout.startButton();
        newGameButton = layout.newGameButton();

        // Panel frame and dark glass surface.
        graphics.fill(layout.panelX() - 2, layout.panelY() - 2,
            layout.panelX() + layout.panelWidth() + 2, layout.panelY() + layout.panelHeight() + 2, CYAN_SOFT);
        graphics.fill(layout.panelX(), layout.panelY(),
            layout.panelX() + layout.panelWidth(), layout.panelY() + layout.panelHeight(), PANEL_BG);
        graphics.fill(layout.panelX() + 1, layout.panelY() + 1,
            layout.panelX() + layout.panelWidth() - 1, layout.panelY() + layout.panelHeight() - 1, PANEL_INNER);

        drawHeader(graphics, layout);
        drawBoard(graphics, layout, partialTick);
        if (layout.sidebarWidth() > 0) {
            drawSidebar(graphics, layout);
        }
        drawFooter(graphics, layout, mouseX, mouseY);
    }

    private void drawHeader(GuiGraphics graphics, Layout l) {
        int x = l.panelX() + 22;
        int y = l.panelY() + 16;
        graphics.drawString(font, "NEON SERPENT", x, y, CYAN, false);
        if (l.panelWidth() >= 460) {
            graphics.drawString(font, "APPLE +10   GOLDEN +20   ENDER CRYSTAL +40", x, y + 18, MUTED, false);
        }
        if (l.panelWidth() >= 360) {
            graphics.drawString(font, "MOVE: WASD / ARROWS     ESC: PAUSE + CLOSE", x, y + 34, PURPLE, false);
        }

        int right = l.panelX() + l.panelWidth() - 22;
        if (l.panelWidth() < 540) {
            String score = "SCORE " + String.format("%05d", game.score());
            String best = "BEST  " + String.format("%05d", game.bestScore());
            graphics.drawString(font, score, right - font.width(score), y, CYAN, false);
            graphics.drawString(font, best, right - font.width(best), y + 18, PURPLE, false);
        } else {
            drawMetric(graphics, "SCORE", String.format("%05d", game.score()), right - 196, y, CYAN);
            drawMetric(graphics, "PERSONAL BEST", String.format("%05d", game.bestScore()), right - 82, y, PURPLE);
        }
        graphics.fill(l.panelX() + 20, l.panelY() + 52,
            l.panelX() + l.panelWidth() - 20, l.panelY() + 53, 0x5538E8D0);
    }

    private void drawMetric(GuiGraphics graphics, String label, String value, int x, int y, int color) {
        graphics.drawString(font, label, x, y, MUTED, false);
        graphics.drawString(font, value, x, y + 14, color, false);
    }

    private void drawBoard(GuiGraphics graphics, Layout l, float partialTick) {
        graphics.fill(l.boardX() - 7, l.boardY() - 7,
            l.boardX() + l.boardWidth() + 7, l.boardY() + l.boardHeight() + 7, 0xFF142A35);
        graphics.fill(l.boardX() - 5, l.boardY() - 5,
            l.boardX() + l.boardWidth() + 5, l.boardY() + l.boardHeight() + 5, BOARD_BG);

        for (int y = 0; y < SnakeGame.GRID_HEIGHT; y++) {
            for (int x = 0; x < SnakeGame.GRID_WIDTH; x++) {
                int cellX = l.boardX() + x * l.cellSize();
                int cellY = l.boardY() + y * l.cellSize();
                int tile = ((x + y) & 1) == 0 ? 0xFF0B1922 : 0xFF0A161F;
                graphics.fill(cellX, cellY, cellX + l.cellSize() - 1,
                    cellY + l.cellSize() - 1, tile);
            }
        }

        Cell food = game.food();
        if (food != null) {
            FoodType type = game.foodType();
            int fx = l.boardX() + food.x() * l.cellSize();
            int fy = l.boardY() + food.y() * l.cellSize();
            float pulse = 0.88f + (float) Math.sin(System.nanoTime() / 170_000_000.0) * 0.08f;
            int inset = Math.max(1, Math.round((1.0f - pulse) * l.cellSize()));
            int glow = switch (type) {
                case APPLE -> 0x66FF456E;
                case GOLDEN_APPLE -> 0x77FFD54A;
                case ENERGY_CRYSTAL -> 0x7763B8FF;
            };
            ItemStack collectible = switch (type) {
                case APPLE -> APPLE_ITEM;
                case GOLDEN_APPLE -> GOLDEN_APPLE_ITEM;
                case ENERGY_CRYSTAL -> ENERGY_CRYSTAL_ITEM;
            };
            graphics.fill(fx - inset, fy - inset, fx + l.cellSize() + inset,
                fy + l.cellSize() + inset, glow);
            drawBlock(graphics, collectible, fx, fy, l.cellSize(), pulse);
        }

        drawSnake(graphics, l, partialTick);

        // Tiny corner markers keep the playfield framed without distracting from play.
        graphics.fill(l.boardX() - 7, l.boardY() - 7, l.boardX() + 28, l.boardY() - 5, CYAN);
        graphics.fill(l.boardX() - 7, l.boardY() - 7, l.boardX() - 5, l.boardY() + 28, CYAN);
        graphics.fill(l.boardX() + l.boardWidth() - 28, l.boardY() + l.boardHeight() + 5,
            l.boardX() + l.boardWidth() + 7, l.boardY() + l.boardHeight() + 7, PURPLE);
        graphics.fill(l.boardX() + l.boardWidth() + 5,
            l.boardY() + l.boardHeight() - 28, l.boardX() + l.boardWidth() + 7,
            l.boardY() + l.boardHeight() + 7, PURPLE);

        if (game.mode() != Mode.RUNNING) {
            drawBoardOverlay(graphics, l);
        }
    }

    private void drawSnake(GuiGraphics graphics, Layout l, float partialTick) {
        List<Cell> current = game.snake();
        List<Cell> previous = game.previousSnake();
        float progress = game.interpolation(partialTick);

        for (int i = current.size() - 1; i >= 0; i--) {
            Cell target = current.get(i);
            Cell source = previous.isEmpty() ? target : previous.get(Math.min(i, previous.size() - 1));
            float x = interpolateWrapped(source.x(), target.x(), SnakeGame.GRID_WIDTH, progress);
            float y = interpolateWrapped(source.y(), target.y(), SnakeGame.GRID_HEIGHT, progress);
            int px = l.boardX() + Math.round(x * l.cellSize());
            int py = l.boardY() + Math.round(y * l.cellSize());
            boolean head = i == 0;
            int halo = head ? 0x7738E8D0 : 0x332DCEB9;
            graphics.fill(px + 1, py + 1, px + l.cellSize() - 1,
                py + l.cellSize() - 1, halo);
            drawBlock(graphics, head ? HEAD_BLOCK : BODY_BLOCK, px, py, l.cellSize(), head ? 1.0f : 0.94f);
        }
    }

    private float interpolateWrapped(int from, int to, int size, float progress) {
        int delta = to - from;
        if (delta > size / 2) {
            delta -= size;
        } else if (delta < -size / 2) {
            delta += size;
        }
        float value = from + delta * progress;
        while (value < 0) value += size;
        while (value >= size) value -= size;
        return value;
    }

    private void drawBlock(GuiGraphics graphics, ItemStack stack, int x, int y, int size, float scaleFactor) {
        float scale = (size / 16.0f) * scaleFactor;
        float renderedSize = 16.0f * scale;
        float offset = (size - renderedSize) / 2.0f;
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x + offset, y + offset);
        pose.scale(scale, scale);
        graphics.renderFakeItem(stack, 0, 0);
        pose.popMatrix();
    }

    private void drawBoardOverlay(GuiGraphics graphics, Layout l) {
        graphics.fill(l.boardX() + 3, l.boardY() + 3,
            l.boardX() + l.boardWidth() - 3, l.boardY() + l.boardHeight() - 3, 0x99030B12);
        String title = switch (game.mode()) {
            case READY -> "PRESS START";
            case PAUSED -> "SESSION PAUSED";
            case COMPLETE -> "MAX SCORE REACHED";
            case RUNNING -> "";
        };
        String subtitle = switch (game.mode()) {
            case READY -> "Your run is waiting for you.";
            case PAUSED -> "Your progress is safe. Resume when ready.";
            case COMPLETE -> "Every cell has been claimed. Excellent run.";
            case RUNNING -> "";
        };
        int centerX = l.boardX() + l.boardWidth() / 2;
        int centerY = l.boardY() + l.boardHeight() / 2;
        graphics.drawCenteredString(font, title, centerX, centerY - 12, CYAN);
        if (l.boardWidth() >= 300) {
            graphics.drawCenteredString(font, subtitle, centerX, centerY + 5, WHITE);
        }
    }

    private void drawSidebar(GuiGraphics graphics, Layout l) {
        int x = l.sidebarX();
        int y = l.boardAreaY();
        int w = l.sidebarWidth();
        int h = l.boardAreaHeight();
        graphics.fill(x, y, x + w, y + h, 0xFF0A141E);
        graphics.fill(x, y, x + w, y + 1, 0x8838E8D0);
        boolean compact = h < 300 || w < 130;
        graphics.drawString(font, compact ? "TOP 5" : "TOP 05", x + 12, y + 12, PURPLE, false);
        if (!compact) {
            graphics.drawString(font, "PERSONAL RUNS", x + 12, y + 26, MUTED, false);
        }

        List<Integer> scores = game.topScores();
        int rowY = y + (compact ? 36 : 54);
        int rowGap = compact ? 14 : 27;
        for (int i = 0; i < 5; i++) {
            int rowTop = rowY + i * rowGap;
            int rowBottom = rowTop + (compact ? 12 : 22);
            graphics.fill(x + 9, rowTop - (compact ? 1 : 3), x + w - 9, rowBottom,
                i == 0 ? 0x3328D5C0 : 0x221A3340);
            String place = String.format("%02d", i + 1);
            String value = i < scores.size() ? String.format("%05d", scores.get(i)) : "-----";
            graphics.drawString(font, place, x + 15, rowTop + (compact ? 1 : 3), i == 0 ? CYAN : MUTED, false);
            graphics.drawString(font, value, x + w - font.width(value) - 16,
                rowTop + (compact ? 1 : 3), i == 0 ? LIME : WHITE, false);
        }

        if (!compact) {
            int infoY = rowY + 5 * rowGap + 6;
            graphics.fill(x + 10, infoY, x + w - 10, infoY + 1, 0x5538E8D0);
            drawInfo(graphics, "LEVEL", String.format("%02d", game.speedLevel()), x + 12, infoY + 12, CYAN);
            drawInfo(graphics, "LENGTH", String.format("%02d", game.snakeLength()), x + 12, infoY + 35, PURPLE);
            drawInfo(graphics, "EATEN", String.format("%02d", game.foodCollected()), x + 12, infoY + 58, LIME);
            drawInfo(graphics, "RELICS", String.format("%02d", game.totalRelics()), x + 12, infoY + 81, LIME);
            drawInfo(graphics, "NEXT STAR", String.format("%03d", game.pointsToNextRelic()), x + 12, infoY + 99, CYAN);
            graphics.renderFakeItem(RELIC_ITEM, x + w - 35, infoY + 78);
            drawRewardTable(graphics, x, infoY + 112, w, false);
        } else {
            drawRewardTable(graphics, x, y + 116, w, true);
        }
    }

    private void drawRewardTable(GuiGraphics graphics, int x, int y, int width, boolean compact) {
        graphics.fill(x + 10, y, x + width - 10, y + 1, 0x5538E8D0);
        graphics.drawString(font, "REWARD DROP CHANCES", x + 12, y + 5, CYAN, false);
        int rowHeight = compact ? 10 : 11;
        int startY = y + 19;
        for (int i = 0; i < SnakeGame.rewardTable().size(); i++) {
            var reward = SnakeGame.rewardTable().get(i);
            int rowY = startY + i * rowHeight;
            String label = reward.label();
            String chance = reward.chance() + "%";
            graphics.drawString(font, label, x + 12, rowY, i == 6 ? PURPLE : WHITE, false);
            graphics.drawString(font, chance, x + width - font.width(chance) - 12, rowY, LIME, false);
        }
    }

    private void drawInfo(GuiGraphics graphics, String label, String value, int x, int y, int color) {
        graphics.drawString(font, label, x, y, MUTED, false);
        graphics.drawString(font, value, x + 76, y, color, false);
    }

    private void drawFooter(GuiGraphics graphics, Layout l, int mouseX, int mouseY) {
        int y = l.panelY() + l.panelHeight() - 49;
        graphics.fill(l.panelX() + 20, y - 10, l.panelX() + l.panelWidth() - 20,
            y - 9, 0x5538E8D0);

        boolean startHover = startButton.contains(mouseX, mouseY);
        boolean newHover = newGameButton.contains(mouseX, mouseY);
        drawButton(graphics, startButton, game.isRunning() ? "RUNNING" : "START / RESUME",
            startHover, CYAN, game.isRunning());
        drawButton(graphics, newGameButton, "NEW GAME", newHover, PURPLE, false);

        if (l.panelWidth() >= 500) {
            String status = game.statusLabel();
            int labelX = newGameButton.x() + newGameButton.width() + 12;
            graphics.drawString(font, status, labelX, y + 2,
                game.isRunning() ? LIME : MUTED, false);
        }
        if (l.panelWidth() >= 350) {
            String esc = l.panelWidth() < 560 ? "ESC" : "ESC  PAUSE";
            graphics.drawString(font, esc,
                l.panelX() + l.panelWidth() - font.width(esc) - 22, y + 18, MUTED, false);
        }
    }

    private void drawButton(GuiGraphics graphics, HitBox box, String label,
                            boolean hovered, int accent, boolean active) {
        int background = active ? 0x3338E8D0 : hovered ? 0x4438E8D0 : 0x221C3440;
        int border = active || hovered ? accent : 0x885B7385;
        graphics.fill(box.x(), box.y(), box.x() + box.width(), box.y() + box.height(), background);
        graphics.fill(box.x(), box.y(), box.x() + box.width(), box.y() + 1, border);
        graphics.fill(box.x(), box.y() + box.height() - 1,
            box.x() + box.width(), box.y() + box.height(), border);
        graphics.fill(box.x(), box.y(), box.x() + 1, box.y() + box.height(), border);
        graphics.fill(box.x() + box.width() - 1, box.y(),
            box.x() + box.width(), box.y() + box.height(), border);
        graphics.drawCenteredString(font, label, box.x() + box.width() / 2,
            box.y() + (box.height() - 8) / 2, active || hovered ? accent : WHITE);
    }

    private Layout calculateLayout() {
        int availableWidth = Math.max(1, width - 24);
        int availableHeight = Math.max(1, height - 24);
        int panelWidth = Math.min(availableWidth, Math.max(360, width / 2));
        int panelHeight = Math.min(availableHeight, Math.max(250, height / 2));
        int panelX = (width - panelWidth) / 2;
        int panelY = (height - panelHeight) / 2;

        int sidebarWidth = panelWidth >= 390 ? Math.min(176, panelWidth / 3) : 0;
        int boardAreaX = panelX + 20;
        int boardAreaY = panelY + 68;
        int boardAreaWidth = Math.max(28, panelWidth - 60 - sidebarWidth);
        int boardAreaHeight = Math.max(18, panelHeight - 142);
        int cell = Math.max(1, Math.min(18, Math.min(
            boardAreaWidth / SnakeGame.GRID_WIDTH,
            boardAreaHeight / SnakeGame.GRID_HEIGHT
        )));
        int boardWidth = cell * SnakeGame.GRID_WIDTH;
        int boardHeight = cell * SnakeGame.GRID_HEIGHT;
        int boardX = boardAreaX + (boardAreaWidth - boardWidth) / 2;
        int boardY = boardAreaY + (boardAreaHeight - boardHeight) / 2;
        int sidebarX = panelX + panelWidth - sidebarWidth - 20;

        int controlWidth = Math.max(1, panelWidth - 44);
        int gap = 8;
        int startWidth = Math.min(150, Math.max(72, (controlWidth - gap) * 55 / 100));
        int newWidth = Math.min(132, Math.max(64, controlWidth - startWidth - gap));
        if (startWidth + newWidth + gap > controlWidth) {
            startWidth = Math.max(1, controlWidth - gap - newWidth);
        }
        int startX = panelX + 22;
        int freshX = startX + startWidth + gap;
        HitBox start = new HitBox(startX, panelY + panelHeight - 43, startWidth, 28);
        HitBox fresh = new HitBox(freshX, panelY + panelHeight - 43, newWidth, 28);
        return new Layout(panelX, panelY, panelWidth, panelHeight,
            boardAreaY, boardAreaHeight, boardX, boardY, boardWidth, boardHeight,
            cell, sidebarX, sidebarWidth, start, fresh);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_1) {
            Layout layout = calculateLayout();
            if (layout.startButton().contains(click.x(), click.y())) {
                game.startOrResume();
                return true;
            }
            if (layout.newGameButton().contains(click.x(), click.y())) {
                game.newGame();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        int key = input.key();
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            game.pause();
            onClose();
            return true;
        }

        Direction requested = switch (key) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> Direction.UP;
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> Direction.DOWN;
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> Direction.LEFT;
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> Direction.RIGHT;
            default -> null;
        };
        if (requested != null) {
            game.queueDirection(requested);
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void onClose() {
        game.pause();
        super.onClose();
    }

    @Override
    public void removed() {
        game.pause();
        super.removed();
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

    private record Layout(
        int panelX,
        int panelY,
        int panelWidth,
        int panelHeight,
        int boardAreaY,
        int boardAreaHeight,
        int boardX,
        int boardY,
        int boardWidth,
        int boardHeight,
        int cellSize,
        int sidebarX,
        int sidebarWidth,
        HitBox startButton,
        HitBox newGameButton
    ) {
    }
}
