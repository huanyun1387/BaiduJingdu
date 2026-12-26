package local.jingdu.baidu;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.util.Log;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import java.util.WeakHashMap;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;

public final class Entry implements IXposedHookLoadPackage {
    static final String APP = "com.baidu.searchbox";
    static final String READER = APP + ".newreader";
    static final String BUNDLE = "com.baidu.nps.main.manager.Bundle";
    static final String TAG = "JingduBaidu";
    private final Set<String> reported = new HashSet<>();
    private final WeakHashMap<ClassLoader,Boolean> readers = new WeakHashMap<>();
    private boolean booted;

    @Override public void handleLoadPackage(LoadPackageParam p) {
        if (!APP.equals(p.packageName) || !APP.equals(p.processName) || p.classLoader == null) return;
        final ClassLoader loader = p.classLoader;
        new Hooks(this, loader).bind(APP+".SearchboxApplication", "attachBaseContext",
                false, void.class, true, param -> {
                    Context ctx = (Context) param.args[0];
                    if (ctx == null || !APP.equals(ctx.getPackageName())) return;
                    start(loader, ctx.getPackageManager().getPackageInfo(APP, 0));
                }, Context.class);
    }

    @SuppressWarnings("deprecation")
    synchronized void start(ClassLoader loader, PackageInfo info) {
        if (booted || info == null || !APP.equals(info.packageName)) return;
        if (info.versionCode != 514983168 || !"15.89.0.10".equals(info.versionName)) {
            once("此百度版本未适配，保持原样");
            return;
        }
        booted = true;
        Hooks h = new Hooks(this, loader);
        // NPS sets its runtime before calling initBundle. Wait for the plugin's own initialization.
        h.bind(BUNDLE, "initBundle", false, boolean.class, true, p -> {
            PackageInfo apk = (PackageInfo) p.args[0];
            if (apk != null && READER.equals(apk.packageName)) {
                Method getter = p.thisObject.getClass().getMethod("getClassloader");
                reader((ClassLoader) getter.invoke(p.thisObject), apk.versionCode);
            }
        }, PackageInfo.class);
        // A shared or already initialized NPS bundle can take the getter path directly.
        h.bind(BUNDLE, "getClassloader", false, ClassLoader.class, true, p -> {
            ClassLoader cl = (ClassLoader) p.getResult();
            if (cl == null || known(cl)) return;
            Object b = p.thisObject.getClass().getMethod("getBundleInfo").invoke(p.thisObject);
            if (b == null || !READER.equals(b.getClass().getMethod("getPackageName").invoke(b))) return;
            reader(cl, (Integer) b.getClass().getMethod("getVersionCode").invoke(b));
        });
        Host.install(h);
        once("百度 15.89.0.10 主进程已加载 " + h.count + " 项");
    }

    private synchronized boolean known(ClassLoader cl) { return readers.containsKey(cl); }

    synchronized void reader(ClassLoader loader, int version) {
        if (loader == null || known(loader)) return;
        try {
            Class<?> anchor = Class.forName(READER+".story.ReaderManagerCallbackImpl", false, loader);
            if (anchor.getClassLoader() != loader) return;
        } catch (Throwable ignored) { return; }
        readers.put(loader, true);
        Hooks h = new Hooks(this, loader);
        Reader.install(h, version == 158900);
        once("小说插件 " + version + " 已加载 " + h.count + " 项");
    }

    synchronized void once(String msg) {
        if (reported.size() >= 64 || !reported.add(msg)) return;
        try { Log.i(TAG, msg); } catch (Throwable ignored) {}
        try { XposedBridge.log(TAG + " " + msg); } catch (Throwable ignored) {}
    }
}
