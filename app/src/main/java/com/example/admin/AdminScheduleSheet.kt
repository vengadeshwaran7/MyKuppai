package com.example.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.NeighborhoodZone
import com.example.model.ScheduleWasteType
import com.example.model.WardSchedule
import com.example.ui.SmallButtonDefaults
import com.example.ui.i18n.lStr
import com.example.ui.longPressHelp
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminWardScheduleSheet(
    zone: NeighborhoodZone,
    currentSchedule: WardSchedule?,
    onSaveSchedule: (
        zone: NeighborhoodZone,
        pickupWindow: String,
        dailyWasteMap: Map<String, String>,
        note: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val base = remember(zone, currentSchedule) {
        currentSchedule ?: WardSchedule.defaultForZone(zone)
    }

    var pickupWindow by remember(base) { mutableStateOf(base.pickupWindow) }
    var note by remember(base) { mutableStateOf(base.note) }
    val dayMap = remember(base) {
        mutableStateMapOf<String, String>().apply {
            (Calendar.SUNDAY..Calendar.SATURDAY).forEach { day ->
                put(day.toString(), base.wasteTypeForDay(day).id)
            }
        }
    }

    val weekDays = remember {
        listOf(
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY,
            Calendar.SATURDAY,
            Calendar.SUNDAY
        )
    }

    LaunchedEffect(base) {
        pickupWindow = base.pickupWindow
        note = base.note
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = lStr(R.string.admin_schedule_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = pickupWindow,
                onValueChange = { pickupWindow = it.take(60) },
                label = { Text(lStr(R.string.admin_schedule_window_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(160) },
                label = { Text(lStr(R.string.admin_schedule_note_label)) },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider()

            weekDays.forEach { day ->
                val dayName = remember(day) {
                    Calendar.getInstance().apply { set(Calendar.DAY_OF_WEEK, day) }
                        .getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale.getDefault())
                        .orEmpty()
                }
                val currentType = ScheduleWasteType.fromRaw(dayMap[day.toString()])
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(44.dp)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        ScheduleWasteType.entries.forEach { type ->
                            FilterChip(
                                selected = currentType == type,
                                onClick = { dayMap[day.toString()] = type.id },
                                label = {
                                    Text(
                                        text = lStr(type.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.heightIn(min = 4.dp))

            Button(
                onClick = {
                    if (pickupWindow.trim().length >= 3) {
                        onSaveSchedule(zone, pickupWindow.trim(), dayMap.toMap(), note.trim(), onDismiss)
                    }
                },
                enabled = pickupWindow.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdminEmeraldOps,
                    contentColor = Color.White
                ),
                contentPadding = SmallButtonDefaults.ContentPadding,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SmallButtonDefaults.MinHeight)
                    .longPressHelp(lStr(R.string.admin_schedule_save_btn))
            ) {
                Text(
                    text = lStr(R.string.admin_schedule_save_btn),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
