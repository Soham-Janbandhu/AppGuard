# App Guard

Asks "Yes / No" before selected apps are allowed to open (Android, Kotlin).

## Build the APK without Android Studio (GitHub Actions)
1. Create a free GitHub account and a new repository.
2. Upload ALL files from this folder to the repository root
   (settings.gradle.kts must be in the root; make sure .github/workflows/build.yml was uploaded).
3. Open the Actions tab -> "Build APK" -> wait for the green tick (3-6 min).
4. Open the finished run -> Artifacts -> download "AppGuard-debug-apk" -> unzip -> app-debug.apk.
5. Copy to your phone and install (allow "Install unknown apps").

## First-time setup in the app
1. Tap "1. Accessibility" and turn on App Guard.
   (If greyed out: Settings -> Apps -> App Guard -> three dots -> Allow restricted settings.)
2. Tap "2. Overlay" and allow "Display over other apps". This is required so the confirmation appears over the protected app. Yes leaves that app open. No closes it and returns to the device home screen.
3. Tick the apps to protect, edit the message ({app} = app name), tap Save message.
