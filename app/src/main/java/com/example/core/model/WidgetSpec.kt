package com.example.core.model

import org.json.JSONArray
import org.json.JSONObject

enum class WidgetSize(val wire: String, val label: String) {
    SMALL("small", "Small"),
    MEDIUM("medium", "Medium"),
    LARGE("large", "Large");

    companion object {
        fun fromWire(value: String?): WidgetSize =
            entries.firstOrNull { it.wire.equals(value, ignoreCase = true) } ?: MEDIUM
    }
}

enum class BlockType(val wire: String, val label: String) {
    NUMBER("number", "Big Number"),
    RING("ring", "Progress Ring"),
    BAR("bar", "Progress Bar"),
    LINE_CHART("line_chart", "Trend Line"),
    LIST("list", "Item List"),
    CHECKLIST("checklist", "Checklist"),
    TIMELINE("timeline", "Timeline"),
    COUNTDOWN("countdown", "Countdown"),
    PHOTO("photo", "Photo Frame"),
    BUTTON_GRID("button_grid", "Quick Actions"),
    TOGGLE("toggle", "Status Toggle"),
    STATUS_CARD("status_card", "Status Card"),
    CLOCK("clock", "Clock");

    companion object {
        val allowedWires: Set<String> = entries.map { it.wire }.toSet()
        fun fromWire(value: String?): BlockType? =
            entries.firstOrNull { it.wire.equals(value, ignoreCase = true) }
    }
}

enum class TapAction(val wire: String, val label: String) {
    OPEN_APP("open_app", "Open app"),
    OPEN_CREATE("open_create", "Open Studio"),
    INCREMENT_LOG("increment_log", "Log +1"),
    REFRESH("refresh", "Refresh data"),
    OPEN_DISPLAY_SETTINGS("open_display_settings", "Display settings"),
    OPEN_BATTERY_SETTINGS("open_battery_settings", "Battery settings"),
    OPEN_USAGE_SETTINGS("open_usage_settings", "Usage access settings"),
    OPEN_CALENDAR("open_calendar", "Open Calendar"),
    OPEN_HEALTH_CONNECT("open_health_connect", "Open Health Connect");

    companion object {
        val allowedWires: Set<String> = entries.map { it.wire }.toSet()
        fun fromWire(value: String?): TapAction =
            entries.firstOrNull { it.wire.equals(value, ignoreCase = true) } ?: OPEN_APP
    }
}

data class WidgetBlock(
    val id: String,
    val type: BlockType,
    val label: String,
    val bind: String,
    val unit: String = "",
    val goal: Double? = null,
    val maxItems: Int = 3,
    val accentHex: String? = null,
    val maskWhenPrivate: Boolean = false,
)

data class WidgetAppearance(
    val opacity: Float = 0.88f,
    val cornerRadiusDp: Int = 24,
    val tintHex: String = "#174A52",
    val useDynamicColor: Boolean = true,
    val privacyMasked: Boolean = false,
    val frostImageUri: String? = null,
    val shape: String = "rounded",
)

