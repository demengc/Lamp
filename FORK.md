# Maintaining the fork

Based on [upstream 4.0.1](https://github.com/Revxrsal/Lamp/tree/4.0.1). Differences:

| Area | Fork behavior on Minecraft 26.4+ |
|---|---|
| Native arguments | Converted with `toBrigadier()` ([upstream #168](https://github.com/Revxrsal/Lamp/pull/168)). Singletons use their `INSTANCE`, because players are kicked if the server can't encode the argument. |
| Time argument | Created with `time(int)`, because the constructor no longer takes ticks. |
| Argument name conflicts | Compares the types inside Minecraft's shared wrapper classes. |
| Spigot registration | Converts commands to native nodes and syncs them, because `Commands` parses from fixed copies of its dispatcher. |
| Spigot selectors | Binds the parse context that `Bukkit.selectEntities` is missing. |
| Publishing | Only `common`, `brigadier` and `bukkit`, under `dev.demeng.lamp`. |

## Use

```kotlin
val lampVersion = "4.0.1-demeng.1"
implementation("dev.demeng.lamp:lamp.common:$lampVersion")
implementation("dev.demeng.lamp:lamp.brigadier:$lampVersion")
implementation("dev.demeng.lamp:lamp.bukkit:$lampVersion")
```

Don't mix these with `io.github.revxrsal` artifacts, which contain the same packages.
For unreleased changes, run `./gradlew publishToMavenLocal` and add `mavenLocal()` first.

## Test a Minecraft update

1. Run `./gradlew build` with JDK 21.
2. Build Spigot with [BuildTools](https://www.spigotmc.org/wiki/buildtools/), then run
   `verification/spigot-smoke.sh <spigot.jar>` with the JDK that version needs (25 for 26.4.1).
   It checks parsing, suggestions, registration and packet encoding against the real server classes.
3. Test a shaded plugin on live Spigot, Paper and an older version. Join with a client, because the
   console never receives the command tree. Cover selectors, `UUID` and `Location` arguments,
   permissions, tab completion, and commands registered after startup.

## Sync and release

1. Merge the upstream release tag into `v4`, and drop fixes that upstream now includes.
2. Set `version` in `build.gradle.kts`: `4.0.1-demeng.2` for another patch, `4.0.2-demeng.1` for a
   new baseline. Released versions can't be replaced.
3. Test as above, then publish a GitHub release whose tag is that version. The release workflow
   signs the modules and releases them to Maven Central.

The workflow needs the repository secrets `CENTRAL_PORTAL_USERNAME`, `CENTRAL_PORTAL_PASSWORD`,
`GPG_PRIVATE_KEY` (ASCII-armored) and `GPG_PASSPHRASE`.
