package com.riley.freecam.client.gui;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.platform.InputConstants;

import com.riley.freecam.client.feature.Category;
import com.riley.freecam.client.feature.Feature;
import com.riley.freecam.client.feature.FeatureManager;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class KeybindsScreen extends Screen {
    private static final int PANEL_X = 8;
    private static final int PANEL_Y = 8;
    private static final int PANEL_WIDTH = 190;
    private static final int KEY_BOX_WIDTH = 70;
    private static final int ROW_HEIGHT = 14;
    private static final int HEADER_HEIGHT = 16;
    private static final int PADDING = 4;

    private final List<Row> rows = new ArrayList<>();
    private Feature listeningFor;

    public KeybindsScreen() {
        super(Component.literal("Keybinds"));
    }

    @Override
    protected void init() {
        rows.clear();

        Map<Category, List<Feature>> byCategory = new EnumMap<>(Category.class);
        for (Feature feature : FeatureManager.getInstance().getFeatures()) {
            byCategory.computeIfAbsent(feature.getCategory(),
                c -> new ArrayList<>()).add(feature);
        }

        int y = PANEL_Y + PADDING + HEADER_HEIGHT;
        for (Category category : Category.values()) {
            List<Feature> features = byCategory.get(category);
            if (features == null || features.isEmpty()) {
                continue;
            }

            rows.add(Row.header(category, y));
            y += ROW_HEIGHT;

            for (Feature feature : features) {
                rows.add(Row.feature(feature, y));
                y += ROW_HEIGHT;
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY,
        float partialTick) {
        int panelBottom = rows.isEmpty() ? PANEL_Y + PADDING + HEADER_HEIGHT
            : rows.get(rows.size() - 1).y + ROW_HEIGHT;
        int panelHeight = panelBottom - PANEL_Y + PADDING;

        graphics.fill(PANEL_X, PANEL_Y, PANEL_X + PANEL_WIDTH,
            PANEL_Y + panelHeight, 0xC0101010);
        graphics.fill(PANEL_X, PANEL_Y, PANEL_X + PANEL_WIDTH,
            PANEL_Y + HEADER_HEIGHT, 0xF0202020);
        graphics.drawCenteredString(font, getTitle(), PANEL_X + PANEL_WIDTH / 2,
            PANEL_Y + 4, 0xFFFFFF);

        for (Row row : rows) {
            row.render(graphics, font, mouseX, mouseY, listeningFor);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (Row row : rows) {
                if (row.feature != null && row.isKeyBoxHovered(mouseX, mouseY)) {
                    listeningFor = row.feature;
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (listeningFor != null) {
            if (keyCode != GLFW.GLFW_KEY_ESCAPE) {
                listeningFor.setKeyCode(keyCode);
            } else {
                listeningFor.setKeyCode(Feature.NO_KEY);
            }

            listeningFor = null;
            FeatureManager.getInstance().saveKeybinds();
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static final class Row {
        final Feature feature;
        final Category category;
        final int y;

        private Row(Category category, Feature feature, int y) {
            this.category = category;
            this.feature = feature;
            this.y = y;
        }

        static Row header(Category category, int y) {
            return new Row(category, null, y);
        }

        static Row feature(Feature feature, int y) {
            return new Row(feature.getCategory(), feature, y);
        }

        boolean isKeyBoxHovered(double mouseX, double mouseY) {
            int boxX = PANEL_X + PANEL_WIDTH - PADDING - KEY_BOX_WIDTH;
            return mouseX >= boxX && mouseX <= boxX + KEY_BOX_WIDTH && mouseY >= y
                && mouseY <= y + ROW_HEIGHT - 2;
        }

        void render(GuiGraphics graphics, Font font, int mouseX, int mouseY,
            Feature listeningFor) {
            if (feature == null) {
                graphics.drawString(font, category.getDisplayName(),
                    PANEL_X + PADDING, y + 2, 0xAAAAAA, false);
                return;
            }

            graphics.drawString(font, feature.getName(), PANEL_X + PADDING + 3,
                y + 2, 0xCCCCCC, false);

            int boxX = PANEL_X + PANEL_WIDTH - PADDING - KEY_BOX_WIDTH;
            boolean listening = listeningFor == feature;
            boolean hovered = isKeyBoxHovered(mouseX, mouseY);
            int bg = listening ? 0xFF2E8B57 : hovered ? 0xFF3A3A3A : 0xFF2A2A2A;
            graphics.fill(boxX, y, boxX + KEY_BOX_WIDTH, y + ROW_HEIGHT - 2, bg);

            String label = listening ? "> Press a key <" : keyLabel(feature);
            int textX = boxX + (KEY_BOX_WIDTH - font.width(label)) / 2;
            graphics.drawString(font, label, textX, y + 2, 0xFFFFFF, false);
        }

        private String keyLabel(Feature feature) {
            if (!feature.hasKeyBound()) {
                return "None";
            }

            return InputConstants.Type.KEYSYM.getOrCreate(feature.getKeyCode())
                .getDisplayName().getString();
        }
    }
}
