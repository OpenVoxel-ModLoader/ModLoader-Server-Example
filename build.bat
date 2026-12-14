@echo off
rem Builds HungerGames.jar into dist\.
rem Needs the game jar (OPENVOXEL_GAME_JAR) and the ModLoader server jar (MODLOADER_SERVER_JAR); both are
rem searched next to this repo / in the launcher folder when the variables are not set.
setlocal
cd /d "%~dp0"
set "GAME=%OPENVOXEL_GAME_JAR%"
if "%GAME%"=="" if exist "..\ModLoader-Server\server\openvoxel.jar" set "GAME=..\ModLoader-Server\server\openvoxel.jar"
if "%GAME%"=="" if exist "..\ModLoader-Server\server\openvoxel-0.0.8-Debug.jar" set "GAME=..\ModLoader-Server\server\openvoxel-0.0.8-Debug.jar"
if "%GAME%"=="" if exist "..\..\..\Game\versions\0.0.8-Debug\openvoxel-0.0.8-Debug.jar" set "GAME=..\..\..\Game\versions\0.0.8-Debug\openvoxel-0.0.8-Debug.jar"
if "%GAME%"=="" ( echo Game jar not found; set OPENVOXEL_GAME_JAR ^(openvoxel-0.0.8-Debug.jar^). & exit /b 1 )
set "ML=%MODLOADER_SERVER_JAR%"
if "%ML%"=="" for /f "delims=" %%f in ('dir /b /o-d "..\ModLoader-Server\dist\ModLoader-v*-vgame-0.0.8-Debug-server.jar" 2^>nul ^| findstr /v javadoc') do if not defined ML set "ML=..\ModLoader-Server\dist\%%f"
if "%ML%"=="" ( echo ModLoader server jar not found; build ModLoader-Server or set MODLOADER_SERVER_JAR. & exit /b 1 )
if exist build rmdir /s /q build
mkdir build
if not exist dist mkdir dist
dir /s /b src\*.java > build\sources.txt
javac --release 11 -encoding UTF-8 -Xlint:-options -classpath "%GAME%;%ML%" -d build @build\sources.txt
if errorlevel 1 exit /b 1
del build\sources.txt
xcopy /e /y /q resources build\ >nul
jar --create --file "dist\HungerGames.jar" -C build .
if errorlevel 1 exit /b 1
if exist "..\ModLoader-Server\mods" copy /y "dist\HungerGames.jar" "..\ModLoader-Server\mods\" >nul
echo HungerGames.jar -^> dist ^(and ..\ModLoader-Server\mods if present^)
