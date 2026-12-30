---
name: zapstore-release
description: Release RecorderApp's FOSS variant (`com.eva.recorderapp`) to Zapstore via zsp and Amber. Use when bumping versionCode/versionName for the FOSS release, cutting the vX.Y.Z GitHub release that Zapstore reads, writing CHANGELOG or Fastlane metadata, editing zapstore.yaml, publishing with zsp/Amber, or checking a Zapstore listing. Covers FOSS/Play flavor separation, signing verification, Zapstore ownership proof, and troubleshooting. Do not use for Play Store releases or other stores.
---

# RecorderApp Zapstore release

This skill covers only the **FOSS variant** (`com.eva.recorderapp`) and its **Zapstore** listing.
Play Store releases get their own skill later. F-Droid is intentionally skipped.

## Ground rules

- **FOSS only.** `com.eva.recorderapp` is the FOSS build. The Play flavor is
  `com.eva.recorderapp.play` and must never be published to Zapstore or attached to the GitHub
  release that Zapstore reads.
- **Ask before externally visible steps** (pushing, tagging, creating GitHub releases, `zsp publish`,
  listing edits) and **do not commit until asked**.
- **Never expose secrets:** keystore passwords, `nsec`, or `bunker://` URIs must not be printed,
  pasted in chat, committed, or passed to an agent. `.env` is not currently in `.gitignore` — prefer
  an owner-only env file outside the repo or add `.env` to `.gitignore` first.
- **Release only from `main`** after the release work is merged, with the version bump, changelog,
  and metadata in the tagged commit. Confirm the branch before doing anything; a previous release was
  prepared on the wrong branch and had to be reverted (including tag and GitHub Release).
- Keep one release keystore forever. Update compatibility depends on the same package ID and signing
  certificate.

## Fixed facts

| Item                 | Value                                                                                                                                     |
|----------------------|-------------------------------------------------------------------------------------------------------------------------------------------|
| App ID (FOSS)        | `com.eva.recorderapp`                                                                                                                     |
| App ID (Play)        | `com.eva.recorderapp.play`                                                                                                                |
| Release cert SHA-256 | `568fd45766e7e881f21ab82e4753eca5fc614d6f8eefeedf8f10a368c0e3d75d`                                                                        |
| Signing config       | `app/build.gradle.kts` -> `app/keystore.properties` (gitignored) or env `STORE_FILE_NAME`, `KEY_ALIAS`, `KEY_PASSWORD`, `STORE_PASSWORD`  |
| GitHub repo          | https://github.com/tuuhin/RecorderApp                                                                                                     |
| Docs / privacy       | https://tuuhin.github.io/RecorderApp/ and `/privacy.html` (deployed from `main`)                                                          |
| Fastlane metadata    | `fastlane/metadata/android/en-US/`                                                                                                        |
| In-app changelog     | `feature/app_metadata/.../models/ChangelogUIModel.kt`                                                                                     |
| Zapstore page        | https://zapstore.dev/apps/com.eva.recorderapp (live since 1.6.2)                                                                          |
| Zapstore proof owner | `npub1gwjxmue35rqvtm3qvmt3kl5ep42yzqqwpj48p0esmcncm85kzhxqyfctjx` (expires `2028-12-28`)                                                  |
| `zapstore.yaml`      | `repository`, `match: 'foss.*\.apk$'`, `release_notes: CHANGELOG.md`, `license: GPL-3.0-or-later`, `metadata_sources: [fastlane, github]` |

## Version bump checklist

1. `app/build.gradle.kts`: increment `versionCode` and set `versionName` (e.g. `22` / `1.6.2`).
2. `CHANGELOG.md`: new `## [x.y.z] - YYYY-MM-DD` section (Keep a Changelog format; zsp extracts
   release notes from it).
3. `feature/app_metadata/.../ChangelogUIModel.kt`: add headline entries and set
   `currentData = ChangelogUIModel(new = vXYZ, previous = vPrevious)`.
4. Update `README.md` "What's New" if appropriate. Keep `fastlane` metadata current because
   `zapstore.yaml` lists it as a metadata source: short description < 80 chars with no trailing dot;
   icon 512x512; up to 8 screenshots.
5. Merge to `main` (CI and docs deploy only run on `main`), then tag `vX.Y.Z` on the release commit.

## Build and verify

```bash
git status -sb                      # confirm branch and clean tree
./gradlew :app:assembleFossRelease test
```

Verify the signed FOSS artifact before publishing:

