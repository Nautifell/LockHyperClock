package com.custom.noclockshrink;

import android.content.SharedPreferences;
import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    private static Object prefs;

    private static boolean isEnabled(ClassLoader xposedCl) {
        try {
            if (prefs == null) {
                Class<?> xPrefsCls = Class.forName("de.robv.android.xposed.XSharedPreferences", true, xposedCl);
                prefs = xPrefsCls.getConstructor(String.class, String.class)
                        .newInstance("com.custom.noclockshrink", "settings");
                xPrefsCls.getMethod("makeWorldReadable").invoke(prefs);
            } else {
                prefs.getClass().getMethod("reload").invoke(prefs);
            }
            return ((SharedPreferences) prefs).getBoolean("prevent_clock_shrink", true);
        } catch (Throwable t) {
            return true;
        }
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (!"com.android.systemui".equals(lpparam.packageName)) {
            return;
        }

        final ClassLoader cl = lpparam.classLoader;
        final ClassLoader xposedCl = IXposedHookLoadPackage.class.getClassLoader();
        Class<?> bridge = Class.forName("de.robv.android.xposed.XposedBridge", true, xposedCl);
        Method hookMethod = bridge.getMethod("hookMethod", Member.class, XC_MethodHook.class);
        Method logMethod = bridge.getMethod("log", String.class);

        logMethod.invoke(null, "NoClockShrink: SystemUI loaded, installing hooks...");

        // Хук 1: первый аргумент boolean = hasNotification -> false
        XC_MethodHook firstArgFalseHook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (isEnabled(xposedCl) && param.args != null && param.args.length > 0 && Boolean.TRUE.equals(param.args[0])) {
                    param.args[0] = false;
                }
            }
        };

        // Хук 2: второй аргумент boolean = hasNotification (для setToState / doAnimationToAodInner) -> false
        XC_MethodHook secondArgFalseHook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (isEnabled(xposedCl) && param.args != null && param.args.length > 1 && Boolean.TRUE.equals(param.args[1])) {
                    param.args[1] = false;
                }
            }
        };

        // 1. Главный контроллер AnimationHelper
        hookAllByName(cl, "com.android.keyguard.clock.animation.AnimationHelper", "doAnimationToNotification", hookMethod, firstArgFalseHook, logMethod);

        // 2. Базовые классы всех стилей часов (Classic + современные OverSize/Rhombus/Magazine)
        String[] clockClasses = {
            "com.android.keyguard.clock.animation.ClockBaseAnimation",
            "com.android.keyguard.clock.animation.ColorAnimationBaseClock",
            "com.android.keyguard.clock.animation.oversize.OverSizeAnimation",
            "com.android.keyguard.clock.animation.rhombus.RhombusDefaultClockAnimation"
        };

        for (String clsName : clockClasses) {
            hookAllByName(cl, clsName, "doAnimationToNotification", hookMethod, firstArgFalseHook, logMethod);
            hookAllByName(cl, clsName, "doAnimationToAodInner", hookMethod, secondArgFalseHook, logMethod);
            hookAllByName(cl, clsName, "setToState", hookMethod, secondArgFalseHook, logMethod);
        }
    }

    private void hookAllByName(ClassLoader cl, String className, String methodName,
                               Method hookMethod, XC_MethodHook callback, Method logMethod) {
        try {
            Class<?> clazz = Class.forName(className, false, cl);
            for (Method m : clazz.getDeclaredMethods()) {
                if (m.getName().equals(methodName)) {
                    hookMethod.invoke(null, m, callback);
                    logMethod.invoke(null, "NoClockShrink: Hooked " + className + "." + methodName);
                }
            }
        } catch (Throwable ignored) {}
    }
}
