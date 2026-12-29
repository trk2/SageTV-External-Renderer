@echo off
rem Builds dist\sagetv-external-renderer.jar.
rem
rem   set SAGE_JAR=C:\Program Files\SageTV\SageTV\Sage.jar
rem   set JNA_JAR=C:\path\to\jna-5.x.jar
rem   build.bat
rem
rem Needs a JDK (8 or newer). The jar targets Java 8, which is what SageTV runs on.
setlocal
if "%SAGE_JAR%"=="" (echo Set SAGE_JAR to the path of SageTV's Sage.jar & exit /b 1)
if "%JNA_JAR%"=="" (echo Set JNA_JAR to the path of jna-5.x.jar & exit /b 1)
if "%VERSION%"=="" set VERSION=0.3.0-rc1

if exist build rmdir /s /q build
if exist dist rmdir /s /q dist
mkdir build\classes
mkdir dist
javac --release 8 -Xlint:all -cp "%SAGE_JAR%;%JNA_JAR%" -d build\classes src\externalrenderer\*.java || exit /b 1
(
  echo Manifest-Version: 1.0
  echo Implementation-Title: sagetv-external-renderer
  echo Implementation-Version: %VERSION%
) > build\MANIFEST.MF
jar cfm dist\sagetv-external-renderer.jar build\MANIFEST.MF -C build\classes . || exit /b 1
echo Built dist\sagetv-external-renderer.jar (%VERSION%)
