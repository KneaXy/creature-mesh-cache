# Builds the mod without Gradle, using the libraries of an existing Forge 1.16.5-36.2.42 client installation.
# Needs a JDK between 9 and 25 in PATH (javac must support "--release 8").
# Also needs the Lycanites Mobs 2.3.3.3 jar for Minecraft 1.16.5, which is not included here.
param([Parameter(Mandatory)][string]$Lycanites, [string]$Libraries = "$env:USERPROFILE\curseforge\minecraft\Install\libraries")
$ErrorActionPreference = 'Stop'
$Lycanites = (Resolve-Path -LiteralPath $Lycanites).Path
Set-Location -LiteralPath $PSScriptRoot

$name = 'Creature-Mesh-Cache-1.2.0-forge-1.16.5.jar'
$asm = Get-ChildItem (Join-Path $Libraries 'org\ow2\asm\asm') -Recurse -Filter 'asm-9*.jar' | Select-Object -Last 1 -ExpandProperty FullName
if (!$asm) { throw 'ASM 9 not found in the libraries folder' }
$forge = 'net\minecraftforge\forge\1.16.5-36.2.42\forge-1.16.5-36.2.42'
$paths = @(
    "$forge-client.jar"
    "$forge-universal.jar"
    'net\minecraft\client\1.16.5-20210115.111550\client-1.16.5-20210115.111550-srg.jar'
    'net\minecraftforge\eventbus\4.0.0\eventbus-4.0.0.jar'
    'net\minecraftforge\forgespi\3.2.0\forgespi-3.2.0.jar'
    'com\google\guava\guava\21.0\guava-21.0.jar'
    'org\apache\commons\commons-lang3\3.8.1\commons-lang3-3.8.1.jar'
    'org\apache\logging\log4j\log4j-api\2.15.0\log4j-api-2.15.0.jar'
    'com\electronwill\night-config\core\3.6.3\core-3.6.3.jar'
    "$forge.jar"
) | ForEach-Object { Join-Path $Libraries $_ }
$missing = $paths | Where-Object { !(Test-Path -LiteralPath $_) }
if ($missing) { throw "Missing libraries. Install and start Forge 1.16.5-36.2.42 once, or use -Libraries:`n$($missing -join "`n")" }

Remove-Item build -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory build\classes | Out-Null
$open = @(
    'net/minecraft/client/renderer/BufferBuilder'
    'com/mojang/blaze3d/vertex/DefaultColorVertexBuilder'
    'net/minecraft/util/math/vector/Matrix4f'
    'net/minecraft/util/math/vector/Matrix3f'
)
Add-Type -AssemblyName System.IO.Compression.FileSystem
javac -d build\tools -cp $asm tools\OpenAccess.java
if ($LASTEXITCODE) { throw 'Tool compilation failed' }
foreach ($class in $open) {
    # Forge ships a patched copy of some classes. Use it when it exists.
    $source = $paths[0], $paths[2] | Where-Object {
        $zip = [IO.Compression.ZipFile]::OpenRead($_)
        try { $null -ne $zip.GetEntry("$class.class") } finally { $zip.Dispose() }
    } | Select-Object -First 1
    java -cp "build\tools;$asm" OpenAccess build\opened $source $class
    if ($LASTEXITCODE) { throw "Could not open $class" }
}
$sources = Get-ChildItem src\main\java -Recurse -Filter *.java | ForEach-Object FullName
javac --release 8 -encoding UTF-8 '-Xlint:-options' -proc:none -cp ((@('build\opened') + $paths + $Lycanites) -join ';') -d build\classes $sources
if ($LASTEXITCODE) { throw 'Compilation failed' }
jar cf "build\$name" -C build\classes . -C src\main\resources .
if ($LASTEXITCODE) { throw 'Packaging failed' }
Write-Output "Built: build\$name"
