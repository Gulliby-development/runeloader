package app.wowforever.addons;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

/** Where addons come from: GitHub releases (found through Index, the catalog or a link) and WoWInterface. */
final class Sources {

    static final String[] FOREVER_FLAVORS = {"forever", "camelot"};
    private static final String[] OTHER_FLAVOR_MARKS = {"classic", "bcc", "tbc", "wrath", "wotlk", "cata", "mists", "vanilla", "titan", "mainline", "retail"};

    static File cacheDir;

    static Model.Release latest(Model.Item item) throws IOException {
        if (Model.SRC_WOWI.equals(item.source)) return Wowi.latest(item.id);
        return GitHub.latest(item.id);
    }

    static Model.Item itemFor(Model.Entry e) {
        Model.Item c = Catalog.byKey(e.key);
        if (c != null) return c;
        // the index item carries the required addons, so an update or reinstall adds any that are missing
        Model.Item ix = Model.SRC_GITHUB.equals(e.source) ? Index.item(e.id) : null;
        if (ix != null && ix.key().equals(e.key)) return ix;
        Model.Item it = new Model.Item();
        it.source = e.source;
        it.id = e.id;
        it.name = e.name;
        it.author = e.author;
        it.iconUrl = e.iconUrl;
        it.pageUrl = e.pageUrl;
        return it;
    }

    // ───────────────────────────── GitHub ─────────────────────────────

    static final class GitHub {

        static String normalize(String input) {
            if (input == null) return null;
            String s = input.trim();
            s = s.replaceFirst("^(?i)https?://", "").replaceFirst("^(?i)www\\.", "");
            if (s.toLowerCase(Locale.ROOT).startsWith("github.com/")) s = s.substring("github.com/".length());
            String[] parts = s.split("/");
            if (parts.length < 2) return null;
            String owner = parts[0].trim();
            String repo = parts[1].trim().replaceFirst("\\.git$", "");
            if (!owner.matches("[A-Za-z0-9_.-]+") || !repo.matches("[A-Za-z0-9_.-]+")) return null;
            return owner + "/" + repo;
        }

        private static Map<String, String> apiHeaders() {
            return Http.headers("Accept", "application/vnd.github+json");
        }

        static String latestTag(String repo) throws IOException {
            String loc = Http.redirectTarget("https://github.com/" + repo + "/releases/latest", null);
            if (loc == null) return null;
            int i = loc.indexOf("/releases/tag/");
            if (i < 0) return null;
            String tag = loc.substring(i + "/releases/tag/".length());
            try { tag = java.net.URLDecoder.decode(tag.replace("+", "%2B"), "UTF-8"); } catch (Exception ignored) {}
            return tag;
        }

