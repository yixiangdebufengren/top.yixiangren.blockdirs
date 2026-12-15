package top.yixiangren.blockdirs;

public class PolicyTest {
    public static void main(String[] args) {
        String root = "/storage/ABCD-1234";
        assert VolumePolicy.skip(true, "e40ef1170ef0e408", "/storage/E40EF1170EF0E408");
        assert !VolumePolicy.skip(false, "e40ef1170ef0e408", "/storage/E40EF1170EF0E408");
        assert VolumePolicy.skip(true, "abcd-1234", root);
        assert VolumePolicy.skip(true, "abcdef01-1234-4567-abcd-0123456789ab", "/storage/abcdef01-1234-4567-abcd-0123456789ab");
        assert !VolumePolicy.skip(false, "abcd-1234", root);
        assert !VolumePolicy.skip(true, "external_primary", root);
        assert !VolumePolicy.skip(true, "abcd-1234", null);
        assert !VolumePolicy.skip(true, null, root);
        for (String path : new String[]{root+"/Android",root+"/MT",root+"/Music",root+"/../ABCD-1234", "/storage/emulated/0", "/storage/self/primary", "/mnt/secure/ABCD-1234", "/storage/AAAA-1111"}) {
            assert !VolumePolicy.skip(true, "abcd-1234", path) : path;
        }
        System.out.println("16 policy checks passed");
    }
}
