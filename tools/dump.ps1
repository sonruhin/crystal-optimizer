# ============================================================
#  Crystal Optimizer - Dump / Class-Method toplayici
#  Netice: layihe qovlugunda crystalpvp_dump.zip
#  Teleb: JDK 21 (java, javac, javap PATH-da) + internet (ilk defe)
#  Parametr: -SkipSources  (Minecraft source-lari yaratmadan, yalniz metod imzalari)
# ============================================================
param([switch]$SkipSources)
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem

$root    = Split-Path -Parent $PSScriptRoot
$work    = Join-Path $root 'dump_work'
$out     = Join-Path $work 'out'
$zipPath = Join-Path $root 'crystalpvp_dump.zip'
$list    = Join-Path $PSScriptRoot 'dump_classes.txt'
$gradleVer = '9.2.0'
$dist    = Join-Path $env:USERPROFILE '.crystalpvp-gradle'
$gradle  = Join-Path $dist "gradle-$gradleVer\bin\gradle.bat"

function Fail($m) { Write-Host "[XETA] $m" -ForegroundColor Red; exit 1 }

# --- 0. Temizlik ve yoxlamalar ---
if (Test-Path $work)    { Remove-Item $work -Recurse -Force }
if (Test-Path $zipPath) { Remove-Item $zipPath -Force }
New-Item -ItemType Directory -Force -Path $out | Out-Null
if (-not (Get-Command java  -ErrorAction SilentlyContinue)) { Fail 'java tapilmadi. JDK 21 qurasdirin.' }
if (-not (Get-Command javap -ErrorAction SilentlyContinue)) { Fail 'javap tapilmadi (JRE yox, JDK 21 lazimdir).' }
if (-not (Test-Path $list)) { Fail "Siyahi tapilmadi: $list" }

# --- 1. Gradle ---
if (-not (Test-Path $gradle)) {
    Write-Host "[1/5] Gradle $gradleVer yuklenir..."
    New-Item -ItemType Directory -Force -Path $dist | Out-Null
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    Invoke-WebRequest "https://services.gradle.org/distributions/gradle-$gradleVer-bin.zip" -OutFile (Join-Path $dist 'gradle.zip')
    Expand-Archive -Force (Join-Path $dist 'gradle.zip') $dist
} else { Write-Host '[1/5] Gradle hazirdir.' }

# --- 2. Loom ile Minecraft (Mojang mappings) + Fabric API yuklenir, classpath yazilir ---
$init = Join-Path $work 'dump-init.gradle'
@'
allprojects {
    tasks.register('dumpPaths') {
        doLast {
            def f = new File(rootProject.projectDir, 'dump_work/paths.txt')
            f.parentFile.mkdirs()
            def cp = project.configurations.getByName('compileClasspath').files
            f.text = cp.collect { it.absolutePath }.join('\n')
        }
    }
}
'@ | Set-Content -Path $init -Encoding ASCII

Write-Host '[2/5] Minecraft + mappings + Fabric API hazirlanir (ilk defe 5-15 deqiqe, -SkipSources ile daha tez)...'
Push-Location $root
try {
    $tasks = if ($SkipSources) { @('dumpPaths') } else { @('genSources', 'dumpPaths') }
    & $gradle -I $init @tasks --no-daemon --console=plain
    if ($LASTEXITCODE -ne 0) {
        Write-Host '      Gradle ugursuz oldu. Yuxaridaki xeta mesajini mene gonderin.' -ForegroundColor Yellow
        Fail 'Gradle xetasi.'
    }
} finally { Pop-Location }

$pathsFile = Join-Path $work 'paths.txt'
if (-not (Test-Path $pathsFile)) { Fail 'paths.txt yaranmadi.' }
$jars = New-Object System.Collections.Generic.List[string]
Get-Content $pathsFile | Where-Object { $_ -and (Test-Path $_) } | ForEach-Object { $jars.Add($_) }

# ehtiyat: Loom cache-de xaric qalmis mapped minecraft jar-lari
foreach ($c in @((Join-Path $env:USERPROFILE '.gradle\caches\fabric-loom'), (Join-Path $root '.gradle\loom-cache'))) {
    if (Test-Path $c) {
        Get-ChildItem $c -Recurse -Filter 'minecraft-*.jar' -ErrorAction SilentlyContinue |
            Where-Object { $_.Name -notlike '*-sources.jar' } |
            ForEach-Object { if (-not $jars.Contains($_.FullName)) { $jars.Add($_.FullName) } }
    }
}
Write-Host ("      Tapilan jar sayi: " + $jars.Count)

# --- 3. Pattern-ler ---
function ToRegex([string]$line, [string]$ext) {
    $isPkg = $line.EndsWith('.*')
    if ($isPkg) { $line = $line.Substring(0, $line.Length - 2) }
    $p = [regex]::Escape($line.Replace('.', '/'))
    if ($isPkg) { return "^$p/[^/]+\.$ext$" }
    if ($ext -eq 'class') { return "^$p(\`$.*)?\.class$" }
    return "^$p\.java$"
}
$lines = Get-Content $list -Encoding UTF8 | ForEach-Object { $_.Trim() } | Where-Object { $_ -and -not $_.StartsWith('#') }
$reClass = $lines | ForEach-Object { New-Object System.Text.RegularExpressions.Regex (ToRegex $_ 'class') }
$reJava  = $lines | ForEach-Object { New-Object System.Text.RegularExpressions.Regex (ToRegex $_ 'java') }
function AnyMatch($res, $name) { foreach ($r in $res) { if ($r.IsMatch($name)) { return $true } } return $false }

