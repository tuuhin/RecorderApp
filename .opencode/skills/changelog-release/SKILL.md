---
name: changelog-release
description: Update RecorderApp's CHANGELOG.md and in-app ChangelogUIModel from the `main`...`dev` diff, and draft a GitHub release markdown file under `.scratch/releases/` when `dev` has a newer versionName and versionCode than `main`. Use when preparing release notes, writing changelog entries, drafting a GitHub release body, or syncing the in-app "What's New" screen for a new version. Local edits only — never commits, tags, pushes, or publishes releases.
---

# Changelog and GitHub release draft

Generate release notes from the commits and files that `dev` adds on top of `main`, update the
repository changelog and the in-app changelog, and write a ready-to-paste GitHub release body.

## Ground rules

- **Local files only.** Edit `CHANGELOG.md` and `ChangelogUIModel.kt`, and create the draft in
  `.scratch/`. Do not commit, tag, push, bump versions, or create a GitHub release.
- **Refs are the source of truth.** Read versions and changes from the `main` and `dev` refs, not
  from the working tree's `app/build.gradle.kts`.
- **Only run when a release is actually pending.** Stop immediately if `versionName` or
  `versionCode` is unchanged between `main` and `dev`.
- **Never invent changes.** Every changelog bullet and release note must be traceable to commits or
  file diffs in `main...dev`. Do not invent PR numbers, issue numbers, hashes, dates, or download
  assets.
- **Only touch release-note files.** Do not modify app code, version files, Fastlane metadata,
  README, or docs.

## 1. Preflight and version gate

Run from the repository root. First confirm the branch and target files:

```bash
git branch --show-current
git status --short -- CHANGELOG.md \
  feature/app_metadata/src/main/java/com/eva/feature_app_metadata/models/ChangelogUIModel.kt
```

- The current branch should be `dev`. If it is not, tell the user and ask them to switch — do not
  switch branches automatically.
- If either target file has uncommitted changes, stop and ask the user how to proceed.
- Confirm both refs exist: `git rev-parse --verify main` and `git rev-parse --verify dev`.

Read the versions from each ref:

```bash
NAME_MAIN=$(git show main:app/build.gradle.kts | sed -n 's/^[[:space:]]*versionName = "\(.*\)"/\1/p')
CODE_MAIN=$(git show main:app/build.gradle.kts | sed -n 's/^[[:space:]]*versionCode = \([0-9][0-9]*\)/\1/p')
NAME_DEV=$(git show dev:app/build.gradle.kts | sed -n 's/^[[:space:]]*versionName = "\(.*\)"/\1/p')
CODE_DEV=$(git show dev:app/build.gradle.kts | sed -n 's/^[[:space:]]*versionCode = \([0-9][0-9]*\)/\1/p')

printf 'main: %s (%s)\n dev:  %s (%s)\n' "$NAME_MAIN" "$CODE_MAIN" "$NAME_DEV" "$CODE_DEV"
```

**Gate:** proceed only if `NAME_MAIN != NAME_DEV` **and** `CODE_MAIN != CODE_DEV`. If both pairs
are identical (or if only one of them changed), tell the user:

> No release needed: `main` and `dev` have the same version (`<versionName>` / `<versionCode>`).

and stop without editing any file.

Also, sanity-check that `dev` is newer: `CODE_DEV` should be greater than `CODE_MAIN`, and
`NAME_DEV` should be the next version after `NAME_MAIN`. If not, stop and report the mismatch
instead of generating notes.

## 2. Collect and understand the changes

Use the merge-base so changes that exist only on `main` are not reported as new:

```bash
BASE=$(git merge-base main dev)
git log --oneline --no-merges "$BASE"..dev
git log --oneline --merges "$BASE"..dev
git diff --stat "$BASE"..dev
git diff --name-status "$BASE"..dev
```

Inspect the actual diff for user-facing areas rather than relying on commit messages alone:

```bash
git diff "$BASE"..dev -- app feature core data
git diff "$BASE"..dev -- '*.kt' '*.xml' '*.kts'
```

When a commit message is unclear, open the relevant file or diff hunk and check what changed. Look
for:

