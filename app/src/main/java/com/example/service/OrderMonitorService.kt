package com.example.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.FirestoreOrder
import com.example.data.repository.K9FirestoreRepository
import com.example.util.NotificationHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class OrderMonitorService : Service() {

    private var teamListener: ListenerRegistration? = null
    private var customerListener: ListenerRegistration? = null
    private var activeListenerUid: String = ""
    private var activeListenerTeamMode: Boolean = false
    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        if (firebaseAuth.currentUser == null || !OrderAlertPreferences.isBackgroundAlertsEnabled(this)) {
            clearListeners()
            stopSelf()
        } else {
            refreshListeners()
        }
    }

    override fun onCreate() {
        super.onCreate()
        FirebaseAuth.getInstance().addAuthStateListener(authListener)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!OrderAlertPreferences.isBackgroundAlertsEnabled(this) ||
            !NotificationHelper.hasNotificationPermission(this) ||
            FirebaseAuth.getInstance().currentUser == null
        ) {
            clearListeners()
            stopSelf()
            return START_NOT_STICKY
        }

        val isTeamActive = isTeamActiveForCurrentUser()
        val staffLabel = OrderAlertPreferences.getTeamMonitorName(this)
        val notification = NotificationHelper.buildMonitorServiceNotification(
            context = this,
            isTeamActive = isTeamActive,
            staffLabel = staffLabel
        )
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING
        } else {
            0
        }
        ServiceCompat.startForeground(
            this,
            NotificationHelper.NOTIFICATION_ID_MONITOR,
            notification,
            serviceType
        )

        refreshListeners()
        OrderSyncReceiver.scheduleNextDozeCheck(applicationContext)
        return START_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        OrderSyncReceiver.scheduleNextDozeCheck(applicationContext, 15_000L)
        clearListeners()
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (OrderAlertPreferences.isBackgroundAlertsEnabled(applicationContext)) {
            OrderSyncReceiver.scheduleNextDozeCheck(applicationContext, 15_000L)
        }
    }

    override fun onDestroy() {
        FirebaseAuth.getInstance().removeAuthStateListener(authListener)
        clearListeners()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun isTeamActiveForCurrentUser(): Boolean {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return false
        return OrderAlertPreferences.isTeamMonitorActive(this) &&
            OrderAlertPreferences.getTeamMonitorUid(this) == uid
    }

    private fun refreshListeners() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid.isNullOrBlank()) {
            clearListeners()
            return
        }
        val teamMode = isTeamActiveForCurrentUser()
        if (uid == activeListenerUid && teamMode == activeListenerTeamMode && customerListener != null) {
            return
        }

        clearListeners()
        activeListenerUid = uid
        activeListenerTeamMode = teamMode

        val db = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))

        customerListener = db.collection(K9FirestoreRepository.COLLECTION_ORDERS)
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val orders = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        FirestoreOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDomain()
                }
                OrderAlertCoordinator.processCustomerOrders(applicationContext, uid, orders)
            }

        if (teamMode) {
            teamListener = db.collection(K9FirestoreRepository.COLLECTION_ORDERS)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    val orders = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            FirestoreOrder::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.toDomain()
                    }
                    OrderAlertCoordinator.processTeamOrders(applicationContext, orders)
                }
        }
    }

    private fun clearListeners() {
        teamListener?.remove()
        teamListener = null
        customerListener?.remove()
        customerListener = null
        activeListenerUid = ""
        activeListenerTeamMode = false
    }

    companion object {
        fun startOrUpdate(context: Context) {
            val appContext = context.applicationContext
            if (!OrderAlertPreferences.isBackgroundAlertsEnabled(appContext) ||
                !NotificationHelper.hasNotificationPermission(appContext) ||
                FirebaseAuth.getInstance().currentUser == null
            ) {
                stop(appContext)
                return
            }

            OrderSyncReceiver.scheduleNextDozeCheck(appContext)
            runCatching {
                ContextCompat.startForegroundService(
                    appContext,
                    Intent(appContext, OrderMonitorService::class.java)
                )
            }
        }

        fun tryStartFromBootOrBackground(context: Context) {
            val appContext = context.applicationContext
            if (!OrderAlertPreferences.isBackgroundAlertsEnabled(appContext) ||
                !NotificationHelper.hasNotificationPermission(appContext) ||
                FirebaseAuth.getInstance().currentUser == null
            ) {
                return
            }
            OrderSyncReceiver.scheduleNextDozeCheck(appContext, 15_000L)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                runCatching {
                    ContextCompat.startForegroundService(
                        appContext,
                        Intent(appContext, OrderMonitorService::class.java)
                    )
                }
            }
        }

        fun stop(context: Context) {
            val appContext = context.applicationContext
            runCatching {
                appContext.stopService(Intent(appContext, OrderMonitorService::class.java))
            }
        }
    }
}
