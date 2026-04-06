# Zero Client 认证服务器

这是一个用于 Zero Client 的认证服务器，支持用户注册、登录、HWID 绑定和验证码功能。

## 功能特性

- **用户注册/登录**: 支持用户名密码注册和登录
- **HWID 绑定**: 账号首次登录时自动绑定硬件 ID，之后只能在该设备登录
- **验证码系统**: 注册时需要输入服务端生成的验证码
- **加密通信**: 支持 AES 加密的 WebSocket 通信
- **JSON 配置**: 支持通过 JSON 文件配置端口和加密设置

## 快速开始

### 启动服务端

1. 进入 `authserver` 目录
2. 运行以下命令：

```bash
# Windows
gradlew.bat runServer

# Linux/Mac
./gradlew runServer
```

或者先构建 JAR 文件：

```bash
# Windows
gradlew.bat build

# Linux/Mac
./gradlew build
```

然后运行生成的 JAR：

```bash
java -jar build/libs/authserver-1.0.0.jar
```

### 配置

服务端会在 `authserver` 目录下生成 `config.json` 配置文件：

```json
{
  "port": 25899,
  "encrypted": true,
  "encryptionKey": "DefaultEncryptionKey123!"
}
```

- **port**: WebSocket 服务端口，默认 25899
- **encrypted**: 是否启用加密，默认 true
- **encryptionKey**: AES 加密密钥

### 数据存储

用户数据存储在 `authserver/users.json` 文件中，包含：
- 用户名
- 密码（明文存储，建议生产环境使用哈希）
- HWID（硬件 ID）
- 验证码和过期时间

## 使用流程

### 注册账号

1. 在客户端选择 "Switch to Register" 模式
2. 输入用户名和密码
3. 点击 "Get Code" 获取验证码
4. 在服务端控制台查看验证码
5. 在客户端输入验证码
6. 点击 "Register" 完成注册

### 登录账号

1. 在客户端输入用户名和密码
2. 点击 "Login"
3. 如果 HWID 匹配，登录成功

## 安全建议

1. **修改默认加密密钥**: 在生产环境中，请修改 `encryptionKey` 为强密钥
2. **使用 HTTPS/WSS**: 生产环境建议使用 WSS（WebSocket Secure）
3. **密码哈希**: 当前实现使用明文存储密码，建议使用 BCrypt 或类似的哈希算法
4. **验证码过期时间**: 默认验证码 5 分钟过期，可根据需要调整

## 故障排查

### 连接失败

1. 检查服务端是否正在运行
2. 检查防火墙设置
3. 确认端口配置正确

### HWID 不匹配

如果 HWID 不匹配，请联系管理员重新绑定设备。

## 技术栈

- Java 17
- WebSocket (Java-WebSocket)
- Gson (JSON 处理)
- Gradle (构建工具)

## 注意事项

- 确保 Java 17 或更高版本已安装
- 服务端运行时会占用配置的端口
- 首次启动会自动生成配置文件和用户数据文件