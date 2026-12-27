package com.atuy.chromemobilecompat;

import java.lang.reflect.Method;

/** Host JDK checks for empty-space touch long-press filtering. */
public final class TouchContextMenuFilterChecks {
    private static final class FakeGurl {
        private static final FakeGurl EMPTY = new FakeGurl("");
        private final String spec;

        FakeGurl(String spec) {
            this.spec = spec;
        }

        public static FakeGurl emptyGURL() {
            return EMPTY;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof FakeGurl && spec.equals(((FakeGurl) other).spec);
        }

        @Override
        public int hashCode() {
            return spec.hashCode();
        }
    }

    private static final class BadGurl {
        public FakeGurl emptyGURL() {
            return FakeGurl.emptyGURL();
        }
    }

    private static final class ThrowingGurl {
        public static ThrowingGurl emptyGURL() {
            throw new IllegalStateException("boom");
        }
    }

    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError(label);
    }

    private static Object[] args(
            int mediaType,
            Object linkUrl,
            int sourceType,
            boolean openedFromHighlight,
            boolean openedFromInterestFor) {
        Object[] values = new Object[20];
        values[2] = mediaType;
        values[4] = new FakeGurl("https://example.com/page");
        values[5] = linkUrl;
        values[7] = linkUrl;
        values[8] = FakeGurl.emptyGURL();
        values[15] = sourceType;
        values[16] = openedFromHighlight;
        values[17] = openedFromInterestFor;
        values[19] = false;
        return values;
    }

    public static void main(String[] ignored) throws Exception {
        Method emptyGurl = TouchContextMenuFilter.resolveEmptyGurlMethod(FakeGurl.class);

        // Empty space finger long-press / long-tap must be suppressed.
        check(TouchContextMenuFilter.shouldSuppress(
                args(0, FakeGurl.emptyGURL(), 5, false, false), emptyGurl),
                "empty space LONG_PRESS suppressed");
        check(TouchContextMenuFilter.shouldSuppress(
                args(0, new FakeGurl(""), 6, false, false), emptyGurl),
                "empty space LONG_TAP with distinct empty GURL instance suppressed");

        // Links (http, mailto, hash, etc.) must NOT be suppressed.
        check(!TouchContextMenuFilter.shouldSuppress(
                args(0, new FakeGurl("https://example.com/link"), 5, false, false), emptyGurl),
                "link LONG_PRESS preserved");
        check(!TouchContextMenuFilter.shouldSuppress(
                args(0, new FakeGurl("mailto:user@example.com"), 6, false, false), emptyGurl),
                "mailto link LONG_TAP preserved");

        // Media targets (image, video, audio, canvas, file, plugin) must NOT be suppressed.
        for (int mediaType = 1; mediaType <= 6; mediaType++) {
            check(!TouchContextMenuFilter.shouldSuppress(
                    args(mediaType, FakeGurl.emptyGURL(), 5, false, false), emptyGurl),
                    "mediaType=" + mediaType + " preserved");
        }
        check(!TouchContextMenuFilter.shouldSuppress(
                args(1, new FakeGurl("https://example.com/img-link"), 5, false, false), emptyGurl),
                "linked image preserved");

        // Shared highlight and interestfor elements must NOT be suppressed.
        check(!TouchContextMenuFilter.shouldSuppress(
                args(0, FakeGurl.emptyGURL(), 5, true, false), emptyGurl),
                "shared highlight preserved");
        check(!TouchContextMenuFilter.shouldSuppress(
                args(0, FakeGurl.emptyGURL(), 5, false, true), emptyGurl),
                "interestfor element preserved");

        // Non-finger sources (mouse right-click, keyboard, stylus) must NOT be suppressed even on empty space.
        for (int source : new int[]{0, 1, 2, 3, 4, 7, 8, 9, 10}) {
            check(!TouchContextMenuFilter.shouldSuppress(
                    args(0, FakeGurl.emptyGURL(), source, false, false), emptyGurl),
                    "sourceType=" + source + " preserved");
        }

        // Fail-closed behavior on malformed inputs or failing GURL factory.
        check(!TouchContextMenuFilter.shouldSuppress(null, emptyGurl), "null args fail-closed");
        check(!TouchContextMenuFilter.shouldSuppress(new Object[10], emptyGurl), "short args fail-closed");
        check(!TouchContextMenuFilter.shouldSuppress(
                args(0, null, 5, false, false), emptyGurl), "null linkUrl fail-closed");
        check(!TouchContextMenuFilter.shouldSuppress(
                args(0, FakeGurl.emptyGURL(), 5, false, false), null), "null factory fail-closed");

        Method throwingFactory = TouchContextMenuFilter.resolveEmptyGurlMethod(ThrowingGurl.class);
        check(!TouchContextMenuFilter.shouldSuppress(
                args(0, FakeGurl.emptyGURL(), 5, false, false), throwingFactory),
                "throwing emptyGURL fail-closed");

        boolean rejectedBadGurl = false;
        try {
            TouchContextMenuFilter.resolveEmptyGurlMethod(BadGurl.class);
        } catch (NoSuchMethodException expected) {
            rejectedBadGurl = true;
        }
        check(rejectedBadGurl, "non-static emptyGURL rejected");

        System.out.println("TouchContextMenuFilter: empty-space, link, media, highlight, source, and fail-closed checks passed");
    }
}
