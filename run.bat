@echo off
setlocal
cd /d "%~dp0"

echo Compiling Main.java...
javac Main.java
if errorlevel 1 (
    echo.
    echo Compilation failed. Make sure JDK 8 or newer is installed and "javac" is in PATH.
    pause
    exit /b 1
)

echo Running Maze Escape...
echo.
java Main

echo.
pause
