package top.yixiangren.blockdirs;

import android.database.sqlite.SQLiteDatabase;
import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;

public final class MainHook implements IXposedHookLoadPackage {
    private static final String SELF = "top.yixiangren.blockdirs";
    private static final String MEDIA = "com.android.providers.media";

    @Override public void handleLoadPackage(LoadPackageParam pkg) {
        try {
            // Explicit package allowlist plus LSPosed selection, never system_server.
            if ("com.tencent.mm".equals(pkg.packageName) || "com.tencent.mobileqq".equals(pkg.packageName)
                    || "com.whatsapp".equals(pkg.packageName)) {
                if (pkg.isFirstApplication) AppDirectoryHook.install(pkg.packageName, pkg.classLoader);
                return;
            }
            if (SELF.equals(pkg.packageName)) {
                XposedHelpers.findAndHookMethod(SELF + ".ModuleActive", pkg.classLoader,
                        "isActive", XC_MethodReplacement.returnConstant(true));
                return;
            }
            if (!pkg.packageName.equals(MEDIA + ".module") && !pkg.packageName.equals(MEDIA)
                    && !pkg.packageName.equals("com.google.android.providers.media.module")) return;
            Class<?> provider = pkg.classLoader.loadClass(MEDIA + ".MediaProvider");
            Class<?> volume = pkg.classLoader.loadClass(MEDIA + ".MediaVolume");
            Method defaults = provider.getDeclaredMethod("ensureDefaultFolders", volume, SQLiteDatabase.class);
            if (defaults.getReturnType() != void.class) throw new NoSuchMethodException("unexpected return type");
            XposedBridge.hookMethod(defaults, new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (externalRoot(p.args[0]) == null) return;
                    p.setResult(null);
                    XposedBridge.log("BlockDirs: skipped public volume defaults");
                }
            });
            XposedBridge.log("BlockDirs: default folder hook installed");
            installThumbnailFilter(provider, volume);
        } catch (Throwable e) {
            XposedBridge.log("BlockDirs: unsupported hook; no filesystem fallback: " + e);
        }
    }

    private static File externalRoot(Object volume) {
        if (volume == null || !Boolean.TRUE.equals(XposedHelpers.callMethod(volume, "isPublicVolume"))) return null;
        File root = (File) XposedHelpers.callMethod(volume, "getPath");
        String name = (String) XposedHelpers.callMethod(volume, "getName");
        return root != null && VolumePolicy.skip(true, name, root.getPath()) ? root : null;
    }

    // ensureThumbnailsValid calls mkdirs(), which can recreate missing media parents.
    // Keep existing parents, and never modify the provider's original list in place.
    private static void installThumbnailFilter(Class<?> provider, Class<?> volume) throws Exception {
        Method method = provider.getDeclaredMethod("getThumbnailDirectories", volume);
        if (method.getReturnType() != List.class) throw new NoSuchMethodException("thumbnail list");
        XposedBridge.hookMethod(method, new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (p.hasThrowable() || !(p.getResult() instanceof List<?>)) return;
                File root = externalRoot(p.args[0]);
                if (root == null) return;
                List<?> paths = (List<?>) p.getResult();
                List<File> kept = new ArrayList<>();
                for (Object item : paths) {
                    if (!(item instanceof File)) return;
                    File dir = (File) item;
                    File parent = dir.getParentFile();
                    if (parent != null && root.equals(parent.getParentFile())
                            && ".thumbnails".equals(dir.getName()) && !parent.exists()) continue;
                    kept.add(dir);
                }
                if (kept.size() != paths.size()) p.setResult(kept);
            }
        });
        XposedBridge.log("BlockDirs: thumbnail filter installed");
    }
}
