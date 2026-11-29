# CloneX

CloneX is an Android managed-work-profile app-cloning prototype. It uses Android Enterprise's managed-profile provisioning flow to install selected already-installed packages into a separate Android user/profile, where each app receives separate private app data.

## Requirements

- Android 9.0 (API 28) or newer
- A device/ROM that supports managed-profile provisioning
- JDK 17 and Gradle 8.9

## Build

```bash
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Download a CI build

Every push to `main`, pull request targeting `main`, or version tag matching `v*` triggers the Android build workflow. When the workflow succeeds, download the `CloneX-debug-apk` artifact from that run's **Actions → Artifacts** section. Artifacts are retained for 30 days.

GitHub Releases are not currently published automatically. The CI workflow is intentionally kept focused on building and verifying the APK.

## Current implementation

- Compose-based app selection UI
- Enumerates launchable apps visible to the personal profile
- Requests Android managed-work-profile provisioning
- Passes selected package names to the profile-owner receiver
- Calls `DevicePolicyManager.installExistingPackage()` from the newly provisioned profile owner
- Stores per-package install success/failure results inside the work profile
- GitHub Actions build, APK verification, and artifact upload

## Important limitations

- This is an early device-test build, not a universal cloner. OEM firmware may disable or restrict managed-profile provisioning.
- Only apps already installed on the device and permitted by Android can be installed into the work profile.
- The user must approve Android's system provisioning flow. The app cannot silently create profiles or bypass device policy.
- Some apps intentionally block managed profiles, multi-instance use, or secondary installations.
- The current UI is the personal-profile controller. A later milestone will add work-profile inventory, per-app install result display, launch/manage actions and robust cross-profile state synchronization.
- `QUERY_ALL_PACKAGES` is used for local sideload/testing app discovery. Google Play distribution requires a permitted use case and Play policy review.

## Package

`com.collinsamachi.clonex`
