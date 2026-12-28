package com.driplab.app.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.CoffeeMaker
import androidx.compose.material.icons.filled.EmojiFoodBeverage
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.driplab.app.domain.model.BrewMethod

data class MethodCard(
    val label: String,
    val isAvailable: Boolean,
    val icon: ImageVector,
    val brewMethod: BrewMethod? = null
)

private val methodCards = listOf(
    MethodCard(BrewMethod.POUR_OVER.displayName, true, Icons.Default.WaterDrop, BrewMethod.POUR_OVER),
    MethodCard(BrewMethod.FRENCH_PRESS.displayName, true, Icons.Default.CoffeeMaker, BrewMethod.FRENCH_PRESS),
    MethodCard(BrewMethod.MOKA_POT.displayName, true, Icons.Default.Star, BrewMethod.MOKA_POT),
    MethodCard(BrewMethod.VIETNAM_DRIP.displayName, true, Icons.Default.EmojiFoodBeverage, BrewMethod.VIETNAM_DRIP),
    MethodCard(BrewMethod.PORTABLE_COFFEE.displayName, true, Icons.Default.Coffee, BrewMethod.PORTABLE_COFFEE),
    MethodCard(BrewMethod.AERO_PRESS.displayName, false, Icons.Default.Coffee, BrewMethod.AERO_PRESS),
    MethodCard(BrewMethod.COLD_BREW.displayName, false, Icons.Default.AcUnit, BrewMethod.COLD_BREW),
    MethodCard(BrewMethod.SIPHON.displayName, false, Icons.Default.Science, BrewMethod.SIPHON),
    MethodCard(BrewMethod.ESPRESSO.displayName, false, Icons.Default.LocalCafe, BrewMethod.ESPRESSO)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    activeMethod: BrewMethod = BrewMethod.POUR_OVER,
    brewInProgress: Boolean = false,
    onSelectMethod: (BrewMethod) -> Unit = {}
) {
    var pendingMethod by remember { mutableStateOf<BrewMethod?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = "滴落间Lab",
                    fontWeight = FontWeight.Bold
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.primary,
                titleContentColor = MaterialTheme.colorScheme.onPrimary
            )
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(methodCards) { card ->
                MethodCardItem(card = card, onClick = {
                    val method = card.brewMethod
                    if (card.isAvailable && method != null) {
                        if (method != activeMethod && brewInProgress) {
                            pendingMethod = method
                        } else {
                            onSelectMethod(method)
                        }
                    }
                })
            }
        }
    }

    pendingMethod?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingMethod = null },
            title = { Text("切换冲煮方式") },
            text = { Text("当前${activeMethod.displayName}冲煮尚未完成，切换后进度将重置，是否继续？") },
            confirmButton = {
                TextButton(onClick = {
                    pendingMethod = null
                    onSelectMethod(target)
                }) { Text("继续切换") }
            },
            dismissButton = {
                TextButton(onClick = { pendingMethod = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun MethodCardItem(
    card: MethodCard,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (card.isAvailable) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (card.isAvailable) 4.dp else 1.dp
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = card.icon,
                    contentDescription = card.label,
                    modifier = Modifier.size(40.dp),
                    tint = if (card.isAvailable) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = card.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (card.isAvailable) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    }
                )

                if (!card.isAvailable) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "即将推出",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
