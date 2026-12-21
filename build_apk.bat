@echo off
setlocal enabledelayedexpansion

if "%ANDROID_SDK_ROOT%"=="" (
  if not "%ANDROID_HOME%"=="" (
    set "ANDROID_SDK_ROOT=%ANDROID_HOME%"
  ) else (
    set "ANDROID_SDK_ROOT=%LOCALAPPDATA%\Android\Sdk"
  )
)

set "API_LEVEL=36"
set "BUILD_TOOLS_VER=36.0.0"
set "ANDROID_JAR=%ANDROID_SDK_ROOT%\platforms\android-%API_LEVEL%\android.jar"
set "BT=%ANDROID_SDK_ROOT%\build-tools\%BUILD_TOOLS_VER%"

if not exist "%ANDROID_JAR%" (
  echo ERROR: Missing %ANDROID_JAR%
  exit /b 1
)

if exist build_cli rmdir /s /q build_cli
mkdir build_cli\gen build_cli\classes build_cli\dex dist

echo [1/6] Compiling resources...
"%BT%\aapt2.exe" compile --dir app\src\main\res -o build_cli\compiled_res.zip || exit /b 1

echo [2/6] Linking resources and manifest...
"%BT%\aapt2.exe" link -o build_cli\unsigned.apk -I "%ANDROID_JAR%" --manifest app\src\main\AndroidManifest.xml --java build_cli\gen --min-sdk-version 26 --target-sdk-version %API_LEVEL% --version-code 1 --version-name 1.0.0 --auto-add-overlay build_cli\compiled_res.zip || exit /b 1

echo [3/6] Compiling pure Java sources...
dir /s /b app\src\main\java\*.java build_cli\gen\*.java > build_cli\sources.txt
javac -source 17 -target 17 -encoding UTF-8 -cp "%ANDROID_JAR%" -d build_cli\classes @build_cli\sources.txt || exit /b 1

echo [4/6] Running d8...
dir /s /b build_cli\classes\*.class > build_cli\classes.txt
call "%BT%\d8.bat" --release --min-api 26 --lib "%ANDROID_JAR%" --output build_cli\dex @build_cli\classes.txt || exit /b 1

echo [5/6] Packing classes.dex and aligning...
powershell -NoProfile -Command "Add-Type -AssemblyName System.IO.Compression.FileSystem; $z=[System.IO.Compression.ZipFile]::Open('build_cli\unsigned.apk','Update'); Get-ChildItem 'build_cli\dex\*.dex' | ForEach-Object { [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($z,$_.FullName,$_.Name,'Optimal') | Out-Null }; $z.Dispose()" || exit /b 1
"%BT%\zipalign.exe" -f -p 4 build_cli\unsigned.apk build_cli\aligned.apk || exit /b 1

if not exist keystore mkdir keystore
if not exist keystore\sales-tracker-release.jks (
  keytool -genkeypair -keystore keystore\sales-tracker-release.jks -storepass salestracker2026 -keypass salestracker2026 -alias salestracker -keyalg RSA -keysize 4096 -validity 10950 -dname "CN=Sales Tracker,O=Sales Tracker,C=IN" || exit /b 1
)

echo [6/6] Signing APK...
call "%BT%\apksigner.bat" sign --ks keystore\sales-tracker-release.jks --ks-key-alias salestracker --ks-pass pass:salestracker2026 --key-pass pass:salestracker2026 --out dist\Sales-Tracker-release.apk build_cli\aligned.apk || exit /b 1
call "%BT%\apksigner.bat" verify dist\Sales-Tracker-release.apk || exit /b 1

echo SUCCESS! Built pure native APK at dist\Sales-Tracker-release.apk
endlocal
