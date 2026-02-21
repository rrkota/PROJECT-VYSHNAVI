# Download gradle-wrapper.jar so gradlew.bat works (run once)
$dir = Split-Path -Parent $MyInvocation.MyCommand.Path
$wrapperDir = Join-Path $dir "gradle\wrapper"
$jarPath = Join-Path $wrapperDir "gradle-wrapper.jar"

if (Test-Path $jarPath) {
    Write-Host "gradle-wrapper.jar already exists."
    exit 0
}

$url = "https://github.com/gradle/gradle/raw/v8.2.0/gradle/wrapper/gradle-wrapper.jar"
Write-Host "Downloading gradle-wrapper.jar..."
New-Item -ItemType Directory -Force -Path $wrapperDir | Out-Null
try {
    Invoke-WebRequest -Uri $url -OutFile $jarPath -UseBasicParsing
    Write-Host "Done. You can now run: .\gradlew assembleDebug"
} catch {
    Write-Host "Download failed. Use Android Studio instead: File -> Open -> android folder, then Build -> Build APK(s)"
}
