# Export the committed Microsoft edition. Git embeds the full commit in the ZIP comment.
[CmdletBinding()]
param([string]$Revision = 'HEAD')
$ErrorActionPreference = 'Stop'
$root = (Get-Item -LiteralPath $PSScriptRoot).Parent.FullName
$commit = git -C $root rev-parse --verify --end-of-options "$Revision^{commit}"
if ($LASTEXITCODE -ne 0) { throw "Unknown Git commit $Revision." }
git -C $root cat-file -e "${commit}:packaging/microsoft/Pack.ps1"
if ($LASTEXITCODE -ne 0) { throw 'Choose a Microsoft edition source revision.' }
$output = Join-Path $root 'build/source'
New-Item -ItemType Directory -Force -Path $output | Out-Null
$name = "26-floors-down-microsoft-$commit"
$zip = Join-Path $output "$name.zip"
git -C $root archive --format=zip "--prefix=$name/" "--output=$zip" $commit
if ($LASTEXITCODE -ne 0) { throw "git archive failed for $commit." }
$hash = (Get-FileHash -Algorithm SHA256 -LiteralPath $zip).Hash.ToLowerInvariant()
[IO.File]::WriteAllText("$zip.sha256", "$hash  $name.zip" + [char]10, [Text.Encoding]::ASCII)
Write-Output "$zip"
Write-Output "$hash"
