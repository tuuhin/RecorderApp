# Contributing to RecorderApp

Thanks for your interest in improving RecorderApp. Bug reports, fixes, features, documentation,
project-site improvements and translation corrections are all welcome.

## Development setup

See the prerequisites in [README.md](README.md): JDK 17, Android Studio, Android SDK Platform 37,
the bundled Gradle wrapper and a device or emulator running API 29 or newer.

Build and test before opening a pull request:

```bash
./gradlew assembleDebug
./gradlew test
```

If you have a device or emulator available, also run the relevant instrumented tests:

```bash
./gradlew connectedDebugAndroidTest
./gradlew :data:datastore:connectedDebugAndroidTest
```

## Workflow

1. Fork the repository.
2. Create a branch from `dev`, for example `feature/your-feature` or `fix/your-fix`.
3. Make your changes and verify the build and tests.
4. Open a pull request against the **`dev`** branch of the upstream project.
5. Describe what changed and why, link any related issue, and include screenshots or a recording
   for visible UI changes.

`main` is the default branch and is what CI builds on every push and pull request. Changes land
there from `dev` once they are ready.

## Guidelines

- Follow the root [`.editorconfig`](.editorconfig) for formatting. Format C++ and CMake files with
  the root [`.clang-format`](.clang-format).
- Follow the module architecture, naming, dependency-injection and navigation conventions described
  in [AGENTS.md](AGENTS.md).
- Keep pull requests focused. Avoid unrelated refactors or formatting changes.
- Add user-facing strings to `src/main/res/values/` using English as the source language. Localized
  copies exist in the other `values-*` directories; see [TRANSLATIONS.md](TRANSLATIONS.md).
- Keep comments minimal and self-explanatory.
- Add or update tests when changing behavior, where practical.
- Check that the build and tests pass before submitting your pull request.

## Translations

English is the source language. Translation corrections and improvements are welcome through pull
requests. Some existing translations are AI-generated and may contain inaccuracies; see
[TRANSLATIONS.md](TRANSLATIONS.md) for the language table and verification status.

## Documentation site

Contributions to the project website under [`docs/`](docs) are welcome too. It is a standalone Astro
site with its own context and commands in [`docs/AGENTS.md`](docs/AGENTS.md) and
[`docs/README.md`](docs/README.md). Run `npm ci` and `npm run build` from `docs/` before opening a
pull request that changes the site.

## Reporting issues

Open a new [GitHub issue](https://github.com/tuuhin/RecorderApp/issues) with a clear description,
steps to reproduce, expected and actual behavior, and your device and Android version. Include logs
or screenshots when they help explain the problem.

## License

Contributions are accepted under the project's license, the **GNU General Public License v3.0 or later**
(`GPL-3.0-or-later`). By submitting a pull request or other contribution, you agree that your
contribution is licensed under these terms. Only submit work you have the right to license under this
license.

See [LICENCE](LICENCE) for the full license text.
