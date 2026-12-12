# Runs the plain-Java tests of Lich Viet (lunar calendar, quick add) on the laptop's JDK.
# Usage: powershell -ExecutionPolicy Bypass -File tests\run-tests.ps1
$ErrorActionPreference = 'Stop'
$Root = Split-Path $PSScriptRoot
$Jdk = 'D:\android\jdk-17.0.21.1+2'
$Jar = 'D:\android\sdk\platforms\android-18\android.jar'
$Out = "$Root\build\test"
if (Test-Path $Out) { Remove-Item -Recurse -Force $Out }
New-Item -ItemType Directory -Force $Out | Out-Null
$src = 'Lunar', 'Event', 'Days', 'QuickAdd', 'Greetings' | ForEach-Object { "$Root\app\src\com\encorelich\$_.java" }
& "$Jdk\bin\javac.exe" -encoding UTF-8 -cp $Jar -d $Out @src "$PSScriptRoot\LunarTest.java" "$PSScriptRoot\QuickAddTest.java" "$PSScriptRoot\GreetingsTest.java"
if ($LASTEXITCODE -ne 0) { throw 'javac failed' }
& "$Jdk\bin\java.exe" -cp "$Out;$Jar" com.encorelich.LunarTest
if ($LASTEXITCODE -ne 0) { throw 'LunarTest failed' }
& "$Jdk\bin\java.exe" -cp "$Out;$Jar" com.encorelich.QuickAddTest
if ($LASTEXITCODE -ne 0) { throw 'QuickAddTest failed' }
& "$Jdk\bin\java.exe" -cp "$Out;$Jar" com.encorelich.GreetingsTest
if ($LASTEXITCODE -ne 0) { throw 'GreetingsTest failed' }
