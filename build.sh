#!/bin/bash
# Build script for Bluetooth Device Tracker (Linux/macOS)
# Requires: JDK 11+ with JavaFX

echo "=== Building Bluetooth Device Tracker ==="

# Set paths
SRC_DIR="src"
BUILD_DIR="build"
LIB_DIR="lib"
JAVAFX_LIB="${JAVAFX_HOME}/lib"

# Clean previous build
rm -rf ${BUILD_DIR}
mkdir -p ${BUILD_DIR}

# Build classpath
CLASSPATH="${LIB_DIR}/postgresql.jar:${JAVAFX_LIB}/javafx.controls.jar:${JAVAFX_LIB}/javafx.graphics.jar:${JAVAFX_LIB}/javafx.base.jar"

echo
echo "[1/3] Compiling Java sources..."
javac -d ${BUILD_DIR} -cp "${CLASSPATH}" -sourcepath ${SRC_DIR} \
    ${SRC_DIR}/com/bttracker/backend/Main.java \
    ${SRC_DIR}/com/bttracker/ui/MainApplication.java

if [ $? -ne 0 ]; then
    echo "ERROR: Compilation failed!"
    exit 1
fi

echo "[2/3] Creating backend JAR..."
jar cfe bttracker-backend.jar com.bttracker.backend.Main -C ${BUILD_DIR} .

echo "[3/3] Creating UI JAR..."
jar cfe bttracker-ui.jar com.bttracker.ui.MainApplication -C ${BUILD_DIR} .

echo
echo "=== Build Complete ==="
echo "Backend JAR: bttracker-backend.jar"
echo "UI JAR: bttracker-ui.jar"
echo
echo "To run:"
echo "  Backend: java -cp \"bttracker-backend.jar:lib/postgresql.jar\" com.bttracker.backend.Main"
echo "  UI: java --module-path \"\${JAVAFX_HOME}/lib\" --add-modules javafx.controls,javafx.graphics -cp \"bttracker-ui.jar:lib/postgresql.jar\" com.bttracker.ui.MainApplication"

chmod +x bttracker-backend.jar bttracker-ui.jar
#!/bin/bash
# Build script for Bluetooth Device Tracker (Linux/macOS)
# Requires: JDK 11+ with JavaFX

echo "=== Building Bluetooth Device Tracker ==="

# Set paths
SRC_DIR="src"
BUILD_DIR="build"
LIB_DIR="lib"
JAVAFX_LIB="${JAVAFX_HOME}/lib"

# Clean previous build
rm -rf ${BUILD_DIR}
mkdir -p ${BUILD_DIR}

# Build classpath
CLASSPATH="${LIB_DIR}/postgresql.jar:${JAVAFX_LIB}/javafx.controls.jar:${JAVAFX_LIB}/javafx.graphics.jar:${JAVAFX_LIB}/javafx.base.jar"

echo
echo "[1/3] Compiling Java sources..."
javac -d ${BUILD_DIR} -cp "${CLASSPATH}" -sourcepath ${SRC_DIR} \
    ${SRC_DIR}/com/bttracker/backend/Main.java \
    ${SRC_DIR}/com/bttracker/ui/MainApplication.java

if [ $? -ne 0 ]; then
    echo "ERROR: Compilation failed!"
    exit 1
fi

echo "[2/3] Creating backend JAR..."
jar cfe bttracker-backend.jar com.bttracker.backend.Main -C ${BUILD_DIR} .

echo "[3/3] Creating UI JAR..."
jar cfe bttracker-ui.jar com.bttracker.ui.MainApplication -C ${BUILD_DIR} .

echo
echo "=== Build Complete ==="
echo "Backend JAR: bttracker-backend.jar"
echo "UI JAR: bttracker-ui.jar"
echo
echo "To run:"
echo "  Backend: java -cp \"bttracker-backend.jar:lib/postgresql.jar\" com.bttracker.backend.Main"
echo "  UI: java --module-path \"\${JAVAFX_HOME}/lib\" --add-modules javafx.controls,javafx.graphics -cp \"bttracker-ui.jar:lib/postgresql.jar\" com.bttracker.ui.MainApplication"

chmod +x bttracker-backend.jar bttracker-ui.jar
