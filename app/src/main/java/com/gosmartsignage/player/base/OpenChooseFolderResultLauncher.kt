package com.gosmartsignage.player.base

import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts

class OpenChooseFolderResultLauncher: IActivityResultLauncher<Uri?, Uri?>() {

    override fun getActivityContract(): ActivityResultContract<Uri?, Uri?> {
        return ActivityResultContracts.OpenDocumentTree()
    }
}