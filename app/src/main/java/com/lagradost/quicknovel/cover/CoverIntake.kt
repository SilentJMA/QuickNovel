package com.lagradost.quicknovel.cover

enum class CoverFormat(val extension: String) {
    Jpeg("jpg"),
    Png("png"),
    Gif("gif"),
    Webp("webp"),
}

enum class CoverRejection {
    NotAnImage,
    TooLarge,
    Unreadable,
}

const val MAX_COVER_BYTES: Int = 8 * 1024 * 1024

private val jpegMagic = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())
private val pngMagic = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
private val gif87aMagic = byteArrayOf(0x47, 0x49, 0x46, 0x38, 0x37, 0x61)
private val gif89aMagic = byteArrayOf(0x47, 0x49, 0x46, 0x38, 0x39, 0x61)
private val riffMagic = byteArrayOf(0x52, 0x49, 0x46, 0x46)
private val webpMagic = byteArrayOf(0x57, 0x45, 0x42, 0x50)

fun sniffCoverFormat(bytes: ByteArray): CoverFormat? = when {
    bytes.startsWith(jpegMagic) -> CoverFormat.Jpeg
    bytes.startsWith(pngMagic) -> CoverFormat.Png
    bytes.startsWith(gif87aMagic) || bytes.startsWith(gif89aMagic) -> CoverFormat.Gif
    bytes.isWebp() -> CoverFormat.Webp
    else -> null
}

fun intakeDecision(bytes: ByteArray): CoverRejection? = when {
    bytes.size > MAX_COVER_BYTES -> CoverRejection.TooLarge
    sniffCoverFormat(bytes) == null -> CoverRejection.NotAnImage
    else -> null
}

fun coverFileName(bookId: Int): String = "$bookId.img"

private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
    size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }

private fun ByteArray.isWebp(): Boolean =
    size >= 12 && startsWith(riffMagic) && copyOfRange(8, 12).contentEquals(webpMagic)
