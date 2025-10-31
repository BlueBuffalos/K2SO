@echo off
echo Building K2SO APK...

REM Check if we have Java
java -version >nul 2>&1
if errorlevel 1 (
    echo ERROR: Java not found! Please install Java 17+ or Android Studio
    echo Download from: https://adoptium.net/
    pause
    exit /b 1
)

REM Make sure we're in the right directory
cd /d "%~dp0"

REM Try to build
echo Running Gradle build...
call gradlew.bat assembleDebug

if errorlevel 1 (
    echo.
    echo BUILD FAILED! 
    echo.
    echo Try these solutions:
    echo 1. Install Android Studio: https://developer.android.com/studio
    echo 2. Or use GitHub Codespaces for online build
    echo.
    pause
    exit /b 1
)

echo.
echo SUCCESS! APK built at: app\build\outputs\apk\debug\app-debug.apk
echo.
pause