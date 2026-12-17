package com.anpaiss.axsratio

import kotlin.math.roundToInt

/** Colori risolti per una tile: sfondo, testo e bordo opzionale. */
data class TileColors(
    val bg: Int,
    val text: Int,
    val border: Int = 0,
    val borderWidthDp: Int = 0,
)

/**
 * Preset di stile delle tile, selezionabile dalle impostazioni.
 * Ogni abbinamento testo/sfondo garantisce contrasto WCAG >= 4.5:1
 * (i rapporti sono documentati nel commento di ciascun colore).
 */
enum class TileStyle(val label: String) {
    /**
     * The panels' look, the same in every extension of ours (Andrea 17/12/2026, "stili COERENTI"): white by day,
     * black at night as the Karoo, the number in the text's colour; a heart-rate zone as a thick edge, zones 4 and 5
     * in the number too. The inks of karoopanels' PanelInk.
     */
    PANEL("Panels"),
    VIVID("Vivid"),
    OUTLINE("Outline"),
    PASTEL("Pastel"),
    INK("Ink"),
    ;

    /**
     * Colori per [metric] dato il valore corrente e (per HR) la zona.
     * value/hrZone null = tile senza dati, usa i colori di default dello stile.
     */
    fun colorsFor(metric: Metric, value: Double?, hrZone: Int?, night: Boolean = false): TileColors {
        // The GPS tile is filled with green, orange or red in every style: the colour is what it says
        if (metric == Metric.GPS) return levelColors(gpsLevel(value))
        val zone     = if (metric == Metric.HR) hrZone else null
        val gearHigh = metric == Metric.GEAR && (value?.roundToInt() ?: 0) >= 10

        return when (this) {
            PANEL -> {
                val bg = if (night) BLACK else WHITE
                val text = if (night) WHITE else BLACK
                when {
                    gearHigh -> TileColors(bg, text, text, borderWidthDp = 3)   // the big cogs: a thick edge in the text's colour
                    // an edge that parts the white tile from a light map (Antigravity, Stili 06)
                    zone == null -> TileColors(bg, text, if (night) 0xFF616161.toInt() else 0xFF757575.toInt(), borderWidthDp = 2)
                    else -> TileColors(bg, panelWord(zone, night) ?: text, panelLine(zone, night), borderWidthDp = 3)
                }
            }

            VIVID -> when {
                gearHigh     -> TileColors(BLACK, WHITE)
                zone == 1    -> TileColors(0xFF9E9E9E.toInt(), BLACK)  // 7.8:1
                zone == 2    -> TileColors(0xFF1976D2.toInt(), WHITE)  // 4.6:1
                zone == 3    -> TileColors(0xFF4CAF50.toInt(), BLACK)  // 7.6:1
                zone == 4    -> TileColors(0xFFFF9800.toInt(), BLACK)  // 9.7:1
                zone == 5    -> TileColors(0xFFD32F2F.toInt(), WHITE)  // 5.0:1
                else         -> TileColors(ACCENT, BLACK)              // 6.7:1
            }

            // Testo sempre bianco su nero (19:1); la zona parla attraverso il bordo.
            OUTLINE -> {
                val border = when {
                    gearHigh  -> WHITE
                    zone != null -> zoneAccent(zone)
                    else      -> ACCENT
                }
                TileColors(0xFF101010.toInt(), WHITE, border, borderWidthDp = 3)
            }

            PASTEL -> when {
                gearHigh     -> TileColors(BLACK, WHITE)
                zone == 1    -> TileColors(0xFFE0E0E0.toInt(), BLACK)  // 13.9:1
                zone == 2    -> TileColors(0xFF90CAF9.toInt(), BLACK)  // 12.0:1
                zone == 3    -> TileColors(0xFFA5D6A7.toInt(), BLACK)  // 12.8:1
                zone == 4    -> TileColors(0xFFFFCC80.toInt(), BLACK)  // 14.2:1
                zone == 5    -> TileColors(0xFFEF9A9A.toInt(), BLACK)  //  9.8:1
                else         -> TileColors(0xFFFFAB91.toInt(), BLACK)  // 11.5:1
            }

            // Valore nel colore della zona su fondo nero (min 5.7:1 in Z5);
            // bordo sottile per staccare la tile dalle mappe scure.
            INK -> {
                val text = when {
                    gearHigh  -> WHITE
                    zone != null -> zoneAccent(zone)
                    else      -> ACCENT
                }
                TileColors(0xFF0A0A0A.toInt(), text, 0xFF3A3E45.toInt(), borderWidthDp = 1)
            }
        }
    }

    /** Green, orange, red for 0, 1, 2, grey when not known: Pastel takes the light shades, the other styles the full ones. */
    private fun levelColors(level: Int?): TileColors = when (level) {
        0 -> if (this == PASTEL) TileColors(0xFFA5D6A7.toInt(), BLACK) else TileColors(0xFF2E7D32.toInt(), WHITE)  // 12.8:1, 5.1:1
        1 -> if (this == PASTEL) TileColors(0xFFFFCC80.toInt(), BLACK) else TileColors(0xFFEF6C00.toInt(), BLACK)  // 14.2:1, 6.8:1
        2 -> if (this == PASTEL) TileColors(0xFFEF9A9A.toInt(), BLACK) else TileColors(0xFFC62828.toInt(), WHITE)  //  9.8:1, 5.6:1
        else -> TileColors(0xFF616161.toInt(), WHITE)                                                                //  6.2:1
    }

    companion object {
        /** GPS accuracy (m) as 0 good (up to 5 m), 1 fair (up to 15 m), 2 poor; null when not known. */
        fun gpsLevel(metres: Double?): Int? = when {
            metres == null || metres < 0 -> null
            metres <= 5.0  -> 0
            metres <= 15.0 -> 1
            else           -> 2
        }

        const val ACCENT = 0xFFFF5823.toInt()
        private const val BLACK = 0xFF000000.toInt()
        private const val WHITE = 0xFFFFFFFF.toInt()

        /** PanelInk.line: the zone's colour, readable on white by day and on black at night. */
        private fun panelLine(zone: Int, night: Boolean): Int = when (zone) {
            1    -> if (night) 0xFF9E9E9E.toInt() else 0xFF757575.toInt()
            2    -> if (night) 0xFF2196F3.toInt() else 0xFF1565C0.toInt()
            3    -> if (night) 0xFF43A047.toInt() else 0xFF2E7D32.toInt()
            4    -> if (night) 0xFFFF9800.toInt() else 0xFFB34700.toInt()
            else -> if (night) 0xFFF26B67.toInt() else 0xFFC62828.toInt()
        }

        /** PanelInk.word: only zones 4 and 5 colour the number. */
        private fun panelWord(zone: Int, night: Boolean): Int? = if (zone >= 4) panelLine(zone, night) else null

        /** Colori pieni delle zone HR (usati come bordo/testo negli stili scuri). */
        private fun zoneAccent(zone: Int): Int = when (zone) {
            1    -> 0xFF9E9E9E.toInt()
            2    -> 0xFF2196F3.toInt()
            3    -> 0xFF4CAF50.toInt()
            4    -> 0xFFFF9800.toInt()
            5    -> 0xFFF44336.toInt()
            else -> ACCENT
        }
    }
}
