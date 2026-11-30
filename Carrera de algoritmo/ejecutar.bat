@echo off
REM Compila y ejecuta la Carrera de Algoritmos (requiere JDK 17 o superior)
cd /d "%~dp0"
if not exist out mkdir out
javac -encoding UTF-8 -d out src\*.java || (pause & exit /b 1)
java -cp out Main %*
