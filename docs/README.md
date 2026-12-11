# RecorderApp project site

The public site for RecorderApp, built with [Astro](https://docs.astro.build) and
[Tailwind CSS](https://tailwindcss.com). It is a fully static site — no client-side JavaScript is
shipped — and is deployed to GitHub Pages by `.github/workflows/deploy-docs.yml`.

## Deployment

Pushing to `main` (with changes under `docs/`) builds the site and publishes it via GitHub Pages.
One-time setup: repository **Settings → Pages → Source** must be set to **GitHub Actions**.
