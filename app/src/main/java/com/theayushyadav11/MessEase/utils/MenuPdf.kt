package com.theayushyadav11.MessEase.utils

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import com.theayushyadav11.MessEase.Models.Menu
import com.theayushyadav11.MessEase.R
import com.theayushyadav11.MessEase.databinding.ActivityShowMenuBinding
import java.io.ByteArrayOutputStream

/**
 * Builds the menu PDF on this device from the menu data, so nothing has to be stored in
 * Firebase Storage. It draws the same table as ShowMenuActivity.
 */
object MenuPdf {

    private const val PAGE_MARGIN = 20

    fun render(context: Context, menu: Menu): ByteArray {
        val binding = ActivityShowMenuBinding.inflate(LayoutInflater.from(lightContext(context)))
        val cells = listOf(
            listOf(binding.sube, binding.mobe, binding.tube, binding.webe, binding.thbe, binding.frbe, binding.sabe),
            listOf(binding.sulu, binding.molu, binding.tulu, binding.welu, binding.thlu, binding.frlu, binding.salu),
            listOf(binding.susn, binding.mosn, binding.tusn, binding.wesn, binding.thsn, binding.frsn, binding.sasn),
            listOf(binding.sudi, binding.modi, binding.tudi, binding.wedi, binding.thdi, binding.frdi, binding.sadi),
        )
        for (meal in 0..3) {
            for (day in 0..6) {
                cells[meal][day].text = menu.menu[day + 1].particulars[meal].food
            }
        }

        val table = binding.layout
        table.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        table.layout(0, 0, table.measuredWidth, table.measuredHeight)

        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(
                table.measuredWidth + 2 * PAGE_MARGIN,
                table.measuredHeight + 2 * PAGE_MARGIN,
                1
            ).create()
            val page = document.startPage(pageInfo)
            page.canvas.drawColor(Color.WHITE)
            page.canvas.translate(PAGE_MARGIN.toFloat(), PAGE_MARGIN.toFloat())
            table.draw(page.canvas)
            document.finishPage(page)
            return ByteArrayOutputStream().use { out ->
                document.writeTo(out)
                out.toByteArray()
            }
        } finally {
            document.close()
        }
    }

    // Most cells take their text colour from the theme; force the light theme so the PDF
    // reads the same whether or not the approver's phone is in dark mode.
    private fun lightContext(context: Context): Context {
        val config = Configuration(context.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_NO
        }
        return ContextThemeWrapper(context, R.style.Theme_MyApplication).apply {
            applyOverrideConfiguration(config)
        }
    }
}
