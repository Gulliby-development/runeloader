package app.wowforever.addons;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Rules on release asset names. The patterns match is_app_binary and main_name in runeloader-index indexer/forever.py. */
final class AssetName {
    private AssetName() {}

    private static final Pattern BINARY = Pattern.compile(
            "(^|[-_. ])(win(dows)?|win64|win32|linux|mac(os)?|osx|darwin|x64|x86(_64)?|amd64|arm64|aarch64|setup|installer|portable|candidate)([-_. ]|$)",
            Pattern.CASE_INSENSITIVE);

    /** True for zips of desktop programs (simulators, launchers) rather than addons. */
    static boolean isAppBinary(String name) {
        return name != null && BINARY.matcher(name.replaceFirst("(?i)\\.zip$", "")).find();
    }

    private static final Pattern NAME_TAIL = Pattern.compile(
            "[-_. +]+([vr]?\\d+[a-z]?|forever|camelot|wow|addons?|current|latest|release|alpha|beta)$");

    /** "Foo-Suite-v1.2.zip" and the repo name "Foo_Suite" give "foosuite": the name without its version tail. */
    static String mainName(String name) {
        String n = name == null ? "" : name.toLowerCase(Locale.ROOT).replaceFirst("\\.zip$", "");
        while (true) {
            String cut = NAME_TAIL.matcher(n).replaceFirst("");
            if (cut.equals(n) || cut.isEmpty()) return n.replaceAll("[-_. +]", "");
            n = cut;
        }
    }

    /** The place of the zip named like the repo, which holds its main addon; the others hold parts of it. Else 0. */
    static int mainOrFirst(List<String> names, String repoName) {
        String want = mainName(repoName);
        if (!want.isEmpty()) for (int i = 0; i < names.size(); i++) if (mainName(names.get(i)).equals(want)) return i;
        return 0;
    }
}
