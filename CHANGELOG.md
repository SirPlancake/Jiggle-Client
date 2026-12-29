# Changelog

## Next

## 1.3.0

- New: Custom Hotbar replaces the vanilla hotbar, hearts, hunger and XP bar with dark ones. The bars move and resize with the hotbar in Edit GUI, or drag them away to place them on their own. In SkyBlock you see your real health and mana. Options put the 9th slot in its own box and show slot numbers
- Edit GUI: panels also snap to the middle of the screen, and stay centered when you scroll to change their size

## 1.2.3

- Run Splits now stops when you beat the boss in under a minute, instead of running on
- Dungeon messages and run times are no longer sent to party chat when you're alone, so you don't get "You are not in a party right now"
- Panels at their default spot now line up with the Edit GUI grid at every window size

## 1.2.2

- New: pick a small, normal or big grid at the top of Edit GUI
- Edit GUI: panels on the right or bottom half of the screen now snap to the grid too, and stay on it when you scroll to change their size
- Panels next to or under the dungeon map now move in when the map is smaller, like on the lower floors
- New default spots and sizes: Mask Timers is now under Run Splits and a bit smaller, and Run Splits and the Pet Panel are a bit bigger. Panels you moved stay where they are, and panels you already have keep their size

## 1.2.1

- New: Pet Panel shows the pet you're using, its level, XP and held item on screen. Turn on the Pet widget with /widgets to see the XP and held item
- New default spots and sizes: Run Splits is smaller and next to the dungeon map, Mask Timers is under it, Commissions is in the top left, and the chat is a bit wider. Anything you already moved or changed stays as it is

## 1.2.0

- New: Run Splits times each part of a dungeon run and compares it with your best run on that floor
- New: Mask Timers shows when Bonzo's Mask, Spirit Mask and the Phoenix pet can save you again
- New: M7 Dragons shows which dragon spawns next and when, with a title and a line to yours
- New: Commissions shows your mining commissions on screen. Turn on the Commissions widget with /widgets
- New: Corpse ESP highlights the frozen corpses you haven't looted yet in Glacite Mineshafts
- When the dungeon map gets bigger, it pushes Run Splits, Mask Timers and Commissions aside instead of covering them
- The menu shows features as big cards, each with its own picture and an Enabled or Disabled button, also in the search results. The sidebar shows how many features each category has
- A feature's settings open inside the menu, next to the sidebar, with every option on its own tile
- Auto Tip no longer has the warning icon, since it isn't risky to use

## 1.1.3

- Highlighted mobs and teammates also glow through walls in places you haven't looked at yet
- Dungeon Map: teammates far away show their own head instead of an arrow or someone else's head
- Terminal Solver: turn off Animations, or turn on Hide Items to show only the colors and numbers you click. Melody keeps its items, since they show the timing
- Auto Terminals: Hover mode works with the custom terminal menu of Odin 0.4.2, and with Devonian's while its Inventory Scale is on

## 1.1.2

- New: Market Search is now called Auction & Bazaar, and can show the Auctions Browser and Create Auction in the mod's own menu. The browser has categories on the left, items as boxes with their price, filters as dropdowns, and page numbers. Create Auction is a form: pick an item, then choose the type and duration and type the price, such as 2.5m, without a sign. Turn on Custom Menu in its settings; it's off by default. Your settings and last searches stay

## 1.1.1

- New: Party Finder replaces the dungeon Party Finder with a card for each party that shows its floor, note, classes, levels and requirements, and why you can't join. Hover over a card to see the names and missing classes, or search for a floor, class, name or note. You set up the search settings and your own group with dropdowns, text boxes and plus and minus buttons, without signs or an anvil
- Auto Terminals: Hover mode works with the custom terminal menus of Odin and Devonian, so Terminal Solver no longer has to be on
- In the menu, the new and warning icons sit where the gear would be when a feature has no settings
- Necron Spot shows as soon as Goldor's core opens, instead of when the Necron fight starts
- Door ESP only shows the next Goldor gate, and its box is one block thick. It no longer shows through walls unless you turn on Gate Through Walls. The Broken Gate color is gone
- Water Board no longer waits 5 seconds for water to drain that can't reach the board

## 1.1.0

