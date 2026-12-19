package com.carsgooner.tolyan

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import java.text.NumberFormat
import java.util.Locale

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

        StatCard(
            "📦 Попробовано продуктов",
            "$total"
        )

        StatCard(
            "⭐ Средняя оценка",
            "%.1f / 10".format(average)
        )

        StatCard(
            "❤️ Избранное",
            "${products.count { it.isFavorite }}"
        )

        StatCard(
            "🏆 Оценка 9–10",
            "${products.count { it.rating >= 9 }}"
        )

        StatCard(
            "😖 Оценка 1–3",
            "${products.count { it.rating <= 3 }}"
        )

        StatCard(
            "🟢 Куплю ещё",
            "${products.count { it.repurchase == "YES" }}"
        )

        StatCard(
            "🟡 Подумаю",
            "${products.count { it.repurchase == "MAYBE" }}"
        )

        StatCard(
            "🔴 Больше не куплю",
            "${products.count { it.repurchase == "NO" }}"
        )

        val money = products.sumOf { it.price ?: 0.0 }

        StatCard(
            "💰 Сумма указанных цен",
            "%.2f ₽".format(money)
        )

        if (money >= 1.0 && money.isFinite()) {
            TolyanMoneyCard(money)
        }

        Text(
            "Распределение оценок",
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp
        )

        for (n in 10 downTo 1) {
            val count = products.count { it.rating == n }

            Text("$n/10 • $count")

            LinearProgressIndicator(
                progress = {
                    count.toFloat() / total.coerceAtLeast(1)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp),
                color = ratingColor(n)
            )
        }

        Text(
            "🏆 Лучшие продукты",
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp
        )

        products.sortedByDescending { it.rating }
            .take(5)
            .forEach {
                StatCard(it.name, "${it.rating}/10")
            }

        Text(
            "👎 Худшие продукты",
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp
        )

        products.sortedBy { it.rating }
            .take(5)
            .forEach {
                StatCard(it.name, "${it.rating}/10")
            }

        Text(
            "По категориям",
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp
        )

        categories.forEach { c ->
            val list = products.filter {
                it.categoryId == c.id
            }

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
fun StatCard(
    title: String,
    value: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                title,
                Modifier.weight(1f)
            )

            Text(
                value,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// ========================================
// СРАВНЕНИЕ ПОТРАЧЕННЫХ ДЕНЕГ
// ========================================

private data class TolyanPurchase(
    val emoji: String,
    val price: Int,
    val one: String,
    val few: String,
    val many: String,
    val funny: Boolean = false
)

private val tolyanPurchases = listOf(

    // 1–10. Недорогие покупки

    TolyanPurchase("✏️", 20, "карандаш", "карандаша", "карандашей"),
    TolyanPurchase("🖊️", 30, "ручку", "ручки", "ручек"),
    TolyanPurchase("📓", 50, "тетрадь", "тетради", "тетрадей"),
    TolyanPurchase("🧦", 100, "пару носков", "пары носков", "пар носков"),
    TolyanPurchase("🧼", 150, "кусок мыла", "куска мыла", "кусков мыла"),
    TolyanPurchase("🔋", 200, "упаковку батареек", "упаковки батареек", "упаковок батареек"),
    TolyanPurchase("☕", 300, "кружку", "кружки", "кружек"),
    TolyanPurchase("📚", 500, "книгу", "книги", "книг"),
    TolyanPurchase("👕", 700, "футболку", "футболки", "футболок"),
    TolyanPurchase("☂️", 900, "зонт", "зонта", "зонтов"),

    // 11–20. Покупки до 5000 рублей

    TolyanPurchase("🖱️", 1000, "компьютерную мышь", "компьютерные мыши", "компьютерных мышей"),
    TolyanPurchase("💾", 1200, "флешку", "флешки", "флешек"),
    TolyanPurchase("🧢", 1500, "кепку", "кепки", "кепок"),
    TolyanPurchase("🎒", 2000, "рюкзак", "рюкзака", "рюкзаков"),
    TolyanPurchase("🔌", 2200, "пауэрбанк", "пауэрбанка", "пауэрбанков"),
    TolyanPurchase("⌨️", 2500, "клавиатуру", "клавиатуры", "клавиатур"),
    TolyanPurchase("🎧", 3000, "комплект наушников", "комплекта наушников", "комплектов наушников"),
    TolyanPurchase("👟", 3500, "пару кроссовок", "пары кроссовок", "пар кроссовок"),
    TolyanPurchase("🧥", 4000, "куртку", "куртки", "курток"),
    TolyanPurchase("🎮", 5000, "игру на приставку", "игры на приставку", "игр на приставку"),

    // 21–30. Техника и бытовые товары

    TolyanPurchase("🔊", 5500, "Bluetooth-колонку", "Bluetooth-колонки", "Bluetooth-колонок"),
    TolyanPurchase("📡", 6000, "роутер", "роутера", "роутеров"),
    TolyanPurchase("⌚", 7000, "фитнес-браслет", "фитнес-браслета", "фитнес-браслетов"),
    TolyanPurchase("🖨️", 8000, "принтер", "принтера", "принтеров"),
    TolyanPurchase("🪑", 9000, "офисное кресло", "офисных кресла", "офисных кресел"),
    TolyanPurchase("🤖", 10000, "робот-пылесос", "робота-пылесоса", "роботов-пылесосов"),
    TolyanPurchase("📱", 11000, "бюджетный смартфон", "бюджетных смартфона", "бюджетных смартфонов"),
    TolyanPurchase("🖥️", 12000, "монитор", "монитора", "мониторов"),
    TolyanPurchase("☕", 13000, "кофемашину", "кофемашины", "кофемашин"),
    TolyanPurchase("🎸", 15000, "гитару", "гитары", "гитар"),

    // 31–40. Покупки до 50000 рублей

    TolyanPurchase("📺", 18000, "небольшой телевизор", "небольших телевизора", "небольших телевизоров"),
    TolyanPurchase("📱", 20000, "смартфон", "смартфона", "смартфонов"),
    TolyanPurchase("🛴", 22000, "электросамокат", "электросамоката", "электросамокатов"),
    TolyanPurchase("🚲", 25000, "велосипед", "велосипеда", "велосипедов"),
    TolyanPurchase("📟", 28000, "планшет", "планшета", "планшетов"),
    TolyanPurchase("📺", 30000, "телевизор", "телевизора", "телевизоров"),
    TolyanPurchase("🧺", 32000, "стиральную машину", "стиральные машины", "стиральных машин"),
    TolyanPurchase("❄️", 35000, "холодильник", "холодильника", "холодильников"),
    TolyanPurchase("💻", 40000, "ноутбук", "ноутбука", "ноутбуков"),
    TolyanPurchase("🎮", 50000, "игровую приставку", "игровые приставки", "игровых приставок"),

    // 41–50. Серьёзные покупки

    TolyanPurchase("🎮", 55000, "PlayStation 5", "PlayStation 5", "PlayStation 5"),
    TolyanPurchase("📸", 60000, "фотоаппарат", "фотоаппарата", "фотоаппаратов"),
    TolyanPurchase("🛵", 65000, "скутер", "скутера", "скутеров"),
    TolyanPurchase("📱", 70000, "флагманский смартфон", "флагманских смартфона", "флагманских смартфонов"),
    TolyanPurchase("🛋️", 75000, "диван", "дивана", "диванов"),
    TolyanPurchase("🚴", 80000, "электровелосипед", "электровелосипеда", "электровелосипедов"),
    TolyanPurchase("📱", 85000, "айфон", "айфона", "айфонов"),
    TolyanPurchase("📺", 90000, "огромный телевизор", "огромных телевизора", "огромных телевизоров"),
    TolyanPurchase("💻", 95000, "игровой ноутбук", "игровых ноутбука", "игровых ноутбуков"),
    TolyanPurchase("🖥️", 100000, "игровой компьютер", "игровых компьютера", "игровых компьютеров"),

    // 51–60. Дорогие покупки

    TolyanPurchase("🏍️", 120000, "питбайк", "питбайка", "питбайков"),
    TolyanPurchase("✈️", 150000, "тур в Турцию", "тура в Турцию", "туров в Турцию"),
    TolyanPurchase("🛥️", 180000, "моторную лодку", "моторные лодки", "моторных лодок"),
    TolyanPurchase("🏝️", 200000, "путёвку на двоих", "путёвки на двоих", "путёвок на двоих"),
    TolyanPurchase("🏍️", 250000, "мотоцикл", "мотоцикла", "мотоциклов"),
    TolyanPurchase("🚗", 300000, "подержанную Приору", "подержанные Приоры", "подержанных Приор"),
    TolyanPurchase("🚙", 400000, "подержанную Ниву", "подержанные Нивы", "подержанных Нив"),
    TolyanPurchase("🏡", 500000, "дачу в глубинке", "дачи в глубинке", "дач в глубинке"),
    TolyanPurchase("🚘", 700000, "подержанную Гранту", "подержанные Гранты", "подержанных Грант"),
    TolyanPurchase("🚗", 1000000, "подержанную иномарку", "подержанные иномарки", "подержанных иномарок"),

    // 61–70. Очень дорогие покупки

    TolyanPurchase("🚘", 1500000, "новую Ладу", "новые Лады", "новых Лад"),
    TolyanPurchase("🚙", 2000000, "кроссовер", "кроссовера", "кроссоверов"),
    TolyanPurchase("🏠", 2500000, "дом в деревне", "дома в деревне", "домов в деревне"),
    TolyanPurchase("🏢", 3000000, "квартиру в небольшом городе", "квартиры в небольшом городе", "квартир в небольшом городе"),
    TolyanPurchase("🚘", 4000000, "премиальный автомобиль", "премиальных автомобиля", "премиальных автомобилей"),
    TolyanPurchase("🏡", 5000000, "загородный дом", "загородных дома", "загородных домов"),
    TolyanPurchase("🏙️", 7000000, "городскую квартиру", "городские квартиры", "городских квартир"),
    TolyanPurchase("🏖️", 10000000, "квартиру у моря", "квартиры у моря", "квартир у моря"),
    TolyanPurchase("🛥️", 15000000, "небольшую яхту", "небольшие яхты", "небольших яхт"),
    TolyanPurchase("🏰", 30000000, "особняк", "особняка", "особняков"),

    // 71–80. Прикольные покупки

    TolyanPurchase("🍬", 1, "карамельку", "карамельки", "карамелек", true),
    TolyanPurchase("🛍️", 10, "пакет из Пятёрочки", "пакета из Пятёрочки", "пакетов из Пятёрочки", true),
    TolyanPurchase("🥚", 12, "яйцо", "яйца", "яиц", true),
    TolyanPurchase("🍌", 25, "банан", "банана", "бананов", true),
    TolyanPurchase("🧻", 35, "рулон туалетной бумаги", "рулона туалетной бумаги", "рулонов туалетной бумаги", true),
    TolyanPurchase("🍞", 50, "буханку хлеба", "буханки хлеба", "буханок хлеба", true),
    TolyanPurchase("🥤", 60, "банку газировки", "банки газировки", "банок газировки", true),
    TolyanPurchase("🍜", 70, "пачку Доширака", "пачки Доширака", "пачек Доширака", true),
    TolyanPurchase("🍦", 80, "стаканчик мороженого", "стаканчика мороженого", "стаканчиков мороженого", true),
    TolyanPurchase("🍺", 100, "банку пива", "банки пива", "банок пива", true),

    // 81–90. Еда и напитки

    TolyanPurchase("🥛", 110, "литр молока", "литра молока", "литров молока", true),
    TolyanPurchase("🍫", 120, "шоколадку", "шоколадки", "шоколадок", true),
    TolyanPurchase("🌭", 150, "хот-дог", "хот-дога", "хот-догов", true),
    TolyanPurchase("🥔", 170, "пачку чипсов", "пачки чипсов", "пачек чипсов", true),
    TolyanPurchase("☕", 200, "чашку кофе", "чашки кофе", "чашек кофе", true),
    TolyanPurchase("🥙", 250, "шаурму", "шаурмы", "шаурм", true),
    TolyanPurchase("🍔", 300, "бургер", "бургера", "бургеров", true),
    TolyanPurchase("🥟", 350, "пачку пельменей", "пачки пельменей", "пачек пельменей", true),
    TolyanPurchase("🍗", 450, "курицу-гриль", "курицы-гриль", "куриц-гриль", true),
    TolyanPurchase("🍉", 500, "арбуз", "арбуза", "арбузов", true),

    // 91–100. Необычные покупки

    TolyanPurchase("🎬", 600, "билет в кино", "билета в кино", "билетов в кино", true),
    TolyanPurchase("🍕", 800, "большую пиццу", "большие пиццы", "больших пицц", true),
    TolyanPurchase("🍣", 1200, "сет роллов", "сета роллов", "сетов роллов", true),
    TolyanPurchase("🎂", 1500, "торт", "торта", "тортов", true),
    TolyanPurchase("🦞", 2500, "килограмм раков", "килограмма раков", "килограммов раков", true),
    TolyanPurchase("🐟", 5000, "килограмм красной икры", "килограмма красной икры", "килограммов красной икры", true),
    TolyanPurchase("🐐", 10000, "козу", "коз", "коз", true),
    TolyanPurchase("🐷", 20000, "поросёнка", "поросят", "поросят", true),
    TolyanPurchase("🐄", 80000, "корову", "коров", "коров", true),
    TolyanPurchase("🐎", 150000, "лошадь", "лошадей", "лошадей", true)
)

// ========================================
// СКЛОНЕНИЕ СЛОВ
// ========================================

private fun tolyanPurchaseName(
    item: TolyanPurchase,
    count: Long
): String {
    val lastTwo = (count % 100).toInt()
    val last = (count % 10).toInt()

    return when {
        lastTwo in 11..14 -> item.many
        last == 1 -> item.one
        last in 2..4 -> item.few
        else -> item.many
    }
}

// ========================================
// ФОРМАТИРОВАНИЕ ЧИСЕЛ
// ========================================

private fun tolyanFormatNumber(value: Number): String {
    val formatter = NumberFormat.getNumberInstance(
        Locale.forLanguageTag("ru-RU")
    )

    formatter.maximumFractionDigits = 2
    formatter.minimumFractionDigits = 0
    formatter.isGroupingUsed = true

    return formatter.format(value)
}

// ========================================
// ПОДБОР ПОКУПОК
// ========================================

private fun generateTolyanPurchases(
    money: Double,
    previous: List<TolyanPurchase> = emptyList()
): List<TolyanPurchase> {

    val available = tolyanPurchases.filter {
        it.price <= money
    }

    val serious = available
        .filter { !it.funny }
        .sortedByDescending { it.price }
        .take(15)

    val funny = available.filter {
        it.funny
    }

    val result = mutableListOf<TolyanPurchase>()

    // Самая дорогая доступная покупка при первом открытии

    if (previous.isEmpty()) {
        serious.firstOrNull()?.let {
            result.add(it)
        }
    }

    // Подбираем серьёзные покупки без повторов

    val freshSerious = serious
        .filter { it !in previous && it !in result }
        .shuffled()

    result.addAll(
        freshSerious.take(3 - result.size)
    )

    // Если новых вариантов мало, дополняем список

    if (result.size < 3) {
        result.addAll(
            serious
                .filter { it !in result }
                .shuffled()
                .take(3 - result.size)
        )
    }

    // Прикольные покупки

    val freshFunny = funny
        .filter { it !in previous }
        .shuffled()

    result.addAll(
        freshFunny.take(2)
    )

    // Дополнение списка недостающими вариантами

    if (result.size < 5) {
        result.addAll(
            available
                .filter {
                    it !in result && it !in previous
                }
                .shuffled()
                .take(5 - result.size)
        )
    }

    if (result.size < 5) {
        result.addAll(
            available
                .filter { it !in result }
                .shuffled()
                .take(5 - result.size)
        )
    }

    return result.sortedWith(
        compareBy<TolyanPurchase> { it.funny }
            .thenByDescending { it.price }
    )
}

// ========================================
// КАРТОЧКА ФИНАНСОВЫХ ИТОГОВ
// ========================================

@Composable
private fun TolyanMoneyCard(money: Double) {

    var purchases by remember(money) {
        mutableStateOf(generateTolyanPurchases(money))
    }

    val availableCount = remember(money) {
        tolyanPurchases.count {
            it.price <= money
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = "💸 Я потратил",
                modifier = Modifier.fillMaxWidth(),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            Text(
                text = "${tolyanFormatNumber(money)} ₽",
                modifier = Modifier.fillMaxWidth(),
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            Text(
                text = "За эти деньги можно было купить:",
                modifier = Modifier.fillMaxWidth(),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            purchases.forEach { item ->

                val count = (money / item.price).toLong()
                val name = tolyanPurchaseName(item, count)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(
                        alpha = 0.80f
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.emoji,
                            fontSize = 30.sp
                        )

                        Spacer(
                            Modifier.width(14.dp)
                        )

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "${tolyanFormatNumber(count)} $name",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(
                                Modifier.height(3.dp)
                            )

                            Text(
                                text = "По ${tolyanFormatNumber(item.price)} ₽",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            Text(
                text = "Ну что теперь, убить меня?",
                modifier = Modifier.fillMaxWidth(),
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            if (availableCount > 5) {
                Button(
                    onClick = {
                        purchases = generateTolyanPurchases(
                            money = money,
                            previous = purchases
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(
                        horizontal = 12.dp,
                        vertical = 14.dp
                    )
                ) {
                    Text(
                        text = "🎲 А что ещё можно было купить?",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Text(
                text = "Цены приблизительные",
                modifier = Modifier.fillMaxWidth(),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme
                    .onPrimaryContainer.copy(alpha = 0.6f)
            )
        }
    }
}
