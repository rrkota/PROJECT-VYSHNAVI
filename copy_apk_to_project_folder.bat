@echo off
REM Run this AFTER building in Android Studio. Copies the APK to this folder.

set PROJECT_ROOT=%~dp0
set APK_SOURCE=%PROJECT_ROOT%android\app\build\outputs\apk\debug\app-debug.apk
set APK_DEST=%PROJECT_ROOT%YOLOv3Detection.apk

if not exist "%APK_SOURCE%" (
    echo APK not found at:
    echo   %APK_SOURCE%
    echo.
    echo Build the app in Android Studio first: Build -^> Build APK(s)
    echo Then run this script again.
    pause
    exit /b 1
)

copy /Y "%APK_SOURCE%" "%APK_DEST%"
echo.
echo Done. APK copied to:
echo   %APK_DEST%
echo.
echo Copy YOLOv3Detection.apk to your phone and tap to install.
pause
