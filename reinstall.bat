@echo off
chcp 65001 >nul
setlocal

set "SRC=%~dp0build\distributions\vimEscChanger-1.0.0.zip"
set "PLUGINS=%LOCALAPPDATA%\JetBrains\IntelliJIdea2026.3\plugins"
set "DST=%PLUGINS%\vimEscChanger.zip"

echo ============================================
echo  vimEscChanger - reinstall plugin
echo ============================================
echo.

tasklist /FI "IMAGENAME eq idea64.exe" 2>NUL | find /I "idea64.exe" >NUL
if %ERRORLEVEL% EQU 0 (
    echo [ERROR] IDEA is still running!
    echo Please File -^> Exit in IDEA first, then run this script.
    echo.
    pause
    exit /b 1
)

if not exist "%SRC%" (
    echo [ERROR] Plugin package not found: %SRC%
    pause
    exit /b 1
)

echo Removing old plugin packages (old IDs would otherwise coexist)...
if exist "%PLUGINS%\SmartInputPro.zip" del /F /Q "%PLUGINS%\SmartInputPro.zip"
if exist "%PLUGINS%\SmartInputPro.zip.bak" del /F /Q "%PLUGINS%\SmartInputPro.zip.bak"
if exist "%PLUGINS%\Smart Input Pro.zip" del /F /Q "%PLUGINS%\Smart Input Pro.zip"

if exist "%DST%" (
    echo Backing up old plugin...
    copy /Y "%DST%" "%DST%.bak" >NUL
)

echo Installing new plugin...
copy /Y "%SRC%" "%DST%" >NUL
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Copy failed. Make sure the file is not locked.
    pause
    exit /b 1
)

echo.
echo [DONE] Plugin installed. Start IDEA now.
echo NOTE: if the old "Smart Input Pro" still appears in Settings ^> Plugins,
echo        uninstall it there once (it has a different plugin ID), then restart.
echo Test: type Chinese in Vim insert mode, press ESC to return to Normal mode,
echo        the IME should switch to English automatically.
echo.
pause
