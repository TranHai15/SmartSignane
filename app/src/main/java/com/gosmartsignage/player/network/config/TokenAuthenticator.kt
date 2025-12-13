package com.gosmartsignage.player.network.config

import android.util.Log
import com.gosmartsignage.player.AppData
import com.gosmartsignage.player.data.repo.CmsRepo
import com.gosmartsignage.player.network.ApiConfig
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

class TokenAuthenticator(private val accessToken: String?) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        Log.e("TokenAuthenticator", "current token: $accessToken")

        if (!isRequestWithAccessToken(response)) {
            return null
        }

        synchronized(this) {
            val newAccessToken = AppData.getInstance().authentInfo?.accessToken
            Log.e("TokenAuthenticator", "authenticate: $newAccessToken")

            if (newAccessToken != accessToken) {
                return newRequestWithAccessToken(response.request, newAccessToken)
            }

            val authentInfo = runBlocking { CmsRepo().connectCMS(AppData.getInstance().cmsDomain)}
            AppData.getInstance().authentInfo = authentInfo

            Log.e("TokenAuthenticator", "updatedAccessToken: ${authentInfo.accessToken}")

            return newRequestWithAccessToken(response.request, authentInfo.accessToken)
        }
    }

    private fun isRequestWithAccessToken(response: Response): Boolean {
        val header = response.request.header("Authorization")
        return header != null && header.startsWith("Bearer")
    }

    private fun newRequestWithAccessToken(request: Request, accessToken: String?): Request {
        return request.newBuilder()
            .header("Authorization", "Bearer $accessToken")
            .build()
    }
}