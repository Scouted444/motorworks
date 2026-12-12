# 🚀 Motorworks publishing kit

Everything you need to put Motorworks on **Modrinth** and **CurseForge**: the text, the images, the settings to pick,
and a GitHub workflow that uploads new versions to both sites with one click.

```
publishing/
├── images/
│   ├── icon-512.png          Modrinth icon
│   ├── logo-400.png          CurseForge avatar (must be 400×400)
│   ├── banner-1800x580.png   header image used at the top of both descriptions
│   └── gallery/              14 gallery images (16:9 car shots + close-ups)
├── modrinth/
│   ├── summary.txt           one-line summary
│   ├── description.md        full page (Markdown)
│   └── project-settings.md   every field to fill in, and the first upload
├── curseforge/
│   ├── summary.txt
│   ├── description.md
│   └── project-settings.md
└── changelog/1.0.md          changelog for the first release
```

The jar to upload is on the [latest GitHub release](https://github.com/Scouted444/motorworks/releases/latest).

---

## ✅ Modrinth (about 10 minutes)

1. Sign in at **modrinth.com** (GitHub login works) → **+ (Create)** → **Project**.
2. Name **Motorworks**, slug `motorworks`, visibility **Public**, then paste `modrinth/summary.txt`.
3. On the project page, use **Settings** to fill in everything in `modrinth/project-settings.md` (icon, categories,
   client/server, license, links), and paste `modrinth/description.md` into **Description**.
4. **Gallery**: upload `images/gallery/*` and make `00-all-ten` *Featured*.
5. **Versions → Upload a version**: add the jar, set Fabric + 1.20.1, add the dependency **Fabric API (required)**
   and paste `changelog/1.0.md`.
6. Click **Submit for review**. Modrinth reviews new projects before they go public, usually within a few days.

## ✅ CurseForge (about 10 minutes)

1. Sign up as an author at **authors.curseforge.com** → **Create Project** → Minecraft → **Mods**.
2. Fill in name, summary, avatar (`images/logo-400.png`), category **Player Transport** and **MIT License**, as
   listed in `curseforge/project-settings.md`.
3. Switch the description editor to **Markdown** and paste `curseforge/description.md`.
4. **Images**: upload `images/gallery/*`.
5. **Files → Upload file**: add the jar, set 1.20.1 + Fabric + Java 17 + Client & Server, add **Fabric API** as a
   required related project, and paste the changelog.
6. Wait for moderation, usually a few hours to a couple of days.

> 📸 **Screenshots tip:** the gallery images are renders of the real models and textures made outside the game.
> Both sites like real in-game screenshots, so once you've played with it, add 2 or 3 (F2 in game) next to these.
> Put in-game shots first if you can.

---

## 🤖 One-click publishing from GitHub (optional, after both projects exist)

`.github/workflows/publish.yml` builds the mod and uploads it to both sites at once.

1. **Get tokens**
   - Modrinth: avatar → **Settings → PATs** → create a token with **Create versions** (and **Write projects**).
   - CurseForge: **authors.curseforge.com → My API Tokens** → generate one.
2. **Find the project IDs**
   - Modrinth: project page → ⋯ menu → **Copy ID** (8 characters, like `AbCd1234`).
   - CurseForge: the **Project ID** number in the *About Project* box on the right of your project page.
3. In the GitHub repo, go to **Settings → Secrets and variables → Actions**:
   - *Secrets*: `MODRINTH_TOKEN`, `CURSEFORGE_TOKEN`
   - *Variables*: `MODRINTH_ID`, `CURSEFORGE_ID`
4. **Actions → Publish to Modrinth & CurseForge → Run workflow**. Type the version number (e.g. `1.0.5`), pick a
   channel, and optionally paste a changelog.

Only want one site? Leave the other site's ID variable empty and it's skipped.

## 🏷️ Badges for the GitHub README (after publishing)

```md
[![Modrinth](https://img.shields.io/modrinth/dt/motorworks?style=for-the-badge&logo=modrinth&label=modrinth&color=00af5c)](https://modrinth.com/mod/motorworks)
[![CurseForge](https://img.shields.io/curseforge/dt/PROJECT_ID?style=for-the-badge&logo=curseforge&label=curseforge&color=f16436)](https://www.curseforge.com/minecraft/mc-mods/motorworks)
```
Replace `motorworks` with your Modrinth slug and `PROJECT_ID` with the CurseForge project number.
