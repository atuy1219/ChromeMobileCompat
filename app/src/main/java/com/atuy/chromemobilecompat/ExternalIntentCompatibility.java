package com.atuy.chromemobilecompat;

import android.app.Activity;
import android.content.Intent;

import com.atuy.chromemobilecompat.compat.XC_MethodHook;
import com.atuy.chromemobilecompat.compat.XposedBridge;

import io.github.libxposed.api.XposedInterface.HookHandle;
import io.github.libxposed.api.XposedModule;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

/** Preserve ordinary web VIEW intents during startup without replaying them. */
final class ExternalIntentCompatibility {
    static final String ID = "External URL startup";
    private static final String FLAG = "IgnoreNewIntentsDuringStartup";
    private static final Map<Activity, Boolean> RESTORED_ACTIVITIES =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static boolean installed;

    private ExternalIntentCompatibility() {}

    static void recordActivityCreate(Activity activity, boolean hasSavedState) {
        if (activity == null) return;
        if (hasSavedState) RESTORED_ACTIVITIES.put(activity, Boolean.TRUE);
        else RESTORED_ACTIVITIES.remove(activity);
    }

    private static boolean isWebViewIntent(Intent intent) {
        if (intent == null || !Intent.ACTION_VIEW.equals(intent.getAction())
                || intent.getData() == null) return false;
        String scheme = intent.getData().getScheme();
        return "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
    }

    private static boolean parseStaticFlag(String value) throws NoSuchMethodException {
        if ("true".equals(value)) return true;
        if ("false".equals(value)) return false;
        throw new NoSuchMethodException("startup intent static modifier");
    }

    static void install(PatchRuntime runtime, XposedModule module) {
        if (installed || module == null) return;
        var hits = runtime.resolve(ID, PatchFingerprints::externalIntent, h -> {
            Method entry = runtime.method(h, "entry", false);
            Method accessor = runtime.method(h, "accessor", parseStaticFlag(h.get("static")));
            Class<?> tabbed = runtime.type(PatchFingerprints.TABBED);
            if (!entry.getName().equals("onNewIntent")
                    || !entry.getDeclaringClass().isAssignableFrom(tabbed)
                    || entry.getReturnType() != void.class
                    || !java.util.Arrays.equals(entry.getParameterTypes(), new Class<?>[]{Intent.class})
                    || accessor.getReturnType() != boolean.class
                    || !java.util.Arrays.equals(accessor.getParameterTypes(), new Class<?>[]{String.class})) {
                throw new NoSuchMethodException("startup intent signatures");
            }
        });
        if (hits == null) return;
        var handles = new ArrayList<HookHandle>();
        var scopes = new ThreadLocal<ArrayDeque<Boolean>>();
        try {
            Class<?> tabbed = runtime.type(PatchFingerprints.TABBED);
            Method entry = runtime.method(hits, "entry", false);
            Method accessor = runtime.method(hits, "accessor", parseStaticFlag(hits.get("static")));
            handles.add(XposedBridge.hookMethod(accessor, new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam param) {
                    var stack = scopes.get();
                    if (param.args == null || param.args.length == 0
                            || !FLAG.equals(param.args[0])
                            || stack == null || stack.isEmpty()) return;
                    if (!Boolean.TRUE.equals(stack.peek()) || param.getThrowable() != null
                            || !Boolean.TRUE.equals(param.getResult())) return;
                    param.setResult(false);
                    XposedBridge.log("External URL startup: prevented startup-only VIEW intent discard");
                }
            }));
            handles.add(XposedBridge.hookMethod(entry, new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam param) {
                    var stack = scopes.get();
                    if (stack == null) { stack = new ArrayDeque<>(); scopes.set(stack); }
                    boolean eligible = false;
                    if (tabbed.isInstance(param.thisObject)
                            && param.thisObject instanceof Activity activity
                            && !activity.isFinishing() && !activity.isDestroyed()
                            && param.args != null && param.args.length > 0
                            && param.args[0] instanceof Intent intent
                            && isWebViewIntent(intent)) {
                        boolean restored = Boolean.TRUE.equals(RESTORED_ACTIVITIES.get(activity));
                        Intent current = activity.getIntent();
                        eligible = restored || current == null
                                || !Objects.equals(current.getData(), intent.getData());
                    }
                    stack.push(eligible);
                }
                @Override protected void afterHookedMethod(MethodHookParam param) {
                    var stack = scopes.get();
                    if (stack != null && !stack.isEmpty()) stack.pop();
                    if (stack == null || stack.isEmpty()) scopes.remove();
                }
            }));
            try {
                if (!module.deoptimize(entry)) {
                    XposedBridge.log("External URL startup: entry deoptimization not confirmed; override remains conditional");
                }
            } catch (RuntimeException | LinkageError e) {
                XposedBridge.log("External URL startup: entry deopt unavailable: " + e);
            }
            installed = true;
            ChromeCompatibilityStatus.patch(ID, "対応済み");
            XposedBridge.log("External URL startup: scoped feature lookup hook installed");
        } catch (Throwable failure) {
            for (HookHandle handle : handles) {
                try { handle.unhook(); } catch (RuntimeException ignored) {}
            }
            ChromeCompatibilityStatus.patch(ID, "Hook失敗");
            XposedBridge.log("External URL startup install failed", failure);
        }
    }
}
