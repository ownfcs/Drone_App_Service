@echo off
set ADB="C:\Users\superbee\AppData\Local\Android\Sdk\platform-tools\adb.exe"

echo Looking for connected phone...
for /f "tokens=1" %%d in ('%ADB% devices ^| findstr /v "List" ^| findstr "device$"') do (
    if not "%%d"=="emulator-5554" (
        set PHONE=%%d
    )
)

if "%PHONE%"=="" (
    echo No phone found. Plug it in via USB with debugging enabled, then run this again.
    pause
    exit /b 1
)

echo Found phone: %PHONE%
%ADB% -s %PHONE% reverse tcp:8081 tcp:8081
echo Done. Backend port 8081 is now tunneled to your phone.
pause
