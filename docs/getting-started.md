# Getting started

## Requirements

- Minecraft **1.20.1**, Forge **47.x** or newer (1.20.1 series), Java 17.
- The mod is required on the **server**. It decides everything: the client only displays.

## Installation

Drop the jar in the server's `mods/` folder, then start. On first launch the mod creates:

| Path | Purpose |
|---|---|
| `<world>/erinium_rank/ranks/<id>.json` | one file per rank |
| `<world>/erinium_rank/players.json` | ranks and permissions specific to each player |
| `config/erinium_rank_renewed/command_mapping.json` | command → mod table (see [Permissions](permissions.md)) |

Ranks are stored **in the world**: copying the world copies the ranks.

!!! warning
    The mod creates **no rank** by itself. You must create at least one.

## First rank

As an OP (level 4):

```
/rank create vip 10
/rank set vip prefix "&6[VIP] "
/rank set vip suffix " &e*"
/rank give Steve vip
```

Result:

- **Chat**: `[VIP] Steve *: hello`
- **TAB**: `[VIP] Steve` (never the suffix)

To apply a rank to **every** player without assigning it, mark it as the default rank:

```
/rank set player default true
```

## Granting access to a command

```
/rank perm set vip minecraft.command.gamemode true
```

A non-OP `vip` sees `/gamemode` in white with autocompletion. To remove a command from a player, even an OP:

```
/rank perm set vip minecraft.command.gamemode false
```

The command turns red for them.

## Saving and reloading

The JSON files can be edited by hand. Apply changes without restarting:

```
/rank reload
```

An invalid rank file is reported in the logs and ignored; the other ranks still load. A corrupted `players.json` is never overwritten: the mod stays inactive and says so in the logs.
