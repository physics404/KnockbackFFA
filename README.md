<p align="center"><img src="docs/logo.svg" width="160" alt="KnockbackFFA"></p>

# KnockbackFFA

Plugin Knockback FFA pour PaperSpigot 1.8.8 : faites tomber les autres joueurs dans le vide avec un bâton Knockback. Les statistiques sont stockées dans ClickHouse.

## Fonctionnalités

- **Kit** donné à la connexion et à chaque réapparition : bâton Knockback, arc Frappe + Infinité (niveaux réglables, II par défaut), 64 blocs de grès infinis. Les objets ne peuvent pas être jetés.
- **Menu de kit** (`/kit menu`) : chaque joueur range ses objets dans la barre d'action comme il veut. La disposition est sauvegardée par joueur dans `kits.yml`.
- **Blocs** : posés par les joueurs, ils disparaissent après 5 secondes. Le reste de la map est protégé.
- **Zone protégée** : autour du spawn (10 blocs par défaut), à la hauteur du spawn et au-dessus. On ne peut pas y frapper.
- **Combat** : les coups repoussent sans faire de dégâts (force du recul réglable). Les chutes ne blessent pas. On meurt sous Y=0.
- **Réapparition instantanée**, sans écran de mort.
- **Statistiques** : kills, morts et K/D. Le kill revient au dernier joueur qui vous a frappé dans les 5 secondes.
- **Niveaux** : un niveau tous les 10 kills, jusqu'au niveau 100. Le niveau s'affiche dans le chat et un level up est annoncé à tout le serveur.
- **Prestige** (`/prestige`) : au niveau 100, le niveau repasse à 1 et le prestige augmente. Kills, morts et K/D sont conservés.
- **Killstreak** : annoncé à 5, 10, 15 et 20 kills d'affilée, remis à zéro à la mort.
- **Scoreboard** avec le niveau, les stats et le killstreak du joueur.
- **Hologramme** du top 10, mis à jour toutes les 30 secondes.

## Prérequis

- Serveur PaperSpigot 1.8.8 sous Java 8
- ClickHouse 
- [HolographicDisplays](https://dev.bukkit.org/projects/holographic-displays) 3.x, pour l'hologramme du classement

## Installation

1. Construire le plugin (voir plus bas), puis copier `build/libs/KnockbackFFA-<version>-all.jar` dans `plugins/`.
2. Démarrer le serveur une fois pour générer `plugins/KnockbackFFA/config.yml` et `messages.yml`.
3. Remplir les sections `clickhouse` et `player-spawn`, puis redémarrer. La table `kbffa_events` est créée automatiquement.
4. En jeu, se placer à l'endroit voulu et taper `/setleaderboard`.

Si ClickHouse est injoignable au démarrage, le plugin se désactive et affiche l'erreur dans la console.

## Configuration

```yaml
clickhouse:
  url: "http://localhost:8123"
  database: "kbffa"
  user: "default"
  password: "..."
leaderboard:          # rempli par /setleaderboard
  world: "world"
  x: -885.5
  y: 40
  z: 128.5
player-spawn:
  spawn-protection: 10  # rayon de la zone protégée
  world: "world"
  x: -885
  y: 37
  z: 132
knockback:
  punch-y: 0.5          # recul vertical
  threshold: 1.6        # recul horizontal
kit:                    # niveaux d'enchantement
  stick:
    knockback: 2
  bow:
    knockback: 2
```

Tous les textes du plugin sont dans `messages.yml` (codes couleur avec `&`, variables entre `{}`). Une clé absente du fichier du serveur, par exemple après une mise à jour, prend la valeur fournie dans le jar.

`kits.yml` contient la disposition du kit de chaque joueur. Il est rempli par `/kit menu`.

## Commandes

| Commande | Permission | Effet |
|---|---|---|
| `/kit menu` | aucune | Ouvre le menu pour ranger son kit. Il faut garder les 4 objets dans le menu pour que la disposition soit sauvegardée |
| `/prestige` | aucune | Passe au prestige suivant, au niveau 100 |
| `/setleaderboard` | `knockbackffa.admin` (OP) | Place l'hologramme du classement à votre position |

Les joueurs en créatif peuvent casser et poser n'importe quel bloc, pour construire la map.

## Compilation

Gradle 9 doit tourner sous Java 17 ou plus. Le plugin, lui, est compilé pour Java 8 :

```bash
JAVA_HOME=/chemin/vers/jdk-17+ gradle build
```

Le jar à déployer est `build/libs/KnockbackFFA-<version>-all.jar` : il contient le client ClickHouse. `gradle runServer` lance un serveur 1.8.8 de test.
