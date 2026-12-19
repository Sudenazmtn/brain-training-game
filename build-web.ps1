# Web sürümünü günceller: oyunu Java 17 hedefiyle derler ve docs/brain-training-game.jar dosyasını yeniden oluşturur.
# Kullanım (IntelliJ Terminal ya da PowerShell, proje klasöründe):
#   powershell -ExecutionPolicy Bypass -File build-web.ps1

$ErrorActionPreference = "Stop"

# JDK'nın bin klasörünü bul: önce JAVA_HOME, sonra IntelliJ'nin indirdiği JDK'lar, en son PATH.
function Find-JdkBin {
    if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\javac.exe")) {
        return "$env:JAVA_HOME\bin"
    }
    $jdks = Get-ChildItem "$env:USERPROFILE\.jdks" -Directory -ErrorAction SilentlyContinue |
            Where-Object { Test-Path "$($_.FullName)\bin\javac.exe" } |
            Sort-Object Name -Descending
    if ($jdks) {
        return "$($jdks[0].FullName)\bin"
    }
    $javac = Get-Command javac -ErrorAction SilentlyContinue
    if ($javac) {
        return Split-Path $javac.Source
    }
    throw "JDK bulunamadı. JAVA_HOME ayarla ya da IntelliJ ile bir JDK indir."
}

$bin = Find-JdkBin
Write-Host "JDK: $bin"

$classes = "build\classes"
if (Test-Path $classes) { Remove-Item $classes -Recurse -Force }
New-Item -ItemType Directory -Force -Path $classes | Out-Null
New-Item -ItemType Directory -Force -Path "docs" | Out-Null

$sources = Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName }

# CheerpJ tarayıcıda Java 17 çalıştırıyor; daha yeni bir JDK ile derlesek de hedef 17 olmalı.
& "$bin\javac.exe" --release 17 -encoding UTF-8 -d $classes $sources
if ($LASTEXITCODE -ne 0) { throw "Derleme başarısız." }

# Yazı tipleri gibi .java olmayan dosyaları da (src/braintraining/ui/fonts) JAR'a kopyala.
$srcRoot = (Resolve-Path src).Path
Get-ChildItem -Recurse -File src | Where-Object { $_.Extension -ne ".java" } | ForEach-Object {
    $target = Join-Path $classes $_.FullName.Substring($srcRoot.Length + 1)
    New-Item -ItemType Directory -Force -Path (Split-Path $target) | Out-Null
    Copy-Item $_.FullName $target
}

& "$bin\jar.exe" --create --file docs\brain-training-game.jar --main-class braintraining.Main -C $classes .
if ($LASTEXITCODE -ne 0) { throw "JAR oluşturulamadı." }

Write-Host "Hazır: docs\brain-training-game.jar"
