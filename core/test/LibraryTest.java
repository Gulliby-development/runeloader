package app.wowforever.addons;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The Library rules both apps share: rows, removes and update check results. */
public class LibraryTest {
    static int fails;

    static void eq(String what, Object want, Object got) {
        if (want == null ? got != null : !want.equals(got)) { fails++; System.out.println("FAIL " + what + ": want " + want + ", got " + got); }
        else System.out.println("ok   " + what);
    }

    static void addon(File addons, String folder, String toc) throws Exception {
        File d = new File(addons, folder);
        d.mkdirs();
        Files.write(new File(d, folder + ".toc").toPath(), toc.getBytes(StandardCharsets.UTF_8));
    }

    /** A platform in a temporary folder, with settings in memory. */
    static Platform platform(final File home) {
        final Map<String, Object> m = new HashMap<>();
        final Platform.Prefs prefs = new Platform.Prefs() {
            public String getString(String k, String d) { Object v = m.get(k); return v == null ? d : (String) v; }
            public long getLong(String k, long d) { Object v = m.get(k); return v == null ? d : (Long) v; }
            public int getInt(String k, int d) { Object v = m.get(k); return v == null ? d : (Integer) v; }
            public boolean getBoolean(String k, boolean d) { Object v = m.get(k); return v == null ? d : (Boolean) v; }
            public void putString(String k, String v) { m.put(k, v); }
            public void putLong(String k, long v) { m.put(k, v); }
            public void putInt(String k, int v) { m.put(k, v); }
            public void putBoolean(String k, boolean v) { m.put(k, v); }
            public void remove(String k) { m.remove(k); }
        };
        return new Platform() {
            public File filesDir() { return home; }
            public File cacheDir() { File c = new File(home, "cache"); c.mkdirs(); return c; }
            public Prefs prefs() { return prefs; }
            public List<File> searchRoots() { return new ArrayList<>(); }
        };
    }

    static List<String> names(List<Model.Item> l) {
        List<String> out = new ArrayList<>();
        for (Model.Item it : l) out.add(it.name);
        return out;
    }

    static List<String> keys(List<Model.Entry> l) {
        List<String> out = new ArrayList<>();
        for (Model.Entry e : l) out.add(e.key);
        return out;
    }

    public static void main(String[] a) throws Exception {
        File t = Files.createTempDirectory("library").toFile();
        File game = new File(t, "Game");
        File addons = new File(game, "_forever_/Interface/AddOns");
        addons.mkdirs();
        addon(addons, "Questie", "## Interface: 16001\n## Title: Questie\n## Version: 1.0\n");
        addon(addons, "Questie_Options", "## Interface: 16001\n## Title: Questie Options\n");
        addon(addons, "HandMade", "## Interface: 11500\n## Title: Hand Made\n## Version: 2\n");
        addon(addons, "HandMade_Config", "## Interface: 11500\n## Title: Hand Made Config\n");

        Store store = Store.get(platform(new File(t, "app")));
        store.setGameRoot(game.getAbsolutePath());
        store.load();
        Model.Entry e = new Model.Entry();
        e.source = Model.SRC_GITHUB; e.id = "owner/questie"; e.key = e.source + ":" + e.id;
        e.name = "Questie"; e.version = "1.0";
        e.folders = new ArrayList<>(Arrays.asList("Questie", "Questie_Options"));
        store.put(e);

        List<Model.Installed> rows = Library.scan(store);
        eq("two rows", 2, rows.size());
        Model.Installed managed = rows.get(0), hand = rows.get(1);
        eq("managed first", e, managed.entry);
        eq("managed folders", 2, managed.folders.size());
        eq("main folder first", "Questie", managed.main().folder);
        eq("by hand grouped under its parent", 2, hand.folders.size());
        eq("by hand title", "Hand Made", hand.title);
        eq("by hand is not for Forever", false, hand.compatible);
        eq("remove takes every folder", Arrays.asList("HandMade", "HandMade_Config"), Library.removeFolders(hand));

        Library.applyCheck(e, "1.1", "notes", null);
        eq("newer version is an update", true, e.updateAvailable);
        eq("changelog kept", "notes", e.changelog);
        eq("updates counted", 1, Library.updates(store));
        Library.applyCheck(e, null, null, "offline");
        eq("an error keeps the last result", true, e.updateAvailable);
        eq("error noted", "offline", e.checkError);

        // a rescan makes new entry objects only after a reload; the check result carries over
        List<Model.Installed> again = Library.rows(store, Toc.scan(addons));
        Model.Entry copy = new Model.Entry();
        copy.key = e.key; copy.version = "1.0";
        again.get(0).entry = copy;
        Library.carryOver(rows, again);
        eq("result carried over", "1.1", copy.latest);

        // a ZIP that brings a managed folder takes it away from its entry
        Model.Entry hm = new Model.Entry();
        hm.source = Model.SRC_GITHUB; hm.id = "owner/handmade"; hm.key = hm.source + ":" + hm.id;
        hm.name = "Hand Made"; hm.folders = new ArrayList<>(Arrays.asList("HandMade", "HandMade_Config"));
        store.put(hm);
        File zip = new File(t, "HandMade.zip");
        try (java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(zip))) {
            z.putNextEntry(new java.util.zip.ZipEntry("HandMade/HandMade.toc"));
            z.write("## Interface: 16001\n## Title: Hand Made\n## Version: 3\n".getBytes(StandardCharsets.UTF_8));
            z.closeEntry();
        }
        eq("zip installs its folder", Arrays.asList("HandMade"), Library.installZip(store, zip));
        eq("zip folder leaves the entry", Arrays.asList("HandMade_Config"), store.entry(hm.key).folders);
        store.remove(hm.key);

