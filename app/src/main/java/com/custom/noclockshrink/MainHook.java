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

    private static void forceNoNotificationFields(Object target) {
        if (target == null) return;
        Class<?> cls = target.getClass();
        while (cls != null && cls != Object.class) {
            for (String fieldName : new String[]{"mHasNotification", "mTemplateHasNotify", "hasNotification"}) {
                try {
                    Field f = cls.getDeclaredField(fieldName);
                    if (f.getType() == boolean.class) {
                        f.setAccessible(true);
                        f.setBoolean(target, false);
                    }
                } catch (Throwable ignored) {}
            }
            cls = cls.getSuperclass();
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

        logMethod.invoke(null, "LockHyperClock: SystemUI loaded, installing v2 hooks...");

        // Универсальный хук: обнуляет поля mHasNotification / mTemplateHasNotify + подменяет boolean аргументы
        XC_MethodHook clockAnimHook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!isEnabled(xposedCl)) return;

                forceNoNotificationFields(param.thisObject);

                if (param.args != null && param.args.length > 0) {
                    // Если первый аргумент boolean (doAnimationToNotification(boolean, ...)) -> false
                    if (param.args[0] instanceof Boolean && Boolean.TRUE.equals(param.args[0])) {
                        param.args[0] = false;
                    }
                    // Если второй аргумент boolean (doAnimationToAodInner(boolean, boolean), setToState(boolean, boolean), updateTimeViewOnConfigChange(int, boolean)) -> false
                    if (param.args.length > 1 && param.args[1] instanceof Boolean && Boolean.TRUE.equals(param.args[1])) {
                        // Не трогаем второй boolean только если это fromKeyguard в doAnimationToNotification(boolean, boolean)
                        if (!(param.args[0] instanceof Boolean && param.method.getName().equals("doAnimationToNotification"))) {
                            param.args[1] = false;
                        }
                    }
                }
            }
        };

        // 1. Главный контроллер AnimationHelper
        hookAllByName(cl, "com.android.keyguard.clock.animation.AnimationHelper", "doAnimationToNotification", hookMethod, clockAnimHook, logMethod);
        hookAllByName(cl, "com.android.keyguard.clock.animation.AnimationHelper", "doAnimationToLockScreenWithNotification", hookMethod, clockAnimHook, logMethod);

        // 2. Все базовые и наследные классы часов HyperOS 3
        String[] clockClasses = {
            "com.android.keyguard.clock.animation.ClockBaseAnimation",
            "com.android.keyguard.clock.animation.ColorAnimationBaseClock",
            "com.android.keyguard.clock.animation.oversize.OverSizeAnimation",
            "com.android.keyguard.clock.animation.rhombus.RhombusDefaultClockAnimation",
            "com.android.keyguard.clock.animation.classic.ClassicMaxClockAnimation",
            "com.android.keyguard.clock.animation.doodle.DoodleClockAnimation",
            "com.android.keyguard.clock.animation.smartframe.SmartFrameClockAnimation"
        };

        String[] methods = {
            "doAnimationToNotification",
            "doAnimationToLockScreenWithNotification",
            "doAnimationToAodInner",
            "setToState",
            "updateTimeViewOnConfigChange"
        };

        for (String clsName : clockClasses) {
            for (String mName : methods) {
                hookAllByName(cl, clsName, mName, hookMethod, clockAnimHook, logMethod);
            }
        }
    }

    private void hookAllByName(ClassLoader cl, String className, String methodName,
                               Method hookMethod, XC_MethodHook callback, Method logMethod) {
        try {
            Class<?> clazz = Class.forName(className, false, cl);
            for (Method m : clazz.getDeclaredMethods()) {
                if (m.getName().equals(methodName)) {
                    hookMethod.invoke(null, m, callback);
                    logMethod.invoke(null, "LockHyperClock: Hooked " + className + "." + methodName);
                }
            }
        } catch (Throwable ignored) {}
    }
}
