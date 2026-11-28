@echo off

chcp 65001 > nul

cd Programa\FileSystemSimulator

java -cp "build\classes;lib\jline-4.7.1-jdk11.jar" filesystemsimulator.FileSystemSimulator

pause