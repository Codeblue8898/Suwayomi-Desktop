@echo off
setlocal
if exist "C:\work\jdk-21\bin\java.exe" (
    set "JAVA_HOME=C:\work\jdk-21"
    set "PATH=C:\work\jdk-21\bin;%PATH%"
)
cd /d "%~dp0"
call gradlew.bat :desktop:run
endlocal
