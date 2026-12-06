# Permissions

Une permission est un **nœud** associé à une **valeur typée**.

```
<modid>.<système>.<sous-système>... = valeur
```

Le nœud est en minuscules `[a-z0-9_]`, segments séparés par des points. `*` sert de joker (`monmod.home.*`).

## Types de valeur

| Type | Exemple |
|---|---|
| `boolean` | `true` |
| `int` | `5` |
| `double` | `1.5` |
| `float` | `0.25` |
| `string` | `"nether"` |
| `id` | `minecraft:diamond_sword` (item ou bloc) |

## Résolution

Pour un joueur et un nœud, la valeur est cherchée dans cet ordre :

1. les permissions **propres au joueur** ;
2. les **rangs** du joueur, du plus haut `weight` au plus bas, avec leurs parents ;
3. sinon, la **valeur par défaut de l'appelant**.

Règles :

- un nœud **précis** l'emporte sur un joker (`monmod.home.max` bat `monmod.home.*`) ;
- à égalité, `false` l'emporte ;
- une valeur qui n'a pas le type attendu est ignorée au profit de la valeur par défaut.

Tant que les rangs ne sont pas chargés, ou si le chargement a échoué, toutes les lectures renvoient la valeur par défaut de l'appelant.

## Commandes en blanc ou en rouge

Le nœud d'une commande est `<modid>.command.<commande>` :

| Nœud | Commande |
|---|---|
| `minecraft.command.gamemode` | `/gamemode` |
| `worldedit.command.set` | `//set` |

- **`true`** : la commande est autorisée, même si elle est réservée aux OP. Elle apparaît en blanc avec autocomplétion.
- **`false`** : la commande est refusée, même si elle est ouverte à tous. Elle apparaît en rouge.
- **Aucun nœud** : la règle d'origine s'applique, rien ne change.

Le serveur filtre l'arbre de commandes envoyé au client et le renvoie à chaque changement de rang ou de permission. Le client n'a rien à installer.

### À savoir

- Seules les commandes **racine** sont filtrées, pas les sous-commandes.
- La console et les command blocks ne sont pas concernés.
- `/rank` suit le nœud `erinium_rank_renewed.command.rank`. Un OP garde l'accès tant qu'aucune permission ne le lui retire.

### Commandes de mods tiers

Brigadier ne dit pas de quel mod vient une commande. La table `config/erinium_rank_renewed/command_mapping.json` la renseigne :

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

- `defaultModId` : mod attribué à toute commande absente de la table (vanilla).
- `prefixes` : une commande dont le nom commence par ce préfixe (`/set` pour `//set`) appartient à ce mod ; le nœud est alors `<modid>.command.<nom sans préfixe>`.
- `commands` : association explicite nom de commande → mod.

Ajouter une ligne dans `commands` pour tout mod dont la commande doit avoir son nœud propre.
