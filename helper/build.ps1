$ErrorActionPreference = "Stop"
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$bt = (Get-ChildItem "$sdk\build-tools" -Directory | Select-Object -Last 1).FullName
$platform = (Get-ChildItem "$sdk\platforms" -Directory | Select-Object -Last 1).FullName
$androidJar = "$platform\android.jar"
Write-Host "build-tools: $bt"
Write-Host "android.jar: $androidJar"

Remove-Item -Recurse -Force build -ErrorAction SilentlyContinue
New-Item -ItemType Directory build\classes | Out-Null

javac --release 11 -cp $androidJar -d build\classes (Get-ChildItem src -Filter *.java -Recurse).FullName
& "$bt\d8.bat" --lib $androidJar --output build\helper.jar (Get-ChildItem build\classes -Filter *.class -Recurse).FullName
Write-Host "Built build\helper.jar"