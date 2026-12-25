package com.topwuther.tpmscenter.extensions

fun Int.toByteArrayLE(): ByteArray =
    byteArrayOf(
        (this and 0xFF).toByte(),
        ((this shr 8) and 0xFF).toByte()
    )