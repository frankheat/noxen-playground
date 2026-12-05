# noxen playground

An Android companion app for [noxen](https://github.com/frankheat/noxen).
Use it to observe component communication, edit intercepted data, and replay
requests against a known target.

<p align="center">
  <img src="assets/screenshots/app.png" alt="Playground home screen with App workflows and component categories" width="900">
</p>

## Explore the app

**App workflows** provides document import, notes, workspace invitations, and
review status flows. Use the app normally while capturing its calls in noxen,
then inspect the data and test how changes affect the result. These workflows
include deliberately insecure behavior for security analysis practice.

The component categories provide focused API examples:

| Category | Examples |
| --- | --- |
| Activities | Launches, results, `onNewIntent`, nested Intents, selectors, and ClipData |
| Broadcasts | Explicit, implicit, and ordered broadcasts, permission checks, and concurrent calls |
| Services | Service starts and binding |
| PendingIntents | Activity, broadcast, and service PendingIntent creation |
| Providers | Queries and Cursor data, MIME types, file access, insert/update/delete, provider calls, and error cases |

## Build and install

Requires Android 7.0 (API 24) or later. Open this directory in Android Studio,
then build and run the app on an emulator. To build from the command line with
the Android SDK configured:

```bash
./gradlew assembleDebug
adb -s <emulator-serial> install -r app/build/outputs/apk/debug/app-debug.apk
```

## Use with noxen

In noxen's **Home** tab, select the device and spawn `dev.noxen.playground`.
Open a scenario in the app to generate calls.

See the [Playground guide](https://frankheat.github.io/noxen-docs/noxen-playground/)
for scenario instructions.

## License

[MIT](LICENSE).
