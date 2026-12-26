param([Parameter(ValueFromRemainingArguments=$true)][string[]]$CliArgs)
$argLine = ($CliArgs -join ' ')
& "$PSScriptRoot\..\gradlew.bat" :cli:run --args="$argLine" --no-daemon
