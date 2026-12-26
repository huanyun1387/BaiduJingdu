#Requires -Version 7.0
# A standalone class/signature and callback test. No APK installation or root.
param(
    [Parameter(Mandatory)][ValidatePattern('^emulator-[0-9]+$')][string] $Serial,
    [Parameter(Mandatory)][string] $BaiduApk,
    [string] $Module = (Join-Path $PSScriptRoot '..\out\BaiduJingdu.apk'),
    [string] $Sdk = $env:ANDROID_HOME,
    [string] $Tools,
    [string] $Platform,
    [string] $Adb
)
$ErrorActionPreference = 'Stop'
if (!$Tools) { $Tools = Join-Path $Sdk 'build-tools\35.0.0' }
if (!$Platform) { $Platform = Join-Path $Sdk 'platforms\android-35\android.jar' }
if (!$Adb) { $Adb = Join-Path $Sdk 'platform-tools\adb.exe' }
function Invoke-ProbeProgram([string] $File, [string[]] $Arguments) {
    & $File @Arguments
    if ($LASTEXITCODE -ne 0) { throw "$File failed ($LASTEXITCODE)" }
}
function Invoke-ProbeDevice([string[]] $Arguments) {
    Invoke-ProbeProgram $Adb (@('-s',$Serial) + $Arguments)
}
$emulated = Invoke-ProbeDevice @('shell','getprop ro.kernel.qemu')
$level = Invoke-ProbeDevice @('shell','getprop ro.build.version.sdk')
if ($emulated.Trim() -ne '1' -or [int]$level -lt 28) { throw 'Use an isolated Android emulator, API 28 or newer' }
$BaiduApk = (Resolve-Path -LiteralPath $BaiduApk).ProviderPath
$Module = (Resolve-Path -LiteralPath $Module).ProviderPath
if ((Get-FileHash -LiteralPath $BaiduApk).Hash -ne '8AD983B35B18DA8BC420A033CD44920C1861002958E00ED7B39D19659F51AA4B') {
    throw 'Expected the original Baidu 15.89.0.10 APK'
}
Invoke-ProbeProgram 'java' @('-jar',"$Tools\lib\apksigner.jar",'verify',$Module)
$name = 'jingdu-' + [guid]::NewGuid().ToString('N')
$tempRoot = [IO.Path]::GetFullPath([IO.Path]::GetTempPath())
$testDir = Join-Path $tempRoot $name
$remote = "/data/local/tmp/$name"
$created = $false
$classes = Join-Path $testDir 'classes'
$moduleClasses = Join-Path $testDir 'module-classes'
$reader = Join-Path $testDir 'reader.apk'
$jar = Join-Path $testDir 'probe.jar'
$dex = Join-Path $testDir 'probe.zip'
$payload = [ordered]@{'host.apk'=$BaiduApk; 'reader.apk'=$reader; 'module.apk'=$Module; 'probe.zip'=$dex}
New-Item -Type Directory -Path $testDir | Out-Null
try {
    New-Item -Type Directory -Path $classes,$moduleClasses | Out-Null
    $apkZip = [IO.Compression.ZipFile]::OpenRead($BaiduApk)
    try {
        $item = $apkZip.GetEntry('assets/nps/preset/bundle/com.baidu.searchbox.newreader.apk')
        [IO.Compression.ZipFileExtensions]::ExtractToFile($item, $reader)
    } finally { $apkZip.Dispose() }
    if ((Get-FileHash -LiteralPath $reader).Hash -ne '5F99186E106D1190B877AF52C86B9CE85FAC864A15E3DEB28C2EE295B2B9BBFC') {
        throw 'Unexpected reader bundle'
    }
    # Compile against source and the shim. Only the test classes enter probe.zip.
    # At runtime the module code must be loaded from the signed APK under test.
    $main = (Get-ChildItem "$PSScriptRoot\..\src" -Filter '*.java' -Recurse).FullName
    $shim = (Get-ChildItem "$PSScriptRoot\de" -Filter '*.java' -Recurse).FullName
    $probe = (Get-ChildItem "$PSScriptRoot\local" -Filter '*.java' -Recurse).FullName
    $compiler = @('-encoding','UTF-8','--release','8','-Xlint:-options')
    Invoke-ProbeProgram 'javac' ($compiler + @('-cp',$Platform,'-d',$classes) + $shim)
    Invoke-ProbeProgram 'javac' ($compiler + @('-cp',"$Platform;$classes",'-d',$moduleClasses) + $main)
    Invoke-ProbeProgram 'javac' ($compiler + @('-cp',"$Platform;$classes;$moduleClasses",'-d',$classes) + $probe)
    Invoke-ProbeProgram 'jar' @('cf',$jar,'-C',$classes,'.')
    Invoke-ProbeProgram 'java' @('-cp',"$Tools\lib\d8.jar",'com.android.tools.r8.D8','--min-api','28','--lib',$Platform,'--output',$dex,$jar)
    Invoke-ProbeDevice @('shell',"mkdir -m 700 $remote")
    $created = $true
    foreach ($file in $payload.Keys) {
        Invoke-ProbeDevice @('push',$payload[$file],"$remote/$file") | Out-Null
        Invoke-ProbeDevice @('shell',"chmod 400 $remote/$file")
    }
    $report = Invoke-ProbeDevice @('shell',"CLASSPATH=$remote/probe.zip`:$remote/module.apk app_process /system/bin local.jingdu.baidu.Probe $remote")
    $report
    if ($report[-1].Trim() -ne 'PASS') { throw 'Probe failed' }
} finally {
    if ($created) {
        foreach ($file in $payload.Keys) { & $Adb -s $Serial shell "if [ -f $remote/$file ]; then unlink $remote/$file; fi" | Out-Null }
        & $Adb -s $Serial shell "rmdir $remote" | Out-Null
    }
    $actual = (Resolve-Path -LiteralPath $testDir).ProviderPath
    if ($actual -eq [IO.Path]::Combine($tempRoot, $name) -and
            !((Get-Item -LiteralPath $actual).Attributes -band [IO.FileAttributes]::ReparsePoint)) {
        Remove-Item -LiteralPath $actual -Recurse -Force
    }
}
