# Linkora Runtime Starter

A minimal Android starter for an independently installed Linkora runtime. It is based on the modular-platform proof of concept tested on a physical Android 12 device.

This repository demonstrates:

- discovery through `top.linkora.runtime.v2.BIND` without a package allowlist;
- a runtime service in its own APK, UID, process, and private storage;
- opaque capabilities instead of a hardcoded language enum;
- runtime-owned persistent project data with no duplicate core copy;
- host-brokered execution, status, and stop calls over a small AIDL boundary;
- caller package and signing-certificate checks.

> [!WARNING]
> Contract v2 is a preview. Linkora can discover this provider today, and the generic execution path has passed the isolated QA POC, but production project execution has not migrated to v2. Expect contract changes before the SDK is frozen.

## Marketplace listing

This repository is a development starter, not the Marketplace catalog. Keep
your source and releases here, then submit the module manifest to the public
[Linkora Module Registry](https://github.com/x1n-Q/linkora-module-registry).
After the registry pull request is approved and merged, Linkora Marketplace
will list the runtime as Community without requiring a Linkora Mobile code
change. The Community warning remains visible to users.
Add the optional `iconUrl` from `catalog-entry.example.json` to show your own
square PNG, JPEG, or WebP logo in Marketplace and on the installed-module shelf.
Host it at a stable HTTPS URL in your source repository.

## Quick start

Requirements: JDK 17 and Android SDK 37.

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell monkey -p dev.example.linkora.runtime.sample \
  -c android.intent.category.LAUNCHER 1
```

Open Linkora Marketplace, then check **Installed**. The sample advertises `sample.http.execute` and serves a runtime-owned text project over IPv4 loopback when a compatible Linkora QA host executes it.

Before distributing a fork, read [DEVELOPMENT.md](DEVELOPMENT.md) and change every `dev.example` or `community.sample` identity.

## Repository layout

- `app/`: independently installed sample runtime APK.
- `contract/`: the small preview Android transport contract vendored for reproducible builds.
- `catalog-entry.example.json`: unpublished Marketplace listing template.

The contract module is not a runtime implementation. When Linkora publishes a versioned SDK artifact, replace this vendored preview with that artifact.

## Important boundaries

- Do not load runtime code into Linkora Core.
- Keep canonical runtime data in your APK's private storage or another declared storage provider.
- Do not assume a separate process inside one APK creates a separate UID.
- A bound service is not persistent hosting. Long-running workloads need a user-started foreground service and must survive process death.
- Never put credentials, signing keys, or private catalog keys in this repository.

Licensed under the [MIT License](LICENSE).