data class WidgetSpec(
    val version: Int = CURRENT_SPEC_VERSION,
    val size: WidgetSize = WidgetSize.MEDIUM,
    val title: String,
    val subtitle: String = "",
    val category: String = "General",
    val blocks: List<WidgetBlock>,
    val tapAction: TapAction = TapAction.OPEN_APP,
    val refreshMinutes: Int = 30,
    val appearance: WidgetAppearance = WidgetAppearance(),
    val explanation: String = "",
    val shapeReason: String = "",
) {
    companion object {
        const val CURRENT_SPEC_VERSION = 1
        val KNOWN_TOP_KEYS = setOf(
            "version", "size", "title", "subtitle", "category",
            "blocks", "tap", "refreshMinutes", "appearance", "explanation", "shapeReason",
        )
        val KNOWN_BLOCK_KEYS = setOf(
            "id", "type", "label", "bind", "unit", "goal", "max", "accentHex", "maskWhenPrivate",
        )
        val KNOWN_APPEARANCE_KEYS = setOf(
            "opacity", "cornerRadiusDp", "tintHex", "useDynamicColor", "privacyMasked", "frostImageUri", "shape",
        )
    }

    fun toJson(stripPersonalData: Boolean = false): String {
        val root = JSONObject()
        root.put("version", version)
        root.put("size", size.wire)
        root.put("title", title)
        if (subtitle.isNotBlank()) root.put("subtitle", subtitle)
        root.put("category", category)
        root.put("tap", tapAction.wire)
        root.put("refreshMinutes", refreshMinutes.coerceIn(15, 720))
        if (explanation.isNotBlank()) root.put("explanation", explanation)
        if (shapeReason.isNotBlank()) root.put("shapeReason", shapeReason)

        val blocksArr = JSONArray()
        blocks.forEach { b ->
            val obj = JSONObject()
            obj.put("id", b.id)
            obj.put("type", b.type.wire)
            obj.put("label", b.label)
            obj.put("bind", b.bind)
            if (b.unit.isNotBlank()) obj.put("unit", b.unit)
            if (b.goal != null) obj.put("goal", b.goal)
            obj.put("max", b.maxItems.coerceIn(1, 8))
            if (!b.accentHex.isNullOrBlank()) obj.put("accentHex", b.accentHex)
            obj.put("maskWhenPrivate", b.maskWhenPrivate)
            blocksArr.put(obj)
        }
        root.put("blocks", blocksArr)

        val app = JSONObject()
        app.put("opacity", appearance.opacity.coerceIn(0.35f, 1.0f).toDouble())
        app.put("cornerRadiusDp", appearance.cornerRadiusDp.coerceIn(8, 36))
        app.put("tintHex", appearance.tintHex)
        app.put("useDynamicColor", appearance.useDynamicColor)
        app.put("privacyMasked", if (stripPersonalData) false else appearance.privacyMasked)
        if (!stripPersonalData && !appearance.frostImageUri.isNullOrBlank()) {
            app.put("frostImageUri", appearance.frostImageUri)
        }
        app.put("shape", appearance.shape)
        root.put("appearance", app)
        return root.toString(2)
    }
}

sealed interface SpecValidationResult {
    data class Valid(val spec: WidgetSpec) : SpecValidationResult
    data class Invalid(val errors: List<String>) : SpecValidationResult
}

object WidgetSpecValidator {
    private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

