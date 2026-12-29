# AGENTS.md

Context for AI coding agents working on the RecorderApp project site (`docs/`).

## What this is

The public marketing and legal site for RecorderApp: home, changelog, privacy policy and terms of
service. It is a separate static Astro project, not part of the Android app build.

- **Framework**: Astro 7, static output (`output: 'static'`), file-based pages in `src/pages/`.
- **Styling**: Tailwind CSS 4 through `@tailwindcss/vite` in `src/styles/global.css`.
- **JavaScript**: no client-side JavaScript is shipped. Keep the site static and do not add
  framework runtimes, browser scripts, analytics, cookies or trackers.
- **Sitemap**: `@astrojs/sitemap`; a custom serializer appends `.html` because `build.format: 'file'`
  emits `.html` URLs.
- **Deployment**: `.github/workflows/deploy-docs.yml` builds with Node 24 and deploys to GitHub
  Pages on pushes to `main` touching `docs/**`, `CHANGELOG.md` or that workflow. Repository **Settings → Pages →
  Source** must be set to **GitHub Actions**.

## Layout

- `astro.config.mjs` — site URL, base path `/RecorderApp`, static output, `build.format: 'file'`,
  sitemap config and Tailwind Vite plugin.
- `src/pages/` — `index.astro` (home), `privacy.astro`, `terms.astro`, `changelog.astro`.
- `src/layouts/` — `BaseLayout.astro` (document head, metadata, canonical URL, fonts, skip link,
  header, footer), `LegalPage.astro` (legal-page header with app, developer, effective date and
  contact details).
- `src/components/` — `Header.astro` and `Footer.astro`.
- `src/lib/url.ts` — `url(path)` builds site-absolute URLs respecting `base`. Use it for internal
  links and assets instead of hard-coding `/RecorderApp` or root-absolute paths.
- `src/lib/changelog.ts` — imports the repository-root `CHANGELOG.md?raw` and parses it for the
  changelog page. Edit the root changelog, never duplicate release notes here.
- `src/styles/global.css` — shared Tailwind/theme styles.
- `public/assets/` — static assets copied as-is, including screenshots under
  `public/assets/screenshots/`.
- `package.json` / `package-lock.json` — Astro and Tailwind dependencies and scripts.

## Commands

Run commands from `docs/`:

```bash
npm ci                # install exact dependency versions from the lockfile
npm run dev           # local Astro dev server
npm run build         # production build to dist/
npm run preview       # preview the production build
npm run format        # format source and docs with Prettier
npm run format:check  # verify formatting without writing files
```

Formatting is configured in `.prettierrc.json` with `prettier-plugin-astro` for `.astro` files.
Generated output, dependencies and binary assets are excluded through `.prettierignore`.

CI uses Node 24. `dist/`, `.astro/` and `node_modules/` are gitignored; do not commit them.

## Content and conventions

- Match the existing paper/collage visual language and Tailwind utility patterns. Avoid new
  dependencies or custom CSS unless the existing utilities and components cannot cover the change.
- Every page sets `title` and `description` (and `ogTitle` / `ogDescription` where useful) and passes
  the correct `current` value to `BaseLayout` for navigation state.
- Use semantic HTML, meaningful image `alt` text, explicit image dimensions and the existing skip
  link. Keep the site usable without JavaScript.
- Internal links and asset references must respect the `/RecorderApp` base path via `url()`.
- The site claims it sets no cookies, runs no analytics and loads no tracking scripts. Preserve that
  claim when changing templates or adding dependencies.

## Legal pages

- `privacy.astro` lists permissions, data handling, model downloads, third-party software and
  deletion controls. When app permissions, features, network calls or bundled third-party libraries
  change, update this page to keep it accurate.
- `terms.astro` covers the source licence, binaries, branding, acceptable use, warranties and
  liability. Keep its licence statements consistent with the root `LICENCE`, `README.md` and
  `CONTRIBUTING.md`.
- The project source is licensed under **GPL-3.0-or-later**; releases through **v1.6.0** remain **MIT-licensed**, and
  bundled third-party libraries/models keep their own licences. Describe the
  transition accurately rather than relabelling old releases.
- The effective date is displayed by `LegalPage.astro` (currently December 30, 2026). Update it when
  legal terms change materially.

## Build checks

Run `npm run format:check` and `npm run build` from `docs/` before finishing any site change. There
is no separate lint or test script.
