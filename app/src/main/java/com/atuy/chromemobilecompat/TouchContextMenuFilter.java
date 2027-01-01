package com.atuy.chromemobilecompat;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Matches Chromium ContextMenuParams empty-space and unlinked canvas menus for finger long-press suppression. */
final class TouchContextMenuFilter {
    static final int MEDIA_TYPE_NONE = 0; // third_party/blink/public/mojom/context_menu/context_menu.mojom
    static final int MEDIA_TYPE_CANVAS = 4; // third_party/blink/public/mojom/context_menu/context_menu.mojom
    static final int LONG_PRESS = 5, LONG_TAP = 6; // ui/base/mojom/menu_source_type.mojom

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
                && !Integer.valueOf(LONG_TAP).equals(source)) {
            return false;
        }
        Object mediaType = createArgs[2];
        if (!Integer.valueOf(MEDIA_TYPE_NONE).equals(mediaType)
                && !Integer.valueOf(MEDIA_TYPE_CANVAS).equals(mediaType)) {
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
