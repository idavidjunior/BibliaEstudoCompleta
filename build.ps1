# Wrapper fino — pipeline canônico: scripts/build_android_pure.ps1.
# Particularidades preservadas: R.java em gen/, assets/, saída em bin/,
# release.keystore automático quando presente e verificação da assinatura.
param(
    [string]$OutputName = "BibliaEstudoCompleta",
    [switch]$Release,
    [switch]$DryRun
)

$root = $PSScriptRoot
while ($root -and -not (Test-Path (Join-Path $root "scripts\build_android_pure.ps1"))) {
    $root = Split-Path $root -Parent
}
if (-not $root) { throw "scripts/build_android_pure.ps1 não encontrado acima de $PSScriptRoot" }

& (Join-Path $root "scripts\build_android_pure.ps1") `
    -ProjectDir $PSScriptRoot `
    -OutputName $OutputName `
    -Release:$Release `
    -ReleaseIfKeystore `
    -NoSuffix `
    -BuildDir "bin" `
    -OutputDir "bin" `
    -GeneratedSourcesDir "gen" `
    -AssetsDir "assets" `
    -Verify `
    -DryRun:$DryRun
