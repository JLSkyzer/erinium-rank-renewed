<img src="src/main/resources/erinium_rank_renewed.png" alt="Erinium Rank Renewed" width="128" align="right">

# Erinium Rank Renewed

Mod **Forge 1.20.1** (Java 17) de **rangs** et de **permissions typées**, avec une **API publique** pour les autres mods.

- Rangs avec préfixe, suffixe, poids, parents et permissions.
- Préfixe et suffixe dans le **chat** ; préfixe seul dans la **liste TAB**.
- Permissions de commandes `<modid>.command.<commande>` : une commande autorisée s'affiche en blanc avec autocomplétion, une commande refusée s'affiche en rouge, quel que soit le niveau OP.
- Permissions typées (booléen, entier, décimal, texte, id d'item ou de bloc) lisibles depuis n'importe quel mod via l'API.
- Rangs temporaires, permissions propres à un joueur, héritage entre rangs.

> Le mod ne change rien tant qu'aucune permission n'est définie : sans nœud, le comportement vanilla reste celui d'origine.

## Documentation / Docs

**Site (English / Français) : https://jlskyzer.github.io/erinium-rank-renewed/**

Les sources sont dans [`docs/`](docs/) (`*.md` anglais, `*.fr.md` français). Aperçu local :

```
pip install mkdocs-material mkdocs-static-i18n
python -m mkdocs serve
```

## Utiliser l'API dans votre mod / Using the API in your mod

Le mod est publié sur le dépôt Maven **https://maven.eriniumlab.com/releases** (Forge 1.20.1, ForgeGradle 6). Dans votre `build.gradle` :

```groovy
repositories {
    maven {
        name = 'EriniumLab'
        url = 'https://maven.eriniumlab.com/releases'
        content { includeGroup 'fr.eriniumgroup' }
    }
}

dependencies {
    implementation fg.deobf('fr.eriniumgroup:erinium_rank_renewed:1.0.0')
}
```

Le jar publié est réobfusqué : `fg.deobf` le remappe vers vos mappings. Les sources sont publiées aussi (navigation dans l'API depuis l'IDE).
Déclarez ensuite la dépendance dans votre `mods.toml` et lisez le [guide de l'API](https://jlskyzer.github.io/erinium-rank-renewed/fr/api/).

## Compiler

```
gradlew build
```

Le build lance aussi les tests JUnit. `gradlew runServer` et `gradlew runClient` lancent un serveur et un client de développement.

## Contribuer

Les conventions du dépôt et la feuille de route sont dans [`CLAUDE.md`](CLAUDE.md). Les changements notables sont dans [`CHANGELOG.md`](CHANGELOG.md).

## Licence

[MIT](LICENSE)
