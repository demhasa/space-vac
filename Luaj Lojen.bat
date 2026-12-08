@echo off
rem Fshesa Kozmike - nis lojen me Java 21 qe erdhi me Eclipse
set "JRE=%USERPROFILE%\.p2\pool\plugins\org.eclipse.justj.openjdk.hotspot.jre.full.win32.x86_64_21.0.9.v20251105-0741\jre\bin\javaw.exe"
if exist "%JRE%" (
  start "" "%JRE%" -jar "%~dp0FshesaKozmike.jar"
) else (
  start "" javaw -jar "%~dp0FshesaKozmike.jar"
)
