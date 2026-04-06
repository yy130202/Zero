@echo off
echo Checking dependencies...
if not exist "lib" mkdir lib
if not exist "lib\Java-WebSocket-1.5.4.jar" (
    echo Downloading Java-WebSocket...
    powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/java-websocket/Java-WebSocket/1.5.4/Java-WebSocket-1.5.4.jar' -OutFile 'lib\Java-WebSocket-1.5.4.jar'"
)
if not exist "lib\gson-2.10.1.jar" (
    echo Downloading Gson...
    powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/com/google/code/gson/gson/2.10.1/gson-2.10.1.jar' -OutFile 'lib\gson-2.10.1.jar'"
)
if not exist "lib\slf4j-api-2.0.7.jar" (
    echo Downloading SLF4J API...
    powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.7/slf4j-api-2.0.7.jar' -OutFile 'lib\slf4j-api-2.0.7.jar'"
)
if not exist "lib\slf4j-simple-2.0.7.jar" (
    echo Downloading SLF4J Simple...
    powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/slf4j/slf4j-simple/2.0.7/slf4j-simple-2.0.7.jar' -OutFile 'lib\slf4j-simple-2.0.7.jar'"
)

echo Compiling...
if not exist "build\classes" mkdir build\classes

dir /s /b src\main\java\*.java > sources.txt
javac -d build\classes -cp "lib\*" -encoding UTF-8 @sources.txt
del sources.txt

if errorlevel 1 (
    echo Compilation failed
    pause
    exit /b 1
)

echo Starting server...
java -cp "build\classes;lib\*" authserver.Main
pause