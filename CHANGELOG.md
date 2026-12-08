# Changelog

Format : [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/). L'API publique (`fr.eriniumgroup.api`) suit le versionnage sémantique.

## [Non publié]

## [1.0.1] - 2026-12-08

### Ajouté
- Logo du mod (liste des mods en jeu, README), généré par `tools/logo.py`.

## [1.0.0] - 2026-12-08

### API (`fr.eriniumgroup.api`, version 1.1.0)
- `ClientRankAPI` : rangs et permissions du joueur local côté client (affichage uniquement), mis à jour à la connexion et à chaque changement ; `ClientRanksSyncedEvent`.
- `RankAPI` : `get(player, PermissionKey)`, `hasPermission`, `getRank`, `getRanks` (retournent la valeur par défaut de l'appelant tant que les rangs ne sont pas chargés).
- `PermissionKey<T>` (`bool`, `integer`, `doubleKey`, `floatKey`, `string`, `id`) et registre `PermissionKeys`.
- `RankInfo`, SPI `RankProvider`.
- Événements Forge `RankChangedEvent` et `PermissionChangedEvent`.

### Distribution
- Version 1.0.0 (semver), nom affiché « Erinium Rank Renewed ».
- Publication Maven préparée : `fr.eriniumgroup:erinium_rank_renewed` (jar réobfusqué + sources) sur `https://maven.eriniumlab.com/releases` (`gradlew publish`).

### Interne
- Synchronisation serveur → client (`SimpleChannel` optionnel des deux côtés, instantané JSON des rangs effectifs + parents et des surcharges du joueur).
- `gradlew runClient -PquickPlayWorld=<monde>` ouvre directement un monde solo (tests sans clic).
- Modèle `Rank`, stockage JSON (un fichier par rang + `players.json`), résolveur de permissions, `RankManager`.
