@echo off
rem Starts the restaurant order server: port 5000 for the Swing screens, port 8080 for the web app.
rem Double-click this file. Close the window or press Ctrl+C to stop the server.
setlocal
title Restaurant Order Server
cd /d "%~dp0"

if not exist "db.properties" goto noconfig

where java >nul 2>nul
if errorlevel 1 goto nojava

rem Find Maven: on the PATH first, then the copy that comes with NetBeans 21.
set "MVN="
where mvn >nul 2>nul && set "MVN=mvn"
if not defined MVN if exist "D:\NetBeans-21\netbeans\java\maven\bin\mvn.cmd" set "MVN=D:\NetBeans-21\netbeans\java\maven\bin\mvn.cmd"
if not defined MVN if exist "C:\Program Files\NetBeans-21\netbeans\java\maven\bin\mvn.cmd" set "MVN=C:\Program Files\NetBeans-21\netbeans\java\maven\bin\mvn.cmd"
if not defined MVN goto nomaven

rem Compile the latest code and copy the libraries the server needs into target\lib.
echo Building...
call "%MVN%" -q compile org.apache.maven.plugins:maven-dependency-plugin:3.7.1:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/lib
if errorlevel 1 goto buildfailed
goto run

:nomaven
rem Without Maven, run the last build if there is one.
if exist "target\classes\com\restaurant\ordersystem\server\OrderServer.class" if exist "target\lib" goto run
echo Maven was not found and the project has not been built yet.
echo Open the project in NetBeans and run this file again, or install Maven.
goto end

:run
echo Starting the server. Press Ctrl+C or close this window to stop it.
echo.
java -cp "target\classes;target\lib\*" com.restaurant.ordersystem.server.OrderServer
echo.
echo The server has stopped.
goto end

:noconfig
echo db.properties is missing.
echo Copy db.properties.example to db.properties and put your MySQL password in it.
goto end

:nojava
echo Java was not found. Install JDK 21 and try again.
goto end

:buildfailed
echo.
echo The build failed. See the messages above.

:end
echo.
pause
