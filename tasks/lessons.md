# Leçons

Format : [date] | ce qui a mal tourné | cause | règle

- [2026-12] | `gradlew build` introuvable | run_command passe par cmd.exe, le dossier courant n'est pas dans le PATH | utiliser `.\gradlew`
- [2026-12] | Mixin `@Accessor` sur `CommandNode` : `ClassCastException` au runServer | Brigadier est chargé par le classloader de bootstrap, Mixin ne le transforme pas (le build, lui, passe) | pour une classe de bibliothèque hors Minecraft/mods : réflexion (`setAccessible`), et toujours lancer `runServer` pour valider un Mixin
- [2026-12] | `runServer` bloque la commande (stdin jamais fermé) | le pipe `echo stop` ne suffit pas, le serveur reste vivant | lancer en arrière-plan avec `start /b` et tuer le processus `java` ensuite, ne pas attendre le timeout
- [2026-12] | `create_file` refuse d'écraser | l'outil ne remplace pas un fichier existant | pour réécrire : `delete_file` puis `create_file` (ou `edit_file`)
