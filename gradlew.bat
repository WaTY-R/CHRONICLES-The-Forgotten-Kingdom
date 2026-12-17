@echo off
setlocal
cd /d "%~dp0"
python gradle\bootstrap.py wrapper
if errorlevel 1 exit /b 1
set "JAVACMD=java"
if defined JAVA_HOME set "JAVACMD=%JAVA_HOME%\bin\java.exe"
"%JAVACMD%" -classpath gradle\wrapper\gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain %*
exit /b %ERRORLEVEL%
