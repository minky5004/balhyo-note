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

function Wait-Window {
    for ($i = 0; $i -lt 40; $i++) {
        Start-Sleep -Milliseconds 500
        $found = Get-Process msedge -ErrorAction Ignore | Where-Object MainWindowTitle -eq $name
        if ($found) { return $found }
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
    try { $status = Invoke-RestMethod http://127.0.0.1:47821/api/status -TimeoutSec 2 } catch { }
}
Assert ($status -eq "$name 서버 실행 중") "상태 확인 응답 '$status'"
Assert ((Invoke-WebRequest http://127.0.0.1:47821/ -TimeoutSec 5).Content.Contains("<title>$name</title>")) '첫 화면'
Assert ((Invoke-WebRequest 'http://127.0.0.1:47821/api/today/shift?days=7' -Method Post -TimeoutSec 5 -SkipHttpErrorCheck).StatusCode -eq 404) '개발 실행에만 있는 날짜 넘겨 보기'
$server = Get-Process -Id (Get-NetTCPConnection -LocalPort 47821 -State Listen).OwningProcess
$jvm = ($server.Modules | Where-Object ModuleName -eq 'jvm.dll').FileName
Assert ($jvm -like "$installed\*") "함께 설치된 Java $jvm"
Assert (Test-Path $notes) '노트 저장 폴더'
$window = Wait-Window
Assert $window '주소창 없는 Edge 창'
$appIds = (Get-Process | Where-Object Path -like "$installed\*").Id
Assert (-not (Get-CimInstance Win32_Process -Filter "Name='conhost.exe'" | Where-Object ParentProcessId -in $appIds)) '콘솔 창 없음'
Assert (Test-Path $appLog) '로그 파일'
$window.CloseMainWindow() | Out-Null
Start-Sleep -Seconds 2
Assert ((Invoke-RestMethod http://127.0.0.1:47821/api/status -TimeoutSec 2) -eq $status) '창을 닫은 뒤에도 켜져 있는 프로그램'

1..3 | ForEach-Object { Start-Process $shortcut }
Assert (Wait-Window) '또 켜면 다시 열리는 창'
Start-Sleep -Seconds 3
$running = (Get-Process | Where-Object Path -like "$installed\*").Id
Assert (-not (Compare-Object $appIds $running)) '또 켜도 하나뿐인 프로그램'

Get-Process | Where-Object Path -like "$installed\*" | Stop-Process
Start-Sleep -Seconds 1

# 갑자기 꺼진 뒤 · 쓰던 포트를 다른 프로그램이 차지한 상태
$blocker = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, 47821)
$blocker.Start()
Start-Process $shortcut
$port = $null
# 갑자기 꺼진 실행이 남긴 47821 은 새 실행이 지울 때까지 무시
for ($i = 0; $i -lt 60 -and $port -in $null, '47821'; $i++) {
    Start-Sleep -Milliseconds 500
    $port = Get-Content (Join-Path $HOME '.note-balhyo/note-balhyo.lock') -ErrorAction Ignore
}
Assert ($port -and $port -ne '47821') "막힌 포트 대신 고른 포트 $port"
Assert ((Invoke-RestMethod "http://127.0.0.1:$port/api/status" -TimeoutSec 2) -eq $status) '다른 포트의 상태 확인 응답'
$blocker.Stop()
Get-Process | Where-Object Path -like "$installed\*" | Stop-Process
Start-Sleep -Seconds 1

$product = Get-ItemProperty 'HKCU:\Software\Microsoft\Windows\CurrentVersion\Uninstall\*', 'HKLM:\Software\Microsoft\Windows\CurrentVersion\Uninstall\*' -ErrorAction Ignore |
    Where-Object DisplayName -eq $name | Select-Object -First 1
Assert $product '앱 목록의 이름'
Invoke-Setup "$env:SystemRoot\System32\msiexec.exe" @('/x', $product.PSChildName)
Assert (-not (Test-Path $installed) -and -not (Test-Path $shortcut)) '제거 뒤 사라진 프로그램 · 바로 가기'
Assert (Test-Path $notes) '제거 뒤에도 남은 노트'
