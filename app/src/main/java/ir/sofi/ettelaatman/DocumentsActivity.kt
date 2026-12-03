package ir.sofi.ettelaatman

import android.content.ContentResolver
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

private data class StoredDocument(
    val id: String,
    val name: String,
    val fileName: String,
    val mimeType: String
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
                    onDelete = { document -> deleteDocument(document) },
                    onBack = { finish() }
                )
            }
        }
    }

    private fun importDocuments(uris: List<Uri>) {
        uris.forEach { uri ->
            try {
                val name = queryDisplayName(contentResolver, uri) ?: "document-${System.currentTimeMillis()}"
                val id = UUID.randomUUID().toString()
                val extension = name.substringAfterLast('.', "").takeIf { it.isNotBlank() }?.let { ".$it" } ?: ""
                val target = File(storageDir, "$id$extension")
                contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                } ?: return@forEach
                val mime = contentResolver.getType(uri) ?: "application/octet-stream"
                documents.add(StoredDocument(id, name, target.name, mime))
            } catch (_: Exception) {
                // A failed import is skipped; existing archive entries remain untouched.
            }
        }
        saveDocuments()
    }

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? {
        return resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    private fun deleteDocument(document: StoredDocument) {
        File(storageDir, document.fileName).delete()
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
                    item.optString("mimeType", "application/octet-stream")
                )
                if (File(storageDir, entry.fileName).exists()) documents.add(entry)
            }
        } catch (_: Exception) {
            // Ignore malformed metadata rather than crashing the app.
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
    onDelete: (StoredDocument) -> Unit,
    onBack: () -> Unit
) {
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> if (uris.isNotEmpty()) onImport(uris) }
    val pendingDelete = remember { androidx.compose.runtime.mutableStateOf<StoredDocument?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("بایگانی مدارک") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("بازگشت") }
                }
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
                        "یک کپی از فایل انتخابی در فضای اختصاصی برنامه ذخیره می‌شود؛ فایل اصلی گوشی دست‌نخورده می‌ماند.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = { picker.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null)
                        Text(" افزودن فایل یا عکس")
                    }
                }
            }
            Text("فایل‌های بایگانی‌شده: ${documents.size}", style = MaterialTheme.typography.titleMedium)
            if (documents.isEmpty()) {
                Text("هنوز مدرکی اضافه نکرده‌اید.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(documents, key = { it.id }) { document ->
                        Card {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.InsertDriveFile, contentDescription = null)
                                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                    Text(document.name, style = MaterialTheme.typography.bodyMedium)
                                    Text(document.mimeType, style = MaterialTheme.typography.labelSmall)
                                }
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
