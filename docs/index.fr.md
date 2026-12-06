# Erinium Rank Renewed

Mod **Forge 1.20.1** (Java 17) de **rangs** et de **permissions typées**, avec une **API publique** pour les autres mods.

- Rangs avec préfixe, suffixe, poids, parents et permissions.
- Préfixe et suffixe dans le **chat** ; préfixe seul dans la **liste TAB**.
- Permissions de commandes `<modid>.command.<commande>` : une commande autorisée s'affiche en blanc avec autocomplétion, une commande refusée s'affiche en rouge, quel que soit le niveau OP.
- Permissions typées (booléen, entier, décimal, texte, id d'item ou de bloc) lisibles depuis n'importe quel mod via l'API.
- Rangs temporaires, permissions propres à un joueur, héritage entre rangs.

!!! note
    Le mod ne change rien tant qu'aucune permission n'est définie : sans nœud, le comportement vanilla reste celui d'origine.

## Documentation

| Page | Contenu |
|---|---|
| [Démarrage](getting-started.md) | Installation, premier rang, où sont les fichiers |
| [Commande `/rank`](commands.md) | Toutes les sous-commandes |
| [Rangs](ranks.md) | Champs, format JSON, couleurs, rangs temporaires |
| [Permissions](permissions.md) | Nœuds, types, règles de résolution, commandes en blanc/rouge |
| [API pour développeurs](api.md) | Lire une permission, déclarer des clés, événements |

## Liens

- [Code source](https://github.com/JLSkyzer/erinium-rank-renewed)
- [Changelog](https://github.com/JLSkyzer/erinium-rank-renewed/blob/master/CHANGELOG.md)
- Licence : [MIT](https://github.com/JLSkyzer/erinium-rank-renewed/blob/master/LICENSE)
