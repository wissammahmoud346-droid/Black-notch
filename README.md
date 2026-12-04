# Black Notch

Android overlay prototype for a rounded black camera-cutout mask.

## Build
GitHub Actions builds a debug APK on every push to `main` and on manual workflow dispatch. Open **Actions**, select **Build Black Notch APK**, and download the `BlackNotch-debug-apk` artifact after a successful run.

## Important limitations
This is a normal Android application using `TYPE_APPLICATION_OVERLAY`. Android and Samsung may prevent overlays from appearing on the lock screen, protected/system surfaces, or some immersive fullscreen apps. It cannot guarantee coverage everywhere without privileged system-level changes. The app does not change display resolution.
