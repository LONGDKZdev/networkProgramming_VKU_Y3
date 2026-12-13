@echo off
cd /d "%~dp0"
title VKU FTP Server & FileZilla Client Suite
if exist "FTP_Server_Final-1.0-SNAPSHOT.jar" (
    java -Dfile.encoding=UTF-8 -jar "FTP_Server_Final-1.0-SNAPSHOT.jar"
) else if exist "FTP_Server_FileZila.jar" (
    java -Dfile.encoding=UTF-8 -jar "FTP_Server_FileZila.jar"
) else if exist "target\FTP_Server_Final-1.0-SNAPSHOT.jar" (
    java -Dfile.encoding=UTF-8 -jar "target\FTP_Server_Final-1.0-SNAPSHOT.jar"
) else (
    echo [!] Khong tim thay file JAR. Hay chay "mvn clean package" trong IntelliJ truoc!
)
pause
