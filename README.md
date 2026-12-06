# Erinium Rank Renewed

Mod **Forge 1.20.1** (Java 17) de **rangs** et de **permissions typées**, avec une **API publique** pour les autres mods.

- Rangs avec préfixe, suffixe, poids, parents et permissions.
- Préfixe et suffixe dans le **chat** ; préfixe seul dans la **liste TAB**.
- Permissions de commandes `<modid>.command.<commande>` : une commande autorisée s'affiche en blanc avec autocomplétion, une commande refusée s'affiche en rouge, quel que soit le niveau OP.
- Permissions typées (booléen, entier, décimal, texte, id d'item ou de bloc) lisibles depuis n'importe quel mod via l'API.
- Rangs temporaires, permissions propres à un joueur, héritage entre rangs.

> Le mod ne change rien tant qu'aucune permission n'est définie : sans nœud, le comportement vanilla reste celui d'origine.

## Documentation

| Page | Contenu |
|---|---|
| [Démarrage](docs/getting-started.md) | Installation, premier rang, où sont les fichiers |
| [Commande `/rank`](docs/commands.md) | Toutes les sous-commandes |
| [Rangs](docs/ranks.md) | Champs, format JSON, couleurs, rangs temporaires |
| [Permissions](docs/permissions.md) | Nœuds, types, règles de résolution, commandes en blanc/rouge |
| [API pour développeurs](docs/api.md) | Lire une permission, déclarer des clés, événements |

## Compiler

```
gradlew build
```

Le build lance aussi les tests JUnit. `gradlew runServer` et `gradlew runClient` lancent un serveur et un client de développement.

## Contribuer

Les conventions du dépôt et la feuille de route sont dans [`CLAUDE.md`](CLAUDE.md). Les changements notables sont dans [`CHANGELOG.md`](CHANGELOG.md).

## Licence

[MIT](LICENSE)
