# Erinium Rank Renewed

Mod de **rangs + permissions** avec **API publique**, destiné à CurseForge et Modrinth (distribution communautaire).
Les autres mods s'en servent pour déclarer et lire leurs propres permissions (interaction item/bloc, zone, dimension, GUI…).

## Stack (état réel du dépôt)
- Minecraft **1.20.1**, Forge **47.4.29**, ForgeGradle 6, **Java 17**, mappings `official`
- Mixin 0.8.5 (déjà configuré : `erinium_rank_renewed.mixins.json`, package `fr.eriniumgroup.mixin`, liste `mixins` vide)
- `mod_id` = `erinium_rank_renewed`, `mod_group_id` = `fr.eriniumgroup`, classe principale `fr.eriniumgroup.Erinium_rank_renewed`
- `mod_authors` et `mod_description` sont vides dans `gradle.properties` : à remplir avant toute publication
- Le code actuel est le **template Forge** (bloc/item/onglet « example », `Config.java` d'exemple) : à supprimer, ne pas s'en inspirer

## Commandes
- Build : `gradlew build` (jar reobfusqué dans `build/libs`)
- Client / serveur de dev : `gradlew runClient`, `gradlew runServer`
- Le daemon Gradle est désactivé (`org.gradle.daemon=false`) : les builds sont lents, c'est normal
- Un mod Forge ne se valide pas par la seule compilation : lancer `runServer` (et `runClient` pour l'affichage) avant de dire « ça marche »

## Modèle de données

### Rang (`Rank`)
| Champ | Type | Rôle |
|---|---|---|
| `id` | string `[a-z0-9_]+` | identifiant unique, immuable |
| `displayName` | string | nom affiché |
| `prefix` / `suffix` | string (codes `&` ou composant JSON) | affichés autour du pseudo |
| `weight` | int | priorité : le plus haut gagne (affichage ET résolution des permissions) |
| `permissions` | map `nœud -> valeur typée` | voir ci-dessous |
| `parents` | liste d'`id` | héritage de rangs (détecter les cycles) |
| `isDefault` | boolean | rang donné automatiquement à tout nouveau joueur |
| `color` | couleur | couleur du pseudo / du nom de rang |
| `chatFormat` | string optionnel | format de chat propre au rang |
| `tabSortPriority` | int optionnel | ordre dans le TAB (par défaut = `weight`) |
| `hidden` | boolean | rang non affiché (prefix/suffix ignorés) |

Un joueur peut avoir **plusieurs rangs**, chacun avec une **expiration optionnelle** (rang temporaire).
Le rang d'affichage = celui de plus haut `weight`. Prévoir aussi des **permissions propres à un joueur** (surcharge).

### Permissions
Deux familles, même syntaxe `nœud = valeur` :

1. **Commandes** : `<modid>.command.<commande>` = `true|false`
   - `minecraft.command.gamemode`, `worldedit.command.set` (pour `//set`)
   - `true` sur une commande réservée aux OP : le joueur peut l'exécuter, elle s'affiche **blanche** avec autocomplétion
   - `false` sur une commande ouverte à tous : elle s'affiche **rouge** et est refusée
   - Absence de nœud = comportement vanilla/mod d'origine (ne jamais casser le comportement par défaut)
2. **Permissions custom** : `<modid>.<système>.<sous-système>.…` = valeur typée
   - Types : `boolean`, `int`, `double`, `float`, `string`, `ResourceLocation` (id d'item ou de bloc)
   - Exemples : `mymod.zone.spawn.enter = true`, `mymod.home.max = 5`, `mymod.tool.allowed = minecraft:diamond_pickaxe`

Règles de résolution (à implémenter dans UNE seule classe, testée) :
1. Surcharge joueur → 2. rangs par `weight` décroissant (avec parents) → 3. valeur par défaut fournie par l'appelant.
- Wildcards `mod.*` et `*` ; le nœud **le plus spécifique** gagne, à égalité `false` l'emporte.
- Le type demandé par l'appelant doit correspondre au type stocké ; sinon retourner le défaut et logger un avertissement (une seule fois).

## Architecture cible
```
fr.eriniumgroup
├─ api/         API publique STABLE (interfaces, PermissionKey<T>, events). Aucune dépendance interne.
├─ rank/        Rank, RankManager, stockage
├─ permission/  PermissionNode, résolution, valeurs typées
├─ command/     /rank …, wrapper des requirements Brigadier
├─ chat/        affichage chat / TAB
├─ network/     sync serveur -> client (SimpleChannel)
├─ mixin/       uniquement si aucun hook Forge n'existe
└─ Erinium_rank_renewed.java
```

### API publique (`fr.eriniumgroup.api`)
- Point d'entrée statique `RankAPI` (ou `ErRanks`) : `hasPermission(player, node)`, `get(player, PermissionKey<T>)`, `getRank(player)`, `getRanks(player)`, gestion des rangs
- `PermissionKey<T>` : `PermissionKey.bool("mymod.zone.spawn.enter", false)`, `.integer(...)`, `.string(...)`, `.id(...)` ; un mod **enregistre** ses clés (description, défaut, type) pour qu'elles apparaissent en autocomplétion et dans `/rank` — le registre est lisible même sans rang concerné
- Events Forge : `RankChangedEvent`, `PermissionChangedEvent`
- API utilisable côté **serveur** (autorité) ET côté **client** (copie synchronisée, pour GUI/rendu uniquement : jamais une décision de sécurité côté client)
- Compatibilité : versionner l'API (semver), ne jamais casser une signature publique sans bump majeur ; documenter avec Javadoc
- Distribution : publier l'API (Maven ou jar) ; les mods tiers déclarent la dépendance dans leur `mods.toml`

## Implémentation : décisions techniques
- **Commandes** : à `RegisterCommandsEvent` (priorité la plus basse), parcourir l'arbre Brigadier et remplacer le `requirement` de chaque nœud par un wrapper `source -> override(source, nœud) ?? requirementOriginal`. `CommandNode.requirement` est `final` : passer par un Mixin `@Accessor @Mutable`.
  - Le serveur n'envoie au client que les nœuds dont le requirement passe (`Commands.sendCommands`) : c'est ce qui produit blanc/rouge + autocomplétion. Pas de code client nécessaire.
  - À chaque changement de rang/permission : `server.getCommands().sendCommands(player)` pour rafraîchir.
  - Déduire le `<modid>` d'une commande : table vanilla (`minecraft`) + table configurable d'alias pour les mods tiers (`//set` -> `worldedit`). Prévoir un fichier de mapping, car Brigadier ne porte pas l'identité du mod.
- **Chat** : `PlayerEvent.NameFormat` -> `prefix + pseudo + suffix` (Forge). Appeler `player.refreshDisplayName()` au changement de rang. Ne pas annuler `ServerChatEvent` pour rediffuser (casse le chat signé).
- **TAB** : `PlayerEvent.TabListNameFormat` -> `prefix + pseudo` **sans suffix**. Appeler `player.refreshTabListName()`.
- **Stockage** : JSON dans le dossier du monde (`<world>/erinium_rank/ranks/*.json`, `players.json`), écriture atomique (fichier temporaire puis rename), chargement au `ServerStartingEvent`. Pas de dépendance à une base externe pour la v1 (interface de stockage pour en ajouter plus tard).
- **Réseau** : `SimpleChannel` ; envoyer au joueur ses permissions effectives à la connexion et à chaque changement.
- **Commande admin** `/rank` (niveau OP 4 par défaut, elle-même soumise à une permission `erinium_rank_renewed.command.rank`) : `create`, `delete`, `list`, `info`, `set <champ>`, `perm set|unset <rang> <nœud> [valeur]`, `give|remove <joueur> <rang> [durée]`, `reload`.

## Conventions de code
- Packages en `fr.eriniumgroup`, nom de classe principal tel qu'il existe (`Erinium_rank_renewed`), ne pas le renommer sans mettre à jour `mods.toml` et `MODID`
- Tout le texte visible en jeu passe par des **clés de traduction** (`assets/erinium_rank_renewed/lang/en_us.json` + `fr_fr.json`)
- Logique serveur ≠ client : ne jamais importer `net.minecraft.client.*` hors des classes annotées `Dist.CLIENT` (le template actuel le fait, à nettoyer)
- Pas de singleton mutable accessible sans passer par l'API ; la résolution de permission doit être **thread-safe en lecture** et rapide (cache invalidé au changement)
- Mixin : n'en ajouter qu'en dernier recours, un par besoin, déclaré dans `erinium_rank_renewed.mixins.json`
- Aucun secret, aucun chemin personnel dans le dépôt

## Tests à avoir (au minimum)
- Résolution : priorité joueur > weight, héritage, cycle de parents, wildcard, égalité true/false, mauvais type
- Sérialisation JSON des rangs (aller-retour, champs manquants, version de format)
- En jeu : commande OP + `true` (blanche, exécutable), commande publique + `false` (rouge, refusée), changement de rang à chaud, suffix absent du TAB mais présent dans le chat

## Publication (CurseForge / Modrinth)
- Jar final = `build/libs/erinium_rank_renewed-<version>.jar`, version semver (`1.0-SNAPSHOT` actuel à remplacer)
- Choisir une vraie licence (actuellement `All Rights Reserved`) avant de publier, remplir auteurs/description/logo dans `mods.toml`
- Tenir un `CHANGELOG.md`

## Workflow de l'agent
- Lire `tasks/lessons.md` et `tasks/todo.md` s'ils existent avant de commencer ; ne les créer que pour un chantier multi-étapes
- Examiner le code réel avant de modifier ; vérifier les noms d'API Forge 1.20.1 / mappings officiels (ne pas supposer des signatures 1.21 ou NeoForge)
- Compiler (`gradlew build`) après chaque changement non trivial ; ne pas déclarer « terminé » sans preuve (build vert, `runServer` démarré, test en jeu si visuel)
- Ne pas committer sans `git status` préalable ; commits petits et explicites

## Feuille de route suggérée
1. Nettoyer le template ; squelette des packages ; modèle `Rank` + stockage JSON + tests
2. Résolution des permissions typées + API publique
3. `/rank` (gestion des rangs et permissions)
4. Chat prefix/suffix et TAB prefix
5. Wrapper des commandes (blanc/rouge) + mapping des modids
6. Sync client, rangs temporaires, événements, documentation de l'API, publication
