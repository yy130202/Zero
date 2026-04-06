package authserver.server;

import authserver.config.ServerConfig;
import authserver.data.KeyData;
import authserver.data.KeyManager;
import authserver.data.UserData;
import authserver.data.UserManager;
import authserver.utils.EncryptionUtils;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

import java.net.InetSocketAddress;
import java.util.concurrent.ConcurrentHashMap;

public class AuthServer extends WebSocketServer {
    private static final Gson GSON = new Gson();
    private final ServerConfig config;
    private final UserManager userManager;
    private final KeyManager keyManager;
    private final ConcurrentHashMap<WebSocket, String> clients;

    public AuthServer(ServerConfig config, UserManager userManager, KeyManager keyManager) {
        super(new InetSocketAddress(config.getPort()));
        this.config = config;
        this.userManager = userManager;
        this.keyManager = keyManager;
        this.clients = new ConcurrentHashMap<>();
    }

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        System.out.println("New connection from: " + conn.getRemoteSocketAddress());
    }

    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        System.out.println("Connection closed: " + conn.getRemoteSocketAddress());
        clients.remove(conn);
    }

    @Override
    public void onMessage(WebSocket conn, String message) {
        try {
            // 解密消息（如果启用加密）
            String decryptedMessage = config.isEncrypted() ?
                EncryptionUtils.decrypt(message, config.getEncryptionKey()) : message;

            JsonObject json = JsonParser.parseString(decryptedMessage).getAsJsonObject();
            String action = json.get("action").getAsString();

            JsonObject response = new JsonObject();
            response.addProperty("action", action);

            switch (action) {
                case "register":
                    handleRegister(json, response);
                    break;
                case "login":
                    handleLogin(json, response);
                    break;
                case "verify_code":
                    handleVerifyCode(json, response);
                    break;
                case "get_code":
                    handleGetCode(json, response);
                    break;
                case "redeem_key":
                    handleRedeemKey(json, response);
                    break;
                case "check_expiry":
                    handleCheckExpiry(json, response);
                    break;
                default:
                    response.addProperty("success", false);
                    response.addProperty("message", "Unknown action");
            }

            // 加密并发送响应
            String responseStr = GSON.toJson(response);
            String encryptedResponse = config.isEncrypted() ?
                EncryptionUtils.encrypt(responseStr, config.getEncryptionKey()) : responseStr;
            conn.send(encryptedResponse);

        } catch (Exception e) {
            System.err.println("Error handling message: " + e.getMessage());
            e.printStackTrace();
            sendError(conn, "Internal server error");
        }
    }

    private void handleRegister(JsonObject request, JsonObject response) {
        String username = request.get("username").getAsString();
        String password = request.get("password").getAsString();
        String hwid = request.get("hwid").getAsString();
        String key = request.has("key") ? request.get("key").getAsString() : null;

        // 检查用户是否已存在（且不是临时用户）
        if (userManager.userExists(username)) {
            UserData existingUser = userManager.getUser(username);
            // 如果用户已存在且有密码（不是临时用户），则拒绝注册
            if (existingUser != null && !existingUser.getPassword().isEmpty()) {
                response.addProperty("success", false);
                response.addProperty("message", "Username already exists");
                return;
            }
        }

        // 注册用户
        if (!userManager.registerUser(username, password)) {
            response.addProperty("success", false);
            response.addProperty("message", "Registration failed");
            return;
        }

        // 设置 HWID
        if (!userManager.verifyHWID(username, hwid)) {
            response.addProperty("success", false);
            response.addProperty("message", "HWID verification failed");
            return;
        }

        // 如果提供了卡密，则充值
        if (key != null && !key.isEmpty()) {
            UserData user = userManager.getUser(username);
            KeyData keyData = keyManager.useKey(key, username);
            
            if (keyData == null) {
                response.addProperty("success", false);
                response.addProperty("message", "Invalid or already used key");
                return;
            }

            // 充值时长
            user.addDuration(keyData.getType().getDurationMs());
            userManager.saveUsers();
        }

        response.addProperty("success", true);
        response.addProperty("message", "Registration successful");
    }

    private void handleLogin(JsonObject request, JsonObject response) {
        String username = request.get("username").getAsString();
        String password = request.get("password").getAsString();
        String hwid = request.get("hwid").getAsString();

        if (!userManager.verifyUser(username, password)) {
            response.addProperty("success", false);
            response.addProperty("message", "Invalid username or password");
            return;
        }

        if (!userManager.verifyHWID(username, hwid)) {
            response.addProperty("success", false);
            response.addProperty("message", "HWID mismatch. This account is bound to a different device.");
            return;
        }

        // 检查账户是否过期
        UserData user = userManager.getUser(username);
        if (user.isExpired()) {
            response.addProperty("success", false);
            response.addProperty("message", "Account expired. Please recharge your account.");
            return;
        }

        response.addProperty("success", true);
        response.addProperty("message", "Login successful");
    }

    private void handleVerifyCode(JsonObject request, JsonObject response) {
        String username = request.get("username").getAsString();
        String code = request.get("code").getAsString();

        if (userManager.verifyVerificationCode(username, code)) {
            response.addProperty("success", true);
            response.addProperty("message", "Verification code accepted");
        } else {
            response.addProperty("success", false);
            response.addProperty("message", "Invalid or expired verification code");
        }
    }

    private void handleGetCode(JsonObject request, JsonObject response) {
        String username = request.get("username").getAsString();

        // generateVerificationCode 会自动创建临时用户（如果不存在）
        userManager.generateVerificationCode(username);
        String code = userManager.getVerificationCode(username);

        response.addProperty("success", true);
        response.addProperty("code", code);
        response.addProperty("message", "Verification code generated");
    }

    private void handleRedeemKey(JsonObject request, JsonObject response) {
        String username = request.get("username").getAsString();
        String key = request.get("key").getAsString();

        // 验证用户
        UserData user = userManager.getUser(username);
        if (user == null) {
            response.addProperty("success", false);
            response.addProperty("message", "User not found");
            return;
        }

        // 使用卡密
        KeyData keyData = keyManager.useKey(key, username);
        if (keyData == null) {
            response.addProperty("success", false);
            response.addProperty("message", "Invalid or already used key");
            return;
        }

        // 充值时长
        user.addDuration(keyData.getType().getDurationMs());
        userManager.saveUsers();

        response.addProperty("success", true);
        response.addProperty("message", "Key redeemed successfully");
    }

    private void handleCheckExpiry(JsonObject request, JsonObject response) {
        String username = request.get("username").getAsString();

        UserData user = userManager.getUser(username);
        if (user == null) {
            response.addProperty("success", false);
            response.addProperty("message", "User not found");
            return;
        }

        long remainingDays = user.getRemainingDays();
        boolean isExpired = user.isExpired();

        response.addProperty("success", true);
        response.addProperty("expired", isExpired);
        response.addProperty("remaining_days", remainingDays);
        if (isExpired) {
            response.addProperty("message", "Account expired");
        } else if (remainingDays == Long.MAX_VALUE) {
            response.addProperty("message", "Permanent account");
        } else {
            response.addProperty("message", "Account valid for " + remainingDays + " days");
        }
    }

    private void sendError(WebSocket conn, String message) {
        JsonObject response = new JsonObject();
        response.addProperty("success", false);
        response.addProperty("message", message);

        try {
            String responseStr = GSON.toJson(response);
            String encryptedResponse = config.isEncrypted() ?
                EncryptionUtils.encrypt(responseStr, config.getEncryptionKey()) : responseStr;
            conn.send(encryptedResponse);
        } catch (Exception e) {
            System.err.println("Error sending error message: " + e.getMessage());
        }
    }

    @Override
    public void onError(WebSocket conn, Exception ex) {
        System.err.println("Error occurred: " + ex.getMessage());
        ex.printStackTrace();
    }

    @Override
    public void onStart() {
        System.out.println("Auth server started on port " + getPort());
        System.out.println("Encryption: " + (config.isEncrypted() ? "Enabled" : "Disabled"));
        System.out.println("Key Management: " + keyManager.getStatistics());
    }
}