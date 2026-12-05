# Build Your Runtime

## 1. Choose stable identities

Change these before publishing:

- `namespace` and `applicationId` in `app/build.gradle.kts`;
- Kotlin package and source directories;
- provider ID, name, and version in `AndroidManifest.xml` and `SampleRuntimeService.kt`;
- Marketplace fields in `catalog-entry.example.json`.

Use a provider ID you control, such as `io.example.linkora.runtime.go`. Package IDs and provider IDs are permanent identities, not display labels.

## 2. Declare capabilities

`top.linkora.provider.PROVIDES` is a comma-separated set of opaque capability IDs. Prefer names you control, for example `io.example.go.execute.v1`. Do not ask Linkora Core to add your language to an enum.

Keep manifest metadata and `descriptor()` identical. Linkora rejects disagreement.

## 3. Implement execution

Replace the sample HTTP server in `SampleRuntimeService`. The preview methods are:

- `execute(request)`: validate a bounded request and start a session;
- `status(sessionId)`: return structured state;
- `stop(sessionId)`: stop idempotently and release resources.

Return protocol data, not Android filesystem paths. Validate all IDs, sizes, ports, archive entries, and arguments. Never pass untrusted input to a shell command.

## 4. Preserve data

`filesDir` survives process restarts and APK updates but is deleted when the runtime is uninstalled. For databases, worlds, and other mutable projects:

- make writes crash-consistent;
- expose explicit import, export, and backup operations;
- warn before uninstall or destructive reset;
- separate canonical data from disposable caches;
- never rely on Linkora Core being able to read your private directory.

## 5. Secure Binder calls

Every AIDL transaction calls `LinkoraHostVerifier.enforce()`. Debug builds allow the local sample Linkora package names without a signer pin. Release builds accept any caller package whose certificate matches `linkora_host_signer_sha256`; no production package allowlist is compiled into the provider.

Do not remove this check. Android permissions granted to your APK remain usable outside Linkora, so request only what the runtime needs.

## 6. Long-running workloads

This starter intentionally uses a short-lived bound service. A production server may need a user-started foreground service with a visible notification. Android and OEM firmware can still stop it. Persist session intent, use bounded restart backoff, and describe availability as restartable rather than guaranteed always-on.

## 7. Test and publish

```bash
./gradlew :contract:testDebugUnitTest :app:lintDebug :app:assembleRelease
apksigner verify --print-certs app/build/outputs/apk/release/app-release-unsigned.apk
sha256sum app/build/outputs/apk/release/app-release-unsigned.apk
```

Sign releases with a stable private key, publish source and APK in GitHub Releases, then update the catalog entry with the exact package, version, APK digest, signer digest, size, source URL, license, capabilities, and Android permissions. Submission approval does not make a community runtime official.

