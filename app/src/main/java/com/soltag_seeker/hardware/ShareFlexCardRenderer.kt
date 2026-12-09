package com.soltag_seeker.hardware

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * On-Device 1080x1350 Viral Share Flex Card Renderer (Apple / Revolut Metal Style).
 * Generates crisp PNG cards locally (zero server upload) and opens the native Android Share Sheet
 * for X, Instagram Story, WhatsApp, or Telegram — showcasing both Solana Seeker & CoinGecko API.
 */
object ShareFlexCardRenderer {

    data class FlexMetric(
        val label: String,
        val value: String,
        val accentHex: String = "#14F195",
    )

    fun shareTagLensCard(
        context: Context,
        headlineFiat: String,
        subtitle: String,
        metrics: List<FlexMetric>,
        insightLine: String,
    ) {
        val bmp = renderCard(
            badge = "LONG TAIL REALITY CHECK",
            headline = headlineFiat,
            subtitle = subtitle,
            metrics = metrics,
            insightLine = insightLine,
            accentTop = "#14F195",
        )
        val caption = "Scanned with SolTag on Solana Seeker: $headlineFiat • $insightLine " +
            "Data by CoinGecko API #SolanaSeeker #LongTailHackathon"
        shareBitmap(context, bmp, "soltag_longtail_card.png", caption)
    }

    fun shareXRayCard(
        context: Context,
        tokenTitle: String,
        verdictLine: String,
        metrics: List<FlexMetric>,
        insightLine: String,
        isDanger: Boolean,
    ) {
        val bmp = renderCard(
            badge = "COINGECKO ANALYST X-RAY",
            headline = tokenTitle,
            subtitle = verdictLine,
            metrics = metrics,
            insightLine = insightLine,
            accentTop = if (isDanger) "#FB7185" else "#14F195",
        )
        val caption = "On-chain X-Ray via SolTag ($tokenTitle — $verdictLine) • " +
            "Powered by Solana Seeker & CoinGecko Analyst API #SolanaSeeker #LongTailHackathon"
        shareBitmap(context, bmp, "soltag_xray_card.png", caption)
    }

