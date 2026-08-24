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

class BuildingSummaryWidgetProvider : AppWidgetProvider() {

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
            val thisWidget = ComponentName(context, BuildingSummaryWidgetProvider::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            updateWidgets(context, appWidgetManager, allWidgetIds)
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_SUMMARY_WIDGET"

        fun updateAllWidgets(context: Context) {
            val intent = Intent(context, BuildingSummaryWidgetProvider::class.java).apply {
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
                        val views = RemoteViews(context.packageName, R.layout.widget_building_summary)

                        // Set Texts
                        views.setTextViewText(R.id.widget_building_name, settings.buildingName)
                        views.setTextViewText(R.id.widget_period_name, "دوره: ${settings.billingPeriod}")

                        views.setTextViewText(
                            R.id.widget_collected_amount,
                            PersianUtils.formatToman(summary.totalPaidAmount)
                        )
                        views.setTextViewText(
                            R.id.widget_paid_units_count,
                            "${PersianUtils.toPersianDigits(summary.paidUnitsCount)} واحد تسویه"
                        )

                        views.setTextViewText(
                            R.id.widget_unpaid_amount,
                            PersianUtils.formatToman(summary.totalUnpaidAmount)
                        )
                        views.setTextViewText(
                            R.id.widget_unpaid_units_count,
                            "${PersianUtils.toPersianDigits(summary.unpaidUnitsCount)} واحد بدهکار"
                        )

                        // Intents
                        // 1. Open MainActivity
                        val mainIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        val mainPendingIntent = PendingIntent.getActivity(
                            context,
                            0,
                            mainIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_root, mainPendingIntent)
                        views.setOnClickPendingIntent(R.id.widget_btn_open_app, mainPendingIntent)

                        // 2. Open Record Payment (open app with extra)
                        val paymentIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra("OPEN_PAYMENT_SHEET", true)
                        }
                        val paymentPendingIntent = PendingIntent.getActivity(
                            context,
                            1,
                            paymentIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_btn_record_payment, paymentPendingIntent)

                        // 3. Refresh Action
                        val refreshIntent = Intent(context, BuildingSummaryWidgetProvider::class.java).apply {
                            action = ACTION_REFRESH_WIDGET
                        }
                        val refreshPendingIntent = PendingIntent.getBroadcast(
                            context,
                            2,
                            refreshIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPendingIntent)

                        appWidgetManager.updateAppWidget(appWidgetId, views)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}
