@echo off
title Cafe Fore - Admin Back-Office
cd /d "%~dp0"

if not exist "build\classes\com\pos\admin\AdminApp.class" (
    echo Mengompilasi proyek Cafe Fore Admin...
    if not exist "build\classes" mkdir "build\classes"
    powershell -NoProfile -Command "$f = Get-ChildItem -Path 'src' -Recurse -Filter '*.java' | ForEach-Object { $_.FullName }; & 'C:\Program Files\Java\jdk-24\bin\javac.exe' --release 17 -encoding UTF-8 -cp 'lib\flatlaf-3.6.1.jar' -d 'build\classes' $f"
)

echo Menjalankan Cafe Fore - App Admin (Back-Office)...
"C:\Program Files\Java\jdk-24\bin\java.exe" --enable-native-access=ALL-UNNAMED -cp "build\classes;lib\flatlaf-3.6.1.jar" com.pos.admin.AdminApp