- New screens, controls, settings, permissions, formats, widgets, shortcuts, features.
- Bug fixes and behavior changes.
- Refactors, module moves, dependency updates, build/CI changes, tests, docs, translations.
- Changes in `app/build.gradle.kts`, `libs.versions.toml`, manifests, resources, and string
  resources.

Ignore release-prep noise when writing release notes: the version bump itself, edits to
`CHANGELOG.md`, `ChangelogUIModel.kt`, `.scratch/` drafts, and analogous release metadata should
not become changelog entries.

Group findings into:

- **New Features** — user-visible capabilities, redesigns, new settings/permissions.
- **Bugfixes** — user-visible fixes.
- **Additional** — internal/architecture/build/CI/docs/tests/translations/dependency changes.
- **Under the Hood** (release Markdown only) — technical changes worth calling out.

Write from the user's perspective. Keep implementation details (class names, module names, file
paths) out of New Features/Bugfixes; put them in Additional/Under the Hood only when useful.

## 3. Update `CHANGELOG.md`

Use Keep a Changelog format, matching the existing file:

```markdown
## [<NAME_DEV>] - <YYYY-MM-DD>

Everything merged from `dev` since `<NAME_MAIN>`.

### New Features

- ...

### Bugfixes

- ...

### Additional

- ...
```

Rules:

- Place the new section immediately after the file intro, above the previous newest version.
- If a section for `NAME_DEV` already exists, regenerate its body in place and do not add a
  duplicate. Keep that section's existing date; for a new section use today's date (`date +%F`).
- Preserve all older sections, the header, and link/formatting style verbatim.
- Omit a group when it has no entries.
- Keep bullets concise and user-facing; match the existing wrapping style (roughly 100 columns).
- Summarize related commits into one bullet instead of listing every commit.
- Do not list version bumps, changelog edits, or release-prep commits as changes.
- Verify with `git diff -- CHANGELOG.md` that only the new/updated section changed.

## 4. Update `ChangelogUIModel.kt`

File:
`feature/app_metadata/src/main/java/com/eva/feature_app_metadata/models/ChangelogUIModel.kt`

**Audience:** this is shown inside the app to end users. They care about what the app does for
them, not what changed in the codebase. Write every entry in terms of a user-visible capability,
behavior, fix, or benefit.

Rules:

- Add or replace `private val v<digits>` where `<digits>` is the version name without dots (for
  example `1.6.3` -> `v163`). Put it above the older version vals, newest first.
- Add 3–5 `ChangelogEntry` items, grounded in the strongest **user-perceivable** changes. Do not
  pad with filler; if the release genuinely has fewer notable user-facing changes, include only
  real ones.
- **Exclude developer/codebase changes from this model:** internal refactors, architecture or
  module splits, dependency/version upgrades, build/CI changes, tests, docs/legal/README updates,
  code cleanup, and backend/implementation details must not become entries unless the user can
  directly see or feel the result in the app.
