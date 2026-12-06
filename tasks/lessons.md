# Leçons

Format : [date] | ce qui a mal tourné | cause | règle

- [2026-12] | `gradlew build` introuvable | run_command passe par cmd.exe, le dossier courant n'est pas dans le PATH | utiliser `.\gradlew`
- [2026-12] | `create_file` refuse d'écraser | l'outil ne remplace pas un fichier existant | pour réécrire : `delete_file` puis `create_file` (ou `edit_file`)
