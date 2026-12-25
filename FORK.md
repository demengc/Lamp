# About this fork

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
