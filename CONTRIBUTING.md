# Contributing to Blap

These are the working rules for everyone who changes Blap, people and AI agents alike. They are
short on purpose. If something here is unclear or gets in your way, ask enki before working
around it.

## Where things live

- **git.utn.lol (Gitea) is the real repository.** GitHub is a read-only mirror that is overwritten
  from Gitea. Never push, merge or open a pull request on GitHub: it will be lost.
- **`dev`** is where work lands. **`main`** is the last full release and only moves when a release
  is cut. Both are protected: you cannot push to them.

## Making a change

1. Start from the current `dev`:
   ```
   git fetch origin
   git switch -c <short-topic-name> origin/dev
   ```
2. Keep the branch to **one topic**. A fix and an unrelated cleanup are two branches.
3. Run the checks for this repository (below). Everything must pass before you ask for review.
4. Push the branch to Gitea and open a pull request **into `dev`**. The form pre-selects `main`;
   change it.
5. In the pull request, say:
   - what changes for the user, in a sentence or two;
   - how you tested it, and **what you could not test** (for example "not run inside a real
     Flatpak");
   - any new dependency, with one line on why it is needed.
6. enki reviews and merges. Answer review comments with further commits on the same branch; do
   not force-push a branch that is under review.

Rebase onto `dev` before asking for review if `dev` has moved.

## Things you must not do

- **Do not change version numbers** (`plugins/src/main/kotlin/Versions.kt`). The version is changed in exactly one
  place: the commit that cuts a build, described below.
- **Do not publish anything by hand**: no releases or prereleases on Gitea or GitHub, no uploads
  to the apt, pacman or Flatpak repositories, no pushes to `gh-pages`.
- **Do not touch signing**: keys, the signing scripts' behaviour, or the build runner's workflow
  files, unless the pull request is specifically about them and says so in its title.
- **Do not create tags**, except a dev-build tag when you are cutting a dev build (below).
- **Do not change which homeserver Blap defaults to**, or add telemetry of any kind.

## Checks to run

Set `JAVA_HOME` to a Java 21 JDK and `ANDROID_HOME` to the Android SDK first.

| What | Command |
| ---- | ------- |
| All unit tests (about 7 minutes) | `./gradlew --continue testDebugUnitTest :app:testFdroidDebugUnitTest` |
| One module | `./gradlew :<module path>:testDebugUnitTest` |
| The app compiles | `./gradlew :app:compileFdroidDebugKotlin` |

Run the whole suite, not only the modules you touched: `tests:konsist` checks project
conventions across every module. `libraries:mediaupload:impl` fails 8 tests when its Git LFS
sample files are not fetched; that is expected. New behaviour needs new tests. See
[AGENTS.md](./AGENTS.md) for the code conventions.

## Commits

- One concern per commit. Short imperative subject, no `feat:`/`fix:` prefix. Add a body only when
  it says something the diff does not.
- New files carry the Blap copyright header used elsewhere in the repository.
- When a change alters what users see or how they install or update, update the README (and
  `HOW-TO-UPDATE.md` / `site/` where they apply) **in the same pull request**.

## Versions and builds

Blap has two kinds of build:

- **Dev builds**, `X.Y.Z-dev.N` (for example `1.2.5-dev.2`): cut from `dev`, published as
  prereleases, offered only to people who switched the app to the dev update channel. `X.Y.Z` is
  the release being worked **towards**; `N` counts up from 1.
- **Full releases**, `X.Y.Z`: cut by enki only, from `main`.

To cut a **dev build** of the Android app (ask enki first until you have done one together):

1. Open a pull request into `dev` whose only change is in `plugins/src/main/kotlin/Versions.kt`:
   `versionMajor/Minor/Patch` set to the release being worked towards and `versionDev = N`. Commit
   subject: `Set the version to X.Y.Z-dev.N`.
2. Once it is merged, tag that merge on `dev` with the release notes as the tag message, and push
   the tag:
   ```
   git fetch origin && git tag -a vX.Y.Z-dev.N origin/dev -F notes.md && git push origin vX.Y.Z-dev.N
   ```
   The notes open with a `## Blap X.Y.Z-dev.N (Android)` title and one plain sentence saying what
   is in the build; Blap shows that sentence in its update prompt.
3. Pushing the tag starts `.gitea/workflows/release.yml` on Blap's build runner, which tests,
   builds, signs and publishes. The signing key lives only on that runner. If the runner is not
   set up yet, enki runs the build.

