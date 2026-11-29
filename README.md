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

## Publish a GitHub Release

To publish the initial `v1.0.0` release, the repository's release workflow builds the APK and creates the tag and GitHub Release automatically. Later releases can be triggered by pushing a new version tag:

```bash
git tag v1.0.0
git push origin v1.0.0
```

The workflow creates a release with generated release notes and attaches `CloneX-v1.0.0-debug.apk` (with the version matching the tag). Releases are published from version tags matching `v*`.

## Current implementation

- Compose-based app selection UI
- Enumerates launchable apps visible to the personal profile
- Requests Android managed work-profile provisioning
- Passes selected package names to the profile-owner receiver
- Calls `DevicePolicyManager.installExistingPackage()` from the newly provisioned profile owner
- Stores per-package install success/failure results inside the work profile
- GitHub Actions debug APK build and tag-based GitHub Release publishing

## Important limitations

- This is an early device-test build, not a universal cloner. OEM firmware may disable or restrict managed-profile provisioning.
- Only apps already installed on the device and permitted by Android can be installed into the work profile.
- The user must approve Android's system provisioning flow. The app cannot silently create profiles or bypass device policy.
- Some apps intentionally block managed profiles, multi-instance use, or secondary installations.
- The current UI is the personal-profile controller. A later milestone will add work-profile inventory, per-app install result display, launch/manage actions and robust cross-profile state synchronization.
- `QUERY_ALL_PACKAGES` is used for local sideload/testing app discovery. Google Play distribution requires a permitted use case and Play policy review.

## Package

`com.collinsamachi.clonex`