    fun parseAndValidate(
        rawJson: String,
        allowedBindings: Set<String>,
        rejectUnknownFields: Boolean = true,
    ): SpecValidationResult {
        val errors = mutableListOf<String>()
        val root = try {
            JSONObject(rawJson)
        } catch (e: Exception) {
            return SpecValidationResult.Invalid(listOf("Malformed JSON: ${e.message}"))
        }

        if (rejectUnknownFields) {
            root.keys().forEach { key ->
                if (key !in WidgetSpec.KNOWN_TOP_KEYS) {
                    errors.add("Unknown top-level field '$key'")
                }
            }
        }

        val version = root.optInt("version", 1)
        if (version != WidgetSpec.CURRENT_SPEC_VERSION) {
            errors.add("Unsupported WidgetSpec version $version (expected ${WidgetSpec.CURRENT_SPEC_VERSION})")
        }

        val title = root.optString("title", "").trim()
        if (title.isBlank()) {
            errors.add("Missing widget 'title'")
        } else if (title.length > 60) {
            errors.add("Widget title exceeds 60 characters")
        }

        val sizeWire = root.optString("size", "medium")
        val size = WidgetSize.fromWire(sizeWire)
        val subtitle = root.optString("subtitle", "").trim().take(80)
        val category = root.optString("category", "Custom").trim().take(30)
        val explanation = root.optString("explanation", "").trim().take(180)
        val shapeReason = root.optString("shapeReason", "").trim().take(90)
        val refreshMinutes = root.optInt("refreshMinutes", 30).coerceIn(15, 720)

        val tapWire = root.optString("tap", "open_app")
        if (tapWire !in TapAction.allowedWires) {
            errors.add("Disallowed tap action '$tapWire'")
        }
        val tapAction = TapAction.fromWire(tapWire)

        val blocksArray = root.optJSONArray("blocks")
        val blocks = mutableListOf<WidgetBlock>()
        if (blocksArray == null || blocksArray.length() == 0) {
            errors.add("Widget must contain at least one block")
        } else {
            val count = blocksArray.length().coerceAtMost(8)
            for (i in 0 until count) {
                val obj = blocksArray.optJSONObject(i)
                if (obj == null) {
                    errors.add("Block at index $i is not an object")
                    continue
                }
                if (rejectUnknownFields) {
                    obj.keys().forEach { k ->
                        if (k !in WidgetSpec.KNOWN_BLOCK_KEYS) {
                            errors.add("Unknown field '$k' in block $i")
                        }
                    }
                }
                val typeWire = obj.optString("type", "")
                val type = BlockType.fromWire(typeWire)
                if (type == null) {
                    errors.add("Unsupported block type '$typeWire' in block $i")
                    continue
                }
                val bind = obj.optString("bind", "").trim()
                if (bind.isBlank() || bind !in allowedBindings) {
                    errors.add("Unregistered data binding '$bind' in block $i")
                }
                val accent = obj.optString("accentHex", "").takeIf { it.isNotBlank() }
                if (accent != null && !HEX_COLOR_REGEX.matches(accent)) {
                    errors.add("Invalid hex color '$accent' in block $i")
                }
                val rawGoal = if (obj.has("goal") && !obj.isNull("goal")) obj.optDouble("goal") else null
                blocks.add(
                    WidgetBlock(
                        id = obj.optString("id", "b_$i").ifBlank { "b_$i" },
                        type = type,
                        label = obj.optString("label", type.label).trim().take(36),
                        bind = bind,
                        unit = obj.optString("unit", "").trim().take(12),
                        goal = rawGoal?.takeIf { !it.isNaN() && it > 0.0 },
                        maxItems = obj.optInt("max", 3).coerceIn(1, 8),
                        accentHex = accent,
                        maskWhenPrivate = obj.optBoolean("maskWhenPrivate", false),
                    )
                )
            }
        }

        val appObj = root.optJSONObject("appearance")
        val appearance = if (appObj != null) {
            if (rejectUnknownFields) {
                appObj.keys().forEach { k ->
                    if (k !in WidgetSpec.KNOWN_APPEARANCE_KEYS) {
                        errors.add("Unknown appearance field '$k'")
                    }
                }
            }
            val tint = appObj.optString("tintHex", "#174A52").let {
                if (HEX_COLOR_REGEX.matches(it)) it else "#174A52"
            }
            val frostUri = appObj.optString("frostImageUri", "").takeIf {
                it.startsWith("content://")
            }
            val shape = appObj.optString("shape", "rounded").takeIf {
                it in com.example.ui.shapes.WidgetShapeStyle.allowedIds
            } ?: "rounded"
            WidgetAppearance(
                opacity = appObj.optDouble("opacity", 0.88).toFloat().coerceIn(0.35f, 1.0f),
                cornerRadiusDp = appObj.optInt("cornerRadiusDp", 24).coerceIn(8, 36),
                tintHex = tint,
                useDynamicColor = appObj.optBoolean("useDynamicColor", true),
                privacyMasked = appObj.optBoolean("privacyMasked", false),
                frostImageUri = frostUri,
                shape = shape,
            )
        } else {
            WidgetAppearance()
        }

        return if (errors.isEmpty()) {
            SpecValidationResult.Valid(
                WidgetSpec(
                    version = version,
                    size = size,
                    title = title,
                    subtitle = subtitle,
                    category = category,
                    blocks = blocks,
                    tapAction = tapAction,
                    refreshMinutes = refreshMinutes,
                    appearance = appearance,
                    explanation = explanation,
                    shapeReason = shapeReason,
                )
            )
        } else {
            SpecValidationResult.Invalid(errors)
        }
    }
}
