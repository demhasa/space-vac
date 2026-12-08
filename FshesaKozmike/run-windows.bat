@echo off
cd /d "%~dp0"
if not exist out mkdir out
javac -encoding UTF-8 -d out src\fshesa\*.java
if errorlevel 1 (
  echo Kompilimi deshtoi. A eshte instaluar Java JDK 17+?
  pause
  exit /b 1
)
java -cp out fshesa.Main
