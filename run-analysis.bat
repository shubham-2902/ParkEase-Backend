@echo off
SETLOCAL EnableDelayedExpansion

echo ========================================================
echo   ParkEase Enterprise Analysis Suite
echo ========================================================
echo.

REM Check if Maven wrapper exists
if exist mvnw.cmd goto HAS_MVNW
echo [ERROR] Maven wrapper (mvnw.cmd) not found in current directory.
echo Please run this script from the ParkEase-Backend root folder.
pause
exit /b 1

:HAS_MVNW
REM Prompt for SonarQube Token
echo Please enter your SonarQube Login Token:
set /p SONAR_TOKEN=

if not "%SONAR_TOKEN%"=="" goto HAS_TOKEN
echo [ERROR] Token cannot be empty. Analysis aborted.
pause
exit /b 1

:HAS_TOKEN

echo.
echo [1/2] Starting Clean Build and Unit Testing...
echo This may take a few minutes depending on your system...
call .\mvnw.cmd clean verify -DskipTests=false

if %ERRORLEVEL% EQU 0 goto BUILD_OK
echo.
echo [ERROR] Build or Tests failed! Please fix the errors above before running analysis.
pause
exit /b 1

:BUILD_OK
echo.
echo [2/2] Build Successful. Pushing to SonarQube...
call .\mvnw.cmd sonar:sonar -Dsonar.login=%SONAR_TOKEN% -Dsonar.host.url=http://localhost:9000

if %ERRORLEVEL% EQU 0 goto SONAR_OK
echo.
echo [ERROR] SonarQube analysis failed. Check your server status at http://localhost:9000
goto END

:SONAR_OK
echo.
echo ========================================================
echo   ANALYSIS COMPLETE!
echo   View results: http://localhost:9000
echo ========================================================

:END
pause
