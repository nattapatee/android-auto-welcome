package com.autowelcome.audio

import androidx.annotation.RawRes
import com.autowelcome.R
import com.autowelcome.data.SoundItem

/** Which kind of moment a built-in sound was designed for. */
enum class SoundCategory(val title: String, val tag: String) {
    WELCOME(title = "ต้อนรับ / Boot", tag = "WELCOME"),
    ALERT(title = "เสียงเตือน", tag = "ALERT"),
    SHUTDOWN(title = "ปิดระบบ", tag = "SHUTDOWN"),
}

data class BuiltInSound(
    val id: String,
    @RawRes val resId: Int,
    val name: String,
    val description: String,
    val category: SoundCategory,
) {
    val uri: String get() = BuiltInSounds.PREFIX + id
}

/**
 * Sounds that ship inside the APK (res/raw). They are stored in preferences
 * as `builtin:<id>` so every slot (welcome, boot SFX, shutdown, alerts, time
 * slots, car profiles) can hold either a built-in sound or a user's own file.
 *
 * All new sounds were synthesized by tools/generate_sounds.py.
 */
object BuiltInSounds {
    const val PREFIX = "builtin:"

    val DefaultWelcome = BuiltInSound(
        id = "default_scifi_chime",
        resId = R.raw.default_scifi_chime,
        name = "Sci-Fi Chime",
        description = "เสียงเริ่มต้นดั้งเดิมของแอป",
        category = SoundCategory.WELCOME,
    )

    val DefaultWarning = BuiltInSound(
        id = "default_warning_chime",
        resId = R.raw.default_warning_chime,
        name = "Warning Chime",
        description = "เสียงเตือนเริ่มต้นดั้งเดิม",
        category = SoundCategory.ALERT,
    )

    val DefaultShutdown = BuiltInSound(
        id = "default_shutdown_chime",
        resId = R.raw.default_shutdown_chime,
        name = "Power-Down Chime",
        description = "เสียงปิดระบบเริ่มต้นดั้งเดิม",
        category = SoundCategory.SHUTDOWN,
    )

    val all: List<BuiltInSound> = listOf(
        DefaultWelcome,
        BuiltInSound("builtin_hud_boot", R.raw.builtin_hud_boot, "HUD Boot Sweep",
            "เสียงกวาดขึ้นแล้วตามด้วยบี๊บยืนยัน 3 ครั้ง", SoundCategory.WELCOME),
        BuiltInSound("builtin_all_green", R.raw.builtin_all_green, "All Green",
            "ระฆังไล่โน้ตขึ้น สดใส สไตล์ระบบพร้อม", SoundCategory.WELCOME),
        BuiltInSound("builtin_cockpit_ready", R.raw.builtin_cockpit_ready, "Cockpit Ready",
            "ติ๊ง-ต่อง แบบห้องนักบิน นุ่มฟังสบาย", SoundCategory.WELCOME),
        BuiltInSound("builtin_warp_engage", R.raw.builtin_warp_engage, "Warp Engage",
            "เสียงชาร์จพลังแล้วระเบิดเบสหนัก", SoundCategory.WELCOME),
        BuiltInSound("builtin_ignition_pulse", R.raw.builtin_ignition_pulse, "Ignition Pulse",
            "จังหวะสตาร์ทเครื่องยนต์ แล้วเสียงพลังพุ่งขึ้น", SoundCategory.WELCOME),
        BuiltInSound("builtin_data_handshake", R.raw.builtin_data_handshake, "Data Handshake",
            "เสียงดิจิทัลสั้นๆ เหมือนระบบกำลังจับคู่กัน", SoundCategory.WELCOME),
        BuiltInSound("builtin_retro_arcade", R.raw.builtin_retro_arcade, "Retro 8-bit Start",
            "เสียงเริ่มเกมแบบ 8-bit สั้นและสนุก", SoundCategory.WELCOME),
        BuiltInSound("builtin_soft_bell", R.raw.builtin_soft_bell, "Soft Bell",
            "ระฆังสองโน้ตเบาๆ เหมาะกับขับตอนกลางคืน", SoundCategory.WELCOME),

        DefaultWarning,
        BuiltInSound("builtin_alert_double_beep", R.raw.builtin_alert_double_beep, "Double Beep",
            "บี๊บคู่ 2 รอบ ชัดและสั้น", SoundCategory.ALERT),
        BuiltInSound("builtin_alert_power_low", R.raw.builtin_alert_power_low, "Power Low",
            "โน้ตไล่ลงเหมือนพลังงานกำลังหมด", SoundCategory.ALERT),
        BuiltInSound("builtin_alert_klaxon", R.raw.builtin_alert_klaxon, "Soft Klaxon",
            "สัญญาณสองโทนแบบนุ่ม ไม่แสบหู", SoundCategory.ALERT),
        BuiltInSound("builtin_alert_radar_ping", R.raw.builtin_alert_radar_ping, "Radar Ping",
            "เสียงโซนาร์ปิ๊งพร้อมเสียงสะท้อน", SoundCategory.ALERT),

        DefaultShutdown,
        BuiltInSound("builtin_power_down_sweep", R.raw.builtin_power_down_sweep, "Power-Down Sweep",
            "เสียงลดระดับลงจนดับ ตามด้วยคลิกปิด", SoundCategory.SHUTDOWN),
        BuiltInSound("builtin_system_offline", R.raw.builtin_system_offline, "System Offline",
            "บี๊บ HUD ไล่ลงแล้วจอดับ", SoundCategory.SHUTDOWN),
        BuiltInSound("builtin_goodbye_chime", R.raw.builtin_goodbye_chime, "Goodbye Chime",
            "ระฆังไล่ลงอบอุ่น แบบลาก่อนเจอกันใหม่", SoundCategory.SHUTDOWN),
        BuiltInSound("builtin_night_fade", R.raw.builtin_night_fade, "Night Fade",
            "คอร์ดนุ่มที่ค่อยๆ จางหาย เหมาะกับจอดกลางคืน", SoundCategory.SHUTDOWN),
    )

    private val byId: Map<String, BuiltInSound> = all.associateBy { it.id }

    fun fromUri(uri: String?): BuiltInSound? {
        if (uri == null || !uri.startsWith(PREFIX)) return null
        return byId[uri.removePrefix(PREFIX)]
    }

    fun isBuiltIn(uri: String?): Boolean = fromUri(uri) != null

    fun inCategory(category: SoundCategory): List<BuiltInSound> = all.filter { it.category == category }

    /** Built-ins as [SoundItem]s, for lists that mix built-ins with user files. */
    fun asSoundItems(): List<SoundItem> = all.map { SoundItem(uri = it.uri, name = it.name) }
}

/** Turns a stored sound URI (built-in or user file) into something playable. */
object SoundResolver {

    fun source(uri: String?, fallback: BuiltInSound): AudioSource {
        if (uri == null) return AudioSource.RawRes(fallback.resId)
        val builtIn = BuiltInSounds.fromUri(uri)
        return if (builtIn != null) {
            AudioSource.RawRes(builtIn.resId)
        } else {
            AudioSource.ContentUri(uri)
        }
    }

    /** Display name for [uri], or null when it is neither a built-in nor a known user file. */
    fun name(uri: String?, userSounds: List<SoundItem>): String? {
        if (uri == null) return null
        BuiltInSounds.fromUri(uri)?.let { return it.name }
        return userSounds.firstOrNull { it.uri == uri }?.name
    }

    fun nameOr(uri: String?, userSounds: List<SoundItem>, fallback: BuiltInSound): String =
        name(uri, userSounds) ?: fallback.name
}
