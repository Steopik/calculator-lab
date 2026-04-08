# Calculator Lab (Android / Kotlin)

A full Android Studio / Gradle project for the 2026 mobile development assignment.

## Implemented requirements

- Step 1: base calculator logic, splash screen, app icon, clean package structure, responsive XML UI
- Step 2: platform API feature = accelerometer shake gesture clears calculator input
- Step 3: Firebase Anonymous Auth + Firestore cloud theme + cloud action history + FCM token registration + push receiver service
- Step 4: secure PIN lock setup/change/reset + encrypted local storage + biometric authentication using `BiometricPrompt`

## Stack

- Kotlin
- Android Views + ViewBinding
- Material 3 theme
- Firebase Auth / Firestore / Messaging
- AndroidX Security Crypto
- AndroidX Biometric

## Build from PowerShell

1. Install Java 17
2. Install Android command line tools / SDK
3. Put `google-services.json` in `app/` (already included in this archive)
4. If `gradle-wrapper.jar` is missing, run once from project root:

```powershell
gradle wrapper
```

5. Build APK:

```powershell
.\gradlew.bat assembleDebug
```

6. APK output:

```text
appuild\outputspk\debugpp-debug.apk
```

## Firebase notes

Enable these in Firebase Console:

- Authentication -> Anonymous sign-in
- Cloud Firestore
- Cloud Messaging

## Default package

`com.example.calculator`
