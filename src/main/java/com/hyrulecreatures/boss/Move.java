package com.hyrulecreatures.boss;

import com.hyrulecreatures.Species;
import java.util.Locale;

/** One signature attack. The clip of the same name in assets/bosses/&lt;species&gt;.json is exactly `total` ticks long and lands its blows on `hits`. */
public enum Move {
    // species, clip length, min/max gap to the target, weight, cooldown, phase (0 any, 1 only from the second phase on, -1 only before it), blow ticks
    STOMP(Species.BELL_WARDEN, 40, 0, 5, 5, 0, 0, 17), REAR(Species.BELL_WARDEN, 58, 0, 13, 4, 160, 0, 30), TOLL(Species.BELL_WARDEN, 84, 0, 18, 4, 260, 0, 26, 44, 62),
    DROP(Species.BELL_WARDEN, 62, 5, 17, 4, 140, 0, 32), LAMPS(Species.BELL_WARDEN, 52, 6, 26, 4, 100, 0, 16, 21, 26, 31),
    SNAP(Species.KILN_CRAB, 32, 0, 5, 6, 0, 0, 12), HAMMER(Species.KILN_CRAB, 50, 0, 5.5, 4, 80, 0, 24), FLAME(Species.KILN_CRAB, 88, 2, 10, 4, 200, 0, 26),
    MORTAR(Species.KILN_CRAB, 66, 6, 26, 5, 140, 0, 22, 30, 38, 46), SCUTTLE(Species.KILN_CRAB, 58, 5, 18, 4, 120, 0, 14),
    NEEDLES(Species.LOOM_SHADE, 54, 4, 26, 5, 60, 0, 14, 26, 38), SNARE(Species.LOOM_SHADE, 60, 3, 22, 4, 180, 0, 24), SHUTTLES(Species.LOOM_SHADE, 84, 0, 7, 3, 200, 0, 20),
    LASH(Species.LOOM_SHADE, 44, 0, 5.5, 6, 0, 0, 14, 26), IMPALE(Species.LOOM_SHADE, 58, 0, 12, 5, 100, 1, 18, 26, 34, 42),
    DIVE(Species.LANTERN_RAY, 64, 4, 26, 5, 80, 0, 18), BLOOM(Species.LANTERN_RAY, 56, 3, 22, 4, 140, 0, 24), GLARE(Species.LANTERN_RAY, 58, 0, 14, 3, 320, 0, 30),
    TAILWHIP(Species.LANTERN_RAY, 40, 0, 6, 6, 40, 0, 18), VOLLEY(Species.LANTERN_RAY, 42, 4, 26, 4, 60, 0, 14, 20, 26),
    BOLTS(Species.STORM_ORRERY, 50, 4, 28, 5, 60, 0, 14, 20, 26, 32), SAW(Species.STORM_ORRERY, 72, 0, 16, 5, 120, 0, 18), BEAMS(Species.STORM_ORRERY, 124, 0, 14, 4, 300, 0, 28),
    STRIKE(Species.STORM_ORRERY, 66, 4, 28, 4, 140, 0, 31), NOVA(Species.STORM_ORRERY, 84, 0, 10, 4, 260, 1, 44),
    FAN(Species.PAPER_REGENT, 50, 0, 5, 7, 0, -1, 12, 22, 36), BLADES(Species.PAPER_REGENT, 46, 4, 26, 5, 60, -1, 18, 30), BLINK(Species.PAPER_REGENT, 42, 3, 24, 4, 100, -1, 22),
    CDIVE(Species.PAPER_REGENT, 62, 4, 26, 5, 60, 1, 18), STORM(Species.PAPER_REGENT, 74, 0, 24, 4, 200, 1, 18), GUST(Species.PAPER_REGENT, 54, 0, 14, 4, 100, 1, 17, 28, 39);

    public final Species species; public final int total, weight, cooldown, phase; public final double min, max; public final int[] hits;
    Move(Species s, int total, double min, double max, int weight, int cooldown, int phase, int... hits) { species = s; this.total = total; this.min = min; this.max = max; this.weight = weight; this.cooldown = cooldown; this.phase = phase; this.hits = hits; }
    public String clip() { return this == BOLTS ? "volley" : name().toLowerCase(Locale.ROOT); }
    public boolean hitsAt(int t) { for (int h : hits) if (h == t) return true; return false; }
}
