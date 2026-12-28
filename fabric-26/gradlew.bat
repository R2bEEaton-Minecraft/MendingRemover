@rem Portable Gradle wrapper launcher.
@echo off
setlocal

if not defined JAVA_HOME set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-25.0.0.36-hotspot"
if not exist "%JAVA_HOME%\bin\java.exe" (
    echo ERROR: JAVA_HOME is invalid: "%JAVA_HOME%"
    echo Set JAVA_HOME to a JDK 25 installation and try again.
    exit /b 1
)

"%JAVA_HOME%\bin\java.exe" -classpath "%~dp0gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %*
