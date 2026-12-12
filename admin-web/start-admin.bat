@echo off
title Stanza Web Admin Local Server
cd /d "%~dp0"
echo Starting Stanza Web Admin at http://localhost:5173 ...
where python >nul 2>nul
if %ERRORLEVEL% EQU 0 (
    start "" "http://localhost:5173"
    python -m http.server 5173
    goto :eof
)
where npx >nul 2>nul
if %ERRORLEVEL% EQU 0 (
    npx --yes serve -l 5173 .
    goto :eof
)
echo Neither Python nor Node.js (npx) was found on PATH.
pause
