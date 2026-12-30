package com.driplab.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.driplab.app.core.bean.CoffeeBeanUtils
import com.driplab.app.core.database.entity.CoffeeBeanEntity

private const val NO_BEAN_ID = -1L

@Composable
fun BeanSelectionDialog(
    beans: List<CoffeeBeanEntity>,
    selectedBeanId: Long?,
    requiredGrams: Float,
    onConfirm: (CoffeeBeanEntity?) -> Unit,
    onDismiss: () -> Unit
) {
    val selectable = beans.filter { !it.archived }
    var pickedId by remember(selectedBeanId) { mutableStateOf(selectedBeanId) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("准备冲煮 · 选择本次咖啡豆") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (requiredGrams > 0f) {
                        "本次预计使用 ${CoffeeBeanUtils.formatGrams(requiredGrams)}，确定后会从所选豆子扣减用量。"
                    } else {
                        "确定后会从所选豆子扣减本次用量。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val noneSelected = pickedId == NO_BEAN_ID
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { pickedId = NO_BEAN_ID },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (noneSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = noneSelected,
                                onClick = { pickedId = NO_BEAN_ID }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "本次不使用豆仓",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1
                                )
                                Text(
                                    text = "不扣减豆仓用量，仅记录冲煮参数",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (selectable.isEmpty()) {
                        Text(
                            "豆仓里还没有咖啡豆，可以先到「我的 → 我的豆仓」添加。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        selectable.forEach { bean ->
                            val selected = bean.id == pickedId
                            val title = bean.species.ifBlank {
                                bean.brand.ifBlank { bean.variety.ifBlank { "未命名咖啡豆" } }
                            }
                            val sub = listOf(bean.brand, bean.roastLevel, bean.processMethod)
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable { pickedId = bean.id },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { pickedId = bean.id }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = title,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            maxLines = 1
                                        )
                                        if (sub.isNotEmpty()) {
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = "剩余 ${CoffeeBeanUtils.formatGrams(bean.remainingGrams)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(if (pickedId == NO_BEAN_ID) null else selectable.find { it.id == pickedId })
                },
                enabled = pickedId == NO_BEAN_ID || selectable.any { it.id == pickedId }
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
