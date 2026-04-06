package authserver.utils;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class EncryptionUtils {
    private static final String ALGORITHM = "AES";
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
        
        return new SecretKeySpec(keyBytes, ALGORITHM);
    }

    public static String encrypt(String data, String key) throws Exception {
        SecretKeySpec secretKey = generateSecretKey(key);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);
        byte[] encrypted = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(encrypted);
    }

    public static String decrypt(String encryptedData, String key) throws Exception {
        SecretKeySpec secretKey = generateSecretKey(key);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, secretKey);
        byte[] decoded = Base64.getDecoder().decode(encryptedData);
        byte[] decrypted = cipher.doFinal(decoded);
        return new String(decrypted, StandardCharsets.UTF_8);
    }
}