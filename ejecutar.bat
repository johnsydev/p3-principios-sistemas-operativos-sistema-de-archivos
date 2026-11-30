@echo off

chcp 65001 > nul

cd Programa\FileSystemSimulator

set BASE=%~dp0Programa\FileSystemSimulator
set CLASSPATH=%BASE%\build\classes;%BASE%\lib\jline-4.7.1-jdk11.jar

java myFileSystem %*