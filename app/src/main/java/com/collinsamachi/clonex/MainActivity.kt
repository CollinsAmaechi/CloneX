package com.collinsamachi.clonex

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.collinsamachi.clonex.admin.CloneXAdminReceiver
import com.collinsamachi.clonex.data.AppRepository
import com.collinsamachi.clonex.data.InstalledApp

private val Ink = Color(0xFF101820)
private val Panel = Color(0xFF1C2A35)
private val Mint = Color(0xFF20C997)
private val Muted = Color(0xFFA9BAC5)
private const val REQUEST_MANAGED_PROFILE = 4102

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val manager = getSystemService(DevicePolicyManager::class.java)
        val hasManagedUsers = packageManager.hasSystemFeature(PackageManager.FEATURE_MANAGED_USERS)
        val provisioningAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            manager.isProvisioningAllowed(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE)

        val apps = AppRepository(this).getLaunchableApps()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Mint, onPrimary = Ink, background = Ink, surface = Panel,
                onSurface = Color.White, secondary = Muted
            )) {
                CloneXScreen(
                    apps = apps,
                    isProfileOwner = manager.isProfileOwnerApp(packageName),
                    canProvision = hasManagedUsers && provisioningAllowed,
                    onCreateProfile = { selected -> provisionWorkProfile(selected) }
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun provisionWorkProfile(selectedPackages: List<String>) {
        val manager = getSystemService(DevicePolicyManager::class.java)

        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_MANAGED_USERS)) {
            Toast.makeText(this, "This device does not support Android work profiles.", Toast.LENGTH_LONG).show()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            !manager.isProvisioningAllowed(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE)
        ) {
            Toast.makeText(this, "Android currently blocks work-profile setup. Check whether a work profile already exists or device policy restricts it.", Toast.LENGTH_LONG).show()
            return
        }

        val admin = ComponentName(this, CloneXAdminReceiver::class.java)
        val adminExtras = PersistableBundle().apply {
            putStringArray(CloneXAdminReceiver.EXTRA_SELECTED_PACKAGES, selectedPackages.toTypedArray())
        }
        val intent = Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE).apply {
            putExtra(
                DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME,
                admin.flattenToString()
            )
            putExtra(DevicePolicyManager.EXTRA_PROVISIONING_ADMIN_EXTRAS_BUNDLE, adminExtras)
        }

        if (intent.resolveActivity(packageManager) == null) {
            Toast.makeText(this, "Android work-profile setup is not available on this device.", Toast.LENGTH_LONG).show()
            return
        }

        try {
            startActivityForResult(intent, REQUEST_MANAGED_PROFILE)
        } catch (error: Exception) {
            Toast.makeText(this, "Could not start work-profile setup: ${error.localizedMessage ?: error.javaClass.simpleName}", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Deprecated in Android, retained for the managed-profile result callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_MANAGED_PROFILE) {
            val message = if (resultCode == Activity.RESULT_OK) {
                "Android completed the work-profile setup step."
            } else {
                "Android cancelled or rejected work-profile setup. Check device support, existing work profiles, and device restrictions."
            }
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CloneXScreen(
    apps: List<InstalledApp>,
    isProfileOwner: Boolean,
    canProvision: Boolean,
    onCreateProfile: (List<String>) -> Unit
) {
    val selected = remember { mutableStateListOf<String>() }
    var search by remember { mutableStateOf("") }
    val visibleApps = apps.filter {
        it.label.contains(search, ignoreCase = true) ||
            it.packageName.contains(search, ignoreCase = true)
    }

    Surface(Modifier.fillMaxSize(), color = Ink) {
        Column(
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(46.dp).background(Mint, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Ink)
                }
                Column {
                    Text("CloneX", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("SEPARATE APPS. SEPARATE DATA.", fontSize = 10.sp, color = Muted, letterSpacing = 1.sp)
                }
            }

            Spacer(Modifier.height(20.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(Modifier.padding(17.dp)) {
                    Text(
                        if (isProfileOwner) "WORK PROFILE ACTIVE" else "YOUR CLONE SPACE",
                        color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (isProfileOwner) "CloneX is running in the work profile"
                        else "Choose apps to create separate copies",
                        color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (isProfileOwner) "This is the isolated profile instance."
                        else "Select apps below. Android creates a separate work profile; it does not duplicate app data automatically.",
                        color = Muted, fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, null, tint = Mint, modifier = Modifier.size(17.dp))
                        Text("  Android-managed isolation", color = Muted, fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Installed apps", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text("${selected.size} selected", color = Mint, fontSize = 12.sp)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search apps", color = Muted) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) },
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(12.dp))

            if (visibleApps.isEmpty()) {
                Text(
                    if (apps.isEmpty()) "No launchable apps were found." else "No apps match your search.",
                    color = Muted,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 30.dp),
                    textAlign = TextAlign.Center
                )
            } else {
                // Four equal columns. The outer page owns scrolling, including the app grid.
                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    maxItemsInEachRow = 4,
                    horizontalArrangement = Arrangement.Start,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    visibleApps.forEach { app ->
                        AppTile(
                            app = app,
                            checked = app.packageName in selected,
                            onToggle = {
                                if (app.packageName in selected) selected.remove(app.packageName)
                                else selected.add(app.packageName)
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { onCreateProfile(selected.toList()) },
                enabled = selected.isNotEmpty() && !isProfileOwner && canProvision,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Mint,
                    contentColor = Ink,
                    disabledContainerColor = Panel,
                    disabledContentColor = Muted
                )
            ) {
                Text(
                    when {
                        isProfileOwner -> "Already in work profile"
                        !canProvision -> "Work profile unavailable on this device"
                        else -> "Create separate copies (${selected.size})"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun AppTile(app: InstalledApp, checked: Boolean, onToggle: () -> Unit) {
    val iconBitmap = remember(app.packageName) {
        app.icon.toBitmap(width = 112, height = 112).asImageBitmap()
    }
    Column(
        modifier = Modifier.fillMaxWidth(0.25f)
            .clickable(onClick = onToggle)
            .background(
                if (checked) Color(0xFF24483F) else Panel,
                RoundedCornerShape(13.dp)
            )
            .padding(horizontal = 3.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Image(
                bitmap = iconBitmap,
                contentDescription = app.label,
                modifier = Modifier.size(48.dp),
                contentScale = ContentScale.Fit
            )
            if (checked) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = Mint,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            app.label,
            color = Color.White,
            fontSize = 10.sp,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            lineHeight = 12.sp
        )
    }
}
