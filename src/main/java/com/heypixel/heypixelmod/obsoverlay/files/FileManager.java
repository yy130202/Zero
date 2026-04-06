package com.heypixel.heypixelmod.obsoverlay.files;

import com.google.gson.Gson;
import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.files.Config.ModuleData;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleManager;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.render.Scoreboard;
import com.heypixel.heypixelmod.obsoverlay.ui.ClickGUI;
import com.heypixel.heypixelmod.obsoverlay.utils.FriendManager;
import com.heypixel.heypixelmod.obsoverlay.values.Value;
import com.heypixel.heypixelmod.obsoverlay.values.ValueType;
import com.heypixel.heypixelmod.obsoverlay.values.impl.DragValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.ModeValue;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class FileManager {
    public static final Logger logger = LogManager.getLogger(FileManager.class);
    public static final File clientFolder = new File(System.getenv("APPDATA"), Naven.CLIENT_NAME);
    public static final File configFolder = new File(Minecraft.getInstance().gameDirectory, "config/Naven");
    private final Gson gson = new Gson();
    private final File configFile;
    private Config config;

    public FileManager() {
        //noinspection ResultOfMethodCallIgnored
        clientFolder.mkdirs();
        //noinspection ResultOfMethodCallIgnored
        configFolder.mkdirs();
        this.configFile = new File(clientFolder, "config.json");
        this.config = new Config();
    }

    public Config getConfig() {
        return config;
    }

    public void load() {
        if (configFile.exists()) {
            try (Reader reader = new InputStreamReader(Files.newInputStream(configFile.toPath()), StandardCharsets.UTF_8)) {
                config = gson.fromJson(reader, Config.class);
                if (config == null) config = new Config();
                logger.info("Loaded config from JSON.");
            } catch (Exception e) {
                logger.error("Failed to load JSON config!", e);
                config = new Config();
            }
        } else {
            logger.info("No config found. Loading defaults.");
        }

        applyConfig();

    }

    public void save() {
        updateConfigFromRuntime();
        try (Writer writer = new OutputStreamWriter(Files.newOutputStream(configFile.toPath()), StandardCharsets.UTF_8)) {
            gson.toJson(config, writer);
            logger.info("Saved config to JSON.");
        } catch (Exception e) {
            logger.error("Failed to save JSON config!", e);
        }
    }

    public void loadConfigFromString(String json) {
        try {
            config = gson.fromJson(json, Config.class);
            if (config == null) config = new Config();
            applyConfig();
            logger.info("Loaded config from Cloud String.");
        } catch (Exception e) {
            logger.error("Failed to load Cloud config!", e);
        }
    }

    public String saveConfigToString() {
        updateConfigFromRuntime();
        return gson.toJson(config);
    }

    public void saveConfig(String configName) throws IOException {
        updateConfigFromRuntime();
        File configFile = new File(configFolder, configName + ".json");
        try (Writer writer = new OutputStreamWriter(Files.newOutputStream(configFile.toPath()), StandardCharsets.UTF_8)) {
            gson.toJson(config, writer);
            logger.info("Saved config to: {}", configFile.getAbsolutePath());
        }
    }

    public void loadConfig(String configName) throws IOException {
        File configFile = new File(configFolder, configName + ".json");
        if (!configFile.exists()) {
            throw new FileNotFoundException("配置文件不存在: " + configName);
        }
        
        try (Reader reader = new InputStreamReader(Files.newInputStream(configFile.toPath()), StandardCharsets.UTF_8)) {
            config = gson.fromJson(reader, Config.class);
            if (config == null) config = new Config();
            applyConfig();
            logger.info("Loaded config from: {}", configFile.getAbsolutePath());
        }
    }

    private void applyConfig() {
        ModuleManager moduleManager = Naven.getInstance().getModuleManager();

        // Modules & Values
        for (Map.Entry<String, ModuleData> entry : config.modules.entrySet()) {
            try {
                Module module = moduleManager.getModule(entry.getKey());
                ModuleData data = entry.getValue();
                module.setKey(data.key);
                module.setEnabled(data.enabled);

                for (Map.Entry<String, Object> valEntry : data.values.entrySet()) {
                    try {
                        Value value = Naven.getInstance().getValueManager().getValue(module, valEntry.getKey());
                        if (value != null && module instanceof Scoreboard && value.getValueType() == ValueType.DRAG) {
                            continue;
                        }
                        applyValue(value, valEntry.getValue());
                    } catch (Exception ex) {
                        // 旧配置中存在已删除/重命名的 value key，跳过该条继续加载其他值
                        try {
                            if ("Scoreboard".equals(module.getEnName()) && "ArrayList Font".equals(valEntry.getKey())) {
                                Value fallback = Naven.getInstance().getValueManager().getValue(module, "Font");
                                applyValue(fallback, valEntry.getValue());
                            }
                        } catch (Exception ignored) {}
                    }
                }
            } catch (Exception e) {
                logger.warn("Module or value not found: {}", entry.getKey());
            }
        }

        // Friends
        FriendManager.getFriends().clear();
        for (String friend : config.friends) {
            FriendManager.addFriend(friend);
        }

        // GUI
        ClickGUI.windowX = config.gui.x;
        ClickGUI.windowY = config.gui.y;
        ClickGUI.windowWidth = config.gui.width;
        ClickGUI.windowHeight = config.gui.height;

        // Proxy update
        // We might want to set the ProxyData back to runtime if needed, but CommandProxy usually reads from Config directly now.
        // But if there is any other place using ProxyFile static fields (which we deleted), we need to ensure everything uses Config.
    }

    private void applyValue(Value value, Object val) {
        if (val == null) return;
        switch (value.getValueType()) {
            case BOOLEAN:
                if (val instanceof Boolean) value.getBooleanValue().setCurrentValue((Boolean) val);
                break;
            case FLOAT:
                if (val instanceof Number) value.getFloatValue().setCurrentValue(((Number) val).floatValue());
                break;
            case STRING:
                if (val instanceof String) value.getStringValue().setCurrentValue((String) val);
                break;
            case MODE:
                if (val instanceof Number) {
                    int idx = ((Number) val).intValue();
                    ModeValue mv = value.getModeValue();
                    if (idx >= 0 && idx < mv.getValues().length) {
                        mv.setCurrentValue(idx);
                    }
                }
                break;
            case DRAG:
                if (val instanceof Map<?, ?> map) {
                    DragValue dv = value.getDragValue();
                    if (map.containsKey("x") && map.get("x") instanceof Number) {
                        dv.setX(((Number) map.get("x")).floatValue());
                    }
                    if (map.containsKey("y") && map.get("y") instanceof Number) {
                        dv.setY(((Number) map.get("y")).floatValue());
                    }
                }
                break;
        }
    }

    private void updateConfigFromRuntime() {
        ModuleManager moduleManager = Naven.getInstance().getModuleManager();

        // Modules & Values
        config.modules.clear();
        for (Module module : moduleManager.getModules()) {
            ModuleData data = new ModuleData();
            data.key = module.getKey();
            data.enabled = module.isEnabled();

            for (Value value : Naven.getInstance().getValueManager().getValues()) {
                if (value.getKey() == module) { // Check if value belongs to this module
                    switch (value.getValueType()) {
                        case BOOLEAN:
                            data.values.put(value.getName(), value.getBooleanValue().getCurrentValue());
                            break;
                        case FLOAT:
                            data.values.put(value.getName(), value.getFloatValue().getCurrentValue());
                            break;
                        case STRING:
                            data.values.put(value.getName(), value.getStringValue().getCurrentValue());
                            break;
                        case MODE:
                            data.values.put(value.getName(), value.getModeValue().getCurrentValue());
                            break;
                        case DRAG:
                            if (!(module instanceof Scoreboard)) {
                                Map<String, Float> dragData = new HashMap<>();
                                dragData.put("x", value.getDragValue().getX());
                                dragData.put("y", value.getDragValue().getY());
                                data.values.put(value.getName(), dragData);
                            }
                            break;
                    }
                }
            }
            config.modules.put(module.getEnName(), data);
        }

        // Friends
        config.friends = new ArrayList<>(FriendManager.getFriends());

        // GUI
        config.gui.x = ClickGUI.windowX;
        config.gui.y = ClickGUI.windowY;
        config.gui.width = ClickGUI.windowWidth;
        config.gui.height = ClickGUI.windowHeight;
    }
}
