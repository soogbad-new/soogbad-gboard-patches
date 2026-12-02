# Soogbad Gboard Patches

Extra Gboard patches for use with [Morphe](https://morphe.software), designed to be applied together with
[jasonwu1994/Gboard-patches](https://github.com/jasonwu1994/Gboard-patches).

## ❓ About

- **Auto-Space Before Line Breaks**: Gboard only adds its automatic space after `.` `,` `?` and `!` when nothing
  follows the cursor. This patch also adds it when a line break follows the cursor in multiline fields, so editing
  any line behaves like typing at the end of the text. It follows Gboard's own "Auto-space after punctuation"
  setting and skips numbers such as `3.5` and `1,000`.

These patches carry their own code and do not depend on any other patch source.

### How to use these patches

1. Click the button below, or manually add this repo url to Morphe Manager: https://github.com/soogbad-new/soogbad-gboard-patches

<a href="https://morphe.software/add-source?github=soogbad-new/soogbad-gboard-patches">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

2. To combine them with another Gboard patch source, use **Expert mode** in Morphe Manager. It shows a tab per
   source, and the app is patched with the patches selected in all of them.

## 🩹 Patches list

<!-- PATCHES_START -->
> **[v1.0.0-dev.2](https://github.com/soogbad-new/soogbad-gboard-patches/releases/tag/v1.0.0-dev.2)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`dev`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**1 patch** across **1 app**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | [**Gboard**](PATCHES.md#gboard-comgoogleandroidinputmethodlatin) | 1 | `18.5.4.993608717-release-arm64-v8a` | [`com.google.android.inputmethod.latin`](https://play.google.com/store/apps/details?id=com.google.android.inputmethod.latin) |
<!-- PATCHES_END -->

### 🛠️ Building locally

- Run `./gradlew buildAndroid`
- The built patches .mpp file is found in `patches/build/libs/patches-*.mpp`
- Patch the mpp file using [Morphe-Desktop](https://github.com/MorpheApp/morphe-desktop)
  like any other patch bundle.

See the [Morphe documentation](https://github.com/MorpheApp/morphe-documentation) for more information.

## 📜 License

Soogbad Gboard Patches are licensed under the [GNU General Public License v3.0](LICENSE)
