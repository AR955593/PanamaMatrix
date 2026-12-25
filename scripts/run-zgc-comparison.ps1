New-Item -ItemType Directory -Force -Path "$PSScriptRoot\..\reports" | Out-Null

$jdk25 = Get-ChildItem "$env:USERPROFILE\.gradle\jdks" -Directory -ErrorAction SilentlyContinue | Where-Object { $_.Name -like "*25*" } | Select-Object -First 1
if ($jdk25) {
    $env:JAVA_HOME = $jdk25.FullName
    $env:Path = "$env:JAVA_HOME\bin;$env:Path"
}

& "$PSScriptRoot\..\gradlew.bat" :cli:installDist --no-daemon
$cliBat = "$env:TEMP\panamamatrix-cli-build\install\panamamatrix\bin\panamamatrix.bat"
if (-not (Test-Path $cliBat)) {
    $cliBat = "$PSScriptRoot\..\cli\build\install\panamamatrix\bin\panamamatrix.bat"
}

$env:JAVA_OPTS = ""
Write-Host "Running Standard G1GC Baseline on JDK 25..."
$env:PANAMAMATRIX_OPTS = "-XX:+UseG1GC -Xms256m -Xmx512m -Xlog:gc*:file=$PSScriptRoot\..\reports\gc-baseline.log:time,uptime,level,tags"
& $cliBat gc-test

Write-Host "Running Generational ZGC Profile (-XX:+UseZGC) on JDK 25..."
$env:PANAMAMATRIX_OPTS = "-XX:+UseZGC -Xms256m -Xmx512m -Xlog:gc*:file=$PSScriptRoot\..\reports\gc-zgc.log:time,uptime,level,tags"
& $cliBat gc-test
