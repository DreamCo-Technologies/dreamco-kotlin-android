# dreamco-kotlin-android

Kotlin/Android client platform engineering for the DreamCo engineering network.

## Working vertical slice

This repository contains a Kotlin/JVM Buddy client contract with HMAC-SHA256 envelope signing/verification and an Android model preflight that checks API level, available memory, storage, and verified device metadata. It does not access Android hardware APIs, install models, or execute inference.

## Development

```bash
gradle test
```

A production Android application still requires a real Android application module, device/emulator tests, permission review, Play policy review, and deployment evidence. This PR creates the tested shared client core first.
