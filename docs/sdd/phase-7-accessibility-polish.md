# Phase 7: Accessibility and Polish

> **Historical document.** This is part of DoseCue's original design, written before the app was split into modules. Paths, names and code here may no longer match the code. See [the index](README.md) for what changed.

## 1. Phase Overview

**Goal:** Audit and fix all screens for accessibility (touch targets, contrast, TalkBack), verify dark mode, handle edge cases, add micro-animations, and ensure graceful permission-denied flows.

**Prerequisites:** Phase 0-6 complete (all screens implemented and functional).

**Deliverables:**
- All interactive elements meet minimum 48dp touch targets
- WCAG AA contrast compliance (4.5:1 for text, 3:1 for large text)
- `contentDescription` on all icons and non-text elements
- Dark mode verified on every screen
- Edge case handling (midnight rollover, timezone change, no meds, Doze mode)
- Permission denied UI flows
- Micro-animations on key interactions (TAKEN checkmark)
- Empty state designs for all screens
- Timezone change broadcast receiver

---

## 2. Dependencies and Build Changes

No new external dependencies. All required animation APIs are included in Compose Foundation/Material3.

---

## 3. File Manifest

All source files under `app/app/src/main/java/com/ip/dosecue/`.

| File Path | Action | Purpose |
|---|---|---|
| `ui/action/MedicationActionScreen.kt` | MODIFY | Add TAKEN checkmark animation |
| `ui/dashboard/DashboardScreen.kt` | MODIFY | Add animateContentSize to sections, fix touch targets |
| `ui/history/HistoryScreen.kt` | MODIFY | Fix touch targets on bar chart, add contentDescriptions |
| `ui/settings/SettingsScreen.kt` | MODIFY | Fix touch targets on settings rows, add permission prompt |
| `ui/medication/AddEditMedicationScreen.kt` | MODIFY | Fix touch targets on time/frequency selectors |
| `ui/medication/MedicationListScreen.kt` | MODIFY | Fix touch targets on list items |
| `ui/onboarding/OnboardingScreen.kt` | MODIFY | Add contentDescription to buttons |
| `ui/components/BottomNavBar.kt` | MODIFY | Verify touch targets and contentDescriptions |
| `ui/components/DoseProgressBar.kt` | MODIFY | Add contentDescription for accessibility |
| `ui/components/PermissionPrompt.kt` | CREATE | Reusable composable for permission explanation dialogs |
| `ui/theme/Color.kt` | MODIFY | Verify dark mode color variants |
| `service/alarm/TimezoneChangeReceiver.kt` | CREATE | BroadcastReceiver for ACTION_TIMEZONE_CHANGED |
| `ui/navigation/DoseCueNavGraph.kt` | MODIFY | Add notification permission request on first launch |

---

## 4. Touch Target Audit

Every interactive element must have a minimum touch target of 48dp x 48dp. The following is an exhaustive list of elements to verify and fix.

### 4.1 Screens and Elements

| Screen | Element | Current Size | Required Fix |
|---|---|---|---|
| OnboardingScreen | "Add First Medication" button | 56dp height, full width | OK |
| OnboardingScreen | "Skip for Now" text button | Default | Add `Modifier.height(48.dp)` |
| AddEditMedicationScreen | Save button | 56dp | OK |
| AddEditMedicationScreen | FilterChip (dosage presets) | Default ~32dp | Add `Modifier.heightIn(min = 48.dp)` to FlowRow items |
| AddEditMedicationScreen | FilterChip (day of week) | Default ~32dp | Same fix as above |
| AddEditMedicationScreen | TimePickerButton | 48dp | OK |
| AddEditMedicationScreen | Remove time IconButton | 48dp default | OK |
| AddEditMedicationScreen | Frequency dropdown | Full width | OK |
| AddEditMedicationScreen | End date switch | Default | Verify height >= 48dp |
| MedicationListScreen | List item Card | >48dp (multi-line) | OK |
| MedicationListScreen | FAB | 56dp default | OK |
| DashboardScreen | "Mark as Taken" button | 48dp | OK |
| DashboardScreen | Due Soon card | >48dp | OK |
| MedicationActionScreen | TAKEN button | 64dp | OK |
| MedicationActionScreen | Skip button | 48dp | OK |
| MedicationActionScreen | Snooze button | 48dp | OK |
| HistoryScreen | Bar chart day column | ~36dp wide | Add `Modifier.widthIn(min = 48.dp)` per column |
| HistoryScreen | Dose log item | >48dp | OK |
| SettingsScreen | Settings row | Varies | Ensure `Modifier.heightIn(min = 48.dp)` on each row |
| SettingsScreen | Snooze FilterChip | ~32dp | Add `Modifier.heightIn(min = 48.dp)` |
| BottomNavBar | Nav items | Material3 default 48dp | OK |

