# Erinium Rank Renewed

**Forge 1.20.1** (Java 17) mod for **ranks** and **typed permissions**, with a **public API** for other mods.

- Ranks with prefix, suffix, weight, parents and permissions.
- Prefix and suffix in the **chat**; prefix only in the **TAB list**.
- Command permissions `<modid>.command.<command>`: an allowed command is shown in white with autocompletion, a denied command is shown in red, whatever the OP level.
- Typed permissions (boolean, integer, decimal, text, item or block id) readable from any mod through the API.
- Temporary ranks, per-player permissions, rank inheritance.

!!! note
    The mod changes nothing until a permission is defined: with no node, vanilla behaviour stays as it was.

## Documentation

| Page | Content |
|---|---|
| [Getting started](getting-started.md) | Installation, first rank, where the files are |
| [The `/rank` command](commands.md) | Every subcommand |
| [Ranks](ranks.md) | Fields, JSON format, colours, temporary ranks |
| [Permissions](permissions.md) | Nodes, types, resolution rules, white/red commands |
| [Developer API](api.md) | Read a permission, declare keys, events |

## Links

- [Source code](https://github.com/JLSkyzer/erinium-rank-renewed)
- [Changelog](https://github.com/JLSkyzer/erinium-rank-renewed/blob/master/CHANGELOG.md)
- License: [MIT](https://github.com/JLSkyzer/erinium-rank-renewed/blob/master/LICENSE)
