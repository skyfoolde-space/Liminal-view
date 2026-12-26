package com.foundfootage.render_core

enum class Cost { LOW, MEDIUM, HIGH }
data class ParamSpec(val min: Double, val max: Double, val default: Double = 0.0) {
    init { require(default in min..max) }
}

data class ModuleSpec(
    val ref: Ref,
    val stage: Stage,
    val compatible: Set<Domain>,
    val params: Map<String, ParamSpec>,
    val cost: Cost,
    val historyFrames: Int,
)

data class Node(val ref: Ref, val params: Map<String, Double>, val enabled: Boolean = true)
data class CameraProfile(
    val ref: Ref,
    val domain: Domain,
    val fpsNumerator: Int,
    val fpsDenominator: Int,
    val aspect: Aspect,
    val nodes: List<Node>,
    val dossierId: String,
    val calibrated: Boolean,
) {
    init { require(fpsNumerator > 0 && fpsDenominator > 0) }
}

data class Atmosphere(val ref: Ref, val nodes: List<Node>)
data class MediaCondition(val ref: Ref, val perDomain: Map<Domain, List<Node>>)
data class SceneRecipe(
    val ref: Ref,
    val camera: Ref,
    val atmosphere: Ref,
    val condition: Ref,
    val atmosphereStrength: Double,
    val conditionStrength: Double,
    val overrides: List<Node>,
)

enum class OverlayKind { NONE, CAPTURE_DATE, CUSTOM_DATE, ELAPSED, REC }
data class Overlay(
    val kind: OverlayKind = OverlayKind.NONE,
    val customDate: String? = null,
    val beforeMedium: Boolean = true,
) {
    init {
        if (kind == OverlayKind.CUSTOM_DATE) {
            require(customDate != null && customDate.length == 10 &&
                runCatching { java.time.LocalDate.parse(customDate) }.isSuccess)
        } else require(customDate == null)
    }
}

enum class AudioMode { ORIGINAL, MUTE, CUSTOM }
data class AudioRecipe(
    val mode: AudioMode = AudioMode.ORIGINAL,
    val mono: Boolean = false,
    val lowHz: Double? = null,
    val highHz: Double? = null,
    val hiss: Double = 0.0,
    val drive: Double = 0.0,
    val dropout: Double = 0.0,
) {
    init {
        require(lowHz == null || lowHz in 10.0..2_000.0)
        require(highHz == null || highHz in 2_000.0..22_000.0)
        require(hiss in 0.0..1.0 && drive in 0.0..1.0 && dropout in 0.0..1.0)
    }
}

data class Selection(
    val camera: Ref,
    val atmosphere: Ref,
    val condition: Ref,
    val atmosphereStrength: Double,
    val conditionStrength: Double,
    val scene: Ref?,
    val overrides: List<Node>,
    val aspect: Aspect,
    val seed: Long,
    val overlay: Overlay = Overlay(),
    val audio: AudioRecipe = AudioRecipe(),
) {
    init { require(atmosphereStrength in 0.0..1.0 && conditionStrength in 0.0..1.0) }
}

data class ResolvedRecipe(
    val schemaVersion: Int,
    val profile: CameraProfile,
    val nodes: List<Node>,
    val seed: Long,
    val aspect: Aspect,
    val overlay: Overlay,
    val audio: AudioRecipe,
    val colorContract: ColorContract,
)