### 4.2 Implementation Pattern

For elements that need touch target fixes:

```kotlin
// For FilterChips
FilterChip(
    // ... existing params ...
    modifier = Modifier.heightIn(min = 48.dp),
)

// For TextButtons that are too small
TextButton(
    onClick = onSkip,
    modifier = Modifier.height(48.dp),
) {
    Text("Skip for Now")
}

// For settings rows
Row(
    modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .clickable { ... }
        .padding(horizontal = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
) { ... }
```

---

## 5. Contrast Verification

### 5.1 Light Mode Pairs

| Text Element | Text Color | Background | Contrast Ratio | WCAG AA |
|---|---|---|---|---|
| Body text on background | Grey900 `#212121` | Grey50 `#FAFAFA` | 15.4:1 | Pass |
| Title on surface | Grey900 `#212121` | White `#FFFFFF` | 16.1:1 | Pass |
| Subtitle/secondary text | Grey700 `#616161` | White `#FFFFFF` | 5.9:1 | Pass |
| On-surface-variant text | Grey700 `#616161` | Grey50 `#FAFAFA` | 5.5:1 | Pass |
| Primary on primary-container | Teal900 `#00695C` | TealLight `#B2DFDB` | 4.6:1 | Pass |
| StatusTaken label | `#4CAF50` | White `#FFFFFF` | 3.0:1 | Fail (large text only) |
| Error text | `#EF5350` | White `#FFFFFF` | 3.9:1 | Pass (large text at 3:1) |

**Required fix for StatusTaken:**
- Use a darker green for text labels: `Color(0xFF2E7D32)` (Green 800) instead of `StatusTaken` when used as text color.
- Keep `StatusTaken` for progress bar fills and non-text indicators where contrast requirements are 3:1.

Add to `Color.kt`:

```kotlin
// Accessible text variants of status colors
val StatusTakenText = Color(0xFF2E7D32) // Green 800, 6.5:1 on white
val StatusOverdueText = Color(0xFFC62828) // Red 800, 6.2:1 on white
```

### 5.2 Dark Mode Pairs

| Text Element | Text Color | Background | Contrast Ratio | WCAG AA |
|---|---|---|---|---|
| Body text on background | Grey200 `#EEEEEE` | DarkBackground `#121212` | 14.5:1 | Pass |
| Title on surface | Grey200 `#EEEEEE` | DarkSurface `#1E1E1E` | 12.8:1 | Pass |
| On-surface-variant text | Grey400 `#BDBDBD` | DarkSurface `#1E1E1E` | 8.0:1 | Pass |
| Primary text | Teal200 `#80CBC4` | DarkBackground `#121212` | 8.6:1 | Pass |

Dark mode contrast is acceptable without changes.

---

## 6. Content Descriptions

### 6.1 Icons Requiring contentDescription

| Screen | Icon | contentDescription |
|---|---|---|
| AddEditMedicationScreen | Back arrow | "Navigate back" |
| AddEditMedicationScreen | Remove time (X) | "Remove reminder time" |
| AddEditMedicationScreen | Add time (+) | "Add reminder time" |
| MedicationListScreen | Back arrow | "Navigate back" |
| MedicationListScreen | FAB (+) | "Add medication" |
| MedicationListScreen | Delete icon (swipe bg) | "Delete medication" |
| MedicationActionScreen | Check icon in TAKEN button | null (decorative, button text provides meaning) |
| SettingsScreen | Arrow forward | "Open" |
| BottomNavBar | Home icon | "Home" (provided by label) |
| BottomNavBar | History icon | "History" (provided by label) |
| BottomNavBar | Settings icon | "Settings" (provided by label) |

### 6.2 Non-Text Elements

| Element | contentDescription |
|---|---|
| DoseProgressBar | "Daily progress: X of Y medications completed" |
| AdherenceBarChart (each bar) | "Monday: X of Y doses taken" (using semantics modifier) |
| StatusTaken checkmark in completed list | "Completed" |

### 6.3 Implementation Pattern

