package de.robv.android.xposed;

public interface IXposedHookLoadPackage {
    void handleLoadPackage(Object lpparam) throws Throwable;
}
