<div align="center">

<img src="src/main/resources/assets/motorworks/icon.png" width="96" alt="Motorworks icon"/>

# Motorworks

**Drivable, paintable, pixel-perfect cars for Minecraft.**
Ten hand-built vehicles with real cabins, a proper driving model, cruise control and a gearbox, all drawn in a
blocky style that fits right into vanilla.

[![Build](https://img.shields.io/github/actions/workflow/status/Scouted444/motorworks/build.yml?branch=main&style=for-the-badge&logo=githubactions&logoColor=white&label=build)](https://github.com/Scouted444/motorworks/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/Scouted444/motorworks?style=for-the-badge&logo=github&color=e8781e)](https://github.com/Scouted444/motorworks/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Scouted444/motorworks/total?style=for-the-badge&color=1e96a0)](https://github.com/Scouted444/motorworks/releases)
<br/>
![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-62b47a?style=for-the-badge&logo=minecraft&logoColor=white)
![Fabric](https://img.shields.io/badge/Fabric-0.14.21%2B-dbd0b4?style=for-the-badge)
![Java](https://img.shields.io/badge/Java-17-f89820?style=for-the-badge&logo=openjdk&logoColor=white)
[![License](https://img.shields.io/github/license/Scouted444/motorworks?style=for-the-badge&color=5a5f64)](LICENSE)

### [⬇ Download the latest release](https://github.com/Scouted444/motorworks/releases/latest)

<img src="docs/hero.png" alt="All ten Motorworks vehicles" width="100%"/>

</div>

---

## ✨ Features

|   |   |
|---|---|
| 🚗 **Ten built-in vehicles**: sedan, hatchback, sports car, SUV, pickup, taxi, police car, station wagon, panel van and off-roader | 🎨 **Paint with any dye**: all 16 colours, kept when you pick the car up |
| 🧱 **Minecraft-style models**: straight-edged wedges, tapers and prisms on the 1/16 pixel grid, nothing curved | 🖼️ **Hand-placed pixel-art textures**: lamp cells, slatted grilles, tyre tread, stitched seats, bed-liner ribs |
| 🪑 **Real hollow cabins**: dash with gauges, door cards, carpet, headliner and seats sized to the rider | 🪞 **Proper wing mirrors**: tapered arms, aero housings, framed glass and amber indicators |
| 🏎️ **Grip-limited driving model**: understeer, slides and handbrake drifts; ice really is slippery | ⚙️ **Automatic gearbox** with a live tachometer, and an engine note that follows the revs |
| 🛣️ **Cruise control**: tap <kbd>C</kbd> and hold your speed | ⛰️ **Terrain-hugging suspension**: climbs slabs, stairs and kerbs, and tilts to the ground |
| 🙌 **Animated drivers**: hands follow the steering wheel and reach for the shifter on every gear change | 🚨 **Working extras**: a police light bar that flashes red and blue, and a taxi sign that lights up at night |

## 🚙 The garage

| | Vehicle | Seats | Gears | Personality |
|---|---|:-:|:-:|---|
| <img src="docs/cars/sedan.png" width="320"/> | **Sedan** | 4 | 5 | The all-rounder. Long bonnet, chrome grille, comfy back seats. |
| <img src="docs/cars/hatchback.png" width="320"/> | **Hatchback** | 4 | 5 | Short, nimble and quick off the line, with a near-vertical hatch. |
| <img src="docs/cars/sports.png" width="320"/> | **Sports Car** | 2 | 6 | A mid-2000s compact sport coupe: swept headlamps, pedestal spoiler, the fastest of the bunch. |
| <img src="docs/cars/suv.png" width="320"/> | **SUV** | 4 | 5 | Tall, wide and planted, with two rows of seats and a square tailgate. |
| <img src="docs/cars/pickup.png" width="320"/> | **Pickup Truck** | 4 | 4 | Big chrome, a power bulge and an open bed that carries two more friends. |
| <img src="docs/cars/taxi.png" width="320"/> | **Taxi** | 4 | 5 | Checker band and a TAXI sign that lights up after dark. |
| <img src="docs/cars/police.png" width="320"/> | **Police Car** | 4 | 6 | Black and white, quicker than the sedan, with a light bar that flashes while it's driven. |
| <img src="docs/cars/wagon.png" width="320"/> | **Station Wagon** | 4 | 5 | Long roof, wood door panels and plenty of room behind the back seats. |
| <img src="docs/cars/van.png" width="320"/> | **Panel Van** | 2 | 4 | High roof, sliding side door and split rear doors. All cargo, no windows. |
| <img src="docs/cars/offroader.png" width="320"/> | **Off-Roader** | 4 | 4 | Lifted, open-top, roll bar, big tyres and a spare on the back. |

<details>
<summary><b>🔍 Close-ups</b> (textures, lamps, mirrors)</summary>

<img src="docs/details.png" alt="Texture close-ups" width="100%"/>
<img src="docs/mirrors.png" alt="Wing mirrors" width="100%"/>

The texture atlas. Every tile is 16×16 and mapped at one texel per model pixel, like vanilla mobs:

<img src="docs/atlas.png" alt="Texture atlas" width="100%"/>

</details>

## 📦 Install

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for **Minecraft 1.20.1**.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api/versions?g=1.20.1) in your `.minecraft/mods` folder.
3. Download `motorworks-x.y.z+mc1.20.1.jar` from the [latest release](https://github.com/Scouted444/motorworks/releases/latest) into `mods` too.
4. Launch the Fabric profile. The cars are in the **Motorworks** creative tab.

## 🎮 Controls

| Key | Action |
|---|---|
| <kbd>W</kbd> / <kbd>S</kbd> | Accelerate / brake and reverse |
| <kbd>A</kbd> / <kbd>D</kbd> | Steer |
| <kbd>Space</kbd> | Handbrake (lets the tail slide) |
| <kbd>C</kbd> | Cruise control (above ~10 km/h; hold <kbd>W</kbd> to raise the set speed) |
| <kbd>H</kbd> | Horn |
| <kbd>Shift</kbd> | Get out |

All keys can be rebound in *Controls → Motorworks*. Right-click a car to get in, right-click it with a **dye** to
repaint it, and punch an empty car to pick it up. Cruise control cancels on brake, handbrake, a crash, water or
leaving the seat.

## 🛠️ Crafting

`I` iron ingot · `G` glass · `F` furnace · `W` black wool · `R` redstone · `D` diamond · `C` chest · `Y` yellow dye · `L` redstone lamp · `S` slime ball

| Sedan | Hatchback | Sports Car | SUV | Pickup |
|:-:|:-:|:-:|:-:|:-:|
| `I G I`<br>`I F I`<br>`W R W` | `I G I`<br>`G F G`<br>`W R W` | `I G I`<br>`D F D`<br>`W R W` | `I G I`<br>`C F C`<br>`W R W` | `I C I`<br>`I F I`<br>`W R W` |

| Taxi | Police Car | Station Wagon | Panel Van | Off-Roader |
|:-:|:-:|:-:|:-:|:-:|
| `I G I`<br>`Y F Y`<br>`W R W` | `I L I`<br>`I F I`<br>`W R W` | `I G I`<br>`I F I`<br>`C R C` | `I I I`<br>`C F C`<br>`W R W` | `I G I`<br>`I F I`<br>`S R S` |

## 🏁 Driving model

- **Grip-limited bicycle model** with its own sideways velocity: push past the tyres' grip and the car understeers and
  slides. The handbrake unloads the rear for a drift. Ice, packed ice, blue ice and slime cut grip a lot.
- **Weight transfer**: braking loads the front tyres for sharper turn-in, and hard throttle unloads them for more understeer.
- **Automatic gearbox** (4, 5 or 6 speeds) with a short torque cut on each upshift. The driver's right hand reaches for the shifter on every change.
- **Terrain tilt** from four ground probes, plus spring-damper body roll and pitch, a thump on landing, eased ledge
  climbs and a small bounce off walls.
- Hitting things hard hurts the riders, and running into mobs or players at speed hurts them.

## 🧑‍💻 Building from source

Requires **JDK 17+**.

```sh
./gradlew build        # jar in build/libs/ (use the one without -sources)
./gradlew runClient    # launch a dev client
```

Every push to `main` is built by GitHub Actions and published as a new
[release](https://github.com/Scouted444/motorworks/releases) (`v1.0.<build number>`).

<details>
<summary><b>Project layout</b></summary>

| Path | What it does |
|---|---|
| `CarEntity` | Physics, gearbox, cruise control, seats, dye, pickup and impacts |
| `CarType` | Per-vehicle speed, handling, hitbox and seat positions |
| `client/CarModels` | The ten procedural models and the shared cabin kit |
| `client/DriverPose`, `mixin/client` | Driver and passenger arm poses (steering, shifting) |
| `client/Gfx` | Mesh builder: textured quads, wheels, steering wheel, mirrors |
| `client/MeshModel`, `ImportedCars` | Optional loader for extra baked mesh vehicles (`data/motorworks/imported_cars.json`, see `tools/bake.py`) |
| `tools/gen_atlas.py` | Draws the pixel-art texture atlas |
| `tools/gen_icons.py` | The 16×16 item icons |
| `tools/gen_assets.py` | Sounds |

Handling numbers live in `CarType` (speeds are in blocks per tick; ×20 for blocks per second).

</details>

## 📜 License

[MIT](LICENSE). The built-in vehicles, textures and sounds are original work. See [CREDITS.md](CREDITS.md).
