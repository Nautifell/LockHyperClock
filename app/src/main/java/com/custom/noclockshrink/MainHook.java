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

        XC_MethodHook clockAnimHook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!isEnabled()) return;

                forceNoNotificationFields(param.thisObject);

                if (param.args != null && param.args.length > 0) {
                    if (param.args[0] instanceof Boolean && Boolean.TRUE.equals(param.args[0])) {
                        param.args[0] = false;
                    }
                    if (param.args.length > 1 && param.args[1] instanceof Boolean && Boolean.TRUE.equals(param.args[1])) {
                        if (!(param.args[0] instanceof Boolean && param.args[1] instanceof Boolean)) {
                            param.args[1] = false;
                        }
                    }
                }
            }

            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (!isEnabled()) return;
                forceNoNotificationFields(param.thisObject);
            }
        };

        // Главный источник сигнала для всех часов HyperOS 3
        hookAllByName(cl, "com.android.keyguard.clock.KeyguardClockContainer", "setHasNotification", clockAnimHook);
        hookAllByName(cl, "com.android.keyguard.clock.KeyguardClockContainer", "onFinishInflate", clockAnimHook);
        hookAllByName(cl, "com.android.keyguard.clock.KeyguardClockContainer", "onAttachedToWindow", clockAnimHook);
        hookAllByName(cl, "com.android.keyguard.clock.KeyguardClockContainer", "updateClockView", clockAnimHook);
        hookAllByName(cl, "com.android.keyguard.clock.MiuiClockController", "updateClockView", clockAnimHook);
        hookAllByName(cl, "com.android.keyguard.clock.animation.AnimationHelper", "doAnimationToNotification", clockAnimHook);

        // Классы анимаций часов
        String[] clockClasses = {
            "com.android.keyguard.clock.animation.ClockBaseAnimation",
            "com.android.keyguard.clock.animation.ColorAnimationBaseClock",
            "com.android.keyguard.clock.animation.oversize.OverSizeAnimation",
            "com.android.keyguard.clock.animation.rhombus.RhombusDefaultClockAnimation",
            "com.android.keyguard.clock.animation.classic.ClassicMaxClockAnimation",
            "com.android.keyguard.clock.animation.magazine.MagazineBaseClockAnimation"
        };

        String[] methods = {
            "doAnimationToNotification",
            "doAnimationToAodInner",
            "setToState",
            "updateTimeViewOnConfigChange",
            "initClockViews"
        };

        for (String clsName : clockClasses) {
            for (String mName : methods) {
                hookAllByName(cl, clsName, mName, clockAnimHook);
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
