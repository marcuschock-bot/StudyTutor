@echo off
REM StudyTutor launcher for Windows
REM Copy .env.example to .env and enter your provider key locally.
cd /d "%~dp0"
java -cp "build;lib/gson-2.13.2.jar" App %1
