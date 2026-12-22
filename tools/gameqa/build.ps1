param([Parameter(Mandatory)][string]$Libraries,[Parameter(Mandatory)][string]$JavaHome)
$ErrorActionPreference='Stop'
$target=Join-Path $PSScriptRoot '../../.chronicles/gameqa'
New-Item -ItemType Directory "$target/classes","$target/metadata/META-INF" -Force|Out-Null
$libs=Get-ChildItem $Libraries -Recurse -Filter '*.jar'|Where-Object {$_.Name -match '^(client-1\.20\.1-.*-srg|forge-1\.20\.1-47\.4\.28-(client|universal)|(fmlloader|fmlcore|javafmllanguage)-1\.20\.1-47\.4\.28|eventbus-6\.2\.33|mergetool-1\.1\.5-api|logging-1\.1\.1|commons-lang3-3\.12\.0|authlib-4\.0\.43|brigadier-1\.1\.8|guava-31\.1-jre|gson-2\.10|datafixerupper-6\.0\.8|joml-1\.10\.5|log4j-api-2\.19\.0|netty-.*-4\.1\.82\.Final|lwjgl(-glfw)?-3\.3\.1|mixin-0\.8\.5|fastutil-8\.5\.9|slf4j-api-2\.0\.1)\.jar$'}
$cp=$libs.FullName -join ';'
& "$JavaHome/bin/javac.exe" --release 17 -proc:none -encoding UTF-8 -d "$target/classes" -classpath $cp "$PSScriptRoot/ReleaseProbe.java"
if($LASTEXITCODE){throw 'Compile failed'}
@'
modLoader="javafml"
loaderVersion="[47,48)"
license="MPL-2.0"
[[mods]]
modId="astra_probe"
version="0.9.9"
displayName="Chronicles isolated QA probe"
'@ | Set-Content -Encoding utf8NoBOM "$target/metadata/META-INF/mods.toml"
& "$JavaHome/bin/jar.exe" cf "$target/stability-probe.jar" -C "$target/classes" . -C "$target/metadata" .
if($LASTEXITCODE){throw 'Package failed'}
Write-Output "$target/stability-probe.jar"
