#!/bin/sh
JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@17}"
CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
APP_HOME="$(cd "$(dirname "$0")" && pwd -P)"
exec "$JAVA_HOME/bin/java" -classpath "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain "$@"