- New: Tooltip Scrolling folds an item's lore line by line while you hold Shift and scroll up, and brings it back when you scroll down. It can also move the tooltip instead, and other tooltip mods no longer react to the same scroll
- New: Custom Chat shows the whole chat while you hold Z, and the mouse wheel scrolls through it. You can turn this off in its settings and change the key in Minecraft's controls
- New: Auto Tip sends /tip all every 15 minutes, so you get Hypixel experience and coins from other players' boosters. Useless answers such as "You already tipped everyone" stay out of the chat
- New: Chest Profit shows what your dungeon reward chests are worth, after a run and at Croesus, with today's prices, and marks the best two. It's a number in the menu's title, or a list of the rewards next to the menu, and counts a Kismet Feather you used on the run as a cost
- New: Mage Beam draws the beams mages shoot in dungeons as solid lines in your colour, instead of firework particles. You can change the thickness and how long they stay
- New: Blood Camp shows where and when the Watcher's mobs spawn in the blood room
- New: Market Search replaces the search sign in the Bazaar and Auction House with a search that suggests items and keeps your last searches
- New: `/pv` has a Dungeons page with the Catacombs and class levels, secrets, and a card for every floor with its boss, best time and runs. Hover over a card to see the best score and the other times. Levels above 50 count too
- New: `/pv` has a Storage page that shows the inventory, wardrobe, equipment sets, ender chest, backpacks, personal vault, bags and sacks. Click an item to see what it's worth
- New: The player in `/pv` wears their current armor
- New: Enchants at their highest level are rainbow in `/pv`
- New: Discord Presence shows in Discord that you're playing SkyBlock, which island or dungeon floor you're on and for how long. A second line can show your SkyBlock level, purse or held item. It's on by default and has a button to the mod's GitHub page
- New: Features that are new in your version have a sparkle icon in the menu
- The dungeon features that click for you have their own Automation tab, and Custom Chat's settings are split into Look and Messages
- Settings of the same kind are now next to each other: choices first, then switches, sliders, text and colors
- One broken value in the config file no longer resets your other settings and API key, and a copy of the broken file is kept
- Hide Players no longer shows players who are invisible
- Lights Device: marks the levers you still have to flip instead of one wrong block
- Settings that couldn't be saved are saved again a few seconds later and when the game closes
- Lights Device: no longer skips a middle lever when a neighboring lever already lights its lamp
- Networth in the profile viewer now counts armor and equipment sets stored in your loadouts, and tools in your farming and hunting toolkits
- Lights Device: a Through Walls option, off by default. Until now it always showed levers through walls
- Auto Experiments waits up to 6 seconds for a bottle's levels, so a slow Bazaar purchase no longer ends the run
- `/jc museum stop` also stops Museum Crafter while it's still loading
- Hide Players costs less FPS in busy places when Only In Dungeons is on
- The profile viewer no longer shows a Foraging level above 50 that the player hasn't unlocked
- Fixed typing in the menu search, number boxes, hex color, loadout names, API key and `/pv` search on Minecraft 26.3 and 26.4
- Arrow Align: shows the clicks for every arrow on boards with more than one start or end. Some layouts left arrows out or showed wrong numbers
- Hide Players no longer fades player previews in menus, such as Skyblocker's profile viewer
- `/jc update` no longer installs a version your Fabric API, Fabric Language Kotlin or loader is too old for, and tells you what to update first
- Museum Crafter keeps count of the materials it has used, so it no longer buys materials for items it can't finish
- Terminal Solver: "What starts with" shows items that always glint, such as Nether Stars and Enchanted Books, until you click them
- Terminal Solver: "Click in order!" always starts at the first number, also when the game reuses an earlier window number
- Networth no longer counts Efficiency that a tool comes with, such as on a Stonk or a Promising Shovel, and now counts Absorb
- Auto Loadout's Start Delay can be set to 10000 again instead of turning into 1000
- `/jc update` can fetch a newer release while another update is still waiting for you to close the game
- Hide Players no longer shows held items of faded players through walls when Improved Transparency is on (26.2)
- Museum Crafter tells you when it will cost over 10% more than planned, for example because a recipe is locked and it picks a dearer item
- Water Board no longer crashes when a lever is flipped right before it reads the board again
- Pets holding a Tier Boost show their real level in the profile viewer
- Auto Experiments: Renewals and Budget now count per day, instead of starting over each time you open the table
- Museum Crafter counts starred items such as a starred Bone Necklace as the item itself, so it no longer crafts a second one
- Menu search results can be scrolled and no longer run out of the menu
- The update reminder no longer appears for an update you've already downloaded
- Auto Experiments: Superpairs no longer wastes a pick and 5 seconds on every power-up, so it finds more pairs in less time
- An update that stops halfway is given up after 15 seconds without data, so `/jc update` works again without a restart
- A leftover update for another Minecraft version is deleted instead of installed
- Auto Experiments: Ultra Round now stops Ultrasequencer early when you set it lower than the last reward
- Water Board only says START once the old water is gone, and notices right away when the water is turned back on
- Custom Chat's text size goes from 50 to 200 everywhere, so Edit GUI and the settings page agree
- Custom Chat draws the command list at your chat's text size instead of Minecraft's GUI size, and the mouse now highlights and scrolls the right command
- Custom Chat no longer gets bigger than the game window when its text is large
- Typing a number in Hide Players' Within box now replaces the ∞
- Clicking the top right corner of a color picker no longer closes the settings page
- The right end of the color picker's hue bar now shows red instead of yellow
- Resizing the window keeps the open tab, scroll position and search text in the menu
- Copy Message in Custom Chat no longer copies the "(x3)" counter
- Lag Detector no longer wipes a server title or dungeon alert that arrives as a lag spike ends
- `/jc` on its own opens the menu
- Enchant List also works on the items in `/pv`
- Terminal Waypoints: no longer skips a section when Hypixel sends the message for its last device twice
- Necron Spot: Through Walls is now off by default and has a warning badge. A setting you already saved stays as it is
- Auto Donate only gives away items Museum Crafter made on the profile you're playing, and never ones with an upgrade such as etherwarp or ability scrolls
- With Roughly Enough Items installed, terminals and the Leap Menu no longer flood the log, and its item list can't take your clicks there
- Auto Experiments: Chronomatron gets the last note right after a lag spike, and stops instead of guessing when it missed one
- Leap Menu now shows which room your teammates are in even when Dungeon Map is off
- The profile viewer and Museum Crafter no longer wait forever when a download stalls
- If the museum couldn't be loaded, looking the player up again tries it again
- Museum Crafter confirms every Bazaar purchase only once. If no answer comes within 15 seconds, it checks whether the materials arrived and otherwise stops
- Auto Donate no longer gets stuck when you're wearing part of a set it crafted. It donates the rest and tells you what to take off
- Simon Says: shows the right buttons after the quick start skip and when you arrive late, and stays hidden for a round it couldn't fully see
- Auto Experiments: stops waiting for the table after a minute, and no longer clicks in other menus called Rewards
- Boulder no longer freezes the game for several seconds after wrong pushes
- Water Board no longer solves with wrong walls when part of the room loads late
- Full Map only asks the server for extra chunks while you're in a dungeon, not everywhere on Hypixel
- Auto Experiments: no longer says "No confirm button." when you play Superpairs yourself
- Dungeon Map no longer counts a teammate at the edge of the map as being in a room on the other side, so secrets go to the right room
- Auto Loadout: no longer equips the Start loadout when you reconnect or turn it on in the boss room
- Auto Loadout: tries up to three times when the loadout menu doesn't open, and waits while another menu is open
- Museum Crafter recognizes every donated set by its Museum name, such as Salmon Armor and Vanquisher Armor
- The last dungeon no longer stays in memory after you leave it, so the game uses less memory between runs
- Auto Donate says which items it couldn't donate, and tries them again after you switch servers
- Quiz no longer paints the right answer red when another answer is part of it, such as Zombie and Zombie Villager
- Opening the Networth page no longer freezes the game while its item icons load
- Looking up many players with `/pv` no longer uses more and more memory
- A mistyped Hypixel API key is now reported as not valid and never ends up in the log
- The Networth page no longer crashes the game in a very small window
- Quiz no longer recolors mob nametags in other rooms, and stops marking answers after a wrong one
- The profile viewer now shows the right head for nine more pets, such as Phoenix, Gold Golem and Eerie
- Museum Crafter finishes items it stopped halfway through, such as a Crystallized Heart after making the Zombie's Heart
- Modules that react to chat, such as Terminal Waypoints, Powder Chest ESP and Quiz, now also work when another mod hides the line, for example with SkyHanni's chat filters
- Creeper Beams now finds the pairs it left out, including the lantern under the creeper
- Ice Fill now draws every board's path when part of the room loads late
- Phoenix and Gold Golem pets show their real rarity, level and value in the profile viewer instead of a worthless Common pet
- Museum Crafter plans with 95% of your coin limit, so a price that goes up no longer stops it halfway through an item
- Auto Experiments no longer says the bottle budget is used when it stopped buying for another reason, such as no Titanic bottle on sale
- Auto Experiments says every time that it stopped because of the bottle budget, and opening the table again then gives it a new budget
- Auto Experiments: the bottle budget also starts over when you renew by hand on a new day
- The Spirit Bear countdown only removes its own title, not one that arrives as it ends
- The names of Auto Close Chests and Auto Experiments no longer run into their warning badge in the menu
- Custom Chat settings with an impossible value in the config file, such as a negative number of lines, no longer crash Edit GUI
- `/jc update` explains in plain words when it can't reach GitHub or can't read the answer, instead of showing a technical message
- Terminal Solver: a new terminal no longer shows leftover boxes from an earlier one when the game reuses its window number
- Terminal Solver: "Click in order!" shows the finished numbers again if the terminal starts over
- Creeper Beams pairs the right lanterns when three beams that run close together are in the same room
- Leap Menu: number keys also work while Roughly Enough Items' search box is active, and no longer type into it
- Boulder solver: sees boulders that were pushed into the front row and starts from where you stand, so it no longer points at buttons you can't use
- No more warning about the plasma shader in the log when the game starts
- Removed the `/jc demo` command
- Golden, Jade and Rose Dragons above level 100 no longer show up to two levels too high in the profile viewer

