package com.carsgooner.tolyan

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import kotlinx.coroutines.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditor(
    product: ProductEntity?,
    categories: List<CategoryEntity>,
    dao: AppDao,
    onClose: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by rememberSaveable { mutableStateOf(product?.name ?: "") }
    var brand by rememberSaveable { mutableStateOf(product?.brand ?: "") }
    var store by rememberSaveable { mutableStateOf(product?.store ?: "") }
    var price by rememberSaveable {
        mutableStateOf(product?.price?.toString() ?: "")
    }
    var category by rememberSaveable {
        mutableLongStateOf(product?.categoryId ?: 16L)
    }
    var rating by rememberSaveable {
        mutableIntStateOf(product?.rating ?: 7)
    }
    var comment by rememberSaveable {
        mutableStateOf(product?.comment ?: "")
    }
    var spans by rememberSaveable {
        mutableStateOf(product?.spansJson ?: "[]")
    }
    var photo by rememberSaveable {
        mutableStateOf(product?.photoPath)
    }
    var favorite by rememberSaveable {
        mutableStateOf(product?.isFavorite ?: false)
    }
    var status by rememberSaveable {
        mutableStateOf(product?.repurchase ?: "MAYBE")
    }
    var date by rememberSaveable {
        mutableLongStateOf(product?.createdAt ?: System.currentTimeMillis())
    }
    var cameraPath by rememberSaveable { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var newCategory by remember { mutableStateOf(false) }
    var categoryName by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var loadingPhoto by remember { mutableStateOf(false) }

    fun newPhoto(): File {
        val dir = File(ctx.filesDir, "photos").apply { mkdirs() }
        return File(dir, "${UUID.randomUUID()}.jpg")
    }

    fun replacePhoto(path: String?) {
        if (photo != product?.photoPath && photo != path)
            photo?.let { File(it).delete() }
        photo = path
    }

    fun cancel() {
        if (saving || loadingPhoto) return
        if (photo != product?.photoPath)
            photo?.let { File(it).delete() }
        onClose()
    }

    BackHandler { cancel() }

    val camera = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && cameraPath.isNotEmpty())
            replacePhoto(cameraPath)
        else if (cameraPath.isNotEmpty())
            File(cameraPath).delete()
        cameraPath = ""
    }

    val gallery = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            loadingPhoto = true
            val file = newPhoto()
            try {
                withContext(Dispatchers.IO) {
                    ctx.contentResolver.openInputStream(uri)?.use { input ->
                        file.outputStream().use { input.copyTo(it) }
                    } ?: error("Нет доступа к фото")
                }
                replacePhoto(file.absolutePath)
            } catch (e: Exception) {
                file.delete()
                error = "Не удалось загрузить фотографию"
            } finally {
                loadingPhoto = false
            }
        }
    }

    fun save() {
        if (name.isBlank()) {
            error = "Введи название продукта"
            return
        }

        val amount = price.trim().replace(',', '.').toDoubleOrNull()

        if (price.isNotBlank() &&
            (amount == null || !amount.isFinite() || amount < 0)
        ) {
            error = "Проверь цену"
            return
        }

        if (saving || loadingPhoto) return
        saving = true

        scope.launch {
            try {
                dao.upsertProduct(
                    ProductEntity(
                        id = product?.id ?: 0,
                        name = name.trim(),
                        brand = brand.trim(),
                        store = store.trim(),
                        price = amount,
                        categoryId = category,
                        rating = rating,
                        comment = comment,
                        spansJson = spans,
                        photoPath = photo,
                        isFavorite = favorite,
                        repurchase = status,
                        createdAt = date
                    )
                )
                if (product?.photoPath != photo)
                    product?.photoPath?.let { File(it).delete() }
                onClose()
            } catch (e: Exception) {
                error = "Не удалось сохранить запись"
                saving = false
            }
        }
    }

    if (newCategory) {
        AlertDialog(
            onDismissRequest = { newCategory = false },
            title = { Text("Новая категория") },
            text = {
                OutlinedTextField(
                    value = categoryName,
                    onValueChange = { categoryName = it },
                    label = { Text("Название") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = categoryName.isNotBlank(),
                    onClick = {
                        scope.launch {
                            category = dao.insertCategory(
                                CategoryEntity(
                                    name = categoryName.trim(),
                                    isCustom = true
                                )
                            )
                            categoryName = ""
                            newCategory = false
                        }
                    }
                ) { Text("Добавить") }
            },
            dismissButton = {
                TextButton(onClick = { newCategory = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (product == null) "Новый продукт"
                        else "Редактирование"
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { cancel() }) {
                        Icon(Icons.Default.Close, "Закрыть")
                    }
                },
                actions = {
                    IconButton(onClick = { favorite = !favorite }) {
                        Icon(
                            if (favorite) Icons.Default.Favorite
                            else Icons.Default.FavoriteBorder,
                            "Избранное",
                            tint = if (favorite)
                                androidx.compose.ui.graphics.Color(0xFFFF647C)
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        enabled = !saving && !loadingPhoto,
                        onClick = { save() }
                    ) {
                        Icon(Icons.Default.Check, "Сохранить")
                    }
                }
            )
        }
    ) { padding ->
        BoxWithConstraints(
            Modifier.fillMaxSize().padding(padding)
        ) {
            val wide = maxWidth >= 720.dp

            Column(
                Modifier.fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val photoBlock: @Composable () -> Unit = {
                    Column {
                        Box(
                            Modifier.fillMaxWidth()
                                .height(if (wide) 300.dp else 200.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable(enabled = !loadingPhoto) {
                                    gallery.launch("image/*")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                loadingPhoto -> CircularProgressIndicator()
                                photo != null -> AsyncImage(
                                    model = File(photo!!),
                                    contentDescription = name,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                else -> Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Default.AddAPhoto,
                                        null,
                                        Modifier.size(44.dp)
                                    )
                                    Text("Добавить фотографию")
                                }
                            }
                        }

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            IconButton(
                                enabled = !loadingPhoto,
                                onClick = {
                                    try {
                                        val file = newPhoto()
                                        cameraPath = file.absolutePath
                                        camera.launch(
                                            FileProvider.getUriForFile(
                                                ctx,
                                                "${ctx.packageName}.fileprovider",
                                                file
                                            )
                                        )
                                    } catch (e: Exception) {
                                        error = "Камера недоступна"
                                    }
                                }
                            ) {
                                Icon(Icons.Default.CameraAlt, "Камера")
                            }

                            IconButton(
                                enabled = !loadingPhoto,
                                onClick = { gallery.launch("image/*") }
                            ) {
                                Icon(Icons.Default.PhotoLibrary, "Галерея")
                            }

                            if (photo != null) {
                                IconButton(onClick = { replacePhoto(null) }) {
                                    Icon(Icons.Default.Delete, "Удалить фото")
                                }
                            }
                        }
                    }
                }

                val fields: @Composable () -> Unit = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EditorField("Название продукта", name) { name = it }
                        EditorField("Бренд", brand) { brand = it }

                        Box {
                            val cat = categories.find { it.id == category }

                            OutlinedButton(
                                onClick = { menu = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${cat?.emoji ?: "📦"} ${cat?.name ?: "Другое"}")
                                Icon(Icons.Default.ArrowDropDown, null)
                            }

                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem(
                                    text = { Text("＋ Новая категория") },
                                    onClick = {
                                        menu = false
                                        newCategory = true
                                    }
                                )
                                categories.forEach { item ->
                                    DropdownMenuItem(
                                        text = {
                                            Text("${item.emoji} ${item.name}")
                                        },
                                        onClick = {
                                            category = item.id
                                            menu = false
                                        }
                                    )
                                }
                            }
                        }

                        Text(
                            "$rating/10 — ${ratingLabel(rating)}",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = ratingColor(rating)
                        )

                        Slider(
                            value = rating.toFloat(),
                            onValueChange = {
                                rating = kotlin.math.round(it).toInt()
                            },
                            valueRange = 1f..10f,
                            steps = 8,
                            colors = SliderDefaults.colors(
                                thumbColor = ratingColor(rating),
                                activeTrackColor = ratingColor(rating)
                            )
                        )
                    }
                }

                if (wide) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Box(Modifier.weight(1f)) { photoBlock() }
                        Box(Modifier.weight(1f)) { fields() }
                    }
                } else {
                    photoBlock()
                    fields()
                }

                Text("Комментарий", fontWeight = FontWeight.Bold)

                RichCommentEditor(
                    text = comment,
                    spansJson = spans,
                    onChange = { text, formatting ->
                        comment = text
                        spans = formatting
                    }
                )

                Text("Куплю ещё?", fontWeight = FontWeight.Bold)

                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RepurchaseStatus.entries.forEach { item ->
                        FilterChip(
                            selected = status == item.name,
                            onClick = { status = item.name },
                            label = { Text(item.title) }
                        )
                    }
                }

                EditorField("Цена, ₽", price) { price = it }
                EditorField("Магазин", store) { store = it }

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val c = Calendar.getInstance().apply {
                            timeInMillis = date
                        }
                        DatePickerDialog(
                            ctx,
                            { _, y, m, d ->
                                c.set(y, m, d)
                                date = c.timeInMillis
                            },
                            c.get(Calendar.YEAR),
                            c.get(Calendar.MONTH),
                            c.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }
                ) {
                    Icon(Icons.Default.CalendarMonth, null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        SimpleDateFormat(
                            "dd.MM.yyyy", Locale.getDefault()
                        ).format(Date(date))
                    )
                }

                if (error.isNotEmpty()) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                }

                Button(
                    onClick = { save() },
                    enabled = !saving && !loadingPhoto,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text(
                        if (saving) "Сохранение…" else "Сохранить продукт",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun EditorField(
    title: String,
    value: String,
    change: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = change,
        label = { Text(title) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    )
}
