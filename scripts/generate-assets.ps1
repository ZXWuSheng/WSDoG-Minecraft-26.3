$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$assets = Join-Path $root 'src/main/resources/assets/wsdog'
$data = Join-Path $root 'src/main/resources/data/wsdog'
function Write-Json($path, $value) {
    [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($path)) | Out-Null
    [IO.File]::WriteAllText($path, ($value | ConvertTo-Json -Depth 100), [Text.UTF8Encoding]::new($false))
}
$translations = @'
{
"entity.wsdog.cosmic_hazard":["宇宙能量","Cosmic Energy"],
"item.wsdog.jaw_left_model":["左颚（渲染用）","Left Jaw (Renderer)"],
"item.wsdog.jaw_right_model":["右颚（渲染用）","Right Jaw (Renderer)"],
"message.wsdog.open_sky":["请走出洞穴，在露天宽阔地带召唤。","Find an open arena beneath the sky."],
"hud.wsdog.phase":["阶段 %s","Phase %s"],
"phase.wsdog.arriving":["裂隙降临","Arrival"],
"phase.wsdog.orbit":["蓝色 · 巡航","Blue · Circling"],
"phase.wsdog.windup":["紫色 · 冲锋蓄力","Purple · Charge windup"],
"phase.wsdog.charge":["紫色 · 冲锋","Purple · Charging"],
"phase.wsdog.recover":["恢复 · 头尾输出窗口","Recovery · Strike head or tail"],
"phase.wsdog.transition":["宇宙崩塌 · 转阶段","Universal collapse · Transition"],
"phase.wsdog.portal":["裂隙预警 · 远离出口","Rift warning · Avoid the exit"],
"phase.wsdog.lasers":["激光墙 · 寻找缺口","Laser wall · Find the gap"],
"command.wsdog.summoned":["已召唤神明吞噬者。","Summoned the Devourer of Gods."],
"command.wsdog.cleared":["已清除 %s 个 Boss、部位或特效实体。","Removed %s boss, segment or effect entities."],
"command.wsdog.hitboxes":["使用 F3+B 显示客户端碰撞盒。激光亮芯为危险区域；预警细线无伤害。","Press F3+B for hitboxes. Laser cores deal damage; thin warning lines do not."],
"tooltip.wsdog.cosmic_worm":["击败末影龙掉落 · 右键召唤 · 可重复使用","Ender Dragon drop · Use to summon · Reusable"],
"tooltip.wsdog.arena":["推荐下界合金装备、弓与开阔场地。离开战场后 Boss 会撤离。","Bring netherite gear and a bow to an open arena. Leaving the arena causes retreat."],
"effect.wsdog.godslayer_burn":["弑神灼烧","Godslayer Burn"],
"advancement.wsdog.summon.title":["不该打开的裂隙","A Rift Best Left Closed"],
"advancement.wsdog.summon.description":["使用宇宙之虫召唤神明吞噬者","Summon the Devourer with a Cosmic Worm"],
"advancement.wsdog.defeat.title":["吞噬者的终点","The Devourer's End"],
"advancement.wsdog.defeat.description":["参与战斗并击败神明吞噬者","Contribute to defeating the Devourer of Gods"],
"advancement.wsdog.team_defeat.title":["群星同行","Among the Stars"],
"advancement.wsdog.team_defeat.description":["至少两名玩家造成伤害后共同击败神明吞噬者","Defeat the Devourer with at least two contributing players"]
}
'@ | ConvertFrom-Json -AsHashtable
$languages = @('zh_cn','en_us')
for($i=0;$i -lt 2;$i++) {
    $path = Join-Path $assets ('lang/'+$languages[$i]+'.json')
    $lang = Get-Content -LiteralPath $path -Raw | ConvertFrom-Json -AsHashtable
    foreach($key in $translations.Keys) { $lang[$key] = $translations[$key][$i] }
    Write-Json $path $lang
}
foreach($entry in @(@('summon','minecraft:end/kill_dragon','cosmic_worm'),@('defeat','wsdog:summon','devourer_trophy'),@('team_defeat','wsdog:defeat','devourer_trophy'))) {
    $name=$entry[0]
    $adv=@{parent=$entry[1];criteria=@{completed=@{trigger='minecraft:impossible'}};requirements=@(,@('completed'));
        display=@{icon=@{id=('wsdog:'+$entry[2])};title=@{translate="advancement.wsdog.$name.title"};
        description=@{translate="advancement.wsdog.$name.description"};frame=$(if($name -eq 'summon'){'task'}else{'challenge'});show_toast=$true;announce_to_chat=$true;hidden=($name -eq 'summon')}}
    Write-Json (Join-Path $data ('advancement/'+$name+'.json')) $adv
}

