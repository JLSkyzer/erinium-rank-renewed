# API pour développeurs

L'API est dans le package `fr.eriniumgroup.api`. Elle ne dépend d'aucun package interne du mod, et sa version suit le versionnage sémantique (`RankAPI.API_VERSION`, actuellement `1.1.0`). Une rupture de signature n'arrive qu'avec une version majeure.

> Elle s'utilise **côté serveur** : c'est le serveur qui décide.

## Dépendre du mod

Le mod est publié sur le dépôt Maven **https://maven.eriniumlab.com/releases**. Dans votre `build.gradle` (ForgeGradle 6) :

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

Le jar publié est réobfusqué : `fg.deobf` le remappe vers vos mappings. Le jar des sources est publié aussi.

Ajoutez ensuite la dépendance dans votre `mods.toml` :

```toml
[[dependencies.monmod]]
    modId="erinium_rank_renewed"
    mandatory=true
    versionRange="[1,)"
    ordering="NONE"
    side="BOTH"
```

Mettre `mandatory=false` si votre mod doit fonctionner sans lui : dans ce cas, n'appelez l'API que si `ModList.get().isLoaded("erinium_rank_renewed")`.

## Déclarer une permission

Une `PermissionKey<T>` porte le nœud, le type, la valeur par défaut et une description. Le registre `PermissionKeys` les rend visibles pour l'autocomplétion de `/rank`.

```java
public final class MesPermissions {
    public static final PermissionKey<Boolean> ZONE_ACCESS =
            PermissionKeys.register(PermissionKey.bool("monmod.zone.spawn.access", true, "Entrer dans le spawn"));

    public static final PermissionKey<Integer> HOME_MAX =
            PermissionKeys.register(PermissionKey.integer("monmod.home.max", 1, "Nombre maximum de homes"));

    private MesPermissions() {}
}
```

Constructeurs disponibles : `bool`, `integer`, `doubleKey`, `floatKey`, `string`, `id` (valeur de type `ResourceLocation`, pour un item ou un bloc).

Réenregistrer un nœud avec le même type est sans effet ; avec un autre type, une `IllegalArgumentException` est levée.

## Lire une permission

```java
int max = RankAPI.get(player, MesPermissions.HOME_MAX);

if (!RankAPI.hasPermission(player, "monmod.zone.spawn.access", true)) {
    // refuser l'entrée
}
```

- `get` renvoie la valeur résolue, sinon `defaultValue()` de la clé. Jamais `null`.
- `hasPermission(player, node, def)` est un raccourci booléen ; `def` est renvoyé si le nœud n'est défini nulle part.
- Les méthodes acceptent un `Player` ou un `UUID`.

Choisissez la valeur par défaut pour que **sans le mod de rangs, rien ne change** : c'est la règle de base de l'écosystème.

## Lire les rangs

```java
Optional<RankInfo> principal = RankAPI.getRank(player);   // rang d'affichage (plus haut poids)
List<RankInfo> tous = RankAPI.getRanks(player);           // du plus haut poids au plus bas
```

`RankInfo` est un `record` : `id`, `displayName`, `prefix`, `suffix`, `weight`, `color`.

`RankAPI.isReady()` indique si les rangs sont chargés.

## Événements

Postés sur `MinecraftForge.EVENT_BUS`, côté serveur, non annulables.

| Événement | Quand |
|---|---|
| `RankChangedEvent` | rangs d'un joueur modifiés (attribution, retrait, expiration) ou définition des rangs modifiée |
| `PermissionChangedEvent` | permissions effectives d'un joueur susceptibles d'avoir changé |

`getPlayer()` renvoie l'`UUID` concerné, ou `null` si tous les joueurs peuvent l'être.

```java
@SubscribeEvent
public void onPermissionChanged(PermissionChangedEvent e) {
    if (e.getPlayer() == null) cache.clear();
    else cache.remove(e.getPlayer());
}
```

Servez-vous-en pour invalider un cache qui dépend de `RankAPI`.

## Côté client (affichage uniquement)

Le serveur envoie à chaque joueur ses propres rangs et permissions à la connexion et après chaque
changement (rang donné ou retiré, expiration, permission modifiée). Lisez-les côté client avec
`ClientRankAPI`, **pour le joueur local uniquement** :

```java
if (ClientRankAPI.hasPermission("mymod.zone.spawn.enter", false)) { /* afficher le bouton */ }
int max = ClientRankAPI.get(HOME_MAX);
Optional<RankInfo> rank = ClientRankAPI.getRank();
```

Mêmes règles de résolution que le serveur. Tant que rien n'est reçu (serveur sans le mod, connexion en
cours, après déconnexion), chaque méthode retourne la valeur par défaut de l'appelant ;
`ClientRankAPI.isReady()` permet de le savoir. `ClientRanksSyncedEvent` est posté sur
`MinecraftForge.EVENT_BUS`, côté client, après chaque mise à jour : servez-vous-en pour rafraîchir un écran.

Un client modifié peut falsifier ces valeurs : utilisez-les pour les GUI et le rendu, jamais pour
autoriser une action. La copie côté client demande aussi le mod sur le client ; le canal réseau est déclaré optionnel, un client sans le mod n'est donc pas refusé à cause de lui.

## Bonnes pratiques

- Ne mettez jamais de décision de sécurité côté client.
- Ne conservez pas le résultat d'une lecture sans écouter `PermissionChangedEvent`.
- Ne tapez pas dans `fr.eriniumgroup` hors `api` : ces classes peuvent changer sans préavis.
