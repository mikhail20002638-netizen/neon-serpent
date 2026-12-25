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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;

/** Paginated skin collection with record-based unlocks. */
public final class SnakeSkinsScreen extends Screen {
    private static final int PANEL = 0xF40A1019;
    private static final int INNER = 0xFF101D29;
    private static final int CYAN = 0xFF38E8D0;
    private static final int WHITE = 0xFFF0F6FA;
    private static final int MUTED = 0xFF9BAFBE;
    private static final int LIME = 0xFFB7F36B;
    private static final int PURPLE = 0xFFB18AFF;
    private static final int PAGE_SIZE = 5;

    private final Screen parent;
    private final SnakeGame game = SnakeGame.get();
    private final HitBox[] skinButtons = new HitBox[PAGE_SIZE];
    private int page;
    private HitBox previousButton = HitBox.EMPTY;
    private HitBox nextButton = HitBox.EMPTY;
    private HitBox backButton = HitBox.EMPTY;

    public SnakeSkinsScreen(Screen parent) {
        super(Component.literal("Neon Serpent - Skins"));
        this.parent = parent;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.fill(0, 0, width, height, 0xD900050B);

        int panelWidth = Math.max(280, Math.min(640, width - 24));
        int panelHeight = Math.max(230, Math.min(500, height - 24));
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

        SnakeSkin[] skins = SnakeSkin.values();
        int pageCount = Math.max(1, (skins.length + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.max(0, Math.min(page, pageCount - 1));
        int first = page * PAGE_SIZE;
        int last = Math.min(skins.length, first + PAGE_SIZE);

        int listTop = panelY + 40;
        int buttonY = panelY + panelHeight - 29;
        int rowHeight = Math.max(30, (buttonY - listTop - 8) / PAGE_SIZE);
        int rowWidth = panelWidth - 32;
        int rowX = panelX + 16;

        for (int i = 0; i < PAGE_SIZE; i++) {
            skinButtons[i] = HitBox.EMPTY;
        }
        for (int i = first; i < last; i++) {
            int visibleIndex = i - first;
            int rowY = listTop + visibleIndex * rowHeight;
            skinButtons[visibleIndex] = drawSkinRow(graphics, skins[i], rowX, rowY,
                rowWidth, rowHeight, mouseX, mouseY);
        }

        previousButton = new HitBox(panelX + 16, buttonY, 52, 20);
        backButton = new HitBox(panelX + (panelWidth - 108) / 2, buttonY, 108, 20);
        nextButton = new HitBox(panelX + panelWidth - 68, buttonY, 52, 20);
        drawButton(graphics, previousButton, "PREV", previousButton.contains(mouseX, mouseY),
            page > 0, MUTED);
        drawButton(graphics, backButton, "BACK TO GAME", backButton.contains(mouseX, mouseY),
            true, CYAN);
        drawButton(graphics, nextButton, "NEXT", nextButton.contains(mouseX, mouseY),
            page + 1 < pageCount, MUTED);
        graphics.drawCenteredString(font, "PAGE " + (page + 1) + " / " + pageCount,
            panelX + panelWidth / 2, buttonY - 13, MUTED);
    }

    private HitBox drawSkinRow(GuiGraphics graphics, SnakeSkin skin, int x, int y,
                               int rowWidth, int rowHeight, int mouseX, int mouseY) {
        boolean unlocked = game.isSkinUnlocked(skin);
        boolean equipped = game.selectedSkin() == skin;
        int bottom = y + rowHeight - 3;
        int base = equipped ? 0x6650DCCB : unlocked ? 0x55304759 : 0x33202A34;
        graphics.fill(x, y, x + rowWidth, bottom, base);
        graphics.fill(x, y, x + rowWidth, y + 1,
            equipped ? CYAN : unlocked ? 0x664A7586 : 0x44374654);

        drawPreview(graphics, headBlock(skin).asItem().getDefaultInstance(), x + 7, y + 4);
        drawPreview(graphics, bodyBlock(skin).asItem().getDefaultInstance(), x + 29, y + 4);

        int buttonWidth = 72;
        HitBox action = new HitBox(x + rowWidth - buttonWidth - 7,
            y + Math.max(3, (rowHeight - 19) / 2), buttonWidth, 19);
        int textX = x + 55;
        int textMax = Math.max(20, action.x() - textX - 7);
        int titleY = y + Math.max(3, rowHeight / 2 - 11);
        graphics.drawString(font, fitText(skin.displayName(), textMax), textX, titleY,
            equipped ? LIME : unlocked ? WHITE : MUTED, false);

        String unlockText = skin.unlockScore() == 0
            ? "AVAILABLE FROM START"
            : unlocked ? "UNLOCKED // BEST " + skin.unlockScore()
                       : "BEST " + skin.unlockScore() + " REQUIRED";
        graphics.drawString(font, fitText(unlockText, textMax), textX, titleY + 11,
            unlocked ? PURPLE : MUTED, false);

        String actionLabel = equipped ? "EQUIPPED" : unlocked ? "EQUIP" : "LOCKED";
        drawButton(graphics, action, actionLabel, action.contains(mouseX, mouseY),
            unlocked, equipped ? LIME : CYAN);
        return action;
    }

    private Block headBlock(SnakeSkin skin) {
        return switch (skin) {
            case CLASSIC -> Blocks.SEA_LANTERN;
            case COPPER -> Blocks.CUT_COPPER;
            case PRISMARINE -> Blocks.PRISMARINE_BRICKS;
            case CRIMSON -> Blocks.CRIMSON_NYLIUM;
            case FROST -> Blocks.BLUE_ICE;
            case QUARTZ -> Blocks.QUARTZ_PILLAR;
            case REDSTONE -> Blocks.REDSTONE_LAMP;
            case AMETHYST -> Blocks.AMETHYST_BLOCK;
            case EMERALD -> Blocks.EMERALD_BLOCK;
            case SCULK -> Blocks.SCULK_CATALYST;
            case ENDER -> Blocks.CRYING_OBSIDIAN;
        };
    }

    private Block bodyBlock(SnakeSkin skin) {
        return switch (skin) {
            case CLASSIC -> Blocks.WARPED_WART_BLOCK;
            case COPPER -> Blocks.COPPER_BLOCK;
            case PRISMARINE -> Blocks.DARK_PRISMARINE;
            case CRIMSON -> Blocks.CRIMSON_PLANKS;
            case FROST -> Blocks.PACKED_ICE;
            case QUARTZ -> Blocks.SMOOTH_QUARTZ;
            case REDSTONE -> Blocks.REDSTONE_BLOCK;
            case AMETHYST -> Blocks.PURPLE_TERRACOTTA;
            case EMERALD -> Blocks.GREEN_TERRACOTTA;
            case SCULK -> Blocks.SCULK;
            case ENDER -> Blocks.PURPUR_BLOCK;
        };
    }

    private void drawPreview(GuiGraphics graphics, ItemStack stack, int x, int y) {
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(0.82f, 0.82f);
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
                            boolean hovered, boolean enabled, int accent) {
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
            SnakeSkin[] skins = SnakeSkin.values();
            int first = page * PAGE_SIZE;
            int last = Math.min(skins.length, first + PAGE_SIZE);
            for (int i = first; i < last; i++) {
                int visibleIndex = i - first;
                if (skinButtons[visibleIndex].contains(click.x(), click.y())) {
                    game.selectSkin(skins[i]);
                    return true;
                }
            }
            if (previousButton.contains(click.x(), click.y()) && page > 0) {
                page--;
                return true;
            }
            if (nextButton.contains(click.x(), click.y())
                && (page + 1) * PAGE_SIZE < skins.length) {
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
            return mouseX >= x && mouseX <= x + width
                && mouseY >= y && mouseY <= y + height;
        }
    }
}
