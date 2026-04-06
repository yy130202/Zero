package authserver.data;

import java.util.UUID;

public class UserData {
    private String username;
    private String password;
    private String hwid;
    private String verificationCode;
    public long verificationCodeExpiry;
    private long registrationTime;
    private long expiryTime;  // 账户到期时间（0表示永久，-1表示未充值）

    public UserData(String username, String password) {
        this.username = username;
        this.password = password;
        this.registrationTime = System.currentTimeMillis();
        this.expiryTime = -1;  // 默认未充值
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getHwid() {
        return hwid;
    }

    public void setHwid(String hwid) {
        this.hwid = hwid;
    }

    public String getVerificationCode() {
        return verificationCode;
    }

    public void setVerificationCode(String verificationCode) {
        this.verificationCode = verificationCode;
        this.verificationCodeExpiry = System.currentTimeMillis() + 5 * 60 * 1000; // 5分钟过期
    }

    public boolean isVerificationCodeValid() {
        return verificationCodeExpiry > System.currentTimeMillis();
    }

    public boolean verifyCode(String code) {
        return verificationCode != null && verificationCode.equals(code) && isVerificationCodeValid();
    }

    public long getRegistrationTime() {
        return registrationTime;
    }

    public long getExpiryTime() {
        return expiryTime;
    }

    public void setExpiryTime(long expiryTime) {
        this.expiryTime = expiryTime;
    }

    /**
     * 检查账户是否过期
     * @return true表示已过期或未充值，false表示有效
     */
    public boolean isExpired() {
        if (expiryTime == 0) {
            return false;  // 永久
        }
        if (expiryTime == -1) {
            return true;  // 未充值
        }
        return System.currentTimeMillis() > expiryTime;
    }

    /**
     * 添加时长（毫秒）
     */
    public void addDuration(long durationMs) {
        long now = System.currentTimeMillis();
        if (expiryTime == 0) {
            return;  // 已经是永久
        }
        if (expiryTime == -1 || expiryTime < now) {
            expiryTime = now + durationMs;
        } else {
            expiryTime += durationMs;
        }
    }

    /**
     * 获取剩余天数
     */
    public long getRemainingDays() {
        if (expiryTime == 0) {
            return Long.MAX_VALUE;  // 永久
        }
        if (expiryTime == -1) {
            return 0;  // 未充值
        }
        long remaining = expiryTime - System.currentTimeMillis();
        return Math.max(0, remaining / (24 * 60 * 60 * 1000));
    }
}