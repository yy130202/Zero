#!/bin/bash

# 检查 Java 是否安装
if ! command -v java &> /dev/null; then
    echo "错误: 未找到 Java！"
    echo "请安装 Java 17 或更高版本："
    echo ""
    echo "Ubuntu/Debian:"
    echo "  sudo apt update"
    echo "  sudo apt install openjdk-17-jdk"
    echo ""
    echo "CentOS/RHEL:"
    echo "  sudo yum install java-17-openjdk-devel"
    echo ""
    echo "Arch Linux:"
    echo "  sudo pacman -S jdk17-openjdk"
    echo ""
    echo "安装后请运行: source ~/.bashrc 或重新登录"
    exit 1
fi

# 检查 Java 版本
JAVA_VERSION=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | cut -d'.' -f1)
if [ "$JAVA_VERSION" -lt 17 ]; then
    echo "错误: 需要 Java 17 或更高版本，当前版本: $JAVA_VERSION"
    exit 1
fi

echo "Using Java version: $JAVA_VERSION"
echo "Checking dependencies..."
mkdir -p lib

if [ ! -f "lib/Java-WebSocket-1.5.4.jar" ]; then
    echo "Downloading Java-WebSocket..."
    curl -L -o "lib/Java-WebSocket-1.5.4.jar" "https://repo1.maven.org/maven2/org/java-websocket/Java-WebSocket/1.5.4/Java-WebSocket-1.5.4.jar"
fi

if [ ! -f "lib/gson-2.10.1.jar" ]; then
    echo "Downloading Gson..."
    curl -L -o "lib/gson-2.10.1.jar" "https://repo1.maven.org/maven2/com/google/code/gson/gson/2.10.1/gson-2.10.1.jar"
fi

if [ ! -f "lib/slf4j-api-2.0.7.jar" ]; then
    echo "Downloading SLF4J API..."
    curl -L -o "lib/slf4j-api-2.0.7.jar" "https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.7/slf4j-api-2.0.7.jar"
fi

if [ ! -f "lib/slf4j-simple-2.0.7.jar" ]; then
    echo "Downloading SLF4J Simple..."
    curl -L -o "lib/slf4j-simple-2.0.7.jar" "https://repo1.maven.org/maven2/org/slf4j/slf4j-simple/2.0.7/slf4j-simple-2.0.7.jar"
fi

echo "Compiling..."
mkdir -p build/classes

# 检查 javac 是否可用
if ! command -v javac &> /dev/null; then
    echo "错误: 未找到 javac！请安装 JDK（不仅仅是 JRE）"
    echo "JDK 包含 javac 编译器，而 JRE 只有运行时环境"
    exit 1
fi

# 编译所有 Java 文件
find src/main/java -name "*.java" > sources.txt
javac -d build/classes -cp "lib/*" -encoding UTF-8 @sources.txt
rm sources.txt

if [ $? -ne 0 ]; then
    echo "Compilation failed"
    exit 1
fi

echo "Starting server..."
java -cp "build/classes:lib/*" authserver.Main