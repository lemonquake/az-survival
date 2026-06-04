package com.example.ui

import androidx.compose.ui.geometry.Offset

object StructureCollisionData {
    // Map of structure names to their normalized collision polygon vertices
    val polygons: Map<String, List<Offset>> = mapOf(
        "structure_portal" to listOf(Offset(0.81f, 0.0f), Offset(0.814f, 0.47f), Offset(0.465f, 0.805f), Offset(0.0f, 0.89f), Offset(-0.5f, 0.866f), Offset(-0.814f, 0.47f), Offset(-0.88f, 0.0f), Offset(-0.745f, -0.43f), Offset(-0.445f, -0.771f), Offset(-0.0f, -0.99f), Offset(0.5f, -0.866f), Offset(0.831f, -0.48f)),
        "structure_guild_hall" to listOf(Offset(0.92f, 0.0f), Offset(0.866f, 0.5f), Offset(0.47f, 0.814f), Offset(0.0f, 0.99f), Offset(-0.5f, 0.866f), Offset(-0.866f, 0.5f), Offset(-0.9f, 0.0f), Offset(-0.563f, -0.325f), Offset(-0.28f, -0.485f), Offset(-0.0f, -0.75f), Offset(0.47f, -0.814f), Offset(0.805f, -0.465f)),
        "structure_blacksmith" to listOf(Offset(0.74f, 0.0f), Offset(0.866f, 0.5f), Offset(0.445f, 0.771f), Offset(0.0f, 0.99f), Offset(-0.445f, 0.771f), Offset(-0.866f, 0.5f), Offset(-0.71f, 0.0f), Offset(-0.364f, -0.21f), Offset(-0.255f, -0.442f), Offset(-0.0f, -0.57f), Offset(0.5f, -0.866f), Offset(0.554f, -0.32f)),
        "structure_altar" to listOf(Offset(0.98f, 0.0f), Offset(0.831f, 0.48f), Offset(0.5f, 0.866f), Offset(0.0f, 0.97f), Offset(-0.495f, 0.857f), Offset(-0.866f, 0.5f), Offset(-0.85f, 0.0f), Offset(-0.753f, -0.435f), Offset(-0.35f, -0.606f), Offset(-0.0f, -0.95f), Offset(0.46f, -0.797f), Offset(0.857f, -0.495f)),
        "structure_apothecary" to listOf(Offset(0.81f, 0.0f), Offset(0.866f, 0.5f), Offset(0.435f, 0.753f), Offset(0.0f, 0.99f), Offset(-0.455f, 0.788f), Offset(-0.866f, 0.5f), Offset(-0.78f, 0.0f), Offset(-0.632f, -0.365f), Offset(-0.37f, -0.641f), Offset(-0.0f, -0.91f), Offset(0.48f, -0.831f), Offset(0.736f, -0.425f)),
        "structure_cottage" to listOf(Offset(0.75f, 0.0f), Offset(0.866f, 0.5f), Offset(0.435f, 0.753f), Offset(0.0f, 0.99f), Offset(-0.435f, 0.753f), Offset(-0.866f, 0.5f), Offset(-0.67f, 0.0f), Offset(-0.675f, -0.39f), Offset(-0.375f, -0.65f), Offset(-0.0f, -0.96f), Offset(0.5f, -0.866f), Offset(0.745f, -0.43f)),
        "structure_well" to listOf(Offset(0.46f, 0.0f), Offset(0.866f, 0.5f), Offset(0.5f, 0.866f), Offset(0.0f, 0.99f), Offset(-0.5f, 0.866f), Offset(-0.866f, 0.5f), Offset(-0.49f, 0.0f), Offset(-0.701f, -0.405f), Offset(-0.42f, -0.727f), Offset(-0.0f, -1.0f), Offset(0.465f, -0.805f), Offset(0.736f, -0.425f)),
        "structure_training" to listOf(Offset(0.99f, 0.0f), Offset(0.866f, 0.5f), Offset(0.46f, 0.797f), Offset(0.0f, 0.99f), Offset(-0.46f, 0.797f), Offset(-0.866f, 0.5f), Offset(-0.99f, 0.0f), Offset(-0.797f, -0.46f), Offset(-0.41f, -0.71f), Offset(-0.0f, -0.98f), Offset(0.43f, -0.745f), Offset(0.84f, -0.485f)),
        "structure_caravan" to listOf(Offset(0.94f, 0.0f), Offset(0.805f, 0.465f), Offset(0.365f, 0.632f), Offset(0.0f, 0.97f), Offset(-0.46f, 0.797f), Offset(-0.779f, 0.45f), Offset(-0.78f, 0.0f), Offset(-0.779f, -0.45f), Offset(-0.37f, -0.641f), Offset(-0.0f, -0.82f), Offset(0.5f, -0.866f), Offset(0.84f, -0.485f)),
        "structure_spire" to listOf(Offset(0.58f, 0.0f), Offset(0.745f, 0.43f), Offset(0.5f, 0.866f), Offset(0.0f, 0.99f), Offset(-0.495f, 0.857f), Offset(-0.52f, 0.3f), Offset(-0.59f, 0.0f), Offset(-0.511f, -0.295f), Offset(-0.32f, -0.554f), Offset(-0.0f, -1.0f), Offset(0.32f, -0.554f), Offset(0.589f, -0.34f)),
        "structure_obelisk" to listOf(Offset(0.74f, 0.0f), Offset(0.866f, 0.5f), Offset(0.5f, 0.866f), Offset(0.0f, 0.97f), Offset(-0.5f, 0.866f), Offset(-0.866f, 0.5f), Offset(-0.82f, 0.0f), Offset(-0.494f, -0.285f), Offset(-0.37f, -0.641f), Offset(-0.0f, -1.0f), Offset(0.37f, -0.641f), Offset(0.554f, -0.32f)),
        "tree" to listOf(
            Offset(0.5f, 0f), Offset(0.354f, 0.354f), Offset(0f, 0.5f), Offset(-0.354f, 0.354f),
            Offset(-0.5f, 0f), Offset(-0.354f, -0.354f), Offset(0f, -0.5f), Offset(0.354f, -0.354f)
        ),
        "rocks" to listOf(
            Offset(0.6f, 0f), Offset(0.4f, 0.4f), Offset(0f, 0.5f), Offset(-0.4f, 0.4f),
            Offset(-0.5f, 0f), Offset(-0.4f, -0.4f), Offset(0f, -0.6f), Offset(0.4f, -0.4f)
        ),
        "pillar" to listOf(
            Offset(0.7f, 0f), Offset(0.5f, 0.5f), Offset(0f, 0.7f), Offset(-0.5f, 0.5f),
            Offset(-0.7f, 0f), Offset(-0.5f, -0.5f), Offset(0f, -0.7f), Offset(0.5f, -0.5f)
        ),
        "wall" to listOf(
            Offset(0.8f, -0.4f), Offset(0.8f, 0.4f), Offset(-0.8f, 0.4f), Offset(-0.8f, -0.4f)
        ),
        "wall_alt" to listOf(
            Offset(0.8f, -0.4f), Offset(0.8f, 0.4f), Offset(-0.8f, 0.4f), Offset(-0.8f, -0.4f)
        )
    )
}
