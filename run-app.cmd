@echo off
setlocal
cd /d "%~dp0"
if not exist "target\quan-ly-sinh-vien-1.0-SNAPSHOT.jar" (
    echo Hay chay mvn package truoc khi mo ung dung.
    pause
    exit /b 1
)
if defined JAVA_HOME (
    "%JAVA_HOME%\bin\java.exe" -jar "target\quan-ly-sinh-vien-1.0-SNAPSHOT.jar"
) else (
    java -jar "target\quan-ly-sinh-vien-1.0-SNAPSHOT.jar"
)
if errorlevel 1 pause
