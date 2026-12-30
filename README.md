<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/wordmark-dark.png">
    <img src="docs/images/wordmark-light.png" alt="Runeloader" width="560">
  </picture>
</p>

<p align="center"><b>Addons for WoW Forever on Android and Windows. Find them, install them, keep them updated.</b></p>

<p align="center">
  <a href="../../releases/latest"><img src="https://img.shields.io/github/v/release/Gulliby-development/runeloader?label=download&color=d9a441&style=for-the-badge" alt="Download the latest release"></a>
  <img src="https://img.shields.io/badge/Android-10%2B-17302d?style=for-the-badge" alt="Android 10 or newer">
  <a href="#on-windows-preview"><img src="https://img.shields.io/badge/Windows-preview-17302d?style=for-the-badge" alt="Windows preview"></a>
  <img src="https://img.shields.io/badge/no%20ads-no%20tracking-17302d?style=for-the-badge" alt="No ads, no tracking">
</p>

<p align="center"><img src="docs/images/promo/promo-hero.jpg" alt="Runeloader on Android: the addon search and your addon list with updates" width="860"></p>

---

Installing addons by hand means zip files, file managers and long folder paths. Runeloader does it for you. Search for an addon, tap **Install**, and it goes into the right folder. When a new version comes out, you update it with one tap.

## Features

- **Search in one place.** Runeloader searches addons built for Forever on GitHub and WoWInterface. About 2,500 addons, no account needed. The most popular come first, or open **Categories** for quests, interface, combat and more.
- **✓ Forever on every confirmed addon.** A green **✓ Forever** tag marks addons whose author publishes a Forever build. Tap **✓ Forever** next to the search box to hide all the others.
- **Gamepad and handheld addons.** The **Gamepad & handheld** category collects addons made for a controller or a handheld. With a controller connected, it comes first.
- **Favorites.** Tap the star on an addon's page to keep it for later. It waits in **Browse**, **Favorites**.
- **See before you install.** Logos, descriptions, screenshots and changelogs for each addon.
- **Know when an addon is over.** If its author stopped it, the addon gets a **Discontinued** tag in **Browse** and **Addons**, and its page shows the addon to use instead.
- **One-tap install.** The app finds the right folder and the right files for you. If an addon needs another addon, Runeloader installs that one too.
- **Addons with many parts stay one addon.** An addon made of a core and modules shows as one package: one tap installs it all. Open the package in your list to remove the modules you do not need. They stay removed, and new ones come with the next update.
- **See what is happening.** Tap **Install** on as many addons as you like: they line up in a queue. Tap the progress card at the bottom to see what runs, what waits and what just finished, or to cancel what waits.
- **Updates.** See which addons are out of date and update them all at once. Something wrong with an addon? Open it in **Addons** and tap **Reinstall** for a clean copy.
- **Updates itself.** When a new Runeloader comes out, the app tells you. Tap **Update**, and Android installs it.
- **Auto-update.** Turn it on in **Settings**, and Runeloader checks for updates in the background, even when the app is closed. It can tell you, or install the updates for you.
- **Your own zips.** Got an addon from somewhere else? Install it from a zip file.
- **Safe.** An addon is replaced only after the new version is fully unpacked, so a broken download never breaks your game.
- **Made for play.** Works in landscape and portrait, by touch or with a gamepad.
- **Your language.** English, German, Spanish, French, Polish, Portuguese, Russian and Chinese.

<p align="center"><img src="docs/images/promo/promo-features.jpg" alt="Find addons, update them, and set up auto-update" width="860"></p>

<details>
<summary><b>More screenshots</b></summary>

| Browse | Categories |
| --- | --- |
| <img src="docs/images/android/browse.jpg" alt="Browse, popular addons" width="400"> | <img src="docs/images/android/categories.jpg" alt="Browse by category" width="400"> |

| Addon details | The install queue |
| --- | --- |
| <img src="docs/images/android/details.jpg" alt="An addon's page" width="400"> | <img src="docs/images/android/queue.jpg" alt="Addons waiting in the queue" width="400"> |

Taken from the app on an Android emulator with a sample game folder.
</details>

## Install

1. **Download** `runeloader-<version>.apk` from the [latest release](../../releases/latest) on your Android device.
2. **Open** the file. If Android asks, allow installs from your browser or file manager.
3. **Start Runeloader** and allow **All files access**. The app needs it to write into the game folder.
4. **Find your game folder.** Tap **Find automatically**, or pick the game folder or its `AddOns` folder.

That's it. Open **Browse**, find an addon and tap **Install**. Restart the game to load it.

> [!NOTE]
> Runeloader needs Android 10 or newer.

### On Windows (preview)

1. **Download** `runeloader-desktop-<version>.msi` from the newest [Runeloader for Windows release](../../releases?q=desktop-v&expanded=true).
2. **Run** it. It installs for your user only. Windows may say the app is not recognized: click **More info**, then **Run anyway**.
3. **Start Runeloader**, click **Find automatically** or **Choose folder**, and pick your game folder.

