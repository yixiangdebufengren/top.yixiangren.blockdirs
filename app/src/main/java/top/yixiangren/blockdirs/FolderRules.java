package top.yixiangren.blockdirs;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class FolderRules {
    static final String APPS = "block_app_init";
    static final String[] NAMES = {"Alarms", "Audiobooks", "DCIM", "Documents", "Download",
            "Movies", "Music", "Notifications", "Pictures", "Podcasts", "Recordings", "Ringtones"};
    final boolean apps;
    private final Set<String> blocked = new HashSet<>();

    FolderRules(Map<String, ?> prefs) {
        apps = Boolean.TRUE.equals(prefs.get(APPS));
        for (String name : NAMES) {
            if (!Boolean.FALSE.equals(prefs.get(name))) blocked.add(name.toLowerCase(Locale.ROOT));
        }
    }

    boolean anyMedia() { return !blocked.isEmpty(); }
    boolean blocksAll() { return blocked.size() == NAMES.length; }
    boolean blocks(String name) { return name != null && blocked.contains(name.toLowerCase(Locale.ROOT)); }

    String[] allowed(String[] names) {
        ArrayList<String> kept = new ArrayList<>();
        for (String name : names) if (!blocks(name)) kept.add(name);
        return kept.toArray(new String[0]);
    }
}
