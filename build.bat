@echo off
REM ===== CrossWire Duel - build + installer (Windows, JDK 17+ required) =====
REM For the .exe installer jpackage needs the WiX Toolset 3.x installed (https://wixtoolset.org).
setlocal
cd /d "%~dp0"

if exist out rmdir /s /q out
if exist dist rmdir /s /q dist
if exist installer rmdir /s /q installer
mkdir out dist installer

echo [1/4] Compiling...
javac -encoding UTF-8 -d out src\crosswire\*.java || goto :err

echo [2/4] Generating logo and icon...
java -cp out crosswire.IconMaker assets || goto :err

echo [3/4] Packaging jar...
jar --create --file dist\CrossWire.jar --main-class crosswire.Main -C out . || goto :err

echo [4/4] Building Windows installer...
jpackage --type exe --name "CrossWire Duel" --app-version 1.0 ^
  --vendor "Your Name" --description "Two-computer real-time Tic-Tac-Toe" ^
  --input dist --main-jar CrossWire.jar --main-class crosswire.Main ^
  --icon assets\crosswire.ico --dest installer ^
  --win-menu --win-shortcut --win-dir-chooser --win-menu-group "CrossWire Duel" ^
  --java-options "-Dfile.encoding=UTF-8" || goto :err

echo.
echo Done. Installer is in the "installer" folder.
goto :eof
:err
echo Build failed.
exit /b 1
