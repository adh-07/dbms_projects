@echo off
REM Run backend server

set CLASSPATH=bttracker-backend.jar;lib\postgresql.jar

java -Ddb.url=jdbc:postgresql://localhost:5432/bttracker ^
     -Ddb.user=postgres ^
     -Ddb.password=postgres ^
     -Dapi.port=8080 ^
     -Dmonitor.interval=2000 ^
     -cp "%CLASSPATH%" com.bttracker.backend.Main
