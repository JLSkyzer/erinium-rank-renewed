# Ranks

## Fields

| Field | Type | Default | Role |
|---|---|---|---|
| `id` | text `[a-z0-9_]+` | required | identifier, same as the file name |
| `displayName` | text | | display name |
| `prefix` | text | empty | before the name, in the chat **and** the TAB |
| `suffix` | text | empty | after the name, in the chat **only** |
| `weight` | integer | 0 | the highest-weight rank is the display rank |
| `parents` | list of ids | empty | ranks whose permissions this one inherits |
| `isDefault` | boolean | `false` | applies implicitly to every player, no assignment needed |
| `color` | text | empty | name colour: Minecraft name or `#RRGGBB` |
| `chatFormat` | text | empty | rank-specific chat format |
| `hidden` | boolean | `false` | shows neither prefix nor suffix |
| `permissions` | object | empty | node → typed value |

A missing field takes its default value. Parent cycles are rejected.

## Example file

`<world>/erinium_rank/ranks/vip.json`:

```json
{
  "formatVersion": 1,
  "id": "vip",
  "displayName": "VIP",
  "prefix": "&6[VIP] ",
  "suffix": " &e*",
  "weight": 10,
  "isDefault": false,
  "color": "",
  "hidden": false,
  "parents": ["player"],
  "permissions": {
    "minecraft.command.gamemode": { "type": "boolean", "value": true },
    "mymod.home.max": { "type": "int", "value": 5 }
  }
}
```

The accepted `type` values are those listed in [Permissions](permissions.md). A file with a `formatVersion` newer than the mod's is rejected.

## Colours

Prefix and suffix accept:

- classic codes: `&a`, `&6`, `&l`…
- hexadecimal colours: `&#RRGGBB`.

## Multiple ranks and temporary ranks

A player can have several ranks. Their permissions combine according to the [resolution rules](permissions.md#resolution). The display rank is the one with the highest weight. A rank given with a duration expires by itself.

A player with no rank (and no default rank) keeps the vanilla names in the chat and the TAB.
