PrivacyGuard code fixes
=======================

Replace/overwrite these three source files in your existing PrivacyGuard project:
- app/src/main/java/com/privacyguard/app/MainActivity.kt
- app/src/main/java/com/privacyguard/app/detection/bluetooth/BleScanner.kt
- app/src/main/java/com/privacyguard/app/ui/screens/scan/ScanScreen.kt

These fixes address the compile errors reported by Gradle:
1. PrivacyGuardApp naming conflict between Application class and Compose function.
2. BLE scanner coroutine/launch issue.
3. Accompanist permission status isGranted reference.

Keep your existing gradle/wrapper/gradle-wrapper.jar and local.properties.
