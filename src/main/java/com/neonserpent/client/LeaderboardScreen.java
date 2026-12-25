package com.neonserpent.client;

import com.neonserpent.game.SnakeGame;
import com.neonserpent.network.LeaderboardPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Displays the shared TOP 10 saved by the current world/server. */
public final class LeaderboardScreen extends Screen {
    private static final int PANEL = 0xF40A1019;
    private static final int INNER = 0xFF101D29;
    private static final int CYAN = 0xFF38E8D0;
    private static final int WHITE = 0xFFF0F6FA;
    private static final int MUTED = 0xFF9BAFBE;
    private static final int PURPLE = 0xFFB18AFF;
    private static final int LIME = 0xFFB7F36B;

    private static volatile List<Entry> serverEntries = List.of();
    private static volatile boolean receivedServerResponse;

    private final Screen parent;
    private HitBox refreshButton = HitBox.EMPTY;
    private HitBox backButton = HitBox.EMPTY;
    private boolean connectionAvailable;

    public LeaderboardScreen(Screen parent) {
        super(Component.literal("Neon Serpent - TOP"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        requestTop();
    }

    private void requestTop() {
        receivedServerResponse = false;
        connectionAvailable = ClientPlayNetworking.canSend(LeaderboardPayloads.RequestTop.TYPE);
        if (!connectionAvailable) {
            return;
        }

        // Sync the player's local best on demand, then fetch the server's ranking.
        // The server keeps the higher score already stored for this UUID.
        if (ClientPlayNetworking.canSend(LeaderboardPayloads.SubmitScore.TYPE)) {
            int pendingScore = SnakeGame.get().drainPendingServerSubmission();
            int bestScore = Math.max(pendingScore, SnakeGame.get().bestScore());
            if (bestScore > 0) {
                ClientPlayNetworking.send(new LeaderboardPayloads.SubmitScore(bestScore));
            }
        }
        ClientPlayNetworking.send(new LeaderboardPayloads.RequestTop(0));
    }

    public static void receiveServerEntries(String serialized) {
        List<Entry> decoded = new ArrayList<>();
        if (serialized != null && !serialized.isBlank()) {
            for (String line : serialized.split("\\n")) {
                String[] parts = line.split("\\t", 2);
                if (parts.length != 2) {
                    continue;
                }
                try {
                    int score = Integer.parseInt(parts[1]);
                    if (!parts[0].isBlank() && score > 0) {
                        decoded.add(new Entry(parts[0], score));
                    }
                } catch (NumberFormatException ignored) {
                    // Ignore a malformed row from the server response.
                }
            }
        }
        serverEntries = List.copyOf(decoded);
        receivedServerResponse = true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.fill(0, 0, width, height, 0xD900050B);

        int panelWidth = Math.max(260, Math.min(620, width - 24));
        int panelHeight = Math.max(190, Math.min(430, height - 20));
        int panelX = (width - panelWidth) / 2;
        int panelY = (height - panelHeight) / 2;

        graphics.fill(panelX - 2, panelY - 2, panelX + panelWidth + 2,
            panelY + panelHeight + 2, 0x8838E8D0);
        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, PANEL);
        graphics.fill(panelX + 1, panelY + 1, panelX + panelWidth - 1,
            panelY + panelHeight - 1, INNER);

        graphics.drawString(font, "TOP // SERVER LEADERBOARD",
            panelX + 18, panelY + 12, CYAN, false);
        graphics.drawString(font, "TOP 10",
            panelX + panelWidth - 18 - font.width("TOP 10"), panelY + 12, PURPLE, false);
        graphics.fill(panelX + 16, panelY + 31, panelX + panelWidth - 16,
            panelY + 32, 0x6638E8D0);

        int tableTop = panelY + 56;
        int tableBottom = panelY + panelHeight - 48;
        int rowHeight = Math.max(9, (tableBottom - tableTop) / 10);
        int rankX = panelX + 26;
        int nameX = panelX + 74;
        int scoreRight = panelX + panelWidth - 24;
        int tableHeaderY = tableTop - 13;
        graphics.drawString(font, "#", rankX, tableHeaderY, MUTED, false);
        graphics.drawString(font, "PLAYER", nameX, tableHeaderY, MUTED, false);
        String scoreLabel = "SCORE";
        graphics.drawString(font, scoreLabel, scoreRight - font.width(scoreLabel),
            tableHeaderY, MUTED, false);

        if (!receivedServerResponse) {
            String message = connectionAvailable
                ? "CONNECTING TO SERVER TOP..."
                : "JOIN A WORLD WITH NEON SERPENT TO VIEW TOP";
            graphics.drawCenteredString(font, fitText(message, panelWidth - 44),
                panelX + panelWidth / 2, tableTop + 35, WHITE);
            if (!connectionAvailable) {
                graphics.drawCenteredString(font, "The ranking is saved separately by each world/server.",
                    panelX + panelWidth / 2, tableTop + 51, MUTED);
            }
        } else if (serverEntries.isEmpty()) {
            graphics.drawCenteredString(font, "NO SCORES YET",
                panelX + panelWidth / 2, tableTop + 34, CYAN);
            graphics.drawCenteredString(font, "Finish a run to claim the first place.",
                panelX + panelWidth / 2, tableTop + 50, MUTED);
        } else {
            int rows = Math.min(10, serverEntries.size());
            for (int i = 0; i < rows; i++) {
                Entry entry = serverEntries.get(i);
                int y = tableTop + i * rowHeight;
                int bottom = y + rowHeight - 1;
                graphics.fill(panelX + 16, y, panelX + panelWidth - 16, bottom,
                    (i & 1) == 0 ? 0x55304759 : 0x33203343);
                int color = i == 0 ? LIME : i < 3 ? PURPLE : WHITE;
                graphics.drawString(font, String.format("%02d", i + 1),
                    rankX, y + Math.max(0, (rowHeight - 8) / 2), color, false);
                int nameMax = Math.max(20, scoreRight - nameX - 66);
                graphics.drawString(font, fitText(entry.name(), nameMax),
                    nameX, y + Math.max(0, (rowHeight - 8) / 2), WHITE, false);
                String score = String.format("%07d", entry.score());
                graphics.drawString(font, score, scoreRight - font.width(score),
                    y + Math.max(0, (rowHeight - 8) / 2), color, false);
            }
        }

        int buttonY = panelY + panelHeight - 28;
        refreshButton = new HitBox(panelX + 18, buttonY, 82, 20);
        backButton = new HitBox(panelX + panelWidth - 130, buttonY, 112, 20);
        drawButton(graphics, refreshButton, "REFRESH",
            refreshButton.contains(mouseX, mouseY), connectionAvailable, CYAN);
        drawButton(graphics, backButton, "BACK TO GAME",
            backButton.contains(mouseX, mouseY), true, PURPLE);
        graphics.drawCenteredString(font, "Scores are shared only with players on this world/server.",
            panelX + panelWidth / 2, buttonY - 13, MUTED);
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
        int border = !enabled ? 0xFF354651 : hovered ? accent : 0xFF527083;
        int fill = !enabled ? 0x22131D25 : hovered ? 0x5545B8C0 : 0x33203443;
        int textColor = !enabled ? 0xFF647784 : hovered ? accent : WHITE;
        graphics.fill(box.x(), box.y(), box.x() + box.width(), box.y() + box.height(), fill);
        graphics.fill(box.x(), box.y(), box.x() + box.width(), box.y() + 1, border);
        graphics.fill(box.x(), box.y() + box.height() - 1,
            box.x() + box.width(), box.y() + box.height(), border);
        graphics.drawCenteredString(font, label, box.x() + box.width() / 2,
            box.y() + (box.height() - 8) / 2, textColor);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_1) {
            if (refreshButton.contains(click.x(), click.y())) {
                requestTop();
                return true;
            }
            if (backButton.contains(click.x(), click.y())) {
                Minecraft.getInstance().setScreen(parent);
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            Minecraft.getInstance().setScreen(parent);
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    private record Entry(String name, int score) {
    }

    private record HitBox(int x, int y, int width, int height) {
        private static final HitBox EMPTY = new HitBox(-10_000, -10_000, 0, 0);

        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX <= x + width
                && mouseY >= y && mouseY <= y + height;
        }
    }
}
