# Developer API

The API lives in the `fr.eriniumgroup.api` package. It depends on no internal package of the mod, and its version follows semantic versioning (`RankAPI.API_VERSION`, currently `1.1.0`). A signature break only happens with a major version.

!!! note
    It is meant for **server side** use: the server decides.

## Depending on the mod

The mod is published on the **https://maven.eriniumlab.com/releases** Maven repository. In your `build.gradle` (ForgeGradle 6):

```groovy
repositories {
    maven {
        name = 'EriniumLab'
        url = 'https://maven.eriniumlab.com/releases'
        content { includeGroup 'fr.eriniumgroup' }
    }
}

dependencies {
    implementation fg.deobf('fr.eriniumgroup:erinium_rank_renewed:1.0.0')
}
```

The published jar is reobfuscated: `fg.deobf` remaps it to your mappings. A sources jar is published too.

Then add the dependency in your `mods.toml`:

```toml
[[dependencies.mymod]]
    modId="erinium_rank_renewed"
    mandatory=true
    versionRange="[1,)"
    ordering="NONE"
    side="BOTH"
```

Set `mandatory=false` if your mod must work without it: in that case, only call the API if `ModList.get().isLoaded("erinium_rank_renewed")`.

## Declaring a permission

A `PermissionKey<T>` carries the node, the type, the default value and a description. The `PermissionKeys` registry makes them visible for `/rank` autocompletion.

```java
public final class MyPermissions {
    public static final PermissionKey<Boolean> ZONE_ACCESS =
            PermissionKeys.register(PermissionKey.bool("mymod.zone.spawn.access", true, "Enter the spawn"));

    public static final PermissionKey<Integer> HOME_MAX =
            PermissionKeys.register(PermissionKey.integer("mymod.home.max", 1, "Maximum number of homes"));

    private MyPermissions() {}
}
```

Available constructors: `bool`, `integer`, `doubleKey`, `floatKey`, `string`, `id` (value of type `ResourceLocation`, for an item or a block).

Re-registering a node with the same type has no effect; with another type, an `IllegalArgumentException` is thrown.

## Reading a permission

```java
int max = RankAPI.get(player, MyPermissions.HOME_MAX);

if (!RankAPI.hasPermission(player, "mymod.zone.spawn.access", true)) {
    // deny entry
}
```

- `get` returns the resolved value, otherwise the key's `defaultValue()`. Never `null`.
- `hasPermission(player, node, def)` is a boolean shortcut; `def` is returned if the node is defined nowhere.
- The methods accept a `Player` or a `UUID`.

Pick the default value so that **without the rank mod, nothing changes**: this is the base rule of the ecosystem.

## Reading ranks

```java
Optional<RankInfo> main = RankAPI.getRank(player);   // display rank (highest weight)
List<RankInfo> all = RankAPI.getRanks(player);       // highest weight to lowest
```

`RankInfo` is a `record`: `id`, `displayName`, `prefix`, `suffix`, `weight`, `color`.

`RankAPI.isReady()` tells whether the ranks are loaded.

## Events

Posted on `MinecraftForge.EVENT_BUS`, server side, not cancellable.

| Event | When |
|---|---|
| `RankChangedEvent` | a player's ranks changed (assignment, removal, expiry) or the rank definitions changed |
| `PermissionChangedEvent` | a player's effective permissions may have changed |

`getPlayer()` returns the `UUID` concerned, or `null` if every player may be affected.

```java
@SubscribeEvent
public void onPermissionChanged(PermissionChangedEvent e) {
    if (e.getPlayer() == null) cache.clear();
    else cache.remove(e.getPlayer());
}
```

Use them to invalidate a cache that depends on `RankAPI`.

## Client side (display only)

The server sends each player their own ranks and permissions when they join and after every change
(rank given or removed, expiry, permission edit). Read them on the client with `ClientRankAPI`,
for the **local player only**:

```java
if (ClientRankAPI.hasPermission("mymod.zone.spawn.enter", false)) { /* show the button */ }
int max = ClientRankAPI.get(HOME_MAX);
Optional<RankInfo> rank = ClientRankAPI.getRank();
```

Same resolution rules as the server. Until something is received (server without the mod, during
login, after disconnecting), every method returns the caller's default; `ClientRankAPI.isReady()` tells
which. `ClientRanksSyncedEvent` is posted on `MinecraftForge.EVENT_BUS`, client side, after each update:
use it to refresh a screen.

A modified client can fake these values: use them for GUIs and rendering, never to allow an action.
The client-side copy needs the mod on the client too; the network channel is declared optional, so a client without the mod is not refused because of it.

## Best practices

- Never put a security decision on the client side.
- Do not keep the result of a read without listening to `PermissionChangedEvent`.
- Do not reach into `fr.eriniumgroup` outside `api`: those classes may change without notice.