    /** Shares a clean Split-Bill / Receive QR image + formatted WhatsApp/Telegram breakdown. */
    fun shareSplitBillQr(
        context: Context,
        qrBitmap: Bitmap?,
        totalFiat: String,
        perPersonFiat: String,
        splitWays: Int,
        cryptoLabel: String,
        solanaPayUri: String,
    ) {
        val summary = buildString {
            append("SolTag Split Bill")
            if (splitWays > 1) append(" ($splitWays ways)")
            append("\n")
            if (splitWays > 1) append("Total: $totalFiat\nPer Person: $perPersonFiat ($cryptoLabel)\n")
            else append("Amount: $perPersonFiat ($cryptoLabel)\n")
            append("Pay via Solana Pay: $solanaPayUri\n")
            append("Data by CoinGecko API • SolTag on Solana Seeker")
        }
        if (qrBitmap != null) {
            // Frame the QR nicely with white padding so WhatsApp/Telegram renders it crisp & scannable
            val pad = 48
            val framed = Bitmap.createBitmap(qrBitmap.width + pad * 2, qrBitmap.height + pad * 2, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(framed)
            canvas.drawColor(Color.WHITE)
            canvas.drawBitmap(qrBitmap, pad.toFloat(), pad.toFloat(), null)
            shareBitmap(context, framed, "soltag_split_qr.png", summary)
        } else {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, summary)
            }
            runCatching { context.startActivity(Intent.createChooser(intent, "Share Split Bill")) }
        }
    }

    private fun renderCard(
        badge: String,
        headline: String,
        subtitle: String,
        metrics: List<FlexMetric>,
        insightLine: String,
        accentTop: String,
    ): Bitmap {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // 1. Matte Obsidian Deep Background + Subtle Studio Glow
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        bgPaint.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(Color.parseColor("#0A0F1A"), Color.parseColor("#06080C"), Color.parseColor("#0D1320")),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        glowPaint.shader = RadialGradient(
            w * 0.22f, h * 0.16f, 520f,
            intArrayOf(Color.parseColor("#2214F195"), Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glowPaint)

        val glow2 = Paint(Paint.ANTI_ALIAS_FLAG)
        glow2.shader = RadialGradient(
            w * 0.85f, h * 0.78f, 480f,
            intArrayOf(Color.parseColor("#20A78BFA"), Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glow2)

        // 2. Outer Hairline Titanium Card Border
        val frameRect = RectF(46f, 46f, w - 46f, h - 46f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            shader = LinearGradient(
                46f, 46f, w - 46f, h - 46f,
                intArrayOf(
                    Color.parseColor("#44FFFFFF"),
                    Color.parseColor("#6614F195"),
                    Color.parseColor("#44A78BFA"),
                    Color.parseColor("#22FFFFFF"),
                ),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(frameRect, 48f, 48f, borderPaint)

        // 3. Brand Header: SolTag + Badge Pill
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            textSize = 46f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("SolTag", 94f, 146f, brandPaint)

        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 22f
            letterSpacing = 0.16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("EVERY PRICE. EVERY RAIL. ONE TAP.", 94f, 186f, tagPaint)

        // Accent Badge Pill
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(accentTop)
            textSize = 24f
            letterSpacing = 0.12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val badgeW = badgePaint.measureText(badge) + 52f
        val pillRect = RectF(94f, 236f, 94f + badgeW, 294f)
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141C2B")
        }
        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.parseColor(accentTop)
            alpha = 130
        }
        canvas.drawRoundRect(pillRect, 30f, 30f, pillBg)
        canvas.drawRoundRect(pillRect, 30f, 30f, pillStroke)
        canvas.drawText(badge, 120f, 274f, badgePaint)

        // 4. Big Hero Headline & Subtitle
        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFFFFF")
            textSize = if (headline.length > 14) 72f else 92f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(headline.take(22), 94f, 412f, heroPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 31f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(subtitle.take(44), 94f, 466f, subPaint)

        // 5. 2x2 Luxury Glass Metric Tiles
        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111827") }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.parseColor("#2AFFFFFF")
        }
        val mLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 24f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 42f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val tileW = 430f
        val tileH = 196f
        val gap = 32f
        val startY = 526f
        metrics.take(4).forEachIndexed { idx, m ->
            val col = idx % 2
            val row = idx / 2
            val x0 = 94f + col * (tileW + gap)
            val y0 = startY + row * (tileH + gap)
            val rect = RectF(x0, y0, x0 + tileW, y0 + tileH)
            canvas.drawRoundRect(rect, 30f, 30f, cardBg)
            canvas.drawRoundRect(rect, 30f, 30f, cardStroke)
            canvas.drawText(m.label.uppercase(), x0 + 32f, y0 + 62f, mLabelPaint)
            mValPaint.color = Color.parseColor(m.accentHex)
            mValPaint.textSize = if (m.value.length > 13) 34f else 42f
            canvas.drawText(m.value.take(18), x0 + 32f, y0 + 138f, mValPaint)
        }

        // 6. Human Insight Strip
        val insightRect = RectF(94f, 992f, w - 94f, 1126f)
        val insightBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#141E2E") }
        val insightStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.parseColor("#4414F195")
        }
        canvas.drawRoundRect(insightRect, 26f, 26f, insightBg)
        canvas.drawRoundRect(insightRect, 26f, 26f, insightStroke)

        val insightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 27f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        drawWrappedText(canvas, insightLine, 126f, 1048f, w - 252f, 38f, insightPaint)

        // 7. Co-Branded Footer (Solana Seeker x CoinGecko API)
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#24FFFFFF") }
        canvas.drawRect(94f, 1172f, w - 94f, 1174f, dividerPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#8DC63F") }
        canvas.drawCircle(110f, 1226f, 9f, dotPaint)

        val footerPrimary = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8DC63F")
            textSize = 27f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Data by CoinGecko API", 132f, 1236f, footerPrimary)

        val footerRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A78BFA")
            textSize = 25f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("SOLANA SEEKER NATIVE", w - 94f, 1236f, footerRight)

        val hashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText("#LongTailHackathon  •  #SolanaSeeker  •  Zero API Keys in APK", 94f, 1276f, hashPaint)

        return bmp
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint,
    ) {
        val words = text.split(" ")
        var line = ""
        var y = startY
        var linesDrawn = 0
        for (word in words) {
            val test = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(test) > maxWidth && line.isNotEmpty()) {
                canvas.drawText(line, x, y, paint)
                line = word
                y += lineHeight
                linesDrawn++
                if (linesDrawn >= 2) return
            } else {
                line = test
            }
        }
        if (line.isNotEmpty() && linesDrawn < 2) {
            canvas.drawText(line, x, y, paint)
        }
    }

    private fun shareBitmap(context: Context, bmp: Bitmap, fileName: String, caption: String) {
        try {
            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share SolTag Card"))
        } catch (_: Exception) {
            // Clean fallback to plain text share if FileProvider unavailable
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, caption)
            }
            runCatching { context.startActivity(Intent.createChooser(fallback, "Share SolTag")) }
        }
    }
}
