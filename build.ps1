$ErrorActionPreference = "Stop"
if (-not (Test-Path ".\gradle\wrapper\gradle-wrapper.jar")) {
    Write-Host "gradle-wrapper.jar not found, generating wrapper first..."
    gradle wrapper
}
.\gradlew.bat assembleDebug
