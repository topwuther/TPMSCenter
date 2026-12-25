package com.topwuther.tpmscenter.receiver

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.topwuther.tpmscenter.ui.widget.TPMSWidget

class TPMSWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget
        get() = TPMSWidget()
}