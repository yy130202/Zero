package authserver;

import authserver.config.ServerConfig;
import authserver.data.KeyData;
import authserver.data.KeyManager;
import authserver.data.UserManager;
import authserver.server.AuthServer;

import java.util.List;
import java.util.Scanner;

public class Main {
    private static KeyManager keyManager;
    private static UserManager userManager;

    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("  Zero Client Authentication Server");
        System.out.println("========================================");

        // 加载配置
        ServerConfig config = ServerConfig.load();
        System.out.println("Configuration loaded:");
        System.out.println("  Port: " + config.getPort());
        System.out.println("  Encryption: " + (config.isEncrypted() ? "Enabled" : "Disabled"));

        // 初始化用户管理器
        userManager = new UserManager();
        System.out.println("User manager initialized");

        // 初始化卡密管理器
        keyManager = new KeyManager();
        System.out.println("Key manager initialized");
        System.out.println(keyManager.getStatistics());

        // 启动服务器
        AuthServer server = new AuthServer(config, userManager, keyManager);
        server.setReuseAddr(true);
        server.start();

        // 添加关闭钩子
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nShutting down server...");
            userManager.saveUsers();
            try {
                server.stop();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            System.out.println("Server stopped");
        }));

        System.out.println("Server is running. Press Ctrl+C to stop.");
        System.out.println("\nAvailable commands:");
        System.out.println("  /send km week <count>    - Generate week keys");
        System.out.println("  /send km month <count>   - Generate month keys");
        System.out.println("  /send km perm <count>    - Generate permanent keys");
        System.out.println("  /send km list             - List all keys");
        System.out.println("  /send km unused           - List unused keys");
        System.out.println("  /send km delete <key>     - Delete a key");
        System.out.println("  /send km clear            - Clear all keys");
        System.out.println("  /send km stats            - Show key statistics");

        // 启动命令处理线程
        new Thread(Main::handleCommands).start();
    }

    private static void handleCommands() {
        Scanner scanner = new Scanner(System.in);
        
        while (true) {
            try {
                String input = scanner.nextLine().trim();
                
                if (input.isEmpty()) {
                    continue;
                }
                
                if (!input.startsWith("/send km")) {
                    System.out.println("Unknown command. Type /send km help for help.");
                    continue;
                }
                
                String[] parts = input.split("\\s+");
                
                if (parts.length < 3) {
                    System.out.println("Usage: /send km <action> [arguments]");
                    continue;
                }
                
                String action = parts[2].toLowerCase();
                
                switch (action) {
                    case "week":
                    case "month":
                    case "perm":
                    case "permanent":
                        handleGenerateKey(action, parts);
                        break;
                    case "list":
                        handleListKeys();
                        break;
                    case "unused":
                        handleListUnusedKeys();
                        break;
                    case "delete":
                        handleDeleteKey(parts);
                        break;
                    case "clear":
                        handleClearKeys();
                        break;
                    case "stats":
                        System.out.println(keyManager.getStatistics());
                        break;
                    default:
                        System.out.println("Unknown action: " + action);
                }
            } catch (Exception e) {
                System.err.println("Error processing command: " + e.getMessage());
            }
        }
    }

    private static void handleGenerateKey(String type, String[] parts) {
        int count = 1;
        
        if (parts.length > 3) {
            try {
                count = Integer.parseInt(parts[3]);
                if (count < 1 || count > 100) {
                    System.out.println("Count must be between 1 and 100");
                    return;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid count: " + parts[3]);
                return;
            }
        }
        
        KeyData.KeyType keyType;
        switch (type) {
            case "week":
                keyType = KeyData.KeyType.WEEK;
                break;
            case "month":
                keyType = KeyData.KeyType.MONTH;
                break;
            case "perm":
            case "permanent":
                keyType = KeyData.KeyType.PERMANENT;
                break;
            default:
                System.out.println("Unknown key type: " + type);
                return;
        }
        
        List<String> keys = keyManager.generateKeys(keyType, count);
        
        System.out.println("\nGenerated " + count + " " + type + " key(s):");
        System.out.println("----------------------------------------");
        for (String key : keys) {
            System.out.println(key);
        }
        System.out.println("----------------------------------------");
        System.out.println(keyManager.getStatistics());
    }

    private static void handleListKeys() {
        List<KeyData> keys = keyManager.getAllKeys();
        
        System.out.println("\nAll Keys:");
        System.out.println("----------------------------------------");
        for (KeyData key : keys) {
            String status = key.isUsed() ? "USED" : "UNUSED";
            String type = key.getType().name();
            String user = key.isUsed() ? key.getUsedBy() : "N/A";
            System.out.printf("%s | %s | %s | %s%n", key.getRawKey(), type, status, user);
        }
        System.out.println("----------------------------------------");
        System.out.println("Total: " + keys.size());
    }

    private static void handleListUnusedKeys() {
        List<KeyData> keys = keyManager.getUnusedKeys();
        
        System.out.println("\nUnused Keys:");
        System.out.println("----------------------------------------");
        for (KeyData key : keys) {
            String type = key.getType().name();
            System.out.printf("%s | %s%n", key.getRawKey(), type);
        }
        System.out.println("----------------------------------------");
        System.out.println("Total unused: " + keys.size());
    }

    private static void handleDeleteKey(String[] parts) {
        if (parts.length < 4) {
            System.out.println("Usage: /send km delete <key>");
            return;
        }
        
        String key = parts[3];
        boolean deleted = keyManager.deleteKey(key);
        
        if (deleted) {
            System.out.println("Key deleted successfully");
            System.out.println(keyManager.getStatistics());
        } else {
            System.out.println("Key not found");
        }
    }

    private static void handleClearKeys() {
        System.out.println("Are you sure you want to clear ALL keys? Type 'yes' to confirm:");
        Scanner scanner = new Scanner(System.in);
        String confirm = scanner.nextLine().trim();
        
        if (confirm.equalsIgnoreCase("yes")) {
            keyManager.clearAllKeys();
            System.out.println("All keys cleared");
            System.out.println(keyManager.getStatistics());
        } else {
            System.out.println("Operation cancelled");
        }
    }
}