# Commande `/rank`

Réservée aux OP de niveau 4. Les textes sont traduits (anglais et français).

| Commande | Effet |
|---|---|
| `/rank list` | Liste les rangs |
| `/rank info <rang>` | Détail d'un rang |
| `/rank create <id> [weight]` | Crée un rang (poids 0 par défaut) |
| `/rank delete <rang>` | Supprime un rang, et le retire de ses parents et des joueurs |
| `/rank reload` | Relit les fichiers du disque |
| `/rank set <rang> displayname <texte>` | Nom affiché |
| `/rank set <rang> prefix <texte>` | Préfixe (chat et TAB) |
| `/rank set <rang> suffix <texte>` | Suffixe (chat uniquement) |
| `/rank set <rang> color <couleur>` | Couleur du pseudo |
| `/rank set <rang> chatformat <texte>` | Format de chat propre au rang |
| `/rank set <rang> weight <entier>` | Poids |
| `/rank set <rang> default <true\|false>` | Rang appliqué à tous les joueurs |
| `/rank set <rang> hidden <true\|false>` | Masque préfixe et suffixe |
| `/rank set <rang> parents add <parent>` | Ajoute un parent |
| `/rank set <rang> parents remove <parent>` | Retire un parent |
| `/rank perm set <rang> <nœud> <valeur>` | Définit une permission du rang |
| `/rank perm unset <rang> <nœud>` | Retire une permission du rang |
| `/rank give <joueur> <rang> [durée]` | Donne un rang, éventuellement temporaire |
| `/rank remove <joueur> <rang>` | Retire un rang |
| `/rank player <joueur>` | Rangs et permissions d'un joueur |
| `/rank player <joueur> set <nœud> <valeur>` | Permission propre au joueur |
| `/rank player <joueur> unset <nœud>` | Retire cette permission |

## Durées

Unités : `s` secondes, `m` minutes, `h` heures, `d` jours, `w` semaines. Elles se combinent : `30m`, `12h`, `7d`, `1w2d12h`. La durée doit être strictement positive.

```
/rank give Steve vip 7d
```

Le rang expire tout seul ; la purge tourne toutes les 10 secondes.

## Valeurs de permission

Pour `perm set` et `player set`, le type est déduit du texte saisi :

| Saisie | Type |
|---|---|
| `true`, `false` | `boolean` |
| `5`, `-2` | `int` |
| `1.5` | `double` |
| `1.5f`, `2f` | `float` |
| `minecraft:diamond` | `id` |
| tout le reste | `string` |
