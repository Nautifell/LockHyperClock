package com.custom.noclockshrink;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    private static XSharedPreferences prefs;
    private static Field staticHasNotificationField;

    private static boolean isEnabled() {
        try {
            if (prefs == null) {
                prefs = new XSharedPreferences("com.custom.noclockshrink", "settings");
                prefs.makeWorldReadable();
            } else {
                prefs.reload();
            }
            return prefs.getBoolean("prevent_clock_shrink", true);
        } catch (Throwable t) {
            return true;
        }
    }

    private static void forceNoNotificationFields(Object target) {
        try {
            if (staticHasNotificationField != null) {
                staticHasNotificationField.setBoolean(null, false);
            }
        } catch (Throwable ignored) {}

        if (target == null) return;
        Class<?> cls = target.getClass();
        while (cls != null && cls != Object.class) {
            for (String fieldName : new String[]{"mHasNotification", "mTemplateHasNotify", "hasNotification", "mHasFocusNotification"}) {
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

        try {
            Class<?> baseAnimCls = Class.forName("com.android.keyguard.clock.animation.ClockBaseAnimation", false, cl);
            staticHasNotificationField = baseAnimCls.getDeclaredField("mHasNotification");
            staticHasNotificationField.setAccessible(true);
        } catch (Throwable ignored) {}

        // Геттер getHasNotification() -> всегда false
        XC_MethodHook returnFalseHook = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (!isEnabled()) return;
                forceNoNotificationFields(param.thisObject);
                param.setResult(false);
            }
        };

        // 1-й boolean аргумент -> false
        XC_MethodHook firstArgHook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!isEnabled()) return;
                forceNoNotificationFields(param.thisObject);
                if (param.args != null && param.args.length > 0 && param.args[0] instanceof Boolean && Boolean.TRUE.equals(param.args[0])) {
                    param.args[0] = false;
                }
            }

            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (!isEnabled()) return;
                forceNoNotificationFields(param.thisObject);
            }
        };

        // 2-й boolean аргумент -> false (для AOD и перерисовки)
        XC_MethodHook secondArgHook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!isEnabled()) return;
                forceNoNotificationFields(param.thisObject);
                if (param.args != null && param.args.length > 1 && param.args[1] instanceof Boolean && Boolean.TRUE.equals(param.args[1])) {
                    param.args[1] = false;
                }
            }

            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (!isEnabled()) return;
                forceNoNotificationFields(param.thisObject);
            }
        };

        // Главный контейнер часов: геттер, сеттер и слушатель смены часов (ловит медиаплеер и фоновые события!)
        hookAllByName(cl, "com.android.keyguard.clock.KeyguardClockContainer", "getHasNotification", returnFalseHook);
        hookAllByName(cl, "com.android.keyguard.clock.KeyguardClockContainer", "setHasNotification", firstArgHook);
        hookAllByName(cl, "com.android.keyguard.clock.KeyguardClockContainer$MiuiClockInfoListener$1", "clockChange", secondArgHook);

        hookAllByName(cl, "com.android.keyguard.clock.MiuiClockController", "setHasNotification", firstArgHook);
        hookAllByName(cl, "com.android.keyguard.clock.MiuiClockController", "setHasNotifications", firstArgHook);
        hookAllByName(cl, "com.android.keyguard.panel.KeyguardPanelViewController", "onUpdateNotificationState", firstArgHook);

        hookAllByName(cl, "com.android.keyguard.clock.animation.AnimationHelper", "doAnimationToNotification", firstArgHook);
        hookAllByName(cl, "com.android.keyguard.clock.animation.AnimationHelper", "doAnimationToAod", secondArgHook);

        // Все классы анимаций стилей часов HyperOS 3
        String[] clockClasses = {
            "com.android.keyguard.clock.animation.ClockBaseAnimation",
            "com.android.keyguard.clock.animation.ColorAnimationBaseClock",
            "com.android.keyguard.clock.animation.oversize.OverSizeAnimation",
            "com.android.keyguard.clock.animation.rhombus.RhombusDefaultClockAnimation",
            "com.android.keyguard.clock.animation.rhombus.RhombusCopperplateClockAnimation",
            "com.android.keyguard.clock.animation.classic.ClassicClockAnimation",
            "com.android.keyguard.clock.animation.classic.ClassicMaxClockAnimation",
            "com.android.keyguard.clock.animation.classic.ClassicPlusClockAnimation",
            "com.android.keyguard.clock.animation.magazine.MagazineBaseClockAnimation",
            "com.android.keyguard.clock.animation.magazine.MagazineAClockAnimation",
            "com.android.keyguard.clock.animation.magazine.MagazineBClockAnimation",
            "com.android.keyguard.clock.animation.magazine.MagazineCClockAnimation",
            "com.android.keyguard.clock.animation.eastern.EasternBAnimation",
            "com.android.keyguard.clock.animation.eastern.EasterArtACClockBaseAnimation",
            "com.android.keyguard.clock.animation.padexclusive.PadExclusiveAnimation",
            "com.android.keyguard.clock.animation.TinyClockBaseAnimation"
        };

        String[] firstArgMethods = {
            "doAnimationToNotification",
            "setToNotification",
            "updateFocusNotification",
            "initClockViews"
        };

        String[] secondArgMethods = {
            "doAnimationToAod",
            "doAnimationToFullScreenAod",
            "doAnimationToAodInner",
            "setToState",
            "updateTimeViewOnConfigChange",
            "doViewAnimation"
        };

        for (String clsName : clockClasses) {
            for (String mName : firstArgMethods) {
                hookAllByName(cl, clsName, mName, firstArgHook);
            }
            for (String mName : secondArgMethods) {
                hookAllByName(cl, clsName, mName, secondArgHook);
            }
        }
    }

    private void hookAllByName(ClassLoader cl, String className, String methodName, XC_MethodHook callback) {
        try {
            Class<?> clazz = Class.forName(className, false, cl);
            for (Method m : clazz.getDeclaredMethods()) {
                if (m.getName().equals(methodName)) {
                    XposedBridge.hookMethod(m, callback);
                }
            }
        } catch (Throwable ignored) {}
    }
}
