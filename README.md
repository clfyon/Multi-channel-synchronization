# Multi-channel-synchronization

Android phone and Wear OS data collection app for synchronized phone, watch, Raspberry Pi radar, and AR glasses experiments.

## APK

The latest debug APK is included at:

```text
apk/mobile-debug.apk
```

## Usage

1. Install the `mobile` app on the phone and the `wear` app on the watch.
2. Start the Raspberry Pi radar-only server and RayNeo AR glasses collector.
3. Open the phone app and enter the Watch, Pi, and AR glasses IP addresses.
4. Tap the connect button and confirm all three devices are connected.
5. Tap `Start Recording` to start synchronized collection.
6. Long-press/stop recording to stop all connected collectors.

## Notes

- Pi default IP in the current layout: `192.168.43.193`.
- RayNeo AR glasses default IP in the current layout: `192.168.43.186`.
- Phone sync metadata is saved in the generated `SyncMeta.csv`.
