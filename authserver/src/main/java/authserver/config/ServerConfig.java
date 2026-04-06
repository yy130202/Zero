package authserver.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.security.SecureRandom;

public class ServerConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String CONFIG_FILE = "config.json";

    private int port;
    private boolean encrypted;
    private String encryptionKey;

    public ServerConfig() {
        // 默认配置
        this.port = 25899;
        this.encrypted = true;
        // 生成随机密钥
        this.encryptionKey = generateRandomKey();
    }

    /**
     * 生成随机的加密密钥（32字节 = 256位）
     */
    private static String generateRandomKey() {
        SecureRandom random = new SecureRandom();
        byte[] keyBytes = new byte[32];
        random.nextBytes(keyBytes);
        
        // 转换为十六进制字符串
        StringBuilder hexString = new StringBuilder();
        for (byte b : keyBytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }

    public static ServerConfig load() {
        File configFile = new File(CONFIG_FILE);
        if (configFile.exists()) {
            try (FileReader reader = new FileReader(configFile)) {
                ServerConfig config = GSON.fromJson(reader, ServerConfig.class);
                // 确保密钥存在且不为空
                if (config.getEncryptionKey() == null || config.getEncryptionKey().isEmpty()) {
                    config.setEncryptionKey(generateRandomKey());
                    config.save();
                }
                return config;
            } catch (IOException e) {
                System.err.println("Failed to load config: " + e.getMessage());
                return new ServerConfig();
            }
        }
        ServerConfig config = new ServerConfig();
        config.save();
        System.out.println("Generated new encryption key: " + config.getEncryptionKey());
        System.out.println("Please use this key in the client configuration!");
        return config;
    }

    public void save() {
        try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
            GSON.toJson(this, writer);
        } catch (IOException e) {
            System.err.println("Failed to save config: " + e.getMessage());
        }
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public boolean isEncrypted() {
        return encrypted;
    }

    public void setEncrypted(boolean encrypted) {
        this.encrypted = encrypted;
    }

    public String getEncryptionKey() {
        return encryptionKey;
    }

    public void setEncryptionKey(String encryptionKey) {
        this.encryptionKey = encryptionKey;
    }
}