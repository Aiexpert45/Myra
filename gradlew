#!/bin/sh
# MYRA AI launcher: uses the Gradle wrapper jar if present, otherwise system Gradle 8.9+.
APP_HOME=$(cd "$(dirname "$0")" && pwd)
JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
if [ -f "$JAR" ]; then
  exec java -classpath "$JAR" org.gradle.wrapper.GradleWrapperMain "$@"
fi
if command -v gradle >/dev/null 2>&1; then
  exec gradle "$@"
fi
echo "Gradle not found. GitHub Actions installs Gradle automatically (see .github/workflows/build.yml)." >&2
exit 1
