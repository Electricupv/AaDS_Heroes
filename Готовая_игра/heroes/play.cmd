@echo off
setlocal
rem The game's JAR loader does not decode spaces in file URLs.
for %%D in (Z Y X W V U T S R Q P O N M L K J I H G F E D) do (
    if not exist %%D:\ (
        subst %%D: "%~dp0." >nul 2>&1 && (
            set "drive=%%D:"
            goto mapped
        )
    )
)
echo Cannot assign a temporary drive letter.
exit /b 1

:mapped
pushd %drive%\
java -jar "Heroes Battle-1.0.0.jar"
set "result=%errorlevel%"
popd
subst %drive% /d
exit /b %result%
