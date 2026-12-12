param(
    [string]$Libraries = 'F:/minecraft/HMCL/.minecraft/libraries',
    [string]$Instance = 'F:/minecraft/HMCL/.minecraft/versions/油泼鱼S3',
    [string]$JavaRoot = 'D:/JAVA/jdk-21.0.6'
)
$ErrorActionPreference = 'Stop'
$build = Join-Path $PSScriptRoot 'build'
$classes = Join-Path $build 'classes'
New-Item -ItemType Directory -Path $classes -Force | Out-Null
$relative = @(
    'net/neoforged/neoforge/21.1.267/neoforge-21.1.267-client.jar',
    'net/minecraft/client/1.21.1-20240808.144430/client-1.21.1-20240808.144430-srg.jar',
    'net/neoforged/neoforge/21.1.267/neoforge-21.1.267-universal.jar',
    'net/neoforged/bus/8.0.5/bus-8.0.5.jar',
    'net/neoforged/fancymodloader/loader/4.0.45/loader-4.0.45.jar',
    'net/neoforged/mergetool/2.0.0/mergetool-2.0.0-api.jar',
    'net/fabricmc/sponge-mixin/0.16.4+mixin.0.8.7/sponge-mixin-0.16.4+mixin.0.8.7.jar',
    'com/mojang/datafixerupper/8.0.16/datafixerupper-8.0.16.jar',
    'com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar',
    'it/unimi/dsi/fastutil/8.5.12/fastutil-8.5.12.jar',
    'com/google/guava/guava/32.1.2-jre/guava-32.1.2-jre.jar',
    'org/joml/joml/1.10.5/joml-1.10.5.jar'
)
$paths = foreach ($entry in $relative) { Join-Path $Libraries $entry }
$paths += Join-Path $Instance 'mods/kubejs-neoforge-2101.7.2-build.381.jar'
foreach ($path in $paths) {
    if (-not (Test-Path -LiteralPath $path -PathType Leaf)) { throw "Missing library $path" }
}
$sources = Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'src/main/java') -Recurse -File -Filter '*.java' |
    ForEach-Object { '"' + $_.FullName.Replace('\','/') + '"' }
$argsFile = Join-Path $build 'javac.args'
@('-proc:none', '--release', '21', '-encoding', 'UTF-8', '-classpath',
    ('"' + ($paths -join ';').Replace('\','/') + '"'), '-d', ('"' + $classes.Replace('\','/') + '"')) + $sources |
    Set-Content -LiteralPath $argsFile -Encoding utf8NoBOM
& "$JavaRoot/bin/javac.exe" "@$argsFile"
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
$jar = Join-Path $build 'youpoyu-terrain-displays-1.2.0.jar'
& "$JavaRoot/bin/jar.exe" --create --file $jar -C $classes . -C (Join-Path $PSScriptRoot 'src/main/resources') .
if ($LASTEXITCODE -ne 0) { throw 'Packaging failed' }
Get-Item -LiteralPath $jar
