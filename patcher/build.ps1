$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$env:JAVA_HOME='C:/MoonBuild/jdk-17.0.21.1+2'
$env:Path="$env:JAVA_HOME/bin;C:/MoonBuild/sdk/build-tools/36.0.0;$env:Path"
$api="C:/MoonBuild/sdk/platforms/android-36/android.jar"
$out="../build/patcher"
$key="../keys/patcher.p12"
function Invoke-BuildStep($exe) { & $exe @args; if($LASTEXITCODE){throw $exe} }
New-Item -ItemType Directory -Force "$out/classes","$out/gen","$out/dex"|Out-Null
Invoke-BuildStep aapt2.exe compile --dir res -o "$out/res.zip"
Invoke-BuildStep aapt2.exe link -I $api --manifest AndroidManifest.xml --java "$out/gen" -o "$out/base.apk" "$out/res.zip"
$src=(Get-ChildItem src,"$out/gen" -Recurse -Filter *.java).FullName
Invoke-BuildStep javac -encoding UTF-8 --release 8 -cp $api -d "$out/classes" @src
Invoke-BuildStep jar cf "$out/input.jar" -C "$out/classes" .
Invoke-BuildStep d8.bat --min-api 26 --lib $api --output "$out/dex" "$out/input.jar"
Invoke-BuildStep jar uf "$out/base.apk" -C "$out/dex" classes.dex
Invoke-BuildStep zipalign.exe -f 4 "$out/base.apk" "$out/aligned.apk"
if(!(Test-Path $key)){
 $env:PATCH_PASS=[Guid]::NewGuid().ToString('N')
 [IO.File]::WriteAllText((Join-Path $PWD '../keys/patcher.pass'),$env:PATCH_PASS)
 Invoke-BuildStep keytool -genkeypair -keystore $key '-storepass:env' PATCH_PASS -alias patcher -keyalg RSA -keysize 3072 -validity 12000 -dname "CN=Moon Patcher"
}
$env:PATCH_PASS=Get-Content ../keys/patcher.pass
$apk='../build/Moon-Patcher-1.0.0.apk'
try { Invoke-BuildStep apksigner.bat sign --ks $key --ks-pass env:PATCH_PASS --out $apk "$out/aligned.apk" } finally {Remove-Item Env:PATCH_PASS}
Invoke-BuildStep apksigner.bat verify --verbose $apk
Invoke-BuildStep zipalign.exe -c 4 $apk
Get-FileHash $apk

