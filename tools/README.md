# Tools and checks

How a change is checked before a release, and how to run each tool. The rules are in [`CLAUDE.md`](../CLAUDE.md), the
architecture and the owner's decisions in [`MEMORY.md`](../MEMORY.md).

```
tools/
├── harness/             JVM test harness: the app's logic against a mock Forge server (G1-G57)
├── rig/                 Robolectric screenshot rig (Compose screens as PNG) and Room migration tests
│   ├── make-rig.sh      builds the rig as a copy of the repository
│   ├── ShotTest.kt      the screens; MigrationTest.kt: database 13 -> 14 on a real SQLite
│   └── rig.gradle.kts.txt   what the rig adds to its copy of app/build.gradle.kts
├── scripts/
│   ├── lintchanged.py   ktlint on the changed lines only
│   └── cmpshots.py      compares two folders of screenshots pixel by pixel
├── splash/              generates the splash drawables: gen_splash.py (the anvil), gen_theme_splash.py (the themes)
├── full-check.sh        everything CI checks, one after another (needs an emulator or a phone)
├── add-install-profile.sh  puts Gradle's install profile into the published APK, before it is signed (CI)
└── sign-apk.sh          signs the published APK with ForgeGen's key (CI)
```

## Environment

- JDK 21, the Android SDK (`export ANDROID_HOME=...` or `sdk.dir` in `local.properties`; compileSdk as
  `app/build.gradle.kts` says), and access to Maven Central and Google's Maven for the first build. The harness needs
  no Android SDK.
- Always the wrapper (`./gradlew`, or `bash gradlew` where the file is not executable), for the harness too.
- **Never run two Gradle builds at once on one machine** (for example the harness and an app build): they compete for
  memory and CPU, and the harness's timing-sensitive tests (pings, queue timings) then fail for no reason.

## Checks before a release, in order

1. **Unit tests:** `./gradlew testDebugUnitTest` (1-3 minutes). `MarkdownTest` checks the CHANGELOG's format,
   `ForgeSettingsManagerConfigTest` that every `AppConfig` field survives a save and load (every field set to a
   non-default value, so a new default needs the test's value changed too).
2. **Lint the changed lines:** `python3 tools/scripts/lintchanged.py` (before committing: it reads the working tree and
   prints only problems on lines it changes, and whole new files).
3. **The JVM harness** (below): the classes a change touches while working, all of it before the release.
4. **The screenshot rig** (below) when a screen changes: shots before and after, compared pixel by pixel, and looked at.
   Run `MigrationTest` whenever the database changes.
5. **The R8 build:** `./gradlew assembleDebug -Pforgegen.publish` builds the APK as published (not debuggable, shrunk
   by R8, about 7 MB). When a change adds Gson data, check its fields survived:
   ```
   unzip -o -q app/build/outputs/apk/debug/app-debug.apk 'classes*.dex' -d /tmp/dex
   for d in /tmp/dex/classes*.dex; do $ANDROID_HOME/build-tools/<version>/dexdump "$d" \
     | awk '/Class descriptor  : .Lcom\/example\/forgegen\/SavedSession;/{f=1} f&&/name          :/{print} f&&/Direct methods/{exit}'; done
   ```
   `MEMORY.md` ("R8 rules") lists the deeper check for risky changes.
6. **Commit and push the work branch.** `ci.yml` runs the harness, the emulator checks and the unit tests with the
   signed publish build side by side (about 7 minutes; it skips pushes that change only `*.md`).
7. **Fast-forward master** once CI is green: `git push origin <branch>:master` (only when master is an ancestor of the
   branch). `release.yml` sees that CI passed this very commit and does not repeat the harness and the emulator checks
   (any other commit on master gets them), tags `v<version>` and publishes `ForgeGen.apk` and `mapping.zip` (about 6
   minutes). Wait for both files at
   `https://api.github.com/repos/xplod24/ForgeGen/releases/tags/v<version>` before telling the owner it is out.

## The JVM harness (`harness/`)

Runs the app's real logic (the managers, the ViewModel, the network layer, the database code) on a plain JVM against
an in-process mock of the Forge server, without an emulator.

- **How it is made:** `src/main/java/android/**` and `androidx/**` are small hand-written stubs of the Android APIs the
  logic uses (Context, SharedPreferences, notifications, JobScheduler, PackageManager, ...); `src/main/kotlin/stubs`
  stubs Room, Lifecycle and a few Compose types. Its Gradle build copies the app's own sources (the app's package,
  `gallery/` and `PromptTags.kt`) and some of its unit tests into `build/app-sources` at every run, so it always tests
  this checkout's code. Compose screens, activities and services are left out: the list is in `build.gradle.kts`.
- **Run:** all of it: `./gradlew -p tools/harness test` (about 4 minutes on four cores); one class:
  `./gradlew -p tools/harness test --tests 'com.example.forgegen.G17_GalleryTest'`. Every test class runs in a fresh
  JVM (`forkEvery = 1`, the managers are process-wide objects), up to four classes at a time (3.13.0): they mostly wait
  (retries, pings), the processor is 70 % idle even so. `-Pforks=1` runs them one by one. Results: `tools/harness/build/test-results/test/*.xml`;
  read failures from there (the console output is long).
