<#
.SYNOPSIS
    Resize and encode launcher mipmaps and ic_app_logo to WebP (quality 85).
.DESCRIPTION
    Run from repository root:
      powershell -ExecutionPolicy Bypass -File .\scripts\optimize-assets.ps1
#>
[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'

$repoRoot = Split-Path -Parent $PSScriptRoot
$resRoot = Join-Path $repoRoot 'app\src\main\res'

$encoder = $null
if (Get-Command 'magick' -ErrorAction SilentlyContinue) {
    $encoder = 'magick'
} elseif (Get-Command 'cwebp' -ErrorAction SilentlyContinue) {
    $encoder = 'cwebp'
} elseif (Get-Command 'ffmpeg' -ErrorAction SilentlyContinue) {
    $encoder = 'ffmpeg'
} else {
    Write-Error @"
Tidak ditemukan encoder WebP (magick, cwebp, atau ffmpeg).
Silakan install salah satu terlebih dahulu, misalnya:
  winget install Gyan.FFmpeg
  # atau
  winget install ImageMagick.ImageMagick
  # atau
  winget install Google.WebP
"@
    exit 1
}

Write-Host "Menggunakan encoder: $encoder" -ForegroundColor Cyan

$targets = @(
    @{ RelPath = 'mipmap-mdpi\ic_launcher.png'; Size = 48 },
    @{ RelPath = 'mipmap-mdpi\ic_launcher_round.png'; Size = 48 },
    @{ RelPath = 'mipmap-hdpi\ic_launcher.png'; Size = 72 },
    @{ RelPath = 'mipmap-hdpi\ic_launcher_round.png'; Size = 72 },
    @{ RelPath = 'mipmap-xhdpi\ic_launcher.png'; Size = 96 },
    @{ RelPath = 'mipmap-xhdpi\ic_launcher_round.png'; Size = 96 },
    @{ RelPath = 'mipmap-xxhdpi\ic_launcher.png'; Size = 144 },
    @{ RelPath = 'mipmap-xxhdpi\ic_launcher_round.png'; Size = 144 },
    @{ RelPath = 'mipmap-xxxhdpi\ic_launcher.png'; Size = 192 },
    @{ RelPath = 'mipmap-xxxhdpi\ic_launcher_round.png'; Size = 192 },
    @{ RelPath = 'drawable\ic_app_logo.png'; Size = 192 }
)

$results = @()
[double]$totalBeforeKB = 0
[double]$totalAfterKB = 0

foreach ($target in $targets) {
    $srcPath = Join-Path $resRoot $target.RelPath
    if (-not (Test-Path -LiteralPath $srcPath)) {
        Write-Warning "Lewati (tidak ditemukan): $($target.RelPath)"
        continue
    }

    $dstPath = [System.IO.Path]::ChangeExtension($srcPath, '.webp')
    $size = [int]$target.Size
    $beforeKB = [math]::Round((Get-Item -LiteralPath $srcPath).Length / 1KB, 2)

    switch ($encoder) {
        'magick' {
            & magick $srcPath -resize "${size}x${size}" -quality 85 $dstPath
        }
        'cwebp' {
            & cwebp -q 85 -resize $size $size $srcPath -o $dstPath
        }
        'ffmpeg' {
            & ffmpeg -y -loglevel error -i $srcPath -vf "scale=${size}:${size}:flags=lanczos" -c:v libwebp -quality 85 $dstPath
        }
    }

    if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $dstPath) -or (Get-Item -LiteralPath $dstPath).Length -le 0) {
        throw "Gagal mengonversi $($target.RelPath) ke WebP."
    }

    $afterKB = [math]::Round((Get-Item -LiteralPath $dstPath).Length / 1KB, 2)
    Remove-Item -LiteralPath $srcPath -Force

    $totalBeforeKB += $beforeKB
    $totalAfterKB += $afterKB

    $results += [PSCustomObject]@{
        File       = $target.RelPath.Replace('.png', '.webp')
        Dimensi    = "${size}x${size}"
        SebelumKB  = $beforeKB
        SesudahKB  = $afterKB
        HematPct   = [math]::Round((($beforeKB - $afterKB) / $beforeKB) * 100, 1)
    }
}

Write-Host "`n=== HASIL OPTIMASI ASET ===" -ForegroundColor Green
$results | Format-Table -AutoSize

$savedKB = [math]::Round($totalBeforeKB - $totalAfterKB, 2)
$savedMB = [math]::Round($savedKB / 1024, 2)
$savedPct = if ($totalBeforeKB -gt 0) { [math]::Round(($savedKB / $totalBeforeKB) * 100, 1) } else { 0 }

Write-Host ("Total Sebelum : {0} KB ({1} MB)" -f [math]::Round($totalBeforeKB, 2), [math]::Round($totalBeforeKB / 1024, 2))
Write-Host ("Total Sesudah : {0} KB ({1} MB)" -f [math]::Round($totalAfterKB, 2), [math]::Round($totalAfterKB / 1024, 2))
Write-Host ("Penghematan   : {0} KB ({1} MB / {2}%)" -f $savedKB, $savedMB, $savedPct) -ForegroundColor Yellow
