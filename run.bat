@echo off
rem Compile and start the Student Management System (Java 11 or newer)
if not exist out mkdir out
javac -cp lib\sqlite-jdbc.jar -d out backend\*.java
if errorlevel 1 exit /b 1
java -cp "out;lib\sqlite-jdbc.jar" Main frontend
