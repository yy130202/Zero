@echo off
echo ========================================
echo   Zero Client Authentication Server
echo ========================================
echo.

REM 检查 Java 是否安装
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo Error: Java is not installed or not in PATH
    echo Please install Java 17 or higher
    pause
    exit /b 1
)

REM 检查 Gradle wrapper 是否存在
if not exist "gradlew.bat" (
    echo Error: gradlew.bat not found
    echo Please run this script from the authserver directory
    pause
    exit /b 1
)

echo Starting authentication server...
echo.

REM 运行服务端
call gradlew.bat runServer

if %errorlevel% neq 0 (
    echo.
    echo Error: Failed to start server
    pause
    exit /b 1
)

pause