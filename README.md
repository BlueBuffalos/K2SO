# K2SO Android App

An always-on Android companion that listens for voice commands and responds using AI.

## Features

- Always-on foreground service with speech recognition
- Wake phrases: "K2SO Activate" or "K2 Activate"  
- Sleep phrases: "K2SO Sleep" or "K2 Sleep"
- Robotic UK English TTS voice
- Secure proxy server communication (no API key in app)

## Setup

1. Open this project in Android Studio
2. Make sure you have the k2so-proxy server running
3. Update the BASE_URL in `ChatClient.kt` if using a physical device
4. Build and install the APK

## Permissions

The app requires:
- RECORD_AUDIO (for speech recognition)
- INTERNET (for API communication)
- FOREGROUND_SERVICE and FOREGROUND_SERVICE_MICROPHONE (for always-on listening)
- WAKE_LOCK (for maintaining service)

## Usage

1. Launch the app and grant microphone permission
2. The service will start automatically and show a persistent notification
3. Say "K2SO Activate" to wake the assistant
4. Ask your question after hearing the activation response  
5. Say "K2SO Sleep" to put the assistant back to sleep

## Building

To build a debug APK:
```
./gradlew assembleDebug
```

The APK will be in `app/build/outputs/apk/debug/app-debug.apk`