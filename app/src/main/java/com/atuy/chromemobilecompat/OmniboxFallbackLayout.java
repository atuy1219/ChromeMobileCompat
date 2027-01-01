package com.atuy.chromemobilecompat;

/**
 * Pure vertical positioning math for the Omnibox fallback header and Chrome's dropdown.
 *
 * Chrome's OmniboxSuggestionsContainer overwrites dropdown.paddingTop whenever the IME
 * opens/closes, and OmniboxSuggestionsDropdown sets clipToPadding=false. Keeping the
 * dropdown positioned via LayoutParams.topMargin instead of mutating paddingTop avoids
 * both padding resets and scrolled items drawing behind the fallback cards.
 */
final class OmniboxFallbackLayout {
    record Placement(int cardTopMargin, int dropdownTopMargin) {}

    private OmniboxFallbackLayout() {}

    static Placement compute(
            int baselineDropdownTopMargin,
            int chromeDropdownTopPadding,
            int cardHeight,
            int afterCardSpacing) {
        int safePadding = Math.max(0, chromeDropdownTopPadding);
        int safeCardHeight = Math.max(0, cardHeight);
        int safeSpacing = Math.max(0, afterCardSpacing);
        int cardTopMargin = baselineDropdownTopMargin + safePadding;
        if (safeCardHeight == 0) {
            return new Placement(cardTopMargin, baselineDropdownTopMargin);
        }
        // Item 0 inside the dropdown starts at dropdownTopMargin + safePadding.
        // We want item 0 at cardTopMargin + safeCardHeight + safeSpacing, while also
        // guaranteeing dropdownTopMargin >= cardTopMargin + safeCardHeight so the
        // dropdown bounds never intersect the fallback card even when scrolled.
        int dropdownTopMargin = baselineDropdownTopMargin
                + safeCardHeight + Math.max(safePadding, safeSpacing);
        return new Placement(cardTopMargin, dropdownTopMargin);
    }
}
