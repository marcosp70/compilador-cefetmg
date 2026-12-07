@echo off
java -jar "%~dp0dist\compilador-etapa3.jar" %*
exit /b %errorlevel%
