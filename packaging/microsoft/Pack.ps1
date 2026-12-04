# Run in PowerShell with the October 2026 GDK command environment.
[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$IdentityFile,
    [switch]$Submission,
    [string]$KeyFile
)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

$root = (Get-Item -LiteralPath $PSScriptRoot).Parent.Parent.FullName
# The app image that `.\gradlew.bat :desktop:jpackageImage` builds on Windows.
$image = Join-Path $root 'desktop/build/jpackage/26 Floors Down'
foreach ($entry in '26 Floors Down.exe', 'runtime/bin/server/jvm.dll') {
    if (!(Test-Path -LiteralPath (Join-Path $image $entry) -PathType Leaf)) {
        throw "Missing $entry. Run .\gradlew.bat :desktop:jpackageImage first."
    }
}
$gameJars = @(Get-ChildItem -LiteralPath (Join-Path $image 'app') -Filter 'desktop-*.jar' -File)
if ($gameJars.Count -ne 1) {
    throw "Expected one desktop-*.jar in the app image. Rebuild with .\gradlew.bat :desktop:jpackageImage."
}

# The package version comes from the built jar, so every submission carries the version Gradle built.
# The Store requires each update to increase it: raise appVersionName in build.gradle before rebuilding.
Add-Type -AssemblyName System.IO.Compression.FileSystem
$jar = [System.IO.Compression.ZipFile]::OpenRead($gameJars[0].FullName)
try {
    $reader = New-Object System.IO.StreamReader($jar.GetEntry('META-INF/MANIFEST.MF').Open())
    try { $manifest = $reader.ReadToEnd() } finally { $reader.Dispose() }
} finally { $jar.Dispose() }
if ($manifest -notmatch '(?m)^Specification-Version:\s*(\d+)\.(\d+)\.(\d+)\s*$') {
    throw 'The game jar has no three-part release Specification-Version. Rebuild :desktop:jpackageImage.'
}
foreach ($part in $Matches[1..3]) {
    if ([int]$part -gt 65535) { throw "Version part $part exceeds 65535." }
}
# The fourth part is reserved by the Store and stays 0.
$version = '{0}.{1}.{2}.0' -f $Matches[1], $Matches[2], $Matches[3]
$identity = Get-Content -LiteralPath $IdentityFile -Raw -Encoding UTF8 | ConvertFrom-Json
foreach ($field in 'Name', 'Publisher', 'PublisherDisplayName', 'DisplayName', 'StoreId') {
    $value = $identity.$field
    if ($value -isnot [string] -or [string]::IsNullOrWhiteSpace($value)) {
        throw "Enter $field from the Partner Center product identity."
    }
}
# A PC-only product can omit both Xbox service IDs. The GDK requires them as a pair.
$msa = [string]$identity.MSAAppId
$title = [string]$identity.TitleId
if ([string]::IsNullOrWhiteSpace($msa) -ne [string]::IsNullOrWhiteSpace($title)) {
    throw 'Enter both MSAAppId and TitleId, or leave both empty.'
}

$encryption = @()
$kind = 'sideload'
if ($KeyFile) {
    if (!$Submission) { throw 'Use -KeyFile with -Submission.' }
    $encryption = @('/lk', (Get-Item -LiteralPath $KeyFile).FullName)
} elseif ($Submission) {
    $encryption = @('/l')
}
if ($Submission) { $kind = 'submission' }

# The GDK command prompt puts MakePkg on PATH. The GDK installer also records its folder in GameDK.
$makepkg = $null
$onPath = Get-Command makepkg.exe -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
if ($onPath) { $makepkg = $onPath.Source }
if (!$makepkg -and $env:GameDK) { $makepkg = Join-Path $env:GameDK 'bin\makepkg.exe' }
if (!$makepkg -or !(Test-Path -LiteralPath $makepkg -PathType Leaf)) {
    throw 'MakePkg not found. Install the Microsoft GDK or open its command prompt.'
}

