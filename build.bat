@echo off
REM Build script for Bluetooth Device Tracker (Windows)
REM Requires: JDK 11+ with JavaFX

echo === Building Bluetooth Device Tracker ===

REM Set paths
set SRC_DIR=src
set BUILD_DIR=build
set LIB_DIR=lib
set JAVAFX_LIB=%JAVAFX_HOME%\lib

REM Clean previous build
if exist %BUILD_DIR% rmdir /s /q %BUILD_DIR%
mkdir %BUILD_DIR%

REM Build classpath
set CLASSPATH=%LIB_DIR%\postgresql.jar;%JAVAFX_LIB%\javafx.controls.jar;%JAVAFX_LIB%\javafx.graphics.jar;%JAVAFX_LIB%\javafx.base.jar

echo.
echo [1/3] Compiling Java sources...
javac -d %BUILD_DIR% -cp "%CLASSPATH%" -sourcepath %SRC_DIR% %SRC_DIR%\com\bttracker\backend\Main.java %SRC_DIR%\com\bttracker\ui\MainApplication.java

if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Compilation failed!
    exit /b 1
)

echo [2/3] Creating backend JAR...
jar cfe bttracker-backend.jar com.bttracker.backend.Main -C %BUILD_DIR% .

echo [3/3] Creating UI JAR...
jar cfe bttracker-ui.jar com.bttracker.ui.MainApplication -C %BUILD_DIR% .

echo.
echo === Build Complete ===
echo Backend JAR: bttracker-backend.jar
echo UI JAR: bttracker-ui.jar
echo.
echo To run:
echo   Backend: java -cp "bttracker-backend.jar;lib\postgresql.jar" com.bttracker.backend.Main
echo   UI: java --module-path "%JAVAFX_HOME%\lib" --add-modules javafx.controls,javafx.graphics -cp "bttracker-ui.jar;lib\postgresql.jar" com.bttracker.ui.MainApplication