        Library.remove(store, managed);
        eq("folders deleted", false, new File(addons, "Questie_Options").exists());
        eq("entry forgotten", null, store.entry(e.key));
        eq("others stay", true, new File(addons, "HandMade").isDirectory());

        // a folder the managed addon added later (Polestar_Arcade) joins its row: one row, never two with one key
        Model.Entry qe = new Model.Entry();
        qe.source = Model.SRC_GITHUB; qe.id = "Questie/Questie"; qe.key = qe.source + ":" + qe.id;
        qe.name = "Questie"; qe.version = "1.0"; qe.folders = new ArrayList<>(Arrays.asList("Questie"));
        addon(addons, "Questie", "## Interface: 16001\n## Title: Questie\n## Version: 1.0\n");
        addon(addons, "QuestieDB", "## Interface: 16001\n## Title: QuestieDB\n");
        store.put(qe);
        int withKey = 0;
        Model.Installed qRow = null;
        for (Model.Installed r : Library.scan(store)) {
            String k = r.entry != null ? r.entry.key : r.catalogMatch != null ? r.catalogMatch.key() : null;
            if (qe.key.equalsIgnoreCase(k)) { withKey++; qRow = r; }
        }
        eq("one row per addon key", 1, withKey);
        eq("the new folder joins the managed row", 2, qRow == null ? 0 : qRow.folders.size());
        eq("main folder stays first", "Questie", qRow == null ? null : qRow.main().folder);
        store.remove(qe.key);

        // a package (a repo with module entries) is asked on GitHub even when the index agrees with the install
        Map<String, Model.Item> ix = new HashMap<>();
        for (String id : new String[] {"o/kit", "o/kit#Attune", "o/plain"}) {
            Model.Item it = new Model.Item();
            it.source = Model.SRC_GITHUB; it.id = id; it.version = "1.0.0";
            ix.put(it.key().toLowerCase(), it);
        }
        Model.Entry pe = new Model.Entry();
        pe.source = Model.SRC_GITHUB; pe.version = "1.0.0";
        pe.id = "o/kit"; pe.key = "github:o/kit";
        eq("package core asks GitHub", null, Updater.indexHit(ix, pe));
        pe.id = "o/kit#Attune"; pe.key = "github:o/kit#Attune";
        eq("package module asks GitHub", null, Updater.indexHit(ix, pe));
        pe.id = "o/plain"; pe.key = "github:o/plain";
        eq("plain repo trusts the index", "1.0.0", Updater.indexHit(ix, pe) == null ? null : Updater.indexHit(ix, pe).version);

