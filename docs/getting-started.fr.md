# Démarrage

## Prérequis

- Minecraft **1.20.1**, Forge **47.x** ou plus récent (série 1.20.1), Java 17.
- Le mod est nécessaire côté **serveur**. Il décide de tout : le client ne fait qu'afficher.

## Installation

Déposer le jar dans le dossier `mods/` du serveur, puis démarrer. Au premier lancement, le mod crée :

| Chemin | Rôle |
|---|---|
| `<monde>/erinium_rank/ranks/<id>.json` | un fichier par rang |
| `<monde>/erinium_rank/players.json` | rangs et permissions propres à chaque joueur |
| `config/erinium_rank_renewed/command_mapping.json` | table commande → mod (voir [Permissions](permissions.md)) |

Les rangs sont stockés **dans le monde** : copier le monde copie les rangs.

> Le mod ne crée **aucun rang** tout seul. Il faut en créer au moins un.

## Premier rang

En étant OP (niveau 4) :

```
/rank create vip 10
/rank set vip prefix "&6[VIP] "
/rank set vip suffix " &e*"
/rank give Steve vip
```

Résultat :

- **Chat** : `[VIP] Steve *: bonjour`
- **TAB** : `[VIP] Steve` (jamais de suffixe)

Pour qu'un rang s'applique à **tous** les joueurs, sans attribution, le marquer comme rang par défaut :

```
/rank set joueur default true
```

## Donner accès à une commande

```
/rank perm set vip minecraft.command.gamemode true
```

Un joueur `vip` non-OP voit `/gamemode` en blanc avec autocomplétion. Pour retirer une commande à un joueur, même OP :

```
/rank perm set vip minecraft.command.gamemode false
```

La commande devient rouge pour lui.

## Sauvegarde et rechargement

Les fichiers JSON peuvent être édités à la main. Appliquer les changements sans redémarrer :

```
/rank reload
```

Un fichier de rang invalide est signalé dans les logs et ignoré ; les autres rangs se chargent. Un `players.json` corrompu n'est jamais écrasé : le mod reste inactif et le dit dans les logs.
