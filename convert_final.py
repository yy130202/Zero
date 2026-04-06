# -*- coding: utf-8 -*-
"""
Convert Fabric ClickGUI to Forge compatible version
"""

with open('D:/NavenBeta/ClickGUI.java', 'r', encoding='utf-8') as f:
    content = f.read()

# 1. Package name
content = content.replace('package wft.zero.client.ui;', 'package com.heypixel.heypixelmod.obsoverlay.ui;')

# 2. Import statements - Fabric to Forge
content = content.replace('import net.minecraft.client.gui.DrawContext;', 'import net.minecraft.client.gui.GuiGraphics;')
content = content.replace('import net.minecraft.client.gui.screen.Screen;', 'import net.minecraft.client.gui.screens.Screen;')
content = content.replace('import net.minecraft.text.Text;', 'import net.minecraft.network.chat.Component;')

# 3. ZeroClient to Naven
content = content.replace('import wft.zero.client.ZeroClient;', 'import com.heypixel.heypixelmod.obsoverlay.Naven;')
content = content.replace('ZeroClient.VER', '"0202"')
content = content.replace('ZeroClient.user', 'mc.player.getName().getString()')

# 4. Module/Category/ModuleManager imports
content = content.replace('import wft.zero.client.module.Category;', 'import com.heypixel.heypixelmod.obsoverlay.modules.Category;')
content = content.replace('import wft.zero.client.module.Module;', 'import com.heypixel.heypixelmod.obsoverlay.modules.Module;')
content = content.replace('import wft.zero.client.module.ModuleManager;', 'import com.heypixel.heypixelmod.obsoverlay.modules.ModuleManager;')

# 5. Setting imports - use adapter
content = content.replace('import wft.zero.client.module.setting.BooleanSetting;', 'import com.heypixel.heypixelmod.obsoverlay.ui.ClickGUIAdapter.BooleanSetting;')
content = content.replace('import wft.zero.client.module.setting.NumberSetting;', 'import com.heypixel.heypixelmod.obsoverlay.ui.ClickGUIAdapter.NumberSetting;')
content = content.replace('import wft.zero.client.module.setting.Setting;', 'import com.heypixel.heypixelmod.obsoverlay.ui.ClickGUIAdapter.BooleanSetting;')

# 6. Screen constructor
content = content.replace('super(Text.literal("ClickGUI"));', 'super(Component.literal("Zero ClickGUI"));')

# 7. client to mc
content = content.replace('client.getWindow()', 'mc.getWindow()')

# 8. Add mc field after class declaration
old_class = 'public class ClickGUI extends Screen {'
new_class = '''public class ClickGUI extends Screen {
    private static final net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();'''
content = content.replace(old_class, new_class)

# 9. ModuleManager method
content = content.replace('ModuleManager.getByCategory(', 'ModuleManager.getModulesByCategory(')

# 10. Module methods
content = content.replace('mod.isEnable()', 'mod.isEnabled()')
content = content.replace('Module::isEnable', 'Module::isEnabled')
content = content.replace('mod.getCnname()', 'mod.getCnName()')

# 11. Settings - use adapter
old_settings = 'List<Setting<?>> settings = mod.getSettings();'
new_settings = '''List<BooleanSetting> boolSettings = ClickGUIAdapter.getBooleanSettings(mod);
                List<NumberSetting> numSettings = ClickGUIAdapter.getNumberSettings(mod);'''
content = content.replace(old_settings, new_settings)

# 12. Fix setting iteration
old_iter = 'for (Setting<?> setting : settings) {'
new_iter = 'for (BooleanSetting bs : boolSettings) {'
content = content.replace(old_iter, new_iter)

# 13. Fix BooleanSetting check
old_bool = 'if (setting instanceof BooleanSetting bs) {'
new_bool = '// Boolean setting'
content = content.replace(old_bool, new_bool)

old_number = '} else if (setting instanceof NumberSetting ns) {'
new_number = 'for (NumberSetting ns : numSettings) {'
content = content.replace(old_number, new_number)

# 14. Fix setting toggle
content = content.replace('bs.toggle(); return true;', 'bs.toggle(); return true;')

# 15. Fix Number methods
content = content.replace('ns.getMin()', 'ns.getMin()')
content = content.replace('ns.getMax()', 'ns.getMax()')

# 16. Fix Window methods for Forge
content = content.replace('.getFramebufferWidth()', '.getFramebufferWidth()')
content = content.replace('.getFramebufferHeight()', '.getFramebufferHeight()')
content = content.replace('.getScaleFactor()', '.getGuiScale()')
content = content.replace('.getScaledWidth()', '.getGuiScaledWidth()')
content = content.replace('.getScaledHeight()', '.getGuiScaledHeight()')

# 17. Fix NanoVG font loading
content = content.replace('NanoVG.nvgCreateFontMem(vg, "wryh", fontBuffer, false);', 
    'NanoVG.nvgCreateFontMem(vg, "wryh", fontBuffer, 0);')

# 18. Fix ZeroClient reference in render
content = content.replace('ZeroClient.user', 'mc.player.getName().getString()')

# 19. Add imports for adapter
old_imports_end = 'import java.util.List;'
new_imports = '''import java.util.List;
import com.heypixel.heypixelmod.obsoverlay.ui.ClickGUIAdapter;'''
content = content.replace(old_imports_end, new_imports)

# Write output
with open('D:/NavenBeta/src/main/java/com/heypixel/heypixelmod/obsoverlay/ui/ClickGUI.java', 'w', encoding='utf-8') as f:
    f.write(content)

print("Conversion complete!")
