# Suivi — Erinium Rank Renewed

Feuille de route complète : voir `CLAUDE.md`.

## Étape 1 — Modèle + stockage (FAIT)
- [x] Template Forge supprimé (Config, bloc/item/onglet d'exemple)
- [x] `PermissionValue` (boolean/int/double/float/string/id), sans dépendance Minecraft
- [x] `Rank` immuable + builder, validation des ids et nœuds
- [x] `RankSerializer` (JSON, `formatVersion`, champs optionnels)
- [x] `RankStorage` (un fichier par rang, écriture atomique, fichier corrompu ignoré)
- [x] JUnit 5 ajouté ; 14 tests verts

## Fin étape 1 (FAIT)
- [x] `PlayerData` + `PlayerDataStorage` (`players.json`, expiration, fichier corrompu = erreur, jamais écrasé)
- [x] Branchement serveur : `ServerLifecycle` (`<world>/erinium_rank/`) — si le chargement échoue, le mod reste inactif

## Étape 2 — Résolution + API (FAIT, 52 tests)
- [x] `PermissionResolver` (joueur > weight > parents ; spécifique > wildcard ; false l'emporte ; cache)
- [x] `RankManager` (CRUD, cycles, suppression en cascade, expiration, listeners)
- [x] API publique : `RankAPI`, `PermissionKey<T>`, `PermissionKeys` (registre), `RankInfo`, SPI `RankProvider`
- [x] Événements Forge `RankChangedEvent` / `PermissionChangedEvent` + purge des rangs expirés toutes les 10 s (`ServerLifecycle`)
- [ ] Non vérifié en jeu (`runServer` pas lancé)

## Étape 3 — `/rank` (CODÉ, build vert, NON testé en jeu)
- [x] `RankCommand` (arbre Brigadier, OP 4) + `RankActions` (logique, erreurs en messages traduits)
- [x] list, info, create, delete, set <champ>, parents add/remove, perm set/unset, give/remove [durée], player <joueur> [set|unset], reload
- [x] Langues en_us + fr_fr
- [ ] Test en jeu : `runServer` demande d'accepter l'EULA Mojang (décision de l'utilisateur)
- [ ] Pas de test unitaire sur les commandes (dépendent de Minecraft)

## Étape 4 — Chat / TAB (CODÉ, build vert, NON testé en jeu)
- [x] `ChatTabHandler` : `NameFormat` (prefix+pseudo+suffix), `TabListNameFormat` (prefix+pseudo, jamais suffix)
- [x] `RankText` : codes `&`, `&#RRGGBB`, couleur du pseudo, rang `hidden` = pas d'affichage
- [x] Rafraîchissement à la connexion et sur `RankChangedEvent`
- [ ] Vérifier en jeu : suffix absent du TAB, présent dans le chat

## Étape 5 — Blanc/rouge des commandes (CODÉ, démarrage serveur vérifié, comportement NON testé avec un joueur)
- [x] `CommandModMapping` (table modid, `config/erinium_rank_renewed/command_mapping.json`) + 6 tests
- [x] `CommandPermissionHandler` : wrapper de requirement (`<modid>.command.<nom>`), `sendCommands` sur changement
- [x] `RequirementAccess` (réflexion) à la place du Mixin : Mixin inapplicable à Brigadier (ClassCastException constatée)
- [x] `runServer` : 84 commandes enveloppées, aucune erreur
- [ ] Vérifier avec un client : OP + `minecraft.command.gamemode=true` blanc ; commande ouverte + false rouge
- [ ] Les sous-commandes ne sont pas filtrées individuellement (seule la racine l'est)

## Étape 6 — Synchro client (FAIT, vérifié en jeu en solo)
- [x] `PlayerSnapshot` (rangs effectifs + parents, surcharges) + `SnapshotRankProvider` : même résolveur que le serveur ; 5 tests
- [x] `ClientRankAPI` + `ClientRanksSyncedEvent` (API 1.1.0), effacé à la déconnexion
- [x] `RankNetwork` (`acceptMissingOr`), `PermissionSync` (connexion + `PermissionChangedEvent`)
- [x] En jeu (solo, `-PquickPlayWorld`) : synchro à la connexion `[admin, vip, joueur]`, puis à l'expiration d'admin `[vip, joueur]`
- [ ] Non vérifié sur serveur dédié avec un vrai client (le quick play multijoueur échoue au login, voir lessons) ni avec un client sans le mod
- [x] Rangs temporaires et événements : déjà faits à l'étape 2

## Prochaine étape
- [ ] Publication (voir « Avant publication »)

## Avant publication
- [x] `mod_authors`, `mod_description`, licence MIT, version 1.0.0, nom affiché
- [x] `maven-publish` (jar réobfusqué + sources, POM sans dépendance) ; vérifié par `publishToMavenLocal` + un mod consommateur `fg.deobf` qui compile
- [x] 1.0.0 publiée sur maven.eriniumlab.com (jeton `erinium-rank` créé par Killian) ; jar servi identique à `build/libs` (sha1), mod consommateur compilé en ne déclarant que ce dépôt
- [x] Logo validé par Killian : `src/main/resources/erinium_rank_renewed.png` + `logoFile` (sera dans la prochaine version publiée)
  
## Tests à faire par Killian (avec un client)
Vu le 2026-12-08 en solo : message de connexion « [Admin] Dev # » (prefix + suffix appliqués au nom).
Tests à faire par Killian : gamemode blanc (non-OP + true), rouge (OP + false), chat prefix/suffix, TAB prefix+pseudo. 

## Publication 1.0.1 (08/12/2026)
- [x] CurseForge : projet 1862265 créé, fichier 1.0.1 envoyé (en traitement puis modération)
- [x] Modrinth : projet `erinium-rank-renewed`, version 1.0.1, déclaration « contenu généré par IA » (validée par Killian), soumis à la modération
- [ ] Resserrer `versionRange` Minecraft dans `mods.toml` (`[1.20.1,1.21)` → `[1.20.1]`) : Modrinth en déduit 1.20.1 à 1.20.6
- [ ] Suivre les deux modérations ; ajouter une image de galerie (suggestion Modrinth)
