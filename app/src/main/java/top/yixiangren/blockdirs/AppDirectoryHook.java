package top.yixiangren.blockdirs;

import android.content.Context;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import java.io.File;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

final class AppDirectoryHook extends XC_MethodHook {
    private static final String KEY = "top.yixiangren.blockdirs.plan";
    private final String pkg;
    private final AtomicBoolean reported = new AtomicBoolean();
    private final AtomicBoolean failed = new AtomicBoolean();

    private AppDirectoryHook(String pkg) { this.pkg = pkg; }

    static void install(String pkg, ClassLoader loader) throws ReflectiveOperationException {
        Method m = loader.loadClass("android.app.ContextImpl").getDeclaredMethod(
                "ensureExternalDirsExistOrFilter", File[].class, boolean.class);
        if (m.getReturnType() != File[].class) return;
        XposedBridge.hookMethod(m, new AppDirectoryHook(pkg));
        XposedBridge.log("BlockDirs v3: app scope active " + pkg);
    }

    @Override protected void beforeHookedMethod(MethodHookParam p) {
        File[] dirs = (File[]) p.args[0];
        if (dirs == null || dirs.length < 2 || failed.get()) return;
        try {
            Context ctx = (Context) p.thisObject;
            if (!pkg.equals(ctx.getPackageName())) return;
            StorageManager sm = ctx.getSystemService(StorageManager.class);
            Set<File> roots = new HashSet<>();
            for (StorageVolume v : sm.getStorageVolumes()) {
                if (v.isPrimary() || v.isEmulated() || !v.isRemovable()
                        || !Environment.MEDIA_MOUNTED.equals(v.getState())) continue;
                File root = v.getDirectory();
                if (root != null && new File("/storage").equals(root.getParentFile())) roots.add(root);
            }
            DirectoryPlan plan = DirectoryPlan.create(dirs, pkg, roots, File::exists);
            if (plan == null) return;
            p.setObjectExtra(KEY, plan);
            p.args[0] = plan.input;
        } catch (RuntimeException | LinkageError e) {
            if (failed.compareAndSet(false, true)) XposedBridge.log("BlockDirs v3: app filter disabled " + e.getClass().getName());
        }
    }

    @Override protected void afterHookedMethod(MethodHookParam p) {
        DirectoryPlan plan = (DirectoryPlan) p.getObjectExtra(KEY);
        if (plan == null || p.hasThrowable() || !(p.getResult() instanceof File[])) return;
        File[] result = (File[]) p.getResult();
        if (result.length != plan.input.length) return;
        p.setResult(plan.restore(result));
        if (reported.compareAndSet(false, true)) XposedBridge.log("BlockDirs v3: skipped app initialization " + pkg);
    }
}
