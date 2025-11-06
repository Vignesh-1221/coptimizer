#!/bin/bash

# Build script for Agentic Context-Aware Optimizer
# This script helps set up the proper Java environment and build the project

echo "🚀 Building Agentic Context-Aware Optimizer..."

# Check if we're in the right directory
if [ ! -f "app/build.gradle.kts" ]; then
    echo "❌ Error: Please run this script from the project root directory"
    exit 1
fi

# Check for Android Studio JDK
ANDROID_STUDIO_JDK="/Applications/Android Studio.app/Contents/jbr"
if [ -d "$ANDROID_STUDIO_JDK" ]; then
    echo "✅ Found Android Studio JDK at: $ANDROID_STUDIO_JDK"
    export JAVA_HOME="$ANDROID_STUDIO_JDK"
    export PATH="$JAVA_HOME/bin:$PATH"
else
    echo "⚠️  Android Studio JDK not found. Checking for system JDK..."
    
    # Check for system JDK
    if command -v /usr/libexec/java_home >/dev/null 2>&1; then
        JAVA_HOME_PATH=$(/usr/libexec/java_home -v 11 2>/dev/null || /usr/libexec/java_home -v 17 2>/dev/null || /usr/libexec/java_home -v 21 2>/dev/null)
        if [ -n "$JAVA_HOME_PATH" ]; then
            echo "✅ Found system JDK at: $JAVA_HOME_PATH"
            export JAVA_HOME="$JAVA_HOME_PATH"
            export PATH="$JAVA_HOME/bin:$PATH"
        else
            echo "❌ No suitable JDK found. Please install JDK 11 or later."
            echo "   You can download from: https://adoptium.net/"
            exit 1
        fi
    else
        echo "❌ No JDK found. Please install JDK 11 or later."
        exit 1
    fi
fi

# Verify Java version
echo "🔍 Java version:"
java -version

echo "🔍 Java compiler version:"
javac -version

echo "🔍 JAVA_HOME: $JAVA_HOME"

# Clean and build
echo "🧹 Cleaning project..."
./gradlew clean

echo "🔨 Building project..."
./gradlew assembleDebug

if [ $? -eq 0 ]; then
    echo "✅ Build successful! APK generated in app/build/outputs/apk/debug/"
    echo "📱 You can now install and run the app on your device/emulator"
else
    echo "❌ Build failed. Please check the error messages above."
    exit 1
fi
