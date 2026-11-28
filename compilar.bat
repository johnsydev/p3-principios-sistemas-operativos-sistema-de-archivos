@echo off
if not exist "Programa\FileSystemSimulator\build\classes" mkdir "Programa\FileSystemSimulator\build\classes"
dir /s /b "Programa\FileSystemSimulator\src\*.java" > sources.txt
javac --release 21 -encoding UTF-8 -d "Programa\FileSystemSimulator\build\classes" -cp "Programa\FileSystemSimulator\lib\jline-4.7.1-jdk11.jar" @sources.txt
del sources.txt