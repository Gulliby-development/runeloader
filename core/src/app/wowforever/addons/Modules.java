package app.wowforever.addons;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Repos that release each module on its own tag (Core-v0.12.0, Wheel-v0.10.0, ...). The index lists
 * the core as owner/repo and each module as owner/repo#Module; each installs the newest published
 * release of its own group. Same rules as runeloader-index (indexer/forever.py, module_groups).
 */
final class Modules {

    private static final Pattern TAG = Pattern.compile("^([A-Za-z][A-Za-z0-9_]*)-v?\\d.*");
    /** Tag prefixes that mark a release channel, not a module ("release-1.2", "build-7"). */
    static final Set<String> NOT_MODULES = new HashSet<>(Arrays.asList("release", "build", "beta", "alpha", "rc",
            "nightly", "version", "ver", "dev", "test", "pre", "prerelease", "hotfix", "patch", "snapshot", "stable",
            "latest", "tag", "forever"));

    /** "Wheel-v0.10.0" gives "Wheel"; a plain "v1.2", "bundle/v1" or "release-1.2" gives null. */
    static String of(String tag) {
        if (tag == null) return null;
        Matcher m = TAG.matcher(tag);
        return m.matches() && !NOT_MODULES.contains(m.group(1).toLowerCase(Locale.ROOT)) ? m.group(1) : null;
    }

    static boolean isCore(String module, String repoName) {
        String m = module == null ? "" : module.toLowerCase(Locale.ROOT);
        return m.equals("core") || m.equals(repoName == null ? "" : repoName.toLowerCase(Locale.ROOT));
    }

    /** The group a release tag belongs to: "" for the core (plain "v1.2", "Core-v1", "<Repo>-v1"), else the module. */
    static String group(String tag, String repoName) {
        String m = of(tag);
        return m == null || isCore(m, repoName) ? "" : m;
    }

    /**
     * The newest published tag of a group ("" for the core), or null when the repo does not release by
     * module (fewer than two groups) or that group has no published release. "Newest" is the highest
     * version: GitHub does not list releases in version order (Core-v1.9.1 can come before Core-v1.12.0).
     * Equal versions keep the earlier tag.
     */
    static String tagOf(List<String> tags, List<Boolean> prerelease, String repoName, String group) {
        Set<String> groups = new HashSet<>();
        for (String t : tags) groups.add(group(t, repoName).toLowerCase(Locale.ROOT));
        if (groups.size() < 2) return null;
        String want = group == null ? "" : group.toLowerCase(Locale.ROOT);
        String best = null;
        for (int i = 0; i < tags.size(); i++) {
            String t = tags.get(i);
            if (Boolean.TRUE.equals(prerelease.get(i)) || !group(t, repoName).toLowerCase(Locale.ROOT).equals(want)) continue;
            if (best == null || AppVersion.compare(versionOf(t), versionOf(best)) > 0) best = t;
        }
        return best;
    }

    /**
     * The module groups (not the core) that have a published release, in the case their tags use, in
     * tag order; empty when the repo does not release by module.
     */
    static List<String> groups(List<String> tags, List<Boolean> prerelease, String repoName) {
        List<String> out = new ArrayList<>();
        Set<String> seen = new HashSet<>(), all = new HashSet<>();
        for (String t : tags) all.add(group(t, repoName).toLowerCase(Locale.ROOT));
        if (all.size() < 2) return out;
        for (int i = 0; i < tags.size(); i++) {
            String g = group(tags.get(i), repoName);
            if (g.isEmpty() || Boolean.TRUE.equals(prerelease.get(i)) || !seen.add(g.toLowerCase(Locale.ROOT))) continue;
            out.add(g);
        }
        return out;
    }

    /**
     * Adds to the release list (tags and prerelease flags, newest releases may be missing: GitHub's list of a
     * repo with a thousand releases lags behind by an hour and more, and comes in no date order) the git tags
     * it lacks, read from refs/tags, which are always current. Such a tag counts as a published release.
     */
    static List<Boolean> addRefTags(List<String> tags, List<Boolean> prerelease, List<String> refTags) {
        Set<String> seen = new HashSet<>(tags);
        List<Boolean> pre = new ArrayList<>(prerelease);
        for (String t : refTags) {
            if (t == null || t.isEmpty() || !seen.add(t)) continue;
            tags.add(t);
            pre.add(false);
        }
        return pre;
    }

    /** The version part of a release tag: "Wheel-v0.10.0" gives "v0.10.0", a plain "v1.2" stays. */
    static String versionOf(String tag) {
        if (tag == null) return null;
        String m = of(tag);
        return m == null ? tag : tag.substring(m.length() + 1);
    }

    static String coreTag(List<String> tags, List<Boolean> prerelease, String repoName) {
        return tagOf(tags, prerelease, repoName, "");
    }

    /** "owner/repo#Wheel" gives "owner/repo"; an id without a module is returned as is. */
    static String repoOf(String id) {
        if (id == null) return null;
        int i = id.indexOf('#');
        return i < 0 ? id : id.substring(0, i);
    }

    /** "owner/repo#Wheel" gives "Wheel"; null without a module. */
    static String moduleOf(String id) {
        int i = id == null ? -1 : id.indexOf('#');
        return i < 0 || i == id.length() - 1 ? null : id.substring(i + 1);
    }

    /** The app id of an index entry: owner/repo, plus #Module for a module entry with a safe name. */
    static String id(String repo, String module) {
        return module == null || !module.matches("[A-Za-z][A-Za-z0-9_]*") ? repo : repo + "#" + module;
    }

    private Modules() {}
}
