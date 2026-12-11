# dreamco-kotlin-android

Kotlin/Android client platform engineering for the DreamCo engineering network.

## Working vertical slice

This repository contains a Kotlin/JVM Buddy client contract with HMAC-SHA256 envelope signing/verification and an Android model preflight that checks API level, available memory, storage, and verified device metadata. It does not access Android hardware APIs, install models, or execute inference.

## Development

```bash
gradle test
```

A production Android application still requires a real Android application module, device/emulator tests, permission review, Play policy review, and deployment evidence. This PR creates the tested shared client core first.


## Hardened envelope and Android device policy

The Buddy envelope verifier requires a 32-byte HMAC key, an exact repository match, bounded task/objective/input fields, and an RFC3339 timestamp within the freshness window. Signature comparison is constant-time.

The pure Android policy evaluates API level, verified resource snapshots, battery, thermal state, and power-save mode. It returns ALLOW, DEFER, or BLOCK; it never starts a workload. Real Android hardware collection, an Android application module, emulator/device testing, permission review, Play policy review, and deployment evidence remain separate work.
