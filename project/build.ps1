# Run using PowerShell 7 on Windows, JDK 17+ and Android SDK 35.
param(
    [string] $Sdk = $env:ANDROID_HOME,
    [string] $Tools,
    [string] $Platform,
    [string] $Api,
    [string] $Local = (Join-Path $PSScriptRoot '.local'),
    [string] $SigningDirectory,
    [switch] $Lsposed,
    [string] $Out = (Join-Path $PSScriptRoot 'out')
)
$ErrorActionPreference = 'Stop'
if (!$Tools) { $Tools = Join-Path $Sdk 'build-tools\35.0.0' }
if (!$Platform) { $Platform = Join-Path $Sdk 'platforms\android-35\android.jar' }
if (!$Api) { $Api = Join-Path $Local 'api-82.jar' }
$Build = Join-Path $Local ('build-' + [guid]::NewGuid().ToString('N'))
$Classes = Join-Path $Build 'classes'
$Dex = Join-Path $Build 'dex'
New-Item -Force -ItemType Directory -Path $Local,$Out,$Classes,$Dex | Out-Null
function Invoke-CheckedProgram([string] $File, [string[]] $Arguments) {
    & $File @Arguments
    if ($LASTEXITCODE -ne 0) { throw "$File failed ($LASTEXITCODE)" }
}
if (!(Test-Path -LiteralPath $Api)) {
    Invoke-WebRequest 'https://api.xposed.info/de/robv/android/xposed/api/82/api-82.jar' -OutFile $Api
}
if ((Get-FileHash -LiteralPath $Api).Hash -ne 'F48C635F1C7469FDEC0E00AD2EA0B7A6B2F5B55065784A35B7CA3A84615E8E25') { throw 'Unexpected API 82 jar' }
if (!$SigningDirectory) { $SigningDirectory = $Local }
$Key = Join-Path $SigningDirectory 'jingdu.p12'
$Password = Join-Path $SigningDirectory 'key.xml'
if ((Test-Path -LiteralPath $Key) -xor (Test-Path -LiteralPath $Password)) {
    throw 'Signing key and password must both be present in the signing directory.'
}
if (!(Test-Path -LiteralPath $Password) -and !(Test-Path -LiteralPath $Key)) {
    ConvertTo-SecureString ([Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(36))) -AsPlainText -Force | Export-Clixml -LiteralPath $Password
}
$env:JINGDU_BUILD_SECRET = [Net.NetworkCredential]::new('',(Import-Clixml -LiteralPath $Password)).Password
try {
    if (!(Test-Path -LiteralPath $Key)) {
        Invoke-CheckedProgram 'keytool' @('-genkeypair','-keystore',$Key,'-storetype','PKCS12','-storepass:env','JINGDU_BUILD_SECRET','-alias','jingdu','-keyalg','RSA','-keysize','3072','-validity','9125','-dname','CN=Jingdu Local')
    }
    $Sources = (Get-ChildItem (Join-Path $PSScriptRoot 'src') -Recurse -Filter '*.java').FullName
    Invoke-CheckedProgram 'javac' (@('-encoding','UTF-8','--release','8','-Xlint:-options','-g:none','-cp',"$Platform;$Api",'-d',$Classes) + $Sources)
    Invoke-CheckedProgram 'jar' @('cf',"$Build\bytecode.jar",'-C',$Classes,'.')
    Invoke-CheckedProgram 'java' @('-cp',"$Tools\lib\d8.jar",'com.android.tools.r8.D8','--release','--min-api','26','--lib',$Platform,'--classpath',$Api,'--output',$Dex,"$Build\bytecode.jar")
    Invoke-CheckedProgram "$Tools\aapt2.exe" @('compile','--dir',"$PSScriptRoot\res",'-o',"$Build\res.zip")
    $Link = @('link','-I',$Platform,'-o',"$Build\base.apk",'--manifest',"$PSScriptRoot\AndroidManifest.xml",'-A',"$PSScriptRoot\assets")
    if ($Lsposed) {
        $ApplicationId = 'io.github.huanyun1387.baidujingdu'
        $Link += @('--rename-manifest-package',$ApplicationId,'--rename-resources-package',$ApplicationId)
    }
    Invoke-CheckedProgram "$Tools\aapt2.exe" ($Link + @("$Build\res.zip"))
    Invoke-CheckedProgram 'jar' @('uf',"$Build\base.apk",'-C',$Dex,'classes.dex')
    if ($Lsposed) {
        Invoke-CheckedProgram 'jar' @('uf',"$Build\base.apk",'-C',$PSScriptRoot,'LICENSE')
    }
    Invoke-CheckedProgram "$Tools\zipalign.exe" @('-p','4',"$Build\base.apk","$Build\aligned.apk")
    $Signed = Join-Path $Out $(if ($Lsposed) { 'BaiduJingdu-LSPosed.apk' } else { 'BaiduJingdu.apk' })
    $Signer = "$Tools\lib\apksigner.jar"
    Invoke-CheckedProgram 'java' @('-jar',$Signer,'sign','--ks',$Key,'--ks-pass','env:JINGDU_BUILD_SECRET','--v4-signing-enabled','false','--out',$Signed,"$Build\aligned.apk")
    Invoke-CheckedProgram 'java' @('-jar',$Signer,'verify','--verbose','--print-certs',$Signed)
    Invoke-CheckedProgram "$Tools\zipalign.exe" @('-c','4',$Signed)
    Get-FileHash -LiteralPath $Signed
} finally {
    Remove-Item Env:\JINGDU_BUILD_SECRET -ErrorAction SilentlyContinue
}
