# Original 16x16 instrument/reference pixel art. Reproducible with Windows .NET.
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
    $name = if ($active) { 'block/stellar_chamber_active' } else { 'block/stellar_chamber_front' }
    Write-Pixels $name {
        param($x,$y)
        if ($x -lt 2 -or $x -gt 13 -or $y -lt 2 -or $y -gt 13) { return '#4b4655' }
        $r = ($x-7.5)*($x-7.5)+($y-7.5)*($y-7.5)
        if ($r -gt 13 -and $r -lt 29) { return '#bd944d' }
        if ($r -le 13) {
            if ($active -and (($x+$y) % 3 -eq 0)) { return '#f6c96a' }
            return '#171f35'
        }
        if ($y -eq 12 -and $x -gt 3 -and $x -lt 12) { return '#977d9b' }
        return '#817a8b'
    }
}
Write-Pixels 'block/stellar_chamber_top' {
    param($x,$y)
    if ($x -eq 2 -or $x -eq 13 -or $y -eq 2 -or $y -eq 13) { return '#d6ad58' }
    if (($x -ge 6 -and $x -le 9) -or ($y -ge 6 -and $y -le 9)) { return '#252c44' }
    return '#716b80'
}
Write-Pixels 'item/nuclear_matter_reference' {
    param($x,$y)
    if ($x -lt 3 -or $x -gt 12 -or $y -lt 2 -or $y -gt 13) { return 'transparent' }
    if ($x -eq 3 -or $x -eq 12 -or $y -eq 2 -or $y -eq 13) { return '#c9a35b' }
    if (($x-7)*($x-7)+($y-7)*($y-7) -lt 8) { return '#e8dbbf' }
    if ($y -eq 11 -and $x -gt 4 -and $x -lt 11) { return '#6ebbc1' }
    return '#42456a'
}
Write-Pixels 'item/nuclear_relaxation_record' {
    param($x,$y)
    if ($x -lt 3 -or $x -gt 12 -or $y -lt 2 -or $y -gt 13) { return 'transparent' }
    if ($x -eq 3 -or $x -eq 12 -or $y -eq 2 -or $y -eq 13) { return '#656978' }
    if ($y -ge 5 -and $y -le 10 -and $y % 2 -eq 1 -and $x -ge 5 -and $x -le 10) { return '#836578' }
    return '#d9ccad'
}
