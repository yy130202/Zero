package com.heypixel.heypixelmod.obsoverlay.utils.auth;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public class AuthClient {
    private static final Gson GSON = new Gson();
    private static final String SERVER_URL = "ws://127.0.0.1:25899";
    private static final String CONFIG_FILE = "auth_config.json";
    private static final boolean ENCRYPTED = true;
    private static String ENCRYPTION_KEY = "DefaultEncryptionKey123!";

    // 配置类
    private static class AuthConfig {
        public String encryptionKey;
    }

    // 静态初始化块：加载配置
    static {
        loadConfig();
    }

    /**
     * 从配置文件加载密钥
     */
    private static void loadConfig() {
        try {
            java.io.File configFile = new java.io.File(CONFIG_FILE);
            if (configFile.exists()) {
                try (java.io.FileReader reader = new java.io.FileReader(configFile)) {
                    AuthConfig config = GSON.fromJson(reader, AuthConfig.class);
                    if (config != null && config.encryptionKey != null && !config.encryptionKey.isEmpty()) {
                        ENCRYPTION_KEY = config.encryptionKey;
                        System.out.println("Loaded encryption key from config file");
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to load auth config: " + e.getMessage());
        }
    }

    /**
     * 保存配置文件
     */
    public static void saveConfig(String key) {
        try {
            ENCRYPTION_KEY = key;
            AuthConfig config = new AuthConfig();
            config.encryptionKey = key;
            
            try (java.io.FileWriter writer = new java.io.FileWriter(CONFIG_FILE)) {
                GSON.toJson(config, writer);
            }
            System.out.println("Saved encryption key to config file");
        } catch (Exception e) {
            System.err.println("Failed to save auth config: " + e.getMessage());
        }
    }

    public static class AuthResponse {
        public boolean success;
        public String message;
        public String code;

        public AuthResponse(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public AuthResponse(boolean success, String message, String code) {
            this.success = success;
            this.message = message;
            this.code = code;
        }
    }

    public static AuthResponse register(String username, String password, String hwid) {
        return sendRequest("register", username, password, hwid, null);
    }

    public static AuthResponse login(String username, String password, String hwid) {
        return sendRequest("login", username, password, hwid, null);
    }

    public static AuthResponse verifyCode(String username, String code) {
        return sendRequest("verify_code", username, null, null, code);
    }

    public static AuthResponse getCode(String username) {
        return sendRequest("get_code", username, null, null, null);
    }

    private static AuthResponse sendRequest(String action, String username, String password, String hwid, String code) {
        final CountDownLatch latch = new CountDownLatch(1);
        final AtomicReference<AuthResponse> responseRef = new AtomicReference<>();

        try {
            WebSocketClient client = new WebSocketClient(new URI(SERVER_URL)) {
                @Override
                public void onOpen(ServerHandshake handshake) {
                    JsonObject request = new JsonObject();
                    request.addProperty("action", action);

                    if (username != null) {
                        request.addProperty("username", username);
                    }
                    if (password != null) {
                        request.addProperty("password", password);
                    }
                    if (hwid != null) {
                        request.addProperty("hwid", hwid);
                    }
                    if (code != null) {
                        request.addProperty("code", code);
                    }

                    try {
                        String requestStr = GSON.toJson(request);
                        String encryptedRequest = ENCRYPTED ?
                            encrypt(requestStr, ENCRYPTION_KEY) : requestStr;
                        send(encryptedRequest);
                    } catch (Exception e) {
                        responseRef.set(new AuthResponse(false, "Encryption error: " + e.getMessage()));
                        latch.countDown();
                    }
                }

                @Override
                public void onMessage(String message) {
                    try {
                        String decryptedMessage = ENCRYPTED ?
                            decrypt(message, ENCRYPTION_KEY) : message;

                        JsonObject response = GSON.fromJson(decryptedMessage, JsonObject.class);
                        boolean success = response.get("success").getAsBoolean();
                        String messageText = response.get("message").getAsString();

                        if (response.has("code")) {
                            responseRef.set(new AuthResponse(success, messageText, response.get("code").getAsString()));
                        } else {
                            responseRef.set(new AuthResponse(success, messageText));
                        }
                    } catch (Exception e) {
                        responseRef.set(new AuthResponse(false, "Decryption error: " + e.getMessage()));
                    } finally {
                        latch.countDown();
                    }
                }

                @Override
                public void onClose(int code, String reason, boolean remote) {
                    if (latch.getCount() > 0) {
                        responseRef.set(new AuthResponse(false, "Connection closed: " + reason));
                        latch.countDown();
                    }
                }

                @Override
                public void onError(Exception ex) {
                    if (latch.getCount() > 0) {
                        responseRef.set(new AuthResponse(false, "Connection error: " + ex.getMessage()));
                        latch.countDown();
                    }
                }
            };

            client.connect();
            if (!latch.await(10, TimeUnit.SECONDS)) {
                client.close();
                return new AuthResponse(false, "Connection timeout");
            }

            client.close();
            return responseRef.get();

        } catch (Exception e) {
            return new AuthResponse(false, "Error: " + e.getMessage());
        }
    }

    private static final int KEY_SIZE = 32; // 32 bytes = 256 bits

    /**
     * 将十六进制字符串解码为字节数组
     */
    private static byte[] hexStringToByteArray(String hexString) {
        int len = hexString.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hexString.charAt(i), 16) << 4)
                    + Character.digit(hexString.charAt(i + 1), 16));
        }
        return data;
    }

    /**
     * 从十六进制字符串生成AES密钥
     */
    private static SecretKeySpec generateSecretKey(String hexKey) {
        byte[] keyBytes = hexStringToByteArray(hexKey);
        
        // 确保密钥长度为32字节
        if (keyBytes.length < KEY_SIZE) {
            // 如果密钥太短，用0填充
            byte[] paddedKey = new byte[KEY_SIZE];
            System.arraycopy(keyBytes, 0, paddedKey, 0, keyBytes.length);
            keyBytes = paddedKey;
        } else if (keyBytes.length > KEY_SIZE) {
            // 如果密钥太长，截取前32字节
            byte[] truncatedKey = new byte[KEY_SIZE];
            System.arraycopy(keyBytes, 0, truncatedKey, 0, KEY_SIZE);
            keyBytes = truncatedKey;
        }
        
        return new SecretKeySpec(keyBytes, "AES");
    }

    private static String encrypt(String data, String key) throws Exception {
        SecretKeySpec secretKey = generateSecretKey(key);
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);
        byte[] encrypted = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(encrypted);
    }

    private static String decrypt(String encryptedData, String key) throws Exception {
        SecretKeySpec secretKey = generateSecretKey(key);
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.DECRYPT_MODE, secretKey);
        byte[] decoded = Base64.getDecoder().decode(encryptedData);
        byte[] decrypted = cipher.doFinal(decoded);
        return new String(decrypted, StandardCharsets.UTF_8);
    }
}