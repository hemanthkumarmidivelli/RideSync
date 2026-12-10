package com.ridedeck.app.util

import android.content.Context
import androidx.core.content.edit
import com.ridedeck.app.data.RouteOptions
import com.ridedeck.app.data.ThemeMode

enum class HelmetTapAction { ALWAYS_ENABLED, ONLY_WHEN_DISCONNECTED }
enum class VolumeShortcutMode { MEDIA_SKIP, MAP_ZOOM }

object Prefs {
    private const val FILE = "ridedeck"
    private const val KEY_OVERLAY = "overlay_enabled"
    private const val KEY_READ_MESSAGES = "read_messages_aloud"
    private const val KEY_RECORD_TRIPS = "record_trips"
    private const val KEY_SPEED_LIMIT = "speed_limit"
    private const val KEY_THEME = "theme_mode"
    private const val KEY_PLACES = "saved_places"
    private const val KEY_RECENT_PLACES = "recent_places"
    private const val KEY_RECENT_PLACES_ON = "recent_places_on"
    private const val KEY_AVOID_HIGHWAYS = "route_avoid_highways"
    private const val KEY_AVOID_TOLLS = "route_avoid_tolls"
    private const val KEY_SOS_ALARM_VOLUME = "sos_saved_alarm_volume"
    private const val KEY_SOS_CONTACTS = "sos_contacts"
    private const val KEY_SOS_CRASH = "sos_crash"
    private const val KEY_SOS_BUTTON = "sos_button"
    private const val KEY_SOS_SMS_ASKED = "sos_sms_asked"
    private const val KEY_SOS_NOTIFICATION_ASKED = "sos_notification_asked"
    private const val KEY_THERMAL = "thermal_guard"
    private const val KEY_WEATHER = "weather_enabled"
    private const val KEY_RAIN_VOICE = "rain_voice"
    private const val KEY_MILES = "units_miles"
    private const val KEY_PINNED_APPS = "pinned_apps"
    private const val KEY_DASH_SLOTS = "dash_slots"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_MESSAGE_APPS_SEEN = "message_apps_seen"
    private const val KEY_MESSAGE_APPS_MUTED = "message_apps_muted"
    private const val KEY_MAPTILER_KEY = "maptiler_api_key"
    const val DEFAULT_MAPTILER_KEY = "TathupdFr0W00xGy7U5B"

