package ir.sofi.ettelaatman

import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

private data class StoredDocument(
    val id: String,
    val name: String,
    val fileName: String,
    val mimeType: String,
    val category: String
)

class DocumentsActivity : ComponentActivity() {
    private val documents = mutableStateListOf<StoredDocument>()
    private val storageDir by lazy { File(filesDir, "documents").apply { mkdirs() } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadDocuments()
        setContent {
            MaterialTheme {
                DocumentsScreen(
                    documents = documents,
                    onImport = { uris -> importDocuments(uris) },
                    onOpen = { document -> openDocument(document) },
                    onDelete = { document -> deleteDocument(document) },
                    onBack = { finish() }
                )
            }
        }
    }

    private fun importDocuments(uris: List<Uri>) {
        var imported = 0
        var failed = 0
        uris.forEach { uri ->
            var target: File? = null
            try {
                val name = queryDisplayName(contentResolver, uri) ?: "document-${System.currentTimeMillis()}"
                val id = UUID.randomUUID().toString()
                val extension = name.substringAfterLast('.', "").takeIf { it.isNotBlank() }?.let { ".$it" } ?: ""
                target = File(storageDir, "$id$extension")
                val copiedBytes = contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                } ?: 0L
                if (copiedBytes <= 0L || !target.exists() || target.length() == 0L) {
                    target.delete()
                    failed++
                    return@forEach
                }
                val mime = contentResolver.getType(uri) ?: "application/octet-stream"
                val category = when {
                    mime.startsWith("image/") -> "تصاویر"
                    mime == "application/pdf" -> "اسناد PDF"
                    else -> "سایر مدارک"
                }
                documents.add(StoredDocument(id, name, target.name, mime, category))
                imported++
            } catch (_: Exception) {
                target?.delete()
                failed++
            }
        }
        saveDocuments()
        val message = when {
            failed == 0 -> "$imported فایل با موفقیت اضافه شد"
            imported == 0 -> "افزودن فایل‌ها ناموفق بود؛ فضای ذخیره‌سازی و دسترسی فایل را بررسی کنید"
            else -> "$imported فایل اضافه شد؛ $failed فایل ناموفق بود"
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? {
        return resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    private fun openDocument(document: StoredDocument) {
        try {
            val file = File(storageDir, document.fileName)
            if (!file.exists()) {
                Toast.makeText(this, "فایل پیدا نشد؛ فهرست را دوباره باز کنید", Toast.LENGTH_LONG).show()
                loadDocuments()
                return
            }
            val contentUri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, document.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "برنامه‌ای برای باز کردن این نوع فایل نصب نیست", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(this, "باز کردن فایل ممکن نشد", Toast.LENGTH_LONG).show()
        }
    }

    private fun deleteDocument(document: StoredDocument) {
        val file = File(storageDir, document.fileName)
        if (file.exists() && !file.delete()) {
            Toast.makeText(this, "حذف فایل انجام نشد", Toast.LENGTH_LONG).show()
            return
        }
        documents.removeAll { it.id == document.id }
        saveDocuments()
    }

    private fun loadDocuments() {
        documents.clear()
        val raw = getSharedPreferences("document_archive", MODE_PRIVATE).getString("items", "[]") ?: "[]"
        try {
            val array = JSONArray(raw)
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val entry = StoredDocument(
                    item.getString("id"),
                    item.getString("name"),
                    item.getString("fileName"),
                    item.optString("mimeType", "application/octet-stream"),
                    item.optString("category", "سایر مدارک")
                )
                if (File(storageDir, entry.fileName).exists()) documents.add(entry)
            }
        } catch (_: Exception) {
            Toast.makeText(this, "خواندن فهرست مدارک با مشکل روبه‌رو شد", Toast.LENGTH_LONG).show()
        }
    }

    private fun saveDocuments() {
        val array = JSONArray()
        documents.forEach { item ->
            array.put(JSONObject().apply {
                put("id", item.id)
                put("name", item.name)
                put("fileName", item.fileName)
                put("mimeType", item.mimeType)
                put("category", item.category)
            })
        }
        getSharedPreferences("document_archive", MODE_PRIVATE)
            .edit().putString("items", array.toString()).apply()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DocumentsScreen(
    documents: List<StoredDocument>,
    onImport: (List<Uri>) -> Unit,
    onOpen: (StoredDocument) -> Unit,
    onDelete: (StoredDocument) -> Unit,
    onBack: () -> Unit
) {
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> if (uris.isNotEmpty()) onImport(uris) }
    val pendingDelete = remember { androidx.compose.runtime.mutableStateOf<StoredDocument?>(null) }
    val searchQuery = remember { androidx.compose.runtime.mutableStateOf("") }
    val filteredDocuments = documents.filter { document ->
        document.name.contains(searchQuery.value.trim(), ignoreCase = true) ||
            document.category.contains(searchQuery.value.trim(), ignoreCase = true)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("بایگانی مدارک") },
                navigationIcon = { TextButton(onClick = onBack) { Text("بازگشت") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Archive, contentDescription = null)
                    Text("مدارک مهمتان را یک‌جا نگهداری کنید", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "از فایل انتخابی یک کپی امن در فضای اختصاصی برنامه ساخته می‌شود؛ فایل اصلی گوشی دست‌نخورده می‌ماند.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = { picker.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null)
                        Text(" افزودن فایل یا عکس")
                    }
                }
            }
            OutlinedTextField(
                value = searchQuery.value,
                onValueChange = { searchQuery.value = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("جست‌وجو در نام یا دسته مدرک") }
            )
            Text("نمایش ${filteredDocuments.size} از ${documents.size} فایل", style = MaterialTheme.typography.titleMedium)
            if (documents.isEmpty()) {
                Text("هنوز مدرکی اضافه نکرده‌اید.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (filteredDocuments.isEmpty()) {
                Text("مدرکی با این عبارت پیدا نشد.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredDocuments, key = { it.id }) { document ->
                        Card {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.InsertDriveFile, contentDescription = null)
                                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                    Text(document.name, style = MaterialTheme.typography.bodyMedium)
                                    Text(document.category + " • " + document.mimeType, style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(onClick = { onOpen(document) }) { Text("باز کردن") }
                                OutlinedButton(onClick = { pendingDelete.value = document }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    pendingDelete.value?.let { document ->
        AlertDialog(
            onDismissRequest = { pendingDelete.value = null },
            title = { Text("حذف از بایگانی؟") },
            text = { Text("فقط کپی ذخیره‌شده در برنامه حذف می‌شود و فایل اصلی گوشی پاک نخواهد شد.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(document)
                    pendingDelete.value = null
                }) { Text("حذف کپی") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete.value = null }) { Text("انصراف") }
            }
        )
    }
}
