package com.labibrafat.sidekick.core

enum class MenuConnectorStyle(val title: String) {
    NONE("None"),
    SOLID_LINE("Solid Line"),
    DASHED_LINE("Dashed Line"),
    DOTTED_LINE("Dotted Line"),
    GLOW_BEAM("Glow Beam"),
    CIRCUIT_BOARD("Circuit Board"),
    SPRING_COIL("Spring Coil"),
    NEON_WIRE("Neon Wire"),
    DOUBLE_PIPELINE("Double Pipeline"),
    RADIAL_ARC_RING("Radial Arc Ring"),
    BRANCHING_NEURON("Branching Neuron"),
    MINIMAL_CROSS("Minimal Cross"),
    GRADIENT_TAPER("Gradient Taper"),
    CHAIN_LINKS("Chain Links"),
    PULSE_WAVE("Pulse Wave");

    val displayName: String get() = title

    companion object {
        fun fromName(name: String?): MenuConnectorStyle {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SOLID_LINE
        }
    }
}