        /** @param id owner/repo, or owner/repo#Module for one module of a repo that releases modules separately. */
        static Model.Release latest(String id) throws IOException {
            String repo = Modules.repoOf(id);
            String module = Modules.moduleOf(id);
            String tag = null;
            boolean pinnedTag = false;
            if (module != null) {
                tag = groupTag(repo, module);
                if (tag == null) throw new IOException(Texts.s("err_gh_no_published", id));
                pinnedTag = true;
            } else {
                try { tag = latestTag(repo); } catch (Http.HttpException e) {
                    if (e.code == 404) throw new IOException(Texts.s("err_gh_repo_no_releases", repo));
                }
                if (tag != null && !Modules.group(tag, repoName(repo)).isEmpty()) {
                    String core = groupTag(repo, "");
                    if (core != null) { tag = core; pinnedTag = true; }
                }
            }
            String base = "https://github.com/" + repo + "/releases/" + (tag == null ? "latest/download/" : "download/" + encPath(tag) + "/");
            Json.Obj rj = null;
            try {
                rj = new Json.Obj(Http.get(base + "release.json"));
            } catch (Http.HttpException e) {
                if (e.code != 404) throw e;
            } catch (Json.Error ignored) {
            }
            Model.Release r = new Model.Release();
            if (rj != null) {
                Json.Arr rels = rj.optJSONArray("releases");
                Json.Obj pick = null;
                int bestScore = -1;
                if (rels != null) {
                    for (int i = 0; i < rels.length(); i++) {
                        Json.Obj rel = rels.optJSONObject(i);
                        if (rel == null) continue;
                        Json.Arr meta = rel.optJSONArray("metadata");
                        int score = -1;
                        if (meta != null) for (int j = 0; j < meta.length(); j++) {
                            String fl = meta.optJSONObject(j) == null ? "" : meta.optJSONObject(j).optString("flavor");
                            if (FOREVER_FLAVORS[0].equals(fl)) score = Math.max(score, 2);
                            else if (FOREVER_FLAVORS[1].equals(fl)) score = Math.max(score, 1);
                        }
                        if (score >= 0 && !rel.optBoolean("nolib", false)) score += 10;
                        if (score > bestScore && score >= 0) { bestScore = score; pick = rel; }
                    }
                }
                if (pick == null) throw new IOException(Texts.s("err_gh_no_forever_build", repo));
                r.fileName = pick.optString("filename");
                r.version = pick.optString("version", "");
                if (r.version.isEmpty()) r.version = versionFromFile(r.fileName);
                if (r.version.isEmpty() && tag != null) r.version = tag;
                r.url = base + Http.enc(r.fileName);
                r.changelogUrl = "https://github.com/" + repo + "/releases" + (tag == null ? "/latest" : "/tag/" + encPath(tag));
                return r;
            }
            // No release.json: ask the API for the asset list and pick by name.
            Json.Obj rel;
            try {
                rel = new Json.Obj(Http.get("https://api.github.com/repos/" + repo + "/releases/"
                        + (pinnedTag ? "tags/" + encPath(tag) : "latest"), apiHeaders()));
            } catch (Http.HttpException e) {
                if (e.code == 404) throw new IOException(Texts.s("err_gh_no_published", repo));
                if (e.code == 403 || e.code == 429) throw new IOException(Http.rateLimitText());
                throw e;
            } catch (Json.Error e) {
                throw new IOException(Texts.s("err_gh_unexpected"));
            }
            Json.Arr assets = rel.optJSONArray("assets");
            Json.Obj pick = null;
            boolean guessed = false;
            List<Json.Obj> zips = new ArrayList<>();
            if (assets != null) for (int i = 0; i < assets.length(); i++) {
                Json.Obj a = assets.optJSONObject(i);
                if (a != null && a.optString("name").toLowerCase(Locale.ROOT).endsWith(".zip")
                        && !AssetName.isAppBinary(a.optString("name"))) zips.add(a);
            }
            List<Json.Obj> sure = new ArrayList<>(), plain = new ArrayList<>();
            for (Json.Obj a : zips) {
                String n = a.optString("name").toLowerCase(Locale.ROOT);
                boolean other = false;
                for (String m : OTHER_FLAVOR_MARKS) if (n.contains("-" + m) || n.contains("_" + m)) other = true;
                if (n.contains("forever") || n.contains("camelot")) sure.add(a);
                else if (!other && !n.contains("nolib")) plain.add(a);
            }
            List<Json.Obj> from = sure.isEmpty() ? plain : sure;
            if (!from.isEmpty()) {
                List<String> names = new ArrayList<>();
                for (Json.Obj a : from) names.add(a.optString("name"));
                pick = from.get(AssetName.mainOrFirst(names, module == null ? repoName(repo) : ""));
                guessed = sure.isEmpty();
            }
            String t = rel.optString("tag_name", tag == null ? "" : tag);
            if (pick == null) {
                // Last resort: the source archive of the release (works for repos that are the addon itself).
                r.fileName = repo.substring(repo.indexOf('/') + 1) + "-" + t + ".zip";
                r.url = "https://api.github.com/repos/" + repo + "/zipball/" + Http.enc(t);
                r.headers = apiHeaders();
                r.guessed = true;
            } else {
                r.fileName = pick.optString("name");
                r.url = pick.optString("browser_download_url");
                r.guessed = guessed;
            }
            r.version = t.isEmpty() ? versionFromFile(r.fileName) : t;
            r.changelogUrl = rel.optString("html_url", null);
            return r;
        }

        static String repoName(String repo) {
            return repo.substring(repo.indexOf('/') + 1);
        }

        /** The newest published tag of a release group ("" for the core) of a module repo, or null. */
        static String groupTag(String repo, String group) throws IOException {
            List<String>[] rel = releaseTags(repo);
            List<Boolean> pre = new ArrayList<>();
            for (String p : rel[1]) pre.add("1".equals(p));
            return Modules.tagOf(rel[0], pre, repoName(repo), group);
        }

