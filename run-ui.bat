@echo off
REM Run JavaFX UI

set JAVAFX_MODULES=javafx.controls,javafx.graphics,javafx.base
set CLASSPATH=bttracker-ui.jar;lib\postgresql.jar

java --module-path "%JAVAFX_HOME%\lib" ^
     --add-modules %JAVAFX_MODULES% ^
     -cp "%CLASSPATH%" com.bttracker.ui.MainApplication
