package com.gosmartsignage.player.network

import okhttp3.RequestBody
import okio.Buffer

fun RequestBody.convertToString(): String {
    val buffer = Buffer()
    this.writeTo(buffer)
    var bodyString = buffer.readUtf8()

    bodyString = bodyString.replace("\\u003d", "=")

    return bodyString
}