```kotlin
// For progress bar
Box(
    modifier = Modifier
        .semantics {
            contentDescription = "$completed of $total medications completed"
        }
        .fillMaxWidth()
        .height(12.dp)
        ...
)

// For bar chart columns
Column(
    modifier = Modifier
        .semantics {
            contentDescription = "${dayLabel}: ${summary.takenCount} of ${summary.totalCount} doses taken"
        }
        ...
)
```

---

## 7. Dark Mode Verification Checklist

Each screen must be manually verified in dark mode:

| Screen | Items to Check |
|---|---|
| OnboardingScreen | Text readable, button contrast, background correct |
| AddEditMedicationScreen | TextField borders visible, chips distinguishable, date/time pickers use system dark theme |
| MedicationListScreen | Card backgrounds distinct from screen background, swipe delete red visible |
| DashboardScreen | Section headers visible, card backgrounds differentiated, progress bar visible |
| MedicationActionScreen | TAKEN button green visible on dark background, text readable |
| HistoryScreen | Bar chart bars visible, stats text readable, expanded detail cards visible |
| SettingsScreen | Section headers visible, dividers visible, switch tracks visible |

**Theme changes for dark mode polish:**

The `DarkColorScheme` defined in Phase 0 should already handle most cases. Verify that `surfaceVariant` (`#2C2C2C`) is visually distinct from `surface` (`#1E1E1E`) and `background` (`#121212`).

---

## 8. Edge Case Handling

### 8.1 Edge Case Matrix

| Edge Case | Current Behavior | Required Fix |
|---|---|---|
| Midnight rollover while dashboard open | Dashboard shows stale data (today = yesterday) | Add `LaunchedEffect` that checks date periodically (every 60s) and reloads if date changed |
| Timezone changes mid-day | Alarms based on epoch millis; may fire at wrong wall-clock time | Add `TimezoneChangeReceiver` that calls `alarmScheduler.scheduleAllActiveAlarms()` |
| No medications configured | Dashboard shows empty state | Already handled in Phase 4 |
| Multiple meds at same time | Each gets separate card/notification | Already handled |
| Airplane mode | No impact (alarms are local) | No fix needed |
| Doze mode | `setExactAndAllowWhileIdle` handles this | No fix needed |
| App force-stopped | All alarms canceled by system | Add info note in Settings: "Force stopping the app may delay reminders until next reboot" |
| Low storage | Room may fail to write | Wrap Room operations in try-catch at repository level; show error snackbar |
| Screen rotation | Compose handles recomposition; ViewModel survives | No fix needed |

### 8.2 Midnight Rollover Fix

In `DashboardScreen.kt`, add periodic date checking:

```kotlin
@Composable
fun DashboardScreen(...) {
    val viewModel: DashboardViewModel = hiltViewModel()

    // Periodic date check for midnight rollover
    var lastCheckedDate by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000) // Check every 60 seconds
            val currentDate = LocalDate.now()
            if (currentDate != lastCheckedDate) {
                lastCheckedDate = currentDate
                viewModel.refreshForDate(currentDate)
            }
        }
    }
    // ... rest of the screen
}
```

Add to `DashboardViewModel`:

```kotlin
fun refreshForDate(date: LocalDate) {
    // Re-subscribe to the new date's dose logs
    // Implementation: update the internal date and re-create the combined flow
}
```

**Simpler alternative:** Since the ViewModel uses `LocalDate.now()` in init, navigating away from and back to the dashboard (e.g., switching tabs) will recreate the ViewModel with the correct date. Add a note that this is acceptable for v1.

### 8.3 TimezoneChangeReceiver

**File:** `service/alarm/TimezoneChangeReceiver.kt`

```kotlin
package com.ip.dosecue.service.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class TimezoneChangeReceiver : BroadcastReceiver() {

    @Inject lateinit var alarmScheduler: AlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_TIMEZONE_CHANGED ||
            intent.action == Intent.ACTION_TIME_CHANGED
        ) {
            alarmScheduler.scheduleAllActiveAlarms()
        }
    }
}
```

**Manifest addition** inside `<application>`:

```xml
        <receiver
            android:name=".service.alarm.TimezoneChangeReceiver"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.TIMEZONE_CHANGED" />
                <action android:name="android.intent.action.TIME_SET" />
            </intent-filter>
        </receiver>
```

---

## 9. Micro-Animations

### 9.1 TAKEN Checkmark Animation

On the `MedicationActionScreen`, when the user taps TAKEN, show a brief scale animation before navigating back.

