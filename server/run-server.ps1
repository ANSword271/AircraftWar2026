param(
    [int]$Port = 8888
)

$ErrorActionPreference = "Stop"
$utf8 = [System.Text.UTF8Encoding]::new($false)
[Console]::InputEncoding = $utf8
[Console]::OutputEncoding = $utf8
$OutputEncoding = $utf8
chcp 65001 > $null

$env:JAVA_TOOL_OPTIONS = "-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -Djava.net.preferIPv4Stack=true"

Push-Location $PSScriptRoot
try {
    & ".\gradlew.bat" run --args="$Port" --no-daemon
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
