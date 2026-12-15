package top.yixiangren.blockdirs;

import android.content.pm.ApplicationInfo;
import de.robv.android.xposed.XSharedPreferences;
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
            if (SELF.equals(pkg.packageName)) {
                XposedHelpers.findAndHookMethod(SELF + ".ModuleActive", pkg.classLoader,
                        "isActive", XC_MethodReplacement.returnConstant(true));
                return;
            }
            FolderRules rules = new FolderRules(new XSharedPreferences(SELF, RuleStore.FILE).getAll());
            if (!pkg.packageName.equals(MEDIA + ".module") && !pkg.packageName.equals(MEDIA)
                    && !pkg.packageName.equals("com.google.android.providers.media.module")) {
                if (rules.apps && pkg.isFirstApplication && pkg.appInfo != null
                        && (pkg.appInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0
                        && !"android".equals(pkg.packageName)) {
                    AppDirectoryHook.install(pkg.packageName, pkg.classLoader);
                }
                return;
            }
            if (!rules.anyMedia()) return;
            Class<?> provider = pkg.classLoader.loadClass(MEDIA + ".MediaProvider");
            Class<?> volume = pkg.classLoader.loadClass(MEDIA + ".MediaVolume");
            Method defaults = provider.getDeclaredMethod("ensureDefaultFolders", volume, SQLiteDatabase.class);
            if (defaults.getReturnType() != void.class) throw new NoSuchMethodException("unexpected return type");
            if (rules.blocksAll()) {
                XposedBridge.hookMethod(defaults, new XC_MethodHook() {
                    @Override protected void beforeHookedMethod(MethodHookParam p) {
                        if (externalRoot(p.args[0]) != null) p.setResult(null);
                    }
                });
            } else {
                installSelectiveFilter(provider, defaults, rules);
            }
            XposedBridge.log("BlockDirs: media policy installed");
            installThumbnailFilter(provider, volume, rules);
        } catch (Throwable e) {
            XposedBridge.log("BlockDirs: unsupported hook; no filesystem fallback: " + e);
        }
    }

    // Only substitute names while this thread initializes a matching external volume.
    // Preserve the original array for primary storage and all unrelated calls.
    private static void installSelectiveFilter(Class<?> provider, Method defaults, FolderRules rules)
            throws ReflectiveOperationException {
        Method names = provider.getDeclaredMethod("getDefaultFolderNames");
        if (names.getReturnType() != String[].class) throw new NoSuchMethodException("folder names");
        ThreadLocal<Boolean> active = new ThreadLocal<>();
        XposedBridge.hookMethod(names, new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (Boolean.TRUE.equals(active.get()) && !p.hasThrowable() && p.getResult() instanceof String[]) {
                    p.setResult(rules.allowed((String[]) p.getResult()));
                }
            }
        });
        XposedBridge.hookMethod(defaults, new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                p.setObjectExtra("blockdirs.outer", Boolean.TRUE.equals(active.get()));
                active.remove();
                if (externalRoot(p.args[0]) != null) active.set(true);
            }
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (Boolean.TRUE.equals(p.getObjectExtra("blockdirs.outer"))) active.set(true);
                else active.remove();
            }
        });
    }

    private static File externalRoot(Object volume) {
        if (volume == null || !Boolean.TRUE.equals(XposedHelpers.callMethod(volume, "isPublicVolume"))) return null;
        File root = (File) XposedHelpers.callMethod(volume, "getPath");
        String name = (String) XposedHelpers.callMethod(volume, "getName");
        return root != null && VolumePolicy.skip(true, name, root.getPath()) ? root : null;
    }

    // ensureThumbnailsValid calls mkdirs(), which can recreate missing media parents.
    // Keep existing parents, and never modify the provider's original list in place.
    private static void installThumbnailFilter(Class<?> provider, Class<?> volume, FolderRules rules) throws Exception {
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
                            && ".thumbnails".equals(dir.getName()) && rules.blocks(parent.getName())
                            && !parent.exists()) continue;
                    kept.add(dir);
                }
                if (kept.size() != paths.size()) p.setResult(kept);
            }
        });
        XposedBridge.log("BlockDirs: thumbnail filter installed");
    }
}