```bash
APK=app/build/outputs/apk/foss/release/app-foss-release.apk
zsp utils extract-apk "$APK"        # package, versionName/Code, cert hash, ABIs
shasum -a 256 "$APK"
```

Expected: package `com.eva.recorderapp`, cert `568fd457...`, `arm64-v8a` present, version matches
the tag. The release build is signed when the keystore config is present; otherwise it is unsigned.

Run the FOSS guard locally for the **release** artifact too (CI only scans debug):

```bash
./gradlew :app:dependencies --configuration fossReleaseRuntimeClasspath --console=plain \
  | grep -E 'com\.google\.android\.gms|play-services|firebase|crashlytics|ui-text-google-fonts|telemetrydeck|sh\.measure|posthog' \
  && echo "FAIL: forbidden FOSS dependency" || echo "FOSS deps clean"
```

Confirm merged manifest `fossRelease` and unzipped FOSS APK contain no `telemetrydeck`, `measure`,
`posthog`, `MsrBugReportActivity`, or `core/secrets` references. Also verify 16 KB ELF alignment on
`arm64-v8a` `.so` files (armeabi-v7a stays 4 KB) and `zipalign -c -P 16 4 "$APK"`.

## GitHub Release (Zapstore source)

- Zapstore reads GitHub Releases via `zapstore.yaml`. Create a normal (non-draft, non-prerelease)
  `vX.Y.Z` release and attach **one signed universal FOSS APK** directly as an asset, plus optional
  `.sha256`.
- Current v1.6.2 asset is `app-foss-release.apk`. Keep asset naming consistent across releases so it
  matches `foss.*\.apk$` in `zapstore.yaml`.
- Never attach `.aab`, debug APKs, or the Play APK. Include the `CHANGELOG.md` section in the release
  body.
- The relay normally auto-publishes new GitHub releases from the active proof; manual `zsp publish`
  is only needed for listing changes or renewal.

## Zapstore

One-time setup already done:

- `brew install zapstore/tap/zsp` (currently `zsp v2.2.0`).
- Nostr identity in **Amber** (Android) with account backup saved; a bunker connection named `zsp`
  exists in Amber. **Keep Amber and the Nostr key backed up** — it controls the Zapstore listing.
  Claim expires `2028-12-28`; renew via `zsp` later with the keystore + Amber.
- `zsp` wizard run in repo root, pointed at `https://github.com/tuuhin/RecorderApp`; it used the
  release keystore to sign the NIP-C1 ownership proof linking cert `568fd457...` to the Nostr key.
  Amber was used as the NIP-46 signer (`SIGN_WITH=bunker://...`, never in Git).

Publishing a new release manually (only needed for listing changes/renewal; the relay normally
publishes new GitHub releases automatically from the active proof):

1. Unlock the phone and open Amber; keep battery optimization disabled for Amber.
2. Export the saved `SIGN_WITH` bunker URI locally (owner-only file outside repo or shell env).
   Create a fresh Amber bunker connection if the old one was lost/revoked:
   Amber → Applications → Connect app → Add a nsecbunker → name `zsp` -> Create -> copy URI.
3. Run in repo root:

```bash
zsp                 # interactive wizard / claim / listing edits
zsp publish         # non-interactive publish from zapstore.yaml (needs SIGN_WITH)
zsp check           # read-only: listed?, proof, published versionCode, next step
```

4. If `zsp` seems hung after approving the browser preview: it is waiting on Amber to approve
   NIP-46 signing requests. Unlock the phone, open Amber, check notifications/Incoming requests, and
   approve. This was the exact hang hit during first publish.
5. Output `Release pending: <id>` means the relay accepted events and is verifying the APK (cert,
   arm64 support, higher versionCode). Wait a few minutes, then `zsp check`; expect `listed: true`
   and HTTP 200 on the app page.

Notes:

- `zapstore.yaml` schema changes: use `zsp skill` output; `repository` supplies GitHub releases; keep
  `match: 'foss.*\.apk$'` so Play assets can never be selected; `release_notes: CHANGELOG.md` works
  because it is Keep a Changelog.
- Future GitHub releases are picked up automatically by Zapstore from the active proof; keep APK
  `arm64-v8a` complete and versionCode monotonically increasing.
- Public README badge: official Zapstore badge
  `https://zapstore.dev/public/get-it-on-zapstore.png` linking to the Zapstore app page.

## Post-release checks

- `gh release view vX.Y.Z -R tuuhin/RecorderApp` shows the FOSS APK asset, correct cert/version.
- `zsp check` reports `listed: true` and the new versionCode; check the public Zapstore page.
- Confirm docs/CI on `main` (privacy policy URL) updated.
