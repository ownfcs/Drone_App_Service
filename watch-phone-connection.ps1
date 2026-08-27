$adb = "C:\Users\superbee\AppData\Local\Android\Sdk\platform-tools\adb.exe"

while ($true) {
    $lines = & $adb devices 2>$null | Select-String "\tdevice$"
    foreach ($line in $lines) {
        $serial = ($line -split "\t")[0].Trim()
        if ($serial -notlike "emulator-*") {
            & $adb -s $serial reverse tcp:8081 tcp:8081 2>$null | Out-Null
        }
    }
    Start-Sleep -Seconds 3
}
