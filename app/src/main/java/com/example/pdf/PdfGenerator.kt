package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.BusinessSettingsEntity
import com.example.data.CustomerPaymentEntity
import com.example.data.LaborPaymentEntity
import com.example.data.MachineWorkEntity
import com.example.domain.AccountingUtils
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object PdfGenerator {
    private const val PAGE_WIDTH = 595 // A4 points at 72 dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    private fun banglaBold(context: Context): Typeface {
        return ResourcesCompat.getFont(context, R.font.hind_siliguri)
            ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private fun banglaBody(context: Context): Typeface {
        return ResourcesCompat.getFont(context, R.font.noto_sans_bengali)
            ?: Typeface.DEFAULT
    }

    fun generateCustomerBillPdf(
        context: Context,
        settings: BusinessSettingsEntity,
        work: MachineWorkEntity,
        payments: List<CustomerPaymentEntity>,
    ): File {
        val dir = File(context.cacheDir, "pdfs").apply { if (!exists()) mkdirs() }
        val file = File(dir, "Bill_${work.billNumber.ifBlank { work.id.toString() }}.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val green = Color.parseColor("#195A22")
        val lightGreen = Color.parseColor("#EBF5EA")
        val gold = Color.parseColor("#B57B00")
        val darkInk = Color.parseColor("#142418")
        val mutedInk = Color.parseColor("#4A5F4E")
        val redInk = Color.parseColor("#B83B2A")
        val lineColor = Color.parseColor("#C7D9C4")

        val bold = banglaBold(context)
        val body = banglaBody(context)

        // Header banner
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = green }
        c.drawRoundRect(RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, 148f), 14f, 14f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(bold, Typeface.BOLD)
        }
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0F2E1")
            textSize = 11.5f
            typeface = body
        }
        val bizName = settings.businessName.ifBlank { "হাবিবুল্লাহ ধান মাড়াই মেশিন" }
        c.drawText(bizName, MARGIN + 20f, 74f, titlePaint)
        if (settings.address.isNotBlank()) {
            c.drawText(settings.address, MARGIN + 20f, 96f, subHeaderPaint)
        }
        if (settings.phone.isNotBlank()) {
            c.drawText("মোবাইল: ${AccountingUtils.toBanglaDigits(settings.phone)}", MARGIN + 20f, 114f, subHeaderPaint)
        }

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F4B942")
        }
        c.drawRoundRect(RectF(PAGE_WIDTH - MARGIN - 148f, 54f, PAGE_WIDTH - MARGIN - 18f, 108f), 10f, 10f, badgePaint)
        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2E1D00")
            textSize = 13f
            typeface = Typeface.create(bold, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText("কাস্টমার বিল", PAGE_WIDTH - MARGIN - 83f, 76f, badgeText)
        badgeText.textSize = 11f
        c.drawText("#${work.billNumber.ifBlank { work.id.toString() }}", PAGE_WIDTH - MARGIN - 83f, 95f, badgeText)

        var y = 180f
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 11.5f
            typeface = body
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 13f
            typeface = Typeface.create(bold, Typeface.BOLD)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lightGreen }

        // Customer & Date box
        c.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 86f), 10f, 10f, fillPaint)
        c.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 86f), 10f, 10f, borderPaint)

        val custDisplay = work.customerNameSnapshot.ifBlank { "অনামা কাস্টমার" }
        c.drawText("কাস্টমারের নাম:", MARGIN + 16f, y + 26f, labelPaint)
        c.drawText(custDisplay, MARGIN + 115f, y + 26f, valuePaint)

        if (work.customerCodeSnapshot.isNotBlank()) {
            c.drawText("আইডি: ${work.customerCodeSnapshot}", MARGIN + 16f, y + 48f, labelPaint)
        }
        if (work.customerPhoneSnapshot.isNotBlank()) {
            c.drawText("মোবাইল: ${AccountingUtils.toBanglaDigits(work.customerPhoneSnapshot)}", MARGIN + 16f, y + 68f, labelPaint)
        }

        c.drawText("তারিখ:", PAGE_WIDTH - MARGIN - 165f, y + 26f, labelPaint)
        c.drawText(AccountingUtils.formatDateBangla(work.workDate), PAGE_WIDTH - MARGIN - 120f, y + 26f, valuePaint)
        if (work.isDraft) {
            val draftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = gold
                textSize = 12f
                typeface = Typeface.create(bold, Typeface.BOLD)
            }
            c.drawText("স্ট্যাটাস: খসড়া (Draft)", PAGE_WIDTH - MARGIN - 165f, y + 52f, draftPaint)
        }

        y += 116f

        // Table Header
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = green }
        c.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 34f), 8f, 8f, thPaint)
        val thText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 12.5f
            typeface = Typeface.create(bold, Typeface.BOLD)
        }
        c.drawText("বিবরণ", MARGIN + 16f, y + 22f, thText)
        c.drawText("জমির পরিমাণ", 240f, y + 22f, thText)
        c.drawText("দর (একর প্রতি)", 345f, y + 22f, thText)
        thText.textAlign = Paint.Align.RIGHT
        c.drawText("মোট চার্জ", PAGE_WIDTH - MARGIN - 16f, y + 22f, thText)

        y += 38f
        c.drawRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 48f), borderPaint)
        val rowText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 13f
            typeface = body
        }
        c.drawText("ধান মাড়াই কাজ", MARGIN + 16f, y + 30f, rowText)
        c.drawText(
            work.landAcres?.let { "${AccountingUtils.formatNumber(it)} একর" } ?: "—",
            240f,
            y + 30f,
            rowText,
        )
        c.drawText(
            work.ratePerAcreSnapshot?.let { AccountingUtils.formatAmount(it, settings.currencySymbol) } ?: "—",
            345f,
            y + 30f,
            rowText,
        )
        rowText.textAlign = Paint.Align.RIGHT
        rowText.typeface = Typeface.create(bold, Typeface.BOLD)
        c.drawText(
            AccountingUtils.formatAmount(work.totalCharge, settings.currencySymbol),
            PAGE_WIDTH - MARGIN - 16f,
            y + 30f,
            rowText,
        )

        y += 74f
        val paidExtra = payments.sumOf { it.amount }
        val totalPaid = AccountingUtils.calculateWorkPaid(work.initialCashPaid, payments.map { it.amount })
        val due = AccountingUtils.calculateDue(work.totalCharge, totalPaid)

        // Totals card
        val summaryLeft = PAGE_WIDTH - MARGIN - 245f
        val summaryBox = RectF(summaryLeft, y, PAGE_WIDTH - MARGIN, y + 128f)
        c.drawRoundRect(summaryBox, 10f, 10f, fillPaint)
        c.drawRoundRect(summaryBox, 10f, 10f, borderPaint)

        drawSummaryRow(c, "মোট চার্জ:", AccountingUtils.formatAmount(work.totalCharge, settings.currencySymbol), summaryLeft + 16f, PAGE_WIDTH - MARGIN - 16f, y + 28f, labelPaint, valuePaint)
        drawSummaryRow(c, "নগদ জমা:", AccountingUtils.formatAmount(work.initialCashPaid, settings.currencySymbol), summaryLeft + 16f, PAGE_WIDTH - MARGIN - 16f, y + 52f, labelPaint, valuePaint)
        if (paidExtra > 0.0) {
            drawSummaryRow(c, "পরবর্তী জমা:", AccountingUtils.formatAmount(paidExtra, settings.currencySymbol), summaryLeft + 16f, PAGE_WIDTH - MARGIN - 16f, y + 76f, labelPaint, valuePaint)
        } else {
            drawSummaryRow(c, "মোট পরিশোধিত:", AccountingUtils.formatAmount(totalPaid, settings.currencySymbol), summaryLeft + 16f, PAGE_WIDTH - MARGIN - 16f, y + 76f, labelPaint, valuePaint)
        }

        val dividerPaint = Paint().apply { color = lineColor; strokeWidth = 1f }
        c.drawLine(summaryLeft + 14f, y + 88f, PAGE_WIDTH - MARGIN - 14f, y + 88f, dividerPaint)

        val duePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (due > 0.0) redInk else green
            textSize = 15f
            typeface = Typeface.create(bold, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val dueLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (due > 0.0) redInk else green
            textSize = 14f
            typeface = Typeface.create(bold, Typeface.BOLD)
        }
        c.drawText(if (due > 0.0) "বকেয়া:" else "পরিশোধিত:", summaryLeft + 16f, y + 112f, dueLabel)
        c.drawText(AccountingUtils.formatAmount(due, settings.currencySymbol), PAGE_WIDTH - MARGIN - 16f, y + 112f, duePaint)

        // Notes on the left
        if (work.notes.isNotBlank()) {
            c.drawText("নোট:", MARGIN, y + 24f, valuePaint)
            c.drawText(work.notes.take(60), MARGIN, y + 46f, labelPaint)
        }

        y += 156f
        if (payments.isNotEmpty()) {
            c.drawText("পেমেন্ট ইতিহাস:", MARGIN, y, valuePaint)
            y += 18f
            for (p in payments.take(10)) {
                c.drawText(
                    "${p.receiptNumber}  •  ${AccountingUtils.formatDateBangla(p.paymentDate)}  •  ${AccountingUtils.formatAmount(p.amount, settings.currencySymbol)}",
                    MARGIN + 6f,
                    y,
                    labelPaint,
                )
                y += 18f
            }
        }

        // Footer
        val footerLineY = PAGE_HEIGHT - 84f
        c.drawLine(MARGIN, footerLineY, PAGE_WIDTH - MARGIN, footerLineY, dividerPaint)
        val footerText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 11f
            typeface = body
            textAlign = Paint.Align.CENTER
        }
        c.drawText(settings.billFooterNote.ifBlank { "ধন্যবাদ।" }, PAGE_WIDTH / 2f, footerLineY + 24f, footerText)
        c.drawText("ক্রেতার স্বাক্ষর", MARGIN + 55f, footerLineY - 12f, footerText)
        c.drawText("মালিকের স্বাক্ষর", PAGE_WIDTH - MARGIN - 55f, footerLineY - 12f, footerText)

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun generateLaborReceiptPdf(
        context: Context,
        settings: BusinessSettingsEntity,
        payment: LaborPaymentEntity,
        totalLaborWages: Double,
        totalLaborPaid: Double,
    ): File {
        val dir = File(context.cacheDir, "pdfs").apply { if (!exists()) mkdirs() }
        val file = File(dir, "Receipt_${payment.receiptNumber.ifBlank { payment.id.toString() }}.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, 560, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val green = Color.parseColor("#195A22")
        val lightGreen = Color.parseColor("#EBF5EA")
        val darkInk = Color.parseColor("#142418")
        val mutedInk = Color.parseColor("#4A5F4E")
        val redInk = Color.parseColor("#B83B2A")
        val lineColor = Color.parseColor("#C7D9C4")

        val bold = banglaBold(context)
        val body = banglaBody(context)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = green }
        c.drawRoundRect(RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, 134f), 14f, 14f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 21f
            typeface = Typeface.create(bold, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0F2E1")
            textSize = 11.5f
            typeface = body
        }
        c.drawText(settings.businessName.ifBlank { "হাবিবুল্লাহ ধান মাড়াই মেশিন" }, MARGIN + 20f, 70f, titlePaint)
        c.drawText("শ্রমিকের মজুরি পরিশোধ রসিদ", MARGIN + 20f, 94f, subPaint)
        if (settings.phone.isNotBlank()) {
            c.drawText("মোবাইল: ${AccountingUtils.toBanglaDigits(settings.phone)}", MARGIN + 20f, 112f, subPaint)
        }

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F4B942") }
        c.drawRoundRect(RectF(PAGE_WIDTH - MARGIN - 135f, 54f, PAGE_WIDTH - MARGIN - 18f, 102f), 10f, 10f, badgePaint)
        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2E1D00")
            textSize = 12f
            typeface = Typeface.create(bold, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText("রসিদ নং", PAGE_WIDTH - MARGIN - 76f, 74f, badgeText)
        c.drawText(payment.receiptNumber.ifBlank { "LPR-${payment.id}" }, PAGE_WIDTH - MARGIN - 76f, 92f, badgeText)

        var y = 166f
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lightGreen }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 13f
            typeface = body
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 14f
            typeface = Typeface.create(bold, Typeface.BOLD)
        }

        c.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 210f), 12f, 12f, fillPaint)
        c.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 210f), 12f, 12f, borderPaint)

        val sym = settings.currencySymbol
        val workerName = payment.laborerNameSnapshot.ifBlank { "অনামা শ্রমিক" }
        drawSummaryRow(c, "শ্রমিকের নাম:", workerName, MARGIN + 20f, PAGE_WIDTH - MARGIN - 20f, y + 36f, labelPaint, valuePaint)
        drawSummaryRow(c, "শ্রমিক আইডি:", payment.laborerCodeSnapshot.ifBlank { "LAB-${payment.laborerId}" }, MARGIN + 20f, PAGE_WIDTH - MARGIN - 20f, y + 66f, labelPaint, valuePaint)
        drawSummaryRow(c, "পরিশোধের তারিখ:", AccountingUtils.formatDateBangla(payment.paymentDate), MARGIN + 20f, PAGE_WIDTH - MARGIN - 20f, y + 96f, labelPaint, valuePaint)
        drawSummaryRow(c, "মোট অর্জিত মজুরি:", AccountingUtils.formatAmount(totalLaborWages, sym), MARGIN + 20f, PAGE_WIDTH - MARGIN - 20f, y + 126f, labelPaint, valuePaint)
        drawSummaryRow(c, "এই রসিদে পরিশোধ:", AccountingUtils.formatAmount(payment.amount, sym), MARGIN + 20f, PAGE_WIDTH - MARGIN - 20f, y + 156f, labelPaint, valuePaint)

        val remPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (payment.remainingWageAfter > 0.0) redInk else green
            textSize = 15f
            typeface = Typeface.create(bold, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val remLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (payment.remainingWageAfter > 0.0) redInk else green
            textSize = 14f
            typeface = Typeface.create(bold, Typeface.BOLD)
        }
        c.drawText("রসিদ পরবর্তী বাকি মজুরি:", MARGIN + 20f, y + 190f, remLabel)
        c.drawText(AccountingUtils.formatAmount(payment.remainingWageAfter, sym), PAGE_WIDTH - MARGIN - 20f, y + 190f, remPaint)

        y += 240f
        if (payment.notes.isNotBlank()) {
            c.drawText("নোট: ${payment.notes}", MARGIN, y, labelPaint)
        }
        c.drawText(
            "মোট পরিশোধিত (সর্বমোট): ${AccountingUtils.formatAmount(totalLaborPaid, sym)}",
            MARGIN,
            y + 24f,
            labelPaint,
        )

        val footerY = 496f
        val divider = Paint().apply { color = lineColor; strokeWidth = 1f }
        c.drawLine(MARGIN, footerY, PAGE_WIDTH - MARGIN, footerY, divider)
        val fText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 11f
            typeface = body
            textAlign = Paint.Align.CENTER
        }
        c.drawText("শ্রমিকের স্বাক্ষর", MARGIN + 65f, footerY - 12f, fText)
        c.drawText("মালিকের স্বাক্ষর", PAGE_WIDTH - MARGIN - 65f, footerY - 12f, fText)
        c.drawText(settings.billFooterNote.ifBlank { "ধন্যবাদ।" }, PAGE_WIDTH / 2f, footerY + 26f, fText)

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    private fun drawSummaryRow(
        canvas: Canvas,
        label: String,
        value: String,
        leftX: Float,
        rightX: Float,
        y: Float,
        labelPaint: Paint,
        valuePaint: Paint,
    ) {
        canvas.drawText(label, leftX, y, labelPaint)
        val rightPaint = Paint(valuePaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText(value, rightX, y, rightPaint)
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?,
            ) {
                try {
                    if (destination == null) {
                        callback?.onWriteFailed("গন্তব্য পাওয়া যায়নি")
                        return
                    }
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    fun sharePdfFile(context: Context, pdfFile: File, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}
