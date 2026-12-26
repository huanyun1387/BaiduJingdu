package local.jingdu.baidu;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodHook.MethodHookParam;
import de.robv.android.xposed.XposedBridge;

final class Hooks {
    interface Action { void run(MethodHookParam p) throws Throwable; }
    final Entry entry;
    final ClassLoader loader;
    int count;
    Hooks(Entry entry, ClassLoader loader) { this.entry=entry; this.loader=loader; }
    Class<?> cls(String name) throws ClassNotFoundException {
        return Class.forName(name, false, loader);
    }
    void warn(String key, Throwable t) {
        entry.once("跳过 " + key + " (" + t.getClass().getSimpleName() + ")");
    }
    void bind(String owner, String name, boolean stat, Class<?> result,
              boolean after, Action cb, Class<?>... types) {
        final String key = owner+"."+name;
        try {
            Class<?> c = cls(owner);
            Method m = c.getDeclaredMethod(name, types);
            int mod = m.getModifiers();
            if (Modifier.isAbstract(mod) || Modifier.isStatic(mod) != stat || result != m.getReturnType())
                throw new NoSuchMethodException();
            XposedBridge.hookMethod(m, new XC_MethodHook() {
                private volatile boolean failed;
                private void call(MethodHookParam p) {
                    if (failed || p.hasThrowable()) return;
                    try { cb.run(p); }
                    catch (Throwable t) { failed = true; warn(key, t); }
                }
                @Override protected void beforeHookedMethod(MethodHookParam p) { if (!after) call(p); }
                @Override protected void afterHookedMethod(MethodHookParam p) { if (after) call(p); }
            });
            count++;
        } catch (Throwable t) { warn(key, t); }
    }
    void fixed(String owner, String method, boolean stat, Class<?> result, Object value,
               String label, Class<?>... types) {
        bind(owner, method, stat, result, false, p -> {
            p.setResult(value);
            entry.once(label);
        }, types);
    }
    void skip(String owner, String name, String label, Class<?>... types) {
        fixed(owner, name, false, void.class, null, label, types);
    }
}
