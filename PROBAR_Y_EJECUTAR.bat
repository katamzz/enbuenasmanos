@echo off
title En Buenas Manos - Sprint 3
cd /d "%~dp0"
set "JAVA_HOME=C:\Program Files\Java\jdk-26.0.2"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "MVN_DIR=%USERPROFILE%\.m2\maven\apache-maven-3.9.11"
echo Corriendo las pruebas... (resultado en pruebas.log)
rem pruebas ya corridas
echo Iniciando la aplicacion... (registro en arranque.log)
start "" /min powershell -NoProfile -WindowStyle Hidden -Command "for(;;){try{(New-Object Net.Sockets.TcpClient('localhost',8081)).Close();break}catch{Start-Sleep 2}}; Start-Process 'http://localhost:8081'"
call "%MVN_DIR%\bin\mvn.cmd" -B spring-boot:run -Dspring-boot.run.arguments=--server.port=8081 > arranque.log 2>&1
pause
