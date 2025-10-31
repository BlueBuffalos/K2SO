#!/bin/sh

# Download Gradle wrapper if not present
if [ ! -f gradle/wrapper/gradle-wrapper.jar ]; then
    echo "Downloading Gradle wrapper..."
    mkdir -p gradle/wrapper
    curl -L -o gradle/wrapper/gradle-wrapper.jar https://github.com/gradle/gradle/raw/v8.7.0/gradle/wrapper/gradle-wrapper.jar
fi

# Make gradlew executable
chmod +x gradlew

# Build the APK
echo "Building K2SO APK..."
./gradlew assembleDebug

echo "APK built successfully!"
echo "Location: app/build/outputs/apk/debug/app-debug.apk"