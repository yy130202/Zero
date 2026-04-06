package com.heypixel.heypixelmod.obsoverlay.utils.auth;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.NetworkInterface;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.Enumeration;

public class HWIDUtils {
    private static String cachedHWID = null;

    public static String getHWID() {
        if (cachedHWID != null) {
            return cachedHWID;
        }

        try {
            // 获取 MAC 地址
            String macAddress = getMacAddress();

            // 获取主板序列号
            String motherboardSerial = getMotherboardSerial();

            // 获取 CPU ID
            String cpuId = getCPUId();

            // 组合信息
            String combined = macAddress + motherboardSerial + cpuId;

            // 生成哈希
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(combined.getBytes());

            // 转换为十六进制字符串
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }

            cachedHWID = sb.toString();
            return cachedHWID;
        } catch (Exception e) {
            // 如果获取失败，使用简单的 fallback
            String fallback = System.getProperty("user.name") + System.getProperty("os.name");
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] hash = md.digest(fallback.getBytes());
                StringBuilder sb = new StringBuilder();
                for (byte b : hash) {
                    sb.append(String.format("%02x", b));
                }
                cachedHWID = sb.toString();
                return cachedHWID;
            } catch (Exception ex) {
                return "UNKNOWN_HWID";
            }
        }
    }

    private static String getMacAddress() {
        try {
            Enumeration<NetworkInterface> networks = NetworkInterface.getNetworkInterfaces();
            for (NetworkInterface network : Collections.list(networks)) {
                byte[] mac = network.getHardwareAddress();
                if (mac != null && mac.length > 0 && !network.isLoopback()) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < mac.length; i++) {
                        sb.append(String.format("%02X%s", mac[i], (i < mac.length - 1) ? "-" : ""));
                    }
                    return sb.toString();
                }
            }
        } catch (Exception e) {
            // 忽略错误
        }
        return "00-00-00-00-00-00";
    }

    private static String getMotherboardSerial() {
        try {
            Process process = Runtime.getRuntime().exec(new String[]{"wmic", "baseboard", "get", "serialnumber"});
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().length() > 0 && !line.contains("SerialNumber")) {
                    return line.trim();
                }
            }
        } catch (Exception e) {
            // 忽略错误
        }
        return "UNKNOWN_SERIAL";
    }

    private static String getCPUId() {
        try {
            Process process = Runtime.getRuntime().exec(new String[]{"wmic", "cpu", "get", "processorid"});
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().length() > 0 && !line.contains("ProcessorId")) {
                    return line.trim();
                }
            }
        } catch (Exception e) {
            // 忽略错误
        }
        return "UNKNOWN_CPUID";
    }
}