@echo off
rem Compiles the renderer classes of the plug-in (no Eclipse needed) and runs RendererSmokeTest on them.
rem Optional: run-renderer-test.bat out ..\samples\ecmd-demo\STATUS.md  also writes out\STATUS-light.html / -dark.html
rem Needs a JDK 17+ on the PATH.
setlocal
set "HERE=%~dp0"
set "PLUGIN=%HERE%..\com.ecmd.plugin"
set "OUT=%TEMP%\ecmd-renderer-test"
if exist "%OUT%" rmdir /s /q "%OUT%"
mkdir "%OUT%"
javac --release 17 -encoding UTF-8 -cp "%PLUGIN%\lib\*" -d "%OUT%" "%PLUGIN%\src\com\ecmd\plugin\preview\UrlResolver.java" "%PLUGIN%\src\com\ecmd\plugin\preview\HtmlFilter.java" "%PLUGIN%\src\com\ecmd\plugin\preview\PreviewColors.java" "%PLUGIN%\src\com\ecmd\plugin\preview\PreviewCss.java" "%PLUGIN%\src\com\ecmd\plugin\preview\MarkdownRenderer.java"
if errorlevel 1 exit /b 1
java -cp "%OUT%;%PLUGIN%\lib\*" "%HERE%RendererSmokeTest.java" %*
exit /b %ERRORLEVEL%
