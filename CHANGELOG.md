# Changelog

Format : [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/). L'API publique (`fr.eriniumgroup.api`) suit le versionnage sémantique.

## [Non publié]

### API (`fr.eriniumgroup.api`, version 1.0.0)
- `RankAPI` : `get(player, PermissionKey)`, `hasPermission`, `getRank`, `getRanks` (retournent la valeur par défaut de l'appelant tant que les rangs ne sont pas chargés).
- `PermissionKey<T>` (`bool`, `integer`, `doubleKey`, `floatKey`, `string`, `id`) et registre `PermissionKeys`.
- `RankInfo`, SPI `RankProvider`.
- Événements Forge `RankChangedEvent` et `PermissionChangedEvent`.

### Interne
- Modèle `Rank`, stockage JSON (un fichier par rang + `players.json`), résolveur de permissions, `RankManager`.
