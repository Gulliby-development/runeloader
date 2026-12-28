package app.wowforever.addons;

import java.util.Arrays;
import java.util.Collections;

/** GitHub asset filter. Run: core/test.sh */
public class AssetNameTest {
    public static void main(String[] a) {
        check(AssetName.isAppBinary("wow-ui-sim-v0.1.39-forever-windows-x86_64.zip"), "windows build of a program");
        check(AssetName.isAppBinary("Launcher-Setup.zip"), "installer");
        check(AssetName.isAppBinary("tool_linux_arm64.zip"), "linux build");
        check(AssetName.isAppBinary("App.macOS.zip"), "mac build");
        check(!AssetName.isAppBinary("Questie-v12.4.0+v1.0.10.zip"), "addon with version");
        check(!AssetName.isAppBinary("Masque-12.1.8.zip"), "plain addon");
        check(!AssetName.isAppBinary("Details-forever.zip"), "forever addon");
        check(!AssetName.isAppBinary("WindowsTweaks-1.0.zip"), "token inside a word");
        check(!AssetName.isAppBinary(null), "no name");
        pick("OneWoW_Suite", 1, "OneWoW-AltTracker-R7.2612.2421.zip", "OneWoW-Suite-R7.2612.2421.zip");
        pick("bajt-fight-assist", 1, "BajtFightAssist_Rogue-0.4.0.zip", "BajtFightAssist-v0.5.1.zip");
        pick("ForeverLens-WoW", 1, "ForeverLens-Offline-1.0.2.zip", "ForeverLens-Addon-1.0.2.zip");
        pick("Kit", 0, "A-1.0.zip", "B-1.0.zip");
        pick("", 0, "A-1.0.zip", "B-1.0.zip");
        check(AssetName.mainOrFirst(Collections.<String>emptyList(), "Kit") == 0, "no zips");
        String[][] main = {{"Foo-Suite-Current.zip", "foosuite"}, {"Foo_Suite", "foosuite"}, {"Foo-1.2.3-beta.zip", "foo"},
                {"Foo-1.2b.zip", "foo"}, {"Forever", "forever"}, {"Foo-Data-1.0.zip", "foodata"}, {null, ""}};
        for (String[] m : main) check(m[1].equals(AssetName.mainName(m[0])), "main name of " + m[0]);
        System.out.println("AssetNameTest: ok");
    }

    private static void pick(String repo, int want, String... names) {
        check(AssetName.mainOrFirst(Arrays.asList(names), repo) == want, "zip of " + repo);
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
