package com.lumen.client

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.EditText

/**
 * Невидимая активность для двух задач, которые нельзя сделать из оверлея:
 *  - action=music  : выбор аудиофайлов из памяти телефона
 *  - action=rename : ввод названия (в оверлее нет клавиатуры)
 */
class ActionActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        when (intent.getStringExtra("action")) {
            "music" -> {
                val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
                i.addCategory(Intent.CATEGORY_OPENABLE)
                i.type = "audio/*"
                i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                try { startActivityForResult(i, 1) } catch (e: Exception) { finish() }
            }
            "rename" -> showRename()
            else -> finish()
        }
    }

    private fun showRename() {
        val kind = intent.getStringExtra("kind") ?: ""
        val id = intent.getIntExtra("id", 0)
        val et = EditText(this)
        et.setText(intent.getStringExtra("text") ?: "")
        et.setSelection(et.text.length)
        AlertDialog.Builder(this)
            .setTitle("Название")
            .setView(et)
            .setPositiveButton("OK") { _, _ ->
                OverlayService.instance?.onRenamed(kind, id, et.text.toString())
                finish()
            }
            .setNegativeButton("Отмена") { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1 && resultCode == RESULT_OK && data != null) {
            val uris = ArrayList<Uri>()
            val cd = data.clipData
            if (cd != null) {
                for (i in 0 until cd.itemCount) uris.add(cd.getItemAt(i).uri)
            } else {
                val u = data.data
                if (u != null) uris.add(u)
            }
            for (u in uris) {
                try {
                    contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: Exception) { }
                OverlayService.instance?.addTrack(u, nameOf(u))
            }
        }
        finish()
    }

    private fun nameOf(u: Uri): String {
        var n: String? = null
        try {
            contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) n = c.getString(0)
            }
        } catch (_: Exception) { }
        return n ?: u.lastPathSegment ?: "Track"
    }
}
