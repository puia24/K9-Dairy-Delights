package com.example.service

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.OrderEntity
import org.json.JSONArray
import org.json.JSONObject

object OrderAlertPreferences {

    private const val PREFS_NAME = "k9_order_alert_prefs"
    private const val KEY_BG_ALERTS_ENABLED = "bg_alerts_enabled"
    private const val KEY_TEAM_MONITOR_ACTIVE = "team_monitor_active"
    private const val KEY_TEAM_MONITOR_UID = "team_monitor_uid"
    private const val KEY_TEAM_MONITOR_NAME = "team_monitor_name"
    private const val KEY_TEAM_MONITOR_ROLE = "team_monitor_role"
    private const val KEY_TEAM_BASELINE_READY = "team_baseline_ready"
    private const val KEY_KNOWN_TEAM_ORDER_IDS = "known_team_order_ids_json"
    private const val KEY_KNOWN_CANCELLED_TEAM_ORDER_IDS = "known_cancelled_team_order_ids_json"
    private const val KEY_CUST_BASELINE_PREFIX = "cust_baseline_"
    private const val KEY_CUST_SIGNATURES_PREFIX = "cust_signatures_"

    private const val MAX_TRACKED_TEAM_ORDERS = 400
    private const val MAX_TRACKED_CUSTOMER_ORDERS = 250

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun orderUpdateSignature(order: OrderEntity): String =
        "${order.orderStatus}|${order.estimatedDelivery}|${order.adminResponseNote}|${order.paymentStatus}"

    fun isBackgroundAlertsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BG_ALERTS_ENABLED, true)

    fun setBackgroundAlertsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_BG_ALERTS_ENABLED, enabled).apply()
    }

    fun isTeamMonitorActive(context: Context): Boolean =
        prefs(context).getBoolean(KEY_TEAM_MONITOR_ACTIVE, false)

    fun getTeamMonitorUid(context: Context): String =
        prefs(context).getString(KEY_TEAM_MONITOR_UID, "").orEmpty()

    fun getTeamMonitorName(context: Context): String =
        prefs(context).getString(KEY_TEAM_MONITOR_NAME, "").orEmpty()

    fun getTeamMonitorRole(context: Context): String =
        prefs(context).getString(KEY_TEAM_MONITOR_ROLE, "").orEmpty()

    fun setTeamMonitorActive(
        context: Context,
        active: Boolean,
        uid: String,
        staffName: String,
        role: String
    ) {
        prefs(context).edit()
            .putBoolean(KEY_TEAM_MONITOR_ACTIVE, active)
            .putString(KEY_TEAM_MONITOR_UID, uid)
            .putString(KEY_TEAM_MONITOR_NAME, staffName)
            .putString(KEY_TEAM_MONITOR_ROLE, role)
            .apply()
    }

    fun clearTeamMonitor(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_TEAM_MONITOR_ACTIVE, false)
            .remove(KEY_TEAM_MONITOR_UID)
            .remove(KEY_TEAM_MONITOR_NAME)
            .remove(KEY_TEAM_MONITOR_ROLE)
            .remove(KEY_TEAM_BASELINE_READY)
            .remove(KEY_KNOWN_TEAM_ORDER_IDS)
            .remove(KEY_KNOWN_CANCELLED_TEAM_ORDER_IDS)
            .apply()
    }

    fun isTeamBaselineReady(context: Context): Boolean =
        prefs(context).getBoolean(KEY_TEAM_BASELINE_READY, false)

    fun setTeamBaselineReady(context: Context, ready: Boolean) {
        prefs(context).edit().putBoolean(KEY_TEAM_BASELINE_READY, ready).apply()
    }

    fun getKnownTeamOrderIds(context: Context): LinkedHashSet<String> {
        val raw = prefs(context).getString(KEY_KNOWN_TEAM_ORDER_IDS, null) ?: return linkedSetOf()
        val set = linkedSetOf<String>()
        runCatching {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val id = array.optString(i)
                if (id.isNotBlank()) set.add(id)
            }
        }
        return set
    }

    fun saveKnownTeamOrderIds(context: Context, ids: Collection<String>) {
        val list = ids.toList()
        val trimmed = if (list.size > MAX_TRACKED_TEAM_ORDERS) {
            list.takeLast(MAX_TRACKED_TEAM_ORDERS)
        } else {
            list
        }
        val array = JSONArray()
        trimmed.forEach { array.put(it) }
        prefs(context).edit()
            .putString(KEY_KNOWN_TEAM_ORDER_IDS, array.toString())
            .apply()
    }

    fun getKnownCancelledTeamOrderIds(context: Context): LinkedHashSet<String> {
        val raw = prefs(context).getString(KEY_KNOWN_CANCELLED_TEAM_ORDER_IDS, null)
            ?: return linkedSetOf()
        val set = linkedSetOf<String>()
        runCatching {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val id = array.optString(i)
                if (id.isNotBlank()) set.add(id)
            }
        }
        return set
    }

    fun saveKnownCancelledTeamOrderIds(context: Context, ids: Collection<String>) {
        val list = ids.toList()
        val trimmed = if (list.size > MAX_TRACKED_TEAM_ORDERS) {
            list.takeLast(MAX_TRACKED_TEAM_ORDERS)
        } else {
            list
        }
        val array = JSONArray()
        trimmed.forEach { array.put(it) }
        prefs(context).edit()
            .putString(KEY_KNOWN_CANCELLED_TEAM_ORDER_IDS, array.toString())
            .apply()
    }

    fun isCustomerBaselineReady(context: Context, uid: String): Boolean =
        prefs(context).getBoolean("$KEY_CUST_BASELINE_PREFIX$uid", false)

    fun setCustomerBaselineReady(context: Context, uid: String, ready: Boolean) {
        prefs(context).edit().putBoolean("$KEY_CUST_BASELINE_PREFIX$uid", ready).apply()
    }

    fun getCustomerOrderSignatures(context: Context, uid: String): LinkedHashMap<String, String> {
        val raw = prefs(context).getString("$KEY_CUST_SIGNATURES_PREFIX$uid", null)
            ?: return linkedMapOf()
        val map = linkedMapOf<String, String>()
        runCatching {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = obj.optString(key)
            }
        }
        return map
    }

    fun saveCustomerOrderSignatures(context: Context, uid: String, map: Map<String, String>) {
        val entries = map.entries.toList()
        val trimmed = if (entries.size > MAX_TRACKED_CUSTOMER_ORDERS) {
            entries.takeLast(MAX_TRACKED_CUSTOMER_ORDERS)
        } else {
            entries
        }
        val obj = JSONObject()
        trimmed.forEach { (k, v) -> obj.put(k, v) }
        prefs(context).edit()
            .putString("$KEY_CUST_SIGNATURES_PREFIX$uid", obj.toString())
            .apply()
    }
}
