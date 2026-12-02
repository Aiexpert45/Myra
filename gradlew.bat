@echo off
set JAR=%~dp0gradle\wrapper\gradle-wrapper.jar
if exist "%JAR%" (
  java -classpath "%JAR%" org.gradle.wrapper.GradleWrapperMain %*
  exit /b %ERRORLEVEL%
)
where gradle >nul 2>nul
if %ERRORLEVEL%==0 (
  gradle %*
  exit /b %ERRORLEVEL%
)
echo Gradle not found. GitHub Actions installs Gradle automatically.
exit /b 1
