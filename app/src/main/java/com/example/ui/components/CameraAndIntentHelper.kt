package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.HotWheelsCar
import java.io.File

object CameraAndIntentHelper {

    fun createCaptureUri(context: Context): Uri {
        val capturesDir = File(context.cacheDir, "captures").apply { mkdirs() }
        val file = File(capturesDir, "hw_scan_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    fun openEbaySoldComps(context: Context, castingName: String, color: String?, releaseYear: Long?) {
        val query = listOfNotNull(
            "Hot Wheels",
            castingName.trim(),
            color?.trim()?.takeIf { it.isNotEmpty() },
            releaseYear?.toString(),
        ).joinToString(" ")
        val encoded = Uri.encode(query)
        val url = "https://www.ebay.com/sch/i.html?_nkw=$encoded&LH_Complete=1&LH_Sold=1"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching { context.startActivity(intent) }
    }

    fun shareInventorySummary(context: Context, summaryText: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Diecast Vault Inventory & Valuation Export")
            putExtra(Intent.EXTRA_TEXT, summaryText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Export Collection Summary"))
        }
    }

    fun buildCsvExport(cars: List<HotWheelsCar>): String {
        val sb = StringBuilder()
        sb.appendLine("Casting,Make,Series,Line,Year,Color,Variation,BaseCode,BaseVerified,Packaging,Condition,Disposition,SellingStrategy,Qty,UnitValueUSD,TotalValueUSD,ValueSource,CostPaidUSD,SoldPriceUSD,SoldQty,Bin")
        for (car in cars) {
            fun esc(s: String?): String = "\"${s.orEmpty().replace("\"", "\"\"")}\""
            val unitDollars = String.format(java.util.Locale.US, "%.2f", car.unitValueCents / 100.0)
            val totalDollars = String.format(java.util.Locale.US, "%.2f", car.totalValueCents / 100.0)
            val paidDollars = car.costPaidCents?.let { String.format(java.util.Locale.US, "%.2f", it / 100.0) } ?: ""
            val soldDollars = car.soldPriceCents?.let { String.format(java.util.Locale.US, "%.2f", it / 100.0) } ?: ""
            sb.appendLine(
                listOf(
                    esc(car.castingName),
                    esc(car.make),
                    esc(car.series),
                    esc(car.seriesLineEnum.label),
                    car.releaseYear?.toString() ?: "",
                    esc(car.color),
                    esc(car.variation),
                    esc(car.baseCode),
                    car.baseVerified.toString(),
                    esc(car.packagingTypeEnum.label),
                    esc(car.conditionEnum.label),
                    esc(car.dispositionEnum.label),
                    esc(car.sellingStrategyEnum.label),
                    car.quantity.toString(),
                    unitDollars,
                    totalDollars,
                    esc(car.valueSourceEnum.shortBadge),
                    paidDollars,
                    soldDollars,
                    (car.soldQuantity ?: 0L).toString(),
                    esc(car.binName),
                ).joinToString(",")
            )
        }
        return sb.toString()
    }
}
