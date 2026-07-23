package com.riley.freecam.client.feature;

public class BooleanSetting implements Setting {
    private final String name;
    private boolean value;
    private BooleanSetting inlineToggle;

    public BooleanSetting(String name, boolean defaultValue) {
        this.name = name;
        this.value = defaultValue;
    }

    @Override
    public String getName() {
        return name;
    }

    public boolean get() {
        return value;
    }

    public void set(boolean value) {
        this.value = value;
    }

    public void toggle() {
        set(!value);
    }

    public BooleanSetting withInlineToggle(BooleanSetting toggle) {
        this.inlineToggle = toggle;
        return this;
    }

    public BooleanSetting getInlineToggle() {
        return inlineToggle;
    }
}
