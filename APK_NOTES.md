## ⚠️ Important: Web/Node.js app — not a compiled APK yet

This project is currently a **Web + Node.js app**, **not** a compiled `.apk`.

- It runs as a pure Node.js HTTP server (`server.js`) that serves `index.html`.
- You open it in a browser: `http://localhost:3000`
- The SOS logic (geolocation, SMS link, localStorage, and the 6-second Volume Down hold) runs **in the browser/JavaScript**.

To turn it into an installable Android APK where the **hardware Volume Down button** triggers the 6-second SOS, you must wrap it with Capacitor (see `capacitor.config.json`, `package.json`, and `android/.../MainActivity.java` added in this folder).

### Quick APK build outline (run on a machine with Android SDK / Android Studio)

```bash
# inside POKEMON/sos-upgraded
npm install
npx cap init            # if not already initialized
npx cap add android
npx cap sync android
npx cap open android    # opens Android Studio -> build APK / App Bundle
```

### Hardware Volume Down inside the APK

`android/app/src/main/java/com/app/sos/MainActivity.java` intercepts
`KEYCODE_VOLUME_DOWN` in `onKeyDown`/`onKeyUp` and forwards it to the WebView as a
synthetic `KeyboardEvent` with `key: "VolumeDown"`. The existing web JS in
`index.html` already listens for that and runs the 6-second hold → SOS flow.

**Known limitation:** On some Android devices/ROMs the system consumes hardware
volume keys before they reach the app. On those devices the on-screen SOS button
remains the reliable fallback.
