package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import java.util.Locale

enum class UpiPaymentStatus {
    SUCCESS,
    SUBMITTED,
    FAILURE,
    UNKNOWN
}

data class UpiPaymentResult(
    val status: UpiPaymentStatus,
    val txnId: String = "",
    val approvalRef: String = "",
    val txnRef: String = "",
    val rawResponse: String = ""
) {
    val bestReferenceId: String
        get() = listOf(approvalRef, txnRef, txnId)
            .firstOrNull { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
            .orEmpty()
}

data class ScannedUpiQr(
    val upiId: String,
    val payeeName: String = "",
    val amount: String = "",
    val rawText: String = ""
)

object UpiQrGenerator {

    private val qrDecodeHints = mapOf(
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        DecodeHintType.TRY_HARDER to true
    )

    fun buildUpiUri(
        upiId: String,
        amount: Int,
        orderNote: String = "K9 Dairy Wholesale",
        transactionRef: String? = null
    ): String {
        val formattedAmount = String.format(Locale.US, "%.2f", amount.coerceAtLeast(0).toDouble())
        val base = "upi://pay" +
            "?pa=${Uri.encode(upiId.trim())}" +
            "&pn=${Uri.encode("K9 Dairy Delights")}" +
            "&am=$formattedAmount" +
            "&cu=INR" +
            "&tn=${Uri.encode(orderNote)}"
        return if (!transactionRef.isNullOrBlank()) {
            "$base&tr=${Uri.encode(transactionRef.trim())}"
        } else {
            base
        }
    }

    /**
     * Clean P2P UPI intent without pre-filled amount (&am) or merchant ref (&tr),
     * avoiding NPCI fixed-amount third-party intent bank limit blocks on personal UPI IDs.
     */
    fun buildCleanP2PUpiUri(upiId: String): String {
        return "upi://pay" +
            "?pa=${Uri.encode(upiId.trim())}" +
            "&pn=${Uri.encode("K9 Dairy Delights")}" +
            "&cu=INR"
    }

    fun parseScannedUpiQr(rawValue: String?): ScannedUpiQr? {
        val trimmed = rawValue?.trim().orEmpty()
        if (trimmed.isBlank()) return null

        val parsedUri = runCatching { Uri.parse(trimmed) }.getOrNull()
        val scheme = parsedUri?.scheme?.lowercase(Locale.US).orEmpty()
        if (scheme == "upi" && parsedUri != null) {
            val pa = parsedUri.getQueryParameter("pa")?.trim().orEmpty()
            if (pa.contains("@") && !pa.contains(" ")) {
                return ScannedUpiQr(
                    upiId = pa,
                    payeeName = parsedUri.getQueryParameter("pn")?.trim().orEmpty(),
                    amount = parsedUri.getQueryParameter("am")?.trim().orEmpty(),
                    rawText = trimmed
                )
            }
        }

        val vpaRegex = Regex("^[A-Za-z0-9._-]+@[A-Za-z0-9.-]+$")
        if (vpaRegex.matches(trimmed)) {
            return ScannedUpiQr(
                upiId = trimmed,
                payeeName = "",
                amount = "",
                rawText = trimmed
            )
        }
        return null
    }

    fun decodeQrFromYuvBytes(
        yBytes: ByteArray,
        width: Int,
        height: Int,
        rowStride: Int,
        pixelStride: Int
    ): String? {
        if (width <= 0 || height <= 0 || yBytes.isEmpty()) return null
        val luminance = if (pixelStride == 1 && rowStride == width && yBytes.size >= width * height) {
            yBytes
        } else {
            ByteArray(width * height).also { out ->
                for (row in 0 until height) {
                    val rowOffset = row * rowStride
                    val outOffset = row * width
                    if (pixelStride == 1) {
                        val copyLen = minOf(width, yBytes.size - rowOffset)
                        if (copyLen > 0) {
                            System.arraycopy(yBytes, rowOffset, out, outOffset, copyLen)
                        }
                    } else {
                        for (col in 0 until width) {
                            val srcIdx = rowOffset + col * pixelStride
                            if (srcIdx < yBytes.size) {
                                out[outOffset + col] = yBytes[srcIdx]
                            }
                        }
                    }
                }
            }
        }

        val source = PlanarYUVLuminanceSource(
            luminance,
            width,
            height,
            0,
            0,
            width,
            height,
            false
        )
        return decodeLuminanceSource(source)
    }

    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return null
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        return decodeLuminanceSource(source)
    }

    private fun decodeLuminanceSource(source: com.google.zxing.LuminanceSource): String? {
        val reader = MultiFormatReader().apply { setHints(qrDecodeHints) }
        return runCatching {
            reader.decode(BinaryBitmap(HybridBinarizer(source))).text
        }.getOrNull() ?: runCatching {
            reader.reset()
            reader.decode(BinaryBitmap(GlobalHistogramBinarizer(source))).text
        }.getOrNull()
    }

    fun parseUpiResponse(rawResponse: String?): UpiPaymentResult {
        if (rawResponse.isNullOrBlank()) {
            return UpiPaymentResult(status = UpiPaymentStatus.UNKNOWN)
        }
        val params = mutableMapOf<String, String>()
        rawResponse.split("&").forEach { pair ->
            val parts = pair.split("=", limit = 2)
            if (parts.size == 2) {
                val key = Uri.decode(parts[0]).trim().lowercase(Locale.US)
                val value = Uri.decode(parts[1]).trim()
                params[key] = value
            }
        }
        val statusRaw = params["status"].orEmpty().uppercase(Locale.US)
        val status = when {
            statusRaw == "SUCCESS" -> UpiPaymentStatus.SUCCESS
            statusRaw == "SUBMITTED" || statusRaw == "PENDING" -> UpiPaymentStatus.SUBMITTED
            statusRaw == "FAILURE" || statusRaw == "FAILED" -> UpiPaymentStatus.FAILURE
            else -> UpiPaymentStatus.UNKNOWN
        }
        return UpiPaymentResult(
            status = status,
            txnId = params["txnid"].orEmpty(),
            approvalRef = params["approvalrefno"].orEmpty(),
            txnRef = params["txnref"].orEmpty(),
            rawResponse = rawResponse
        )
    }

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 512,
        foregroundColor: Int = Color.parseColor("#1E293B"),
        backgroundColor: Int = Color.WHITE
    ): Bitmap? {
        return runCatching {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            val bitMatrix = QRCodeWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                sizePx,
                sizePx,
                hints
            )
            val width = bitMatrix.width
            val height = bitMatrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (bitMatrix[x, y]) foregroundColor else backgroundColor
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }.getOrNull()
    }

    fun saveQrToGallery(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return runCatching {
            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "$fileName.png")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/K9 Dairy"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: return false
            resolver.openOutputStream(uri)?.use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            } ?: return false
            contentValues.clear()
            contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, contentValues, null, null)
            true
        }.getOrDefault(false)
    }

    data class UpiAppTarget(
        val label: String,
        val packageName: String
    )

    private val KNOWN_UPI_APPS = listOf(
        UpiAppTarget("GPay", "com.google.android.apps.nbu.paisa.user"),
        UpiAppTarget("PhonePe", "com.phonepe.app"),
        UpiAppTarget("Paytm", "net.one97.paytm"),
        UpiAppTarget("BHIM", "in.org.npci.upiapp"),
        UpiAppTarget("Amazon Pay", "in.amazon.mShop.android.shopping")
    )

    fun getInstalledUpiApps(context: Context): List<UpiAppTarget> {
        val pm = context.packageManager
        return KNOWN_UPI_APPS.filter { target ->
            runCatching { pm.getLaunchIntentForPackage(target.packageName) != null }.getOrDefault(false)
        }
    }

    fun createDirectLaunchIntent(context: Context, packageName: String): Intent? {
        return runCatching {
            context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }.getOrNull()
    }
}
