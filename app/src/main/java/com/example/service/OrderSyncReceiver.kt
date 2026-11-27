package com.example.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.os.SystemClock
import com.example.R
import com.example.data.model.FirestoreOrder
import com.example.data.repository.K9FirestoreRepository
import com.example.util.NotificationHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class OrderSyncReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val action = intent?.action.orEmpty()

        if (action == ACTION_PAUSE_MONITOR) {
            OrderAlertPreferences.setBackgroundAlertsEnabled(appContext, false)
            cancelScheduledChecks(appContext)
            OrderMonitorService.stop(appContext)
            return
        }

        if (!OrderAlertPreferences.isBackgroundAlertsEnabled(appContext) ||
            !NotificationHelper.hasNotificationPermission(appContext)
        ) {
            cancelScheduledChecks(appContext)
            return
        }

        val pendingResult = goAsync()
        val wakeLock = runCatching {
            val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "K9Dairy:DozeSyncWakeLock")?.apply {
                setReferenceCounted(false)
                acquire(15_000L)
            }
        }.getOrNull()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val user = FirebaseAuth.getInstance().currentUser
                if (user != null) {
                    val db = FirebaseFirestore.getInstance(
                        appContext.getString(R.string.firestore_database_id)
                    )

                    if (OrderAlertPreferences.isTeamMonitorActive(appContext) &&
                        OrderAlertPreferences.getTeamMonitorUid(appContext) == user.uid
                    ) {
                        val teamSnap = runCatching {
                            db.collection(K9FirestoreRepository.COLLECTION_ORDERS)
                                .get(Source.SERVER)
                                .await()
                        }.getOrElse {
                            runCatching {
                                db.collection(K9FirestoreRepository.COLLECTION_ORDERS)
                                    .get()
                                    .await()
                            }.getOrNull()
                        }
                        if (teamSnap != null) {
                            val teamOrders = teamSnap.documents.mapNotNull { doc ->
                                doc.toObject(
                                    FirestoreOrder::class.java,
                                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                                )?.toDomain()
                            }
                            OrderAlertCoordinator.processTeamOrders(appContext, teamOrders)
                        }
                    }

                    val customerSnap = runCatching {
                        db.collection(K9FirestoreRepository.COLLECTION_ORDERS)
                            .whereEqualTo("userId", user.uid)
                            .get(Source.SERVER)
                            .await()
                    }.getOrElse {
                        runCatching {
                            db.collection(K9FirestoreRepository.COLLECTION_ORDERS)
                                .whereEqualTo("userId", user.uid)
                                .get()
                                .await()
                        }.getOrNull()
                    }
                    if (customerSnap != null) {
                        val customerOrders = customerSnap.documents.mapNotNull { doc ->
                            doc.toObject(
                                FirestoreOrder::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )?.toDomain()
                        }
                        OrderAlertCoordinator.processCustomerOrders(appContext, user.uid, customerOrders)
                    }
                }
            } finally {
                if (OrderAlertPreferences.isBackgroundAlertsEnabled(appContext)) {
                    scheduleNextDozeCheck(appContext)
                }
                runCatching {
                    if (wakeLock?.isHeld == true) {
                        wakeLock.release()
                    }
                }
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_DOZE_SYNC = "com.example.action.DOZE_ORDER_SYNC"
        const val ACTION_PAUSE_MONITOR = "com.example.action.PAUSE_ORDER_MONITOR"
        private const val DOZE_CHECK_INTERVAL_MS = 5 * 60_000L
        private const val REQUEST_CODE_DOZE_SYNC = 9101

        private fun buildSyncPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context.applicationContext, OrderSyncReceiver::class.java).apply {
                action = ACTION_DOZE_SYNC
            }
            return PendingIntent.getBroadcast(
                context.applicationContext,
                REQUEST_CODE_DOZE_SYNC,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun scheduleNextDozeCheck(context: Context, delayMs: Long = DOZE_CHECK_INTERVAL_MS) {
            if (!OrderAlertPreferences.isBackgroundAlertsEnabled(context)) return
            val alarmManager =
                context.applicationContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                    ?: return
            val triggerAt = SystemClock.elapsedRealtime() + delayMs.coerceAtLeast(10_000L)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerAt,
                buildSyncPendingIntent(context)
            )
        }

        fun cancelScheduledChecks(context: Context) {
            val alarmManager =
                context.applicationContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                    ?: return
            alarmManager.cancel(buildSyncPendingIntent(context))
        }
    }
}
