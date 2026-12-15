package top.yixiangren.blockdirs;

import android.content.Context;
import android.content.SharedPreferences;

final class RuleStore {
    // LSPosed redirects this dedicated file. Never store personal data or credentials here.
    static final String FILE = "folder_rules";

    @SuppressWarnings("deprecation")
    static SharedPreferences open(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_WORLD_READABLE);
    }
}
