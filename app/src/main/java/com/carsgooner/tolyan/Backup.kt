package com.carsgooner.tolyan

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.*
import kotlinx.serialization.*
import kotlinx.serialization.json.Json
import java.io.*
import java.util.UUID
import java.util.zip.*

@kotlinx.serialization.Serializable
data class DiaryBackup(
    val version: Int = 1,
    val products: List<ProductEntity>,
    val categories: List<CategoryEntity>,
    val settings: AppSettings
)

object Backup {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun export(
        ctx: Context,
        uri: Uri,
        dao: AppDao,
        prefs: AppSettings
    ) = withContext(Dispatchers.IO) {
        val products = dao.getAllProductsOnce()
        val categories = dao.getAllCategoriesOnce()
        val output = requireNotNull(ctx.contentResolver.openOutputStream(uri))

        ZipOutputStream(BufferedOutputStream(output)).use { zip ->
            val entries = products.map { p ->
                val file = p.photoPath?.let { File(it) }
                if (file != null && file.isFile) {
                    val name = "photos/${p.id}.jpg"
                    zip.putNextEntry(ZipEntry(name))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                    p.copy(photoPath = name)
                } else p.copy(photoPath = null)
            }

            val backup = DiaryBackup(
                products = entries,
                categories = categories,
                settings = prefs
            )

            zip.putNextEntry(ZipEntry("diary.json"))
            zip.write(json.encodeToString(backup).toByteArray())
            zip.closeEntry()
        }
    }

    suspend fun restore(
        ctx: Context,
        uri: Uri,
        dao: AppDao,
        manager: SettingsManager
    ) = withContext(Dispatchers.IO) {
        val dir = File(ctx.filesDir, "photos").apply { mkdirs() }
        val photos = mutableMapOf<String, File>()
        var backup: DiaryBackup? = null
        var committed = false
        var total = 0L

        fun readEntry(zip: ZipInputStream, out: OutputStream, limit: Long) {
            val buffer = ByteArray(32768)
            var size = 0L
            while (true) {
                val n = zip.read(buffer)
                if (n < 0) break
                size += n
                total += n
                require(size <= limit && total <= 2_000_000_000L)
                out.write(buffer, 0, n)
            }
        }

        try {
            val input = requireNotNull(ctx.contentResolver.openInputStream(uri))

            ZipInputStream(BufferedInputStream(input)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    when {
                        entry.name == "diary.json" -> {
                            require(backup == null)
                            val bytes = ByteArrayOutputStream()
                            readEntry(zip, bytes, 32_000_000L)
                            backup = json.decodeFromString<DiaryBackup>(
                                bytes.toString("UTF-8")
                            )
                        }

                        entry.name.matches(Regex("photos/[0-9]+\\.jpg")) -> {
                            require(entry.name !in photos && photos.size < 20000)
                            val file = File(dir, "${UUID.randomUUID()}.jpg")
                            photos[entry.name] = file
                            file.outputStream().use {
                                readEntry(zip, it, 100_000_000L)
                            }
                        }

                        else -> error("Неизвестный файл")
                    }
                    zip.closeEntry()
                }
            }

            val data = requireNotNull(backup)
            require(data.version == 1)
            require(data.categories.isNotEmpty())
            require(data.categories.map { it.id }.distinct().size ==
                data.categories.size)
            require(data.products.map { it.id }.distinct().size ==
                data.products.size)

            val ids = data.categories.map { it.id }.toSet()
            require(ids.all { it > 0 })

            val restored = data.products.map { p ->
                require(p.id > 0 && p.rating in 1..10)
                require(p.categoryId in ids && p.name.isNotBlank())
                val path = p.photoPath?.let {
                    require(it == "photos/${p.id}.jpg")
                    requireNotNull(photos[it]).absolutePath
                }
                p.copy(photoPath = path)
            }

            val old = dao.getAllProductsOnce()
            val db = AppDatabase.get(ctx)

            db.withTransaction {
                dao.clearProducts()
                dao.clearCategories()
                dao.insertCategories(data.categories)
                restored.forEach { dao.upsertProduct(it) }
            }

            committed = true
            manager.save(data.settings)

            old.forEach { p ->
                p.photoPath?.let { File(it).delete() }
            }
            val used = restored.mapNotNull { it.photoPath }.toSet()
            photos.values.filter { it.absolutePath !in used }
                .forEach { it.delete() }

        } finally {
            if (!committed) photos.values.forEach { it.delete() }
        }
    }

    suspend fun clear(
        ctx: Context,
        dao: AppDao,
        manager: SettingsManager
    ) = withContext(Dispatchers.IO) {
        AppDatabase.get(ctx).withTransaction {
            dao.clearProducts()
            dao.clearCategories()
            dao.insertCategories(DEFAULT_CATEGORIES)
        }
        File(ctx.filesDir, "photos").deleteRecursively()
        manager.reset()
    }
}