## 1.0.4

- Custom Chat: a cleaner chat you can move and resize with `/jc gui`, with smooth scrolling and stacked repeats
- Custom Chat: tabs for All, Party, Guild, Co-op and Private that also send there. Press Tab to switch while chat is open
- Custom Chat: right click a message to copy it, message or invite the player, or open their profile
- Custom Chat: search with Ctrl+F, and keep up to 3000 messages that survive switching servers and restarting
- Custom Chat: switches to hide ability spam, Autopet, kill combos, sacks, stash reminders and lobby messages
- Leap Menu: a new Spirit Leap menu with one big card per teammate, each class always in the same corner, number keys and the room they are in
- Auto GFS: refills pearls, leaps and superboom from your sacks when the run starts
- Door ESP: Goldor's gates show red until they are broken, then green
- Necron Spot: highlights the blocks left in the 3x3 at 54 63 114 during the Necron fight
- Dungeon Map: counts secrets your teammates find in other rooms, and shows `?` or `+` when it can't tell which room they were in
- Starred Mob ESP no longer highlights dead Shadow Assassins
- Lag Detector: the message ends with a gray `!`

## 1.0.3

- Score Message: a Score Reached title shows 270 (S) or 300 (S+)
- Dungeon messages: every message can also show as a title, and the title and chat message have separate switches