- **Two classes need data that is not in the repository** and are skipped without it: `G29_DebugModeTest` needs
  `FORGEGEN_DEBUG_PASSWORD` (the owner's debug password, never written into a file) and `G38_TagSuggestionsTest` needs
  `TAGCOMPLETE_TAGS`, the `tags` folder of the a1111-sd-webui-tagcomplete extension (its `danbooru.csv` and
  `extra-quality-tags.csv`).
- **When the app changes:**
  - a new file with screens, an activity or a service in the app's package: add it to the exclusions in
    `build.gradle.kts` (it shows up as unresolved references when the harness compiles); other files need nothing;
  - a new Android API the logic calls: add it to the stubs (the stub returns what a test needs);
  - a new or changed DAO method: implement it in `FakeDb` (`src/test/kotlin/Support.kt`), which keeps every table
    in maps (for SQL `LIKE` queries it has a small LIKE matcher);
  - behaviour a test pinned down changed on purpose: change the test with it and say so in the commit.
- **Writing a test (`src/test/kotlin/Support.kt`):**
  - `TestApp.start(config = { copy(...) }, custom = { exchange, path, body -> handled }, seed = { settings[...] = ... },
    prepare = { /* files in cacheDir, rows in TestApp.db */ })` builds a `FakeApp` (temporary folders), a `FakeDb`, a
    `MockForge` and the real `ForgeViewModel`, and waits until the app reports "Ready".
  - `MockForge` answers Forge's API (`/sdapi/v1/...`: models, samplers, progress, memory, txt2img with real PNGs
    carrying generation data) and records every request (`calls(path)`); `generationMs`, `txt2imgStatus` and
    `custom` shape its answers. GitHub's API points at it too (no release unless a test serves one: G34, G35).
    `MockIib` (G17) and `MockIibFiles` (G43) imitate Infinite Image Browsing.
  - `onMain { }` runs on the stand-in main thread, `awaitUntil("what") { condition }` waits up to 10 s.

## The emulator checks (`app/src/androidTest`)

Compose tests of the production screens on a real Android, run by `.github/workflows/ui-checks.yml` in CI. Their
screenshots are the workflow's `ui-screenshots` artifact. `OwnCertificateDeviceTest` needs its test CA installed as a
user's; the workflow does that on its rooted emulator, elsewhere the test is skipped.

## The screenshot rig (`rig/`)

Robolectric draws the real Compose screens on the JVM, and `ShotTest` saves each as a PNG.

- **Build it:** `bash tools/rig/make-rig.sh /tmp/forgegen-rig /tmp/shots`. It copies this repository (without `.git`,
  `tools/` and builds), replaces the unit tests with `ShotTest.kt` and `MigrationTest.kt`, and appends
  `rig.gradle.kts.txt` (Robolectric, Compose UI test, the screenshot folder) to the copy's `app/build.gradle.kts`.
  The repository itself is never changed. Run the script again whenever the app's code changes.
- **Run:** `cd /tmp/forgegen-rig && bash gradlew :app:testDebugUnitTest --tests 'com.example.forgegen.ShotTest.z*'`
  (one group) or `--tests 'com.example.forgegen.MigrationTest'`.
- **Before and after:** build the rig at the old commit and save its shots to one folder, then at the new commit to
  another, and run `python3 tools/scripts/cmpshots.py <before> <after>`: unchanged screens must be identical, the
  changed ones are then looked at (crop and view them).
- **Names:** the letters roughly follow the releases (`o*`/`p*` 3.0.0, `q*`/`r*` 3.0.0-4, `s*`/`t*` 3.0.1-3.1.0,
  `u*`/`v*` 3.2.0-3.3.0, `x*` the themes of 3.13.0, `y1_*` the curtains of 3.14.0
  frame by frame (`ENTRANCE_FRAMES=30` for a film), `k*`/`l*`/`f*` 3.4-3.5, `z0`-`z9` the settings pages after the 3.6.1 split, `z10`/`z11` the
  gallery's tag search). Add a test for each new screen or state.
- **Tips:** a click needs `compose.onNode(...).performClick()` then `compose.mainClock.autoAdvance = true;
  compose.waitForIdle()` before `save(...)`, or the shot shows the screen before the click. The rig's copy keeps its own
  version, and the app's start asks the real GitHub, so screens can show an "Update Available" card when a newer
  release is out: that difference is expected.

## Things that went wrong before (and how to avoid them)

- `pkill -f "<pattern>"` also matched the shell running it and killed the command itself: stop background work
  through the tool that started it, or by process id.
- The harness's start once reached the real GitHub (a newer release posted a notification that a test did not
  expect); it now points GitHub at the mock (`TestApp.start`). Tests that reach the network turn red when the world
  changes.
- A state worked out in the background (`combine(...).stateIn(...)`) passes through values in between: G50 waited for
  "a suggestion" and once read the one for four jobs instead of five. Wait for the value the test is about.
- A scenario must wait for the end of what it started: G35's fourth one left an install running that wrote its flag
  into the fifth (found when the classes began to run side by side).
- An emulator test that fails without a reason, with "waiting for device" in the log, means that the emulator itself
  died, not the app. CI therefore uses the SwANGLE renderer (see `ui-checks.yml`); do the same locally
  (`emulator -gpu swangle_indirect`).
- The rig's `o7_server_dialog` does not render (Compose never gets idle there); it was so before 3.7.0 too. Its text is
  covered by `OwnCertificateTest`, look at the dialog on a phone.
- Room `@Query` strings in Kotlin: `ESCAPE '\\'` in the source is one backslash in SQL; don't double it again.
- A test that counts on a default value breaks when the default changes on purpose (3.6.1 `autoInstallUpdates`):
  change the test's value, not the default.
- A release went to master without CI on its work branch, and its check on an emulator came after it was out (3.11.1).
  Work branch first, always.
- Visual changes were never released without looking at the shots; behaviour changes never without a harness
  scenario that shows them.
