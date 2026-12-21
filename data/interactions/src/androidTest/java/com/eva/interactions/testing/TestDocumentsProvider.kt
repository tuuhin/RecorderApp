package com.eva.interactions.testing

import android.database.Cursor
import android.database.MatrixCursor
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsProvider
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

class TestDocumentsProvider : DocumentsProvider() {

    override fun onCreate(): Boolean = true

    override fun queryRoots(projection: Array<out String>?): Cursor {
        val columns = projection ?: arrayOf(
            DocumentsContract.Root.COLUMN_ROOT_ID,
            DocumentsContract.Root.COLUMN_DOCUMENT_ID,
            DocumentsContract.Root.COLUMN_TITLE,
            DocumentsContract.Root.COLUMN_FLAGS,
            DocumentsContract.Root.COLUMN_MIME_TYPES,
        )

        return MatrixCursor(columns).apply {
            addRow(
                columns.map<String, Any?> { column ->
                    when (column) {
                        DocumentsContract.Root.COLUMN_ROOT_ID -> ROOT_ID
                        DocumentsContract.Root.COLUMN_DOCUMENT_ID -> ROOT_ID
                        DocumentsContract.Root.COLUMN_TITLE -> "Test folder"
                        DocumentsContract.Root.COLUMN_FLAGS -> DocumentsContract.Root.FLAG_SUPPORTS_CREATE or DocumentsContract.Root.FLAG_SUPPORTS_IS_CHILD
                        DocumentsContract.Root.COLUMN_MIME_TYPES -> "*/*"
                        else -> null
                    }
                }.toTypedArray(),
            )
        }
    }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        val file = requireFile(documentId)
        val columns = projection ?: DEFAULT_DOCUMENT_PROJECTION
        return MatrixCursor(columns).apply {
            addDocumentRow(this, columns, documentId, file)
        }
    }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val parent = requireFile(parentDocumentId)
        if (!parent.isDirectory) throw FileNotFoundException(parentDocumentId)

        val columns = projection ?: DEFAULT_DOCUMENT_PROJECTION
        return MatrixCursor(columns).apply {
            parent.listFiles()
                ?.sortedBy(File::getName)
                ?.forEach { child -> addDocumentRow(this, columns, child.name, child) }
        }
    }

    override fun createDocument(
        parentDocumentId: String,
        mimeType: String,
        displayName: String,
    ): String {
        if (parentDocumentId != ROOT_ID) throw FileNotFoundException(parentDocumentId)

        val file = File(rootDirectory(), displayName)
        if (file.exists()) throw IOException("Document already exists: $displayName")
        if (!file.createNewFile()) throw IOException("Could not create document: $displayName")
        return file.name
    }

    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?,
    ): ParcelFileDescriptor {
        val file = requireFile(documentId)
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.parseMode(mode))
    }

    override fun deleteDocument(documentId: String) {
        val file = requireFile(documentId)
        if (!file.delete()) throw FileNotFoundException(documentId)
    }

    override fun isChildDocument(parentDocumentId: String, documentId: String): Boolean {
        return parentDocumentId == ROOT_ID && fileFor(documentId)?.exists() == true
    }

    private fun requireFile(documentId: String): File {
        return fileFor(documentId)?.takeIf(File::exists) ?: throw FileNotFoundException(documentId)
    }

    private fun fileFor(documentId: String): File? {
        return if (documentId == ROOT_ID) {
            rootDirectory()
        } else {
            val root = rootDirectory().canonicalFile
            val candidate = File(root, documentId).canonicalFile
            candidate.takeIf { it.parentFile == root }
        }
    }

    private fun rootDirectory(): File {
        val context = requireNotNull(context)
        return File(context.cacheDir, ROOT_DIRECTORY_NAME).apply { mkdirs() }
    }

    private fun addDocumentRow(
        cursor: MatrixCursor,
        columns: Array<out String>,
        documentId: String,
        file: File,
    ) {
        cursor.addRow(
            columns.map<String, Any?> { column ->
                when (column) {
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID -> documentId
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME -> file.name
                    DocumentsContract.Document.COLUMN_MIME_TYPE -> if (file.isDirectory) {
                        DocumentsContract.Document.MIME_TYPE_DIR
                    } else {
                        MimeTypeMap.getSingleton()
                            .getMimeTypeFromExtension(file.extension.lowercase())
                            ?: "application/octet-stream"
                    }

                    DocumentsContract.Document.COLUMN_SIZE -> if (file.isFile) file.length() else null
                    DocumentsContract.Document.COLUMN_LAST_MODIFIED -> file.lastModified()
                    DocumentsContract.Document.COLUMN_FLAGS -> if (file.isDirectory) {
                        DocumentsContract.Document.FLAG_DIR_SUPPORTS_CREATE or
                            DocumentsContract.Document.FLAG_SUPPORTS_DELETE
                    } else {
                        DocumentsContract.Document.FLAG_SUPPORTS_WRITE or
                            DocumentsContract.Document.FLAG_SUPPORTS_DELETE
                    }

                    else -> null
                }
            }.toTypedArray(),
        )
    }

    companion object {
        const val ROOT_ID = "root"

        private const val ROOT_DIRECTORY_NAME = "test_document_export"

        private val DEFAULT_DOCUMENT_PROJECTION = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_FLAGS,
        )
    }
}
