@echo off
chcp 65001 > nul
setlocal
cd /d "%~dp0"

where javac >nul 2>nul
if errorlevel 1 (
    echo [오류] javac 를 찾을 수 없습니다. JDK 17 이상을 설치하고 PATH 에 추가하세요.
    pause
    exit /b 1
)

if not exist "out\classes" mkdir "out\classes"
dir /b /s "src\*.java" > "%TEMP%\geister_sources.txt"
javac -encoding UTF-8 -d "out\classes" "@%TEMP%\geister_sources.txt"
if errorlevel 1 (
    echo [오류] 컴파일 실패
    pause
    exit /b 1
)

java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstdin.encoding=UTF-8 -cp "out\classes" geister.Main %*
endlocal