        private static final int TAG_PAGES = 5;
        private static final long TAG_CACHE_MS = 10 * 60 * 1000L;
        private static final Map<String, Object[]> TAG_CACHE = new HashMap<>();

        /**
         * Tags and prerelease flags ("1"/"0") of every published release, up to 500. A module repo has
         * hundreds of releases, so one page misses groups; the list is kept for ten minutes, so checking
         * every module of a package costs a few API calls, not one per module.
         */
        /** Drops the kept tag list of a repo, or of every repo for null, so the next ask reads GitHub. */
        static void forgetTags(String repo) {
            synchronized (TAG_CACHE) {
                if (repo == null) TAG_CACHE.clear(); else TAG_CACHE.remove(repo.toLowerCase(Locale.ROOT));
            }
        }

        @SuppressWarnings("unchecked")
        static List<String>[] releaseTags(String repo) throws IOException {
            String key = repo.toLowerCase(Locale.ROOT);
            synchronized (TAG_CACHE) {
                Object[] c = TAG_CACHE.get(key);
                if (c != null && System.currentTimeMillis() - (Long) c[0] < TAG_CACHE_MS) return (List<String>[]) c[1];
            }
            List<String> tags = new ArrayList<>(), pre = new ArrayList<>();
            for (int page = 1; page <= TAG_PAGES; page++) {
                Json.Arr rels;
                try {
                    rels = new Json.Arr(Http.get("https://api.github.com/repos/" + repo + "/releases?per_page=100&page=" + page, apiHeaders()));
                } catch (Http.HttpException e) {
                    if (e.code == 403 || e.code == 429) throw new IOException(Http.rateLimitText());
                    throw e;
                } catch (Json.Error e) {
                    throw new IOException(Texts.s("err_gh_unexpected"));
                }
                for (int i = 0; i < rels.length(); i++) {
                    Json.Obj r = rels.optJSONObject(i);
                    if (r == null || r.optBoolean("draft")) continue;
                    tags.add(r.optString("tag_name", ""));
                    pre.add(r.optBoolean("prerelease") ? "1" : "0");
                }
                if (rels.length() < 100) break;
            }
            List<Boolean> flags = new ArrayList<>();
            for (String p : pre) flags.add("1".equals(p));
            flags = Modules.addRefTags(tags, flags, refTags(repo));
            pre = new ArrayList<>();
            for (Boolean f : flags) pre.add(f ? "1" : "0");
            List<String>[] out = new List[]{tags, pre};
            synchronized (TAG_CACHE) { TAG_CACHE.put(key, new Object[]{System.currentTimeMillis(), out}); }
            return out;
        }

        /** Every git tag of a repo (one call, no pages); empty when GitHub does not answer, so the release list alone counts. */
        static List<String> refTags(String repo) {
            List<String> out = new ArrayList<>();
            try {
                Json.Arr refs = new Json.Arr(Http.get("https://api.github.com/repos/" + repo + "/git/matching-refs/tags", apiHeaders()));
                for (int i = 0; i < refs.length(); i++) {
                    Json.Obj r = refs.optJSONObject(i);
                    String ref = r == null ? "" : r.optString("ref", "");
                    if (ref.startsWith("refs/tags/")) out.add(ref.substring("refs/tags/".length()));
                }
            } catch (IOException | Json.Error ignored) {
            }
            return out;
        }

        /** Repository card for a user-entered owner/repo. */
        static Model.Item info(String repo) throws IOException {
            Model.Item it = new Model.Item();
            it.source = Model.SRC_GITHUB;
            it.id = repo;
            it.name = repo.substring(repo.indexOf('/') + 1);
            it.author = repo.substring(0, repo.indexOf('/'));
            it.pageUrl = "https://github.com/" + repo;
            it.iconUrl = "https://github.com/" + it.author + ".png?size=96";
            try {
                Json.Obj o = new Json.Obj(Http.get("https://api.github.com/repos/" + repo, apiHeaders()));
                it.name = o.optString("name", it.name);
                String d = o.optString("description", "");
                it.summary = "null".equals(d) ? "" : d;
                it.downloads = -1;
                it.updated = parseIso(o.optString("pushed_at"));
            } catch (Http.HttpException e) {
                if (e.code == 404) throw new IOException(Texts.s("err_gh_repo_not_found", repo));
                // rate limit: keep the bare card
            } catch (Json.Error ignored) {
            }
            Model.Item c = Catalog.byKey(it.key());
            return c != null ? c : it;
        }
    }

