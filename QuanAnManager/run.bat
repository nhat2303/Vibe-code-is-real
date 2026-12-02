@echo off
cd /d "%~dp0"
if not exist target\quan-an-manager.jar call mvn -q clean package
java -jar target\quan-an-manager.jar
