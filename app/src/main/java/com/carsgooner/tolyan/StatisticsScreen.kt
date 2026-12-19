package com.carsgooner.tolyan

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

@Composable
fun StatisticsScreen(
    products: List<ProductEntity>,
    categories: List<CategoryEntity>
) {
    val total = products.size
    val average = if (total == 0) 0.0
    else products.map { it.rating }.average()

    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Твой дневник в цифрах",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        StatCard("📦 Попробовано продуктов", "$total")
        StatCard("⭐ Средняя оценка", "%.1f / 10".format(average))
        StatCard("❤️ Избранное", "${products.count { it.isFavorite }}")
        StatCard("🏆 Оценка 9–10", "${products.count { it.rating >= 9 }}")
        StatCard("😖 Оценка 1–3", "${products.count { it.rating <= 3 }}")
        StatCard("🟢 Куплю ещё", "${products.count { it.repurchase == "YES" }}")
        StatCard("🟡 Подумаю", "${products.count { it.repurchase == "MAYBE" }}")
        StatCard("🔴 Больше не куплю", "${products.count { it.repurchase == "NO" }}")

        val money = products.sumOf { it.price ?: 0.0 }
        StatCard("💰 Сумма указанных цен", "%.2f ₽".format(money))

        Text("Распределение оценок", fontWeight = FontWeight.Bold,
            fontSize = 20.sp)

        for (n in 10 downTo 1) {
            val count = products.count { it.rating == n }
            Text("$n/10 • $count")
            LinearProgressIndicator(
                progress = { count.toFloat() / total.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth().height(9.dp),
                color = ratingColor(n)
            )
        }

        Text("🏆 Лучшие продукты", fontWeight = FontWeight.Bold,
            fontSize = 20.sp)

        products.sortedByDescending { it.rating }.take(5).forEach {
            StatCard(it.name, "${it.rating}/10")
        }

        Text("👎 Худшие продукты", fontWeight = FontWeight.Bold,
            fontSize = 20.sp)

        products.sortedBy { it.rating }.take(5).forEach {
            StatCard(it.name, "${it.rating}/10")
        }

        Text("По категориям", fontWeight = FontWeight.Bold,
            fontSize = 20.sp)

        categories.forEach { c ->
            val list = products.filter { it.categoryId == c.id }
            if (list.isNotEmpty()) {
                StatCard(
                    "${c.emoji} ${c.name}",
                    "${list.size} шт. • %.1f".format(
                        list.map { it.rating }.average()
                    )
                )
            }
        }
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
fun StatCard(title: String, value: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, Modifier.weight(1f))
            Text(
                value,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
