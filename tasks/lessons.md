# Leçons

Format : [date] | ce qui a mal tourné | cause | règle

- [2026-12] | `gradlew build` introuvable | run_command passe par cmd.exe, le dossier courant n'est pas dans le PATH | utiliser `.\gradlew`
- [2026-12] | Mixin `@Accessor` sur `CommandNode` : `ClassCastException` au runServer | Brigadier est chargé par le classloader de bootstrap, Mixin ne le transforme pas (le build, lui, passe) | pour une classe de bibliothèque hors Minecraft/mods : réflexion (`setAccessible`), et toujours lancer `runServer` pour valider un Mixin
- [2026-12] | `runServer` bloque la commande (stdin jamais fermé) | le pipe `echo stop` ne suffit pas, le serveur reste vivant | lancer en arrière-plan avec `start /b` et tuer le processus `java` ensuite, ne pas attendre le timeout
- [2026-12] | `create_file` refuse d'écraser | l'outil ne remplace pas un fichier existant | pour réécrire : `delete_file` puis `create_file` (ou `edit_file`)
- [2026-12-08] | Client lancé avec `&` dans un Bash au premier plan : semblait figé | confusion entre gel et échec de login ; le thread dump (`jstack`) a montré une boucle de rendu normale | pour un client « bloqué », prendre un `jstack` avant de conclure ; lancer les runs avec `run_in_background`
- [2026-12-08] | `runClient --quickPlayMultiplayer localhost` vers `runServer` : login expiré après 30 s, client en « vanilla impl connection » | cause non prouvée (le quick play semble sauter le ping qui identifie un serveur Forge) | pour un test sans clic, utiliser `-PquickPlayWorld=<monde>` (solo, connexion locale) ; les changements à chaud se déclenchent par une expiration de rang préparée dans `players.json`
- [2026-12-08] | Filtre `-notmatch 'Gradle'` pour exclure les wrappers : n'a arrêté aucune JVM de jeu | leur ligne de commande contient aussi des chemins `.gradle` | identifier les JVM de jeu par `forgeclient` / `forgeserver` + `erinium_rank_renewed`