# Original pixel geometry. Keep this source editable; no third-party icon copied.
Add-Type -AssemblyName System.Drawing
function Rect($g,$hex,$x,$y,$w,$h) {
    $brush=[Drawing.SolidBrush]::new([Drawing.ColorTranslator]::FromHtml($hex))
    $g.FillRectangle($brush,[int]$x,[int]$y,[int]$w,[int]$h);$brush.Dispose()
}
foreach($name in @('godslayer_burn')) {
    $bmp=[Drawing.Bitmap]::new(32,32);$g=[Drawing.Graphics]::FromImage($bmp);$g.Clear([Drawing.Color]::Transparent)
    if($name -eq 'cosmic_worm') {
        for($j=0;$j -lt 11;$j++) {
            $a=.4+$j*.43;$x=[int](15+[Math]::Cos($a)*10);$y=[int](15+[Math]::Sin($a)*10)
            Rect $g '#15172e' ($x-4) ($y-4) 8 8;Rect $g '#78648e' ($x-3) ($y-3) 6 6
            Rect $g '#353553' ($x-2) ($y-2) 4 4;Rect $g '#81e9ed' ($x-1) ($y-1) 2 2
        }
        Rect $g '#c9b2df' 22 11 8 3;Rect $g '#c9b2df' 22 21 8 3;Rect $g '#2d2949' 20 14 10 7
        Rect $g '#f786e9' 24 15 3 2;Rect $g '#73fbf4' 21 16 2 3
    } elseif($name -eq 'cosmilite_bar') {
        Rect $g '#17182d' 4 11 24 13;Rect $g '#b4a1cf' 7 8 18 4;Rect $g '#76749f' 5 12 22 4
        Rect $g '#3a3659' 5 16 22 7;Rect $g '#a56add' 7 17 18 2;Rect $g '#72ede8' 8 12 16 2
        Rect $g '#e1d6f4' 8 9 15 1;Rect $g '#9a77bc' 6 20 20 2
    } elseif($name -eq 'cosmilite_blade') {
        for($j=0;$j -lt 20;$j++) {Rect $g '#252139' (7+$j) (25-$j) 5 5;Rect $g '#a18abf' (8+$j) (24-$j) 3 3;Rect $g '#76eae7' (9+$j) (24-$j) 1 2}
        Rect $g '#cc87e6' 6 19 3 3;Rect $g '#cc87e6' 13 25 3 3;Rect $g '#77729c' 4 25 5 5
    } else {
        for($j=0;$j -lt 6;$j++){Rect $g '#6a2b96' (7+$j) (10+$j*2) (18-$j*2) 4}
        Rect $g '#bd5fe7' 11 7 5 17;Rect $g '#bd5fe7' 18 12 4 13;Rect $g '#e8a6ff' 14 15 5 12;Rect $g '#8bfff1' 15 21 3 5
    }
    $folder=if($name -eq 'godslayer_burn'){'textures/mob_effect'}else{'textures/item'}
    [IO.Directory]::CreateDirectory((Join-Path $assets $folder)) | Out-Null
    $bmp.Save((Join-Path $assets ($folder+'/'+$name+'.png')),[Drawing.Imaging.ImageFormat]::Png);$g.Dispose();$bmp.Dispose()
    if($name -ne 'godslayer_burn') {
        Write-Json (Join-Path $assets ('models/item/'+$name+'.json')) @{parent=$(if($name -eq 'cosmilite_blade'){'minecraft:item/handheld'}else{'minecraft:item/generated'});textures=@{layer0=('wsdog:item/'+$name)}}
        Write-Json (Join-Path $assets ('items/'+$name+'.json')) @{model=@{type='minecraft:model';model=('wsdog:item/'+$name)}}
    }
}

# Summon icon and trophy model are maintained in their independent Blockbench projects.
# Do not overwrite the user-authored trophy display transforms.
