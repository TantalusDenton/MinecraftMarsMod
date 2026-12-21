# Original pixel art for the quantum bench and reference fixtures. Windows / .NET.
Add-Type -AssemblyName System.Drawing
$assetRoot = Join-Path $PSScriptRoot '../src/main/resources/assets/marsmodterra/textures'
New-Item -ItemType Directory -Force -Path (Join-Path $assetRoot 'block'),(Join-Path $assetRoot 'item') | Out-Null
function Write-Pixels($name, $pixel) {
    $bitmap = New-Object System.Drawing.Bitmap 16,16
    for ($y=0; $y -lt 16; $y++) {
        for ($x=0; $x -lt 16; $x++) {
            $hex = & $pixel $x $y
            $color = if ($hex -eq 'transparent') { [System.Drawing.Color]::Transparent } else { [System.Drawing.ColorTranslator]::FromHtml($hex) }
            $bitmap.SetPixel($x,$y,$color)
        }
    }
    try { $bitmap.Save((Join-Path $assetRoot "$name.png"), [System.Drawing.Imaging.ImageFormat]::Png) }
    finally { $bitmap.Dispose() }
}
foreach ($active in @($false,$true)) {
    $name = if ($active) { 'block/quantum_bench_active' } else { 'block/quantum_bench_front' }
    Write-Pixels $name {
        param($x,$y)
        if ($x -eq 0 -or $x -eq 15 -or $y -eq 0 -or $y -eq 15) { return '#516579' }
        if ($y -ge 3 -and $y -le 9 -and $x -ge 2 -and $x -le 13) {
            if ($active -and (($x + $y) % 4 -eq 0)) { return '#5fffe1' }
            return '#132b45'
        }
        if ($y -eq 12 -and $x % 3 -eq 0) { return '#db923d' }
        return '#a8bec9'
    }
}
Write-Pixels 'block/quantum_bench_top' {
    param($x,$y)
    $r = ($x-7.5)*($x-7.5)+($y-7.5)*($y-7.5)
    if ($r -gt 28 -and $r -lt 45) { return '#62d9e9' }
    if ($r -le 28) { return '#1d3450' }
    if ($x % 5 -eq 0 -or $y % 5 -eq 0) { return '#687b8c' }
    return '#a8bec9'
}
foreach ($sample in @('rubidium_87_reference','lead_loop_reference','niobium_loop_reference')) {
    Write-Pixels "item/$sample" {
        param($x,$y)
        if ($sample -eq 'rubidium_87_reference') {
            if ($x -ge 5 -and $x -le 10 -and ($y -eq 2 -or $y -eq 13)) { return '#b7c6d3' }
            if ($x -ge 4 -and $x -le 11 -and $y -ge 3 -and $y -le 12) {
                if (($x + 2*$y) % 7 -eq 0) { return '#db9fff' }
                return '#313d6e'
            }
        } else {
            $r = ($x-7.5)*($x-7.5)+($y-7.5)*($y-7.5)
            if ($r -ge 14 -and $r -le 40) {
                if ($sample -eq 'lead_loop_reference') { return '#8c91ab' }
                return '#5ed5bd'
            }
            if ($y -eq 12 -and $x -ge 5 -and $x -le 10) { return '#e7be65' }
        }
        return 'transparent'
    }
}
