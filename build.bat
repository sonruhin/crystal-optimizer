@echo off
cd /d "%~dp0"
setlocal enabledelayedexpansion
REM ============================================================
REM  Crystal PvP Optimizer - Gradle + Fabric Loom ile build
REM  Remap (Mojang -> intermediary) Loom terefinden avtomatik edilir.
REM  intermediary.jar / libs / tiny-remapper LAZIM DEYIL.
REM  Teleb: JDK 21 (javac ve java PATH-da) + internet (ilk defe)
REM ============================================================

set GRADLE_VER=9.2.0
set DIST=%USERPROFILE%\.crystalpvp-gradle
set GRADLE_HOME=%DIST%\gradle-%GRADLE_VER%

where java >nul 2>&1
if errorlevel 1 (
  echo [XETA] java tapilmadi. JDK 21 qurasdirin.
  goto fail
)
where javac >nul 2>&1
if errorlevel 1 (
  echo [XETA] javac tapilmadi - JRE yox, JDK 21 lazimdir.
  goto fail
)

if exist "%GRADLE_HOME%\bin\gradle.bat" goto have_gradle
echo [1/3] Gradle %GRADLE_VER% yuklenir...
if not exist "%DIST%" mkdir "%DIST%"
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-%GRADLE_VER%-bin.zip' -OutFile '%DIST%\gradle.zip'; Expand-Archive -Force '%DIST%\gradle.zip' '%DIST%'"
if errorlevel 1 (
  echo [XETA] Gradle yuklenmedi. Internet baglantisini yoxlayin.
  goto fail
)
:have_gradle

echo [2/3] Build edilir (ilk defe 5-10 deqiqe ceke biler)...
REM Evvelce OFFLINE (yuklenmis cache ile) cehd edilir; cache yoxdursa internetle yuklenir.
call "%GRADLE_HOME%\bin\gradle.bat" build --offline --no-daemon
if not errorlevel 1 goto built
echo      Offline build alinmadi (cache yoxdur?). Internetle yuklenir...
call "%GRADLE_HOME%\bin\gradle.bat" build --no-daemon
if errorlevel 1 (
  echo [XETA] Build ugursuz oldu. Yuxaridaki mesaja baxin.
  goto fail
)
:built

echo [3/3] Hazirdir.
echo.
echo [OK] Mod fayli: %~dp0build\libs\crystalpvp-1.3.1.jar
echo      (-sources.jar yox, adi jar-i .minecraft\mods qovluguna atin)
goto end

:fail
echo.
echo ===== BUILD UGURSUZ OLDU =====

:end
pause
endlocal
