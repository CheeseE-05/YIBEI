package com.brewkin.beanbook.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.util.zip.CRC32

/** 把卡片 Bitmap 存进系统相册（MediaStore）；API 29+ 用 scoped storage，API 26–28 需要写外部存储权限。 */
object GallerySaver {
    /** AI 插画（透明 PNG）保存到 Pictures/忆杯手记/AI插画。 */
    fun saveAiIllustration(context: Context, bitmap: Bitmap, fileName: String): Result<Uri> = runCatching {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/忆杯手记/AI插画")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("无法写入相册，请检查存储权限")
        resolver.openOutputStream(uri)?.use { out ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) error("图片编码失败")
        } ?: error("无法写入相册，请检查存储权限")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
        }
        uri
    }

    /** 相册与分享共用同一份 PNG 编码，打印图以 300 dpi 标记纸面尺寸。 */
    fun writeCardPng(bitmap: Bitmap, out: OutputStream, printA6: Boolean) {
        if (!printA6) {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) { "图片编码失败" }
            return
        }
        val encoded = ByteArrayOutputStream()
        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, encoded)) { "图片编码失败" }
        val png = encoded.toByteArray()
        val chunks = ByteBuffer.wrap(png)
        chunks.position(8) // 跳过 PNG 签名，查找第一个 IDAT 之前的 pHYs。
        var offset: Int
        var replacedSize: Int
        while (true) {
            offset = chunks.position()
            val size = chunks.int
            val kind = chunks.int
            if (kind == 0x70485973 || kind == 0x49444154) { // pHYs 或 IDAT
                replacedSize = if (kind == 0x70485973) size + 12 else 0
                break
            }
            chunks.position(offset + size + 12)
        }
        val pixelsPerMeter = 11811 // 300 / 0.0254
        val physicalSize = ByteBuffer.allocate(13).putInt(0x70485973)
            .putInt(pixelsPerMeter).putInt(pixelsPerMeter).put(1).array()
        val crc = CRC32().apply { update(physicalSize) }
        DataOutputStream(out).apply {
            write(png, 0, offset)
            writeInt(9)
            write(physicalSize)
            writeInt(crc.value.toInt())
            write(png, offset + replacedSize, png.size - offset - replacedSize)
        }
    }

    fun savePng(context: Context, bitmap: Bitmap, fileName: String, printA6: Boolean = false): Result<Uri> = runCatching {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/YIBEI")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("无法写入相册，请检查存储权限")
        resolver.openOutputStream(uri)?.use { out ->
            writeCardPng(bitmap, out, printA6)
        } ?: error("无法写入相册，请检查存储权限")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
        }
        uri
    }
}