## 1.0.2

- Spirit ESP: a Bear Spawning title counts down to the next Spirit Bear, with a ding you can turn off
- Door ESP settings now have one section for switches and one for colors, so the names are no longer cut off

## 1.0.1

- Door ESP: the next locked door turns green when your team has the key and red when it doesn't
- Door ESP: a Blood Rush tracer leads you to the next locked door on the way to Blood
- Door ESP: doors to the Fairy Room are light pink
- Ice Path only highlights the puzzle's silverfish, not others in the dungeon
- Party messages are sent again when Hypixel rejects them or they never show up in chat
- The 270 score message no longer depends on the 300 one being on
- The game now tells you to update Fabric API when yours is too old, instead of crashing

## 1.0.0

The first release of Jiggle Client, for Minecraft 26.2, 26.3 and 26.4. Every feature is off until you turn it on.

### Dungeons

- Solvers for Tic Tac Toe, Three Weirdos, Boulder, Ice Fill, Ice Path, Water Board, Higher or Lower, Creeper Beams, Quiz and Teleport Maze
- Terminal Solver for all six Floor 7 terminals
- Simon Says, Lights Device and Arrow Align solvers
- Dungeon Map with the blood route, secrets, your team and the score
- Starred Mob, Entity, Door and Spirit ESP, plus Terminal Waypoints and Fuck Diorite
- Chat messages for score, crypts, the Prince, the Mimic, leaps, Spirit Bears and Melody
- Auto Terminals, Auto Loadout and Auto Close Chests

### Mining

- Powder Chest ESP and Titanium ESP

### Miscellaneous

- Auto Experiments, Museum Crafter and Auto Clicker
- Arrow Tracer, Hide Players, Hide Potion UI and Enchant List
- Personal Viewer and Lag Detector

### Updating

- `/jc update` downloads the latest version for your Minecraft and installs it when you close the game
- A chat message tells you when a new version is out

Anything that clicks or plays for you carries a higher risk of a ban.
