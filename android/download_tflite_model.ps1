# Download a TFLite object detection model compatible with the Task Vision ObjectDetector
# and place it in app/src/main/assets/ as detect.tflite
# Run from: PROJECT-VYSHNAVI\android

$assetsDir = Join-Path $PSScriptRoot "app\src\main\assets"
$dest = Join-Path $assetsDir "detect.tflite"

if (!(Test-Path $assetsDir)) {
    New-Item -ItemType Directory -Path $assetsDir -Force | Out-Null
}

# EfficientDet-Lite0: works with tensorflow-lite-task-vision ObjectDetector (has metadata)
$urls = @(
    "https://github.com/schu-lab/Tensorflow-Object-Detection/raw/refs/heads/main/efficientdet_lite0.tflite",
    "https://storage.googleapis.com/download.tensorflow.org/models/tflite/efficientdet_lite0_2021_09_06.zip"
)

Write-Host "Downloading TFLite model (EfficientDet-Lite0, Task-Vision compatible)..."
$ok = $false
foreach ($url in $urls) {
    try {
        if ($url -match "\.zip$") {
            $zipPath = Join-Path $env:TEMP "efficientdet_dl.zip"
            Invoke-WebRequest -Uri $url -OutFile $zipPath -UseBasicParsing
            $extractDir = Join-Path $env:TEMP "efficientdet_extract"
            if (Test-Path $extractDir) { Remove-Item $extractDir -Recurse -Force }
            Expand-Archive -Path $zipPath -DestinationPath $extractDir -Force
            $tflite = Get-ChildItem -Path $extractDir -Recurse -Filter "*.tflite" -ErrorAction SilentlyContinue | Select-Object -First 1
            if ($tflite) { Copy-Item $tflite.FullName -Destination $dest -Force; $ok = $true }
        } else {
            Invoke-WebRequest -Uri $url -OutFile $dest -UseBasicParsing
            $ok = $true
        }
        if ($ok) { break }
    } catch {
        Write-Host "  $url failed, trying next..."
    }
}

if ($ok -and (Test-Path $dest)) {
    Write-Host "Done. detect.tflite is in app/src/main/assets/"
    Write-Host "Rebuild the app in Android Studio and reinstall on your phone."
} else {
    Write-Host "Download failed. Add detect.tflite manually to: $assetsDir"
    exit 1
}
