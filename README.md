<p align="center"><img src="docs/logo.svg" width="160" alt="KnockbackFFA"></p>

# KnockbackFFA

Plugin Knockback FFA pour PaperSpigot 1.8.8 : faites tomber les autres joueurs dans le vide avec un bâton Knockback. Les statistiques sont stockées dans ClickHouse.

## Fonctionnalités

- **Kit** donné à la connexion et à chaque réapparition : bâton Knockback II, arc Frappe II + Infinité, 64 blocs de grès infinis. Les objets ne peuvent pas être jetés.
- **Blocs** : posés par les joueurs, ils disparaissent après 5 secondes. Le reste de la map est protégé.
- **Zone protégée** : 10 blocs autour du spawn, à la hauteur du spawn et au-dessus. On ne peut pas y frapper.
- **Combat** : les coups repoussent sans faire de dégâts. Les chutes ne blessent pas. On meurt sous Y=0.
- **Réapparition instantanée**, sans écran de mort.
- **Statistiques** : kills, morts et K/D. Le kill revient au dernier joueur qui vous a frappé dans les 5 secondes.
- **Scoreboard** avec les stats du joueur.
- **Hologramme** du top 10, mis à jour toutes les 30 secondes.

## Prérequis

- Serveur PaperSpigot 1.8.8 sous Java 8
- ClickHouse 
- [HolographicDisplays](https://dev.bukkit.org/projects/holographic-displays) 3.x, pour l'hologramme du classement

## Installation

1. Construire le plugin (voir plus bas), puis copier `build/libs/KnockbackFFA-<version>-all.jar` dans `plugins/`.
2. Démarrer le serveur une fois pour générer `plugins/KnockbackFFA/config.yml`.
3. Remplir la section `clickhouse`, puis redémarrer. La table `kbffa_events` est créée automatiquement.
4. En jeu, se placer à l'endroit voulu et taper `/setleaderboard`.

Si ClickHouse est injoignable au démarrage, le plugin se désactive et affiche l'erreur dans la console.

## Configuration

```yaml
clickhouse:
  url: "http://localhost:8123"
  database: "kbffa"
  user: "default"
  password: "..."
leaderboard:      # rempli par /setleaderboard
  world: "world"
  x: -885.5
  y: 40
  z: 128.5
```

Le spawn (`-885, 37, 132`) et le rayon de la zone protégée sont définis dans `PlayerInteractListener`.

## Commandes

| Commande | Permission | Effet |
|---|---|---|
| `/setleaderboard` | `knockbackffa.admin` (OP) | Place l'hologramme du classement à votre position |

Les joueurs en créatif peuvent casser et poser n'importe quel bloc, pour construire la map.

## Compilation

Gradle 9 doit tourner sous Java 17 ou plus. Le plugin, lui, est compilé pour Java 8 :

```bash
JAVA_HOME=/chemin/vers/jdk-17+ gradle build
```

Le jar à déployer est `build/libs/KnockbackFFA-<version>-all.jar` : il contient le client ClickHouse. `gradle runServer` lance un serveur 1.8.8 de test.
