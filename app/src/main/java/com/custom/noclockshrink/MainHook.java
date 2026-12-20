package com.custom.noclockshrink;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    private static XSharedPreferences prefs;

    private static boolean isEnabled() {
        if (prefs == null) {
            prefs = new XSharedPreferences("com.custom.noclockshrink", "settings");
            prefs.makeWorldReadable();
        } else {
            prefs.reload();
        }
        return prefs.getBoolean("prevent_clock_shrink", true);
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!"com.android.systemui".equals(lpparam.packageName)) {
            return;
        }

        ClassLoader cl = lpparam.classLoader;

        try {
            Class<?> animHelper = XposedHelpers.findClass(
                    "com.android.keyguard.clock.animation.AnimationHelper", cl);
            XposedHelpers.findAndHookMethod(animHelper, "doAnimationToNotification",
                    boolean.class, boolean.class, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (isEnabled() && Boolean.TRUE.equals(param.args[0])) {
                                param.args[0] = false;
                            }
                        }
                    });
        } catch (Throwable t) {
            XposedBridge.log("NoClockShrink: AnimationHelper hook error: " + t);
        }

        try {
            Class<?> baseAnim = XposedHelpers.findClass(
                    "com.android.keyguard.clock.animation.ClockBaseAnimation", cl);
            XposedHelpers.findAndHookMethod(baseAnim, "doAnimationToNotification",
                    boolean.class, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (isEnabled() && Boolean.TRUE.equals(param.args[0])) {
                                param.args[0] = false;
                            }
                        }
                    });
            XposedHelpers.findAndHookMethod(baseAnim, "doAnimationToNotification",
                    boolean.class, boolean.class, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (isEnabled() && Boolean.TRUE.equals(param.args[0])) {
                                param.args[0] = false;
                            }
                        }
                    });
        } catch (Throwable t) {
            XposedBridge.log("NoClockShrink: ClockBaseAnimation hook error: " + t);
        }
    }
}
