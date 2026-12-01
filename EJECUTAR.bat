@echo off
title En Buenas Manos
cd /d "%~dp0"
set "JAVA_HOME=C:\Program Files\Java\jdk-26.0.2"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "MVN_VER=3.9.11"
set "MVN_DIR=%USERPROFILE%\.m2\maven\apache-maven-%MVN_VER%"
if exist "%MVN_DIR%\bin\mvn.cmd" goto correr
echo Descargando Maven %MVN_VER% (solo la primera vez)...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; $d=$env:USERPROFILE+'\.m2\maven'; New-Item -ItemType Directory -Force -Path $d | Out-Null; $z=$env:TEMP+'\maven-ebm.zip'; Invoke-WebRequest -Uri 'https://archive.apache.org/dist/maven/maven-3/%MVN_VER%/binaries/apache-maven-%MVN_VER%-bin.zip' -OutFile $z; Expand-Archive -Force $z $d"
:correr
echo Iniciando En Buenas Manos... el navegador se abre solo cuando este listo.
start "" /min powershell -NoProfile -WindowStyle Hidden -Command "for(;;){try{(New-Object Net.Sockets.TcpClient('localhost',8080)).Close();break}catch{Start-Sleep 2}}; Start-Process 'http://localhost:8080'"
call "%MVN_DIR%\bin\mvn.cmd" spring-boot:run
pause
