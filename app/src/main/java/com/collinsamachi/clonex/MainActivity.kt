package com.collinsamachi.clonex

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.collinsamachi.clonex.admin.CloneXAdminReceiver
import com.collinsamachi.clonex.data.AppRepository
import com.collinsamachi.clonex.data.InstalledApp

private val Ink = Color(0xFF101820)
private val Panel = Color(0xFF1C2A35)
private val Mint = Color(0xFF20C997)
private val Muted = Color(0xFFA9BAC5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val apps = AppRepository(this).getLaunchableApps()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Mint, onPrimary = Ink, background = Ink, surface = Panel,
                onSurface = Color.White, secondary = Muted
            )) {
                CloneXScreen(
                    apps = apps,
                    isProfileOwner = getSystemService(DevicePolicyManager::class.java).isProfileOwnerApp(packageName),
                    onCreateProfile = { selected -> provisionWorkProfile(selected) }
                )
            }
        }
    }

    private fun provisionWorkProfile(selectedPackages: List<String>) {
        val manager = getSystemService(DevicePolicyManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            !manager.isProvisioningAllowed(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE)
        ) {
            Toast.makeText(this, "Work-profile provisioning is unavailable on this device right now.", Toast.LENGTH_LONG).show()
            return
        }
        val admin = ComponentName(this, CloneXAdminReceiver::class.java)
        val extras = Bundle().apply {
            putStringArrayList(CloneXAdminReceiver.EXTRA_SELECTED_PACKAGES, ArrayList(selectedPackages))
        }
        val intent = Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE).apply {
            putExtra(DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME, admin)
            putExtra(DevicePolicyManager.EXTRA_PROVISIONING_ADMIN_EXTRAS_BUNDLE, extras)
        }
        try {
            startActivity(intent)
        } catch (error: Exception) {
            Toast.makeText(this, "Android could not start work-profile setup: ${error.message}", Toast.LENGTH_LONG).show()
        }
    }
}

@Composable
private fun CloneXScreen(
    apps: List<InstalledApp>,
    isProfileOwner: Boolean,
    onCreateProfile: (List<String>) -> Unit
) {
    val selected = remember { mutableStateListOf<String>() }
    var search by remember { mutableStateOf("") }
    val visibleApps = apps.filter {
        it.label.contains(search, ignoreCase = true) || it.packageName.contains(search, ignoreCase = true)
    }
    Surface(Modifier.fillMaxSize(), color = Ink) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(28.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(46.dp).background(Mint, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Ink)
                }
                Column {
                    Text("CloneX", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("SEPARATE APPS. SEPARATE DATA.", fontSize = 10.sp, color = Muted, letterSpacing = 1.sp)
                }
            }
            Spacer(Modifier.height(24.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text(if (isProfileOwner) "WORK PROFILE ACTIVE" else "YOUR CLONE SPACE", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(if (isProfileOwner) "CloneX is running in the work profile" else "Choose apps to create separate copies", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(if (isProfileOwner) "This is the isolated profile instance. Your selected apps are installed separately here." else "Select apps below. Android will ask you to create a managed work profile.", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(14.dp))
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
                value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(),
                singleLine = true, placeholder = { Text("Search apps", color = Muted) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) }, shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(8.dp))
            if (apps.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No launchable apps were found.", color = Muted)
                }
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(visibleApps, key = { it.packageName }) { app ->
                        AppRow(app, app.packageName in selected) {
                            if (app.packageName in selected) selected.remove(app.packageName) else selected.add(app.packageName)
                        }
                    }
                }
            }
            Button(
                onClick = { onCreateProfile(selected.toList()) },
                enabled = selected.isNotEmpty() && !isProfileOwner,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = Ink, disabledContainerColor = Panel, disabledContentColor = Muted)
            ) {
                Text(if (isProfileOwner) "Already in work profile" else "Create separate copies (${selected.size})", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun AppRow(app: InstalledApp, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(38.dp).background(Color(0xFF263844), CircleShape), contentAlignment = Alignment.Center) {
            Text(app.label.take(1).uppercase(), color = Mint, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Column(Modifier.weight(1f).padding(start = 11.dp)) {
            Text(app.label, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text(app.packageName, color = Muted, fontSize = 10.sp, maxLines = 1)
        }
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
    }
}
