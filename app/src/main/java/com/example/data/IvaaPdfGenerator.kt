package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import com.example.R
import java.io.File
import java.io.FileOutputStream

/**
 * Generates luxury IVAA-branded A4 PDF Quotations & Invoices using Android's native PdfDocument API.
 * Strictly uses only user-configured company/GST settings (never fabricates legal or GST numbers).
 */
object IvaaPdfGenerator {
    private const val PAGE_WIDTH = 595   // A4 width in PostScript points
    private const val PAGE_HEIGHT = 842  // A4 height in PostScript points

    private val goldColor = Color.parseColor("#C5A46D")
    private val charcoalColor = Color.parseColor("#252525")
    private val mutedGray = Color.parseColor("#777777")
    private val borderColor = Color.parseColor("#EAE7E1")
    private val ivoryBg = Color.parseColor("#FAF9F6")

    fun generateQuotationPdf(
        context: Context,
        quotation: Quotation,
        settings: CompanySettings
    ): File = renderDocumentPdf(
        context = context,
        docType = "QUOTATION",
        docNumber = quotation.documentNumber,
        dateStr = formatTimestamp(quotation.createdAt, todayDateKey()),
        dueDate = null,
        status = quotation.status,
        customerName = quotation.customerName,
        customerPhone = quotation.customerPhone,
        customerEmail = quotation.customerEmail,
        projectName = quotation.projectName,
        items = quotation.parsedLineItems(),
        materialCharges = quotation.materialCharges,
        labourCharges = quotation.labourCharges,
        discount = quotation.discount,
        gstPercent = quotation.gstPercent,
        gstAmount = quotation.gstAmount,
        grandTotal = quotation.grandTotal,
        amountPaid = null,
        remainingBalance = null,
        terms = quotation.terms.ifBlank { settings.defaultTerms },
        settings = settings
    )

    fun generateInvoicePdf(
        context: Context,
        invoice: Invoice,
        settings: CompanySettings
    ): File = renderDocumentPdf(
        context = context,
        docType = "INVOICE",
        docNumber = invoice.documentNumber,
        dateStr = formatTimestamp(invoice.createdAt, todayDateKey()),
        dueDate = invoice.dueDate.ifBlank { null },
        status = invoice.status,
        customerName = invoice.customerName,
        customerPhone = invoice.customerPhone,
        customerEmail = invoice.customerEmail,
        projectName = invoice.projectName,
        items = invoice.parsedLineItems(),
        materialCharges = invoice.materialCharges,
        labourCharges = invoice.labourCharges,
        discount = invoice.discount,
        gstPercent = invoice.gstPercent,
        gstAmount = invoice.gstAmount,
        grandTotal = invoice.grandTotal,
        amountPaid = invoice.amountPaid,
        remainingBalance = invoice.remainingBalance,
        terms = invoice.terms.ifBlank { settings.defaultTerms },
        settings = settings
    )

