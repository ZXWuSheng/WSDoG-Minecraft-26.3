param([string]$SourceDirectory, [switch]$InstallInQa)
$ErrorActionPreference = 'Stop'
$taskRoot = Split-Path $PSScriptRoot -Parent
if (-not $SourceDirectory) { $SourceDirectory = Join-Path $taskRoot 'art/audio/calamity-original' }
$taskPack = Join-Path $taskRoot 'build/optional-packs/WSDoG-Calamity-Audio-26.3'
$taskSoundRoot = Join-Path $taskPack 'assets/wsdog/sounds/calamity'
New-Item -ItemType Directory -Force -Path $taskSoundRoot | Out-Null
$taskMapping = [ordered]@{
 spawn=@('DevourerSpawn');charge=@('DevourerAttack');rift_build=@('DevourerRiftBuilding');rift_open=@('DevourerRiftOpen')
 fireball=@('DoGFireball');laser_warn=@('DoGLaserWallSpawn')
 laser_fire=@('DoGLaserWallLightAttack');laser_big=@('DoGLaserWallBigAttack','DoGLaserWallBigAttack2')
 rift_crack=@('DevourerRiftBuilding');rift_break=@('DevourerRiftOpen')
 death=@('DevourerDeath');death_impact=@('DevourerDeathImpact')
 segment_break=@('DevourerSegmentBreak1','DevourerSegmentBreak2','DevourerSegmentBreak3','DevourerSegmentBreak4')
 'music.phase_1'=@('DevourerofGodsPhase1');'music.phase_2'=@('DevourerofGodsPhase2')
 armor_hit=@('LightMetal')
}
$taskSounds = [ordered]@{}
$taskManifest = @()
foreach ($taskEvent in $taskMapping.Keys) {
 $taskEntries = @()
 foreach ($taskName in $taskMapping[$taskEvent]) {
  $taskSource = Join-Path $SourceDirectory ($taskName + '.ogg')
  $taskBytes = [IO.File]::ReadAllBytes($taskSource)
  if ($taskBytes.Length -lt 64 -or [Text.Encoding]::ASCII.GetString($taskBytes,0,4) -ne 'OggS') { throw "Invalid Ogg: $taskSource" }
  $taskAsset = $taskName.ToLowerInvariant()
  Copy-Item -LiteralPath $taskSource -Destination (Join-Path $taskSoundRoot ($taskAsset + '.ogg')) -Force
  $taskEntries += @{name="wsdog:calamity/$taskAsset";stream=($taskEvent -like 'music.*');attenuation_distance=64}
  $taskManifest += @{file=($taskName+'.ogg');sha256=(Get-FileHash -LiteralPath $taskSource -Algorithm SHA256).Hash}
 }
 $taskSounds[$taskEvent] = @{replace=$true;sounds=$taskEntries}
 if ($taskEvent -notlike 'music.*') { $taskSounds[$taskEvent].subtitle = "subtitles.wsdog.$taskEvent" }
}
$taskSounds | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath (Join-Path $taskPack 'assets/wsdog/sounds.json') -Encoding utf8
@{pack=@{description='Calamity original Devourer audio / Music: DM DOKURO';min_format=@(97,1);max_format=@(97,1)}} | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath (Join-Path $taskPack 'pack.mcmeta') -Encoding utf8
Copy-Item -LiteralPath (Join-Path $SourceDirectory 'LICENSE.md') -Destination (Join-Path $taskPack 'CALAMITY_LICENSE.md') -Force
Copy-Item -LiteralPath (Join-Path $SourceDirectory 'MUSIC_LICENSE.md') -Destination (Join-Path $taskPack 'CALAMITY_MUSIC_LICENSE.md') -Force
@{source='https://github.com/CalamityTeam/CalamityModPublic';commit='1a8cebd27ec5615316b78f71973446b5528d2b78';musicSource='https://github.com/CalamityTeam/CalamityModMusicPublic';musicCommit='cb64906735ad6ac58d55bd7fed2fc729925619dd';composer='DM DOKURO';rights='The original rights holders retain ownership. WSDoG has separate permission to include the recordings in its mod JAR. This standalone pack is for local use.';files=$taskManifest} | ConvertTo-Json -Depth 6 | Set-Content -LiteralPath (Join-Path $taskPack 'SOURCE_MANIFEST.json') -Encoding utf8
$taskZip = $taskPack + '.zip'
Compress-Archive -Path (Join-Path $taskPack '*') -DestinationPath $taskZip -Force
if ($InstallInQa) {
 $taskQaPacks = Join-Path $taskRoot 'runs/qa/resourcepacks'
 New-Item -ItemType Directory -Force -Path $taskQaPacks | Out-Null
 Copy-Item -LiteralPath $taskZip -Destination $taskQaPacks -Force
 $taskOptions = Join-Path $taskRoot 'runs/qa/options.txt'
 $taskLines = Get-Content -LiteralPath $taskOptions
 $taskLines = $taskLines | ForEach-Object {
  if ($_ -match '^resourcePacks:') {
   $taskExisting = @($_.Substring(14) | ConvertFrom-Json | Where-Object { $_ -notmatch 'Devourer-Calamity-(SFX|Audio)-26.3.zip' })
   # Required mod packs otherwise get appended after user packs on a fresh development profile.
   $taskAll = @(@('vanilla','mod_resources','mod/wsdog','mod/devourer_tests','mod/neoforge') + $taskExisting + 'file/WSDoG-Calamity-Audio-26.3.zip' | Select-Object -Unique)
   'resourcePacks:' + (ConvertTo-Json -InputObject $taskAll -Compress)
  } else { $_ }
 }
 $taskLines | Set-Content -LiteralPath $taskOptions -Encoding utf8
}
Write-Output $taskZip
