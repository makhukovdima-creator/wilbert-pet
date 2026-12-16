param(
    [string]$ProjectRoot = (Split-Path -Parent $PSScriptRoot)
)

$ErrorActionPreference = "Stop"

$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { Join-Path $env:LOCALAPPDATA "Android\Sdk" }
$buildTools = Join-Path $sdk "build-tools\36.0.0"
$androidJar = Join-Path $sdk "platforms\android-36\android.jar"
$javaHome = if ($env:JAVA_HOME) { $env:JAVA_HOME } else { "C:\Program Files\Eclipse Adoptium\jdk-21.0.12.101-hotspot" }
$pyFallback = Join-Path $env:USERPROFILE ".dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe"
$pyCmd = Get-Command python -ErrorAction SilentlyContinue
$py = if ($env:WILBERT_PYTHON) { $env:WILBERT_PYTHON } elseif ($pyCmd) { $pyCmd.Source } else { $pyFallback }

$app = Join-Path $ProjectRoot "app\src\main"
$build = Join-Path $ProjectRoot "build-manual"
if (Test-Path $build) { Remove-Item $build -Recurse -Force }
New-Item -ItemType Directory -Force -Path "$build\classes", "$build\gen", "$build\dex" | Out-Null

Write-Host "1/8 aapt2 compile"
& "$buildTools\aapt2.exe" compile --dir "$app\res" -o "$build\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed" }

Write-Host "2/8 aapt2 link"
& "$buildTools\aapt2.exe" link `
    -o "$build\base.apk" `
    -I "$androidJar" `
    --manifest "$app\AndroidManifest.xml" `
    -R "$build\res.zip" `
    -A "$app\assets" `
    --java "$build\gen" `
    --min-sdk-version 26 `
    --target-sdk-version 33 `
    --auto-add-overlay
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

Write-Host "3/8 javac"
$sources = Get-ChildItem "$app\java" -Recurse -Filter *.java | ForEach-Object { $_.FullName }
$rJava = Get-ChildItem "$build\gen" -Recurse -Filter *.java | ForEach-Object { $_.FullName }
$argFile = "$build\sources.txt"
[System.IO.File]::WriteAllLines($argFile, ($sources + $rJava), (New-Object System.Text.UTF8Encoding($false)))
& "$javaHome\bin\javac.exe" -encoding UTF-8 -source 17 -target 17 `
    -classpath "$androidJar" -d "$build\classes" "@$argFile"
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

Write-Host "4/8 d8"
$classesJar = "$build\classes.jar"
& "$javaHome\bin\jar.exe" cf $classesJar -C "$build\classes" .
if ($LASTEXITCODE -ne 0) { throw "jar failed" }
& "$buildTools\d8.bat" --lib "$androidJar" --min-api 26 --output "$build\dex" "$classesJar"
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }

Write-Host "5/8 add classes.dex"
$pyCode = @"
import zipfile, shutil, sys
base = r'$build\base.apk'
out = r'$build\with-dex.apk'
shutil.copyfile(base, out)
with zipfile.ZipFile(out, 'a', zipfile.ZIP_DEFLATED) as z:
    z.write(r'$build\dex\classes.dex', 'classes.dex')
print('dex added')
"@
$pyCode | Out-File -Encoding utf8 "$build\adddex.py"
& $py "$build\adddex.py"
if ($LASTEXITCODE -ne 0) { throw "add dex failed" }

Write-Host "6/8 zipalign"
& "$buildTools\zipalign.exe" -f 4 "$build\with-dex.apk" "$build\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

Write-Host "7/8 keystore"
$ks = Join-Path $ProjectRoot "debug.keystore"
if (-not (Test-Path $ks)) {
    & "$javaHome\bin\keytool.exe" -genkeypair -keystore $ks -storepass android -keypass android `
        -alias androiddebugkey -dname "CN=Android Debug,O=Android,C=US" -validity 10000 `
        -keyalg RSA -keysize 2048
    if ($LASTEXITCODE -ne 0) { throw "keytool failed" }
}

Write-Host "8/8 apksigner"
$outApk = Join-Path $ProjectRoot "Wilbert-0.20-debug.apk"
if (Test-Path $outApk) { Remove-Item $outApk -Force }
& "$buildTools\apksigner.bat" sign --ks $ks --ks-pass pass:android --key-pass pass:android `
    --out $outApk "$build\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "apksigner failed" }

Write-Host "OK: $outApk"
& "$buildTools\apksigner.bat" verify --print-certs $outApk | Select-Object -First 4
