package authserver.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class KeyManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String KEYS_FILE = "keys.json";
    
    private final Map<String, KeyData> keys;  // rawKey -> KeyData

    public KeyManager() {
        this.keys = new ConcurrentHashMap<>();
        loadKeys();
    }

    /**
     * 生成卡密
     * @param type 卡密类型
     * @param rawKey 原始卡密（如果为null则自动生成）
     * @return 生成的原始卡密
     */
    public String generateKey(KeyData.KeyType type, String rawKey) {
        if (rawKey == null) {
            rawKey = KeyData.generateKey();
        }
        
        KeyData keyData = new KeyData(rawKey, type);
        keys.put(rawKey, keyData);
        
        saveKeys();
        return rawKey;
    }

    /**
     * 生成指定数量的卡密
     * @param type 卡密类型
     * @param count 数量
     * @return 生成的原始卡密列表
     */
    public List<String> generateKeys(KeyData.KeyType type, int count) {
        List<String> generatedKeys = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String rawKey = generateKey(type, null);
            generatedKeys.add(rawKey);
        }
        return generatedKeys;
    }

    /**
     * 验证并使用卡密
     * @param rawKey 用户输入的原始卡密
     * @param username 使用者用户名
     * @return KeyData对象，如果卡密无效或已使用则返回null
     */
    public KeyData useKey(String rawKey, String username) {
        KeyData keyData = keys.get(rawKey);
        if (keyData == null || keyData.isUsed()) {
            return null;
        }
        
        keyData.markUsed(username);
        saveKeys();
        return keyData;
    }

    /**
     * 获取卡密信息
     * @param rawKey 原始卡密
     * @return KeyData对象，如果不存在则返回null
     */
    public KeyData getKey(String rawKey) {
        return keys.get(rawKey);
    }

    /**
     * 获取所有卡密
     * @return 所有卡密的列表
     */
    public List<KeyData> getAllKeys() {
        return new ArrayList<>(keys.values());
    }

    /**
     * 获取未使用的卡密
     * @return 未使用的卡密列表
     */
    public List<KeyData> getUnusedKeys() {
        List<KeyData> unusedKeys = new ArrayList<>();
        for (KeyData key : keys.values()) {
            if (!key.isUsed()) {
                unusedKeys.add(key);
            }
        }
        return unusedKeys;
    }

    /**
     * 删除卡密
     * @param rawKey 原始卡密
     * @return 是否删除成功
     */
    public boolean deleteKey(String rawKey) {
        KeyData removed = keys.remove(rawKey);
        if (removed != null) {
            saveKeys();
            return true;
        }
        return false;
    }

    /**
     * 清空所有卡密
     */
    public void clearAllKeys() {
        keys.clear();
        saveKeys();
    }

    /**
     * 保存卡密到文件
     */
    private void saveKeys() {
        try (Writer writer = new FileWriter(KEYS_FILE)) {
            GSON.toJson(keys.values(), writer);
        } catch (IOException e) {
            System.err.println("Failed to save keys: " + e.getMessage());
        }
    }

    /**
     * 从文件加载卡密
     */
    private void loadKeys() {
        File file = new File(KEYS_FILE);
        if (!file.exists()) {
            return;
        }
        
        try (Reader reader = new FileReader(file)) {
            Type listType = new TypeToken<List<KeyData>>(){}.getType();
            List<KeyData> keyList = GSON.fromJson(reader, listType);
            
            if (keyList != null) {
                for (KeyData key : keyList) {
                    keys.put(key.getRawKey(), key);
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to load keys: " + e.getMessage());
        }
    }

    /**
     * 获取统计信息
     */
    public String getStatistics() {
        int total = keys.size();
        int used = 0;
        int unused = 0;
        int week = 0, month = 0, permanent = 0;
        
        for (KeyData key : keys.values()) {
            if (key.isUsed()) {
                used++;
            } else {
                unused++;
            }
            
            switch (key.getType()) {
                case WEEK -> week++;
                case MONTH -> month++;
                case PERMANENT -> permanent++;
            }
        }
        
        return String.format("总卡密: %d | 已使用: %d | 未使用: %d | 周卡: %d | 月卡: %d | 永久卡: %d",
                total, used, unused, week, month, permanent);
    }
}