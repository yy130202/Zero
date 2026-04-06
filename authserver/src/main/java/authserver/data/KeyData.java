package authserver.data;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

public class KeyData {
    public enum KeyType {
        WEEK(7 * 24 * 60 * 60 * 1000L),      // 7天
        MONTH(30 * 24 * 60 * 60 * 1000L),    // 30天
        PERMANENT(Long.MAX_VALUE);             // 永久

        private final long durationMs;

        KeyType(long durationMs) {
            this.durationMs = durationMs;
        }

        public long getDurationMs() {
            return durationMs;
        }
    }

    private String rawKey;           // 原始卡密（用于用户输入）
    private String encryptedKey;      // 加密后的卡密（用于存储）
    private KeyType type;            // 卡密类型
    private boolean used;            // 是否已使用
    private String usedBy;           // 使用者用户名
    private long useTime;            // 使用时间
    private long createTime;         // 创建时间

    public KeyData(String rawKey, KeyType type) {
        this.rawKey = rawKey;
        this.encryptedKey = encryptKey(rawKey);
        this.type = type;
        this.used = false;
        this.createTime = System.currentTimeMillis();
    }

    public String getRawKey() {
        return rawKey;
    }

    public String getEncryptedKey() {
        return encryptedKey;
    }

    public KeyType getType() {
        return type;
    }

    public boolean isUsed() {
        return used;
    }

    public String getUsedBy() {
        return usedBy;
    }

    public long getUseTime() {
        return useTime;
    }

    public long getCreateTime() {
        return createTime;
    }

    public void markUsed(String username) {
        this.used = true;
        this.usedBy = username;
        this.useTime = System.currentTimeMillis();
    }

    /**
     * 生成卡密（原始卡密）
     */
    public static String generateKey() {
        return UUID.randomUUID().toString().replace("-", "").toUpperCase();
    }

    /**
     * 加密卡密（MD5）
     */
    public static String encryptKey(String rawKey) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hash = md.digest(rawKey.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 algorithm not found", e);
        }
    }
}