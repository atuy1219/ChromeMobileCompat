package com.atuy.chromemobilecompat;

/** Host JDK checks for non-overlapping Omnibox fallback header and dropdown positioning. */
public final class OmniboxFallbackLayoutChecks {
    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }

    public static void main(String[] ignored) {
        // Zero-padding top-toolbar case: dropdown starts strictly below card + spacing.
        var topZero = OmniboxFallbackLayout.compute(0, 0, 480, 36);
        check(topZero.cardTopMargin() == 0, "zero padding card top");
        check(topZero.dropdownTopMargin() == 516, "zero padding dropdown top");
        check(topZero.dropdownTopMargin() >= topZero.cardTopMargin() + 480, "zero padding non-overlap");

        // Standard top-toolbar case (8dp=24px chrome top padding, 12dp=36px spacing):
        // card is [24, 504], dropdown starts at 516 (>= 504), first item at 516+24=540 (504+36).
        var topSmall = OmniboxFallbackLayout.compute(0, 24, 480, 36);
        check(topSmall.cardTopMargin() == 24, "small padding card top");
        check(topSmall.dropdownTopMargin() == 516, "small padding dropdown top");
        check(topSmall.dropdownTopMargin() >= topSmall.cardTopMargin() + 480, "small padding non-overlap");
        check(topSmall.dropdownTopMargin() + 24 == topSmall.cardTopMargin() + 480 + 36,
                "small padding preserves exact 12dp gap before first suggestion");

        // Bottom-toolbar edge-to-edge case (large status-bar paddingTop = 120px > spacing 36px):
        // card is [120, 600], dropdown starts at 600 (never overlaps card even when scrolled).
        var bottomEdge = OmniboxFallbackLayout.compute(0, 120, 480, 36);
        check(bottomEdge.cardTopMargin() == 120, "bottom edge card top");
        check(bottomEdge.dropdownTopMargin() == 600, "bottom edge dropdown top");
        check(bottomEdge.dropdownTopMargin() >= bottomEdge.cardTopMargin() + 480, "bottom edge non-overlap");

        // Non-zero baseline margin is preserved.
        var baseline = OmniboxFallbackLayout.compute(10, 24, 200, 36);
        check(baseline.cardTopMargin() == 34, "baseline card top");
        check(baseline.dropdownTopMargin() == 246, "baseline dropdown top");
        check(baseline.dropdownTopMargin() >= baseline.cardTopMargin() + 200, "baseline non-overlap");

        // Empty card (e.g., pending Most Visited placeholder or after native Most Visited appears):
        // dropdown stays at baseline margin with no wasted gap.
        var empty = OmniboxFallbackLayout.compute(10, 24, 0, 36);
        check(empty.cardTopMargin() == 34, "empty card top");
        check(empty.dropdownTopMargin() == 10, "empty card restores baseline dropdown margin");

        // Negative defensive inputs clamp safely.
        var clamped = OmniboxFallbackLayout.compute(0, -10, -5, -8);
        check(clamped.cardTopMargin() == 0 && clamped.dropdownTopMargin() == 0, "negative inputs clamped");

        System.out.println("OmniboxFallbackLayout: top-toolbar, bottom-toolbar, baseline, and empty-card checks passed");
    }
}