    fun maptilerApiKey(context: Context): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY_MAPTILER_KEY, DEFAULT_MAPTILER_KEY).orEmpty().ifEmpty { DEFAULT_MAPTILER_KEY }

    fun setMaptilerApiKey(context: Context, key: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY_MAPTILER_KEY, key.trim()).apply()
    }

    fun pinnedApps(context: Context): String? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY_PINNED_APPS, null)

    fun setPinnedApps(context: Context, json: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY_PINNED_APPS, json).apply()
    }

    /** Packages that posted a chat notification so far (to list them in Settings). */
    fun messageAppsSeen(context: Context): String? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY_MESSAGE_APPS_SEEN, null)

    fun setMessageAppsSeen(context: Context, json: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY_MESSAGE_APPS_SEEN, json).apply()
    }

    /** Chat apps the driver does not want on the dashboard or read aloud. */
    fun messageAppsMuted(context: Context): String? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY_MESSAGE_APPS_MUTED, null)

    fun setMessageAppsMuted(context: Context, json: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY_MESSAGE_APPS_MUTED, json).apply()
    }

    fun dashSlots(context: Context): String? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY_DASH_SLOTS, null)

    fun markerShape(context: Context): String = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("marker_shape", "MODERN").orEmpty()
    fun markerColor(context: Context): Int = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt("marker_color", 0)
    fun setMarker(context: Context, shape: String, color: Int) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putString("marker_shape", shape); putInt("marker_color", color) }
    }

    fun voiceSpeechRate(context: Context): Float = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getFloat("voice_speech_rate", 1f).coerceIn(0.75f, 1.25f)
    fun setVoiceSpeechRate(context: Context, rate: Float) { context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putFloat("voice_speech_rate", rate.coerceIn(0.75f, 1.25f)) } }
    fun voiceTtsName(context: Context): String? = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("voice_tts_name", null)
    fun setVoiceTtsName(context: Context, name: String?) { context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { if (name == null) remove("voice_tts_name") else putString("voice_tts_name", name) } }

    /** A light tick on buttons; the Android touch-vibration setting still has the final say. */
    fun hapticsEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_HAPTICS, true)

    fun setHapticsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_HAPTICS, enabled).apply()
    }

    fun milesUnit(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_MILES, false)

    fun setMilesUnit(context: Context, miles: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_MILES, miles).apply()
    }

    fun overlayEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_OVERLAY, false)

    fun setOverlayEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_OVERLAY, enabled).apply()
    }

    fun readMessagesAloud(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_READ_MESSAGES, false)

    fun setReadMessagesAloud(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_READ_MESSAGES, enabled).apply()
    }

    fun recordTrips(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_RECORD_TRIPS, true)

    fun setRecordTrips(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_RECORD_TRIPS, enabled).apply()
    }

    /** On by default; a driver who has flipped it keeps their choice. */
    fun speedLimit(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_SPEED_LIMIT, true)

    fun setSpeedLimit(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_SPEED_LIMIT, enabled).apply()
    }

    fun themeMode(context: Context): ThemeMode =
        runCatching {
            ThemeMode.valueOf(context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY_THEME, null).orEmpty())
        }.getOrDefault(ThemeMode.AUTO)

    fun setThemeMode(context: Context, mode: ThemeMode) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY_THEME, mode.name).apply()
    }

    /** The music app whose session was on screen last; "play" with nothing running starts this one. */
    fun lastMusicApp(context: Context): String? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("last_music_app", null)

    fun setLastMusicApp(context: Context, packageName: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString("last_music_app", packageName).apply()
    }

    fun savedPlaces(context: Context): String? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY_PLACES, null)

    fun setSavedPlaces(context: Context, json: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY_PLACES, json).apply()
    }

    /** The last chosen destinations (cleared when the driver turns the history off). */
    fun recentPlaces(context: Context): String? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY_RECENT_PLACES, null)

    fun setRecentPlaces(context: Context, json: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY_RECENT_PLACES, json).apply()
    }

    fun offlineAreas(context: Context): String? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("offline_areas", null)

    fun setOfflineAreas(context: Context, json: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString("offline_areas", json).apply()
    }

    /** JSON of the trip being guided (see ActiveTrip), null when none. */
    fun activeTrip(context: Context): String? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("active_trip", null)

    fun setActiveTrip(context: Context, json: String?) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().apply { if (json == null) remove("active_trip") else putString("active_trip", json) }.apply()
    }

    fun recentPlacesOn(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_RECENT_PLACES_ON, true)

    fun setRecentPlacesOn(context: Context, on: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_RECENT_PLACES_ON, on).apply()
    }

    fun weatherEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_WEATHER, true)

    fun setWeatherEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_WEATHER, enabled).apply()
    }

    fun rainVoice(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_RAIN_VOICE, true)

    fun setRainVoice(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_RAIN_VOICE, enabled).apply()
    }

    fun dialerPrompted(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("dialer_prompted", false)

    fun setDialerPrompted(context: Context) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("dialer_prompted", true).apply()
    }

    fun thermalGuard(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_THERMAL, true)

    fun setThermalGuard(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_THERMAL, enabled).apply()
    }

    fun sosContacts(context: Context): String? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY_SOS_CONTACTS, null)

    fun setSosContacts(context: Context, json: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY_SOS_CONTACTS, json).apply()
    }

    fun sosCrash(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_SOS_CRASH, false)

    fun setSosCrash(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_SOS_CRASH, enabled).apply()
    }

    fun sosButton(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_SOS_BUTTON, false)

    fun setSosButton(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_SOS_BUTTON, enabled).apply()
    }

    /** Persists that the SMS permission was requested once, so a permanent denial still offers Settings. */
    fun sosSmsAsked(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_SOS_SMS_ASKED, false)

    fun setSosSmsAsked(context: Context) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_SOS_SMS_ASKED, true).apply()
    }

    /** Same for POST_NOTIFICATIONS; rememberSaveable alone forgot it on a cold start. */
    fun sosNotificationAsked(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_SOS_NOTIFICATION_ASKED, false)

    fun setSosNotificationAsked(context: Context) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_SOS_NOTIFICATION_ASKED, true).apply()
    }

    /** The alarm volume to put back after an SOS countdown that was cut short by the process dying; -1 when none. */
    fun sosSavedAlarmVolume(context: Context): Int =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt(KEY_SOS_ALARM_VOLUME, -1)

    fun setSosSavedAlarmVolume(context: Context, volume: Int) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt(KEY_SOS_ALARM_VOLUME, volume).apply()
    }

    fun routeOptions(context: Context): RouteOptions {
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return RouteOptions(
            avoidHighways = p.getBoolean(KEY_AVOID_HIGHWAYS, false),
            avoidTolls = p.getBoolean(KEY_AVOID_TOLLS, false),
        )
    }

    fun setRouteOptions(context: Context, options: RouteOptions) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_AVOID_HIGHWAYS, options.avoidHighways).putBoolean(KEY_AVOID_TOLLS, options.avoidTolls).apply()
    }

    // Bike & Fuel Tank
    fun bikeName(context: Context): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("bike_name", "CB350") ?: "CB350"
    fun setBikeName(context: Context, name: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putString("bike_name", name.trim()) }
    }

    fun tankMaxCapacityLiters(context: Context): Float =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getFloat("tank_max_capacity_l", 15.0f).coerceIn(1f, 50f)
    fun setTankMaxCapacityLiters(context: Context, liters: Float) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putFloat("tank_max_capacity_l", liters.coerceIn(1f, 50f)) }
    }

    fun averageMileageKmPerL(context: Context): Float =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getFloat("avg_mileage_km_l", 35.0f).coerceIn(1f, 120f)
    fun setAverageMileageKmPerL(context: Context, kmPerL: Float) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putFloat("avg_mileage_km_l", kmPerL.coerceIn(1f, 120f)) }
    }

    fun currentFuelLiters(context: Context): Float =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getFloat("current_fuel_l", 10.0f).coerceAtLeast(0f)
    fun setCurrentFuelLiters(context: Context, liters: Float) {
        val max = tankMaxCapacityLiters(context)
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putFloat("current_fuel_l", liters.coerceIn(0f, max)) }
    }

    // Helmet Battery
    fun selectedHelmetAddress(context: Context): String? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("helmet_bt_address", null)
    fun selectedHelmetName(context: Context): String? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("helmet_bt_name", null)
    fun setSelectedHelmet(context: Context, address: String?, name: String?) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit {
            if (address == null) remove("helmet_bt_address") else putString("helmet_bt_address", address)
            if (name == null) remove("helmet_bt_name") else putString("helmet_bt_name", name)
        }
    }

    fun helmetTapAction(context: Context): HelmetTapAction {
        val raw = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("helmet_tap_action", null)
        return HelmetTapAction.entries.firstOrNull { it.name == raw } ?: HelmetTapAction.ONLY_WHEN_DISCONNECTED
    }
    fun setHelmetTapAction(context: Context, action: HelmetTapAction) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putString("helmet_tap_action", action.name) }
    }

    // Maps Auto-Minimize (10, 15, or 0 for Off)
    fun mapAutoMinimizeSec(context: Context): Int =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt("map_auto_minimize_sec", 15)
    fun setMapAutoMinimizeSec(context: Context, sec: Int) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putInt("map_auto_minimize_sec", sec) }
    }

    // Rider Pro Features (strictly gated)
    fun speedometerNeedleEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("pro_speedometer_needle", true)
    fun setSpeedometerNeedleEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("pro_speedometer_needle", enabled) }
    }

    fun speedLimitHaloEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("pro_speed_halo", true)
    fun setSpeedLimitHaloEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("pro_speed_halo", enabled) }
    }

    fun tunnelSunlightContrastEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("pro_light_contrast", true)
    fun setTunnelSunlightContrastEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("pro_light_contrast", enabled) }
    }

    fun autoParkPinEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("pro_auto_park_pin", true)
    fun setAutoParkPinEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("pro_auto_park_pin", enabled) }
    }

    fun volumeShortcutsEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("pro_volume_shortcuts", false)
    fun setVolumeShortcutsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("pro_volume_shortcuts", enabled) }
    }

    fun volumeShortcutMode(context: Context): VolumeShortcutMode {
        val raw = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("pro_volume_mode", null)
        return VolumeShortcutMode.entries.firstOrNull { it.name == raw } ?: VolumeShortcutMode.MEDIA_SKIP
    }
    fun setVolumeShortcutMode(context: Context, mode: VolumeShortcutMode) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putString("pro_volume_mode", mode.name) }
    }

    fun rainTouchLockEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("pro_rain_touch_lock", true)
    fun setRainTouchLockEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("pro_rain_touch_lock", enabled) }
    }

    fun fuelCoffeeDetourEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("pro_fuel_coffee_detour", true)
    fun setFuelCoffeeDetourEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("pro_fuel_coffee_detour", enabled) }
    }

    fun tankRangeReserveNudgeEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("pro_tank_reserve_nudge", false)
    fun setTankRangeReserveNudgeEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("pro_tank_reserve_nudge", enabled) }
    }

    fun leanAngleEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("pro_lean_angle", false)
    fun setLeanAngleEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("pro_lean_angle", enabled) }
    }

    fun leanZeroRollRad(context: Context): Float =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getFloat("pro_lean_zero_roll", 0f)
    fun leanZeroPitchRad(context: Context): Float =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getFloat("pro_lean_zero_pitch", 0f)
    fun setLeanZeroOffset(context: Context, rollRad: Float, pitchRad: Float) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit {
            putFloat("pro_lean_zero_roll", rollRad)
            putFloat("pro_lean_zero_pitch", pitchRad)
        }
    }

    fun maintenanceRemindersEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("pro_maintenance_enabled", false)
    fun setMaintenanceRemindersEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("pro_maintenance_enabled", enabled) }
    }

    fun cumulativeOdometerKm(context: Context): Float =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getFloat("pro_odometer_km", 0f).coerceAtLeast(0f)
    fun setCumulativeOdometerKm(context: Context, km: Float) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putFloat("pro_odometer_km", km.coerceAtLeast(0f)) }
    }

    fun chainLubeIntervalKm(context: Context): Int =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt("pro_chain_lube_interval", 500).coerceAtLeast(50)
    fun setChainLubeIntervalKm(context: Context, km: Int) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putInt("pro_chain_lube_interval", km.coerceAtLeast(50)) }
    }
    fun chainLubeLastResetOdoKm(context: Context): Float =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getFloat("pro_chain_lube_reset_odo", 0f)
    fun resetChainLube(context: Context) {
        val odo = cumulativeOdometerKm(context)
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putFloat("pro_chain_lube_reset_odo", odo) }
    }

    fun oilServiceIntervalKm(context: Context): Int =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt("pro_oil_service_interval", 3000).coerceAtLeast(100)
    fun setOilServiceIntervalKm(context: Context, km: Int) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putInt("pro_oil_service_interval", km.coerceAtLeast(100)) }
    }
    fun oilServiceLastResetOdoKm(context: Context): Float =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getFloat("pro_oil_service_reset_odo", 0f)
    fun resetOilService(context: Context) {
        val odo = cumulativeOdometerKm(context)
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putFloat("pro_oil_service_reset_odo", odo) }
    }

    fun gpxExportEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("pro_gpx_export", false)
    fun setGpxExportEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("pro_gpx_export", enabled) }
    }

    fun autoReplySmsEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("pro_auto_reply_sms", false)
    fun setAutoReplySmsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("pro_auto_reply_sms", enabled) }
    }
    fun autoReplySmsText(context: Context): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(
            "pro_auto_reply_sms_text",
            "I'm currently riding my motorcycle and will call you back when I stop safely.",
        ) ?: "I'm currently riding my motorcycle and will call you back when I stop safely."
    fun setAutoReplySmsText(context: Context, text: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putString("pro_auto_reply_sms_text", text) }
    }

    fun parkedBikeLat(context: Context): Double? {
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return if (p.contains("parked_bike_lat")) java.lang.Double.longBitsToDouble(p.getLong("parked_bike_lat", 0L)) else null
    }
    fun parkedBikeLon(context: Context): Double? {
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return if (p.contains("parked_bike_lon")) java.lang.Double.longBitsToDouble(p.getLong("parked_bike_lon", 0L)) else null
    }
    fun parkedBikeTimestampMs(context: Context): Long? {
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return if (p.contains("parked_bike_ts")) p.getLong("parked_bike_ts", 0L) else null
    }
    fun setParkedBike(context: Context, lat: Double, lon: Double, timestampMs: Long) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit {
            putLong("parked_bike_lat", java.lang.Double.doubleToRawLongBits(lat))
            putLong("parked_bike_lon", java.lang.Double.doubleToRawLongBits(lon))
            putLong("parked_bike_ts", timestampMs)
        }
    }
    fun clearParkedBike(context: Context) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit {
            remove("parked_bike_lat")
            remove("parked_bike_lon")
            remove("parked_bike_ts")
        }
    }
}
