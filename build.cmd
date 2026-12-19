@echo off
setlocal
cd /d "%~dp0"
set "LIB=libs\heroes_task_lib-1.0-SNAPSHOT.jar"
set "OUT=build\offline-%RANDOM%-%RANDOM%"
if not exist "%LIB%" (
  echo Missing %LIB%
  exit /b 1
)
mkdir "%OUT%\classes" || exit /b 1
javac --release 17 -encoding UTF-8 -Xlint:all -cp "%LIB%" -d "%OUT%\classes" src\programs\*.java || exit /b 1
jar --create --file "%OUT%\plugin.jar" -C "%OUT%\classes" . || exit /b 1
javac --release 17 -encoding UTF-8 -Xlint:all -cp "%LIB%;%OUT%\plugin.jar" -d "%OUT%\tests" test\programs\*.java || exit /b 1
java -cp "%LIB%;%OUT%\plugin.jar;%OUT%\tests" programs.AlgorithmTests || exit /b 1
copy /y "%OUT%\plugin.jar" "heroes-student-task.jar" >nul || exit /b 1
echo Built heroes-student-task.jar
