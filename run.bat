@echo off
setlocal
title Purrvolution

REM Navigate to the project directory
cd /d "%~dp0"

REM Check if Java Development Kit is installed
where javac >nul 2>&1
if errorlevel 1 (
    echo ERROR: Java Development Kit not found.
    echo Please install JDK 11 or newer and add it to PATH.
    pause
    exit /b 1
)

REM Create output directory
if not exist out mkdir out

REM Compile the game and party benchmark
echo Compiling Purrvolution...

javac -encoding UTF-8 -d out -sourcepath src src\rpg\Main.java src\rpg\party\PartyBenchmark.java

REM Handle compilation errors
if errorlevel 1 (
    echo.
    echo Compilation failed!
    pause
    exit /b 1
)

REM Launch the game
echo Launching Purrvolution...
java -Xmx512m -cp out rpg.Main

REM Handle runtime errors
if errorlevel 1 (
    echo.
    echo An error occurred while running the game.
    pause
    exit /b 1
)

endlocal