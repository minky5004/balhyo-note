# 설치 → 바로 가기로 실행 → 제거. 어긋난 자리에서 종료 코드 1
$ErrorActionPreference = 'Stop'

$name = '노트 발효'
$installed = Join-Path $env:LOCALAPPDATA 'note-balhyo'
$shortcut = Join-Path ([Environment]::GetFolderPath('Desktop')) "$name.lnk"
$notes = Join-Path $HOME '.note-balhyo/note-balhyo.mv.db'
$appLog = Join-Path $HOME '.note-balhyo/note-balhyo.log'
$log = Join-Path ([IO.Path]::GetTempPath()) 'note-balhyo-setup.log'

function Assert($ok, $what) {
    if (-not $ok) { throw "실패: $what" }
    Write-Host "통과: $what"
}

function Invoke-Setup($file, $arguments) {
    $process = Start-Process $file ($arguments + '/quiet', '/norestart', '/l*v', "`"$log`"") -PassThru
    if (-not $process.WaitForExit(120000)) { $process.Kill($true); throw "2분 안에 끝나지 않은 $file" }
    if ($process.ExitCode -ne 0) {
        Get-Content $log -Tail 40 | Write-Host
        throw "종료 코드 $($process.ExitCode) — $file"
    }
}

$setup = @(Get-ChildItem build/installer -Filter '*.exe')
Assert ($setup.Count -eq 1 -and $setup[0].Name.StartsWith($name)) "설치 파일 이름 $($setup.Name)"
Assert (-not (Test-Path $installed)) '설치 전의 빈 자리'

Invoke-Setup $setup[0].FullName @()
Assert (Test-Path "$installed/$name.exe") '설치된 실행 파일'
Assert (Test-Path $shortcut) '바탕 화면 바로 가기'

# Java 가 없는 컴퓨터처럼
$env:JAVA_HOME = $null
$env:Path = "$env:SystemRoot\System32;$env:SystemRoot"
Start-Process $shortcut
$status = $null
for ($i = 0; $i -lt 60 -and -not $status; $i++) {
    Start-Sleep -Milliseconds 500
    try { $status = Invoke-RestMethod http://127.0.0.1:8080/api/status -TimeoutSec 2 } catch { }
}
Assert ($status -eq "$name 서버 실행 중") "상태 확인 응답 '$status'"
Assert ((Invoke-WebRequest http://127.0.0.1:8080/ -TimeoutSec 5).Content.Contains("<title>$name</title>")) '첫 화면'
$server = Get-Process -Id (Get-NetTCPConnection -LocalPort 8080 -State Listen).OwningProcess
$jvm = ($server.Modules | Where-Object ModuleName -eq 'jvm.dll').FileName
Assert ($jvm -like "$installed\*") "함께 설치된 Java $jvm"
Assert (Test-Path $notes) '노트 저장 폴더'
$window = $null
for ($i = 0; $i -lt 40 -and -not $window; $i++) {
    Start-Sleep -Milliseconds 500
    $window = Get-Process msedge -ErrorAction Ignore | Where-Object MainWindowTitle -eq $name
}
Assert $window '주소창 없는 Edge 창'
$appIds = (Get-Process | Where-Object Path -like "$installed\*").Id
Assert (-not (Get-CimInstance Win32_Process -Filter "Name='conhost.exe'" | Where-Object ParentProcessId -in $appIds)) '콘솔 창 없음'
Assert (Test-Path $appLog) '로그 파일'
$window.CloseMainWindow() | Out-Null
Start-Sleep -Seconds 2
Assert ((Invoke-RestMethod http://127.0.0.1:8080/api/status -TimeoutSec 2) -eq $status) '창을 닫은 뒤에도 켜져 있는 프로그램'

Get-Process | Where-Object Path -like "$installed\*" | Stop-Process
Start-Sleep -Seconds 1

$product = Get-ItemProperty 'HKCU:\Software\Microsoft\Windows\CurrentVersion\Uninstall\*', 'HKLM:\Software\Microsoft\Windows\CurrentVersion\Uninstall\*' -ErrorAction Ignore |
    Where-Object DisplayName -eq $name | Select-Object -First 1
Assert $product '앱 목록의 이름'
Invoke-Setup "$env:SystemRoot\System32\msiexec.exe" @('/x', $product.PSChildName)
Assert (-not (Test-Path $installed) -and -not (Test-Path $shortcut)) '제거 뒤 사라진 프로그램 · 바로 가기'
Assert (Test-Path $notes) '제거 뒤에도 남은 노트'
