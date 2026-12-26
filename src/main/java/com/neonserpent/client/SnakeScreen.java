package com.neonserpent.client;

import com.neonserpent.NeonSerpent;
import com.neonserpent.game.SnakeGame;
import com.neonserpent.game.SnakeGame.Cell;
import com.neonserpent.game.SnakeGame.Direction;
import com.neonserpent.game.SnakeGame.Mode;
import com.neonserpent.game.SnakeGame.FoodType;
import net.minecraft.client.Minecraft;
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
    private static final ItemStack ENERGY_CRYSTAL_ITEM = Items.END_CRYSTAL.getDefaultInstance();
    private static final ItemStack SLOW_MO_ITEM = Items.CLOCK.getDefaultInstance();
    private static final ItemStack MAGNET_ITEM = Items.COMPASS.getDefaultInstance();
    private static final ItemStack SHEARS_ITEM = Items.SHEARS.getDefaultInstance();
    private static final ItemStack PORTAL_ITEM = Items.ENDER_PEARL.getDefaultInstance();
    private static final ItemStack LABYRINTH_STONE_ITEM = Blocks.STONE.asItem().getDefaultInstance();
    private static final ItemStack HAZARD_BLOCK_ITEM = Blocks.MAGMA_BLOCK.asItem().getDefaultInstance();
    private static final ItemStack BOSS_MINE_ITEM = Blocks.TNT.asItem().getDefaultInstance();
    private static final ItemStack BOSS_BLAST_ITEM = Blocks.MAGMA_BLOCK.asItem().getDefaultInstance();
    private static final ItemStack RELIC_ITEM = Items.NETHER_STAR.getDefaultInstance();
    private static final ItemStack IRON_INGOT_ITEM = Items.IRON_INGOT.getDefaultInstance();
    private static final ItemStack REDSTONE_ITEM = Items.REDSTONE.getDefaultInstance();
    private static final ItemStack REDSTONE_LAMP_ITEM = Blocks.REDSTONE_LAMP.asItem().getDefaultInstance();
    private static final ItemStack GLOWSTONE_ITEM = Blocks.GLOWSTONE.asItem().getDefaultInstance();
    private static final ItemStack ARCADE_ITEM = NeonSerpent.NEON_ARCADE_ITEM.getDefaultInstance();

    private final SnakeGame game = SnakeGame.get();
    private HitBox startButton = HitBox.EMPTY;
    private HitBox newGameButton = HitBox.EMPTY;
    private HitBox oddsButton = HitBox.EMPTY;
    private HitBox skinsButton = HitBox.EMPTY;
    private HitBox themeButton = HitBox.EMPTY;
    private HitBox muteButton = HitBox.EMPTY;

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
        oddsButton = layout.oddsButton();
        skinsButton = layout.skinsButton();
        themeButton = layout.themeButton();
        muteButton = layout.muteButton();

        // Panel frame and dark glass surface.
        graphics.fill(layout.panelX() - 2, layout.panelY() - 2,
            layout.panelX() + layout.panelWidth() + 2, layout.panelY() + layout.panelHeight() + 2, CYAN_SOFT);
        graphics.fill(layout.panelX(), layout.panelY(),
            layout.panelX() + layout.panelWidth(), layout.panelY() + layout.panelHeight(), PANEL_BG);
        graphics.fill(layout.panelX() + 1, layout.panelY() + 1,
            layout.panelX() + layout.panelWidth() - 1, layout.panelY() + layout.panelHeight() - 1, PANEL_INNER);

        drawHeader(graphics, layout);
        drawBoard(graphics, layout, partialTick);
        drawCraftingGuide(graphics, layout);
        drawBossWaveStatus(graphics, layout);
        drawFooter(graphics, layout, mouseX, mouseY);
        drawNewSkinNotice(graphics, layout);
    }

    private void drawHeader(GuiGraphics graphics, Layout l) {
        int x = l.panelX() + 22;
        int y = l.panelY() + 16;
        graphics.drawString(font, "NEON SERPENT", x, y, CYAN, false);
        int badgeX = x + font.width("NEON SERPENT") + 12;
        if (game.superOddsActive()) {
            drawComboBadge(graphics, "SUPER ODDS", badgeX, y);
            badgeX += font.width("SUPER ODDS") + 18;
        }
        if (game.shieldActive()) {
            drawComboBadge(graphics, "SHIELD", badgeX, y);
            badgeX += font.width("SHIELD") + 18;
        }
        if (l.panelWidth() >= 460) {
            graphics.drawString(font, "APPLE +10   GOLDEN +20   ENDER CRYSTAL +40", x, y + 18, MUTED, false);
        }
        if (l.panelWidth() >= 360) {
            graphics.drawString(font, "MOVE: WASD / ARROWS   SPACE: START/PAUSE   P: PAUSE   R: RESTART", x, y + 28, PURPLE, false);
        }
        String dailyLabel = "DAILY: " + game.dailyChallenge().label() + "  (+50% SCORE)";
        graphics.drawString(font, fitText(dailyLabel, l.panelWidth() - 44), x, y + 40, 0xFFFFC46B, false);
        int timerX = x + font.width(dailyLabel) + 10;
        for (SnakeGame.ActivePowerUp active : game.activePowerUps()) {
            String label = active.type().label() + " " + active.remainingSeconds() + "s";
            if (timerX + font.width(label) + 12 > l.panelX() + l.panelWidth() - 125) break;
            drawComboBadge(graphics, label, timerX, y + 40);
            timerX += font.width(label) + 20;
        }

        int right = l.panelX() + l.panelWidth() - 22;
        if (l.panelWidth() < 540) {
            String score = "SCORE " + String.format("%05d", game.score());
            String best = "BEST  " + String.format("%05d", game.bestScore());
            graphics.drawString(font, score, right - font.width(score), y, CYAN, false);
            graphics.drawString(font, best, right - font.width(best), y + 18, PURPLE, false);
            if (game.comboActive()) {
                drawComboBadge(graphics, "COMBO x2", right - font.width("COMBO x2"), y + 34);
            }
        } else {
            drawMetric(graphics, "SCORE", String.format("%05d", game.score()), right - 196, y, CYAN);
            drawMetric(graphics, "PERSONAL BEST", String.format("%05d", game.bestScore()), right - 82, y, PURPLE);
            if (game.comboActive()) {
                drawComboBadge(graphics, "COMBO x2", right - 292, y + 3);
            }
        }
        graphics.fill(l.panelX() + 20, l.panelY() + 52,
            l.panelX() + l.panelWidth() - 20, l.panelY() + 53, 0x5538E8D0);
    }


    /**
     * Draw a crafting-table-style recipe preview in the free space to the
     * right of the playfield. It never covers or resizes the board.
     */
    private void drawCraftingGuide(GuiGraphics graphics, Layout l) {
        if (!l.recipeSidebarVisible()) {
            return;
        }

        int x = l.recipeX();
        int y = l.recipeY();
        int w = l.recipeWidth();
        int h = 92;

        graphics.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0x8838E8D0);
        graphics.fill(x, y, x + w, y + h, 0xF40A1019);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF0C1722);
        graphics.drawCenteredString(font, "ARCADE RECIPE", x + w / 2, y + 5, CYAN);
        graphics.fill(x + 10, y + 17, x + w - 10, y + 18, 0x6638E8D0);
        graphics.drawCenteredString(font, "CRAFTING GRID 3x3", x + w / 2, y + 21, MUTED);

        // Exact arrangement from data/neon_serpent/recipe/neon_arcade.json.
        ItemStack[] pattern = {
            IRON_INGOT_ITEM, REDSTONE_ITEM, IRON_INGOT_ITEM,
            REDSTONE_ITEM, REDSTONE_LAMP_ITEM, REDSTONE_ITEM,
            IRON_INGOT_ITEM, GLOWSTONE_ITEM, IRON_INGOT_ITEM
        };
        int cell = 14;
        int gap = 1;
        int gridSize = cell * 3 + gap * 2;
        int gridX = x + 8;
        int gridY = y + 34;

        for (int i = 0; i < pattern.length; i++) {
            int gx = gridX + (i % 3) * (cell + gap);
            int gy = gridY + (i / 3) * (cell + gap);
            graphics.fill(gx, gy, gx + cell, gy + cell, 0xFF182A36);
            graphics.fill(gx, gy, gx + cell, gy + 1, 0xAA7893A5);
            graphics.fill(gx, gy + cell - 1, gx + cell, gy + cell, 0xFF061019);
            drawBlock(graphics, pattern[i], gx + 1, gy + 1, cell - 2, 1.0f);
        }

        int outputX = x + w - 25;
        int outputY = gridY + (gridSize - 20) / 2;
        graphics.drawCenteredString(font, ">", outputX - 10, gridY + gridSize / 2 - 4, CYAN);
        graphics.drawCenteredString(font, "OUT", outputX + 10, gridY - 8, MUTED);
        graphics.fill(outputX, outputY, outputX + 20, outputY + 20, 0xFF182A36);
        graphics.fill(outputX, outputY, outputX + 20, outputY + 1, 0xAA7893A5);
        drawBlock(graphics, ARCADE_ITEM, outputX + 2, outputY + 2, 16, 1.0f);

        graphics.drawCenteredString(font,
            fitText("4 IRON / 3 REDSTONE / 1 LAMP / 1 GLOWSTONE", w - 12),
            x + w / 2, y + 80, WHITE);
    }

    private void drawRecipeIngredient(GuiGraphics graphics, ItemStack icon, String label,
                                      int x, int y, int width) {
        drawBlock(graphics, icon, x + 11, y - 1, 11, 1.0f);
        graphics.drawString(font, fitText(label, width - 38), x + 27, y + 2, WHITE, false);
    }

    private void drawComboBadge(GuiGraphics graphics, String label, int x, int y) {
        int badgeWidth = font.width(label) + 10;
        graphics.fill(x - 5, y - 2, x + badgeWidth - 5, y + 12, 0x5548F0B7);
        graphics.fill(x - 5, y - 2, x + badgeWidth - 5, y - 1, LIME);
        graphics.drawString(font, label, x, y, LIME, false);
    }

    private void drawMetric(GuiGraphics graphics, String label, String value, int x, int y, int color) {
        graphics.drawString(font, label, x, y, MUTED, false);
        graphics.drawString(font, value, x, y + 14, color, false);
    }

    private void drawBoard(GuiGraphics graphics, Layout l, float partialTick) {
        graphics.fill(l.boardX() - 7, l.boardY() - 7,
            l.boardX() + l.boardWidth() + 7, l.boardY() + l.boardHeight() + 7, 0xFF142A35);
        graphics.fill(l.boardX() - 5, l.boardY() - 5,
            l.boardX() + l.boardWidth() + 5, l.boardY() + l.boardHeight() + 5,
            game.selectedTheme().background());

        for (int y = 0; y < SnakeGame.GRID_HEIGHT; y++) {
            for (int x = 0; x < SnakeGame.GRID_WIDTH; x++) {
                int cellX = l.boardX() + x * l.cellSize();
                int cellY = l.boardY() + y * l.cellSize();
                int tile = game.selectedTheme().tile(((x + y) & 1) == 0);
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

        Cell hazard = game.hazardBlock();
        if (hazard != null) {
            int hx = l.boardX() + hazard.x() * l.cellSize();
            int hy = l.boardY() + hazard.y() * l.cellSize();
            float warningPulse = 0.82f + (float) Math.sin(System.nanoTime() / 95_000_000.0) * 0.12f;
            int warningInset = Math.max(1, Math.round((1.0f - warningPulse) * l.cellSize()));
            graphics.fill(hx - warningInset, hy - warningInset,
                hx + l.cellSize() + warningInset, hy + l.cellSize() + warningInset,
                0xAAFF4A24);
            drawBlock(graphics, HAZARD_BLOCK_ITEM, hx, hy, l.cellSize(), warningPulse);
        }

        Cell powerUpCell = game.powerUpCell();
        if (powerUpCell != null && game.powerUpType() != null) {
            int px = l.boardX() + powerUpCell.x() * l.cellSize();
            int py = l.boardY() + powerUpCell.y() * l.cellSize();
            ItemStack powerIcon = switch (game.powerUpType()) {
                case SLOW_MO -> SLOW_MO_ITEM;
                case MAGNET -> MAGNET_ITEM;
                case SHEARS -> SHEARS_ITEM;
                case PORTALS -> PORTAL_ITEM;
            };
            int glow = switch (game.powerUpType()) {
                case SLOW_MO -> 0x886E9BFF;
                case MAGNET -> 0x887DDBFF;
                case SHEARS -> 0x88FF9E58;
                case PORTALS -> 0x887E54FF;
            };
            graphics.fill(px - 2, py - 2, px + l.cellSize() + 2, py + l.cellSize() + 2, glow);
            drawBlock(graphics, powerIcon, px, py, l.cellSize(), 1.0f);
        }

        drawSnake(graphics, l, partialTick);
        drawBossMechanics(graphics, l);
        drawGameplayEffects(graphics, l);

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


    private void drawGameplayEffects(GuiGraphics graphics, Layout l) {
        int centerX = l.boardX() + l.boardWidth() / 2;
        int centerY = l.boardY() + l.boardHeight() / 2;
        long now = System.nanoTime();

        if (game.scorePopupActive() && game.mode() == Mode.RUNNING) {
            float shimmer = 0.75f + (float) Math.sin(now / 70_000_000.0) * 0.25f;
            int color = shimmer > 0.8f ? LIME : CYAN;
            String points = "+" + game.scorePopupPoints();
            int textWidth = font.width(points);
            int popupY = centerY - 52; // Keep score text higher, away from the snake's main path.
            graphics.fill(centerX - textWidth / 2 - 12, popupY - 6,
                centerX + textWidth / 2 + 12, popupY + 13, 0xBB071722);
            graphics.fill(centerX - textWidth / 2 - 12, popupY - 6,
                centerX + textWidth / 2 + 12, popupY - 4, color);
            graphics.drawCenteredString(font, points, centerX, popupY, color);
            // Neon spark pixels around the floating score.
            for (int i = 0; i < 6; i++) {
                int sx = centerX + (int) (Math.sin(now / 90_000_000.0 + i * 1.7) * (18 + i * 3));
                int sy = popupY + (int) (Math.cos(now / 80_000_000.0 + i) * 8);
                graphics.fill(sx, sy, sx + 2, sy + 2, i % 2 == 0 ? LIME : PURPLE);
            }
        }

        if (game.rewardPopupActive()) {
            String reward = "REWARD DROP: " + game.rewardPopupLabel();
            int bannerMaxWidth = Math.max(50, l.panelWidth() - 40);
            String bannerText = fitText(reward, bannerMaxWidth - 18);
            int boxWidth = Math.min(bannerMaxWidth, font.width(bannerText) + 18);
            if (boxWidth > 40) {
                int x = l.panelX() + (l.panelWidth() - boxWidth) / 2;
                // Keep the reward ticker in the reserved strip above the playfield.
                int y = l.panelY() + 55;
                int pulse = (int) (Math.sin(now / 120_000_000.0) * 20 + 20);
                int accent = pulse > 20 ? LIME : PURPLE;
                graphics.fill(x - 2, y - 1, x + boxWidth + 2, y + 16, 0xCC11182A);
                graphics.fill(x - 2, y - 1, x + boxWidth + 2, y + 1, accent);
                graphics.fill(x, y + 14, x + boxWidth, y + 16, accent);
                graphics.drawCenteredString(font, bannerText, x + boxWidth / 2, y + 4,
                    pulse > 20 ? LIME : WHITE);
            }
        }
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


    private void drawBossMechanics(GuiGraphics graphics, Layout l) {
        if (!game.bossWaveActive()) {
            return;
        }

        long now = System.nanoTime();
        switch (game.bossType()) {
            case SWEEPER -> {
                // A moving full-row or full-column energy beam.
                drawBossLaneCells(graphics, l, game.bossWarningCells(),
                    0x99FFD64A, 0xFFFFD65A);
                drawBossLaneCells(graphics, l, game.bossDangerCells(),
                    0xCCFF382E, 0xFFFF4438);
            }
            case MINEFIELD -> {
                for (Cell mine : game.bossWarningCells()) {
                    int x = l.boardX() + mine.x() * l.cellSize();
                    int y = l.boardY() + mine.y() * l.cellSize();
                    float pulse = 0.82f + (float) Math.sin(now / 90_000_000.0) * 0.16f;
                    int inset = Math.max(1, Math.round((1.0f - pulse) * l.cellSize()));
                    graphics.fill(x - inset, y - inset,
                        x + l.cellSize() + inset, y + l.cellSize() + inset, 0xAAFFD34D);
                    drawBlock(graphics, BOSS_MINE_ITEM, x, y, l.cellSize(), pulse);
                }
                for (Cell blast : game.bossDangerCells()) {
                    int x = l.boardX() + blast.x() * l.cellSize();
                    int y = l.boardY() + blast.y() * l.cellSize();
                    graphics.fill(x, y, x + l.cellSize(), y + l.cellSize(), 0xAAFF3E28);
                    drawBlock(graphics, BOSS_BLAST_ITEM, x, y, l.cellSize(), 0.96f);
                }
            }
            case LABYRINTH -> {
                drawBossLaneCells(graphics, l, game.bossWarningCells(),
                    0x99E3C5A3, 0xFFFFD18B);
                for (Cell wall : game.bossDangerCells()) {
                    int x = l.boardX() + wall.x() * l.cellSize();
                    int y = l.boardY() + wall.y() * l.cellSize();
                    graphics.fill(x, y, x + l.cellSize(), y + l.cellSize(), 0xAA7D858B);
                    drawBlock(graphics, LABYRINTH_STONE_ITEM, x, y, l.cellSize(), 1.0f);
                }
            }
            case MIRROR -> {
                if (game.bossMirrorControlsActive()) {
                    // Purple scanlines make the control inversion obvious without
                    // obscuring the snake or the collectibles.
                    for (int x = 0; x < SnakeGame.GRID_WIDTH; x += 2) {
                        int px = l.boardX() + x * l.cellSize();
                        graphics.fill(px, l.boardY(), px + l.cellSize(),
                            l.boardY() + l.boardHeight(), 0x332B72D8);
                    }
                    graphics.fill(l.boardX() - 3, l.boardY() - 3,
                        l.boardX() + l.boardWidth() + 3, l.boardY() + l.boardHeight() + 3,
                        0x553F6FFF);
                }
            }
        }
    }

    private void drawBossLaneCells(GuiGraphics graphics, Layout l, List<Cell> cells,
                                   int glowColor, int coreColor) {
        if (cells.isEmpty()) {
            return;
        }
        for (Cell cell : cells) {
            int x = l.boardX() + cell.x() * l.cellSize();
            int y = l.boardY() + cell.y() * l.cellSize();
            graphics.fill(x, y, x + l.cellSize(), y + l.cellSize(), glowColor);
            graphics.fill(x + 2, y + 2, x + l.cellSize() - 2,
                y + l.cellSize() - 2, coreColor);
        }
    }

    private void drawBossWaveStatus(GuiGraphics graphics, Layout l) {
        if (!game.bossWarningActive() && !game.bossWaveActive()) {
            return;
        }

        String bossName = game.bossType().displayName();
        boolean warning = game.bossWarningActive();
        String label;
        if (warning) {
            label = "BOSS ALERT // " + bossName + " // " + game.bossWarningSecondsRemaining() + "s";
        } else {
            label = switch (game.bossType()) {
                case SWEEPER -> "THE SWEEPER // DODGE THE LASER // " + game.bossWaveSecondsRemaining() + "s";
                case MINEFIELD -> "MINEFIELD // ESCAPE BLAST ZONES // " + game.bossWaveSecondsRemaining() + "s";
                case MIRROR -> game.bossMirrorControlsActive()
                    ? "MIRROR MAZE // LEFT <-> RIGHT REVERSED // " + game.bossWaveSecondsRemaining() + "s"
                    : "MIRROR MAZE // CONTROLS NORMAL // " + game.bossWaveSecondsRemaining() + "s";
                case LABYRINTH -> "LABYRINTH // DODGE STONE WALLS // " + game.bossWaveSecondsRemaining() + "s";
            };
        }

        int accent = warning ? 0xFFFF5A58
            : game.bossType() == SnakeGame.BossType.MIRROR ? 0xFFB18AFF
                : game.bossType() == SnakeGame.BossType.LABYRINTH ? 0xFFD6DCE5 : 0xFFFF9B45;
        int available = Math.max(80, l.boardWidth());
        String visible = fitText(label, available - 18);
        int boxWidth = Math.min(available, font.width(visible) + 18);
        int x = l.boardX() + (l.boardWidth() - boxWidth) / 2;
        int y = Math.max(l.panelY() + 56, l.boardY() - 18);
        int pulse = (int) (Math.sin(System.nanoTime() / 90_000_000.0) * 24 + 24);
        graphics.fill(x - 2, y - 2, x + boxWidth + 2, y + 14, 0xEE160B12);
        graphics.fill(x - 2, y - 2, x + boxWidth + 2, y, accent);
        graphics.fill(x - 2, y + 12, x + boxWidth + 2, y + 14,
            pulse > 24 ? accent : 0xFFB63B44);
        graphics.drawCenteredString(font, visible, x + boxWidth / 2, y + 3, 0xFFFFD6C8);
    }

    private void drawSnake(GuiGraphics graphics, Layout l, float partialTick) {
        List<Cell> current = game.snake();
        List<Cell> previous = game.previousSnake();
        float progress = game.interpolation(partialTick);

        ItemStack skinHead = switch (game.selectedSkin()) {
            case CLASSIC -> HEAD_BLOCK;
            case COPPER -> Blocks.CUT_COPPER.asItem().getDefaultInstance();
            case PRISMARINE -> Blocks.PRISMARINE_BRICKS.asItem().getDefaultInstance();
            case CRIMSON -> Blocks.CRIMSON_NYLIUM.asItem().getDefaultInstance();
            case FROST -> Blocks.BLUE_ICE.asItem().getDefaultInstance();
            case QUARTZ -> Blocks.QUARTZ_PILLAR.asItem().getDefaultInstance();
            case REDSTONE -> Blocks.REDSTONE_LAMP.asItem().getDefaultInstance();
            case AMETHYST -> Blocks.AMETHYST_BLOCK.asItem().getDefaultInstance();
            case EMERALD -> Blocks.EMERALD_BLOCK.asItem().getDefaultInstance();
            case SCULK -> Blocks.SCULK_CATALYST.asItem().getDefaultInstance();
            case ENDER -> Blocks.CRYING_OBSIDIAN.asItem().getDefaultInstance();
        };
        ItemStack skinBody = switch (game.selectedSkin()) {
            case CLASSIC -> BODY_BLOCK;
            case COPPER -> Blocks.COPPER_BLOCK.asItem().getDefaultInstance();
            case PRISMARINE -> Blocks.DARK_PRISMARINE.asItem().getDefaultInstance();
            case CRIMSON -> Blocks.CRIMSON_PLANKS.asItem().getDefaultInstance();
            case FROST -> Blocks.PACKED_ICE.asItem().getDefaultInstance();
            case QUARTZ -> Blocks.SMOOTH_QUARTZ.asItem().getDefaultInstance();
            case REDSTONE -> Blocks.REDSTONE_BLOCK.asItem().getDefaultInstance();
            case AMETHYST -> Blocks.PURPLE_TERRACOTTA.asItem().getDefaultInstance();
            case EMERALD -> Blocks.GREEN_TERRACOTTA.asItem().getDefaultInstance();
            case SCULK -> Blocks.SCULK.asItem().getDefaultInstance();
            case ENDER -> Blocks.PURPUR_BLOCK.asItem().getDefaultInstance();
        };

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
            drawBlock(graphics, head ? skinHead : skinBody, px, py, l.cellSize(), head ? 1.0f : 0.94f);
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

        int centerX = l.boardX() + l.boardWidth() / 2;
        int centerY = l.boardY() + l.boardHeight() / 2;
        if (game.mode() == Mode.GAME_OVER) {
            graphics.drawCenteredString(font, "GAME OVER", centerX, centerY - 24, 0xFFFF627A);
            String reason = switch (game.gameOverReason()) {
                case HAZARD -> "YOU HIT THE DANGER BLOCK";
                case BOSS_HAZARD -> "CAUGHT BY THE BOSS HAZARD";
                case WALL -> "YOU HIT THE WALL";
            };
            graphics.drawCenteredString(font, reason, centerX, centerY - 7, WHITE);
            graphics.drawCenteredString(font, "FINAL SCORE: " + game.score(), centerX, centerY + 9, LIME);
            if (l.boardWidth() >= 300) {
                graphics.drawCenteredString(font, "PRESS NEW GAME TO TRY AGAIN",
                    centerX, centerY + 25, MUTED);
            }
            return;
        }

        String title = switch (game.mode()) {
            case READY -> "PRESS START";
            case PAUSED -> "SESSION PAUSED";
            case COMPLETE -> "MAX SCORE REACHED";
            case RUNNING, GAME_OVER -> "";
        };
        String subtitle = switch (game.mode()) {
            case READY -> "Your run is waiting for you.";
            case PAUSED -> "Your progress is safe. Resume when ready.";
            case COMPLETE -> "Every cell has been claimed. Excellent run.";
            case RUNNING, GAME_OVER -> "";
        };
        graphics.drawCenteredString(font, title, centerX, centerY - 12, CYAN);
        if (l.boardWidth() >= 300) {
            graphics.drawCenteredString(font, subtitle, centerX, centerY + 5, WHITE);
        }
    }

    private void drawNewSkinNotice(GuiGraphics graphics, Layout l) {
        List<SnakeGame.SnakeSkin> newSkins = game.newlyUnlockedSkins();
        if (newSkins.isEmpty()) {
            return;
        }

        // Show the highest newly unlocked skin, plus a count if several unlocked together.
        SnakeGame.SnakeSkin newest = newSkins.getLast();
        String message = "NEW SKIN: " + newest.displayName()
            + "  //  BEST " + newest.unlockScore();
        if (newSkins.size() > 1) {
            message += "  (+" + (newSkins.size() - 1) + " MORE)";
        }

        int maxWidth = Math.max(80, l.panelWidth() - 32);
        String visibleMessage = fitText(message, maxWidth - 16);
        int noticeWidth = Math.min(maxWidth, font.width(visibleMessage) + 16);
        int x = l.panelX() + (l.panelWidth() - noticeWidth) / 2;
        // Dedicated bottom strip between the board and footer buttons.
        int y = l.panelY() + l.panelHeight() - 88;
        int pulse = (int) (Math.sin(System.nanoTime() / 130_000_000.0) * 18 + 18);
        int accent = pulse > 18 ? LIME : PURPLE;

        graphics.fill(x - 2, y - 2, x + noticeWidth + 2, y + 18, 0xDD101A2A);
        graphics.fill(x - 2, y - 2, x + noticeWidth + 2, y, accent);
        graphics.fill(x, y + 16, x + noticeWidth, y + 18, CYAN);
        graphics.drawCenteredString(font, visibleMessage, x + noticeWidth / 2,
            y + 5, WHITE);
    }

    private void drawFooter(GuiGraphics graphics, Layout l, int mouseX, int mouseY) {
        int y = l.panelY() + l.panelHeight() - 49;
        graphics.fill(l.panelX() + 20, y - 10, l.panelX() + l.panelWidth() - 20,
            y - 9, 0x5538E8D0);

        boolean startHover = startButton.contains(mouseX, mouseY);
        boolean newHover = newGameButton.contains(mouseX, mouseY);
        boolean oddsHover = oddsButton.contains(mouseX, mouseY);
        boolean skinsHover = skinsButton.contains(mouseX, mouseY);
        boolean themeHover = themeButton.contains(mouseX, mouseY);
        boolean muteHover = muteButton.contains(mouseX, mouseY);
        String startLabel = switch (game.mode()) {
            case READY -> "START";
            case RUNNING -> "RUNNING";
            case PAUSED -> "RESUME";
            case COMPLETE -> "COMPLETE";
            case GAME_OVER -> "GAME OVER";
        };
        boolean canStart = game.mode() == Mode.READY || game.mode() == Mode.PAUSED;
        drawButton(graphics, startButton, startLabel,
            startHover && canStart, canStart ? CYAN : MUTED, game.isRunning());
        drawButton(graphics, newGameButton, "NEW GAME", newHover, PURPLE, false);
        drawButton(graphics, oddsButton, "ODDS", oddsHover, LIME, false);
        drawButton(graphics, skinsButton, "SKINS", skinsHover, 0xFFDE91FF, false);
        drawButton(graphics, themeButton, "THEME", themeHover, 0xFF65D8FF, false);
        drawButton(graphics, muteButton, game.muted() ? "SOUND OFF" : "SOUND ON",
            muteHover, game.muted() ? 0xFFFF7777 : LIME, game.muted());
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
        // Give the arcade most of the available screen so the playfield is not squeezed.
        int panelWidth = Math.min(availableWidth, Math.max(360, width * 96 / 100));
        int panelHeight = Math.min(availableHeight, Math.max(250, height * 96 / 100));
        int panelX = (width - panelWidth) / 2;
        int panelY = (height - panelHeight) / 2;

        // Keep the original playfield bounds. The recipe is placed only in
        // spare horizontal space on its right, so the grid never gets smaller.
        int boardAreaX = panelX + 20;
        int boardAreaY = panelY + 76;
        int boardAreaWidth = Math.max(28, panelWidth - 40);

        // Only reserve the lower notification strip when a new-skin message is visible.
        // On compact GUI scales, a fixed 176px reserve can otherwise crush the board.
        boolean skinNoticeVisible = !game.newlyUnlockedSkins().isEmpty();
        int boardBottom = panelY + panelHeight - (skinNoticeVisible ? 94 : 64);
        int boardAreaHeight = Math.max(18, boardBottom - boardAreaY);
        int cell = Math.max(1, Math.min(40, Math.min(
            boardAreaWidth / SnakeGame.GRID_WIDTH,
            boardAreaHeight / SnakeGame.GRID_HEIGHT
        )));
        int boardWidth = cell * SnakeGame.GRID_WIDTH;
        int boardHeight = cell * SnakeGame.GRID_HEIGHT;
        int recipeGap = 8;
        int recipeHeight = 92;
        int spareWidth = boardAreaWidth - boardWidth;
        int recipeWidth = Math.min(168, spareWidth - recipeGap);
        boolean recipeSidebarVisible = panelHeight >= 202
            && recipeWidth >= 120;

        // When the sidebar fits, center the board + sidebar as one group.
        // The board itself keeps exactly the same cell size as before.
        int boardOffset = recipeSidebarVisible
            ? (spareWidth - recipeWidth - recipeGap) / 2
            : spareWidth / 2;
        int boardX = boardAreaX + boardOffset;
        int boardY = boardAreaY + (boardAreaHeight - boardHeight) / 2;
        int controlWidth = Math.max(1, panelWidth - 44);
        int gap = 6;
        int each = Math.max(1, (controlWidth - gap * 4) / 5);
        int startWidth = each;
        int newWidth = each;
        int oddsWidth = each;
        int skinsWidth = each;
        int themeWidth = controlWidth - startWidth - newWidth - oddsWidth - skinsWidth - gap * 4;
        int startX = panelX + 22;
        int freshX = startX + startWidth + gap;
        int oddsX = freshX + newWidth + gap;
        int skinsX = oddsX + oddsWidth + gap;
        int themeX = skinsX + skinsWidth + gap;
        int buttonY = panelY + panelHeight - 43;
        HitBox start = new HitBox(startX, buttonY, startWidth, 28);
        HitBox fresh = new HitBox(freshX, buttonY, newWidth, 28);
        HitBox odds = new HitBox(oddsX, buttonY, oddsWidth, 28);
        HitBox skins = new HitBox(skinsX, buttonY, skinsWidth, 28);
        HitBox theme = new HitBox(themeX, buttonY, themeWidth, 28);
        HitBox mute = new HitBox(panelX + panelWidth - 92, panelY + 8, 70, 18);
        int recipeX = boardX + boardWidth + recipeGap;
        int centeredRecipeY = boardY + (boardHeight - recipeHeight) / 2;
        int minRecipeY = panelY + 58;
        int maxRecipeY = buttonY - 9 - recipeHeight;
        int recipeY = recipeSidebarVisible
            ? Math.max(minRecipeY, Math.min(centeredRecipeY, maxRecipeY))
            : 0;
        return new Layout(panelX, panelY, panelWidth, panelHeight,
            boardAreaY, boardAreaHeight, boardX, boardY, boardWidth, boardHeight,
            cell, start, fresh, odds, skins, theme, mute,
            recipeSidebarVisible, recipeX, recipeY, recipeWidth);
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
            if (layout.oddsButton().contains(click.x(), click.y())) {
                Minecraft.getInstance().setScreen(new RewardOddsScreen(this));
                return true;
            }
            if (layout.skinsButton().contains(click.x(), click.y())) {
                game.acknowledgeSkinUnlocks();
                Minecraft.getInstance().setScreen(new SnakeSkinsScreen(this));
                return true;
            }
            if (layout.themeButton().contains(click.x(), click.y())) {
                game.selectNextTheme();
                return true;
            }
            if (layout.muteButton().contains(click.x(), click.y())) {
                game.toggleMute();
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
        if (key == GLFW.GLFW_KEY_SPACE) {
            switch (game.mode()) {
                case READY -> game.startOrResume();
                case RUNNING -> game.pause();
                case PAUSED -> game.startOrResume();
                case COMPLETE, GAME_OVER -> game.newGame();
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_P) {
            game.pause();
            return true;
        }
        if (key == GLFW.GLFW_KEY_R) {
            game.newGame();
            game.startOrResume();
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
        HitBox startButton,
        HitBox newGameButton,
        HitBox oddsButton,
        HitBox skinsButton,
        HitBox themeButton,
        HitBox muteButton,
        boolean recipeSidebarVisible,
        int recipeX,
        int recipeY,
        int recipeWidth
    ) {
    }
}
