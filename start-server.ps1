# Serves the APKs in dist\ (Lịch Việt and Lịch Việt Dev) to the BlackBerry over the USB cable, on port 8004 so it can run next to the other Encore servers.
# The phone gives the laptop a new 169.254.x.x address on each connection, so this looks it up every time.
# Usage: powershell -ExecutionPolicy Bypass -File start-server.ps1
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.Encoding]::UTF8

$adapter = Get-NetAdapter | Where-Object { $_.InterfaceDescription -match 'BlackBerry' -and $_.Status -eq 'Up' } |
    Select-Object -First 1
if (-not $adapter) {
    Write-Host 'Không thấy BlackBerry. Cắm cáp USB, mở khóa máy, đợi vài giây rồi chạy lại.'
    exit 1
}
$ip = Get-NetIPAddress -InterfaceIndex $adapter.ifIndex -AddressFamily IPv4 |
    Where-Object { $_.IPAddress -like '169.254.*' } | Select-Object -First 1 -ExpandProperty IPAddress
if (-not $ip) {
    Write-Host 'BlackBerry đã cắm nhưng chưa có địa chỉ IP. Đợi vài giây rồi chạy lại.'
    exit 1
}
if (-not (Test-Path "$PSScriptRoot\dist\*.apk")) {
    Write-Host 'Chưa có file cài trong dist\. Chạy build.ps1 trước.'
    exit 1
}

Write-Host ''
Write-Host "Trên BlackBerry, mở trình duyệt vào:  http://${ip}:8004"
Write-Host 'Bấm Ctrl+C để dừng.'
Write-Host ''
& python -I -u "$PSScriptRoot\tools\serve.py" $ip 8004 "$PSScriptRoot\dist"
