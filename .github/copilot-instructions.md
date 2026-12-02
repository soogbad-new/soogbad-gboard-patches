# Copilot instructions

Standalone [Morphe](https://morphe.software) patch source for Gboard (`com.google.android.inputmethod.latin`), built from
the [Morphe patches template](https://github.com/MorpheApp/morphe-patches-template). Users apply it in Morphe Manager's
Expert mode **together with** [jasonwu1994/Gboard-patches](https://github.com/jasonwu1994/Gboard-patches) in one patch run.

## Coexisting with the other Gboard source

- Never depend on, call into, or copy class names from `dev.jason.gboardpatches.*`. All code lives under `app.soogbad.gboard`
  (patches in `patches/`, runtime code in the `extensions/extension` module, injected with `extendWith`).
- Both sources hook some of the same Gboard methods (for example the keyboard service's `onUpdateSelection` and its soft-key
  event entry). Hooks must be read-only observers inserted at a fixed point, and must not change registers or control flow
  that the other source relies on.
- `COMPATIBILITY_GBOARD` in `patches/src/main/kotlin/app/soogbad/gboard/patches/shared/Constants.kt` mirrors the other
  source's package name, APK file type and signatures so Morphe Manager asks for the same original APK. Keep it in sync when
  the other source moves to a new Gboard version, and add each version you have verified as a non-experimental `AppTarget`.

## Finding Gboard code

- Gboard is obfuscated and class/method names change with every release. Never hard-code obfuscated names such as `phr`,
  `dG`, `ohe` or `yxf`. Find methods with fingerprints that use stable anchors: plain strings (trace labels, log messages),
  un-obfuscated classes such as `com.google.android.keyboard.client.delight5.Decoder`, Android framework overrides, and
  structural shapes (for example "the class holding both a `SoftKeyDef` and a `KeyEvent` field").
- A lookup that could match more than one method must require exactly one match and throw a `PatchException` otherwise;
  never take the first match.
- Extension code that needs Gboard fields resolves them by shape with reflection (see `SoftKeyEventReader`), and throws when
  a shape is missing or ambiguous.
- Extension entry points called from Gboard must never throw. Catch `Throwable`, and on failure switch the feature off for
  the rest of the process instead of retrying on every call.
- Extension code is Java, built with min SDK 23, so it must only use Android APIs available on API 23. (`checkAndroidApi`
  separately checks the patches module against API 26.)

## Building and testing

Local builds need a GitHub token with `read:packages` in `~/.gradle/gradle.properties` (`gpr.user`, `gpr.key`).

```sh
./gradlew :patches:buildAndroid                       # builds patches/build/libs/patches-*.mpp
./gradlew :extensions:extension:testDebugUnitTest     # extension unit tests (JUnit 4)
```

Before releasing hook changes, patch a real Gboard APK with both sources using the
[Morphe Desktop](https://github.com/MorpheApp/morphe-desktop/releases/latest) CLI, then confirm every patch applied and the
injected calls landed in the intended methods (for example with `dexdump -d` on the patched APK):

```sh
java -jar morphe-desktop-*-all.jar patch \
  --patches=<jasonwu1994 patches-*.mpp> \
  --patches=patches/build/libs/patches-*.mpp \
  -o gboard-patched.apk <gboard>.apkm
```

Do not commit APKs, decompiled sources or patched output.

## Branches, commits and releases

- Work on `dev`. Releases are created only by `.github/workflows/release.yml` (semantic-release); never create releases,
  tags or version bumps by hand.
- Commit messages are semantic: `feat:` and `fix:` publish a new pre-release from `dev`, `chore:` does not release.
- A push to `dev` opens (or updates) the `dev` → `main` PR. Merging it (merge commit, never squash) publishes the stable release.
- Never edit generated files by hand: `patches-bundle.json`, `patches-list.json`, `CHANGELOG.md`, `PATCHES.md`, and the
  section of `README.md` between `PATCHES_START` and `PATCHES_END`. Never force push release commits.

## Code style

- Comment only what the code cannot say (a non-obvious reason, constraint or side effect), in a single line.
- Do not add helper functions or fields for one-line logic; inline it where it is used.
