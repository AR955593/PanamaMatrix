Write-Host "Checking for 64-bit C compiler on Windows..."
$arch = & gcc -dumpmachine 2>$null
if ($LASTEXITCODE -eq 0 -and $arch -like "*x86_64*") {
    gcc -O3 -mavx2 -mfma -shared -o "$PSScriptRoot\..\native\panamamatrix_math.dll" "$PSScriptRoot\..\native\panamamatrix_math.c"
    Write-Host "Built native\panamamatrix_math.dll"
} elseif (Get-Command cl -ErrorAction SilentlyContinue) {
    cl /O2 /arch:AVX2 /LD "$PSScriptRoot\..\native\panamamatrix_math.c" /Fe:"$PSScriptRoot\..\native\panamamatrix_math.dll"
    Write-Host "Built native\panamamatrix_math.dll via MSVC"
} else {
    Write-Error "No 64-bit C compiler found (detected gcc target: $arch). Install mingw-w64 (x86_64), LLVM Clang x64, or MSVC x64."
    exit 1
}