    /** Encodes each segment of a tag such as "bundle/v1.2+3" but keeps the slashes. */
    static String encPath(String tag) {
        String[] parts = tag.split("/");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) { if (i > 0) sb.append('/'); sb.append(Http.enc(parts[i])); }
        return sb.toString();
    }

    static String versionFromFile(String fileName) {
        if (fileName == null) return "";
        String n = fileName.replaceFirst("(?i)\\.zip$", "");
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("v?\\d+(\\.\\d+)+[^\\s]*").matcher(n);
        return m.find() ? m.group() : n;
    }

    // ───────────────────────────── WoWInterface ─────────────────────────────

    static final class Wowi {
        static final String LIST = "https://api.mmoui.com/v3/game/WOW/filelist.json";
        static final String DETAILS = "https://api.mmoui.com/v3/game/WOW/filedetails/";
        private static List<Model.Item> all;
        private static long loadedAt;

        static synchronized List<Model.Item> list(boolean forceRefresh) throws IOException {
            File f = new File(cacheDir, "wowi-filelist.json");
            boolean fresh = f.exists() && System.currentTimeMillis() - f.lastModified() < 24L * 3600 * 1000;
            if (all != null && !forceRefresh && System.currentTimeMillis() - loadedAt < 3600 * 1000) return all;
            if (!fresh || forceRefresh) {
                File tmp = new File(cacheDir, "wowi-filelist.tmp");
                try {
                    Http.download(LIST, null, tmp, null);
                    if (!tmp.renameTo(f)) { Installer.copyRecursive(tmp, f); tmp.delete(); }
                } catch (IOException e) {
                    if (!f.exists()) throw e;
                }
            }
            all = parse(f);
            loadedAt = System.currentTimeMillis();
            return all;
        }

        private static List<Model.Item> parse(File f) throws IOException {
            List<Model.Item> out = new ArrayList<>();
            Json.Reader r = new Json.Reader(new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)));
            try {
                r.beginArray();
                while (r.hasNext()) {
                    Model.Item it = new Model.Item();
                    it.source = Model.SRC_WOWI;
                    r.beginObject();
                    while (r.hasNext()) {
                        String k = r.nextName();
                        if (r.peek() == Json.Token.NULL) { r.skipValue(); continue; }
                        switch (k) {
                            case "UID": it.id = r.nextString(); break;
                            case "UIName": it.name = r.nextString(); break;
                            case "UIAuthorName": it.author = r.nextString(); break;
                            case "UIVersion": it.version = r.nextString(); break;
                            case "UIDate": it.updated = r.nextLong(); break;
                            case "UIFileInfoURL": it.pageUrl = r.nextString(); break;
                            case "UIDownloadTotal": it.downloads = parseLong(r.nextString()); break;
                            case "UIDir":
                                if (r.peek() == Json.Token.BEGIN_ARRAY) {
                                    r.beginArray();
                                    while (r.hasNext()) it.folders.add(r.nextString());
                                    r.endArray();
                                } else r.skipValue();
                                break;
                            case "UICompatibility":
                                if (r.peek() == Json.Token.BEGIN_ARRAY) {
                                    r.beginArray();
                                    while (r.hasNext()) {
                                        if (r.peek() != Json.Token.BEGIN_OBJECT) { r.skipValue(); continue; }
                                        r.beginObject();
                                        while (r.hasNext()) {
                                            String ck = r.nextName();
                                            if ("version".equals(ck) && r.peek() == Json.Token.STRING) {
                                                String v = r.nextString();
                                                if (v.startsWith("1.6")) it.foreverVerified = true;
                                            } else r.skipValue();
                                        }
                                        r.endObject();
                                    }
                                    r.endArray();
                                } else r.skipValue();
                                break;
                            default: r.skipValue();
                        }
                    }
                    r.endObject();
                    if (it.id != null && it.name != null) {
                        it.name = Toc.clean(it.name);
                        if (it.pageUrl == null) it.pageUrl = "https://www.wowinterface.com/downloads/info" + it.id;
                        out.add(it);
                    }
                }
                r.endArray();
            } catch (Json.Error e) {
                throw new IOException(Texts.s("err_wowi_list"));
            } finally {
                r.close();
            }
            Collections.sort(out, (a, b) -> Long.compare(b.downloads, a.downloads));
            return out;
        }

        static List<Model.Item> search(String q, int from, int count) throws IOException {
            List<Model.Item> src = list(false);
            String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
            List<Model.Item> hits = new ArrayList<>();
            List<Model.Item> tail = new ArrayList<>();
            for (Model.Item it : src) {
                if (needle.isEmpty()) { hits.add(it); continue; }
                String n = it.name.toLowerCase(Locale.ROOT);
                if (n.startsWith(needle)) hits.add(it);
                else if (n.contains(needle) || it.author.toLowerCase(Locale.ROOT).contains(needle)) tail.add(it);
                else for (String d : it.folders) if (d.toLowerCase(Locale.ROOT).contains(needle)) { tail.add(it); break; }
            }
            hits.addAll(tail);
            if (from >= hits.size()) return new ArrayList<>();
            return new ArrayList<>(hits.subList(from, Math.min(hits.size(), from + count)));
        }

        static Model.Release latest(String id) throws IOException {
            Json.Obj d;
            try {
                Json.Arr arr = new Json.Arr(Http.get(DETAILS + id + ".json"));
                d = arr.optJSONObject(0);
            } catch (Json.Error e) {
                throw new IOException(Texts.s("err_wowi_unexpected"));
            }
            if (d == null) throw new IOException(Texts.s("err_wowi_not_found"));
            if ("1".equals(d.optString("UIPending"))) throw new IOException(Texts.s("err_wowi_pending"));
            Model.Release r = new Model.Release();
            r.version = d.optString("UIVersion");
            r.fileName = d.optString("UIFileName", "addon.zip");
            r.url = d.optString("UIDownload");
            r.md5 = d.optString("UIMD5", null);
            r.guessed = true;
            if (r.url == null || r.url.isEmpty()) throw new IOException(Texts.s("err_no_download"));
            return r;
        }

        static String description(String id) {
            try {
                Json.Arr arr = new Json.Arr(Http.get(DETAILS + id + ".json"));
                Json.Obj d = arr.optJSONObject(0);
                if (d == null) return null;
                String s = d.optString("UIDescription", "");
                s = s.replaceAll("\\[/?[a-zA-Z*][^\\]]*\\]", "").replaceAll("\\r", "").replaceAll("\\n{3,}", "\n\n").trim();
                return s.length() > 1200 ? s.substring(0, 1200) + "…" : s;
            } catch (Exception e) {
                return null;
            }
        }
    }

    // ───────────────────────────── helpers ─────────────────────────────

    static long parseLong(String s) {
        try { return Long.parseLong(s.trim()); } catch (Exception e) { return -1; }
    }

    static long parseIso(String s) {
        if (s == null || s.isEmpty() || "null".equals(s)) return 0;
        String[] fmts = {"yyyy-MM-dd'T'HH:mm:ss.SSSX", "yyyy-MM-dd'T'HH:mm:ssX", "yyyy-MM-dd'T'HH:mm:ss"};
        for (String f : fmts) {
            try {
                SimpleDateFormat df = new SimpleDateFormat(f, Locale.US);
                df.setTimeZone(TimeZone.getTimeZone("UTC"));
                String in = s;
                if (in.matches(".*\\.\\d{4,}Z$")) in = in.replaceFirst("\\.(\\d{3})\\d+Z$", ".$1Z");
                return df.parse(in).getTime();
            } catch (Exception ignored) {
            }
        }
        return 0;
    }

    static void writeText(File f, String s) throws IOException {
        File tmp = new File(f.getPath() + ".tmp");
        OutputStreamWriter w = new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8);
        try { w.write(s); } finally { w.close(); }
        if (!tmp.renameTo(f)) {
            Installer.copyRecursive(tmp, f);
            tmp.delete();
        }
    }

    static String readText(File f) throws IOException {
        return Http.readAll(new FileInputStream(f));
    }

    private Sources() {}
}
