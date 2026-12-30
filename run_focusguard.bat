@echo off
title FocusGuard - Android Emulator Launcher
set "ANDROID_HOME=D:\Android\Sdk"
set "ANDROID_SDK_ROOT=D:\Android\Sdk"
set "ANDROID_AVD_HOME=D:\Android\Avd"
set "PATH=%ANDROID_HOME%\platform-tools;%ANDROID_HOME%\emulator;%PATH%"

echo ==================================================
echo   Starting FocusGuard_Phone Android Emulator
echo ==================================================
if exist "%ANDROID_AVD_HOME%\FocusGuard_Phone.avd\hardware-qemu.ini.lock" (
    rmdir /s /q "%ANDROID_AVD_HOME%\FocusGuard_Phone.avd\hardware-qemu.ini.lock" >nul 2>&1
    del /f /q "%ANDROID_AVD_HOME%\FocusGuard_Phone.avd\hardware-qemu.ini.lock" >nul 2>&1
)
if exist "%ANDROID_AVD_HOME%\FocusGuard_Phone.avd\multiinstance.lock" (
    del /f /q "%ANDROID_AVD_HOME%\FocusGuard_Phone.avd\multiinstance.lock" >nul 2>&1
)
start "FocusGuard Android Emulator" "%ANDROID_HOME%\emulator\emulator.exe" -avd FocusGuard_Phone -no-boot-anim -no-snapshot-load -gpu auto

echo Waiting for Android phone to boot...
adb wait-for-device
:wait_boot
set "BOOT="
for /f "tokens=*" %%A in ('adb shell getprop sys.boot_completed 2^>nul') do set BOOT=%%A
if not "%BOOT%"=="1" (
    timeout /t 2 /nobreak >nul
    goto wait_boot
)

echo Installing FocusGuard APK...
adb install -r "C:\Users\admin\.gemini\antigravity\scratch\FocusGuard\FocusGuard-v1.0.apk"

echo Launching FocusGuard!
adb shell am start -S -n com.focusguard.app/.MainActivity
echo Done! FocusGuard is running in the Android Emulator window.
timeout /t 4 >nul
