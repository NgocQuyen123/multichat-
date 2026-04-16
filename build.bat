@echo off
REM ═══════════════════════════════════════════════════════
REM  MultiChat Build Script (Windows)
REM  Biên dịch tất cả module và tạo fat JAR
REM ═══════════════════════════════════════════════════════

echo.
echo ╔═══════════════════════════════════════╗
echo ║     MultiChat Build Tool v1.0         ║
echo ╚═══════════════════════════════════════╝
echo.

REM Build toàn bộ project
echo [1/3] Build tất cả module...
call mvn clean package -DskipTests
if %ERRORLEVEL% neq 0 (
    echo [ERROR] Build thất bại!
    pause
    exit /b 1
)

echo.
echo [2/3] Copy JAR files...
if not exist "dist" mkdir dist

copy "server-core\target\server-core-1.0.0-jar-with-dependencies.jar" "dist\multichat-server.jar" >nul
copy "client-ui\target\client-ui-1.0.0-jar-with-dependencies.jar"     "dist\multichat-client.jar" >nul
copy "admin-ui\target\admin-ui-1.0.0-jar-with-dependencies.jar"       "dist\multichat-admin.jar"  >nul

echo.
echo [3/3] Tạo script chạy...

REM Script chạy server
echo @echo off > dist\run-server.bat
echo echo Khoi dong MultiChat Server... >> dist\run-server.bat
echo java -jar multichat-server.jar >> dist\run-server.bat
echo pause >> dist\run-server.bat

REM Script chạy client
echo @echo off > dist\run-client.bat
echo java -jar multichat-client.jar >> dist\run-client.bat

REM Script chạy admin
echo @echo off > dist\run-admin.bat
echo java -jar multichat-admin.jar >> dist\run-admin.bat

echo.
echo ✅ Build thành công! Các file JAR nằm trong thư mục: dist\
echo.
echo    multichat-server.jar  - Core Server (chạy trên cloud)
echo    multichat-client.jar  - Client UI   (người dùng)
echo    multichat-admin.jar   - Admin UI    (quản trị)
echo.
dir dist\*.jar
pause
