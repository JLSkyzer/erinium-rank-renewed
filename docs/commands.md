# The `/rank` command

Reserved to level 4 OPs. Texts are translated (English and French).

| Command | Effect |
|---|---|
| `/rank list` | Lists the ranks |
| `/rank info <rank>` | Details of a rank |
| `/rank create <id> [weight]` | Creates a rank (weight 0 by default) |
| `/rank delete <rank>` | Deletes a rank and removes it from parents and players |
| `/rank reload` | Re-reads the files from disk |
| `/rank set <rank> displayname <text>` | Display name |
| `/rank set <rank> prefix <text>` | Prefix (chat and TAB) |
| `/rank set <rank> suffix <text>` | Suffix (chat only) |
| `/rank set <rank> color <colour>` | Name colour |
| `/rank set <rank> chatformat <text>` | Rank-specific chat format |
| `/rank set <rank> weight <integer>` | Weight |
| `/rank set <rank> default <true\|false>` | Rank applied to every player |
| `/rank set <rank> hidden <true\|false>` | Hides prefix and suffix |
| `/rank set <rank> parents add <parent>` | Adds a parent |
| `/rank set <rank> parents remove <parent>` | Removes a parent |
| `/rank perm set <rank> <node> <value>` | Sets a rank permission |
| `/rank perm unset <rank> <node>` | Removes a rank permission |
| `/rank give <player> <rank> [duration]` | Gives a rank, optionally temporary |
| `/rank remove <player> <rank>` | Removes a rank |
| `/rank player <player>` | A player's ranks and permissions |
| `/rank player <player> set <node> <value>` | Player-specific permission |
| `/rank player <player> unset <node>` | Removes that permission |

## Durations

Units: `s` seconds, `m` minutes, `h` hours, `d` days, `w` weeks. They can be combined: `30m`, `12h`, `7d`, `1w2d12h`. The duration must be strictly positive.

```
/rank give Steve vip 7d
```

The rank expires by itself; the purge runs every 10 seconds.

## Permission values

For `perm set` and `player set`, the type is inferred from the text you type:

| Input | Type |
|---|---|
| `true`, `false` | `boolean` |
| `5`, `-2` | `int` |
| `1.5` | `double` |
| `1.5f`, `2f` | `float` |
| `minecraft:diamond` | `id` |
| anything else | `string` |