    private fun renderDocumentPdf(
        context: Context,
        docType: String,
        docNumber: String,
        dateStr: String,
        dueDate: String?,
        status: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        projectName: String,
        items: List<BillingLineItem>,
        materialCharges: Double,
        labourCharges: Double,
        discount: Double,
        gstPercent: Double,
        gstAmount: Double,
        grandTotal: Double,
        amountPaid: Double?,
        remainingBalance: Double?,
        terms: String,
        settings: CompanySettings
    ): File {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        // Pure White background
        canvas.drawColor(Color.WHITE)

        // Champagne Gold top hairline accent
        val goldPaint = Paint().apply {
            color = goldColor
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 5f, goldPaint)

        // Draw official IVAA Logo
        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.img_ivaa_emblem)
        if (logoBitmap != null) {
            val dest = Rect(40, 26, 98, 84)
            canvas.drawBitmap(logoBitmap, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        val brandTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = charcoalColor
            textSize = 22f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            letterSpacing = 0.18f
        }
        val brandSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.16f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = charcoalColor
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = charcoalColor
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedGray
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val rightMutedPaint = Paint(mutedPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightBoldPaint = Paint(boldBodyPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightBodyPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }

        // Brand text beside logo
        canvas.drawText("IVAA", 108f, 48f, brandTitlePaint)
        canvas.drawText("ARCHITECTS & INTERIORS", 108f, 62f, brandSubPaint)
        canvas.drawText(settings.tagline.uppercase(), 108f, 75f, mutedPaint)

        // Document title right side
        val docTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = charcoalColor
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            letterSpacing = 0.12f
        }
        canvas.drawText(docType, 555f, 48f, docTitlePaint)
        canvas.drawText(docNumber, 555f, 64f, rightBoldPaint)
        canvas.drawText("Date: $dateStr  |  $status", 555f, 78f, rightMutedPaint)
        if (!dueDate.isNullOrBlank()) {
            canvas.drawText("Due: $dueDate", 555f, 91f, rightMutedPaint)
        }

        // Divider
        val linePaint = Paint().apply {
            color = borderColor
            strokeWidth = 1f
        }
        canvas.drawLine(40f, 102f, 555f, 102f, linePaint)

        // Two-column metadata card: From (Company) & To (Customer / Project)
        val cardPaint = Paint().apply {
            color = ivoryBg
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(40f, 114f, 555f, 206f), 8f, 8f, cardPaint)

        // Left: Studio Info
        canvas.drawText("STUDIO DETAILS", 54f, 132f, brandSubPaint)
        canvas.drawText(settings.companyName.take(44), 54f, 148f, boldBodyPaint)
        canvas.drawText(settings.address.take(48), 54f, 162f, mutedPaint)
        canvas.drawText("${settings.phone}  •  ${settings.email}".take(48), 54f, 176f, mutedPaint)
        if (settings.gstNumber.isNotBlank()) {
            canvas.drawText("GSTIN: ${settings.gstNumber}", 54f, 190f, boldBodyPaint)
        }

        // Right: Client & Project Info
        canvas.drawText("PREPARED FOR", 315f, 132f, brandSubPaint)
        canvas.drawText(customerName.take(36), 315f, 148f, boldBodyPaint)
        canvas.drawText("Project: ${projectName.take(34)}", 315f, 162f, bodyPaint)
        if (customerPhone.isNotBlank()) {
            canvas.drawText("Phone: $customerPhone", 315f, 176f, mutedPaint)
        }
        if (customerEmail.isNotBlank()) {
            canvas.drawText(customerEmail.take(38), 315f, 190f, mutedPaint)
        }

        // Line items table header
        var y = 232f
        val headerBgPaint = Paint().apply { color = charcoalColor }
        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val rightHeaderTextPaint = Paint(headerTextPaint).apply { textAlign = Paint.Align.RIGHT }

        canvas.drawRoundRect(RectF(40f, y - 14f, 555f, y + 8f), 4f, 4f, headerBgPaint)
        canvas.drawText("DESCRIPTION", 52f, y, headerTextPaint)
        canvas.drawText("QTY", 360f, y, rightHeaderTextPaint)
        canvas.drawText("UNIT RATE", 455f, y, rightHeaderTextPaint)
        canvas.drawText("AMOUNT", 545f, y, rightHeaderTextPaint)
        y += 24f

        val visibleItems = items.take(12)
        if (visibleItems.isEmpty()) {
            canvas.drawText("Architectural & Interior Design Services", 52f, y, bodyPaint)
            canvas.drawText("1", 360f, y, rightBodyPaint)
            canvas.drawText(formatInr(materialCharges + labourCharges), 455f, y, rightBodyPaint)
            canvas.drawText(formatInr(materialCharges + labourCharges), 545f, y, rightBoldPaint)
            y += 22f
            canvas.drawLine(40f, y - 8f, 555f, y - 8f, linePaint)
        } else {
            visibleItems.forEach { item ->
                canvas.drawText(item.description.take(46), 52f, y, bodyPaint)
                canvas.drawText(
                    if (item.qty % 1.0 == 0.0) item.qty.toInt().toString() else String.format("%.1f", item.qty),
                    360f,
                    y,
                    rightBodyPaint
                )
                canvas.drawText(formatInr(item.unitPrice), 455f, y, rightBodyPaint)
                canvas.drawText(formatInr(item.lineTotal), 545f, y, rightBoldPaint)
                y += 20f
                canvas.drawLine(40f, y - 8f, 555f, y - 8f, linePaint)
            }
        }

        // Totals Summary Box (right aligned)
        y = maxOf(y + 12f, 480f)
        val summaryLeft = 320f
        fun drawTotalRow(label: String, value: String, bold: Boolean = false, accent: Boolean = false) {
            val lp = if (bold) boldBodyPaint else mutedPaint
            val vp = when {
                accent -> Paint(rightBoldPaint).apply { color = goldColor; textSize = 11.5f }
                bold -> rightBoldPaint
                else -> rightBodyPaint
            }
            canvas.drawText(label, summaryLeft, y, lp)
            canvas.drawText(value, 545f, y, vp)
            y += 18f
        }

        if (materialCharges > 0.0) drawTotalRow("Material Charges", formatInr(materialCharges))
        if (labourCharges > 0.0) drawTotalRow("Labour Charges", formatInr(labourCharges))
        if (discount > 0.0) drawTotalRow("Discount", "- ${formatInr(discount)}")
        if (gstPercent > 0.0 && gstAmount > 0.0) {
            drawTotalRow("Applicable GST (${gstPercent.toInt()}%)", formatInr(gstAmount))
        }

        canvas.drawLine(summaryLeft, y - 8f, 555f, y - 8f, goldPaint)
        y += 6f
        drawTotalRow("GRAND TOTAL (INR)", formatInr(grandTotal), bold = true, accent = true)

        if (amountPaid != null && remainingBalance != null) {
            drawTotalRow("Amount Paid", formatInr(amountPaid), bold = false)
            drawTotalRow("Remaining Balance", formatInr(remainingBalance), bold = true)
        }

        // Terms & Conditions footer
        val termsTop = 690f
        canvas.drawLine(40f, termsTop, 555f, termsTop, linePaint)
        canvas.drawText("TERMS & CONDITIONS", 40f, termsTop + 16f, brandSubPaint)
        val wrappedTerms = terms.chunked(92).take(4)
        var ty = termsTop + 32f
        wrappedTerms.forEach { chunk ->
            canvas.drawText(chunk, 40f, ty, mutedPaint)
            ty += 13f
        }

        // Bottom signature & luxury footer
        canvas.drawText("IVAA ARCHITECTS & INTERIORS  •  DESIGN. BUILD. MANAGE.", 40f, 815f, mutedPaint)
        canvas.drawText("Authorised Signatory", 555f, 815f, rightMutedPaint)

        pdf.finishPage(page)

        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val safeName = docNumber.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val outFile = File(dir, "${safeName}.pdf")
        FileOutputStream(outFile).use { stream ->
            pdf.writeTo(stream)
        }
        pdf.close()
        return outFile
    }

    fun renderFirstPageBitmap(file: File): Bitmap? {
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return null
                    renderer.openPage(0).use { page ->
                        val bitmap = Bitmap.createBitmap(
                            page.width * 2,
                            page.height * 2,
                            Bitmap.Config.ARGB_8888
                        )
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun getShareUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun createShareIntent(context: Context, file: File, title: String): Intent {
        val uri = getShareUri(context, file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
