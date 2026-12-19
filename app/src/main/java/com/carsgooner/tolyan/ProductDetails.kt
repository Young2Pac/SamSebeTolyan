package com.carsgooner.tolyan

import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetails(
    product: ProductEntity,
    categories: List<CategoryEntity>,
    dao: AppDao,
    prefs: AppSettings,
    onEdit: () -> Unit,
    onClose: () -> Unit
) {
        val scope = rememberCoroutineScope()
    val context = LocalContext.current
   val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val cat = categories.find { it.id == product.categoryId }
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить продукт?") },
            text = {
                Text("«${product.name}» будет удалён вместе с фотографией.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            product.photoPath?.let { File(it).delete() }
                            dao.deleteProduct(product)
                            confirmDelete = false
                            onClose()
                        }
                    }
                ) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (prefs.showPhotos) {
            Box(
                Modifier.fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (product.photoPath != null &&
                    File(product.photoPath).exists()
                ) {
                    AsyncImage(
                        model = File(product.photoPath),
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        cat?.emoji ?: "📦",
                        fontSize = 72.sp
                    )
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    product.name,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                if (product.brand.isNotBlank()) {
                    Text(
                        product.brand,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "${product.rating}/10",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = ratingColor(product.rating)
                )
                Text(
                    ratingLabel(product.rating),
                    fontSize = 12.sp,
                    color = ratingColor(product.rating)
                )
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = {},
                leadingIcon = { Text(cat?.emoji ?: "📦") },
                label = { Text(cat?.name ?: "Другое") }
            )

            AssistChip(
                onClick = {},
                leadingIcon = {
                    Icon(
                        if (product.isFavorite) Icons.Default.Favorite
                        else Icons.Default.FavoriteBorder,
                        null,
                        tint = if (product.isFavorite)
                            Color(0xFFFF647C)
                        else MaterialTheme.colorScheme.outline
                    )
                },
                label = {
                    Text(
                        if (product.isFavorite) "В избранном"
                        else "Не в избранном"
                    )
                }
            )
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = repurchaseColor(product.repurchase)
                .copy(alpha = 0.15f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    when (product.repurchase) {
                        "YES" -> Icons.Default.CheckCircle
                        "NO" -> Icons.Default.Cancel
                        else -> Icons.Default.HelpOutline
                    },
                    null,
                    tint = repurchaseColor(product.repurchase)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    RepurchaseStatus.fromName(product.repurchase).title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = repurchaseColor(product.repurchase)
                )
            }
        }

        if (product.comment.isNotBlank()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Комментарий",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        formatComment(
                            product.comment,
                            product.spansJson,
                            dark,
                            prefs.autoHighlight
                        ),
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    )
                }
            }
        }

        if (product.price != null || product.store.isNotBlank()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    if (product.price != null) {
                        Row {
                            Icon(Icons.Default.AttachMoney, null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Цена: ${product.price} ₽",
                                fontSize = 15.sp
                            )
                        }
                    }
                    if (product.store.isNotBlank()) {
                        Row {
                            Icon(Icons.Default.Store, null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Магазин: ${product.store}",
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }

                Text(
            "Дегустация: " + SimpleDateFormat(
                "dd MMMM yyyy", Locale.getDefault()
            ).format(Date(product.createdAt)),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )

        OutlinedButton(
            onClick = {
                val shareText = buildString {
                    appendLine("${cat?.emoji ?: "📦"} ${product.name}")

                    if (product.brand.isNotBlank()) {
                        appendLine("🏷️ ${product.brand}")
                    }

                    appendLine()
                    appendLine("⭐ Оценка: ${product.rating}/10")

                    product.price?.let { price ->
                        val formattedPrice = java.text.DecimalFormat(
                            "0.##"
                        ).format(price)
                        appendLine("💰 Цена: $formattedPrice ₽")
                    }

                    if (product.store.isNotBlank()) {
                        appendLine("🏪 Магазин: ${product.store}")
                    }

                    if (product.comment.isNotBlank()) {
                        appendLine()
                        appendLine("💬 Мой отзыв:")
                        appendLine(product.comment.trim())
                    }

                    appendLine()

                    val statusEmoji = when (product.repurchase) {
                        "YES" -> "✅"
                        "NO" -> "❌"
                        else -> "🤔"
                    }

                    val statusText = RepurchaseStatus
                        .fromName(product.repurchase).title

                    append("$statusEmoji $statusText")
                }

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }

                context.startActivity(
                    Intent.createChooser(
                        shareIntent,
                        "Поделиться отзывом"
                    )
                )
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.Share, null)
            Spacer(Modifier.width(8.dp))
            Text(
                "Поделиться отзывом",
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onEdit,
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Edit, null)
                Spacer(Modifier.width(8.dp))
                Text("Редактировать")
            }
            OutlinedButton(
                onClick = { confirmDelete = true },
                modifier = Modifier.height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(Icons.Default.Delete, null)
            }
        }
    }
}
