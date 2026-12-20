package com.custom.noclockshrink;

import android.content.SharedPreferences;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    private static Object prefs;

    private static boolean isEnabled() {
        try {
            if (prefs == null) {
                Class<?> xPrefsCls = Class.forName("de.robv.android.xposed.XSharedPreferences");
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

        ClassLoader cl = lpparam.classLoader;
        Class<?> bridge = Class.forName("de.robv.android.xposed.XposedBridge");
        Method hookMethod = bridge.getMethod("hookMethod", Member.class, XC_MethodHook.class);

        XC_MethodHook callback = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (isEnabled() && param.args != null && param.args.length > 0 && Boolean.TRUE.equals(param.args[0])) {
                    param.args[0] = false;
                }
            }
        };

        try {
            Class<?> animHelper = Class.forName("com.android.keyguard.clock.animation.AnimationHelper", false, cl);
            hookMethod.invoke(null, animHelper.getDeclaredMethod("doAnimationToNotification", boolean.class, boolean.class), callback);
        } catch (Throwable ignored) {}

        try {
            Class<?> baseAnim = Class.forName("com.android.keyguard.clock.animation.ClockBaseAnimation", false, cl);
            hookMethod.invoke(null, baseAnim.getDeclaredMethod("doAnimationToNotification", boolean.class), callback);
            hookMethod.invoke(null, baseAnim.getDeclaredMethod("doAnimationToNotification", boolean.class, boolean.class), callback);
        } catch (Throwable ignored) {}
    }
}