The Windows app uses the same search and the same install rules: categories and favorites, install, update one addon or everything at once, reinstall, remove, and install from a ZIP file. The queue view, background updates and a tray icon are not there yet. If GitHub says the request limit is reached, add a GitHub token in **Settings** (it needs no permissions).

<p align="center"><img src="docs/images/desktop/library.jpg" alt="Runeloader for Windows: your addons with an update" width="760"></p>

<details>
<summary><b>More pictures of the desktop app</b></summary>

| Browse | Addon details |
| --- | --- |
| <img src="docs/images/desktop/browse.jpg" alt="Browse, popular addons" width="400"> | <img src="docs/images/desktop/details.jpg" alt="Addon details" width="400"> |

| Categories | A package and its modules |
| --- | --- |
| <img src="docs/images/desktop/categories.jpg" alt="Browse by category" width="400"> | <img src="docs/images/desktop/package.jpg" alt="A package opened into its modules" width="400"> |

The same app, started on Linux with a sample game folder.
</details>

## FAQ

<details>
<summary><b>Android says the app is unsafe or blocks the install</b></summary>

Android shows this for every app that does not come from Google Play. Tap **Settings**, turn on **Allow from this source**, and go back. If Play Protect asks, choose **Install anyway**.
</details>

<details>
<summary><b>I can't find my game folder</b></summary>

Pick the game folder: it has a `.build.info` file or an `Interface` folder inside. You can also pick the `AddOns` folder itself, or any folder you like: addons then go straight into it.
</details>

<details>
<summary><b>An addon I want is not in the search</b></summary>

Paste its GitHub link (for example `github.com/Questie/Questie`) into the search box. Runeloader picks the Forever build from the repository's release. Or download the addon zip yourself and install it with **From ZIP**.
</details>

<details>
<summary><b>An addon doesn't show up in the game</b></summary>

Restart the game after you install or update addons. On the character screen, open **AddOns** and check that the addon is turned on. If it still doesn't load, the addon may not support WoW Forever yet.
</details>

<details>
<summary><b>How do I update Runeloader itself?</b></summary>

Runeloader checks for a new version when you open it. When there is one, tap **Update** and confirm the install. You can also check by hand: **Settings**, **About**, **Check for updates**. The first time, Android asks you to allow installs from Runeloader. Your settings and addon list stay.

You can still download the new APK from the [latest release](../../releases/latest) and install it over the old one.
</details>

## For developers

<details>
<summary><b>Where addons come from</b></summary>

| Source | How it works |
| --- | --- |
| GitHub | Releases with a `forever` flavor in `release.json`, found through the nightly [Runeloader index](https://github.com/Gulliby-development/runeloader-index) or added by link. |
| WoWInterface | The public file API. |
| Zip file | Any zip the user picks on the device. |

The app picks the TOC file the same way the game does: `_Forever`, then `_Camelot`, then `_Mainline`, then the base `.toc`.
</details>

<details>
<summary><b>How an install works</b></summary>

1. The zip is unpacked into a temporary folder. Paths that try to leave it (zip slip) are refused.
2. Addon folders are found by their `.toc` files.
3. Each folder is swapped into `AddOns` in one step, so the old version stays until the new one is ready.

Some addons release each part on its own tag (`Core-v1`, `Wheel-v2`). Runeloader treats them as one package: Browse shows the core only, with the number of modules, and installing it installs the core and every module. The list on the **Addons** tab shows the package as one row that opens into its core and modules; each module can be added or removed on its own, and removing the core removes the whole package. Each part installs and updates from the newest release of its own tag, and the core goes first when a module needs it. A module released after the package was installed comes with the core's next update, unless the player removed it before.

Runeloader needs no GitHub account or token. Most lookups read `release.json` through plain github.com links, which do not count against the API limit; the API (60 requests per hour) is used only for repositories without one. Installs always take the asset from GitHub directly, because the index can be a day old.
</details>

<details>
<summary><b>Build from source</b></summary>

You need JDK 17 and the Android SDK (`platforms;android-35`, `build-tools;35.0.0`).

```bash
./gradlew assembleRelease               # build/outputs/apk/release/wow-addons.apk
ANDROID_HOME=~/Android/Sdk ./build.sh   # the same app without Gradle: ./wow-addons.apk
core/test.sh                            # tests of the code shared with the desktop app
```

The desktop app needs JDK 21: `./gradlew -p desktop run`. See [desktop/README.md](desktop/README.md).

Without the release key, both builds are signed with a debug key. [AGENTS.md](AGENTS.md) has the code map, the development workflow and the checks to run.
</details>

---

<p align="center">
  <img src="docs/images/icon.png" alt="" width="56"><br>
  <sub>Runeloader is a fan project. It is not affiliated with Blizzard Entertainment.</sub>
</p>
