@echo off
REM Compile and run the game.
cd /d "%~dp0"
if exist out rmdir /s /q out
javac -d out -sourcepath src src\rpg\Main.java src\rpg\Benchmark.java
if errorlevel 1 pause & exit /b 1
java -cp out rpg.Main
