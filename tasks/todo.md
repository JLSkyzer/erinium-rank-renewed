# Suivi — Erinium Rank Renewed

Feuille de route complète : voir `CLAUDE.md`.

## Étape 1 — Modèle + stockage (FAIT)
- [x] Template Forge supprimé (Config, bloc/item/onglet d'exemple)
- [x] `PermissionValue` (boolean/int/double/float/string/id), sans dépendance Minecraft
- [x] `Rank` immuable + builder, validation des ids et nœuds
- [x] `RankSerializer` (JSON, `formatVersion`, champs optionnels)
- [x] `RankStorage` (un fichier par rang, écriture atomique, fichier corrompu ignoré)
- [x] JUnit 5 ajouté ; 14 tests verts

## Restant de l'étape 1
- [ ] Brancher `RankStorage` au cycle de vie serveur (`ServerStartingEvent`, dossier `<world>/erinium_rank/ranks`) — avec `RankManager` (étape 2)
- [ ] Stockage des rangs par joueur (`players.json`, expiration)

## Prochaine étape
- [ ] Étape 2 : résolution des permissions (une classe, testée) + API publique

## Avant publication
- [ ] Remplir `mod_authors`, `mod_description`, choisir la licence, version semver
