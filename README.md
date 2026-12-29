<div align="center">

# Jiggle Client

A Fabric client mod for Hypixel SkyBlock on Minecraft 26.2, 26.3 and 26.4.

<img src=".github/images/title-screen.png" alt="Jiggle Client title screen" width="720">

</div>

## Requirements

| Needed | Version |
| --- | --- |
| Minecraft | 26.2, 26.3, 26.4 or 26.4.1 |
| Java | 25 or newer |
| [Fabric Loader](https://fabricmc.net/use/installer/) | 0.20.1 or newer |
| [Fabric API](https://modrinth.com/mod/fabric-api) | 0.161.1+26.2, 0.170.0+26.3 or 0.170.1+26.4.1, or newer |
| [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin) | 1.14.4+kotlin.2.5.0 or newer |

**Optional**

- [Mod Menu](https://modrinth.com/mod/modmenu) adds a mods button to the main menu.
- [Skyblocker](https://modrinth.com/mod/skyblocker-liap) or NotEnoughUpdates is needed for Museum Crafter, which reads its item list.
- A [Hypixel API key](https://developer.hypixel.net/) is needed for Personal Viewer and Museum Crafter.

## Installing

1. Install Fabric Loader for your Minecraft version.
2. Put Fabric API and Fabric Language Kotlin in your `mods` folder.
3. Download the jar for your Minecraft version from [Releases](https://github.com/SirPlancake/Jiggle-Client/releases/latest) and put it in the same folder. The version is at the end of its name, and the `26.4` jar also works on 26.4.1.
4. Start the game and press **Right Shift** to open the menu.

Every feature except Discord Presence is off until you turn it on. Features that are new in your version have a sparkle icon in the menu.

## Previews

### Terminal Solver

| Correct all the panes | Click in order |
| :---: | :---: |
| <img src=".github/images/terminal-panes.gif" alt="Correct all the panes terminal" width="400"> | <img src=".github/images/terminal-numbers.gif" alt="Click in order terminal" width="400"> |

| Change all to same color | Melody |
| :---: | :---: |
| <img src=".github/images/terminal-same-color.gif" alt="Change all to same color terminal" width="400"> | <img src=".github/images/terminal-melody.gif" alt="Melody terminal" width="400"> |

| What starts with | Select all the color items |
| :---: | :---: |
| <img src=".github/images/terminal-letter.gif" alt="What starts with terminal" width="400"> | <img src=".github/images/terminal-color.gif" alt="Select all the color items terminal" width="400"> |

### Dungeon Map

<img src=".github/images/dungeon-map.png" alt="Dungeon Map" width="360">

### On-screen panels

| Run Splits | Mask Timers |
| :---: | :---: |
| <img src=".github/images/run-splits.png" alt="Run Splits" width="360"> | <img src=".github/images/mask-timers.png" alt="Mask Timers" width="360"> |

| Commissions | Pet Panel |
| :---: | :---: |
| <img src=".github/images/commissions.png" alt="Commissions" width="360"> | <img src=".github/images/pet-panel.png" alt="Pet Panel" width="360"> |

### Settings menu

<img src=".github/images/settings-menu.png" alt="Settings menu" width="720">

## Features

⚠️ marks features that click or play for you. They carry a higher risk of a ban.

### Dungeon solvers

| Feature | What it does |
| --- | --- |
| Tic Tac Toe | Highlights the button that wins or draws. |
| Three Weirdos | Highlights the NPC and chest that hold the reward. |
| Boulder | Highlights the button for the next boulder to push. |
| Ice Fill | Draws a path that crosses every ice block once. |
| Ice Path | Highlights the silverfish and draws the way to the exit. |
| Water Board | Shows which levers to flip and when, with a countdown. |
| Higher or Lower | Highlights the blazes in the order to kill them. |
| Creeper Beams | Pairs up the lanterns whose beam runs through the creeper. |
| Quiz | Highlights the right answer to Oruo's questions. |
| Teleport Maze | Works out which pad leads to the end. |
| Terminal Solver | Shows Floor 7 terminals as a clean grid of what to click. |
| Simon Says | Shows which button to press next. |
| Lights Device | Shows which levers still have to be flipped. |
| Arrow Align | Shows how many clicks each arrow needs. |

### Dungeon rendering

| Feature | What it does |
| --- | --- |
| Dungeon Map | Shows the dungeon, blood route, secrets, your team and the score. |
| Starred Mob ESP | Highlights starred mobs and minibosses in your room. |
| Entity ESP | Highlights floor bosses, secret bats and teammates. |
| Door ESP | Highlights doorways, coloured by what is behind them, and leads you to the next locked door on the way to Blood. On F7 and M7 it shows the next of Goldor's gates. |
| Spirit ESP | Highlights the Spirit Bear and Spirit Bow on F4 and M4. |
| Terminal Waypoints | Marks the terminals, levers and device left in Goldor's section. |
| Necron Spot | Highlights the blocks left in the 3x3 at 54 63 114, from the moment Goldor's core opens. |
| Fuck Diorite | Turns the diorite in Storm's pillars into coloured glass. |
| Mage Beam | Draws mage beams as solid lines in your colour instead of particles. |
| Blood Camp | Shows where and when the Watcher's mobs spawn. |
| M7 Dragons | Shows which dragon spawns next and when, and leads you to yours. Berserk, Mage and Healer take one side, Archer and Tank the other. |

### Dungeon messages

Announces 270 and 300 score, crypts, the Prince, the Mimic, leaps, Spirit Bear spawns and Melody progress.

### Dungeon automation

| Feature | What it does |
| --- | --- |
| Auto Terminals ⚠️ | Clicks Floor 7 terminals, by itself or as you hover the answers. |
| Auto Loadout ⚠️ | Equips loadouts at the start, the boss and when Necron spawns. |
| Auto GFS ⚠️ | Refills pearls, leaps and superboom from your sacks when the run starts. |
| Auto Close Chests ⚠️ | Closes secret chests as soon as they open. |

### Other dungeon features

| Feature | What it does |
| --- | --- |
| Leap Menu | Replaces the Spirit Leap menu with one big card per teammate. Click anywhere in their quarter of the screen or press 1 to 4. |
| Party Finder | Replaces the dungeon Party Finder with a card for each party that shows its floor, note, classes, levels and requirements. Hover over a card for the names and missing classes. The search settings and group builder use dropdowns, text boxes and plus and minus buttons. Turn Skyblocker's Fancy Party Finder off to use it. |
| Chest Profit | Shows what your reward chests are worth after a run and at Croesus, and marks the best two. A used Kismet Feather counts as a cost. |
| Run Splits | Times each part of a run and compares it with your best run on that floor. |
| Mask Timers | Shows when Bonzo's Mask, Spirit Mask and the Phoenix pet can save you again. |

### Mining

| Feature | What it does |
| --- | --- |
| Powder Chest ESP | Highlights treasure chests you uncover while powder mining. |
| Titanium ESP | Highlights titanium in the Dwarven Mines, Glacite Tunnels and Mineshafts. |
| Corpse ESP | Highlights the frozen corpses you haven't looted yet in Glacite Mineshafts. |
| Commissions | Shows your mining commissions on screen. Needs the Commissions widget in the tab list, which you turn on with `/widgets`. |

### Miscellaneous

| Feature | What it does |
| --- | --- |
| Auto Experiments ⚠️ | Plays Chronomatron, Ultrasequencer and Superpairs for you. |
| Museum Crafter ⚠️ | Buys materials and crafts missing Museum items up to a milestone and coin limit. |
| Auto Clicker ⚠️ | Clicks at a set speed while you hold use or attack. |
| Auto Tip | Sends `/tip all` every 15 minutes, which tips everyone with an active booster. |
| Arrow Tracer | Shows where your arrow will fly and land. |
| Hide Players | Makes nearby players see-through, or hides them. |
| Custom Chat | Replaces the chat with a cleaner one you can move and resize, with channel tabs, search, saved history, spam hiding and a right-click menu. Hold Z to see the whole chat without opening it. |
| Custom Hotbar | Replaces the hotbar, hearts, hunger and XP bar with dark ones you can move and resize, together or each on its own. Shows your SkyBlock health and mana. Can put the 9th slot in its own box and show slot numbers. Hides while a menu is open. |
| Hide Potion UI | Hides the potion effects next to your inventory. |
| Pet Panel | Shows the pet you're using, its level, XP and held item on screen. Needs the Pet widget in the tab list for the XP and held item, which you turn on with `/widgets`. |
| Enchant List | Shows enchants as a list, one on each line, also in `/pv`. |
| Tooltip Scrolling | Folds an item's lore line by line while you hold Shift and scroll, or moves the tooltip. |
| Auction & Bazaar | Replaces the search sign of the Auction House and Bazaar with a search that suggests items, keeps your last searches, and can add stars or the highest pet level. Can also show the Auctions Browser and Create Auction in its own menu (off by default). |
| Personal Viewer | Shows a player's SkyBlock profile: the armor they're wearing, skills, slayers, networth, dungeons and everything in their storage. |
| Lag Detector | Shows when the server stops responding and for how long. |
| Discord Presence | Shows in Discord that you're playing SkyBlock, where you are and for how long, with your level, purse or held item below. On by default. |

## Commands

| Command | What it does |
| --- | --- |
| `/jc` or `/jc config` | Opens the menu. |
| `/jc gui` | Moves and resizes the on-screen elements. |
| `/jc pv [player]` or `/pv [player]` | Opens Personal Viewer. |
| `/jc museum` | Shows the Museum Crafter plan. |
| `/jc museum start`, `stop` | Starts or stops Museum Crafter. |
| `/jc museum forget` | Clears the items it remembers crafting. |
| `/jc update` | Downloads the latest release for your Minecraft version and installs it when you close the game. |

## Building

You need JDK 25.

```
./gradlew build
```

This builds a jar for every Minecraft version and saves them in `build/libs`. To start the game with the mod, run `./gradlew :26.4:runClient` with the version you want.

Shared code is in `src/main`. The few parts that differ between Minecraft versions are in `versions`.

To publish a version, open **Actions**, choose **Build & Release** and press **Run workflow**. It raises the version, builds the jars and publishes the release and its tag.

## License

You can use and modify this mod, but you must credit **SirPlancake** by keeping the copyright notice from [LICENSE](LICENSE) in your copy.
