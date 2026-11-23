# noxen playground

`noxen playground` is the Android target app used to validate noxen during local
development and testing.

The app intentionally exposes buttons that exercise common Android communication
surfaces:

![noxen playground app](assets/screenshots/app.png)

- Activity launch and result flows
- BroadcastReceiver and ordered broadcast flows
- Three separate broadcast permission examples: protected receiver, recipient
  permission, and both constraints. `Receiver2` requires senders to hold
  `dev.noxen.playground.permission.SEND_TO_RECEIVER`; the permission argument passed
  to `sendBroadcast` requires recipients to hold
  `dev.noxen.playground.permission.RECEIVE_BROADCAST`. Both are signature permissions
  declared and requested by the playground. These same-app examples demonstrate
  configuration and capture, not rejection of unauthorized external apps.
- Service and bindService flows
- PendingIntent creation paths
- Concurrent broadcasts from multiple threads
- Explicit and implicit attack-surface examples
- **Provider requests** for queries and Cursor responses, MIME types, file reads
  and write operations. [View the provider scenarios](https://frankheat.github.io/noxen-docs/noxen-playground/#try-provider-requests).
- **Security scenarios** for provider metadata used as a filename, an exported
  provider accepting SQL fragments, a nested Intent relay, and a broadcast relay.
  Each case has an observable effect or a control path. The screen can copy
  requests into noxen Sender; use an ordinary installed app as Sender for tests
  that depend on a separate caller UID. No additional test APK is required.

For the Intent and broadcast cases, a direct call to the internal component must
be tested from an ordinary app UID. `adb shell` is privileged and can reach some
non-exported components, so it is not a reliable negative control. Android 16
may block an unsafe nested Intent launch; the Playground leaves that protection
enabled. The SQL comparison endpoint is
`content://dev.noxen.playground.open/notes-safe`.

## Build and run with noxen

Build the app:

```bash
./gradlew assembleDebug
```

Install it on a connected device, then launch noxen:

```bash
noxen
```

From the Home tab, select the device, choose **Spawn** mode, and select package
`dev.noxen.playground`. If the app is already running, use **Attach
(app name)** with `noxen playground`.

## Android Studio

Open this directory directly:

```text
noxen-playground/
```

## App identity

- App label: `noxen playground`
- Package: `dev.noxen.playground`

## License

`noxen playground` is released under the [MIT License](LICENSE).
