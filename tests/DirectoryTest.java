package top.yixiangren.blockdirs;
import java.io.File;
import java.util.Set;

public class DirectoryTest {
    public static void main(String[] args) {
        String pkg = "com.tencent.mm";
        File main = new File("/storage/emulated/0/Android/data/" + pkg + "/cache");
        File usb = new File("/storage/USB_TEST");
        Set<File> roots = Set.of(usb);
        File other = new File("/storage/other/Android/data/" + pkg + "/cache");
        for (String suffix : new String[]{"data/"+pkg+"/cache", "data/"+pkg+"/files/Pictures", "media/"+pkg, "obb/"+pkg}) {
            File target = new File(usb, "Android/" + suffix);
            File[] original = {main, target, other};
            var plan = DirectoryPlan.create(original, pkg, roots, f -> false);
            assert plan != null && plan.input.length == 2 && plan.input[0] == main && plan.input[1] == other;
            File[] restored = plan.restore(new File[]{main, null});
            assert restored.length == 3 && restored[0] == main && restored[1] == null && restored[2] == null;
            assert original[1] == target;
            assert DirectoryPlan.create(original, pkg, roots, f -> true) == null;
            assert DirectoryPlan.create(original, pkg, Set.of(), f -> false) == null;
            assert DirectoryPlan.create(new File[]{target}, pkg, roots, f -> false) == null;
        }
        for (String path : new String[]{"Download", "Android/data/com.tencent.mm2/cache", "Android/data/"+pkg+"/files/../x", "Android/media/another", "Android/data/"+pkg+"/custom"}) {
            assert DirectoryPlan.create(new File[]{main,new File(usb,path)},pkg,roots,f -> false)==null : path;
        }
        System.out.println("App directory plan checks passed");
    }
}
