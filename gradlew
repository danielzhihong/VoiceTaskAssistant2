#!/bin/sh
# Gradle wrapper script
# This is a fallback - GitHub Actions will use its own Gradle setup

set -e

# Check if local gradle wrapper exists
if [ -f "gradle/wrapper/gradle-wrapper.jar" ]; then
    exec java -cp "gradle/wrapper/gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain "$@"
else
    echo "Gradle wrapper not found. Please run with system gradle or use Android Studio."
    exit 1
fi
