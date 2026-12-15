@echo off
setlocal
set "kt=keytool.exe"
if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\keytool.exe" set "kt=%ProgramFiles%\Android\Android Studio\jbr\bin\keytool.exe"
set "folder=%LOCALAPPDATA%\KurierPodpis"
if not exist "%folder%" mkdir "%folder%" || goto error
cd /d "%folder%" || goto error
if not exist kurier.p12 (
 echo Vytvori sa prvy podpis. Ak uz mate kluc z ineho PC, ukoncite okno a pouzite povodny kluc.
 pause
 "%kt%" -genkeypair -storetype PKCS12 -keystore kurier.p12 -alias kurier -storepass android -keypass android -keyalg RSA -keysize 3072 -validity 12000 -dname "CN=Kurier Dennik" || goto error
)
"%kt%" -list -keystore kurier.p12 -alias kurier -storepass android || goto error
echo Ulozte kopiu kurier.p12 na sukromne sifrovane ulozisko. Nikomu ju neposielajte.
explorer .
start "" "https://github.com/robusssss/kurier/settings/secrets/actions/new"
echo Do Name zadajte KURIER_KEYSTORE_BASE64. Vypnite historiu a synchronizaciu schranky.
echo Po stlaceni klavesu sa kluc skopiruje do schranky. Vlozte ho LEN do Secret na GitHube.
pause
powershell -NoProfile -Command "Set-Clipboard -Value ([Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path 'kurier.p12').Path)))" || goto error
echo Po Add secret stlacte klaves na vycistenie schranky.
pause
powershell -NoProfile -Command "Set-Clipboard -Value ' '"
start "" "https://github.com/robusssss/kurier/actions/workflows/build.yml"
echo Vyberte Run workflow, vetvu main a znova Run workflow.
pause
exit /b 0
:error
echo Nepodarilo sa pripravit podpis. Skontrolujte instalaciu Android Studia alebo JDK.
pause
exit /b 1
