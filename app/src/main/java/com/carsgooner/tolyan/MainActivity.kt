package com.carsgooner.tolyan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AppDatabase.get(this)
        val settings = SettingsManager(this)

        setContent {
            val prefs by settings.settings.collectAsState(AppSettings())

            TolyanTheme(prefs.themeMode()) {
                Surface(Modifier.fillMaxSize()) {
                    DiaryApp(db.dao(), settings, prefs)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryApp(
    dao: AppDao,
    settings: SettingsManager,
    prefs: AppSettings
) {
    val scope = rememberCoroutineScope()
    val products by remember(dao) {
        dao.observeProducts()
    }.collectAsState(emptyList())

    val categories by remember(dao) {
        dao.observeCategories()
    }.collectAsState(emptyList())

    LaunchedEffect(dao) {
        if (dao.getCategoryCount() == 0)
            dao.insertCategories(DEFAULT_CATEGORIES)
    }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var search by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableLongStateOf(0L) }
    var rating by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableLongStateOf(0L) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }

    val current = products.find { it.id == selected }

    val filtered = remember(
        products, categories, search, category, rating, tab, prefs.sort
    ) {
        val list = products.filter { p ->
            val cat = categories.find { it.id == p.categoryId }
            val text = "${p.name} ${p.brand} ${p.comment} " +
                "${p.store} ${cat?.name.orEmpty()}"

            search.trim().split(Regex("\\s+")).all {
                text.contains(it, ignoreCase = true)
            } &&
                (category == 0L || p.categoryId == category) &&
                (rating == 0 || p.rating == rating) &&
                (tab != 2 || p.isFavorite)
        }

        when (prefs.sortOption()) {
            SortOption.NEWEST -> list.sortedByDescending { it.createdAt }
            SortOption.OLDEST -> list.sortedBy { it.createdAt }
            SortOption.BEST -> list.sortedByDescending { it.rating }
            SortOption.WORST -> list.sortedBy { it.rating }
            SortOption.NAME -> list.sortedBy { it.name.lowercase() }
            SortOption.PRICE -> list.sortedBy {
                it.price ?: Double.MAX_VALUE
            }
        }
    }

    BackHandler(editing || selected != 0L || tab != 0) {
        when {
            editing -> editing = false
            selected != 0L -> selected = 0L
            else -> tab = 0
        }
    }

    if (editing) {
        ProductEditor(
            product = current,
            categories = categories,
            dao = dao,
            onClose = { editing = false }
        )
        return
    }

    val tabs = listOf(
        "Дневник" to Icons.Default.Home,
        "Разделы" to Icons.Default.Category,
        "Любимые" to Icons.Default.Favorite,
        "Итоги" to Icons.Default.BarChart,
        "Настройки" to Icons.Default.Settings
    )

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 720.dp

        fun navigate(index: Int) {
            tab = index
            selected = 0L
            category = 0L
            rating = 0
            search = ""
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            if (tab == 0) "Сам себе Толян"
                            else tabs[tab].first,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        if (selected != 0L && !wide) {
                            IconButton(onClick = { selected = 0L }) {
                                Icon(Icons.Default.ArrowBack, "Назад")
                            }
                        }
                    },
                    actions = {
                        if (tab <= 2) {
                            IconButton(onClick = { sortMenu = true }) {
                                Icon(Icons.Default.Sort, "Сортировка")
                            }
                            DropdownMenu(
                                expanded = sortMenu,
                                onDismissRequest = { sortMenu = false }
                            ) {
                                SortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (option == prefs.sortOption())
                                                    "✓ ${option.title}"
                                                else option.title
                                            )
                                        },
                                        onClick = {
                                            scope.launch {
                                                settings.setSort(option)
                                            }
                                            sortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!wide) {
                    NavigationBar {
                        tabs.forEachIndexed { index, item ->
                            NavigationBarItem(
                                selected = tab == index,
                                onClick = { navigate(index) },
                                icon = { Icon(item.second, item.first) },
                                label = {
                                    Text(
                                        item.first,
                                        fontSize = 10.sp,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (tab <= 2 && (wide || selected == 0L)) {
                    FloatingActionButton(
                        onClick = {
                            selected = 0L
                            editing = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary
                    ) {
                        Icon(Icons.Default.Add, "Добавить продукт")
                    }
                }
            }
        ) { padding ->
            Row(Modifier.fillMaxSize().padding(padding)) {
                if (wide) {
                    NavigationRail {
                        tabs.forEachIndexed { index, item ->
                            NavigationRailItem(
                                selected = tab == index,
                                onClick = { navigate(index) },
                                icon = { Icon(item.second, item.first) },
                                label = { Text(item.first, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                when (tab) {
                    3 -> StatisticsScreen(products, categories)
                    4 -> SettingsScreen(settings, prefs, dao)
                    else -> {
                        if (wide || current == null) {
                            Column(
                                Modifier.weight(1f)
                                    .fillMaxHeight()
                                    .padding(horizontal = 12.dp)
                            ) {
                                OutlinedTextField(
                                    value = search,
                                    onValueChange = { search = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(20.dp),
                                    placeholder = { Text("Найти продукт…") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Search, null)
                                    },
                                    trailingIcon = {
                                        if (search.isNotEmpty()) {
                                            IconButton(
                                                onClick = { search = "" }
                                            ) {
                                                Icon(Icons.Default.Close, null)
                                            }
                                        }
                                    }
                                )

                                LazyRow(
                                    horizontalArrangement =
                                        Arrangement.spacedBy(8.dp)
                                ) {
                                    item {
                                        FilterChip(
                                            selected = category == 0L,
                                            onClick = { category = 0L },
                                            label = { Text("Все") }
                                        )
                                    }

                                    items(categories, key = { it.id }) { cat ->
                                        FilterChip(
                                            selected = category == cat.id,
                                            onClick = {
                                                category =
                                                    if (category == cat.id) 0L
                                                    else cat.id
                                            },
                                            label = {
                                                Text("${cat.emoji} ${cat.name}")
                                            }
                                        )
                                    }
                                }

                                LazyRow(
                                    horizontalArrangement =
                                        Arrangement.spacedBy(6.dp)
                                ) {
                                    items((10 downTo 1).toList()) { n ->
                                        FilterChip(
                                            selected = rating == n,
                                            onClick = {
                                                rating =
                                                    if (rating == n) 0 else n
                                            },
                                            label = {
                                                Text(
                                                    "★ $n",
                                                    color = ratingColor(n),
