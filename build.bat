@echo off
chcp 65001 >nul
where python >nul 2>nul
if %errorlevel%==0 (
    python build_mod.py
) else (
    py build_mod.py
)
pause
