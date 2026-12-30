# Pictures of the app

The pictures in `docs/images/` are real screens of the app with real addons from the live index and a sample game folder. Take them again when a screen on them looks different.

## Android

1. In the Actions tab start **README shots** on your branch. It builds the app, runs `scripts/readme-shots.sh` on an emulator and pushes the raw shots to the branch `readme-shots` (folder `shots/`).
2. Get them: `git fetch origin readme-shots && git archive FETCH_HEAD shots | tar x -C <folder>`.
3. Look at each one. A failed download on the emulator can leave a message over the app; then run the workflow again.
4. `python3 scripts/promo.py <folder>/shots` (needs Pillow) writes `docs/images/android/*.jpg` and the two pictures in `docs/images/promo/`.
5. Delete the branch `readme-shots`.

The script marks two installed addons as one version older, so the list has updates to show.

With an emulator of your own: `scripts/readme-shots.sh <debug apk> <folder>`. It refuses a real device, because it writes a sample game folder.

A new screen in `README.md` gets its `shot` line in `readme-shots.sh` and its name in `promo.py`.

## Desktop

The pictures in `docs/images/desktop/` are taken by hand: start `./gradlew -p desktop run` with a sample game folder (an empty `World of Warcraft/_forever_/Interface/AddOns`), install a few addons and capture the window. Save them as JPEG under the same names.

Check that no picture shows a real name, an account or the path of a real computer.
