package com.heypixel.heypixelmod.obsoverlay.ui;

import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.values.Value;
import com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.FloatValue;

import java.util.ArrayList;
import java.util.List;

/**
 * ClickGUI Setting Adapter
 */
public class ClickGUIAdapter {
    
    public static class BooleanSetting {
        private final BooleanValue value;
        
        public BooleanSetting(BooleanValue value) {
            this.value = value;
        }
        
        public String getName() { return value.getName(); }
        public boolean getValue() { return value.getCurrentValue(); }
        public void toggle() { value.setCurrentValue(!value.getCurrentValue()); }
        public boolean isVisible() { return value.isVisible(); }
    }
    
    public static class NumberSetting {
        private final FloatValue value;

        public NumberSetting(FloatValue value) {
            this.value = value;
        }

        public String getName() { return value.getName(); }
        public float getValue() { return value.getCurrentValue(); }
        public float getMin() { return value.getMinValue(); }
        public float getMax() { return value.getMaxValue(); }

        public void setClampedValue(float val) {
            float clamped = Math.max(getMin(), Math.min(getMax(), val));
            value.setCurrentValue(clamped);
        }

        public float getProgress() {
            return (getValue() - getMin()) / (getMax() - getMin());
        }
    }
    
    public static List<BooleanSetting> getBooleanSettings(Module mod) {
        List<BooleanSetting> settings = new ArrayList<>();
        if (Naven.getInstance() != null && Naven.getInstance().getValueManager() != null) {
            for (Value v : Naven.getInstance().getValueManager().getValuesByHasValue(mod)) {
                if (v instanceof BooleanValue bv) {
                    settings.add(new BooleanSetting(bv));
                }
            }
        }
        return settings;
    }
    
    public static List<NumberSetting> getNumberSettings(Module mod) {
        List<NumberSetting> settings = new ArrayList<>();
        if (Naven.getInstance() != null && Naven.getInstance().getValueManager() != null) {
            for (Value v : Naven.getInstance().getValueManager().getValuesByHasValue(mod)) {
                if (v instanceof FloatValue fv) {
                    settings.add(new NumberSetting(fv));
                }
            }
        }
        return settings;
    }
}