- If a technical commit produces a user-facing benefit, describe the benefit in plain language (for example, "Faster
  startup and smoother scrolling" rather than "Migrated to new DI graph").
- Entry IDs use the version digits plus a short snake_case slug, e.g.
  `id = "1_6_3_export_folder"`, and must be unique.
- `title` is a short headline (roughly 2–5 words), title case.
- `text` is one or two sentences describing what the user can now do or what is better, with no
  implementation jargon, module names, class names, or tooling references.
- Omit `icon` unless the user asks for one.
- Update `currentData`:
    - For a new version:
      `currentData = ChangelogUIModel(new = v<digits>, previous = v<previousDigits>)`, where
      `previous` is whatever `currentData.new` referenced before this edit.
    - If rerunning for the same version (the section/val already exists), replace the `v<digits>`
      list and keep the existing `previous` reference instead of setting `previous` to itself.
- Keep older private vals intact unless they are now unused and the user wants cleanup; do not
  delete history by default.
- Follow the existing Kotlin style: 4-space indentation, trailing commas, `persistentListOf()`.
- Verify the file parses conceptually: matching parentheses, valid references, unique IDs, and
  `currentData.previous` points at the immediately older version. Optionally run
  `./gradlew :feature:app_metadata:compileDebugKotlin --console=plain` if a quick compile check is
  helpful, but do not block on a slow build during release-note drafting.

## 5. Draft the GitHub release Markdown

Create:
`.scratch/releases/RecorderApp-<NAME_DEV>-github-release.md`

Use `<NAME_DEV>` without a leading `v` (example:
`.scratch/releases/RecorderApp-1.6.3-github-release.md`). Match the project's GitHub release template
exactly:

```markdown
RecorderApp <NAME_DEV> <one or two sentence release summary, wrapping around 120 columns>.

## ✨ What's New

- **Feature Headline:** Short user-facing description of the feature, with continuation lines
  indented under the text.

## 🛠️ Fixes and Changes

- Short user-facing fix or change.

## 🧱 Under the Hood

- Internal, build, dependency, architecture or docs change.

## 🔁 Merged PRs

- [#<number> – <PR title>](https://github.com/tuuhin/RecorderApp/pull/<number>)

**Full Changelog:** https://github.com/tuuhin/RecorderApp/compare/v<NAME_MAIN>...v<NAME_DEV>
```

Template rules:

- Start with a plain introductory paragraph (no heading), then the emoji headings in this order:
  `## ✨ What's New`, `## 🛠️ Fixes and Changes`, `## 🧱 Under the Hood`, `## 🔁 Merged PRs`.
- Do not add a Download/installation section or asset details; the template goes straight from the
  summary to the changelog sections and ends with the Full Changelog line.
- Use the repo's GitHub URL (`git remote get-url origin`, normalized to
  `https://github.com/tuuhin/RecorderApp`). Do not guess other repositories.
- Write the summary and bullets in release-notes prose, not verbatim commit subjects.
- Wrap long bullets with two-space continuation indentation, matching the existing template.
- Include `## ✨ What's New`, `## 🛠️ Fixes and Changes`, and `## 🧱 Under the Hood` only when they
  have content; the Full Changelog line is always required.
- Include `## 🔁 Merged PRs` only when PR numbers are actually present in merge commit messages or
  squash-merge subjects between `$BASE` and `dev`; extract them with:
  `git log --format='%s%n%b' "$BASE"..dev | grep -oE '#[0-9]+' | sort -u`
  Never fabricate PR links. If no PR numbers exist, omit the section.
- Keep the compare link as `.../compare/v<NAME_MAIN>...v<NAME_DEV>` using the two branch
  `versionName`s.
- Do not add an SHA-256 hash, APK size, or asset link unless the user provides the built artifact;
  the draft is created before assets are published.
- Keep `.scratch/` files untracked; do not commit them.

## 6. Validate and report

Check your work:

```bash
git status --short
git diff --stat
git diff -- CHANGELOG.md \
  feature/app_metadata/src/main/java/com/eva/feature_app_metadata/models/ChangelogUIModel.kt
ls -l .scratch/releases/RecorderApp-"$NAME_DEV"-github-release.md
```

Confirm:

- Only `CHANGELOG.md` and `ChangelogUIModel.kt` are modified; the `.scratch` draft exists.
- `CHANGELOG.md` has exactly one section for `NAME_DEV`, above the previous version.
- `ChangelogUIModel.kt` has unique entry IDs, correct `new` / `previous` wiring, and only
  user-perceivable changes written in plain language (no codebase/developer details).
- The release Markdown compare link goes from `main`'s version to `dev`'s version.
- Every claim is backed by the diff; no secrets, internal-only noise in user sections, or
  fabricated PRs.

Then report to the user, concisely, and **always point to the generated files**:

- Version gate result: `main` `<NAME_MAIN>` (`<CODE_MAIN>`) -> `dev` `<NAME_DEV>` (`<CODE_DEV>`).
- Commit count and files changed from `$BASE..dev`.
- A summary of the user-facing changes written for the release.
- **Output files** using repo-relative paths (make the release draft a clickable Markdown link):
    - `.scratch/releases/RecorderApp-<NAME_DEV>-github-release.md` — GitHub release draft
    - `CHANGELOG.md` — added/updated `<NAME_DEV>` section
    - `feature/app_metadata/src/main/java/com/eva/feature_app_metadata/models/ChangelogUIModel.kt`
      — added/updated `v<digits>` entries and `currentData`
- Remind them that no git/GitHub Action was taken and the release Markdown is ready for review.