```kotlin
@Composable
fun MedicationActionScreen(
    onNavigateBack: () -> Unit,
    viewModel: MedicationActionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showTakenAnimation by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (showTakenAnimation) 1.2f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        finishedListener = {
            if (showTakenAnimation) {
                onNavigateBack()
            }
        },
        label = "takenScale",
    )

    // Replace direct onTaken call with animation trigger
    val onTakenWithAnimation = {
        viewModel.onTaken()
        showTakenAnimation = true
    }

    // ... In the TAKEN button:
    Button(
        onClick = onTakenWithAnimation,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .scale(scale),
        colors = ButtonDefaults.buttonColors(containerColor = StatusTaken),
    ) {
        Icon(Icons.Default.Check, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("TAKEN", style = MaterialTheme.typography.headlineSmall)
    }
}
```

**Animation spec:**
- Scale: 1.0 -> 1.2 -> 1.0 (spring with medium bouncy damping)
- Duration: ~300ms total
- After animation completes: navigate back

### 9.2 Section Transitions on Dashboard

Add `animateContentSize()` to dashboard sections so they expand/collapse smoothly:

```kotlin
Column(
    modifier = Modifier.animateContentSize(
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
    ),
) {
    // section content
}
```

### 9.3 Progress Bar Animation

The `DoseProgressBar` already uses `animateContentSize()` on the fill. Verify it animates smoothly when `completed` count changes.

---

## 10. Permission Denied Flows

### 10.1 PermissionPrompt Composable

**File:** `ui/components/PermissionPrompt.kt`

```kotlin
package com.ip.dosecue.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PermissionPrompt(
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(description) },
        confirmButton = {
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not Now")
            }
        },
    )
}
```

### 10.2 Notification Permission

In `DoseCueNavGraph`, after checking onboarding state:

```kotlin
// Request notification permission on API 33+
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    var showPermissionPrompt by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            showPermissionPrompt = true
        }
    }

    LaunchedEffect(Unit) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    if (showPermissionPrompt) {
        PermissionPrompt(
            title = "Notifications Disabled",
            description = "DoseCue needs notification permission to remind you about your medications. You can enable it in Settings.",
            actionLabel = "Open Settings",
            onAction = {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
                context.startActivity(intent)
                showPermissionPrompt = false
            },
            onDismiss = { showPermissionPrompt = false },
        )
    }
}
```

### 10.3 Exact Alarm Permission

In `SettingsScreen`, add a prompt if exact alarms are not available:

```kotlin
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    val alarmManager = context.getSystemService(AlarmManager::class.java)
    if (!alarmManager.canScheduleExactAlarms()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
            ),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Exact alarms not available",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Reminders may be delayed by up to 10 minutes. Grant exact alarm permission for precise timing.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                        )
                    },
                ) {
                    Text("Grant Permission")
                }
            }
        }
    }
}
```

---

## 11. Empty State Designs

| Screen | Empty State Text | Action |
|---|---|---|
| DashboardScreen | "No medications scheduled." | "Add one in Settings" link |
| MedicationListScreen | "No medications added yet." | "Add Medication" button |
| HistoryScreen | Shows 0% adherence and empty bars | No special empty state needed (0% is informative) |
| MedicationActionScreen (deleted med) | "Medication not found" | No action (user navigates back) |

These are all already implemented in their respective phases. This phase verifies they look correct in both light and dark mode.

---

## 12. Verification Criteria

1. **Touch targets:** All interactive elements pass 48dp minimum audit (use Layout Inspector or manual measurement)
2. **Contrast:** All text/background pairs meet WCAG AA (use Accessibility Scanner app or manual calculation)
3. **TalkBack:** Navigate all screens with TalkBack enabled; all interactive elements are announced correctly
4. **Dark mode:** All screens visually correct in dark mode; no invisible text or indistinguishable elements
5. **Midnight rollover:** After midnight, dashboard shows correct date data (may require tab switch)
6. **Timezone change:** Changing device timezone reschedules alarms
7. **TAKEN animation:** Button scales up and bounces before navigating back
8. **Section animations:** Dashboard sections expand/collapse smoothly
9. **Permission denied:** Notification permission dialog shows on API 33+; settings link works
10. **Exact alarm:** Warning card shows in Settings on API 31+ when permission not granted

---

## 13. Dependency on Other Phases

This phase modifies existing files from Phases 0-6. No new contracts are established. All changes are backward-compatible.

**Do not change after this phase without updating dependents:**
- `StatusTakenText` and `StatusOverdueText` color constants (used across screens)
- `PermissionPrompt` composable signature
- `TimezoneChangeReceiver` (must stay registered in manifest)
