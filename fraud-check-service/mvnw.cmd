@ECHO OFF
SETLOCAL

SET JAVA_HOME=C:\Program Files\Android\Android Studio\jbr
SET JAVA_EXE=%JAVA_HOME%\bin\java.exe
SET WRAPPER_JAR=%~dp0.mvn\wrapper\maven-wrapper.jar
SET WRAPPER_LAUNCHER=org.apache.maven.wrapper.MavenWrapperMain
SET MAVEN_PROJECTBASEDIR=%~dp0

IF NOT EXIST "%JAVA_EXE%" (
    ECHO Error: Java not found at %JAVA_EXE%
    EXIT /B 1
)

"%JAVA_EXE%" -Dmaven.multiModuleProjectDirectory="%MAVEN_PROJECTBASEDIR%" -classpath "%WRAPPER_JAR%" %WRAPPER_LAUNCHER% %*
