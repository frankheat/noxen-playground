# noxen playground

`noxen playground` is the Android target app used to validate noxen during local
development and testing.

The home screen separates **App workflows**, which behave like ordinary app tasks,
from component examples grouped under Activities, Broadcasts, Services,
PendingIntents, and Providers. The component examples exercise these Android
communication surfaces:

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
- **App workflows** presents ordinary document, notes, invitation, and status
  workflows. Run them while observing the app with noxen, then investigate the
  operations they perform. The app shows results without prescribing a test.
  No additional test APK is required.

## Build and run with noxen

Build the app:

```bash
./gradlew assembleDebug
```

Install it on a connected device, then launch noxen:

```bash
noxen
```

From noxen's Home tab, select the device, choose **Spawn** mode, and select package
`dev.noxen.playground`. If the app is already running, use **Attach
(app name)** with `noxen playground`. In the app, select a component category
to run a specific API example, or open **App workflows** to explore the app's
normal tasks.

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
