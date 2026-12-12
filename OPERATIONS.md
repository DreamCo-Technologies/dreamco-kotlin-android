# Operations

## Purpose
Kotlin/JVM BuddyEnvelope cryptographic contracts, approval-only Android resource preflight, and non-actuating device launch policy.

## Local validation
Requires JDK 17 and Gradle:

```bash
gradle test
```

## Runtime and safety boundaries
- This repository is a specialist library, not the central Buddy orchestrator.
- Buddy discovery reads `.dreamco/capability.json`; discovery must not execute repository code.
- Device snapshots must be independently verified; an OS-supplied or caller-supplied snapshot is not automatically trusted.
- Policy evaluation returns ALLOW, DEFER, or BLOCK and never starts a workload.
- No Android hardware APIs, permission grants, device setting changes, model installation, inference, network dispatch, or app deployment are enabled.
- CI is validation-only.

## Release checklist
1. Exact-head Gradle/Kotlin CI and Buddy intake checks pass.
2. Domain owner reviews cryptographic, device-verification, and privacy boundaries.
3. Android app-module, emulator/device, permission, and Play-policy validation are separately approved and evidenced before release.
4. The central Dreamcobots registry pins the approved immutable commit SHA.

## Buddy capability manifest
`.dreamco/capability.json` describes implemented but runtime-unverified Kotlin/JVM contracts and pure policy evaluation. It does not certify Android hardware or authorize workload execution.
