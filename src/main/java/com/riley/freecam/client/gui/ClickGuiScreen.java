package com.riley.freecam.client.gui;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.riley.freecam.client.feature.BooleanSetting;
import com.riley.freecam.client.feature.Category;
import com.riley.freecam.client.feature.Feature;
import com.riley.freecam.client.feature.FeatureManager;
import com.riley.freecam.client.feature.Setting;
import com.riley.freecam.client.feature.SliderSetting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ClickGuiScreen extends Screen {
    private static final int PANEL_X = 8;
    private static final int PANEL_Y = 8;
    private static final int PANEL_WIDTH = 180;
    private static final int ROW_HEIGHT = 14;
    private static final int HEADER_HEIGHT = 16;
    private static final int PADDING = 4;
    private static final int ARROW_WIDTH = 11;
    private static final int KEYBINDS_BUTTON_WIDTH = 60;
    private static final int INLINE_TOGGLE_WIDTH = 40;

    private final List<Row> rows = new ArrayList<>();
    private final Set<Feature> expanded = new HashSet<>();
    private SliderSetting draggingSlider;

    public ClickGuiScreen() {
        super(Component.literal("Sushi Freecam"));
    }

    @Override
    protected void init() {
        rebuildRows();
    }

    private void rebuildRows() {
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

                if (expanded.contains(feature)) {
                    for (Setting setting : feature.getSettings()) {
                        rows.add(Row.setting(feature, setting, y));
                        y += ROW_HEIGHT;
                    }
                }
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
        graphics.drawString(font, getTitle(), PANEL_X + PADDING, PANEL_Y + 4,
            0xFFFFFF, false);

        boolean keybindsHovered = isKeybindsButtonHovered(mouseX, mouseY);
        int keybindsX = PANEL_X + PANEL_WIDTH - PADDING - KEYBINDS_BUTTON_WIDTH;
        graphics.fill(keybindsX, PANEL_Y + 2, keybindsX + KEYBINDS_BUTTON_WIDTH,
            PANEL_Y + HEADER_HEIGHT - 2, keybindsHovered ? 0xFF3A3A3A : 0xFF2A2A2A);
        graphics.drawCenteredString(font, "Keybinds",
            keybindsX + KEYBINDS_BUTTON_WIDTH / 2, PANEL_Y + 4, 0xFFFFFF);

        for (Row row : rows) {
            row.render(graphics, font, mouseX, mouseY);
        }
    }

    private boolean isKeybindsButtonHovered(double mouseX, double mouseY) {
        int keybindsX = PANEL_X + PANEL_WIDTH - PADDING - KEYBINDS_BUTTON_WIDTH;
        return mouseX >= keybindsX && mouseX <= keybindsX + KEYBINDS_BUTTON_WIDTH
            && mouseY >= PANEL_Y + 2 && mouseY <= PANEL_Y + HEADER_HEIGHT - 2;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (isKeybindsButtonHovered(mouseX, mouseY)) {
                Minecraft.getInstance().setScreen(new KeybindsScreen());
                return true;
            }

            for (Row row : rows) {
                if (row.setting instanceof BooleanSetting booleanSetting) {
                    if (booleanSetting.getInlineToggle() != null
                        && row.isInlineToggleHovered(mouseX, mouseY)) {
                        booleanSetting.getInlineToggle().toggle();
                        return true;
                    }

                    if (row.isHovered(mouseX, mouseY)) {
                        booleanSetting.toggle();
                        return true;
                    }
                } else if (row.setting instanceof SliderSetting sliderSetting) {
                    if (row.isHovered(mouseX, mouseY)) {
                        updateSliderFromMouseX(sliderSetting, mouseX);
                        draggingSlider = sliderSetting;
                        return true;
                    }
                }

                if (row.feature != null && row.setting == null) {
                    if (row.isArrowHovered(mouseX, mouseY)) {
                        toggleExpanded(row.feature);
                        return true;
                    }

                    if (row.isHovered(mouseX, mouseY)) {
                        row.feature.toggle();
                        return true;
                    }
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX,
        double dragY) {
        if (draggingSlider != null) {
            updateSliderFromMouseX(draggingSlider, mouseX);
            return true;
        }

        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingSlider = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private static void updateSliderFromMouseX(SliderSetting slider, double mouseX) {
        int rowStart = PANEL_X + PADDING;
        int rowEnd = PANEL_X + PANEL_WIDTH - PADDING;
        slider.setFromFraction((mouseX - rowStart) / (double) (rowEnd - rowStart));
    }

    private void toggleExpanded(Feature feature) {
        if (!expanded.remove(feature)) {
            expanded.add(feature);
        }

        rebuildRows();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static final class Row {
        final Feature feature;
        final Setting setting;
        final Category category;
        final int y;

        private Row(Category category, Feature feature, Setting setting,
            int y) {
            this.category = category;
            this.feature = feature;
            this.setting = setting;
            this.y = y;
        }

        static Row header(Category category, int y) {
            return new Row(category, null, null, y);
        }

        static Row feature(Feature feature, int y) {
            return new Row(feature.getCategory(), feature, null, y);
        }

        static Row setting(Feature feature, Setting setting, int y) {
            return new Row(feature.getCategory(), feature, setting, y);
        }

        boolean isHovered(double mouseX, double mouseY) {
            return mouseX >= PANEL_X + PADDING
                && mouseX <= PANEL_X + PANEL_WIDTH - PADDING && mouseY >= y
                && mouseY <= y + ROW_HEIGHT - 2;
        }

        boolean isArrowHovered(double mouseX, double mouseY) {
            int arrowX = PANEL_X + PANEL_WIDTH - PADDING - ARROW_WIDTH;
            return mouseX >= arrowX && mouseX <= PANEL_X + PANEL_WIDTH - PADDING
                && mouseY >= y && mouseY <= y + ROW_HEIGHT - 2;
        }

        boolean isInlineToggleHovered(double mouseX, double mouseY) {
            int toggleX = PANEL_X + PANEL_WIDTH - PADDING - INLINE_TOGGLE_WIDTH;
            return mouseX >= toggleX && mouseX <= PANEL_X + PANEL_WIDTH - PADDING
                && mouseY >= y && mouseY <= y + ROW_HEIGHT - 2;
        }

        void render(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
            if (feature == null) {
                graphics.drawString(font, category.getDisplayName(),
                    PANEL_X + PADDING, y + 2, 0xAAAAAA, false);
                return;
            }

            if (setting instanceof BooleanSetting booleanSetting) {
                BooleanSetting inlineToggle = booleanSetting.getInlineToggle();
                int rowEnd = inlineToggle != null
                    ? PANEL_X + PANEL_WIDTH - PADDING - INLINE_TOGGLE_WIDTH
                    : PANEL_X + PANEL_WIDTH - PADDING;

                boolean hovered = mouseX >= PANEL_X + PADDING && mouseX <= rowEnd
                    && mouseY >= y && mouseY <= y + ROW_HEIGHT - 2;
                int bg = hovered ? 0xFF3A3A3A : 0xFF262626;
                graphics.fill(PANEL_X + PADDING + 6, y, rowEnd, y + ROW_HEIGHT - 2, bg);

                String box = booleanSetting.get() ? "[x]" : "[ ]";
                graphics.drawString(font, box, PANEL_X + PADDING + 9, y + 2,
                    booleanSetting.get() ? 0xFFFFFF : 0xAAAAAA, false);
                graphics.drawString(font, booleanSetting.getName(),
                    PANEL_X + PADDING + 30, y + 2, 0xCCCCCC, false);

                if (inlineToggle != null) {
                    boolean toggleHovered = isInlineToggleHovered(mouseX, mouseY);
                    boolean toggleOn = inlineToggle.get();
                    int toggleBg = toggleOn ? 0xFF2E8B57
                        : toggleHovered ? 0xFF3A3A3A : 0x00000000;
                    graphics.fill(rowEnd, y, PANEL_X + PANEL_WIDTH - PADDING,
                        y + ROW_HEIGHT - 2, toggleBg);
                    graphics.drawCenteredString(font, inlineToggle.getName(),
                        rowEnd + INLINE_TOGGLE_WIDTH / 2, y + 2,
                        toggleOn ? 0xFFFFFF : 0xAAAAAA);
                }
                return;
            }

            if (setting instanceof SliderSetting sliderSetting) {
                int rowStart = PANEL_X + PADDING;
                int rowEnd = PANEL_X + PANEL_WIDTH - PADDING;

                boolean hovered = mouseX >= rowStart && mouseX <= rowEnd
                    && mouseY >= y && mouseY <= y + ROW_HEIGHT - 2;
                graphics.fill(rowStart, y, rowEnd, y + ROW_HEIGHT - 2,
                    hovered ? 0xFF3A3A3A : 0xFF262626);

                int fillWidth = (int) Math.round((rowEnd - rowStart) * sliderSetting.getFraction());
                if (fillWidth > 0) {
                    graphics.fill(rowStart, y, rowStart + fillWidth, y + ROW_HEIGHT - 2, 0xFF2E8B57);
                }

                String label = String.format("%s: %.2f", sliderSetting.getName(), sliderSetting.get());
                graphics.drawCenteredString(font, label, rowStart + (rowEnd - rowStart) / 2,
                    y + 2, 0xFFFFFF);
                return;
            }

            boolean hasSettings = !feature.getSettings().isEmpty();
            int nameEnd = hasSettings
                ? PANEL_X + PANEL_WIDTH - PADDING - ARROW_WIDTH
                : PANEL_X + PANEL_WIDTH - PADDING;

            boolean hoveredName = mouseX >= PANEL_X + PADDING && mouseX <= nameEnd
                && mouseY >= y && mouseY <= y + ROW_HEIGHT - 2;
            int bg = feature.isEnabled() ? 0xFF2E8B57
                : hoveredName ? 0xFF3A3A3A : 0xFF2A2A2A;
            graphics.fill(PANEL_X + PADDING, y, nameEnd, y + ROW_HEIGHT - 2, bg);

            int textColor = feature.isEnabled() ? 0xFFFFFF : 0xCCCCCC;
            graphics.drawString(font, feature.getName(), PANEL_X + PADDING + 3,
                y + 2, textColor, false);

            if (hasSettings) {
                boolean hoveredArrow = isArrowHovered(mouseX, mouseY);
                graphics.fill(nameEnd, y, PANEL_X + PANEL_WIDTH - PADDING,
                    y + ROW_HEIGHT - 2, hoveredArrow ? 0xFF3A3A3A : 0xFF232323);
                graphics.drawCenteredString(font, "v",
                    nameEnd + ARROW_WIDTH / 2, y + 2, 0xFFFFFF);
            }
        }
    }
}
