package com.example.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.AdminDashboardStats
import com.example.data.model.PaymentTransaction
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat(val extension: String, val mimeType: String, val label: String) {
    CSV("csv", "text/csv", "CSV"),
    EXCEL("xls", "application/vnd.ms-excel", "Excel"),
    PDF("pdf", "application/pdf", "PDF")
}

object ReportExportManager {

    private fun reportsDir(context: Context): File =
        File(context.cacheDir, "reports").apply { if (!exists()) mkdirs() }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return "\"$clean\""
    }

    fun exportTransactionsReport(
        context: Context,
        format: ExportFormat,
        stats: AdminDashboardStats,
        transactions: List<PaymentTransaction>
    ): Result<File> = runCatching {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ENGLISH).format(Date())
        val file = File(reportsDir(context), "dealfix_report_$timestamp.${format.extension}")
        when (format) {
            ExportFormat.CSV -> {
                val sb = StringBuilder()
                sb.appendLine("DEAL FIX FINANCIAL REPORT")
                sb.appendLine("Gross Collection,${stats.grossCollection}")
                sb.appendLine("Refunds,${stats.refundAmount}")
                sb.appendLine("Gateway Charges,${stats.gatewayCharges}")
                sb.appendLine("Net Revenue,${stats.netRevenue}")
                sb.appendLine()
                sb.appendLine("Transaction ID,Member ID,Member Name,Plan/Item,Type,Amount,Gateway Fee,Refund,Method,Gateway,Reference,Status,Refund Status,City,State")
                transactions.forEach { tx ->
                    sb.appendLine(
                        listOf(
                            tx.id, tx.memberId, tx.memberName, tx.planName, tx.productType,
                            tx.amount.toString(), tx.gatewayCharges.toString(), tx.refundAmount.toString(),
                            tx.paymentMethod, tx.paymentGateway, tx.gatewayReference,
                            tx.paymentStatus, tx.refundStatus, tx.city, tx.state
                        ).joinToString(",") { escapeCsv(it) }
                    )
                }
                file.writeText(sb.toString(), Charsets.UTF_8)
            }

            ExportFormat.EXCEL -> {
                // Standard Excel-readable SpreadsheetML XML (.xls)
                val xml = buildString {
                    appendLine("""<?xml version="1.0"?>""")
                    appendLine("""<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">""")
                    appendLine("""<Worksheet ss:Name="DealFixReport"><Table>""")
                    fun row(vararg cells: String) {
                        append("<Row>")
                        cells.forEach { c ->
                            val safe = c.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                            append("""<Cell><Data ss:Type="String">$safe</Data></Cell>""")
                        }
                        appendLine("</Row>")
                    }
                    row("DEAL FIX REPORT", "Generated", timestamp)
                    row("Gross Collection", "INR ${stats.grossCollection}", "Net Revenue", "INR ${stats.netRevenue}")
                    row("Refunds", "INR ${stats.refundAmount}", "Gateway Charges", "INR ${stats.gatewayCharges}")
                    row("Txn ID", "Member ID", "Member Name", "Plan", "Amount", "Method", "Gateway Ref", "Status", "State")
                    transactions.forEach { tx ->
                        row(
                            tx.id, tx.memberId, tx.memberName, tx.planName,
                            tx.amount.toString(), tx.paymentMethod, tx.gatewayReference,
                            tx.paymentStatus, tx.state
                        )
                    }
                    appendLine("</Table></Worksheet></Workbook>")
                }
                file.writeText(xml, Charsets.UTF_8)
            }

            ExportFormat.PDF -> {
                val doc = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = doc.startPage(pageInfo)
                val canvas = page.canvas
                val titlePaint = Paint().apply { textSize = 18f; isFakeBoldText = true }
                val bodyPaint = Paint().apply { textSize = 11f }
                var y = 48f
                canvas.drawText("DEAL FIX REVENUE REPORT", 36f, y, titlePaint)
                y += 28f
                val summaryLines = listOf(
                    "Users: ${stats.totalUsers} (Active: ${stats.activeProfiles}, Suspended: ${stats.suspendedProfiles}, Deleted: ${stats.deletedProfiles})",
                    "Ads: ${stats.totalAds} (Products: ${stats.productAds}, Business: ${stats.businessAds}, Services: ${stats.serviceAds})",
                    "Gross Collection: INR ${"%.2f".format(stats.grossCollection)} | Net Revenue: INR ${"%.2f".format(stats.netRevenue)}",
                    "Refunds: INR ${"%.2f".format(stats.refundAmount)} | Gateway Fees: INR ${"%.2f".format(stats.gatewayCharges)}",
                    "Starter(100): INR ${stats.starter100Revenue} | Basic(500): INR ${stats.basic500Revenue} | Premium(799): INR ${stats.premium799Revenue} | Business(999): INR ${stats.business999Revenue}",
                    "----------------------------------------------------------------------------------"
                )
                summaryLines.forEach { line ->
                    canvas.drawText(line, 36f, y, bodyPaint)
                    y += 18f
                }
                transactions.take(28).forEach { tx ->
                    val rowText = "${tx.memberId} | ${tx.planName} | INR ${tx.amount} | ${tx.paymentStatus} | ${tx.gatewayReference}"
                    canvas.drawText(rowText.take(86), 36f, y, bodyPaint)
                    y += 16f
                }
                doc.finishPage(page)
                FileOutputStream(file).use { out -> doc.writeTo(out) }
                doc.close()
            }
        }
        file
    }

    fun shareFile(context: Context, file: File, format: ExportFormat) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = format.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "DEAL FIX Report (${format.label})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export ${format.label} Report"))
    }
}
