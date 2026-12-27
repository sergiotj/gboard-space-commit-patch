# Gboard Space Commit Patch

A [Morphe](https://morphe.software) patch for Gboard that makes the spacebar work like SwiftKey's:
pressing space commits the middle suggestion, instead of Gboard only autocorrecting when it is
very confident.

It is meant to be used together with [jasonwu1994/Gboard-patches](https://github.com/jasonwu1994/Gboard-patches):
add both sources to Morphe Manager and pick patches from both in the same patching run.

### How to use

Click the button below, or add this repo url to Morphe Manager as a patch source:
https://github.com/sergiotj/gboard-space-commit-patch

<a href="https://morphe.software/add-source?github=sergiotj/gboard-space-commit-patch">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

## Patches

### Space commits suggestion

When you press space while typing a word, the best suggestion (the middle one) is committed, just
as if you had tapped it. Next-word predictions shown after a finished word are never committed by
space, so space still types a plain space there.

- Turn it on or off any time in Gboard **Settings → Text correction → Space commits suggestion**.
  The change applies straight away, no need to repatch.
- Tested on Gboard `18.8.3.1022711984` (arm64-v8a).
- Finds Gboard code by its structure and by strings that survive obfuscation, not by obfuscated
  names, so it should keep working on newer Gboard versions without updates. If a future Gboard
  changes too much, this patch fails to apply on its own and the other patches still apply.

## Patch list

<!-- PATCHES_START -->
> **[v1.2.0](https://github.com/sergiotj/gboard-space-commit-patch/releases/tag/v1.2.0)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`main`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**2 patches** across **1 app**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | [**Gboard**](PATCHES.md#gboard-comgoogleandroidinputmethodlatin) | 2 | `18.8.3.1022711984-release-arm64-v8a` | [`com.google.android.inputmethod.latin`](https://play.google.com/store/apps/details?id=com.google.android.inputmethod.latin) |
<!-- PATCHES_END -->

## How it works

Gboard's `LatinIme` key handler already commits a "held" suggestion when a separator key is
pressed. On space, this patch holds the first suggestion of kind `RECOMMENDATION` from Gboard's
`SuggestionCandidateSupplier` (if nothing is held yet), and Gboard's own code commits it.

## Building

```
./gradlew :patches:buildAndroid
```

The bundle is written to `patches/build/libs/patches-<version>.mpp`. Pushing a `feat:` or `fix:`
commit to `main` makes GitHub Actions publish a release and update `patches-bundle.json`.

## License

GPLv3, based on the [Morphe patches template](https://github.com/MorpheApp/morphe-patches-template).