        // a module installed by byHand that the index has in a newer version
        Model.Installed byHand = new Model.Installed();
        byHand.version = "1.6.2";
        byHand.catalogMatch = new Model.Item();
        byHand.catalogMatch.version = "1.8.0";
        eq("untracked update", "1.8.0", Library.untrackedUpdate(byHand));
        eq("untracked counts as update", "true", String.valueOf(Library.needsUpdate(byHand)));
        byHand.catalogMatch.version = "1.6.2";
        eq("same version is no update", null, Library.untrackedUpdate(byHand));
        Model.Installed pkg = new Model.Installed();
        pkg.version = "1.9.1";
        pkg.catalogMatch = new Model.Item();
        pkg.catalogMatch.version = "1.12.0";
        pkg.modules.add(byHand);
        byHand.catalogMatch.version = "1.8.0";
        eq("package counts core and modules", "2", String.valueOf(Library.updates(java.util.Arrays.asList(pkg))));

        // checking a package row asks about the core and every managed module, not the core alone
        Model.Installed coreRow = new Model.Installed();
        coreRow.entry = new Model.Entry();
        coreRow.entry.source = Model.SRC_GITHUB; coreRow.entry.id = "o/kit"; coreRow.entry.key = "github:o/kit";
        Model.Installed modRow = new Model.Installed();
        modRow.entry = new Model.Entry();
        modRow.entry.source = Model.SRC_GITHUB; modRow.entry.id = "o/kit#DungeonPrep"; modRow.entry.key = "github:o/kit#DungeonPrep";
        coreRow.modules.add(modRow);
        coreRow.modules.add(byHand);
        eq("row check covers modules", Arrays.asList("github:o/kit", "github:o/kit#DungeonPrep"), keys(Library.checkable(coreRow)));
        eq("module row checks itself", Arrays.asList("github:o/kit#DungeonPrep"), keys(Library.checkable(modRow)));

        // a module the package released after the core was installed comes with the core's update
        Model.Entry kit = new Model.Entry();
        kit.source = Model.SRC_GITHUB; kit.id = "o/kit"; kit.key = "github:o/kit"; kit.name = "Kit"; kit.version = "1.0.0";
        store.put(kit);
        Model.Entry att = new Model.Entry();
        att.source = Model.SRC_GITHUB; att.id = "o/kit#Attune"; att.key = "github:o/kit#Attune"; att.name = "Kit-Attune";
        store.put(att);
        List<Model.Item> mods = new ArrayList<>();
        for (String m : new String[] {"Attune", "Farm", "Gone"}) {
            Model.Item it = new Model.Item();
            it.source = Model.SRC_GITHUB; it.id = "o/kit#" + m; it.name = "Kit-" + m;
            mods.add(it);
        }
        eq("names of modules", Arrays.asList("Attune", "Farm", "Gone"), Library.moduleNames(mods));
        eq("without a noted list the installed modules are known", Arrays.asList("Kit-Farm", "Kit-Gone"),
                names(Library.newModules(store, kit, mods)));
        kit.modules = new ArrayList<>(Arrays.asList("Attune", "Gone"));
        eq("a module known at install and removed stays away", Arrays.asList("Kit-Farm"), names(Library.newModules(store, kit, mods)));
        kit.modules.add("farm");
        eq("names match in any case", 0, Library.newModules(store, kit, mods).size());
        store.put(kit);
        Store.get(null).load();
        eq("the noted list is saved", Arrays.asList("Attune", "Gone", "farm"), store.entry(kit.key).modules);
        eq("a module is no package core", 0, Library.newModules(store, att).size());
        store.remove(kit.key);
        store.remove(att.key);

        if (fails > 0) { System.out.println(fails + " failed"); System.exit(1); }
        System.out.println("LibraryTest: ok");
    }
}
