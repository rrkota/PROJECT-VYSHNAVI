package com.vyshnavi.yolov3detection

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import android.media.Image
import java.io.ByteArrayOutputStream

/**
 * Convert CameraX ImageProxy (YUV_420_888) to RGB Bitmap for TFLite.
 * NV21 layout: Y plane + interleaved VU.
 */
fun imageProxyToBitmap(image: Image): Bitmap? {
    if (image.format != ImageFormat.YUV_420_888) return null
    val w = image.width
    val h = image.height
    val yPlane = image.planes[0]
    val uPlane = image.planes[1]
    val vPlane = image.planes[2]
    val ySize = yPlane.buffer.remaining()
    val uvSize = w * h / 2
    val nv21 = ByteArray(ySize + uvSize)
    yPlane.buffer.get(nv21, 0, ySize)
    val vBuffer = vPlane.buffer
    val uBuffer = uPlane.buffer
    val uvIndex = ySize
    var i = 0
    while (i < w * h / 4) {
        if (vBuffer.hasRemaining()) nv21[uvIndex + 2 * i] = vBuffer.get()
        if (uBuffer.hasRemaining()) nv21[uvIndex + 2 * i + 1] = uBuffer.get()
        i++
    }
    return try {
        val yuvImage = YuvImage(nv21, ImageFormat.NV21, w, h, null)
        val out = ByteArrayOutputStream()
        yuvImage.compressToJpeg(Rect(0, 0, w, h), 85, out)
        BitmapFactory.decodeByteArray(out.toByteArray(), 0, out.size())
    } catch (e: Exception) {
        null
    }
}
