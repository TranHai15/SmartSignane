package com.gosmartsignage.player.base

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract

class PickFileResultLauncher(private val fileType: String) : IActivityResultLauncher<Uri?, Uri?>() {
    override fun getActivityContract(): ActivityResultContract<Uri?, Uri?> {
        return PickFileResultContracts(fileType)
    }

    class PickFileResultContracts(private val fileType: String) : ActivityResultContract<Uri?, Uri?>() {
        override fun createIntent(context: Context, input: Uri?): Intent {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
            intent.type = fileType
            return intent
        }

        override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
            if (intent?.dataString != null) {
                return Uri.parse(intent.dataString)
            }

            return null
        }

    }
}