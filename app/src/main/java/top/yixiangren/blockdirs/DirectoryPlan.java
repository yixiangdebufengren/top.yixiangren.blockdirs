package top.yixiangren.blockdirs;

import java.io.File;
import java.util.Arrays;
import java.util.Set;
import java.util.function.Predicate;

/** Per-call projection. The platform still initializes all retained paths. */
final class DirectoryPlan {
    final File[] input;
    private final boolean[] skipped;

    private DirectoryPlan(File[] input, boolean[] skipped) {
        this.input = input;
        this.skipped = skipped;
    }

    static DirectoryPlan create(File[] dirs, String pkg, Set<File> roots, Predicate<File> exists) {
        if (dirs == null || dirs.length < 2 || roots.isEmpty() || pkg == null) return null;
        boolean[] skipped = new boolean[dirs.length];
        File[] kept = new File[dirs.length];
        int count = 0;
        for (int i = 0; i < dirs.length; i++) {
            File dir = dirs[i];
            if (dir == null || !dir.isAbsolute()) return null;
            // Index zero is the primary result used by the singular Context APIs.
            if (i > 0 && missingAppRoot(dir, pkg, roots, exists)) skipped[i] = true;
            else kept[count++] = dir;
        }
        return count == dirs.length ? null : new DirectoryPlan(Arrays.copyOf(kept, count), skipped);
    }

    private static boolean missingAppRoot(File dir, String pkg, Set<File> roots, Predicate<File> exists) {
        String path = dir.getPath();
        if (!dir.toPath().normalize().equals(dir.toPath())) return false;
        for (File root : roots) {
            File data = new File(root, "Android/data/" + pkg);
            String files = data + "/files";
            if (path.equals(data + "/cache") || path.equals(files) || path.startsWith(files + "/")) {
                return !exists.test(data);
            }
            if (dir.equals(new File(root, "Android/media/" + pkg))
                    || dir.equals(new File(root, "Android/obb/" + pkg))) return !exists.test(dir);
        }
        return false;
    }

    File[] restore(File[] result) {
        File[] full = new File[skipped.length];
        int j = 0;
        for (int i = 0; i < full.length && j < result.length; i++) {
            if (!skipped[i]) full[i] = result[j++];
        }
        return full;
    }
}
