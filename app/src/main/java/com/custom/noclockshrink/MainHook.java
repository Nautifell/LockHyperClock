package com.custom.noclockshrink;

import android.content.SharedPreferences;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import de.robv.android.xposed.IXposedHookLoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    private static Object prefs;

    private static boolean isEnabled() {
        try {
            if (prefs == null) {
                Class<?> xPrefsCls = Class.forName("de.robv.android.xposed.XSharedPreferences");
                Constructor<?> ctor = xPrefsCls.getConstructor(String.class, String.class);
                prefs = ctor.newInstance("com.custom.noclockshrink", "settings");
                Method makeReadable = xPrefsCls.getMethod("makeWorldReadable");
                makeReadable.invoke(prefs);
            } else {
                Method reload = prefs.getClass().getMethod("reload");
                reload.invoke(prefs);
            }
            return ((SharedPreferences) prefs).getBoolean("prevent_clock_shrink", true);
        } catch (Throwable t) {
            return true;
        }
    }

    @Override
    public void handleLoadPackage(Object lpparam) throws Throwable {
        Field pkgField = lpparam.getClass().getField("packageName");
        String pkgName = (String) pkgField.get(lpparam);
        if (!"com.android.systemui".equals(pkgName)) {
            return;
        }

        Field clField = lpparam.getClass().getField("classLoader");
        ClassLoader cl = (ClassLoader) clField.get(lpparam);

        Class<?> xposedBridge = Class.forName("de.robv.android.xposed.XposedBridge");
        Class<?> callbackCls = Class.forName("de.robv.android.xposed.XC_MethodHook");
        Method hookMethod = xposedBridge.getMethod("hookMethod", java.lang.reflect.Member.class, callbackCls);

        Object hookCallback = createBeforeHook(callbackCls);

        try {
            Class<?> animHelper = Class.forName("com.android.keyguard.clock.animation.AnimationHelper", false, cl);
            Method m = animHelper.getDeclaredMethod("doAnimationToNotification", boolean.class, boolean.class);
            hookMethod.invoke(null, m, hookCallback);
        } catch (Throwable ignored) {}

        try {
            Class<?> baseAnim = Class.forName("com.android.keyguard.clock.animation.ClockBaseAnimation", false, cl);
            Method m1 = baseAnim.getDeclaredMethod("doAnimationToNotification", boolean.class);
            Method m2 = baseAnim.getDeclaredMethod("doAnimationToNotification", boolean.class, boolean.class);
            hookMethod.invoke(null, m1, hookCallback);
            hookMethod.invoke(null, m2, hookCallback);
        } catch (Throwable ignored) {}
    }

    private Object createBeforeHook(Class<?> callbackCls) throws Throwable {
        // Используем стандартный сабкласс через обёртку XposedBridge
        return Class.forName("com.custom.noclockshrink.HookWrapper")
                .getConstructor().newInstance();
    }
}
