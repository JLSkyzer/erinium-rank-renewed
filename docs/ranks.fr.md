# Rangs

## Champs

| Champ | Type | Défaut | Rôle |
|---|---|---|---|
| `id` | texte `[a-z0-9_]+` | requis | identifiant, identique au nom du fichier |
| `displayName` | texte | | nom affiché |
| `prefix` | texte | vide | devant le pseudo, dans le chat **et** le TAB |
| `suffix` | texte | vide | après le pseudo, dans le chat **uniquement** |
| `weight` | entier | 0 | le rang de plus haut poids est le rang d'affichage |
| `parents` | liste d'ids | vide | rangs dont celui-ci hérite des permissions |
| `isDefault` | booléen | `false` | s'applique implicitement à tous les joueurs, sans attribution |
| `color` | texte | vide | couleur du pseudo : nom Minecraft ou `#RRGGBB` |
| `chatFormat` | texte | vide | format de chat propre au rang |
| `hidden` | booléen | `false` | n'affiche ni préfixe ni suffixe |
| `permissions` | objet | vide | nœud → valeur typée |

Un champ absent prend sa valeur par défaut. Les cycles de parents sont refusés.

## Exemple de fichier

`<monde>/erinium_rank/ranks/vip.json` :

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
  "parents": ["joueur"],
  "permissions": {
    "minecraft.command.gamemode": { "type": "boolean", "value": true },
    "monmod.home.max": { "type": "int", "value": 5 }
  }
}
```

Les types acceptés pour `type` sont ceux listés dans [Permissions](permissions.md). Un fichier d'un `formatVersion` plus récent que celui du mod est refusé.

## Couleurs

Le préfixe et le suffixe acceptent :

- les codes classiques : `&a`, `&6`, `&l`…
- les couleurs hexadécimales : `&#RRGGBB`.

## Plusieurs rangs et rangs temporaires

Un joueur peut avoir plusieurs rangs. Leurs permissions se combinent selon les [règles de résolution](permissions.md#resolution). Le rang d'affichage est celui de plus haut poids. Un rang donné avec une durée expire seul.

Un joueur sans rang (et sans rang par défaut) garde les noms vanilla dans le chat et le TAB.
