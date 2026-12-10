@echo off
rem TalkLens build and run (Windows).  Usage: run.bat [chat-file]    Tests: run.bat test
chcp 65001 >nul
cd /d "%~dp0"
if exist out rmdir /s /q out
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d out @sources.txt
if errorlevel 1 (
    echo Compile failed. Check that JDK 17 or later is installed.
    exit /b 1
)
if /i "%~1"=="test" (
    java "-Dstdout.encoding=UTF-8" -cp out talklens.test.SelfTest
) else (
    java -cp out talklens.Main %*
)
