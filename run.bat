@echo off
setlocal
cd /d "%~dp0"

where javac >nul 2>nul
if errorlevel 1 (
    echo Java Development Kit not found. Install a JDK and add it to PATH.
    pause
    exit /b 1
)

where java >nul 2>nul
if errorlevel 1 (
    echo Java runtime not found. Install a JDK and add it to PATH.
    pause
    exit /b 1
)

javac -encoding UTF-8 Main.java
if errorlevel 1 (
    echo Compilation failed.
    pause
    exit /b 1
)

java Main
if errorlevel 1 (
    echo The application exited with an error.
    pause
    exit /b 1
)

endlocal
