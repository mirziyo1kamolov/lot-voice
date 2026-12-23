package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

enum class DeleteReasonScope {
    ALARM,
    APP
}

val ALARM_DELETE_REASONS_UZ = listOf(
    "Vaqti to'g'ri kelmadi",
    "Endi bu budilnik kerak emas",
    "Shart (matematika/shtrix-kod) qiyin bo'ldi",
    "Ovoz juda baland ekan",
    "Yangi budilnik yaratmoqchiman",
    "Boshqa sabab"
)

val APP_UNINSTALL_REASONS_UZ = listOf(
    "Budilnik vaqtida chalmadi / sozlama tushunarsiz",
    "Ovoz juda baland yoki bezovta qildi",
    "Shartlar (matematika/shtrix-kod) qiyinlik qildi",
    "Ob-havo ma'lumotlari kerak emas",
    "Batareya yoki xotira tejash uchun",
    "Endi bu ilova menga kerak emas",
    "Boshqa sabab"
)

@Composable
fun DeleteReasonDialog(
    scope: DeleteReasonScope,
    targetTitle: String,
    onDismiss: () -> Unit,
    onFixPermissionsClick: (() -> Unit)? = null,
    onSecondaryExitClick: (() -> Unit)? = null,
    onConfirm: (selectedReasons: List<String>, note: String) -> Unit
) {
    val options = if (scope == DeleteReasonScope.ALARM) {
        ALARM_DELETE_REASONS_UZ
    } else {
        APP_UNINSTALL_REASONS_UZ
    }
    val selected = remember { mutableStateListOf<String>() }
    var note by remember { mutableStateOf("") }
    val showPermissionFixHint = scope == DeleteReasonScope.APP &&
        selected.any { it.contains("chalmadi", ignoreCase = true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .clip(RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HelpOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (scope == DeleteReasonScope.ALARM) {
                                "Nima uchun o'chiryapsiz?"
                            } else {
                                "Nima uchun ilovani o'chiryapsiz?"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Yopish")
                    }
                }

                Text(
                    text = if (scope == DeleteReasonScope.ALARM) {
                        "«$targetTitle» budilnikini o'chirish sababini tanlang (bir nechtasini belgilash mumkin):"
                    } else {
                        "O'chirishdan oldin sababni tanlang — bu ilovani yaxshilashga yordam beradi (bir nechtasini belgilash mumkin):"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                options.forEachIndexed { idx, reason ->
                    val isChecked = selected.contains(reason)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isChecked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (isChecked) selected.remove(reason) else selected.add(reason)
                            }
                            .testTag("delete_reason_option_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        if (!selected.contains(reason)) selected.add(reason)
                                    } else {
                                        selected.remove(reason)
                                    }
                                }
                            )
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (showPermissionFixHint && onFixPermissionsClick != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Muammoni tuzatish oson!",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    "Ehtimol aniq budilnik yoki batareya ruxsati o'chirilgan.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            OutlinedButton(
                                onClick = onFixPermissionsClick,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("fix_permissions_instead_button")
                            ) {
                                Text("Tuzatish")
                            }
                        }
                    }
                }

                if (selected.contains("Boshqa sabab") || scope == DeleteReasonScope.APP) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Qo'shimcha izoh (ixtiyoriy)") },
                        maxLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_reason_note_input")
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = { onConfirm(selected.toList(), note) },
                    enabled = selected.isNotEmpty() || note.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_delete_reason_button")
                ) {
                    Text(
                        text = if (scope == DeleteReasonScope.ALARM) {
                            "Sababni saqlash va o'chirish"
                        } else {
                            "Sababni yuborish va sozlamani ochish"
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cancel_delete_reason_button")
                    ) {
                        Text(if (scope == DeleteReasonScope.ALARM) "Bekor qilish" else "Ilovada qolish")
                    }
                    if (onSecondaryExitClick != null) {
                        OutlinedButton(
                            onClick = onSecondaryExitClick,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("just_exit_app_button")
                        ) {
                            Text("Shunchaki chiqish")
                        }
                    }
                }
            }
        }
    }
}
