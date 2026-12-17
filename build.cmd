@echo off
rem The only build path on Windows (Architecture AD-22). Keep in step with build.sh.
rem   build.cmd                 compile, build the three jars, run every test
rem   build.cmd test [text]     the same, running only tests whose Class.method name contains the text
rem   build.cmd jars            compile and build the three jars, no tests
rem   build.cmd confirm-infa    extract the Informatica sample estates and write the confirmation report
rem   build.cmd confirm-odi     extract the ODI sample estates and write the confirmation report
rem   build.cmd skills          copy skills\ unchanged to .agents\skills\ (AD-18)
setlocal enabledelayedexpansion
cd /d "%~dp0"
set MAIN_OUT=build\classes\main
set TEST_OUT=build\classes\test
set VERSION=0.1.0
set SHARED_PKGS=inf2py\core inf2py\shared inf2py\out inf2py\in\kb
set INFA_PKGS=%SHARED_PKGS% inf2py\in\xml inf2py\slice inf2py\cli\infa inf2py\in\powercenter inf2py\infa
set ODI_PKGS=%SHARED_PKGS% inf2py\in\xml inf2py\slice inf2py\cli\odi inf2py\in\odi inf2py\odi
set COMMON_PKGS=%SHARED_PKGS% inf2py\cli\common inf2py\gate inf2py\hcm inf2py\ready

set ACTION=%1
if "%ACTION%"=="" set ACTION=build

if "%ACTION%"=="build" goto :build
if "%ACTION%"=="test" goto :test
if "%ACTION%"=="jars" goto :jarsonly
if "%ACTION%"=="confirm-infa" goto :confirminfa
if "%ACTION%"=="confirm-odi" goto :confirmodi
if "%ACTION%"=="skills" goto :skills
echo usage: build.cmd [build ^| test [text] ^| jars ^| confirm-infa ^| confirm-odi ^| skills] 1>&2
exit /b 2

:build
call :compile || exit /b 1
call :jars || exit /b 1
java -cp "%MAIN_OUT%;%TEST_OUT%" inf2py.TestRunner || exit /b 1
python tools\test_kb.py || exit /b 1
echo built build\inf2py-infa.jar build\inf2py-odi.jar build\inf2py-common.jar
exit /b 0

:test
call :compile || exit /b 1
call :jars || exit /b 1
java -cp "%MAIN_OUT%;%TEST_OUT%" inf2py.TestRunner %2 || exit /b 1
exit /b 0

:jarsonly
call :compile || exit /b 1
call :jars || exit /b 1
exit /b 0

:confirminfa
call :compile || exit /b 1
call :jars || exit /b 1
java -cp "%MAIN_OUT%;%TEST_OUT%" inf2py.ConfirmReport infa || exit /b 1
exit /b 0

:confirmodi
call :compile || exit /b 1
call :jars || exit /b 1
java -cp "%MAIN_OUT%;%TEST_OUT%" inf2py.ConfirmReport odi || exit /b 1
exit /b 0

:skills
if not exist .agents\skills mkdir .agents\skills
copy /y skills\migration-conventions.md .agents\skills\migration-conventions.md >nul || exit /b 1
for /d %%d in (skills\migration-*) do (
    if exist ".agents\skills\%%~nxd" rmdir /s /q ".agents\skills\%%~nxd"
    xcopy /e /i /q "%%d" ".agents\skills\%%~nxd" >nul || exit /b 1
    echo copied %%d
)
exit /b 0

:compile
if exist build\classes rmdir /s /q build\classes
for /d %%d in (build\jar-*) do rmdir /s /q "%%d"
del /q build\*.jar 2>nul
mkdir "%MAIN_OUT%" "%TEST_OUT%" 2>nul
dir /s /b src\main\java\*.java > build\main-sources.txt
dir /s /b src\test\java\*.java > build\test-sources.txt
javac --release 11 -encoding UTF-8 -Xlint:all -Werror -d "%MAIN_OUT%" @build\main-sources.txt || exit /b 1
javac --release 11 -encoding UTF-8 -Xlint:all -Werror -cp "%MAIN_OUT%" -d "%TEST_OUT%" @build\test-sources.txt || exit /b 1
exit /b 0

:jars
call :makejar inf2py-infa inf2py.cli.infa.Main %INFA_PKGS% || exit /b 1
call :makejar inf2py-odi inf2py.cli.odi.Main %ODI_PKGS% || exit /b 1
call :makejar inf2py-common inf2py.cli.common.Main %COMMON_PKGS% || exit /b 1
exit /b 0

:makejar
set NAME=%1
set MAINCLASS=%2
set STAGE=build\jar-%NAME%
if exist "%STAGE%" rmdir /s /q "%STAGE%"
mkdir "%STAGE%"
shift
shift
:pkgloop
if "%~1"=="" goto :pkgdone
if exist "%MAIN_OUT%\%~1" (
    mkdir "%STAGE%\%~1" 2>nul
    copy /y "%MAIN_OUT%\%~1\*.class" "%STAGE%\%~1\" >nul
)
shift
goto :pkgloop
:pkgdone
(echo Main-Class: %MAINCLASS%& echo Implementation-Title: %NAME%& echo Implementation-Version: %VERSION%) > build\%NAME%.mf
jar --create --file build\%NAME%.jar --manifest build\%NAME%.mf -C "%STAGE%" . || exit /b 1
exit /b 0
