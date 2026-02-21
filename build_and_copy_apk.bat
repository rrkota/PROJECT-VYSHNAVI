@echo off
REM Builds the Android APK and copies it to this folder for easy copy to phone.
REM Requires: Java 17 (JDK) in PATH or JAVA_HOME set.

set PROJECT_ROOT=%~dp0
set ANDROID_DIR=%PROJECT_ROOT%android
set APK_SOURCE=%ANDROID_DIR%\app\build\outputs\apk\debug\app-debug.apk
set APK_DEST=%PROJECT_ROOT%YOLOv3Detection.apk

echo Building APK...
cd /d "%ANDROID_DIR%"
call gradlew.bat assembleDebug
if %ERRORLEVEL% neq 0 (
    echo.
    echo Build failed. Install Java 17 and add to PATH, or build from Android Studio:
    echo   File -^> Open -^> android folder, then Build -^> Build APK(s)
    pause
    exit /b 1
)

if exist "%APK_SOURCE%" (
    copy /Y "%APK_SOURCE%" "%APK_DEST%"
    echo.
    echo Done. APK saved to:
    echo   %APK_DEST%
    echo Copy YOLOv3Detection.apk to your phone and tap to install.
) else (
    echo APK not found at expected path.
)
pause
