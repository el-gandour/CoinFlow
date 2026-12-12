package com.example.coinflow

import android.Manifest
import android.app.Activity
import android.app.TimePickerDialog
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// 21, 5 -> "9:05 PM"
fun timeText(hour: Int, minute: Int): String {
    val h = if (hour % 12 == 0) 12 else hour % 12
    return h.toString() + ":" + (if (minute < 10) "0" else "") + minute + (if (hour < 12) " AM" else " PM")
}

val CurrencyList = listOf("EGP", "USD", "EUR", "SAR", "AED", "GBP")

@Composable
fun SettingsScreen(store: Store, onEditProfile: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current

    var showAllowance by remember { mutableStateOf(false) }
    var showCurrency by remember { mutableStateOf(false) }

    // switches the reminder on and sets the 9 PM alarm
    fun turnOnReminder() {
        store.updateReminder(true)
        Reminder.schedule(context, store.reminderHour, store.reminderMinute)
    }

    // shows the phone's own "Allow Coin Flow to send you notifications?" window
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            turnOnReminder()
        } else {
            store.updateReminder(false)
            val activity = context.findActivity()
            val canAskAgain = activity != null &&
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
            if (canAskAgain) {
                Toast.makeText(context, "Allow notifications to get the daily reminder.", Toast.LENGTH_LONG).show()
            } else {
                // the phone will not show its window again: open the notification settings of the app
                Toast.makeText(context, "Turn on notifications for Coin Flow, then switch the reminder on again.", Toast.LENGTH_LONG).show()
                openNotificationSettings(context)
            }
        }
    }

    // opens the "save file" screen, then we write the CSV file into it
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { it.write(store.exportCsv().toByteArray()) }
            Toast.makeText(context, "Exported. Open the file with Excel.", Toast.LENGTH_LONG).show()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 16.dp)
    ) {
        Text("Settings", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        // profile card
        CardBox(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(store, 52.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(store.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Student account", color = p.subText, fontSize = 13.sp)
                }
                ActionButton("Edit", p.accent, p.card, Modifier.width(76.dp)) { onEditProfile() }
            }
        }

        // money
        SettingsTitle("MONEY")
        CardBox(Modifier.fillMaxWidth(), padding = 0.dp) {
            SettingRow("Monthly allowance", fmtShort(store.allowance, store.currency) + "  ›") { showAllowance = true }
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
            SettingRow("Currency", store.currency + "  ›") { showCurrency = true }
        }

        // preferences
        SettingsTitle("PREFERENCES")
        CardBox(Modifier.fillMaxWidth(), padding = 0.dp) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Daily reminder", fontSize = 17.sp, fontWeight = FontWeight.Medium)
                    Text("Add today's expenses", color = p.subText, fontSize = 13.sp)
                }
                AppSwitch(store.reminderOn) { on ->
                    if (on) {
                        val needsPermission = Build.VERSION.SDK_INT >= 33 &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        if (needsPermission) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            turnOnReminder()
                        }
                    } else {
                        store.updateReminder(false)
                        Reminder.cancel(context)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
            SettingRow("Reminder time", timeText(store.reminderHour, store.reminderMinute) + "  ›") {
                // the phone's own clock window
                TimePickerDialog(
                    context,
                    { _, h, m ->
                        store.updateReminderTime(h, m)
                        if (store.reminderOn) Reminder.schedule(context, h, m)
                    },
                    store.reminderHour, store.reminderMinute, false
                ).show()
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Dark mode", fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                AppSwitch(store.darkMode) { store.updateDarkMode(it) }
            }
        }

        // data
        SettingsTitle("DATA")
        CardBox(Modifier.fillMaxWidth(), padding = 0.dp) {
            SettingRow("Export to Excel", "⬇") { exportLauncher.launch("coinflow.csv") }
        }
    }

    // ----- dialog: monthly allowance -----
    if (showAllowance) {
        var text by remember { mutableStateOf(plain(store.allowance)) }
        AppDialog(
            title = "Monthly allowance",
            onDismiss = { showAllowance = false },
            onConfirm = {
                val v = cents(text)
                if (v != null && v >= 0) {
                    store.updateAllowance(v)
                    showAllowance = false
                }
            }
        ) {
            AppField(text, { text = it }, "Amount", number = true)
        }
    }

    // ----- dialog: currency -----
    if (showCurrency) {
        AppDialog(
            title = "Currency",
            confirmText = "Close",
            onDismiss = { showCurrency = false },
            onConfirm = { showCurrency = false }
        ) {
            for (c in CurrencyList) {
                val selected = c == store.currency
                Text(
                    (if (selected) "●  " else "○  ") + c,
                    color = if (selected) p.accent else p.text,
                    fontSize = 18.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { store.updateCurrency(c); showCurrency = false }
                        .padding(vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
fun SettingsTitle(text: String) {
    val p = LocalPalette.current
    Text(text, color = p.subText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp, start = 4.dp))
}

@Composable
fun SettingRow(title: String, value: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Text(value, color = p.subText, fontSize = 15.sp)
    }
}

@Composable
fun AppSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = p.onAccent,
            checkedTrackColor = p.accent,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = p.subText,
            uncheckedTrackColor = p.track,
            uncheckedBorderColor = Color.Transparent
        )
    )
}

// finds the Activity inside a Context
fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

// opens the phone's notification settings for this app
fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}