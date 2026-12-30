param(
    [ValidateSet('all','core','power','error','diagnostics','types','none')]
    [string]$Case='all',
    [ValidateRange(1,3600)][int]$TimeoutSeconds=240
)
$ErrorActionPreference='Stop'
Push-Location $PSScriptRoot
$oldId=$env:ZENPLUS_PROBE_ID
$oldJava=$env:JAVA_HOME
$tests=Import-PowerShellDataFile "$PSScriptRoot/src/test/smoke.psd1"

function Invoke-ZenPlusSmoke([string]$Group, [string[]]$Names) {
    $id=[guid]::NewGuid().ToString('N')
    $out="build/smoke/$id"
    $fixtures=@()
    $outputs=@()
    $diagnostics=@()
    try {
        New-Item -ItemType Directory -Force -Path $out,'run/scripts' | Out-Null
        foreach ($name in $Names) {
            $test=$tests[$name]
            $file="zenplus_${id}_$name.zs"
            $path="run/scripts/$file"
            Copy-Item -LiteralPath "src/test/fixtures/$name.zs" -Destination $path
            $fixtures+=$path
            if ($test.output) { $outputs+=$test.output }
            if ($test.error) { $diagnostics+=($file+$test.error) }
        }
        $env:ZENPLUS_PROBE_ID=$id
        $start=Get-Date
        $proc=Start-Process -FilePath '.\gradlew.bat' -ArgumentList 'runClient','-PzenplusSmoke','--console=plain','--no-daemon' -PassThru -WindowStyle Hidden -RedirectStandardOutput "$out/client.log" -RedirectStandardError "$out/stderr.log"
        $timeout=!$proc.WaitForExit($TimeoutSeconds*1000)
        if ($timeout) {
            taskkill.exe /PID $proc.Id /T /F | Out-Null
            $proc.WaitForExit(5000) | Out-Null
        }
        foreach ($file in 'run/crafttweaker.log','run/logs/latest.log') {
            if ((Test-Path $file) -and (Get-Item $file).LastWriteTime -ge $start) { Copy-Item $file $out }
        }
        $lines=@()
        if (Test-Path "$out/crafttweaker.log") { $lines=@(Get-Content "$out/crafttweaker.log" -Encoding UTF8) }
        $menu=[bool](Select-String -Path "$out/client.log" -SimpleMatch "ZENPLUS_MENU $id" -Quiet)
        $actual=@($lines -match '\[(ERROR|FATAL|SEVERE)\]|Exception:|VerifyError')
        $errors=@()
        if (!$menu -or $timeout -or $proc.ExitCode -ne 0) { $errors+='Client failed before clean exit' }
        if (!$lines.Count) { $errors+='Missing CraftTweaker log' }
        foreach ($expected in $outputs) {
            if (!($lines -match ('\[INFO\] '+[regex]::Escape($expected)+'$'))) { $errors+="Missing $expected" }
        }
        foreach ($expected in $diagnostics) {
            if (!($actual -match ('\[ERROR\].*'+[regex]::Escape($expected)))) { $errors+="Missing $expected" }
        }
        if ($actual.Count -ne $diagnostics.Count) { $errors+="Unexpected diagnostic count $($actual.Count)" }
        Set-Content "$out/errors.txt" -Value ($errors+$actual) -Encoding UTF8
        $report=[ordered]@{case=$Group;pass=($errors.Count -eq 0);menu=$menu;timeout=$timeout;gradle=$proc.ExitCode;errors=$errors;diagnostics=$actual;folder=$out}
        $report | ConvertTo-Json | Set-Content "$out/report.json" -Encoding UTF8
        Write-Host "$Group pass=$($report.pass) menu=$menu gradle=$($proc.ExitCode) $out"
        if (!$report.pass) { throw "$($errors -join ', ') (see $out)" }
    } finally {
        foreach ($path in $fixtures) { Remove-Item -LiteralPath $path -ErrorAction SilentlyContinue }
    }
}

try {
    if (!(Test-Path "$env:JAVA_HOME/bin/java.exe")) {
        $jdk=[Environment]::GetEnvironmentVariable('JAVA_HOME','User')
        if ($jdk) { $env:JAVA_HOME=$jdk }
    }
    if ($Case -eq 'none') { Invoke-ZenPlusSmoke 'none' @() }
    else {
        foreach ($group in 'positive','parse','types') {
            $names=@($tests.Keys | Where-Object {
                $tests[$_].group -eq $group -and ($Case -eq 'all' -or $tests[$_].case -eq $Case)
            } | Sort-Object)
            if ($names.Count) { Invoke-ZenPlusSmoke $group $names }
        }
    }
} finally {
    $env:ZENPLUS_PROBE_ID=$oldId
    $env:JAVA_HOME=$oldJava
    Pop-Location
}
