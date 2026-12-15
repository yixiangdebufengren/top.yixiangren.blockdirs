package top.yixiangren.blockdirs;
import java.util.*;
public class FolderTest {
    public static void main(String[] args) {
        FolderRules defaults = new FolderRules(Map.of());
        assert !defaults.apps && defaults.blocksAll();
        String[] names = {"Music", "DCIM", "OEM"};
        FolderRules mixed = new FolderRules(Map.of("Music", false, FolderRules.APPS, true));
        assert mixed.apps && !mixed.blocksAll();
        assert Arrays.equals(mixed.allowed(names), new String[]{"Music", "OEM"});
        assert names[1].equals("DCIM") && mixed.blocks("dcim") && !mixed.blocks("Music");
        Map<String,Boolean> off = new HashMap<>();
        for(String name: FolderRules.NAMES) off.put(name, false);
        assert !new FolderRules(off).anyMedia();
        assert !new FolderRules(Map.of(FolderRules.APPS,"true")).apps;
        System.out.println("Folder settings checks passed");
    }
}
