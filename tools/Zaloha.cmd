@echo off
setlocal
cd /d "%~dp0"
set "adb=adb.exe"
if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" set "adb=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if exist "%~dp0adb.exe" set "adb=%~dp0adb.exe"
set "target=Kurier-%RANDOM%-%RANDOM%"
mkdir "%target%" || goto error
echo Ulozte zmeny v Kurierovi. Pripojte telefon cez USB a potvrdte ladenie.
pause
"%adb%" shell run-as com.robus.nazovapky id || goto error
"%adb%" shell am force-stop com.robus.nazovapky || goto error
"%adb%" exec-out run-as com.robus.nazovapky tar -cf - databases files > "%target%\data.tar" || goto error
cd "%target%" || goto error
tar -xf data.tar || goto error
if not exist databases\kurier_dennik.db goto error
tar -a -cf Kurier.zip databases files || goto error
mkdir overenie || goto error
tar -xf Kurier.zip -C overenie || goto error
powershell -NoProfile -Command "$ErrorActionPreference='Stop'; $root=(Get-Location).Path; Get-ChildItem -LiteralPath 'databases','files' -File -Recurse -Force | ForEach-Object { $copy=Join-Path 'overenie' $_.FullName.Substring($root.Length+1); if ((Get-FileHash -LiteralPath $_.FullName).Hash -ne (Get-FileHash -LiteralPath $copy).Hash) {throw 'Chyba kontroly'} }; if ((Get-Item databases/kurier_dennik.db).Length -lt 512) {throw 'Chyba databazy'}" || goto error
echo Zaloha a kontrola suborov dokoncena. Uschovajte cely priecinok v sukromi.
echo Skopirujte Kurier.zip aj do telefonu do priecinka Download.
explorer .
pause
exit /b 0
:error
echo Zaloha nebola overena. NEODINSTALUJTE aplikaciu.
pause
exit /b 1
