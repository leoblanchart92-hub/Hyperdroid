# Hyperdroid

Hyperdroid is an Android-hosted virtualization research project. Its long-term goal is to explore running independent ARM64 Android guest systems on an Android phone.

## Current prototype

Version 0.1.0 is an interface and host-device diagnostic prototype:
- Native Android app built with Kotlin and Jetpack Compose.
- Host device, Android version, RAM and SoC information.
- Basic root-indicator check (not a definitive root detector).
- Initial system catalogue for AOSP and vendor Android distributions.
- GitHub Actions workflow builds a debug APK on every push to main.

**Important:** this prototype does not boot a guest OS yet. The HONOR 600's ability to run a hardware-accelerated guest VM has not been verified. Android Virtualization Framework (AVF) support depends on device firmware and hypervisor configuration; ARM64 alone does not guarantee availability.

## Planned milestones

1. Validate host capabilities (KVM/AVF availability, firmware restrictions, memory headroom).
2. Boot a minimal ARM64 AOSP/Linux guest using a supported virtualization backend.
3. Add guest storage, lifecycle controls and display/input integration.
4. Investigate vendor ROM compatibility. MagicOS, ColorOS, HyperOS and One UI images are device-specific and may require proprietary firmware, drivers and licensing.

## Build

Open the project in Android Studio or run:

```bash
gradle assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
