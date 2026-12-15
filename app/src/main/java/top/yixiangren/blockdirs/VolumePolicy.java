package top.yixiangren.blockdirs;

import java.util.regex.Pattern;

final class VolumePolicy {
    private static final Pattern UUID = Pattern.compile(
            "(?i)(?:[0-9a-f]{16}|[0-9a-f]{4}-[0-9a-f]{4}|[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12})");

    private VolumePolicy() {}

    static boolean skip(boolean isPublic, String name, String root) {
        return isPublic && name != null && UUID.matcher(name).matches()
                && root != null && root.startsWith("/storage/")
                && name.equalsIgnoreCase(root.substring("/storage/".length()));
    }
}
