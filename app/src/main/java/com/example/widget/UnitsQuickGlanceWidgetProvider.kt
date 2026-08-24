package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.database.BuildingDatabase
import com.example.engine.CalculationEngine
import com.example.utils.PersianUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class UnitsQuickGlanceWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET || intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, UnitsQuickGlanceWidgetProvider::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            updateWidgets(context, appWidgetManager, allWidgetIds)
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_UNITS_WIDGET"

        fun updateAllWidgets(context: Context) {
            val intent = Intent(context, UnitsQuickGlanceWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            context.sendBroadcast(intent)
        }

        private fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = BuildingDatabase.getInstance(context)
                    val dao = db.buildingDao()

                    val units = dao.getAllUnits().firstOrNull() ?: emptyList()
                    val expenses = dao.getAllExpenses().firstOrNull() ?: emptyList()
                    val settings = dao.getSettings().firstOrNull() ?: com.example.data.models.BuildingSettingsEntity()
                    val payments = dao.getAllPayments().firstOrNull() ?: emptyList()

                    val calculatedUnits = CalculationEngine.calculateAllUnits(units, expenses, settings, payments)
                    val summary = CalculationEngine.calculateSummary(calculatedUnits, expenses)

                    for (appWidgetId in appWidgetIds) {
                        val views = RemoteViews(context.packageName, R.layout.widget_units_quick)

                        views.setTextViewText(R.id.widget_units_building_title, "${settings.buildingName} (${settings.billingPeriod})")
                        views.setTextViewText(
                            R.id.widget_units_rate,
                            "٪${PersianUtils.toPersianDigits(summary.collectionRatePercent)} وصولی"
                        )

                        val formattedCard = if (settings.managerCardNumber.length == 16) {
                            settings.managerCardNumber.chunked(4).joinToString(" - ")
                        } else {
                            settings.managerCardNumber
                        }
                        views.setTextViewText(
                            R.id.widget_manager_card,
                            PersianUtils.toPersianDigits(formattedCard)
                        )

                        views.setTextViewText(
                            R.id.widget_paid_units_text,
                            "✓ ${PersianUtils.toPersianDigits(summary.paidUnitsCount)} واحد تسویه"
                        )
                        views.setTextViewText(
                            R.id.widget_unpaid_units_text,
                            "✗ ${PersianUtils.toPersianDigits(summary.unpaidUnitsCount)} واحد بدهکار"
                        )

                        // Intents
                        val mainIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        val mainPendingIntent = PendingIntent.getActivity(
                            context,
                            10,
                            mainIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_units_root, mainPendingIntent)
                        views.setOnClickPendingIntent(R.id.widget_units_btn_open, mainPendingIntent)

                        appWidgetManager.updateAppWidget(appWidgetId, views)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}