# --- 4. Metod imzalari (javap -p -s) ---
Write-Host '[3/5] Class/method imzalari cixarilir (javap)...'
$sigDir = Join-Path $out 'signatures'
New-Item -ItemType Directory -Force -Path $sigDir | Out-Null
$index = New-Object System.Collections.Generic.List[string]
$found = New-Object System.Collections.Generic.HashSet[string]
foreach ($jar in $jars) {
    $names = New-Object System.Collections.Generic.List[string]
    try { $zip = [System.IO.Compression.ZipFile]::OpenRead($jar) } catch { continue }
    try {
        foreach ($e in $zip.Entries) {
            if ($e.FullName.EndsWith('.class') -and (AnyMatch $reClass $e.FullName)) {
                $n = $e.FullName.Substring(0, $e.FullName.Length - 6).Replace('/', '.')
                if ($found.Add($n)) { $names.Add($n); $index.Add("$n    [$([IO.Path]::GetFileName($jar))]") }
            }
        }
    } finally { $zip.Dispose() }
    if ($names.Count -eq 0) { continue }
    $outFile = Join-Path $sigDir ([IO.Path]::GetFileNameWithoutExtension($jar) + '.txt')
    for ($i = 0; $i -lt $names.Count; $i += 40) {
        $end = [Math]::Min($i + 39, $names.Count - 1)
        $batch = $names[$i..$end]
        $ErrorActionPreference = 'Continue'   # PS 5.1: native stderr + 'Stop' = yalanci xeta
        & javap -p -s -cp $jar @batch 2>&1 | Out-File -FilePath $outFile -Append -Encoding UTF8
        $ErrorActionPreference = 'Stop'
    }
}
$index | Sort-Object | Set-Content (Join-Path $out 'INDEX_classes.txt') -Encoding UTF8
Write-Host ("      Tapilan class sayi: " + $found.Count)

# --- 5. Source fayllari (yalniz lazimli class-lar) ---
Write-Host '[4/5] Source fayllari ayrilir...'
$srcJars = New-Object System.Collections.Generic.HashSet[string]
foreach ($jar in $jars) {
    $s = [IO.Path]::ChangeExtension($jar, $null).TrimEnd('.') + '-sources.jar'
    if (Test-Path $s) { [void]$srcJars.Add($s) }
}
foreach ($c in @((Join-Path $env:USERPROFILE '.gradle\caches\fabric-loom'), (Join-Path $root '.gradle\loom-cache'))) {
    if (Test-Path $c) {
        Get-ChildItem $c -Recurse -Filter '*-sources.jar' -ErrorAction SilentlyContinue |
            Where-Object { $_.Name -like 'minecraft*' } | ForEach-Object { [void]$srcJars.Add($_.FullName) }
    }
}
$srcOut = Join-Path $out 'sources'
New-Item -ItemType Directory -Force -Path $srcOut | Out-Null
$srcCount = 0
foreach ($sj in $srcJars) {
    $zip = [System.IO.Compression.ZipFile]::OpenRead($sj)
    try {
        foreach ($e in $zip.Entries) {
            if ($e.FullName.EndsWith('.java') -and (AnyMatch $reJava $e.FullName)) {
                $dest = Join-Path $srcOut $e.FullName.Replace('/', '\')
                New-Item -ItemType Directory -Force -Path (Split-Path $dest) | Out-Null
                [System.IO.Compression.ZipFileExtensions]::ExtractToFile($e, $dest, $true)
                $srcCount++
            }
        }
    } finally { $zip.Dispose() }
}
Write-Host ("      Source fayl sayi: $srcCount")

# --- 6. Melumat + layihe snapshot + zip ---
Write-Host '[5/5] Zip yigilir...'
$props = Get-Content (Join-Path $root 'gradle.properties') -Raw
$ErrorActionPreference = 'Continue'
$javaVer = (& java -version 2>&1) -join ' | '
$ErrorActionPreference = 'Stop'
@(
    "Tarix: $(Get-Date -Format s)",
    "Java: $javaVer",
    "SkipSources: $SkipSources",
    "Jar sayi: $($jars.Count); source jar sayi: $($srcJars.Count)",
    "--- gradle.properties ---", $props,
    "--- jar-lar ---", ($jars -join "`n")
) | Set-Content (Join-Path $out 'INFO.txt') -Encoding UTF8

$snap = Join-Path $out 'project_snapshot'
New-Item -ItemType Directory -Force -Path $snap | Out-Null
foreach ($item in @('src', 'build.gradle', 'gradle.properties', 'settings.gradle')) {
    $p = Join-Path $root $item
    if (Test-Path $p) { Copy-Item $p -Destination $snap -Recurse -Force }
}

[System.IO.Compression.ZipFile]::CreateFromDirectory($out, $zipPath)
Write-Host ''
Write-Host "[OK] Hazirdir: $zipPath" -ForegroundColor Green
Write-Host '     Bu zip fayli mene geri gonderin.'
