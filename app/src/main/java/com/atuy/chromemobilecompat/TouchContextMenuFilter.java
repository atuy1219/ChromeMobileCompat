package com.atuy.chromemobilecompat;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Matches Chromium ContextMenuParams touch menus that lack native Android items (empty space, unlinked canvas/audio/plugin). */
final class TouchContextMenuFilter {
    static final int MEDIA_TYPE_NONE = 0; // third_party/blink/public/mojom/context_menu/context_menu.mojom
    static final int MEDIA_TYPE_AUDIO = 3; // third_party/blink/public/mojom/context_menu/context_menu.mojom
    static final int MEDIA_TYPE_CANVAS = 4; // third_party/blink/public/mojom/context_menu/context_menu.mojom
    static final int MEDIA_TYPE_PLUGIN = 6; // third_party/blink/public/mojom/context_menu/context_menu.mojom
    // ui/base/mojom/menu_source_type.mojom:
    // kNone (0) is also emitted by Blink for TouchDragEnd and TwoFingerTap; mouse (1), keyboard (2),
    // and stylus (8) use distinct values and remain preserved.
    static final int SOURCE_NONE = 0, SOURCE_TOUCH = 3, LONG_PRESS = 5, LONG_TAP = 6;

    private TouchContextMenuFilter() {}

    static Method resolveEmptyGurlMethod(Class<?> gurlClass) throws NoSuchMethodException {
        Method method = gurlClass.getDeclaredMethod("emptyGURL");
        if (!Modifier.isStatic(method.getModifiers())
                || method.getParameterCount() != 0
                || method.getReturnType() != gurlClass) {
            throw new NoSuchMethodException("GURL.emptyGURL signature");
        }
        method.setAccessible(true);
        return method;
    }

    static boolean shouldSuppress(Object[] createArgs, Method emptyGurlFactory) {
        if (createArgs == null || createArgs.length < 18 || emptyGurlFactory == null) return false;
        Object source = createArgs[15];
        if (!Integer.valueOf(LONG_PRESS).equals(source)
                && !Integer.valueOf(LONG_TAP).equals(source)
                && !Integer.valueOf(SOURCE_TOUCH).equals(source)
                && !Integer.valueOf(SOURCE_NONE).equals(source)) {
            return false;
        }
        Object mediaType = createArgs[2];
        if (!Integer.valueOf(MEDIA_TYPE_NONE).equals(mediaType)
                && !Integer.valueOf(MEDIA_TYPE_AUDIO).equals(mediaType)
                && !Integer.valueOf(MEDIA_TYPE_CANVAS).equals(mediaType)
                && !Integer.valueOf(MEDIA_TYPE_PLUGIN).equals(mediaType)) {
            return false;
        }
        if (Boolean.TRUE.equals(createArgs[16]) || Boolean.TRUE.equals(createArgs[17])) return false;
        Object linkUrl = createArgs[5];
        if (linkUrl == null) return false;
        try {
            Object empty = emptyGurlFactory.invoke(null);
            return empty != null && empty.equals(linkUrl);
        } catch (Throwable ignored) {
            return false;
        }
    }
}
