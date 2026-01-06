package com.gosmartsignage.player.media

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.util.Log
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import com.gosmartsignage.player.BuildConfig
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.utils.FileUtils.getUrlFromFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * PPTX Renderer - Render PPTX bằng cách gọi ứng dụng ngoài
 */
class PptxRenderer : MediaRenderer {

    private var currentContainer: ViewGroup? = null

    companion object {
        private const val TAG = "PptxRenderer"
    }

    override fun render(container: ViewGroup, media: Media) {
        Log.d(TAG, "========== PPTX RENDER START ==========")
        Log.d(TAG, "[render] Media URL: ${media.urlFile}")
        
        currentContainer = container
        
        // Remove old views
        container.removeAllViews()
        
        // Tạo layout hiển thị thông báo
        val layout = LinearLayout(container.context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
        }

        val textView = TextView(container.context).apply {
            text = "Đang mở trình chiếu bằng ứng dụng ngoài...\n(Vui lòng cài đặt PowerPoint hoặc WPS Office nếu chưa có)"
            setTextColor(Color.WHITE)
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
        }

        val button = Button(container.context).apply {
            text = "Mở lại file PPTX"
            setOnClickListener {
                val filePath = getUrlFromFile(context, media.urlFile ?: "")
                if (filePath.isNotBlank()) {
                    openExternalApp(context, filePath)
                }
            }
        }

        layout.addView(textView)
        layout.addView(button)
        container.addView(layout)
        
        // Load content và mở app ngoài
        val filePath = getUrlFromFile(container.context, media.urlFile ?: "")
        if (filePath.isNotBlank()) {
            Log.d(TAG, "[render] Loading content from: $filePath")
            openExternalApp(container.context, filePath)
        } else {
            Log.e(TAG, "[render] ERROR: File path is blank")
            textView.text = "Lỗi: Không tìm thấy file PPTX"
        }
        
        Log.d(TAG, "========== PPTX RENDER COMPLETE ==========")
    }

    private fun openExternalApp(context: Context, filePath: String) {
        try {
            val file = File(filePath)
            if (!file.exists()) {
                Log.e(TAG, "File not found: $filePath")
                Toast.makeText(context, "File không tồn tại!", Toast.LENGTH_SHORT).show()
                return
            }

            val uri = FileProvider.getUriForFile(
                context,
                BuildConfig.APPLICATION_ID + ".provider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.openxmlformats-officedocument.presentationml.presentation")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            Log.d(TAG, "Launching external app for URI: $uri")
            context.startActivity(intent)

        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "No application found to handle PPTX", e)
            Toast.makeText(context, "Không tìm thấy ứng dụng đọc file PPTX!", Toast.LENGTH_LONG).show()
            
            // Fallback: Thử mở bằng Google Docs Viewer trên trình duyệt (nếu có mạng)
            // Hoặc gợi ý user cài app
        } catch (e: Exception) {
            Log.e(TAG, "Error opening external app: ${e.message}", e)
            Toast.makeText(context, "Lỗi khi mở file: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override suspend fun preload(media: Media): Boolean {
        return withContext(Dispatchers.IO) {
             val context = com.gosmartsignage.player.MainApplication.getApplicationContext()
             val filePath = getUrlFromFile(context, media.urlFile ?: "")
             File(filePath).exists()
        }
    }

    override fun release() {
        Log.d(TAG, "========== PPTX RELEASE START ==========")
        currentContainer?.removeAllViews()
        currentContainer = null
        Log.d(TAG, "========== PPTX RELEASE COMPLETE ==========")
    }

    override fun pause() {
        // Không thể pause app ngoài
    }

    override fun resume() {
        // Không thể resume app ngoài
    }

    override fun setVolume(volume: Float) {
        // App ngoài tự quản lý volume
    }
}
