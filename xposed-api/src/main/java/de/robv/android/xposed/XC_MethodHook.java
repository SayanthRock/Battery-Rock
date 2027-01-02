package de.robv.android.xposed;

/** Compile-time stub; LSPosed provides the real class at runtime. */
public class XC_MethodHook {

    public static class MethodHookParam {
        public Object thisObject;
        public Object[] args;

        public void setResult(Object result) {
        }

        public Object getResult() {
            return null;
        }
    }

    public static class Unhook {
    }

    protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
    }

    protected void afterHookedMethod(MethodHookParam param) throws Throwable {
    }
}
