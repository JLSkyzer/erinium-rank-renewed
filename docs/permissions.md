# Permissions

A permission is a **node** associated with a **typed value**.

```
<modid>.<system>.<subsystem>... = value
```

The node is lowercase `[a-z0-9_]`, segments separated by dots. `*` is a wildcard (`mymod.home.*`).

## Value types

| Type | Example |
|---|---|
| `boolean` | `true` |
| `int` | `5` |
| `double` | `1.5` |
| `float` | `0.25` |
| `string` | `"nether"` |
| `id` | `minecraft:diamond_sword` (item or block) |

## Resolution

For a player and a node, the value is looked up in this order:

1. the player's **own permissions**;
2. the player's **ranks**, from highest to lowest `weight`, with their parents;
3. otherwise, the **caller's default value**.

Rules:

- a **specific** node beats a wildcard (`mymod.home.max` beats `mymod.home.*`);
- on a tie, `false` wins;
- a value that does not have the expected type is ignored in favour of the default value.

While ranks are not loaded, or if loading failed, every read returns the caller's default value.

## White or red commands

A command's node is `<modid>.command.<command>`:

| Node | Command |
|---|---|
| `minecraft.command.gamemode` | `/gamemode` |
| `worldedit.command.set` | `//set` |

- **`true`**: the command is allowed, even if reserved to OPs. It appears in white with autocompletion.
- **`false`**: the command is denied, even if open to everyone. It appears in red.
- **No node**: the original rule applies, nothing changes.

The server filters the command tree sent to the client and resends it on every rank or permission change. The client needs to install nothing.

### Good to know

- Only **root** commands are filtered, not subcommands.
- The console and command blocks are not affected.
- `/rank` follows the node `erinium_rank_renewed.command.rank`. An OP keeps access as long as no permission removes it.

### Third-party mod commands

Brigadier does not say which mod a command comes from. The table `config/erinium_rank_renewed/command_mapping.json` provides that:

```json
{
  "formatVersion": 1,
  "defaultModId": "minecraft",
  "prefixes": { "/": "worldedit" },
  "commands": {
    "worldedit": "worldedit",
    "we": "worldedit",
    "rank": "erinium_rank_renewed"
  }
}
```

- `defaultModId`: mod assigned to any command missing from the table (vanilla).
- `prefixes`: a command whose name starts with this prefix (`/set` for `//set`) belongs to that mod; the node is then `<modid>.command.<name without prefix>`.
- `commands`: explicit command name → mod mapping.

Add a line to `commands` for any mod whose command must have its own node.
