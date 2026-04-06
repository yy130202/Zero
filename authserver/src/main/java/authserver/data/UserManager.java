package authserver.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class UserManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String DATA_FILE = "users.json";
    private final Map<String, UserData> users;
    private final File dataFile;

    public UserManager() {
        this.users = new ConcurrentHashMap<>();
        this.dataFile = new File(DATA_FILE);
        loadUsers();
    }

    public void loadUsers() {
        if (dataFile.exists()) {
            try (FileReader reader = new FileReader(dataFile)) {
                Type type = new TypeToken<Map<String, UserData>>() {}.getType();
                Map<String, UserData> loadedUsers = GSON.fromJson(reader, type);
                if (loadedUsers != null) {
                    users.putAll(loadedUsers);
                }
            } catch (IOException e) {
                System.err.println("Failed to load users: " + e.getMessage());
            }
        }
    }

    public void saveUsers() {
        try (FileWriter writer = new FileWriter(dataFile)) {
            GSON.toJson(users, writer);
        } catch (IOException e) {
            System.err.println("Failed to save users: " + e.getMessage());
        }
    }

    public boolean registerUser(String username, String password) {
        UserData user = users.get(username);
        if (user != null) {
            // 如果用户已存在（临时用户），更新密码
            if (user.getPassword().isEmpty()) {
                user = new UserData(username, password);
                // 保留验证码信息
                String existingCode = users.get(username).getVerificationCode();
                long existingExpiry = users.get(username).verificationCodeExpiry;
                user.setVerificationCode(existingCode);
                user.verificationCodeExpiry = existingExpiry;
                users.put(username, user);
                saveUsers();
                return true;
            }
            // 用户已存在且有密码，注册失败
            return false;
        }
        // 创建新用户
        users.put(username, new UserData(username, password));
        saveUsers();
        return true;
    }

    public boolean verifyUser(String username, String password) {
        UserData user = users.get(username);
        return user != null && user.getPassword().equals(password);
    }

    public boolean verifyHWID(String username, String hwid) {
        UserData user = users.get(username);
        if (user == null) {
            return false;
        }
        // 如果用户还没有设置 HWID，则设置并返回 true
        if (user.getHwid() == null) {
            user.setHwid(hwid);
            saveUsers();
            return true;
        }
        // 检查 HWID 是否匹配
        return user.getHwid().equals(hwid);
    }

    public UserData getUser(String username) {
        return users.get(username);
    }

    public boolean userExists(String username) {
        return users.containsKey(username);
    }

    public void generateVerificationCode(String username) {
        UserData user = users.get(username);
        if (user == null) {
            // 如果用户不存在，创建一个临时用户（不设置密码，等注册时设置）
            user = new UserData(username, "");
            users.put(username, user);
        }
        String code = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        user.setVerificationCode(code);
        saveUsers();
    }

    public boolean verifyVerificationCode(String username, String code) {
        UserData user = users.get(username);
        return user != null && user.verifyCode(code);
    }

    public String getVerificationCode(String username) {
        UserData user = users.get(username);
        return user != null ? user.getVerificationCode() : null;
    }
}