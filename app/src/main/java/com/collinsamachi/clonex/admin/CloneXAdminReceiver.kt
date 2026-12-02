package com.collinsamachi.clonex.admin

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PersistableBundle
import android.util.Log

class CloneXAdminReceiver : DeviceAdminReceiver() {
    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
        super.onProfileProvisioningComplete(context, intent)

        val manager = context.getSystemService(DevicePolicyManager::class.java)
        val admin = ComponentName(context, CloneXAdminReceiver::class.java)

        try {
            manager.setProfileName(admin, "CloneX")
            manager.setProfileEnabled(admin)

            val extras: PersistableBundle? =
                intent.getPersistableBundleExtra(DevicePolicyManager.EXTRA_PROVISIONING_ADMIN_EXTRAS_BUNDLE)
            val packages = extras?.getStringArray(EXTRA_SELECTED_PACKAGES).orEmpty()
            val installed = mutableListOf<String>()
            val failed = mutableListOf<String>()

            packages.forEach { packageName ->
                try {
                    if (manager.installExistingPackage(admin, packageName)) {
                        installed += packageName
                    } else {
                        failed += packageName
                        Log.w(TAG, "Package was not installed in work profile: $packageName")
                    }
                } catch (error: Exception) {
                    failed += packageName
                    Log.w(TAG, "Could not install $packageName in work profile", error)
                }
            }

            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putStringSet(KEY_INSTALLED, installed.toSet())
                .putStringSet(KEY_FAILED, failed.toSet())
                .apply()

            Log.i(TAG, "Profile setup finished. Installed=${installed.size}, failed=${failed.size}")
        } catch (error: Exception) {
            Log.e(TAG, "Work profile setup did not complete", error)
        }
    }

    companion object {
        const val EXTRA_SELECTED_PACKAGES = "com.collinsamachi.clonex.SELECTED_PACKAGES"
        const val PREFS = "clonex_profile_state"
        const val KEY_INSTALLED = "installed_packages"
        const val KEY_FAILED = "failed_packages"
        private const val TAG = "CloneXAdmin"
    }
}
