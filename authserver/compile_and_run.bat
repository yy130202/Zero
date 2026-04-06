@echo off
setlocal

echo ========================================
echo   Zero Client Authentication Server
echo   (Simple compile and run)
echo ========================================
echo.

REM 设置 Java 版本
set JAVA_VERSION=17

REM 检查 Java
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo Error: Java is not installed or not in PATH
    echo Please install Java 17 or higher
    pause
    exit /b 1
)

REM 设置源文件和目标目录
set SRC_DIR=src\main\java
set BUILD_DIR=build\classes
set LIB_DIR=lib

REM 创建构建目录
if not exist "%BUILD_DIR%" mkdir "%BUILD_DIR%"

REM 创建 lib 目录用于存放依赖
if not exist "%LIB_DIR%" mkdir "%LIB_DIR%"

REM 下载依赖（如果不存在）
echo Checking dependencies...
if not exist "%LIB_DIR%\Java-WebSocket-1.5.4.jar" (
    echo Downloading Java-WebSocket...
    curl -L -o "%LIB_DIR%\Java-WebSocket-1.5.4.jar" https://repo1.maven.org/maven2/org/java-websocket/Java-WebSocket/1.5.4/Java-WebSocket-1.5.4.jar
)

if not exist "%LIB_DIR%\gson-2.10.1.jar" (
    echo Downloading Gson...
    curl -L -o "%LIB_DIR%\gson-2.10.1.jar" https://repo1.maven.org/maven2/com/google/code/gson/gson/2.10.1/gson-2.10.1.jar
)

REM 编译 Java 文件
echo.
echo Compiling Java files...
javac -d "%BUILD_DIR%" -cp "%LIB_DIR%\*" -encoding UTF-8 "%SRC_DIR%\authserver\Main.java" "%SRC_DIR%\authserver\config\ServerConfig.java" "%SRC_DIR%\authserver\data\UserData.java" "%SRC_DIR%\authserver\data\UserManager.java" "%SRC_DIR%\authserver\server\AuthServer.java" "%SRC_DIR%\authserver\utils\EncryptionUtils.java" 2>nul

if %errorlevel% neq 0 (
    echo Compilation failed. Trying alternative method...
    REM 递归编译所有 Java 文件
    for /r "%SRC_DIR%" %%f in (*.java) do (
        javac -d "%BUILD_DIR%" -cp "%BUILD_DIR%;%LIB_DIR%\*" -encoding UTF-8 "%%f"
    )
)

if %errorlevel% neq 0 (
    echo Error: Compilation failed
    pause
    exit /b 1
)

echo Compilation successful!
echo.

REM 运行服务端
echo Starting authentication server...
echo.
java -cp "%BUILD_DIR%;%LIB_DIR%\*" authserver.Main

pause