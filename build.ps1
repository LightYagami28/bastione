# Copyright (c) 2026 Alessandro Maule (Light). Tutti i diritti riservati.
# Uso: ./build.ps1 [build|test]   (default: build e test). Richiede JDK 25 (javac, jar, java).
param([string]$Modo = 'test')
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (Test-Path out) { Remove-Item -Recurse -Force out }
New-Item -ItemType Directory -Force out/classes, out/test | Out-Null
function Esegui { param([string]$Exe, [string[]]$A) & $Exe @A; if ($LASTEXITCODE -ne 0) { throw "$Exe fallito ($LASTEXITCODE)" } }
$main = (Get-ChildItem src/main/java -Recurse -Filter *.java).FullName
Esegui javac (@('--release', '25', '-Xlint:all', '-Werror', '-d', 'out/classes') + $main)
Copy-Item -Recurse -Force src/main/resources/* out/classes/
[System.IO.File]::WriteAllText("$PWD/out/manifest.txt", "Main-Class: bastione.Main`n")
Esegui jar @('--create', '--file', 'out/bastione.jar', '--manifest', 'out/manifest.txt', '-C', 'out/classes', '.')
Write-Output 'Creato out/bastione.jar'
if ($Modo -ne 'build') {
    $test = (Get-ChildItem src/test/java -Recurse -Filter *.java).FullName
    Esegui javac (@('--release', '25', '-Xlint:all', '-Werror', '-cp', 'out/classes', '-d', 'out/test') + $test)
    Esegui java @('-cp', ('out/classes' + [IO.Path]::PathSeparator + 'out/test'), 'bastione.Prove')
}
