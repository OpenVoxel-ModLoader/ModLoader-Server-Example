# OpenVoxel ModLoader — server plugin example: Hunger Games

[English](#english) · [Español](#español)

## English

A small mini-game plugin for OpenVoxel **0.0.8-Debug** that shows the
[ModLoader-Server](https://github.com/OpenVoxel-ModLoader/ModLoader-Server) plugin API
(`com.happyuky7.openvoxelmoding.server.api`, ModLoader 1.2.0-pre1) on top of the official one
(`net.openvoxel.server.plugin.*`). Works with vanilla clients; ModLoader clients also get titles,
action bar, sidebar and Tab completion.

| Command | Effect |
|---------|--------|
| `/hg start [radius]` | Spreads every online player in a circle around the starter, heals them, gives 3 "tribute rations", counts down, grace period (no PvP), then last player standing wins. |
| `/hg stop` | Cancels the current game. |
| `/hg status` | Shows the state and the number of tributes alive. |

What it demonstrates (`src/.../HungerGames.java`):

| API | Used for |
|-----|----------|
| `ModLoader.command(this, "hg")...register()` | permission `hungergames.command.hg` (granted by default), usage, Tab completion of `start/stop/status` and radius |
| `ModItems.of(this).item("tribute_ration").texture(...).food(4)` | a **native item** with its own texture (`resources/textures/tribute_ration.png`), synced to every client; eating heals 4 |
| `ModItems.give(player, material, count)` | gives the rations (hotbar first, like `/give`) |
| `Tasks.countdown(...)`, `Task.cancel()` | countdown and grace period |
| `ModLoader.sendTitle / sendActionBar / setSidebar / clearSidebar` | HUD for ModLoader clients |
| `PlayerMeleeEvent` | cancels weapon hits during the grace period |
| `ModdedClientJoinEvent` | welcome title for ModLoader clients |
| `Configs.load(this, "config.yml")` | `plugins/HungerGames/config.yml` with defaults from the jar |

`resources/plugin.yml` has `depend: [ModLoader]` because the plugin calls the API directly. A plugin
that only uses ModLoader when present uses `softdepend: [ModLoader]`, checks
`VoxelServer.getPluginManager().getPlugin("ModLoader") != null` and keeps the ModLoader calls in a
separate class (so they are only loaded when ModLoader is there).

### Install

Copy `HungerGames.jar` into `ModLoader-Server/mods/` (copied to `plugins/` on start) or straight
into `plugins/`.

### Build

```
build.bat   /   ./build.sh      # -> dist/HungerGames.jar
```

Requires JDK 11+, the game jar (`OPENVOXEL_GAME_JAR`, or `../ModLoader-Server/server/openvoxel.jar`,
or the launcher folder) and the ModLoader server jar (`MODLOADER_SERVER_JAR`, or the newest
`../ModLoader-Server/dist/ModLoader-v*-vgame-0.0.8-Debug-server.jar`).

## Español

Mini-juego de ejemplo para OpenVoxel **0.0.8-Debug** que muestra la API de plugins de
[ModLoader-Server](https://github.com/OpenVoxel-ModLoader/ModLoader-Server) sobre la oficial.
Funciona con clientes sin ModLoader; los clientes ModLoader además ven títulos, action bar,
sidebar y autocompletado con Tab.

| Comando | Efecto |
|---------|--------|
| `/hg start [radio]` | Reparte a los jugadores en círculo, los cura, les da 3 "raciones", cuenta atrás, periodo de gracia (sin PvP) y gana el último en pie. |
| `/hg stop` | Cancela la partida. |
| `/hg status` | Muestra el estado y los tributos vivos. |

Muestra: `ModLoader.command` (permiso, uso, autocompletado), `ModItems` (ítem nativo con textura
propia, comida), `ModItems.give`, `Tasks.countdown`, títulos/action bar/sidebar,
`PlayerMeleeEvent` (sin golpes en la gracia), `ModdedClientJoinEvent` y `Configs.load`
(`plugins/HungerGames/config.yml`). `plugin.yml` usa `depend: [ModLoader]` porque llama a la API
directamente; un plugin que la use solo si existe usaría `softdepend: [ModLoader]`, comprobaría
`VoxelServer.getPluginManager().getPlugin("ModLoader") != null` y pondría las llamadas a ModLoader
en una clase aparte.

### Instalar y compilar

Copia `HungerGames.jar` a `ModLoader-Server/mods/` o a `plugins/`. Compilar: `build.bat` /
`./build.sh` (necesita JDK 11+, el jar del juego `OPENVOXEL_GAME_JAR` y el jar del servidor
ModLoader `MODLOADER_SERVER_JAR`; ambos se buscan solos junto a este repo).
