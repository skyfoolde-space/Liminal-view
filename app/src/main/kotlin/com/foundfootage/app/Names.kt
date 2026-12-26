package com.foundfootage.app

import com.foundfootage.render_core.Aspect
import com.foundfootage.render_core.Ref
import com.foundfootage.render_core.Selection
import java.util.Locale

internal data class Entry(val label: String, val detail: String)
internal val entries = mapOf(
    "vhs_home" to Entry("Home VHS", "Warm response, low color bandwidth, soft edges · 29.97 fps"),
    "vhsc_family" to Entry("Compact VHS-C", "Consumer lens, slow exposure tracking, wider color drift · 29.97 fps"),
    "hi8_field" to Entry("Hi8 Field Camera", "Crisp luma, shadow noise, bright light scatter · 29.97 fps"),
    "minidv_handheld" to Entry("MiniDV", "Hard electronic edges, field motion, narrow color sampling · 29.97 fps"),
    "pocket_digital" to Entry("Pocket Digital", "Small sensor, clipped highlights, coarse pixels · 15 fps"),
    "super8_color" to Entry("Super 8 Color", "Coarse grain, warm halation, loose gate · 18 fps"),
    "film16_documentary" to Entry("16mm Field Archive", "Fine grain, smooth highlights, steady gate · 24 fps"),
    "cctv_analog" to Entry("Analog Surveillance", "Nearly monochrome, narrow range · 15 fps · Mount for stability"),
    "neutral" to Entry("Clean Archive", "Keep the equipment response"),
    "liminal" to Entry("Liminal", "Muted color and cool, quiet shadows"),
    "nostalgia" to Entry("Nostalgia", "Warm light and lifted blacks"),
    "dream" to Entry("Dreamlike", "Soft contrast and luminous highlights"),
    "uncanny" to Entry("Uncanny", "Ambiguous color in deeper shadows"),
    "dread" to Entry("Dread", "Low saturation, cool density"),
    "pristine" to Entry("Pristine", "Equipment character without added damage"),
    "used" to Entry("Used", "Occasional, light wear"),
    "recovered" to Entry("Recovered", "Material wear with intermittent damage"),
    "corrupted" to Entry("Corrupted", "Stronger interruptions · May cause flicker"),
    "lot_last_car" to Entry("Last Car", "Night parking lot · Hold a wide view of the lamps"),
    "lot_b2" to Entry("Level B2", "Parking garage · Frame receding columns"),
    "lot_closing" to Entry("After Closing", "Vacant retail lot · Blue hour"),
    "lot_watch" to Entry("Lot Watch", "Exterior parking · Use a fixed viewpoint"),
    "hotel_corridor" to Entry("Room 214", "Hotel · Warm fixtures and cool recesses"),
    "hotel_pool" to Entry("Pool After Hours", "Hotel pool · Cyan water and tiled light"),
    "hotel_play" to Entry("Forgotten Playroom", "Hotel recreation room · Empty pastel interiors"),
    "hotel_memory" to Entry("Summer Memory", "Water park · Sunlit highlights on film"),
    "resort_1997" to Entry("Paradise, 1997", "Tropical resort · Faded foliage in sunlight"),
    "resort_forgotten" to Entry("Forgotten Resort", "Vacant resort · Muted turquoise and soft shadow"),
    "resort_monsoon" to Entry("Monsoon", "Resort walkway · Cool light after rain"),
    "resort_last_day" to Entry("Last Day of Vacation", "Resort beach · Dusk on a pocket camera"),
    "forest_archive" to Entry("Field Archive", "Woodland · Steady documentary film"),
    "forest_lost" to Entry("Lost Trail", "Forest · Low light and deep shadow"),
    "corridor_empty" to Entry("Service Corridor", "Interiors · Fluorescent light and long lines"),
    "mall_dead" to Entry("Early Opening", "Interiors · Vacant mall or arcade"),
)

internal val Ref.label: String get() = entries[id]?.label ?: id.replace('_', ' ').replaceFirstChar { it.uppercase() }
internal val Selection.label: String get() = (scene ?: camera).label
internal val Aspect.label: String get() = if (this == Aspect.FOUR_THREE) "4:3" else "16:9"

internal fun duration(us: Long): String {
    val s = us.coerceAtLeast(0) / 1_000_000
    return String.format(Locale.ROOT, "%02d:%02d", s / 60, s % 60)
}