# New directories keep each layout, validator report and encrypted output together.
$run = Join-Path $root ("desktop/build/gdk/{0}-{1}" -f $kind, [guid]::NewGuid())
$content = Join-Path $run 'content'
$output = Join-Path $run 'package'
$layout = Join-Path $run 'layout.xml'
New-Item -ItemType Directory -Path $content, $output | Out-Null
Get-ChildItem -LiteralPath $image -Force | ForEach-Object {
    Copy-Item -LiteralPath $_.FullName -Destination $content -Recurse -Force
}
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'Assets') -Destination $content -Recurse
# GPLv3 and every bundled library's notice travel with the game. OpenJDK's own notices are in runtime/legal/.
Copy-Item -LiteralPath (Join-Path $root 'LICENSE.txt') -Destination $content
Copy-Item -LiteralPath (Join-Path $root 'docs/licenses') -Destination (Join-Path $content 'licenses') -Recurse
# jlink keeps import libraries for native development; the game never loads them and the validator rejects them.
Get-ChildItem -LiteralPath (Join-Path $content 'runtime/lib') -Filter '*.lib' -File | Remove-Item

$config = New-Object System.Xml.XmlDocument
$config.Load((Join-Path $PSScriptRoot 'MicrosoftGame.config.template'))
$config.Game.Identity.SetAttribute('Name', $identity.Name)
$config.Game.Identity.SetAttribute('Publisher', $identity.Publisher)
$config.Game.Identity.SetAttribute('Version', $version)
# The reserved product name, shown on Start and in the Store. Identity Name is a machine identifier.
$config.Game.ShellVisuals.SetAttribute('DefaultDisplayName', $identity.DisplayName)
$config.Game.ShellVisuals.SetAttribute('PublisherDisplayName', $identity.PublisherDisplayName)
$config.SelectSingleNode('/Game/StoreId').InnerText = $identity.StoreId
if (![string]::IsNullOrWhiteSpace($msa)) {
    $config.SelectSingleNode('/Game/MSAAppId').InnerText = $msa
    $config.SelectSingleNode('/Game/TitleId').InnerText = $title
} else {
    foreach ($field in 'MSAAppId', 'TitleId') {
        $null = $config.Game.RemoveChild($config.SelectSingleNode("/Game/$field"))
    }
}
$config.Save((Join-Path $content 'MicrosoftGame.config'))

# MakePkg writes progress and warnings to stderr. Judge it by its exit code, not by stderr text.
function Invoke-GdkTool([string[]]$Arguments) {
    $ErrorActionPreference = 'Continue'
    & $makepkg @Arguments 2>&1 | ForEach-Object { Write-Host "$_" }
    return $LASTEXITCODE
}

$code = Invoke-GdkTool @('genmap', '/f', $layout, '/d', $content)
if ($code -ne 0) { throw "MakePkg genmap failed ($code). See $run" }
# genmap also maps folders that only hold subfolders, such as runtime\legal. Drop those empty groups.
$map = New-Object System.Xml.XmlDocument
$map.Load($layout)
foreach ($group in @($map.SelectNodes('//*[local-name()="FileGroup"]'))) {
    $source = Join-Path $content $group.GetAttribute('SourcePath')
    if (!(Get-ChildItem -LiteralPath $source -File -ErrorAction SilentlyContinue)) {
        $null = $group.ParentNode.RemoveChild($group)
    }
}
$map.Save($layout)
$code = Invoke-GdkTool (@('pack', '/f', $layout, '/d', $content, '/pc', '/pd', $output) + $encryption)
if ($code -ne 0) { throw "MakePkg pack failed ($code). See $output" }

$packages = @(Get-ChildItem -LiteralPath $output -Filter '*.msixvc' -File)
if ($packages.Count -ne 1) { throw "Expected one MSIXVC in $output." }
# The GDK also writes translated copies such as Validator_<package>_ko.xml. Read the main report.
$reports = @(Get-ChildItem -LiteralPath $output -Filter ("Validator_{0}.xml" -f $packages[0].BaseName) -File)
if ($reports.Count -ne 1) { throw "Missing the Submission Validator report for $($packages[0].Name)." }
$report = New-Object System.Xml.XmlDocument
$report.Load($reports[0].FullName)
$result = $report.SelectSingleNode('//validatorrun/result')
if (!$result -or $result.InnerText.Trim() -notin 'Success', 'Pass' -or $report.SelectNodes('//failure').Count) {
    throw "GDK validation did not pass. See $($reports[0].FullName)"
}
if ($report.SelectNodes('//warning').Count) {
    Write-Warning "Review the GDK warnings in $($reports[0].FullName)."
}
if ($Submission -and !(Get-ChildItem -LiteralPath $output -Filter '*.ekb' -File)) {
    throw "Missing submission encryption key bundle in $output."
}
Get-FileHash -LiteralPath $packages[0].FullName -Algorithm SHA256
Write-Output "GDK $kind package version: $version"
Write-Output "GDK $kind output: $output"
