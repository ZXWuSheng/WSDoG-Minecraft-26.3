param([switch]$Automated)
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$server=Join-Path $root '.tools/production-server'
$java=Join-Path $root '.tools/jdk25/jdk-25.0.4.1+1/bin/java.exe'
$taskVersion=((Get-Content -LiteralPath (Join-Path $root 'gradle.properties') | Select-String '^mod_version=') -split '=',2)[1].Trim()
$jar=Join-Path $root "build/libs/WSDoG-$taskVersion.jar"
if(!(Test-Path -LiteralPath $jar)){throw 'Build the mod first with scripts/gradle.ps1 build'}
if(!(Test-Path -LiteralPath (Join-Path $server 'libraries/net/neoforged/neoforge/26.3.0.92/win_args.txt'))){throw 'The local NeoForge test-server installation is missing'}
New-Item -ItemType Directory -Force (Join-Path $server 'previous-mods') | Out-Null
Get-ChildItem -LiteralPath (Join-Path $server 'mods') -File -Filter 'WSDoG-*.jar' | Where-Object Name -NotIn @("WSDoG-$taskVersion.jar","WSDoG-QA-ONLY-$taskVersion.jar") | ForEach-Object {
    Move-Item -LiteralPath $_.FullName -Destination (Join-Path $server ('previous-mods/'+$_.Name)) -Force
}
Copy-Item -LiteralPath $jar -Destination (Join-Path $server 'mods') -Force
$harness=Join-Path $server "mods/WSDoG-QA-ONLY-$taskVersion.jar"
if($Automated){
    Copy-Item -LiteralPath (Join-Path $root "build/libs/WSDoG-QA-ONLY-$taskVersion.jar") -Destination $harness -Force
}elseif(Test-Path -LiteralPath $harness){
    New-Item -ItemType Directory -Force (Join-Path $server 'previous-mods') | Out-Null
    Move-Item -LiteralPath $harness -Destination (Join-Path $server "previous-mods/WSDoG-QA-ONLY-$taskVersion.jar") -Force
}
Push-Location -LiteralPath $server
try {
    Write-Host 'Local test server: 127.0.0.1:25576. Type stop for a clean shutdown.'
    $qa='-Ddevourer.qaDedicated='+$Automated.IsPresent.ToString().ToLowerInvariant()
    & $java '-Xmx3G' $qa '@libraries/net/neoforged/neoforge/26.3.0.92/win_args.txt' nogui
    exit $LASTEXITCODE
} finally { Pop-Location }
