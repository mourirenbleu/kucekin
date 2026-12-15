@echo off
setlocal
where mvn >nul 2>nul
if errorlevel 1 (
  echo Maven belum terpasang atau belum masuk PATH.
  echo Instal Apache Maven, lalu jalankan file ini kembali.
  pause
  exit /b 1
)
echo Menjalankan Kucek.in...
mvn clean compile exec:java
if errorlevel 1 pause
