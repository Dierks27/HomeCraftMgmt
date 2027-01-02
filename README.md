# HomeCraft Management

A Minecraft **Paper** plugin that turns a family survival server into a small town with a
working economy: a computer in every house, a shop that ships, a market with real stock, a
collectible line of numbered **Minis**, wild Minis to hunt, delivery jobs, and an **Arcade**
that rewards playing. Built for a server where the youngest player is just learning to read,
so every screen is short, plain and readable on **Bedrock** as well as Java.

- **Target server:** Paper **26.2 / 26.3**, Java **25** (compiled against the 26.2 API; the
  code is also compiled and tested against the 26.3 API with no errors or removals)
- **Version:** `0.90.0-going-to-the-game`
- **Build:** Gradle (toolchain pinned to Java 25), shaded jar with SQLite bundled
- **Design spec:** [`DESIGN.md`](DESIGN.md) · **Player guide:** [`docs/how-it-works.md`](docs/how-it-works.md) · **Games guide (for the website):** [`docs/games-guide.md`](docs/games-guide.md)

---

## Features

### The PC and its Sites
A placeable computer. Right-click opens a launcher of **Sites**: the Crate store, Sell to
Crate, the Marketplace, Card Packs, the Mini Museum, Mailbox & Orders, the Courier job board
and the How It Works **Guide**.

### Economy
- **Finite-stock market:** real conserved stock per commodity; selling adds to it and buying
  takes from it. Scarcity pricing with a buy/sell spread, daily per-item caps, daily money
  limits and a price history. All of it is Vault-backed and stored in SQLite.
- **Live market (0.33):** prices move a little on their own. There is a slow drift, a HOT item
  and a DEAL about once a week each, a NEWS FLASH on most evenings someone plays, and calendar
  seasons. Limits locked in code keep every price within 25% of its usual price. Stock never
  changes by itself. Players see badges, Market News and a "While you were away" when they join.
- **Crate storefront:** order with real-time shipping tiers (Rush and slower). Orders wait in
  the **Locker** if you're offline or your bag is full.
- **Marketplace & Pallets:** player-to-player selling through placeable Pallet seller boxes,
  auto-sorted into departments, with commission and an admin ban list.
- **Shop blocks stay yours (0.37.3):** only whoever placed a Vending Machine, Display Case or
  Pallet (or an admin) can break it, and everything in it goes back to whoever stocked it, in their
  Mailbox. See [Shop blocks and the Mailbox](#shop-blocks-and-the-mailbox-0373).
- **The trade window (0.38):** `/trade <name>`, or crouch and right-click someone with an empty
  hand: both put things on one table, both press Ready, and it swaps in one go. Nothing leaves a bag
  before that, Minis change owner, what doesn't fit goes to the Mailbox, and money can go in except
  with an Arcade prize. See [The trade window](#the-trade-window-038).
- **Mailboxes** in eight colours, the **Auction House** for Minis, and **in-game displays**
  (signs, holograms, TVs) plus a web **dashboard**, whose JSON feeds (`/api/market`,
  `/api/minis`, `/api/news`, `/api/arcade`) also drive the LilahCraft website, behind an
  optional token.
- **Safeguards:** the economy is sandboxed per world (no creative-world money), protection
  hooks cover Towny and WorldGuard, and the database is backed up automatically before every
  migration and on a schedule.

### Minis — numbered collectibles
- **Numbered and capped:** every Mini has a mint number, a grade (Standard up to Mint) and
  sometimes a **Shiny** finish, with provenance tracked from its first owner.
- **Card Packs:** a pack gives a **Card**, and a Card prints into a Mini at the **Mini
  Printer** using filament.
  - Packs roll by rarity odds, so new Minis join automatically, and show "Sold out" when
    nothing is left.
  - Packs sell for dollars or tokens.
  - The shop shows each pack's odds, what's inside, and which Minis you're still missing.
- **The Holiday Collection (0.38.6):** Minis earned only at their holiday, like the Turkey Mini 2026
  from the Family Feast. Never in a pack, a crate or the wild, and closed for good after their days.
  See [The Holiday Collection](#the-holiday-collection-and-the-turkey-mini-2026).
- **Where Minis live:** the **Museum** shows every Mini there is. Display Cases, Vending
  Machines, the Auction House and a Card Binder hold them.
- **The wild hunt:** now and then a Mini appears in the wild near a player. Never near a
  player in the Nether, where it would land on the bedrock roof (Nether mobs still drop Minis).
  - Everyone hears about it, then hints follow: the biome, then a direction, then a light beam.
  - Whoever reaches it first catches it. It's only minted when it's caught, so Minis that get
    away never waste a number.
  - The Mini Radar and the Mini Lure help. The radar says Cold, Warm or Hot every few seconds for a
    minute, never which way; it works once per Mini (`arcade.radar` sets how often, how long, the bands
    and the once-per-Mini rule).

### The Arcade — tokens buy fun
Tokens are **earned by playing and never become dollars**.
- **Earning:** a login streak, playtime, three daily and two weekly **quests** (drawn per
  player from a pool: fishing, farming, cooking, mining, biomes, deliveries…), **39
  achievements** (13 of them for the Games), wild hunts and Card trade-in.
  - Days roll over at **local midnight** (`clock.time_zone`).
  - Every token change is written to an auditable ledger.
- **The hub:** one screen with your **Wallet**, the games, the Prize Counter, the crates and
  Card Packs, Quests, Achievements, My Looks and How It Works, one row for each (0.38.3). A live
  countdown shows any wild Mini that's out.
- **Games:**
  - **Crates** spin and land on their prize.
  - The **Scratch Ticket** has three squares to scratch and a growing jackpot.
  - The Rare Card is a once-a-week pity pick.
  - **The Games (0.35):** five games of chance for tokens that show what they give back before
    you play, eight free arcade cabinets (Creeper Sweeper, Snake, Connect Four and more), and time
    trials and mini golf in a Games world. A Take a break screen sets your own limits. They ship
    off; see [Games (0.35)](#games-035).
- **Prize Counter:** boosts (speed, haste, night vision, water breathing, luck, Bouncy Boots,
  Floaty Feather), Make it Day and Sunny Day, the Mini Radar and Lure, the Firework Show, the Grand
  Firework Show (0.38.1: 15 seconds with a big finale), the Mega Firework Show (0.38.1: a minute
  from three Firework Launchers you set up), the Super, Ultra and Ultimate Firework Shows (0.38.2: 4, 5
  and 10 launchers) with the Firework Remote that picks which launchers fire, holiday colours on the
  long shows (0.38.2: Halloween, Christmas, New Year and more), and Party Time, particle trails for a
  month,
  hats and caps for 90 days and golf balls to keep on the **Looks** tab, perks (extra homes and
  `/hat` via LuckPerms and EssentialsX), the numbered Arcade Trophy (place it and tap it to open the
  Arcade), a trophy ladder and a Trophy of the Month;
  holiday collectors you keep for good and can give to someone online (Halloween: the Pumpkin Cap
  2026 and the Autumn Leaves 2026 trail; Christmas: the Santa Cap 2026 and the Twinkle 2026 trail;
  Thanksgiving: the Turkey Hat 2026, and the Pilgrim Hat 2026 earned from the
  [Harvest Basket](#the-harvest-basket));
  and the **Keepers** (0.38): the Legend Crown, three keeper trails and two keeper hats, yours for
  good. See [The token shop](#the-token-shop-my-looks-and-the-keepers-038).
- **Worn looks run out, nothing else does (0.38):** hats and caps last 90 days and trails 30, with a
  heads-up a week and a day before, and they can be bought again at the same price. **My Looks**
  lists every hat, cap and trail you have, with its date: one tap wears one or switches it on, and a
  switch hides other people's trails and parties, just for you.
- **Prizes can't be sold:** everything bought with tokens is tagged and refused by every
  money path, inside a bundle or shulker box too (one packed too deep to check counts as a prize).
- **Prizes are safe:** kept when you die, never despawn or burn (carried loose, not inside a bundle
  or shulker box), and can't be washed, renamed, re-trimmed or enchanted. A placed hat or trophy
  can't be pushed, washed or blown off, and only whoever placed it can break it (0.37.3). A rented
  hat or a Keeper can't be dropped, placed, traded or put in a chest (your own ender chest is fine),
  and My Looks makes a lost one again for free (0.38).
- **Animations are only a show:** every result is decided and paid first, so closing early
  just prints the result. Bedrock players get shorter animations and plain icons.

### Courier — delivery jobs
Take a run from the PC's job board, carry the parcel to a village house built at the far end,
and get paid by distance and how you travelled (on foot pays more than by elytra). Runs are
taken above ground only, never in the Nether.

### Sound Mufflers — hush the noisy stuff
A block you put next to a noisy farm. Its menu opens the moment it's placed. Pick what to hush
from 33 groups (chickens, villagers, pistons, dispensers, doors, minecarts and more) or any
single sound, including ones it has just heard nearby. Then pick how much: **Quieter** or
**Silent**. Sounds made inside its box are hushed for everyone, wherever they stand. Silent
also stops the rumble of minecarts rolling and the buzz of bees flying. Needs **ProtocolLib**
(silencing the minecarts and bees themselves works without it).

### Graves — your things wait where you fell
Die, and everything you'd have dropped, plus your experience, waits in a grave at the spot: your head
with your name over it, and a compass in your bag points the way. Right-click it and it all goes back
where it was, armor on and hotbar in order. A player with `hcm.graves.keep` simply keeps everything.
Only you (and admins) can open it, and nothing can break, blow up, flood or duplicate it. HCM's own, in
place of GravesX. See [Graves](#graves-0390).

### Snow angels — flop down, wave, leave an angel
Tap snow twice with empty hands (or hold the button) and you flop down on your back. For five seconds you see
yourself from above, in your own skin and whatever you wear from the Wardrobe, sweeping your arms and legs; then
you get up beside your angel. Everybody near sees it too.
- **The print** is pressed into the snow, as big as whoever made it (tiny and giant too), with a wider skirt when it was
  made in a dress. It stays up to seven days, also over a restart, until its snow is gone or a long snowfall has covered it.
- **Two side by side:** whoever lies down near somebody else's angel lands right beside it, the same way round, and a
  **pink heart** appears between the two. Nobody has to aim.
- **Where:** snow layers and snow blocks outside with a little room above, and the Hub's snowy square while no Snowball
  Fight is on. **No snow at home?** The Magic Wand's **Snow** spell now leaves a round patch of it on a lawn, big enough
  for two; in it one tap is enough, and the wand may stay in the hand. It melts after 3 minutes, or 3 days with an
  angel in it. Hitting it with a shovel sweeps it away.
- **Building in the snow?** One click does nothing but a little puff; nor does any click with something in your hands,
  while crouching, or within 5 seconds of placing or breaking a block. `snow_angels.tap: false` leaves only the command.
- **Nobody can get stuck.** Crouching ends it at once; so does being hurt, a monster coming near, being moved, a
  menu, leaving, or the server stopping. It is a camera on the player's own screen: their place, game mode, health and
  things are never touched, and no block is changed.
- `/hcm angel` lies down too (`hcm.angel.use`, everybody). Admins: `/hcm angel clear [blocks]`, `/hcm angel status`.
  Settings: `snow_angels:` in config.yml. Without the resource pack an angel is five slabs of ice, and whoever makes it
  lies there with still arms. In the front view (F5 twice) you see the sky for the five seconds.

### Emotes — flex, blow a kiss, hug
Press **F** (swap hands) with empty hands, and eleven big pictures of Pip open, nothing to read: **flex, cheer, blow a kiss,
wave, clap, bow** (a curtsy in a dress), **twirl, a silly dance, laugh, high five, hug**. One tap and you do it, in your own
skin and whatever you wear from the Wardrobe, with elbows and knees that bend; everybody near sees it. The skin's own face
laughs, cheers and closes its eyes for a hug. **With the pictures open, F once more does the last one again.**
- **What you see yourself:** with somebody in front of you, your own two arms before your own eyes, so you go on seeing *them*
  laugh. Alone, yourself from the front, then back. (`emotes.own_view: eyes` or `front` for always one of the two.)
- **For two:** a high five or a hug is held out for four seconds. It happens when the other one does the same, taps you, or
  simply stands close and face to face with you: dad opens his arms, she runs into them. Nobody is asked anything and nobody
  is moved. If nobody comes, the hand waves and the arms close round yourself. Different sizes meet in the middle. Whoever
  didn't ask is let be for five seconds after it, and somebody who eats, draws a bow or holds up a shield isn't drawn in.
- **A kiss** is a heart that floats to whoever you look at.
- **They answer.** In the Clubhouse Pip always does, the other regulars mostly: a wave back, clapping for your muscles, a caught
  kiss, a hug. In the castle Lady Thimble curtsies back. Two who ask at once are answered in turn. (`emotes.answers: false` turns that off.)
- **Opening it:** F with empty hands; **F twice quickly with something in the hand** (the two swaps cancel out, so nothing changes
  its place), or crouch + F; F always in the Clubhouse, the castle and the Hub. With
  the Magic Wand F stays the spell wheel, which has a tile for it in the corner. `/hcm emote [name]` too (`hcm.emote.use`,
  everybody), which is how Bedrock players do it.
- **Not in a game** (a wave would give a hider away), not while riding, swimming, flying or near a monster.
- **Nobody can get stuck.** A step, a jump, a crouch, a hurt, a teleport, a menu, leaving or the server stopping ends it
  at once, and from your own eyes a click as well (while you see yourself from the front a click does nothing). Place, game mode, health and things are never touched; it is all pictures sent to each player's screen.
- Armour and what you hold aren't drawn for those three seconds. Without the resource pack one sees an arm swing, the sparkles
  and the hearts.

### Hide and Seek outside — anywhere at home
In the garden, in the village, in and around your own house: tap **the eye on the Magic Wand's wheel** (or its picture on
Play together, or `/hcm hide`), then the one big green **Go**. Everything is chosen already when the screen opens.
- **Who plays** is your group (Play together), whoever stands in the playground; one alone plays with a helper. Nobody is
  fetched and nobody is forgotten: while somebody is too far away the big button shows **their head** and waits. A tap on it calls
  them (they see your face and hear a bell), a tap on their head above plays without them. The looker changes by itself, turn and
  turn about; a tap on a head chooses for one round. If a friend asked for the game, the leader's one Go starts it.
- **How big:** a flower, a bush or a tree: 16, 28 or 44 blocks to every side of where the leader stands. **The edge is a
  shimmering wall** only the players see, and it can't be walked through. Not a block is touched for it.
- **The round:** the looker counts to 30 with eyes covered while the others hide. Click on somebody up to 8 blocks away, or come
  close enough to see them, and they are found, and help look. Nobody is found before the looker has set off, and whoever still
  stands beside them while they count sees a picture: run! When somebody is still hidden at the end the hiders win, and glow, and
  **a way of sparkles** leads everybody who looked to where they are.
- **F in a round** opens its screen: who is found, a compass that brings you back to where you began (stuck in a hole?), the way
  out of the round (the leader stops it for everybody) in two taps, and the looker's horn, which calls everybody out. It is grey for
  the first 45 seconds. `/hcm leave` works too.
- **Nobody is given away.** In a round nobody's name shows, also with the TAB plugin, and **JourneyMap goes off by itself and
  comes back** when the round ends, here and in the Clubhouse's Hide and Seek. No glow, no dot on the locator bar, no dog running
  to its person; nothing on screen or in sound ever says where somebody is.
- **Nobody is hurt** in a round or for ten seconds after it, monsters look past the players, and in the dark everybody sees; so it
  stays for up to a minute while the leader chooses the next round. Whoever hits somebody after a round can be hit again at once.
  Nothing can be broken, placed or used up; doors, gates and trapdoors work, for one hides behind them. No flying, no riding.
- **Helpers:** up to three of the Clubhouse's regulars hide too, in good spots they find in the land as it is, and never
  where one couldn't walk back from.
- **Everything comes back,** however a round ends: leaving, dying, going home by a command, a crash. Nobody is put anywhere but
  where they stood themselves, and nothing in a bag is ever touched. It is free: no tokens, no prize.
- **Maps:** tried with JourneyMap 6.0.12 for Minecraft 26.3 (and TAB 6.2.1); another version may not listen, and then its map just stays on.
  Xaero's maps and VoxelMap are not switched. `games.hide_outside` and `games.hide_seek` have `maps_off: false` to leave maps alone.
  Settings: `games.hide_outside:` in config.yml (sizes, times, worlds, `night_sight`).

### The Dance spell — wand one animal and it dances
The Magic Wand's fourteenth spell. Point at an animal and right-click: a sparkle, a short silly tune, and that one animal
dances for about 16 seconds. Then it is the animal it was, on the spot where it stood.
- **Every animal, and each its own dance.** All 45 kinds of 26.2 and 26.3, babies and grown ones: the chicken's Chick
  Waddle, the horse's Grand Prance, the panda's Roly-Poly, the bee's Waggle Dance, the turtle's Slow, Slow Waltz, the cod's
  Shimmy, a happy ghast's Cloud Lullaby. An animal a later version adds gets a friendly general dance.
- **No two dances alike.** Each kind has a box of 17 to 25 moves of its own (the chick toddles and stops, shows its tail,
  scratches in the dust, gets dizzy, winds itself up for a hop), and every cast draws a new dance from it: one of the
  moves it is known by first, no move twice, a big funny one before the end, the turn and the bow last. Never the dance she
  or that animal just saw, also when two wand the same one in turn. **About one dance in ten has a surprise in it**: a chick that says moo, a pig that floats, a
  rainbow over the horse.
- **It dances to whoever wanded it.** It turns round to them first, follows them when they walk about, and goes on looking at
  them after the bow. (A pet that sat there turns back and sits as before.)
- **Wand it again in the middle, or keep the button down,** and it dances on with new moves.
- **Seven short tunes** of our own, from a polka to a lullaby and a tiptoe, one to a dance and not the last ones again. When
  one is over and somebody dances on, the next one begins.
- **Several at once** are in time with each other: whoever joins falls in with the tune the others are dancing to.
  Each does its own dance, and now and then they all do one bar together as a little chorus line.
- **After the bow** a shy one (a fox, a stray cat, an ocelot, a rabbit) stays where it is for four seconds more before it
  runs off as it always would.
- **Everybody has it at once**, wherever they are in the Spell School; nothing they have learned changes. Whoever had a
  wand before sees the new spell once when they join: the fanfare, its picture (a chick on one leg), and it is on the wand.
  In the wheel it is the last tile of the ring, next to Sparkle; the Spell School's book is now top middle.
- **Her own horse, her dog and an animal on her lead dance too:** with Dance on the wand a click on them casts instead of
  getting on or making it sit. **To ride, take another hotbar slot (or another spell) and click the horse**, also in the
  middle of its dance. Sneaking and clicking makes the dog sit or takes the lead off as always; on a horse it opens the
  horse's own screen, as in the plain game.
- **A chick is small:** pointing just beside an animal is good enough.
- **It can't go wrong for the animal.** It keeps to its own spot, never hops on farmland or eggs, and stops at once when it
  is hurt, fed, tamed, mounted, led away or put in a bucket. Beside lava, a fire, a cactus or a berry bush it dances on the
  spot, without a step or a hop, and if lava or fire comes nearer it is let go. Like the Rainbow Sheep: only where you
  could build, never HCM's own animals (the unicorn, the games' and the castle's), and not one that is after a player or a
  monster.
- **A crash in the middle of a dance** does no harm: the animal wakes as soon as it loads again. One thing to know before
  going back to an older version after a crash: that one doesn't know the dance and would leave such an animal standing
  there asleep. Start this version once, go where they danced, and stop the server in the ordinary way first.
- Settings: `wand.dance_seconds` (3-60) and `wand.spells.dance` in config.yml.

### The Copper Golem Brush — tell a Copper Golem which chests are its
A special brush. Tap a Copper Golem with it, tap the chests it may use, tap the golem again.
From then on that golem still takes from any copper chest but puts things only into its own
chests, and its name tag says how many it has ("Rusty -> 3 chests"). Craft it from three
feathers, a slime ball and any copper block, or `/hcm give golem_brush [player]`. Both
editions, no typing, no sneak button needed. See [The Copper Golem Brush](#the-copper-golem-brush).

### Data-driven and safe to upgrade
- **Config-driven:** recipes, skins, prices, odds, prizes, quests and achievements all live in
  `config.yml` and reload live.
- **Upgrades keep your edits:** a numbered config migration (`config_revision`) changes a value
  only while it still holds the shipped default, and warns about anything an admin changed.
- **Tested:** more than 1,000 unit tests cover migrations, odds, the token ledger, mint numbering,
  player-facing copy, Bedrock glyphs, the live market's hard limits, determinism and 90-day soak
  runs, and the games' exact give-back maths, crash-safe rounds and saved things.

### Build coordinates
- **Paper API:** `io.papermc.paper:paper-api:26.2.build.107-stable`, which is published only
  on `https://repo.papermc.io/repository/maven-public/` (not Maven Central).
- **Java toolchain:** 25.
- **Soft dependencies:** Vault, Towny, WorldGuard/WorldEdit, LuckPerms, PlaceholderAPI,
  Floodgate and ProtocolLib (`net.dmulloy2:ProtocolLib:5.4.0` from Maven Central, compile
  only, for the Sound Muffler). All are optional, and the plugin degrades gracefully without
  them.

---

## Building

**Requirements:** JDK 25 available to Gradle (installed locally, or let Gradle
auto-provision it), and network access to `repo.papermc.io`.

```bash
./gradlew build
# -> build/libs/HomeCraftManagement-<version>.jar   (shaded; SQLite bundled)
```

Drop the jar into your server's `plugins/` folder and start Paper (26.2 or 26.3).

> **Note on this repo's automated environment:** the sandbox that scaffolded
> this project **cannot** compile the jar — its egress policy returns **403**
> for both `repo.papermc.io` (so `paper-api` can't be fetched) and the foojay
> JDK download service (so a JDK 25 toolchain can't be provisioned), and only
> JDK 21 is installed. The build therefore must be run in an environment that
> can reach `repo.papermc.io` and has (or can download) **JDK 25**. All source
> and build config here is written against the real Paper 26.2 API.

If `./gradlew` complains about the Java 25 toolchain, either install JDK 25 and
point Gradle at it, or upgrade the wrapper:

```bash
./gradlew wrapper --gradle-version 9.0    # then re-run ./gradlew build
```

---

## Releases, and rolling one back

Pushing to `main` cuts a release tagged from `project.version` in `build.gradle`,
with the shaded jar attached. The version bump lives in its **own release PR**,
never in the feature PR — so the sequence is: merge the feature, then merge a
one-line release PR that bumps the version. A release that already exists is
never rewritten; to publish again, bump the version.

### Rolling back is not just swapping the jar

**Database migrations here are forward-only. There are no down-migrations.** A
newer jar upgrades the schema on first start and nothing brings it back down. So
rolling back is a two-part procedure and **both halves are required**:

1. **Restore the pre-migration copy of the database.** One is taken
   automatically immediately before any migration runs — see `BackupService`.
   Without this you are pointing an old jar at a newer schema.
2. **Run the jar that matches that schema** — the release you are rolling back
   *to*, not the one you are rolling back *from*.

**Back to 0.37.0 from 0.37.1:** the Halloween collectors are hidden (and owned collector trails stop
showing) until you upgrade again, and prizes drop on death again. No candy falls; counts,
Trick-or-Treat Bags and candy apples are kept, but a bag takes anything until you upgrade again
(one holding anything but candy drops on death). Nothing is deleted. See
[Halloween 2026](#halloween-2026-0371) and [The Candy Apple shower](#the-candy-apple-shower-0371).

**Back to 0.37.2 from 0.37.3:** the jar alone (0.37.3 changes no schema and no config). The
Christmas collectors' tiles go, and owned Twinkle trails stop drawing until you upgrade again (an
owned trail shows only while its row exists); Santa Caps stay in players' bags. The break fix
reverts: anyone with build rights can break a shop block again and gets what is in it, and a
piston, water, lava or TNT can pop a placed hat or trophy again. A Fresh Courses parkour checkpoint
counts beside its pad again (a jump that fell short, or the edge of the pad before), and the
fair-play watch judges modifier names again: any modifier on a watched movement attribute but
sprinting and powder snow, or a base off a player's own, voids a run. Anything already in a Mailbox
stays there and can be collected. Nothing is deleted. See [Christmas 2026](#christmas-2026-0373)
and [Shop blocks and the Mailbox](#shop-blocks-and-the-mailbox-0373).

**Back to 0.37.3 from 0.38.0:** the jar alone (0.37.3 reads revision 22 and the v38 database and
runs nothing), with a few quirks while rolled back: the Trophy of the Month is unlimited, Make it Day
and Sunny Day sell at noon and in sunshine, **a ladder trophy bought then is named "Arcade Trophy #N"
for good**, rented hats and Keepers are ordinary prize items, and the Looks tab's rows show elsewhere
or not at all. For more than an evening, switch off eight rows. See
[If you roll back to 0.37.3](#if-you-roll-back-to-0373). Nothing else is lost, and the upgrade puts the
rest back.

**Back to 0.38.0 from 0.38.1:** **pick up every Firework Launcher before rolling back to 0.38.0**
(0.38.0 doesn't know the block: one left standing acts as a retired Mini Workbench, which anyone who
can build there may break into a Mini Workbench item). Then the jar alone (0.38.0 reads revision 23
and runs nothing, with one WARN; 0.38.1 changes no schema). The candy keeps its gentler values (they
are in the file), but 0.38.0 doesn't know a firework row's `seconds` or `launchers`, so it sells the
Grand Firework Show as a three-second show for 40 tokens and the Mega Firework Show as one for 75:
for more than an evening, set `enabled: false` on `firework_grand` and `firework_mega`. See
[If you roll back to 0.38.0](#if-you-roll-back-to-0380). **Until the upgrade, don't place a
launcher** (0.38.0 places it as a plain dropper, and the launcher is gone for good) **and don't use a
Grand or Mega Firework Show** (one used then is spent as a three-second show). Nothing else is lost:
a launcher in the bag and an unused show are as they were after the upgrade.

**0.90.0: going to the game.** On the bar of the Parlor stands a football: a click, and one sits in the stands of a full-size stadium, where the very game of the big screen is played by men as large as life, and the crowd is on its feet when the hosts score. A blue cushion takes one from seat to seat, low at midfield, high up, or behind either goal. Back in the Parlor the same game lies on a low table as a little field, its men a hand high, to walk round and lean over. And in the castle's ballroom there is a tiny theatre with a pig in a tutu on its boards: tap it, and a whole troupe of animals in tutus and bow ties dances to the ball's tunes, with a solo for whichever one taps, somebody very big as the surprise, a can-can and a bow (the [games guide](docs/games-guide.md) tells more). Nothing to do on upgrade: the Clubhouse builds itself once more (plan 22, the low table and nothing else, two seconds), and the stadium once, a few seconds later, in an empty place of its own. A Clubhouse you saved, or are just decorating, stays as it is with everything in it; where the floor behind its lounge is bare, the little field brings its own table. No database change and no backup needed; `config.yml` gains two lines, and HCM keeps a copy of the old one by itself. **Back to 0.89.2:** the jar alone.

**0.89.2: front post.** The football's goal stands straight again, its two posts near together as one sees them from the side line. A good kick flies half way up, before the far post and behind the near one, little trail and all, and comes out on the other side. A missed one still misses as before. And the banner into an instant replay keeps one slant all the way across the screen, instead of standing up at both sides. No database change.

**0.89.1: softer tackles.** The football's kicks and tackles are softer and stay under the crowd. And in a round of Hide and Seek the unicorn's flute is quiet: played, it shows the unicorn with an hourglass, "First we play!", and what it still had to say comes after the round. No database change.

**0.89.0: hide anywhere.** "An outdoor hide and seek that we could play anywhere would be absolutely amazing": tap the eye on the Magic Wand's wheel and play where you stand, in the garden, the woods, in and around the house. Turns by themselves, an edge only the players see, nobody hurt and not a block touched. And in every Hide and Seek, also the Clubhouse's, nothing gives anybody away any more: names go away with the TAB plugin too, and JourneyMap goes off by itself for the round and comes back. No database change.

**0.88.0: unicorn doctor.** From the owner's notes of New Year's Eve. The unicorn has a full row of hearts (it lacked one and a half), and seldom it is hungry or has a little ouch, with a picture over it of what helps. Its flute says goodbye as well. Bubbles from the wand wash every other spell off again: the rainbow sheep, the giant cow, the dance, Tiny, Giant and Float. Its folded wings lie on its saddle now: no brown pieces of it show through the feathers any more. And behind a unicorn whose wings were dyed most of the sparkles are in the wings' colour now, by night too (rainbow wings: all six), with only a few white ones between them; one that was never dyed sparkles as before. No database change.

**0.87.0: remote control.** Nothing to type any more for the football. Whoever may use it has a remote in his hand on walking into the Parlor: last week's games and those that are on as buttons, a page of its own for a live game (live, from the kickoff, a quarter, where you stopped), the big plays to click only behind a button that says SPOILERS, and everything for the picture and its sound. Nothing in the room tells a score before he has chosen. The score strip is laid out as on TV: visitors left, hosts right, the clock with the down and the ball's spot between them, three round lights for the timeouts each team has left, a ball beside whoever has it, and next to each name a helmet of our own drawing in the team's colours (never a logo). A good field goal or extra point is seen to fly between the uprights now, over the bar and down behind them, and a miss to miss. Into an instant replay and out of it a spinning football pulls a banner over the whole picture, in the colours and with the helmet of whoever made the play: INSTANT REPLAY, and LIVE on the way back. No database change.

**0.86.0: rewind.** What the owner wrote down after his first evening with live football. "I would love to rewind and see how the Ravens scored": `back` by a play, five minutes, a quarter, a score or a big play, a clickable list of the big plays (`big`), `missed` for what happened while one was away, `live` to go back to now; from there it plays on and catches up by itself. Really big plays come once more in slow motion. The words lie over the picture like closed captions and never make it smaller. And the men on the benches are as big as everybody else. No database change.

**0.85.1: stay seated.** Nobody is sent home from the Clubhouse for staying long any more. The owner, half an hour into a live football game: "I was just sitting there watching the game, and all of a sudden, boom, I was sent back to home." `games.clubhouse.max_minutes` is 0 now (no limit), the old 30 in a config.yml counts as 0, and out of the Game Parlor nobody is ever sent for sitting. And the football's sound is mended: Hank's touchdown call is heard over the roar, his word on a long touchdown comes in time, and no line of his twice in an evening. No database change.

**0.85.0: on the air.** The football has sound, for whoever is in the Parlor. A stadium that follows the play: a murmur, a hush before a big down, a swell, a roar for the home side, whistle, hits and kicks. And Hank "Whistle" Dugan, an announcer out of an old radio, who speaks seldom, as the owner wanted: on plays of 15 yards or more, touchdowns, turnovers, when a drive gets into the red zone, and now and then a funny thought. The stadium is on the Jukebox slider, Hank on the Voice slider, so each can turn him down alone. Touchdowns come once more in slow motion, and the best plays of the half at halftime. No database change.

**0.84.1: natural huddle.** Live football looks alive while it waits: the defense strolls about, one after the other, instead of standing frozen, and the next play begins right where everybody is. And three lights under each team show the timeouts it has left. No database change.

**0.84.0: live football.** The big screen of the Parlor follows a real game by itself. The owner: "If it doesn't follow along by itself, then it's not worth doing." Say once which game (`/hcm games clubhouse football watch bengals`) and never press anything again: before the kickoff it waits, then every play is acted out in full, one after the other. It never jumps ahead; the breaks of the real game let it catch up, and while it waits the men stand in their huddle. A finished game is played whole, from its kickoff. After the model of the owner's own GridSim. No database change.

**0.83.0: big hug.** Emotes. The owner: "flex my muscles" and "blow a kiss". Press F with empty hands (F twice with something in them) and pick from eleven big pictures, nothing to read: flex, cheer, blow a kiss, wave, clap, bow or curtsy, twirl, silly dance, laugh, high five, hug. You do it in your own skin and Wardrobe clothes, with a face that laughs. High five and hug are for two: hold out your arms and somebody who comes close is hugged. Pip, the regulars and Lady Thimble answer. Not in the middle of a game. See "Emotes" above. No database change.

**0.82.0: first and ten.** Real football on the big screen of the Parlor: one play of a real NFL game, acted out by Minecraft players in football gear, with a huddle, a line of scrimmage one can see, blockers, divers, officials, a crowd and the score. The first step, for the owner to look at: single plays, by command (`/hcm games clubhouse football list`, then `show <game> touchdown`, `next`, `stop`). Only for ops who are allowed in the Parlor, seen only by who is in there. Whole games, live games, instant replay and an announcer come later. No database change.

**0.81.0: barn dance.** A new spell for the Magic Wand: point at one animal and it dances. The owner and his daughter had watched a baby chick doing little spins and walking funny; "let's make it so she can wand an animal and that animal would start to dance", and "all animals should be treated equally". So every kind has a box of 17 to 25 moves of its own, every dance is drawn anew from it (no two are alike), there are seven silly tunes, and in one dance of ten a surprise. Several animals dance in time with each other. The spell is known from the start. See "The Dance spell" above. Length: `wand.dance_seconds` (16). No database change.

**0.80.0: rainbow wings.** The unicorn has wings. The owner: "She could kind of jump off the edge on the horse and kind of float down into town."
And his daughter: could she dye them?
- **It floats.** When it falls more than a block or two its wings open and it glides down, about three blocks forward for each
  one down, steered as on the ground. It can't fly up or stay up. Let go of the key and it comes down where it is; along a wall
  it goes down quicker. No fall, fire or lava hurts its rider. Before, a long fall hurt the rider and not the unicorn.
- **It draws a long band through the sky**, from the leap to a few steps past the landing: six stripes behind rainbow wings, a
  shining ribbon in its shades behind any other colour. It hangs there for twelve seconds, bends where she turned and is seen
  from 128 blocks away, by day and by night. Only a real flight draws one, not a jump or a hop off a wall. It needs no pack; on
  Bedrock it is dust. `unicorn.trail: false` switches it off (and the sparkles).
- **Whoever gets off in the air floats the rest of the way**, also past a waterfall, a vine or a ledge, and after coming back
  from a lost connection. Somebody whose connection goes in the middle of lava comes back beside it.
- **Up the mountains** it walks up steps of two blocks, swims, and slips through a tree's low leaves instead of standing there
  (never through a hedge somebody has planted; no block changes). The jump is high and soft: three to five blocks.
- **Dye the wings.** Right-click the unicorn with any dye, or click into the air or on the ground while you ride. One dye is
  used, none if the wings have that colour already. The colour stays for good. Only its own rider can dye it.
- **Rainbow Dye:** one red, orange, yellow, lime, light blue and purple dye in a crafting table. It gives rainbow wings and does
  nothing else.
- **A water bucket or a wet sponge** clicked on the unicorn washes the wings white again. The rainbow takes two clicks.
- Settings under `unicorn:` (`glide`, `glide_down`, `glide_forward`, `climb`, `wings`, `rainbow_dye`), added by themselves. No
  new table: the colour is one more row beside the unicorn's own. Going back to an older jar is harmless.

**0.79.0: Lady Thimble.** The hostess of Rosebell Castle is made anew, as her toughest critic chose from three drafts: a young face with blue-green eyes, long golden hair with two braids, a wreath of white and purple flowers, and a violet gown open over a rose one. And from the drafts, for the Wardrobe: a big pink bow with a button on it (30 tokens). The people's part of the resource pack is now the same file after every start, so nobody downloads the pack again for nothing. No database change.

**0.78.0: snow angels.** The owner: "is there any way we can make snow angels?" Tap snow twice with empty hands (or hold the button), flop
down, see yourself wave from above, and get up beside your angel; two side by side get a heart. The wand's Snow spell leaves a little snow to
lie in on any lawn. See [Snow angels](#snow-angels--flop-down-wave-leave-an-angel). **Schema v45** (a `snow_angels` table, added at the first
start). Going back to 0.77.2 works: it starts with one warning about the newer database and doesn't show the angels.

**0.77.2: hi, Pip.** Pip is the same boy drawn finer, as his friend's dad chose from a picture: same hair, eyes, shirt, dungarees and grey
arm; new are the ends of his smile, blinking, seams and folds. Without the pack he is the built-in Sunny as ever, and a skin the owner chose
for him wins.

**0.77.1: lamb and lantern.** What the new people hold can be told at a glance (a lamb, a big horseshoe, a bow, a lantern, a bunch of
carrots, Santa's bell in his mitten), they are finished from behind and from the side (Santa's sack hangs on straps), and the gentleman in the
top hat smiles. The Wardrobe's dresses and suits, players' too, got small repairs: no shoe through the lace, clear buttons, friendlier suns.

**0.77.0: real people.** The owner's daughter looked at Santa, then at her dad, and said "no it's not": he was a default player in red
leather. Now everybody has a face, hair and clothes of their own, painted by hand and made of real shapes.
- **Santa** has a big white beard, a round belly, a floppy hat and his bell; **the Elf** has pointed ears and curled red shoes.
- **The regulars** are the people they always were, better made, each with one thing a child can point at: Biscuit a biscuit on his
  headband, Wren a small brown bird on her head, Mabel a daisy, Ozzie a lilac quiff and gold stars, Tansy round yellow glasses.
  **Pip is untouched.** A skin the owner chose for one of them stays. **Lady Thimble** is a dressmaker with a braid, a measuring
  tape and scissors, and the eight dancers at the ball are eight different people. The princess dresses have their own mark on the chest.
- **Courier:** whoever waits for a parcel is a person dressed for the country (they were villagers), and stands outside beside the door;
  they used to stand behind it. A villager already waiting in the world still takes the parcel.
- **Races on foot and with wings:** players and NPCs start beside each other, not inside each other's heads, and flying NPCs glide on
  spread wings. **Hide and Seek:** a helper behind something closed no longer sticks out of it.
- All of it is in the server's resource pack. Without the pack (and on Bedrock) the regulars, the dancers and Santa look as before, and a
  courier's customer is a plain figure in dyed leather. No change to the config or the database; going back to 0.76.0 works.

**0.76.0: play your flute.** The owner watched his daughter play alone for 35 minutes and wrote down what she couldn't work out: a unicorn
that was "nowhere to be found", animals she tapped because she loves them, a dance that was "just gone", a crown game nobody understood,
and games "being started but not finished a lot of times".
- **The Unicorn Flute** takes the horn's place (old horns turn into flutes). A right-click plays a little tune and the unicorn comes
  galloping from some way off. Whoever owns one has the flute whenever they are home, however they got there (a unicorn bought in the
  castle never gave its horn before), and the first time it comes by itself. From a room it waits at the nearest open place, with a
  glittering way to it; in a game a picture says that it is at home.
- **The turtle, the rabbit and the fox** say how hard they are: one, two or three stars, green, yellow or red, and Easy, Medium or Hard for the
  grown-ups. A tap on the rabbit or the fox is only a hello, with hearts; the green play picture over it chooses.
- **Nothing one needs just disappears.** The rabbit's dance is shown again by itself, and then its tiles glow and wait; the tea guests tell
  their wishes again. The fox stays a memory game, shows plainly how to see it again, and shows it once more to whoever takes no step.
- **The crown game** shows what it is: a big hand taps the tiara, and Lady Thimble looks into a vase to show how it goes. Where a jewel is,
  nobody ever tells.
- **The first round** of a game somebody has never finished is a short one. **Walking off is allowed:** a game waits, sleeps when nobody is
  there, and shows again what to do. Lady Thimble offers an unfinished one once.
- **A rule book** on a stand by every game and in the hall, to read aloud, also as `/hcm castle rules`.
- **`/hcm games castle story [player]`** (admins): what was begun and finished on the last visits, and where they stopped.
- **The food shelf** in the tea room is low and short enough to see everything on it (castle plan 5: it changes itself at the first start).
- **Back to 0.75.2:** the jar alone (a flute is then a goat horn that does nothing; `/hcm unicorn` gives a horn).

**0.75.2: room to walk in the trophy hall.** The owner: "make the door into the trophy room in the center ... and take the podium and
move that to the other side ... you kind of got to skirt by on each side"; "you stay shrunk in the main clubhouse unless you eat the cake".
- **The trophy hall** is open: the door is in the middle of its long east wall, and one steps out under the dome onto a round rug with
  a gold star and nothing on it. The podium, as it was, stands against the north wall at the end of the red runner, the records on
  both sides; one's own trophies, the big cup and the sunrise are at the south end. At least five blocks to walk in everywhere.
- **One's own size again:** whoever walks out of the Mini World or comes home from Mouse Town has no tiny potion in them any more.
  Drunk out in the Clubhouse it still lasts its four minutes, for the mouse holes there, or until a bite of cake.
- **Upgrade:** the hall is built over at the first start. A Clubhouse the owner saved himself keeps the hall it has.

**0.75.1: in by the front door.** The owner, on the first walk round: "when you enter the mouse world, you come in from the roof, which is
really odd"; "when you go into the trophy room, you're still small, so everything looks off in scale".
- **Mouse Town** has a mouse hole of its own in the wall beside the big clock. One comes out of it onto the floor, the whole town
  ahead, and walking back into it goes home, as the gold tile's bubble does. Nobody falls out of the sky any more.
- **The trophy hall:** whoever goes in is their own size there, whatever is left of the pink bottle.

**0.75.0: a new Clubhouse, and a town under its floor.** The owner: "Kind of clean up the whole place ... able to rearrange however they
would like"; "some great places and A LOT of them to hide in"; "SHE LOVES being tiny ... I wish it was a larger small world".
- **The great house:** the Clubhouse is built anew as one high, light hall with galleries, a library, a skywalk over the children's
  rooms and a room of its own for everything there was. Pictures show the way: a joystick to the Arcade, a toadstool to the
  Party Room, a pink bottle to the silly drinks, a dress to the mirror, gold cups to the trophy hall. Seats have cushions on 26.3.
- **Hide and Seek** has 91 places to hide for people and 75 for mice, dealt anew each round; helpers hide upstairs too, look
  behind curtains, never know where anybody is, and don't look for ever. No hints at any level. Whoever has had enough gets a
  horn ("Come out, come out!") or a bell ("Here I am!"). New: `house_count_seconds`, `house_seek_seconds`; `max_helpers` may be 4.
- **Mouse Town**, 32 x 64 blocks under the house, for whoever drinks from a pink bottle: as small as a mouse anywhere in the
  Clubhouse for four minutes, a bite of cake makes big again. Mouse holes lead down, a gold tile lifts home. Hide and Seek can be
  played there. It is only built where the 24 blocks under the house are empty.
- **The Game Parlor is shut off for good:** no window, sound, name tag or dot on the locator bar shows it, and its way in has moved
  (see [The Game Parlor](#the-clubhouse) or `/hcm games clubhouse status`).
- **Upgrade:** the new house is built over the old one at the first start. A Clubhouse the owner saved himself stays on disk; the
  new one is built over it, the trophy hall is kept. During December one of the Elf's and a few reindeer's places move; what was
  found stays found. **Back to 0.74.0:** the jar alone builds the old house again.

**0.74.0: how deep can you get?** The owner: "we both have absolutely fallen in love with the dropper game. The critic is already doing the
dropper in hard mode. So the easy mode essentially can just be thrown away ... if we could slightly change the color of each level".
- **The Dropper** has eight levels (mix `MPHTSGPX`) in wider shafts, with new kinds of drop: the Picture, the Swirl, Giant Steps, the
  Tube, and the Long Drop at the end. **The Deep Dropper** (`fresh_dropper_deep`) has ten (`SGTZXLGZNL`), with the Zigzag, the Needle and the Well,
  160 blocks down.
- **The Endless Dropper:** three hearts, a flag every five levels to start again from, the same levels for everybody all week, and a
  best depth to beat, alone or as a team with three hearts. The leader of a team picks where it starts.
- **Shades:** every plate of a shaft is another shade of one colour, from dark at the top to light above the water.
- **The Easy Dropper is retired.** Its times, stars, tokens and past courses stay; old ones can still be recalled into Classic
  Dropper. Its area empties itself. This week's Dropper is built again; open Cup entries on the two old ones are given back.
- Everybody is put on a ledge looking straight out over the drop. A hiccup of the server in mid-air is no bonk. Together, whoever is
  taken along past a level but lands half of them still gets a star and the first finish's tokens.
- **Tip:** Options > Video Settings > Clouds: OFF. The game's clouds drift through the deep shafts and hide the plates below.
- Config revision 31 (an owner's own mix and wait are kept). **Back to 0.73.0:** put the saved `config.yml` back with the jar.

**0.73.0: dinner is served.** The owner, after an hour and a half at the tea table: "I didn't notice any difference between the hard mode
and the medium mode ... in the hard mode, make it like a Simon Says ... maybe it would be best if we did like a coursed meal".
- **You choose, and that is what you play:** the turtle, the rabbit and the fox stand beside the tea party, the ball and the hunt.
  A tap counts for everybody, and the animal stands in the room while you play. (Until now the gentlest level in the room was
  played, whatever anybody had chosen.) Earlier choices don't count any more.
- **A meal in courses**, with sixteen new dishes under silver lids. The turtle has two courses, the rabbit three.
- **The fox is a memory game for grown-ups:** every guest tells its wish once. Three golden bells make them say it again; a wrong
  dish costs a bell, a perfect course wins one back. Seven courses, in the last ones the guests change seats, and a best to beat. A
  small child at the table has a little turtle at her place: her mistakes are free. The fox's ball (five steps, then seven) and
  the fox's hunt (no pictures of what a jewel is in) are harder too.
- **Tap the thing itself:** the cake to eat it, the cup to drink, a guest or its cloud to serve. The last cup stands on its plate.
- **Cushions:** every seat in the castle can be sat on (real cushions on 26.3); one tap sits down, any walking key gets up.
- **The three roses** in the hall (tea party, ball, lost tiara) each have a turtle, a rabbit and a fox of stone under them; a level
  that is finished comes to life for good.
- The castle's plan number is 4: a castle already built changes its seats at the first start. **Back to 0.72.0:** the jar alone.

**0.72.0: suits for Dad, and a mirror for her house.** Lilah's rule: nobody comes into the castle without dressing up. The owner:
"Well, Dad isn't going to wear a dress. So I'm going to need a bunch of handsome tuxedo type of things".
- **The gentleman's page** of the Wardrobe (the top hat at the bottom right): eight suits, six hats and funny faces, four pairs of
  shoes and three capes. The Black Tuxedo and the Patent Shoes are everybody's; most others cost 10 to 80 tokens; the Top Hat is
  for a finished tea party, the Starlight Suit for three balls, the Straw Hat for ten fish. Suits match her dresses.
- **The castle notices:** a sparkle for whoever dressed up, a bow for a gentleman, and a mirror on the plaza for whoever is in
  plain clothes (the tuxedo opens the suits, the dress the dresses). At the ball the ladies dance with gentlemen in matching suits.
- **A Wardrobe Mirror to craft:** a small flower in the top middle, two glass blocks under it, gold ingots in the other six squares
  (`recipes.mirror`). Against a wall or free in a room; it shows you in what you are wearing. A tap opens the Wardrobe; crouch and
  hit takes it down. It has a closed case, as the Clubhouse's mirror has now: nobody is seen standing behind it. `/hcm give mirror`.
- **Off with a click:** at home a crown, dress, shoes, suit or wings come off in the armour slots like armour, back into the
  Wardrobe. Armour put on by hand looks like armour.
- **Back to 0.71.0:** the jar alone (take crafted mirrors down first: the older version leaves their invisible blocks standing).

**0.71.0: Rosebell Castle is whole, and Sky Rings shows the way.** The owner, after the first evening at tea: "Oh my gosh this is
amazing"; and of the flying game: "there is nothing that tells you or shows you or indicates what the next ring is".
- **The lost tiara:** a parrot steals the tiara from the pedestal in the great hall and its three jewels hide in the castle. A
  cloud shows the *kind* of thing each is in (a bush, a bookcase, a vase, a hat box, a toy chest), never where: there are no
  other hints. Thirty places to look into, each with a surprise. Three hunts earn the **Rose Tiara** for the Wardrobe. For two:
  hide the jewels for each other. `games.castle.clue_pictures: false` takes the pictures away.
- **The ball:** tap a frog and dance where the shoes are, alone or as a pair; on the rabbit and the fox the steps are shown
  first (an eye means "look") and danced from memory.
- **The evening:** the tea party, the ball and the hunt each light a rose in the hall's window, and the sky over the castle moves on
  from morning to a starry night. Everything finished gives a singing flower to plant. With three roses the tower's bell calls:
  fireworks from the balcony, and once a day a present for the tower room (five to collect, then golden bushes). Roses, garden and
  gifts are shared, and kept. Tokens: 2 for the first of each a day, 6 at most (`games.castle.tokens`, `daily_cap`).
- **Sky Rings:** the next ring glows pink for whoever is flying, the one after it is dashed, an arrow and a trail of sparks point to
  a ring that is out of sight, and a missed one says so. The same on every flying course.
- **Smaller things:** Lady Thimble's thought floats over her hat in a cloud; the Wardrobe shows how many tokens there are, and what
  things cost, past 64 (a stack of items could not say more).
- **Admins:** `/hcm games castle gifts <0-5>` sets the presents in the tower room. **Back to 0.70.0:** the jar alone; the castle's
  evening waits in the database.

**0.70.0: the princess dresses have real skirts.** The owner, at the first pictures: "Shut up!!! This is amazing!!!!!!!"
- Each of the six dresses has a flared skirt of its own, with folds, its own motif, a lace hem, a waistband and a bow at
  the back. It turns, leans and sneaks with whoever wears it, gives way to every step, and lies over the lap on the unicorn.
- **CraftBridge Client 0.7.0** draws them, from models in the server's pack; without the mod, or with an older one, the
  dresses look as they did. An older HCM with the new mod looks as before, too.
- Somebody in a skirt is drawn taking smaller steps, and wings are spread over the skirt; only the picture changes.
- No config, data or block change. **Back to 0.69.0:** the jar alone.

**0.69.0: Rosebell Castle opens its gate, and a new trophy hall.** The owner, on the castle: "This looks amazing", and on
the old trophy room: "it looks really rough still".
- **Rosebell Castle** stands on its own floating island in the Games world: white walls, six towers with purple roofs, a
  garden with a stream, a bridge and cherry trees, a great hall, a tea room under a glass roof, a ballroom, a library and
  a tower room with a canopy bed. It builds itself at the first start, in a few seconds.
- **Ways in:** the toy castle by the north wall of the Clubhouse's Great Hall, its picture on the Games screen's Little
  ones tab, **Play together**, or `/hcm play castle`. **Home:** one tap on a pink door, the tower's bed or the Home item,
  then three seconds of petals. Your things wait at home, as in every game. Nobody can be hurt there; a long fall turns
  into a slow float.
- **Lady Thimble**, the hostess, curtseys and walks you to what there is to do. She is a storybook princess: long golden hair with
  two braids, a wreath of white and purple flowers, a violet gown open over a rose one, blue-green ribbons, and a button on her belt.
- **The tea party.** Tap the teapot and lay the table; animals in little crowns hop onto the stools, each with a cloud
  that shows what it would like. Take it from the sideboard and bring it. A wrong guess gets a giggle and nothing is lost.
  The turtle, rabbit and fox pictures choose how much there is to remember; everybody's first party is the turtle's. A
  second player can sit down and wish for something too.
- **Still to come:** the ball, the lost tiara, and the evening with its roses, garden, bell and gifts. Until then the
  ballroom is there to walk through and no picture points to it.
- **The trophy hall** is new: a red carpet through a great arch to the podium under a glass dome, columns with gold caps,
  shelves for every cup on blue walls, window seats that face the winners, and a big cup before a sunrise window. The
  Clubhouse rebuilds itself once (plan 19). The dome needs nine empty rows above the Clubhouse; where they are not free
  the hall is built without it. A Clubhouse you saved yourself keeps its own.
- **Every machine, cabinet and cup in the Clubhouse has a model of its own:** a hammer over Whack-a-Zombie, a snake round
  Snake, a barn on Farm Slots, a real wheel, a popping row of colours for Simon Says, and cups with a star, a gem and a
  heart. Your own models still win over them. A picture repainted from an older version may no longer fit.
- **Settings:** `games.castle` (`enabled`, `origin`, `max_players`, `idle_minutes`), added to an existing file by itself, as
  is `castle` in `dressup.show_in` (revision 30). Admins: `/hcm games castle status|rebuild|claim [confirm]|tp`.
- **Going back to 0.68.1:** put back the config.yml and the database copy from before the update along with the jar. The
  older jar leaves the castle's island standing, unused, and builds its own trophy hall again.

**0.68.1: what a second look at the real game found.** Nothing to do on upgrade; the Clubhouse is not rebuilt, and a
reindeer hunt that has begun carries on.
- **Rudolph** still hides behind the tree, but looks out past its left side, so whoever looks there sees his face and a
  bigger red nose. All the reindeer have eyes now, and Vixen on the ball pit is no longer lost in the dark.
- **Rudolph's Red Nose** is a shiny red ball. A nose you already earned changes by itself.
- **The unicorn's horn** turns with its head instead of running ahead of it. (The small nod of each stride is made by each
  player's own game; the client mod's next version draws the horn on the head for that.)
- **The Rainbow spell** stands across your view as a whole bow, smaller in a room or near a wall.
- **The red Close and blue Back buttons** from the Cookbook are on every play and shop screen, for a player whose pack is
  loaded.
- **Golf looks like golf:** a flag on a green for Golf of the Week and a windmill for Tiny Golf. A Snowball Fight that is
  closed is a dimmed snowball.
- Jade calls the Elf "Elf", with no name floating over him.

**0.68.0: Play together, one group for every game.** The owner: "It just felt very convoluted... Lilah kept getting trapped in my party and I couldn't ask her into different kinds of games."

- **One screen.** `/hcm together` (also `/hcm group`, the Together tab's first tile, and Play together in the Clubhouse kit) shows a picture for every game a group can play: the races, the Droppers, mini golf, Hide and Seek, the Snowball Fight in season, The Floor Is Lava and Falling Floors when it is on. The leader taps one and everyone is taken there from home, the Clubhouse or the Hub. Afterwards they are still a group, with a big green Play again.
- **Family follows by itself.** `/hcm group family <follower> <followed>` (admin, `hcm.group.family`), or two taps on a member's head. Whenever both are online they are a group, and the follower goes along with nothing to tap. It runs one way: the follower's tap on a game (or on Race again after a race) asks the leader, who taps one Go. A follower never leads the one they follow, whoever asked whom.
- **Friends are asked once.** One picture: Join or No thanks. After the leader's Go they see the game and a 5-second countdown with "Not this one". Sitting out keeps them in the group. A name that can't be asked says why.
- **Nobody is trapped.** The red button, `/hcm group leave` or logging off leaves. A group of one ends by itself. When the leader goes, the lead passes on. A follower is never left behind in a group with friends when the one they follow logs off.
- **The game waits for stragglers.** A Go waits up to 10 seconds for someone swimming, climbing, riding or just hurt, closes an open chest, and tells the leader who it is waiting for. Anyone who still can't come is in the next game.
- **Watch one race.** Watch on a race's or a drop's screen before its Go is for that one only; a second tap takes it back.
- **Gentler races, and Droppers together.** A race waits for everyone (up to `race_minutes`) and goes straight to its 3-2-1 unless the leader picks a warm-up. In a Dropper everyone drops at once, and `drop_wait_seconds` after the first splash everyone goes to the next level.
- **Pictures tell courses apart.** Parkour is green, yellow or red wool; a Dropper is a fish, water or snow bucket.
- **Gone:** Race with friends, Challenge someone, golf's Play with friends, and the per-course parties behind them.

Settings: `games.group` (`enabled`, `max_players`, `go_seconds`, `ask_seconds`, `race_minutes`, `drop_wait_seconds`).
- **Setting Lilah up, once:** `/hcm group family <her name> <your name>`. `/hcm group family list` shows who follows whom, and
  `/hcm group family <name> off` ends it.

**0.68.0, too: cleverer helpers in Hide and Seek and the Snowball Fight, and a clear podium.** The owner: "we need much better finders and much better hiders", and "She does need things a bit tougher than we have been building".

- **Three levels, as pictures.** Both setup screens have a turtle (Easy: the helpers as they were), two rabbits (Normal: where a new screen starts) and three foxes (Hard). The chosen one glints. The choice stays for the next round, and when everyone leaves, until the server restarts. `skill` under `games.hide_seek` and `games.snowball` says what a new screen starts on.
- **Hide and Seek.** On Normal and Hard the looker searches room by room, the good hiding spots first; a Hard one also listens for anyone walking. Helpers hide in spots worked out from the room, never two in one, and may sneak away when a looker comes close and can't see them. Easy keeps the giggles and the warmer-and-colder note; Normal giggles only near the end; Hard gives no hints. Nobody is ever found through a wall.
- **Found? Help look, or sit and watch.** Two more pictures: a spyglass (help look, as before) and a chair (watch from the dance floor until the round ends). Whoever is found sees that picture float in front of them. When only helpers are left playing, the round ends three seconds later, with a quiet "All done!" for whoever sat out. `games.hide_seek.found_helps` says what a new screen starts on.
- **Snowball Fight.** Normal helpers aim better, throw oftener and keep moving; Hard ones lead a moving target and step out of a snowball's way. A player named in `gentle_players` is always treated one level easier. Points, prizes and caps are the same at every level.
- **The trophy hall's podium** stands midway between two beams and is lower, with a block to spare over every winner's head. The Clubhouse rebuilds itself once (plan 18). A Clubhouse you saved keeps its own podium; `/hcm games clubhouse generated confirm` brings HCM's room back.

**0.67.0: the Magic Wand, dress-up and the unicorn.** For a small princess. Everything here is for looks and for fun: no
spell or costume hurts anyone, breaks a block or helps in a game.
- **The Magic Wand.** Craft it from a stick, an amethyst shard and glow berries. **Right-click casts** the chosen spell.
  **F** (swap hands) opens the spell wheel: tap a picture to choose. Sneaking and turning the mouse wheel changes the
  spell without opening anything. If the thing you click has its own use (a door, a chest, a ripe tomato, your horse),
  that happens and nothing is cast.
- **14 spells:** Sparkle, Bubbles, Bloom, Butterflies, Fireworks, Rainbow Sheep, Float, Happy Hop, Grow, Snow, Rainbow,
  Tiny, Giant and [Dance](#the-dance-spell--wand-one-animal-and-it-dances). The first two and Dance are known from the
  start. The **Spell School** (the purple book in the wheel) teaches the others one at a time, each for a small task shown
  in pictures.
- **Bubbles wash spells off.** On a Rainbow Sheep foam grows, the colours run down into a puddle and it shakes itself dry. A
  dancing animal bows and stops, Tiny and Giant (an animal, somebody else, or you yourself with nobody in front of you) go
  back to the right size, and a Float ends in a pillow of foam. Magic flowers fold up, and the wand's snow melts unless an
  angel lies in it. Pointing nearly at it is enough. An animal is only washed where you could build, as with the spells
  themselves. Dyed unicorn wings stay. `wand.bubbles_wash: false` makes bubbles only bubbles again.
- A wand is never lost: it stays with you through a death, and one on the ground doesn't vanish or burn. It rests at
  home: it does nothing in the Clubhouse, the Hub and the games.
- **The Wardrobe.** `/hcm wardrobe`, or tap the tall gold mirror in the Clubhouse's Foyer. Every crown, dress, pair of
  shoes and set of wings is a picture: bright if it is yours, a dark shape if not yet. Tap a bright one to wear it, tap
  it again to take it off, tap the hanger to take everything off. Everyone starts with the Gold Crown and the Pink Dress.
- **A big pink bow** with a button on it, tied on top of the head with two tails down the back: 30 tokens (`bow_pink`).
- **Getting more.** Tap a dark shape to see how. Some cost tokens (20 to 80). Four are earned: pick 10 flowers for the
  Flower Crown, feed 6 animals for the Meadow Dress, jump 100 times for the Glass Slippers, and look in the Clubhouse's
  mirror once for the Star Tiara.
- **Real armour stays on and keeps working** under a costume; it is only drawn as the dress. A costume is never dropped
  or lost. Players without the server's pack see gold and dyed leather instead.
- **The unicorn** costs 150 tokens in the Wardrobe. Right-click the Unicorn Horn (0.76.0: the Unicorn Flute; never used up) or type `/hcm unicorn`:
  it appears beside you, saddled, and only you can ride it. It can't be hurt, and since it has wings no fall hurts its
  rider either. (With `unicorn.glide: false` it is a horse again: a fall of more than six blocks hurts whoever sits on it,
  unless `unicorn.soft_landing` is true.) It trots off when you log
  off or go into a game, and doesn't come into the Clubhouse or the Hub.
- **It can't really be hurt, and likes to be looked after.** It comes with one full row of ten hearts, like yours. Right-click it with an apple, a
  carrot, sugar, wheat, hay, a golden apple or a golden carrot, or with a potion of healing or regeneration (also splashed near it): hearts, sparkles, a
  happy whinny and its nose. One press of the button gives it one, and after four in a minute it has had enough. While it is well it takes
  one potion or golden thing in a minute and only licks the next, and an enchanted golden apple always. Anybody may do this to anybody's unicorn; with empty hands other people stroke it, and its own rider does by sneaking.
- **Its doctor.** Seldom, after a good quarter of an hour's ride and an hour apart at the least, it is hungry or has a little ouch: three
  hearts are down, and a bubble over it shows a carrot and an apple, or a plaster and a potion. Any of the food or potions above makes
  it well, also from the saddle (click with it in the hand). It never gets worse, comes and carries you as ever, and is well by itself after ten
  minutes (sending it away and calling it again is no cure). `unicorn.needs: false` switches this off; `/hcm unicorn hungry|ouch <player>` shows it at once.
- **Goodbye.** With the flute in your hand stand still beside it and turn away from it. A picture of a waving hand comes up over the hot bar: play
  now, and it bows, trots off and is gone with a twinkle. Play again and it comes back; by itself it doesn't. Without that picture there is no
  goodbye: not in the first five seconds after it came or you got off, not while you walk or look at it, and not for somebody who plays over and
  over. A click at the unicorn, or nearly at it, always gets on. (`unicorn.goodbye: false` switches it off.)
- **Admins:** `/hcm wand give <player>`, `unlock <player> <spell|all>`, `reset`, `status`; `/hcm wardrobe give|take <player>
  <piece|all>`, `list`, `status`; `/hcm unicorn give|take|hungry|ouch <player>`, `dismiss [player|all]`, `status`. Switches, prices
  and times are under `wand:`, `dressup:` and `unicorn:` in config.yml, added to an existing file by themselves. If the
  unicorn's horn floats or sinks, nudge `unicorn.horn_forward` and `horn_up`. (The Wardrobe has nothing to do with **My
  Looks**, the Arcade's hats and trails.)

**0.66.1: the Kitchen's food is only ever the Kitchen's food, and `/hcm reload` is quiet.** Found by playing with a real
game client.
- **Strawberry Jam is no longer a honey bottle.** The recipe viewer (JEI) listed the jam in every recipe that takes
  honey, because underneath it was one. Every Kitchen food, ingredient, crop and seed packet that some vanilla recipe
  could use is now built on an item no vanilla recipe, furnace or composter uses. They look and are named the same.
- **The jam jar comes back.** A recipe that uses Strawberry Jam gives its glass bottle back, one for each jam used, also
  from a Crafter.
- **Santa called in early** (`/hcm christmas santa now`) no longer makes the Christmas-morning presents a try-out.
- **Food you already have changes by itself** when you pick it up, open the chest it is in, or join. A stack never
  grows past its limit. If the start-up log says Kitchen recipes are "matched as exact items", open the chests and
  crafters of any automatic kitchen once.
- A Copper Golem sorts by the item underneath, so it puts some different dishes in the same chest.
- **What went by the item underneath now goes by the food:** the "Cook 16 food" quest, the Marketplace's department and
  label (a listing made earlier moves to Food when it is restocked), a golem's "holding" tag, and the Feast pot.
- **`/hcm reload` leaves recipes that did not change alone.** It used to put all 94 back one at a time, and the server
  told every player each time: a game with JEI froze for most of a minute. A reload that changes no recipe now sends
  nothing. A start-up line says whether every recipe builds the same twice, which is what this goes by.
- **The Cookbook** has its own buttons (page back, page on, Back, Close), and Back goes to the screen you came from,
  also after turning pages.
- **Plants** no longer show a thin green strip on each side, and Jade names the plugin properly under them.
- **The farm on a server whose world is not called "world":** a new config takes the server's real world name. An older
  config that names no world you have gets one warning in the log with the line to write.
- **From the console:** `hcm farm grow <player> [radius]` and `hcm farm grow <world> <x> <y> <z> [radius]`.

**0.66.0: Christmas little events, and the food art touched up.** The owner: "this Christmas event has been less than
impressive... something quick and simple for the next 3 days." Three small things to find in the Clubhouse, none with a
sound or glow that leads to it (he asked for no homing hint: "it's just too easy").
- **The Elf** (1 December to 1 January): a small elf hides in one of 18 places across the three rooms, a new place each
  day and the same place for everyone. Tap it for a jingle, a candy cane and 3 tokens; after that it only waves until
  tomorrow.
- **Rudolph's reindeer hunt** (1 December to 1 January): eight small reindeer are hidden around the rooms. Tap each one
  to fill a picture counter of eight dots. All eight earns the keepsake "Rudolph's Red Nose" and 40 tokens, once each
  Christmas. Progress is kept per player and survives a restart.
- **Cookies for Santa:** from 23 December a plate and a glass of milk sit on the little table by the fireplace. Tap
  the plate to leave a cookie (one treat per player). There is nothing to bring: your own things wait at home while
  you are in the Clubhouse, so a plain tap is enough and takes nothing from you. If you are holding a candy cane the
  Elf or Santa gave you on this visit, that is left instead and taken from your hand. From Christmas morning to 1
  January the plate holds crumbs, and each player who left something taps it for a thank-you: 2 candy canes and 15
  tokens.
- **On entering the Clubhouse**, once per visit: one jingle and up to three picture icons that say there is something
  to find today, not where.
- Each piece has its own switch and dates under `arcade.events.christmas` (`elf`, `reindeer`, `cookies`,
  `arrival_hint`), added to an existing config automatically. Admins: `/hcm christmas elf where|move`,
  `/hcm christmas reindeer where|reset <player>`; `/hcm christmas status` lists all three (and says in red if fewer
  than eight reindeer have a place, which can only happen in a room you saved yourself), and everything works under
  `/hcm christmas preview` without paying tokens (a preview still takes a candy cane held in the hand). Calling Santa
  early with `/hcm christmas santa now` is a try-out of his candy canes only: the presents, the Elf, the reindeer and
  the plate carry on for real. `/hcm christmas reset <player>` keeps the treat that player left for Santa. The Clubhouse
  itself is not rebuilt, and the resource pack gains nothing for these.
- **Food art:** 39 of the owner's pictures get small repairs (stray specks, off-colour pixels in the outlines, the
  brownie's yellow fringe, the rice sack's halo); the pancakes' see-through gaps are shadow, the sushi roll's empty
  side is filled, the strawberry has pink cheeks, the ice cream cone loses its sticker border; s'mores, waffles,
  grilled cheese and the lettuce seed packet are the owner's new drawings; the Cookbook's recipe arrow is gold. The
  pack rebuilds itself with them; nothing to upload.
- Not checked in a real game: how the elf and the reindeer look, and whether each hiding place is fair for a
  four-year-old. Positions, the once-a-day and once-a-year rules, the rewards and a restart were checked with bots on a
  test server.

**0.65.1: No floating names over the plants.** The owner, with a screenshot of a large "Lettuce" floating over a
plant: "can we remove it from the actual world otherwise our farm is going to look REALLY messy". 0.64.2 put the crop's
name on each plant's hit box, and the game shows such a name in the world whenever the plant is looked at. Jade never
used it (0.64.3's label is what Jade shows), so the name is gone. Jade's own box still names the crop. The pack does not
change. Nothing to do on upgrade; plants already growing lose the name at the restart.

**0.65.0: The owner's own food art.** The owner had new pictures made for all 62 Kitchen pictures (every food,
ingredient, crop, seed packet, the Cookbook and its arrow) and asked for them to be the plugin's own, so they no longer
depend on a drop-in folder. The jar now carries them (`/art/food/<id>.png`, 64 x 64) and the pack gets them as they are;
a name without one keeps the picture painted in code. The growing plants' pictures are unchanged.

- **On upgrade:** the pack changes. A server whose CraftBridge hosts the pack itself (`resource-pack.host`) has nothing
  to do. A server that hosts the zip elsewhere (`resource-pack.url`) uploads the new zip once.
- **A drop-in of the same pictures** in `plugins/CraftBridge/pack/sources/` can be deleted. A drop-in still wins over the
  built-in art, so one left there with older pictures would keep showing those.

**0.64.3: Jade knows the crops.** The owner uses Jade, and looking at a growing plant told them nothing. Jade skips
interaction entities, so the name 0.64.2 put on a plant's hit box never reaches it. Jade does show a block as the item of
a display entity inside that block's cube (its "datapack blocks"), so each plant now has an unseen label display in the
middle of its farmland block: the crop's item, named "Lettuce" or "Lettuce (ripe)", marked with Jade's `$jade:stack`,
and drawn with the pack's picture when HCM's models are in the pack. Looking at the soil a plant grows in shows the
crop in Jade. Looking only at the plant's leaves with nothing but sky behind them still shows nothing: the plant is
not a block. The pack does not change. Nothing to do on upgrade.

**0.64.2: Foods keep their picture on the ground, and plants have names.** The owner: "When you break the lettuce
after it grows, it turns into a vine of some sort... Until you pick it up", and a what-am-I-looking-at mod "has no idea
what our items are". The pack does not change. Nothing to do on upgrade.

- **On the ground.** A dropped Kitchen item (a harvested crop, a tossed food) used to be stripped to its plain base, so
  lettuce lay there as a big dripleaf. With the recipes' pictures on (`kitchen.book_pictures`, the default) it now keeps
  its picture on the ground too. With the pictures off it is the plain base, as before.
- **Plant names.** Each growing plant's hit box carries the crop's name (Lettuce, Tomato and so on). The game shows it
  as a name tag while you look straight at the plant, and a look-at mod that reads entity names can show it. It is never
  always-visible, so a field isn't a wall of labels.

**0.64.1: Drinks have their own names.** The owner, with a screenshot of the Cookbook: Apple Juice's tooltip read
"Uncraftable Potion". A drink is a potion bottle underneath, and while a potion carries potion contents the game names
it after them and ignores the item's own name. Drinks no longer carry potion contents, so all six show their names
(Apple Juice, Hot Chocolate and so on) in the Cookbook, the inventory, the recipe book and JEI. Drinks already in
inventories and chests are fixed by the look-over within a couple of seconds. A player without the pack now sees a
plain bottle rather than one in the drink's colour. The pack does not change. Nothing to do on upgrade.

**0.64.0: The Cookbook, and every food shown as itself.** The owner couldn't find brownies or apple juice: "JEI doesnt
even show the apple juice or the brownies at all"; "make the cookbook an item so you can open it and read it like a recipe
book". The foods were there, but the recipe book and JEI drew them as their plain base items (a brownie as a cookie made
from bone meal and two bricks). **On upgrade: the pack changes (two new pictures), so a server that hosts the pack zip
itself (`resource-pack.url` in CraftBridge) must upload the new `plugins/CraftBridge/pack/craftbridge-java.zip`.**

- **Recipe book and JEI.** With `kitchen.book_pictures` on (the default) and HCM's models in the pack, every Kitchen
  recipe's result carries its picture, and the ingredient slots show the tomato, cheese and dough. A recipe's result and
  the food a pack player holds are the same item, so they stack and JEI matches them. A player without the pack never
  holds a missing model, but does see the missing-model cube in the recipe book: switch `book_pictures` off if someone
  plays without the pack.
  - Ingredients are matched by food id with Paper's predicate choice where the server's Paper build has it (a steady
    picture); on an older build the slot alternates between the picture and the plain base, and the start-up log says so.
  - The two-second look-over and opening a chest, furnace or smoker now settle any Kitchen item onto its current
    definition.
- **CraftBridge 0.20 and its client mod (optional).** HCM tells CraftBridge which items are its foods, lists all 61 of
  them per player look (dishes, ingredients, crops, seed packets, the Cookbook) and describes every recipe's slots, so JEI
  lists the crops and seeds too and shows each recipe's real ingredients. Silent on CraftBridge 0.19 or without it.
- **The Cookbook.** A picture menu with six sections (Meals, Breakfast, Treats, Drinks, Ingredients, Garden), pages you
  turn with arrows, and a page per food: what goes in, where it is made, what comes out. Tap an ingredient to see how
  that is made. The Garden shows each crop over its seed packet and how to get it: grass, seed packet, farmland (rice:
  with water), ripe plant, produce. Nothing can be taken out.
  - **Ways in:** `/hcm cookbook` (anyone; permission `hcm.cookbook.use`), the Cookbook item, and a Cookbook site on the
    PC.
  - **The Cookbook item:** craft it from a book and wheat; right-click to read. It doesn't open in an HCM game, and it
    can't be enchanted, shelved, renamed or sold. Admins: `/hcm cookbook give <player> [n]`.

**0.63.1: The pack's pictures for everyone who has the pack.** The owner: "All my textures are weird", with the ball
pit showing firework stars, and the same for Lilah. HCM decided who sees its art from the last answer a player's game
gave to *any* resource pack. The server sends more than one pack, so one of the others failing put everyone on the
plain stand-ins (balls as firework stars, foods as their base items, the side rooms' stand-ins) even when CraftBridge's
pack had loaded. HCM now asks CraftBridge whether the player loaded its pack, and only goes by the last answer when
CraftBridge can't be asked. Nothing to do on upgrade.

**0.63.0: The Kitchen and the farm.** The owner: "I think we need to add a bunch of food to minecraft - These foods are
getting pretty boring." Nothing to do on upgrade. The database moves to v44 (a `farm_plants` table) by itself, and the new
config blocks `kitchen:` and `food.farm` are added to existing configs automatically.

- **33 new foods and 15 ingredients.** Meals (pizza, cheeseburger, tacos, spaghetti, sushi, fried chicken, chicken noodle
  soup, grilled cheese, hot dog, fries, mac and cheese, fried rice), breakfast (pancakes, waffles, bacon and eggs,
  cereal, donuts, toast with jam), treats (ice cream, strawberry ice cream, glow cupcakes, brownies, strawberry
  shortcake, popcorn, s'mores, carrot cake) and drinks (hot chocolate, berry lemonade, strawberry smoothie, apple juice,
  chocolate milk, milkshake). 22 of them need no farming.
- **Recipes:** every recipe is in everyone's vanilla recipe book from the moment they join. Click one to fill the grid.
  Cook in a furnace, a smoker or on a campfire: raw pizza becomes pizza, batter becomes pancakes, and a marshmallow
  toasts only on a campfire. Bowls and bottles come back.
- **Effects:** ten foods give a short, harmless effect, all level I for 10 to 60 seconds:
  - taco: Fire Resistance
  - sushi: Water Breathing
  - carrot cake: Night Vision
  - popcorn: Jump Boost
  - hot chocolate: Regeneration
  - smoothie: Speed
  - berry lemonade: Dolphin's Grace
  - cereal: Haste
  - soup: Absorption
  - glow cupcake: Glowing

  Nothing from the Kitchen can be eaten in an HCM game, sold to the market, or used in vanilla recipes.
- **Six new crops:** tomato, lettuce, corn, rice, strawberry and chili pepper.
  - **Seeds:** break grass and ferns to find them. Each is easiest to find where it would grow: rice by water, chilis
    where it's hot, corn on the plains, strawberries in the woods, lettuce in cool places. Village chests have some too.
  - **Planting:** right-click farmland with seeds. Rice needs water within 4 blocks. Planting respects land protection.
  - **Growing:** bone meal hurries a plant. Plants take about 20 minutes to ripen and keep growing while nobody is near.
  - **Picking:** right-click a ripe plant. Tomatoes, strawberries and chilis grow back; lettuce, corn and rice replant
    themselves. Break a ripe plant for its crop and a seed or two. Trampled farmland knocks a plant off, but you get it
    back.
  - Plants are display entities on real farmland, so no block's look changes.
- **Pictures:** with HCM's pack, every food, ingredient, seed and plant stage has its own painted picture. Without the
  pack you see a similar vanilla item or crop.
- **Settings:** `kitchen:` (`enabled`, `effects`, `effect_seconds`, `disabled`) and `food.farm` (`enabled`, `worlds`,
  `grow_minutes`, the seed chances, `rice_needs_water`, `right_click_harvest`, `max_plants_per_chunk`).
- **Admin commands:**
  - `/hcm food list`
  - `/hcm food give <player> <id> [n]`
  - `/hcm farm give <player> <seed|produce> <id> [n]`
  - `/hcm farm status`
  - `/hcm farm grow [radius]` (from the console: `<player> [radius]` or `<world> <x> <y> <z> [radius]`)

**0.62.0: Christmas.** The owner: "I don't know if something was supposed to happen for Christmas, but nothing has
happened for events or anything like that on the server." Nothing to do on upgrade; no rebuild (the Clubhouse plan is
unchanged). New config blocks `arcade.events.christmas` and `games.snowball` are added to existing configs automatically.

- **Christmas in the Clubhouse (December 1 to January 6).** A big tree with twinkling lights and a gold star in the Great
  Hall, a stocking with each player's name on the fireplace, lights on the bar, a wreath in the Foyer, and snow falling
  outside the windows.
- **Santa (Christmas Eve, 9 in the morning to 9 at night).** He walks around the Clubhouse and waves. Tap him for a candy
  cane: your first one is a keepsake to keep forever, and after that he gives up to three real candy canes a day. Eating
  one gives Speed I for 30 seconds (also inside the Clubhouse; not in races or games). With the pack the canes are
  striped (`hcm:candy_cane`, `hcm:candy_cane_keepsake`); without it they show as a stick and an apple.
- **Christmas morning (December 25 to January 1).** A wrapped present with your name under the tree, with a sparkle over
  yours. Tap it for a Christmas Star keepsake and 100 tokens, once per Christmas.
- **Snowball Fight (in the Hub, December 1 to January 6).** A snowy square with snow forts appears next to a snowman.
  Tap the snowman, or the snowball on the Games screen, and pick with pictures: everyone for themselves or red against
  green, 2, 3 or 5 minutes, and up to three NPC helpers. Click to throw soft snowballs; a hit is a point and a puff of
  snow, and nobody gets hurt or slowed. Helpers throw gently and go easiest on players listed in
  `games.snowball.gentle_players`. Fireworks for the winners, a few tokens for everyone (12 a day at most), and Play
  again is one tap. The square is made of display entities only, so no blocks in the Hub change.
- **Admin:** `/hcm christmas status | preview <MM-DD> [HH:mm] | preview off | present give <player> | reset <player> |
  santa now|stop|auto`, and `/hcm snowball status|on|off|auto|start|stop|here [clear]|rebuild`. Previews pay no tokens
  and don't use up anyone's real present.
- **Fix:** NPC players no longer all switch off when a mannequin is given a held item or wings.

**0.61.0: Hide and Seek, a bigger Mini World, and a remade Game Parlor.** The owner: "She did ask if there was a way to
play hide and seek"; "Mini World is a HIT! Can we make it larger and a bit more fun areas?"; "the parlor is great - but we
need to make the ceilings much taller ... the TV is in a weird spot ... Maybe we remake the parlor again to give it more
space?" The Clubhouse rebuilds once (plan 17) and, where it can, claims 14 empty rows over itself for the taller Parlor.

- **Hide and Seek.** Tap the pink toy box with the big eye on the Party Room's party floor (or Hide and Seek on the Games
  screen's Little ones tab while you're in the Clubhouse). The screen is all pictures: who looks (your face, someone
  else's, or an NPC helper), who plays (everyone who taps the green Join, plus up to three helpers), and where (the cake
  for the Party Room, the jukebox for the Party Room and the Arcade, the door for the whole downstairs; never the Parlor).
  The looker faces the wall with eyes covered and counts down from 30 while everyone hides. Name tags are hidden, and
  anyone who wanders off is popped back in. Tap someone, or get close to someone you can see, to find them; whoever is
  found helps look. After 45 seconds anyone still hidden giggles now and then, and the looker hears a note that gets
  higher the closer they get. Find everyone in three minutes or the hiders win and glow where they hid; Play again is one
  tap. Lilah can play alone: a helper looks for her slowly, or helpers hide for her to find. It's free. Settings are
  under `games.hide_seek`.
- **The bigger Mini World** runs to the back of the Party Room: a castle with a lookout and a slide, a giant toadstool,
  a mossy cave with a tiny secret door (the way up to the secret trophy room now), and the **Mouse House**, whose mouse
  hole is too small even for a Mini World visitor. Drink a shrink bottle (there's a shelf of them right by the Mini
  World's doors), go in, and squeeze through to a secret party; the room is big enough to grow back in, and you leave by
  the back window, a drop you can't climb back up. In the Mini World the shrink lasts up to a minute
  (`games.clubhouse.trophy_room.mini_drink_seconds`), with a chime five seconds before it wears off.
- **The Game Parlor, remade.** It takes the whole upstairs with a ceiling about three times as high, tall windows and
  chandeliers. Mob Races' table (the same table) stands in the middle where you arrive; the machines run down one wall,
  the card tables have their own corner. The sports bar has a 14-block counter with seven stools, and the **video wall
  hangs high over it** (11 x 6), with the Sports Board under it, a score TV each side and the ticker along its bottom;
  two rows of armchairs face it. A server that can't build higher keeps the old Parlor.
- **If you made a Collins screen on the old video wall**, remake it: `/collins remove <name>`, look at `6110 176 8589`
  and `/collins pos1`, look at `6110 181 8599` and `/collins pos2`, then `/collins create <name>` (default site; `/hcm
  games clubhouse tv list` prints your corners and these steps).
- **The secret trophy room** moved into a hidden attic over the Parlor, reached by the cave's tiny door. Its front half
  is the trophy hall: last week's podium for "Photo time!" and the record pedestals.
- **The Arcade Room:** the ball pit is full of shiny plastic balls in seven colours (no more apples), nothing on show
  looks like food any more, and the mob heads in the display case face out and fit inside the glass. The Party Room's
  balloons are proper round balloons that bob.

**0.60.0: the sports bar.** The owner: "For the bar, can you make several TVs? ... a ticker that shows the scores of
the games. Also, any place we can check our bets after the fact to show how we did?" The Clubhouse rebuilds once (plan 16).

- **Score TVs.** The Parlor's sports corner has three TVs: one in the wall beside the Sports Board and two hanging from
  the beams at either end of the lounge, with a picture on both sides. Each shows a real game's live score (league,
  clock, both teams and their points, the winner in green when it's over) and moves to the next game every 8 seconds.
  With nothing on, they list the next games. Scores come from Kalshi, the Sports Board's own source, about once a
  minute while someone is on; finished games stay up for about 12 hours.
- **A score ticker** hangs over the counter and scrolls every score along.
- **Your own score TVs.** Build a screen anywhere in the Clubhouse, look at the middle of it and type
  `/hcm games clubhouse tv add` (add a number from 1 to 6 for how many blocks wide it is). It stays through restarts
  and rebuilds; `tv remove` takes the nearest one down and `tv list` lists them.
- **A video wall for Collins.** The Parlor's east wall by the race track has a big flat black wall, 7 wide and 4 high,
  ready to become a Collins video screen (YouTube and Twitch, live too). In the games world, look at the bottom corner
  block `6095 170 8578` and run `/collins pos1`, look at the top corner block `6095 173 8584` and run `/collins pos2`,
  then `/collins create sportswall` and `/collins seturl sportswall <link>`. Stand east of the race track while you
  do it. `/hcm games clubhouse tv list` prints the corners too. HCM never removes Collins' screen.
- **My picks is your full history:** every pick, newest first, page by page, each finished one with the game's final
  score. A summary says how many you won and lost, what went in and came back, and whether you're up or down overall
  and this week, next to everyone's record together. The "your pick won" message now gives the final score.

**0.59.0: the Kids' Party Room, a tidier Parlor, a ball pit that moves, and a face lift for every menu.**
The owner: "The trophy room is massive now and very empty... The Parlor needs to be reworked... The ball pit in the
arcade would be amazing if the balls moved!! ... the menus for the Games menu when you click on the console are a bit
messy again." The Clubhouse rebuilds once (plan 15); the main room, the Arcade Room and Mob Races' table are unchanged.

- **The Kids' Party Room** (where the Trophy Room was). A light-up dance floor kept open for party games, balloons and
  bunting; a slime **trampoline** that bounces you as you land (crouch to stop; nobody in the Clubhouse takes fall
  damage); and the **Mini World**: walk through the little purple doorway and you're a third of your size, walk out and
  you're yourself again (also on leaving, quitting or a restart: the size is never saved). Inside are a hedge maze with
  a cake and a star at its middle (it chimes and sparkles when you get there) and a two-floor doll's house. Every
  trophy is now at the room's far end: the weekly podium, the record cups along both side walls, and the secret
  room's door. The secret room's cups sit in its far half with a red runner up to the big gold cup.
- **The Game Parlor**, laid out again around Mob Races' table: a card corner (Twenty-One, Higher or Lower, Texas
  Hold'em, a spare table), the machines down the east wall with a wide lane in front, a slots corner by the back row,
  and the Sports Board with its counter and lounge.
- **The ball pit's balls scatter** when someone jumps in, then roll back.
- **Every menu** follows one house style: dark titles that read on the title bar; page arrows in the bottom corners,
  Back or Close in the middle with How to play beside it; a barrier only ever means "way out"; long descriptions wrap
  neatly. The Games screen shows All as one row per kind of game, Picture Bingo and the kid race have their own
  **Little ones** tab, and every game has its own picture. The Arcade hub packs its buttons side by side and shows a
  door only when there's something behind it.

**0.58.0: playing cards you can read at a glance.** The owner: "Can we make it so Jacks show a J, Queens are Q and such
on the cards? Any way we can make a bit of art for the cards to show what the cards are a bit better than a paper?"
Every card in the Parlor's card games (Twenty-One, Higher or Lower, Video Poker, Texas Hold'em) is named with its short
form first, in its suit's colour: "J♠ Jack of Spades", "10♥ 10 of Hearts". In Twenty-One a card's number is still
what it counts (a King 10, "Counts as 10"); in the other games it is the card's rank with Aces high (J 11, Q 12, K 13,
A 14). With CraftBridge running, HCM adds pictures of all 52 cards and a card back to the server's pack (drawn by the
plugin: pips, a big Ace, two-headed Jacks, Queens and Kings in gold frames, a blue back): Java players who accept the
pack see real cards (and no number on them in the poker games and Higher or Lower). Bedrock players and anyone
without the pack see the plain cards with the new names. Your own art: a 32 x 32 PNG at
`assets/hcm/textures/item/cards/<rank>_<suit>.png` (`queen_hearts.png`, `10_spades.png`, `back.png`) in a
CraftBridge drop-in; a whole card: `assets/hcm/items/card_<rank>_<suit>.json`. `/hcm games clubhouse models` counts
yours. Not yet seen in a real 26.2 client: the flat card pictures (they are built like vanilla's own item pictures).
**Back to 0.57.1:** the jar alone.

**0.57.1: getting up from a seat leaves you where you are; the Sports Board's wall turns its pages; Twenty-One's totals.** The owner: "when you stand up, it auto warps you to
the location you come into the clubhouse. Even if you are in the parlor". Standing up from a chair, stool or cushion
(26.3) is a small "dismount" teleport, which the games read as a nudge and answered by sending a Clubhouse visitor
back to an arrival spot. Now only a visitor who is out of the room (fallen through, or moved out) goes back. The Hub
had the same rule for getting off a horse, out of a boat or out of bed: now only a real fall (under the world's floor)
sends a Hub visitor back. **The Sports Board's wall turns its pages** (the owner: "The games should rotate through,
they only show the first 4-5 games"): every game on the board, five at a time, the next five every 8 seconds, the
heading saying which page ("2/7"). **Twenty-One shows each hand's total** in a tile of its own right after its cards
(the number as its count: green, gold at 21, red over 21; "7 or 17" for a soft hand still in play; the Arcade's
"shows 9" while its hole card is down), so nobody has to hover over a player (the owner: "can we show the Totals more
obvious"). **Video Poker's cabinet:** its cards stand out from the screen (they flickered into it). **Back to
0.57.0:** the jar alone.

**0.57.0: four new games, a free Picture Bingo, and a harder Floor Is Lava.** The owner: "Let's do the games you
mentioned next!" and "the floor is lava game is WAY too easy... when you get in through the arcade machine you should
be able to pick any level you want... if the room could change maybe that would be more fun".
- **The Floor Is Lava, harder and never the same.** The Arcade Room cabinet now offers all three modes as pictures
  (one, two or three blocks of magma). The playroom is 48 x 48 (a shipped room claims its new ground at the next start)
  and its furniture moves: somewhere new every game, and in Group and Challenge every round (it sparkles and hums
  first; whoever stands on a piece rides along). The lava's timing is random, stars come out on the furniture during
  the lava, Group has a star goal each round and three hearts, Challenge needs a star every round, and most rounds bring
  a surprise (a piece that sinks, lava on one side first, a quick rise, a star shower, a bouncy slime cushion). Little
  stays unlosable, with a new room every game. New boards `lava:group2` and `lava:challenge2`.
- **Texas Hold'em** on its own card table in the Game Parlor: a friendly table with free play chips (NPC players sit
  in), a tokens table and a money table (real players only; the house keeps nothing).
- **Bingo Night** in the Parlor (1 to 4 cards a round, a number every two seconds, line and four corners), and
  **Picture Bingo**, free for little ones, with its own cabinet in the Arcade Room: animal pictures and sounds, three in
  a row for fireworks and a couple of tokens.
- **Video Poker** (Jacks or Better, 93.5 of every 100 back with the best play) and **Creeper Fuse** (one fuse for the
  whole Parlor: cash out before the creeper goes off) on the Parlor's walls.

**The Clubhouse rebuilds once** (plan 14: the Hold'em table and three machine mats in a grown Parlor; a Parlor at its old
size is unchanged, and its new games are reached with `/hcm play`). **The Floor Is Lava's room rebuilds and grows
once.** No schema change; new config sections `games.holdem`, `games.bingo`, `games.kid_bingo`, `games.video_poker`,
`games.creeper_fuse` and three new `games.floor_is_lava` keys arrive through the backfill (no config revision). **Back
to 0.56.0:** the jar alone, but first stop any Hold'em table (`/hcm games holdem stop all` pays everyone back). The
0.56.0 jar has not been tried on a grown Floor Is Lava room: check `/hcm games lava status` after going back.

**0.56.0: a bigger Arcade Room and Game Parlor, filled.** The owner: "make it large enough that we can add more
things, but not so big it looks empty". The side rooms' wing is 16 rows deeper (the Clubhouse box is 32 x 16 x 64,
was 48; it stays on the chunk grid). The Arcade Room gets a walled ball pit with balls in it, a bean-bag nook (real
bags: a base, a back and a roll), a prize-and-plush case with a counter, a viewing area with stools for the kid race,
and four spare cabinet places (13 in all). The Parlor gets a lounge, room for two more card tables, and the **Sports
Board on its east wall**: tonight's games and what $10 pays, kept up to date, with a counter and stools in front.
The Trophy Room gets armchairs and planters. **The Clubhouse rebuilds once** (plan 13). The new rows have their own
claim (`gen.clubhouse.wing.claim`), taken only when they are clear of every other area and empty; otherwise the side
rooms keep their old size, the console says why, and `/hcm games clubhouse rebuild confirm` claims rows that are only
blocked by blocks. Nothing else changes: no schema, no config revision. **Back to 0.55.0:** the jar alone; the
Clubhouse rebuilds once at its old size, and the new rows' blocks stay standing outside it.

**0.55.0: the Sports Board, picks on tonight's real games.** The owner: "can we make a betting area in the parlor
for sports ... Kalshi is open api that we could get the games, scores and lines from". In the Game Parlor,
`/hcm play sportsbook` (its wall board came in 0.56.0) shows tonight's NFL, NBA, NHL, MLB and college
games from Kalshi's public markets, each side with its chance and what $10 pays. Money only, with the Parlor's money
play rules. See [The Sports Board](#the-sports-board-0550). **Schema v42** (a `sports_picks` table, added at the first
start); a new `games.sportsbook` config section (no config revision). **Back to 0.54.1:** the jar alone is not
enough while picks are open (0.54.1 doesn't know them): let them settle first, or keep 0.55.0.

**0.54.1: Whack-a-Zombie for controllers, and no ball pit.** The owner: "Whack-a-Zombie is just not controller
friendly at all!" Bedrock players now get the nine holes side by side (one press from one to the next), and the
Arcade Room's cabinet and Bedrock's Classic play **gentle**: one zombie at a time that waits up to five seconds for
you, no villagers, with its own high-score board (`gentle`), so quick Java rounds and gentle ones never share a
board. The daily board is unchanged for everyone. And the Arcade Room's ball pit is gone ("a weird thing kind of
sitting in the hallway"): **plan 12, the Clubhouse rebuilds once.** **Back to 0.54.0:** the jar alone (plan 11 again).

**0.54.0: Lilah's Mob Races, and an Arcade Room with every kid game.** The owner: "take the mob race and plop it
into the arcade ... make it for my daughter" ("Free, prize only if she wins"), and "There were two Simon Says in the
arcade ... it looks very empty". The Arcade Room gets **its own race track** (the Parlor's table turned north-south,
with a rug round it), where **Mob Races is free**: tap the table, tap a racer (big pictures, nothing to read), and
if it wins, fireworks and 2 tokens (10 a day at most); if not, a cheer for the winner and nothing lost. **Every kid
cabinet game has its own cabinet now**, no repeats: new ones for Creeper Sweeper, Ore Merge and Connect Four, beside
The Floor Is Lava's. The room is dressed up with coloured lamps, a ball pit, a case of plushies and bean bags.
**Plan 11: the Clubhouse rebuilds once.** See [Lilah's Mob Races](#lilahs-mob-races-0540). A new `games.kid_races`
section is added to config.yml at the first start (no config revision); no schema change. **Back to 0.53.0:** the jar
alone; 0.53.0 rebuilds the Clubhouse once more (plan 10).

**0.53.0: Mob Races gets real odds and stats; the NPC regulars walk.** The owner: "give us real odds and real stats
on the mobs. So you could actually win more on longshots ... As right now its a straight guess", and of the NPCs, "I
don't know if there is a way for them to walk in instead of just disappearing". Every race now has a **card**: each
racer's Speed, Stamina and Start, today's form and its last 5 finishes on this server, which together set its real
chance of winning; a longshot really does pay much more, and every pick gives back about the same over time. See
[Mob Races](#mob-races-0500). The Clubhouse regulars **walk** in from the front door, between the bar, the chairs and
the machines, and out again, on paths worked out from the room's own plan. No config, schema or block change. **Back
to 0.52.1:** the jar alone (a race entry left open settles by its own data either way).

**0.52.1: the Game Parlor's way in is a secret book.** The owner: their four-year-old "walked right up to that lever
and boom straight into the parlor" ("lets make it much harder to find the secret parlor"). The lever is gone: the way
in is the top row's second book from the left (as you face it) of the 19th Hole's wall of books, and only a **crouched** tap
opens it. Nothing is drawn, and a plain tap does nothing. (To keep a child out for good, take the permission away:
`/lp user <name> permission set hcm.clubhouse.parlor false`; then nothing happens even crouched.) **Back to
0.52.0:** the jar alone (the lever comes back).

**0.52.0: NPC players in the world games.** The owner wanted NPCs not only at the tables but "any of the
multiplayer games like Rings or racing parkour". Now, when you've waited alone a while (everyone in the game with NPCs
on), NPCs join: **racing with friends** (parkour, elytra rings, boat), **Race Night** (filling a race up to 4),
**Falling Floors**, **The Floor Is Lava** (Group and Challenge; in Little, at most one friendly easy NPC, and only
when NPCs are set to easy) and **golf together**. They race, hop and putt at their own level (easy when anyone in the
game wants easy), show up in that game's own results with the gear, and never touch a board, reward, standing or
place that pays. See [NPCs in the world games](#npcs-in-the-world-games-0520). No config, schema or revision change.
**Back to 0.51.1:** the jar alone.

**0.51.1: fixes from playing every game on a live test server.** Two bot play-testers played every arcade and casino
game on a real server: every payout was right, nothing leaked, no error. They did find these, all fixed:
**Take a break's pause did nothing when picked inside the Clubhouse** (its confirm screen was refused there, like the
Scratch Ticket's); **tapping a bar bottle or the jukebox also used the Clubhouse item in your hand** (holding Leave,
two taps sent you home); **a money screen could spin tokens** if money play was switched off while it was open (now
refused, nothing taken); and smaller ones: the Wheel's glow showing an old prize, the Twenty-One table's "Their move"
on your own turn and "5 back" on a push (now "your 5 back"), a player hurried while away now told how their hand came
out, slots and Mob Races greying Spin/Enter at the day's limit, Coin Flip's stale "Waiting for", the Luck tab's dead
Scratch Ticket/crate links in the Clubhouse, pot odds on the pot machines' tiles, the Arcade's Courses and Mini golf
doors lit with nothing to play, an empty prize on the Arcade Crate, "pays a token" for 5 tokens, Race Night's "Three
short races" whatever the count, and wording on money screens. **Back to 0.51.0:** the jar alone.

**0.51.0: NPC players.** The owner: "I am on the server all the time and its kind of lonely ... CPU players in the
games it would make it a bit more fun for me". Six NPC players, each with a name, a skin and a level, always marked
with a gear (**Pip ⚙ ★**), so nobody mistakes one for a real person. They hang out in the Clubhouse as regulars, sit
at the Twenty-One table (on their own, or with you when you've sat alone a while), enter Mob Races, and play Connect
Four and Tic-Tac-Toe ("Play an NPC") and a pretend Coin Flip. They never win or spend anything real and never appear
on a board or trophy. See [NPC players](#npc-players-0510). A new `games.cpu` section is added to config.yml at the
first start (no config revision); no schema change. **Back to 0.50.1:** the jar alone; the NPC settings players saved
are ignored, and the owner's NPC names and skins stay stored for next time.

**0.50.1: the Scratch Ticket's screen opens in the Parlor.** Found by the new live play-test (a real server with
bot players): at the Parlor's booth, Buy paid and settled the ticket but its scratch screen never opened, because a
Clubhouse visit only opens games screens and the ticket's wasn't marked as one; the player's screen kept showing the
booth with the Buy tile "in hand", which could be dropped into the inventory until the next resync (never a real
item). The ticket's screen is a games screen now, and any screen a visit refuses reopens the one the player was on,
so the client and the server always agree. Verified live: 30 checks, no ghost in any click mode. **Back to 0.50.0:**
the jar alone.

**0.50.0, also: The Floor Is Lava** (`floor_is_lava`), Lilah's game. A giant playroom where you are toy-sized; a
rumble and a glow warn that the lava is coming, the floor fills with real (harmless) lava, you hop onto the
furniture, then it drains and you collect stars. Three modes: **Little** (nobody can lose: touch the lava and you
are put back on a dry spot with a sizzle; every star collected ends in fireworks and a new trophy in the secret
room), **Group** (everyone shares one star count, the lava comes higher each round) and **Challenge** (the lava keeps
rising, last one standing wins). One tap on its cabinet in the Clubhouse's Arcade Room starts Little and brings
you back to the Arcade Room after; the Games screen and `/hcm play floor_is_lava` offer all three. The playroom
builds itself in the Games world the first time (a new claim, 32 x 16 x 32 at `games.floor_is_lava.origin`). See
[The Floor Is Lava](#the-floor-is-lava-0500). A new `games.floor_is_lava` section is added to config.yml at the first
start (no config revision); no schema change; no tokens are paid. **Back to 0.49.0:** the jar alone; the playroom
stays built and unused (`/hcm games lava` is gone with it).

**0.50.0, also in the Clubhouse** (the owner's list from playing): **the Parlor's way in is a lever** tucked
low beside the 19th Hole's bookshelves instead of the glowing star; **the bar's bottles can be drunk**: tap one on
the back bar for three gulps and a random silly thing for 20 seconds (tiny you, super bouncy, floaty, zoomy,
glowing, burps and hiccups, hearts, a rainbow trail, a music cloud; nothing hurts, and it all ends when you leave);
**the Parlor has a red carpet** so the green tables stand out, and **its two card tables are bigger** (2 x 3, four
chairs each, with cushions on 26.3); **Mob Slots has a real machine** (a Creeper face; 0.49.0's model named a
texture that showed as the missing-model square); **the Wheel answers a tap**: the chosen amount is a gold block,
and tapping a colour makes every space of that colour glow and says what it pays (where it stops still decides
everything; there is no colour to pick); and **no menu item can be "taken" any more**: a click that opened another
screen could leave a ghost of the clicked item on your cursor (never really yours; it vanished on the next sync),
and every HCM screen now sends your inventory again a tick after each click. **The Trophy Room's heads look into
the room and keep still** (0.44.2's turned with your camera, so they seemed to copy you), and **the secret room's
middle pedestal holds a big gold cup** in place of your own head (the owner's idea).

**0.50.0: Mob Races, a model racetrack in the Game Parlor.** Six tiny mobs (a chicken, a pig, a rabbit, a cow, a
fox and a sheep, each a quarter to a third of their size, each with a coloured number flag) really run round a
little track on a table in the middle of the Parlor, and you can walk all the way round it. Tap the table, pick a
racer and what to put in; everyone in the room is in the same race. See [Mob Races](#mob-races-0500). The
Clubhouse's plan changes (**plan 10**): the first start rebuilds the Clubhouse once, to add the table. A saved or
edited Parlor keeps its own blocks and gets no table: build one and place the track with
`/hcm games clubhouse parlor mob_races` (the status line says what's missing). Also: Deep Mine's tile is now its
machine's picture (a deepslate diamond ore). No schema change; a new `games.mob_races` section is added to
config.yml at the first start (no config revision). **Back to 0.49.0 from 0.50.0:** the jar alone; 0.49.0 rebuilds
the Clubhouse once more (plan 9, no table). Let a running race finish before you swap jars: 0.49.0 doesn't know
Mob Races, so an entry still open then is only settled (by its own data) once 0.50.0 is back.

**0.49.0: Deep Mine and Mob Slots, the last two slot machines.** The owner, of the six machine types: "I want them
all :)". **Deep Mine** shows a 3 x 3 grid and all three rows count, so one spin can win more than once. **Mob Slots**
has a bonus: three Creepers on the line give five free spins. See
[The slot machines](#the-slot-machines-0480). Each is its own game with its own section in config.yml (added to
yours at the first start, no config revision) and its own machine at the end of the Parlor's back wall (displays:
nothing is rebuilt). No schema change. **Back to 0.48.1 from 0.49.0:** the jar alone; the two machines and their
config sections are ignored.

**0.48.1: the Harvest showers come at random times.** The owner: "Cut the Harvest showers to only happen simply
randomly from here on out" (they came once an hour, on the clock, and the food piled up). Now **three showers a
day at random times**, new times every day, never from 2 to 8 in the morning, the last day too. The welcome shower
30 seconds after your first join of a day is unchanged, so a player who is on for an hour a day still gets three
treats a day toward the Pilgrim Hat. The new key `arcade.events.harvest.random_a_day` (shipped `3`; `0` puts the
showers back on the clock; up to 24) is added to your config.yml at the first start: no config revision, no schema
change. The Candy Apple shower is as it was. **Back to 0.48.0:** the jar alone; the showers are hourly again.

**0.48.0: three more slot machines, two with a building pot.** The owner: "it would be fun to have several
different 'Types' of slot machine", "a slot machine ... where you can have a building pot", and of Farm Slots "Lets
make it the small-pot machine". See [The slot machines](#the-slot-machines-0480). **Nether Slots** pays rarely and
big; **The Motherlode** is $5 a spin with a big pot that three Wilds takes; **Farm Slots** is $1 a spin with a small
pot that is taken often. Ore Slots is unchanged. Each is its own game with its own machine on the Parlor's back
wall (displays: nothing is rebuilt), its own section in config.yml (added to yours at the first start, no config
revision) and its own model name. No schema change.

**Back to 0.47.0 from 0.48.0:** the jar alone. The three machines and their config sections are ignored; a pot's
added money stays in the database for the upgrade, and `/hcm games parlor pot` is gone.

**0.47.0: Twenty-One at a table of up to four.** The owner: "It would be pretty great if we could play as a group
around the table!! ... its much more a social event", and of the pace "the player has unlimited time unless the
other players at the table hit a 'Hurry Up' Button ... Then they have like 30 seconds." In the Game Parlor, the
Twenty-One table is now one table everyone there shares: see
[The Twenty-One table](#the-twenty-one-table-0470). A hand alone (anywhere a server plays Twenty-One outside a
Parlor) is unchanged. No schema change, no config revision, nothing rebuilt.

**Back to 0.46.1 from 0.47.0:** the jar alone. A table hand still open at the swap can't be read by 0.46.1, which
gives its stake back (tokens or dollars) and says so once in the console.

**0.46.1: the Scratch Ticket moves to the Game Parlor.** The owner: "Scratch ticket is lottery... I would put that
in the parlor as well." While the games of chance are kept to the Parlor (`/hcm games parlor only on`, shipped, and
a Parlor in the Clubhouse), the Scratch Ticket is too: its tile is gone from the Arcade's Luck row and from the
Games screen's Luck tab, and buying one anywhere else answers "The Scratch Ticket is in the Clubhouse's Game
Parlor." In the Parlor a **ticket booth** stands against the back wall: tap it for a screen that says what a ticket
costs, the top prize right now and what it gives back, with one **Buy one** button.

**At the booth the ticket costs $5 and pays in dollars** (the owner: "switch the Scratch Ticket over to $ instead of
tokens ... $5 entry"). It is the same ticket with the same chances: each prize is the same share of the price as on
the token ticket, so with the shipped table (10 tokens: 3, 10, 25, 60, and a pot from 50) a $5 ticket gives $1.50,
$5, $12.50 or $30, and the pot starts at $25 (it is one pot, grown by every ticket). It gives back exactly what the
token ticket does. Like all money play it needs `hcm.games.money` and the Parlor, it counts against the day's money
limit ($250), and Take a break's pause stops it. A prize the economy won't take is kept for the player and paid
within a minute of it working again. `/hcm games parlor ticket <dollars|tokens>` changes the price or puts the
booth back on tokens; with money play off, or no economy, the booth sells the token ticket.

Crates and Card Packs stay in the Arcade. With no Parlor, or with `only off`, the ticket is in the Arcade as before,
for tokens (money stays in the Parlor). The booth
is a display, not a block: nothing is rebuilt, and a saved room gets it too. Its model is `machine_ticket`; in an
owner-built room, stand where it goes and type `/hcm games clubhouse parlor ticket`. No schema change, no config
revision. **Back to 0.46.0 from 0.46.1:** the jar alone; the ticket is in the Arcade again and the booth is gone.

**0.46.0: money in the Game Parlor, and the games of chance kept to it.** The owner: "For the Casino I think we
should be able to play with our money instead of tokens ... Being able to choose between if you want to play for
tokens or money would be ideal", "Only in the parlor - Not in the arcade. In fact the games can then come off the
arcade so kiddos dont even see them". See [Money in the Game Parlor](#money-in-the-game-parlor-0460). In short:
Ore Slots, the Wheel, Twenty-One and Higher or Lower can be played for dollars in the Parlor by players with
`hcm.games.money` (nobody has it until you give it); the stake is built from chips ($5, $10, $25); a player may put
in $250 a day; all of it is set with `/hcm games parlor`, never in config.yml. While the Clubhouse has its Parlor,
the games of chance are played only there: the Games screen, the Arcade's "Games of luck" and `/hcm play` no longer
offer them (crates, the Scratch Ticket and Card Packs are where they were). Database schema 41 (two columns on
`game_rounds`); no config revision.

**Back to 0.45.0 from 0.46.0:** first `/hcm games parlor money off`, then wait until `/hcm games status` shows no
open rounds (ten minutes at most), then swap the jar. 0.45.0 reads the database as it is (it says once that a newer
HomeCraft wrote it, and ignores the two new columns), but it doesn't know a round can be for dollars: **a money
hand still open at the swap would be finished as a token hand**, and a payout the bank had refused stays owed until
0.46.0 is back. The games of chance return to the Arcade, `/hcm games parlor` is gone and `hcm.games.money` does
nothing. The rules you set stay in the database for the upgrade.

**0.45.0** carries 0.44.2 (which was never released on its own): the holders' heads on the Trophy Room's
pedestals and the secret room's middle pedestal face you; the secret room's trophy labels are plaques on the
front of each ledge; the Game Parlor's card tables are one block high (no jumping); the bar's bottles stand on
its shelves; the secret room is everyone's. And:

- **Twenty-One deals from a 4-deck shoe** (the owner: "4 Deck Shoe - But reshuffle for a new session"): each
  player's own 208 cards, shuffled once and dealt straight through, hand after hand. A fresh shoe at the first
  hand of a session (30 minutes away, or a restart), at the cut card three quarters in, and whenever a hand
  ended anywhere but on its own screen (so nobody is ever dealt cards they have already seen). A hand still
  replays exactly from its saved data; hands saved before the update finish as they would have. The shown
  "gives back about N of 100" is the exact value for the old endless deck; a shoe moves it by about a tenth
  of a token, and a player who counts cards can do a little better than it.
- **The door and the star swapped**, and the Game Parlor has its own permission (see
  [Upstairs](#upstairs-the-secret-trophy-room-and-the-game-parlor-0430)).
- **The secret room shows real bests only.** The Clubhouse's own points tallies (family week, daily points)
  sit in the same table and each became a silver cup with a cake on it, a new one every day, until they
  filled the ledges. They are left out now, and no longer count as games played. Each game's icon stands
  beside its trophy (over it, it was inside the ledge above), a grand cup fits under the roof, a trophy with
  no place yet keeps its burst, and an owner-built room's labels sit over the trophies.
- **The Hub:** falling out of the world puts a visitor back at the arrival spot once (it froze them there);
  the Turkey Stampede's turkeys are let loose while someone is in the Hub, 20 a second, on floors at about
  the arrival spot's height (a stampede that started with the Hub empty let none loose, and under a roof
  they stood on it); `/hcm turkey clear` clears the stampede too; the shout doesn't go to players already in
  the Hub's world.
- **The catch-up turkey** is owed to everyone online on a catch-up day (not only whoever joined that day, and
  a `/hcm reload` no longer forgets it), and it follows its owner to the Hub or home like a run's turkey.
- **Edit mode and saves:** a save of the main room alone still fits the room with its side rooms, and the
  other way round (it was refused, and HCM's room built over yours); a save this server can't build closes
  the room with the reason and leaves the save commands working (it switched the Clubhouse off for good);
  spots left from an earlier owner-built room somewhere else no longer take over when edit mode goes on;
  moving one cabinet or machine keeps the others; `restore` asks you to save or discard first in edit mode; a
  jukebox mid-song is saved empty; the shelves are stocked only where empty, never in edit mode, and only
  HCM's own room's shelves are locked.
- **Kid cabinet screens** keep a door out ("All done") under the big Play again, and pause for a moment when
  a round ends so a tap meant for a zombie doesn't start the next round. A Clubhouse visitor mid-hand in the
  Parlor is no longer sent home by the idle clock.
- The pack's model check reads a drop-in only when it changed.

The room is rebuilt once (ALGO 8 -> 9). **Back to 0.44.1 from 0.45.0:** the jar alone; a Twenty-One hand left
open from the shoe is given its tokens back by 0.44.1 (it can't read the new hand), and
`hcm.clubhouse.parlor` does nothing.

**0.44.1 fixes** `/hcm games hub here`: 0.44.0 kept the spot under a name the settings store refuses, so the
command switched the Hub off ("That game is taking a break") and saved nothing. Set the spot again after
updating. **Back to 0.44.0 from 0.44.1:** the jar alone; the saved spot is ignored again.

**Back to 0.43.0 from 0.44.0:** the jar alone (no schema; `games.hub` and the turkey's new keys are left
in config.yml, unread; config revision 29 stays, and 0.43.0 says once that a newer HomeCraft wrote it). The
turkey runs go back to fixed times, and the Feast gives the Turkey Mini again (the Cooked Turkey row stays,
earned by nothing). Nobody can visit the Hub (anyone in it at the swap goes home with their things and
their Bag, as at any restart). The Clubhouse's Feast Pot goes back to 0.42.0's menu, which can't see food on
a server whose Games world has its own inventory. Nothing is lost.

**Back to 0.42.0 from 0.43.0:** the jar alone (no schema, no config revision; the two new
`games.clubhouse` keys are left in config.yml, unread). The generated room converges back to 0.42.0's
(ALGO 8 -> 7): the two rooms upstairs are cleared. A room you saved with 0.43.0 keeps its upstairs blocks
(they are in the save) but has no star, doors, machines or trophies. `hcm.clubhouse.secretroom` does
nothing. Nothing is lost.

**Back to 0.41.1 from 0.42.0:** the jar alone (no schema, no config revision). **Before rolling back, save
nothing you need only in edit mode**: 0.41.1 doesn't know saves or edit mode, so the room converges back to
HCM's 0.41.1 room at the next start (ALGO 7 -> 6) and your saves stay in `clubhouse-saves/`, unread, for the
upgrade. The podium comes back to the Great Hall. Nothing is lost.

**Back to 0.41.0 from 0.41.1:** the jar alone (no schema, no config revision). The room converges back to
0.41.0's (ALGO 6 -> 5: the stripes and magenta mats come back, the runners go) and the side rooms' models
flash again. Nothing is lost.

**Back to 0.40.0 from 0.41.0:** the jar alone (0.41.0 changes no schema; 0.40.0 reads config revision 28 with
one WARN and runs nothing, and ignores `arcade_room` and `trophy_room`). The generated Clubhouse is converged
back to the golf club at the next start (ALGO 5 -> 4): its box is 32 deep again, so the side rooms' blocks
are left standing south of it, unguarded and out of reach (their archways become wall); clear them by hand
if you like, or leave them for the upgrade (their claim stays in `gen.clubhouse.annex.claim`, and the
upgrade builds over them). The cabinets, cups and signs are never saved, so they simply aren't there. An
owner-built room's cabinet, shelf and door spots stay in the database, unread. Nothing is lost.

**Back to 0.39.1 from 0.40.0:** the jar alone (0.40.0 changes no schema and no config revision). The
generated Clubhouse is converged back to the glass room at the next start (the plan's ALGO goes 4 -> 3:
the room stays closed while it builds and verifies, as on the way up). The cushions go with 0.40.0: they
are never saved, and 0.39.1 doesn't know them. The trophy case moves back to the west wall. An
owner-built room is not touched either way. Nothing is lost.

**Back to 0.39.0 from 0.39.1:** the jar alone (0.39.1 changes no schema and no config revision). The
Clubhouse jukebox goes back to stopping after about 2 seconds with "There's no jukebox in the room now",
and the trophy labels stand a block out from the wall again. Nothing is lost.

**Back to 0.38.8 from 0.39.0:** **first have every open grave emptied** (`/hcm graves list`; each
owner right-clicks theirs, or `/hcm graves restore <id>`): 0.38.8 doesn't know graves, so a grave left
open is a plain player head in the world and its things stay in the database where 0.38.8 can't reach
them (they come back with the upgrade). Then the jar alone: 0.38.8 reads schema v40 and config revision
27 with one WARN each and runs nothing; the `graves:` section is ignored. Put GravesX back if deaths
should keep making graves while rolled back.

**Back to 0.38.7 from 0.38.8:** the jar alone (0.38.8 changes no schema and no config revision; it only
adds keys to the website feeds). `/api/market` loses `department` and `departments`, `/api/minis` loses
`eventOnly`, `earnFrom` and `earnTo`, and `/api/arcade` loses `rules`, `clubhouse`, `holidays` and the Ice
Boat's `fresh.track`; the website goes back to its own built-in table and defaults for each. Nothing in
game changes, and nothing is lost.

**Back to 0.38.6 from 0.38.7:** the jar alone (0.38.7 changes no schema and no config revision). Trophy
labels are redrawn at the next start as one line again, and an owner-built trophy row goes back to frames
side by side (the spot you set is kept and used as before). Floodgate goes back to being asked once: if it
isn't ready at that moment, every player counts as Java until the next restart, and a Bedrock player's
golf ball can again go missing for a round. Hole 1 from the Clubhouse no longer waits for the player to
arrive. Nothing is lost.

**Back to 0.38.5 from 0.38.6:** the jar alone (0.38.5 reads revision 26 and runs nothing, with one WARN;
0.38.6 changes no schema). The Harvest Basket, the turkey and the Feast stop, and the Thanksgiving
rows in the lists keep working. **The Turkey Mini 2026 is an ordinary EPIC Mini in 0.38.5** (in Card
Packs, the crate's card reward and the Rare Card), so keep a rollback short. See
[If you roll back to 0.38.5](#if-you-roll-back-to-0385). Nothing is lost.

**Back to 0.38.4 from 0.38.5:** **first set `games.fresh.slots.fresh_dropper.mix` back to `EEMMH`** in
config.yml: 0.38.4 refuses a mix with an X ("a dropper mix is 1-5 of E, M and H") and would switch the
Dropper off with a WARN until the file is fixed by hand (the Easy Dropper is not affected; a mix set with
`/hcm games gen mix` that holds an X is simply not used there, and the file's mix is). Then the jar
alone (0.38.4 reads revision 25 and runs nothing, with one WARN; 0.38.5 changes no schema), with one
more WARN that `stars.rings` is not a games setting, which it ignores. 0.38.4 sees the 512 x 176 x 512
Sky Rings halves and the 144-tall halves of the Dropper and Classic Dropper as areas whose size changed:
it empties them by itself (pools drained first, only the plugin's own blocks) and builds each again at
its old size. Classic Sky Rings stays at `[1760, 128, 3328]`, read as a spot you set yourself, at the
old 128 x 176 x 320 size: leave it there, because that is where 0.38.5 wants it again (moved back to
`[6080, 128, 4992]` it would be too close to the big Sky Rings after the upgrade, and switched off).
Sky Rings courses archived by 0.38.5 can't be recalled there (0.38.4 can't read how they are stored)
and Long Drop Droppers don't fit its Classic Dropper: both are refused and stay in the archive. **When
you upgrade again, set the mix back to `EEMHX`** (in the file before the start, or `/hcm games gen mix
fresh_dropper EEMHX` and a reroll after it): revision 25 has already run on this file and doesn't run
twice, so otherwise the Dropper stays EEMMH, with no Long Drop and no WARN. The big areas come back by
themselves. Each way, the rebuilt Sky Rings and Dropper are new courses with fresh boards; nothing is
deleted. The `arcade.radar` section 0.38.5 adds is not read by 0.38.4, which goes back to its
two-second radar with a Burning! band; leave the section in the file for the way up again.

**Back to 0.38.3 from 0.38.4:** the jar alone. 0.38.3 reads revision 24 (0.38.4 keeps it; 0.38.3 has no
unknown-section check at the top level, so the new `golem` section is simply ignored there, without
a WARN) and WARNS once that the database was
written by a newer HomeCraft (schema v39), ignoring `game_splits`; nothing else from 0.38.4 is
stored in a new place. A Copper Golem Brush becomes a glinting, gold-named brush that does nothing
special (it still never breaks: that is on the item), and every golem keeps its chests in its own
data, unread, and uses any chest as before; the upgrade reads them again. The CraftBridge marks on
linked chests stay (they are CraftBridge's, not HomeCraft's). The Clubhouse's jukebox corner is
converged away at the next start (0.38.3 plans the room without it: the stage becomes floor glass,
the jukebox and its cap air); the family week's points rows (`club:*`, `clubday:*`, `clubwins:*` on
game `clubhouse`) stay in `game_scores`, unread, and an owner-built room's trophy and jukebox spots
and the week marker stay under `gen.clubhouse.*`, unread, all back after the upgrade. The trophy
frames, the "#N" labels and the music were never saved, so nothing is left in the world. Invites,
challenges and the record title are memory only. Nothing is lost.

**Back to 0.38.2 from 0.38.3:** the jar alone (0.38.2 reads revision 24 and the v38 database;
0.38.3 changes neither). 0.38.2 reports `games.clubhouse.solo_first`, `solo_after`, `first_seconds`
and `boards` as unknown keys (one WARN each) and ignores them: courses and golf start and end at home
as before, the Clubhouse has no Games or My stats item, the results board turns to face the viewer
again, and This week's best, Now playing and My stats are gone. They were never saved, so nothing is
left in the room: 0.38.2's start sweeps any board as before. Nothing is saved for a trip or a solo
result either, so nothing is left behind. An owner-built room's wall-board spots
(`gen.clubhouse.hand.board.fame`, `.playing`, `.stats`) stay in the database, unread, and come back
after the upgrade. The Arcade goes back to its 0.38.2 rows and the Prize Counter to its packed
shelves with the "Cosmetics" label; nothing about the Arcade is stored. Nothing is lost.

**Back to 0.38.1 from 0.38.2:** the jar alone (0.38.1 reads revision 24 and runs nothing, with one
WARN; 0.38.2 changes no schema). While rolled back, 0.38.1 reads the Super, Ultra and Ultimate rows'
`launchers` (4, 5 and 10) as 3, with one WARN each, so they sell as Mega shows from the 3 nearest
launchers at 100, 125 and 200 tokens: for more than an evening, set `enabled: false` on
`firework_super`, `firework_ultra` and `firework_ultimate`. The `firework_remote` row has a type 0.38.1
doesn't know, so it is skipped with one WARN; a Remote in a bag does nothing until the upgrade (it
stays a kept prize that can't be sold). Show Maps show terrain only, `per_player: 15` is read as 10
(one WARN: nobody loses a launcher, but one with 10 or more placed can't place more, and their tap
line reads e.g. "12 of 10 set up"), and the holiday colours are off. Linked sets stay in the
database and are back after the upgrade. See
[If you roll back to 0.38.1](#if-you-roll-back-to-0381).

**A jar older than its files says so (from 0.37.3).** If the config.yml or the database was written
by a newer HomeCraft (you rolled the jar back), the start logs one WARN for each, for example "This
config was written by a newer HomeCraft (revision 22); rows this version doesn't know are skipped."
Nothing runs and nothing is changed: the file keeps its revision and the database its version.

Check which you have before trusting a downloaded jar:

```bash
unzip -p HomeCraftManagement-<version>.jar plugin.yml | grep '^version'
```

> **Releases before `v0.28.0` may have the wrong jar attached.** Until the
> release workflow was fixed, every push to `main` re-uploaded its build over
> whichever release `project.version` still named — so a *feature* merge
> replaced the **previous** release's jar with newer code, while the tag,
> target and notes stayed correct. `v0.26.2` and `v0.27.0` have since been
> rebuilt from their tags and are correct. For anything older, **the source at
> each tag is right and only the attached binary may be wrong** — build from
> the tag rather than trusting the download:
>
> ```bash
> git checkout v0.24.0-wild-spawns && ./gradlew build
> ```

---

## Testing in-game

1. **Get the items** (admin): `/hcm give pc`, `/hcm give printer`, or just craft
   them — every block's recipe is in the vanilla recipe book from the moment you join.
2. **Place the PC**, right-click it → the **Crate** store opens.
3. Break the block → it drops the correct custom item (skin, tags and — for a
   Mailbox — its colour intact) and its record is removed. Restart the server →
   placements persist (SQLite).

### Economy safety (0.21)

- **World sandbox.** The economy runs only in `worlds.economy_enabled` (your main
  world is written there on first start). Elsewhere nothing moves money or
  tokens and HomeCraft blocks can't be placed; refusals are logged. **Pair it
  with Multiverse-Inventories:** put the creative world in its own inventory
  group (e.g. `plugins/Multiverse-Inventories/groups.yml` → a `creative` group
  containing only that world, with `share: [all]`) so no item, Card or Mini can
  ride an inventory from creative into the survival world. The sandbox stops
  money moving in creative; the inventory group stops free items reaching the
  world where money moves.
- **Backups.** A copy of `homecraft.db` lands in `backups/` before any schema
  migration; a daily online backup runs on its own (`backups.interval_hours`,
  `backups.keep`); `/hcm backup now` writes one at will. Restore = stop the
  server, copy a backup over `plugins/HomeCraftManagement/homecraft.db`, start.
- **Two-currency rule.** Tokens never become money: crates pay Cards, packs,
  filament or tokens only (a `money`/`item` reward is rejected with a warning),
  pity costs 25 tokens, and the starter/premium packs, per-item daily caps and
  $5k/day limits are the new defaults (applied to an existing config once).
- **Printers.** A public printer charges `printer.public_fee` ($150) and the
  house covers filament, no Shiny; your own printer consumes your filament
  (`printer.fee`, default $0) and unlocks Shiny. Filament crafts from
  string + a dye + a slime ball (3 per craft, one recipe per colour).
- **JEI.** Recipes carry the `homecraft` group and load before JEIServerProxy
  so its join-time sync sees them. If a recipe still doesn't show in JEI, the
  result item's custom head/PDC is the likely reason on the proxy side.

### Shop blocks and the Mailbox (0.37.3)

- **Who can break one.** A Vending Machine, a Display Case or a Pallet can be broken only by the
  player who placed it, or an admin (`hcm.admin`), empty or not. Anyone else is told
  "This is <name>'s Vending Machine. Only they can take it down." The town check is as before.
- **Where its things go.** Every Mini in a Vending Machine or Display Case goes back to whoever
  stocked it, and a Pallet's stock to its owner (one Mailbox row per full stack): always into their
  **Mailbox** (collect at a Mailbox block or the PC), even when the owner breaks their own. Never
  to whoever broke it, never on the ground. An owner who is online is told ("Your 2 Minis from
  your Vending Machine are in your Mailbox"); an admin who breaks someone else's is told where it
  went. The Mailbox keeps things until they are collected and survives a crash.
- **Nothing happens until the break is final.** The break is decided first and done last, so if a
  protection plugin says no, the block, its record and its stock stay exactly as they were. If the
  database can't save, the block stays standing ("Could not save - try again."). A Mini head placed
  as a block works the same way: its exact copy drops only once the break is final.
- **Pistons, flowing water and lava, explosions and a wither** can't move or break any HomeCraft
  block, a Vending Machine's top, or a placed hat or trophy (nor fire, for a block set to something
  that burns).
- **Taking things back saves first.** "Take it back" on a Display Case, taking a listing out of a
  Vending Machine, "Take it all back" on a Pallet and collecting from the Mailbox write the change
  first and hand over after: a failed save gives nothing, and what doesn't fit your bag goes to (or
  stays in) your Mailbox. Mailbox tiles say where returned things came from ("From your Pallet").
- **Every economy world in one Multiverse-Inventories group.** The Mailbox opens in any economy
  world. If two economy worlds have inventories of their own, it would carry things from one to the
  other, so `/hcm games check` warns: "Economy worlds 'world' and 'hub' are in different
  Multiverse-Inventories groups - the Mailbox would carry things between them". Put them in one
  group in `plugins/Multiverse-Inventories/groups.yml`.
- **Rolling back to 0.37.2** is the jar only; the old break comes back and nothing in the database
  needs changing.

### Recipes, skins and block variants (0.19)

- **Recipes** live under `recipes:` in `config.yml` — one SHAPED 3×3 entry per
  craftable block (`pc`, `printer`, `vending`, `pallet`, `arcade`, and
  `mailbox.<variant>` × 8). They register as normal vanilla recipes under the
  plugin's namespace, unlock in every player's recipe book on join (click-to-fill
  works), and re-register live on `/hcm reload`. An ingredient is a Material or a
  `#tag` (`#planks`, `#wooden_slabs`, `#wooden_fences` = any item of that tag).
  Set `shape: []` to disable one. The Mini Workbench is retired and has no recipe.
- **Skins** (`skins:`) are Base64 head values; every block now ships with one.
  Blank = the block keeps its plain base material.
- **Courier crate** — one skin per distance band under
  `skins.courier_package.<local|regional|long_haul>`, so the package reads as the
  size of the trip. A single string in place of the map textures every band.
- **Pallet** — two visual states: `skins.pallet_empty` while nothing is loaded,
  `skins.pallet_used` the moment a listing is stocked (and back when it's cleared).
- **Vending Machine** — **two blocks tall**: the lower head (`skins.vending_lower`)
  is the real block; the upper head (`skins.vending_upper`) is placed automatically
  (the space above must be air or placement is refused). Right-click either half
  to open it; break either half and the whole machine drops as one item (only its
  owner or an admin can break it, 0.37.3). Machines placed before 0.19 get their upper head on the first start (blocked ones are
  logged with coordinates).
- **Mailbox** — eight colour variants (`wood`, `light_blue`, `black`, `white`,
  `purple`, `blue`, `orange`, `yellow`): `/hcm give mailbox [variant] [player]`
  (defaults to wood), one recipe each (the colour's dye; planks for wood), skins
  under `skins.mailbox.<variant>`, named e.g. "Blue Mailbox". Mailboxes placed
  before 0.19 read as wood.
- **Arcade** — hub only. `/hcm give arcade` (or craft it); the Crate Machine,
  Scratch-Ticket Booth, Pity Exchange and Token Counter blocks, and
  `/hcm give auction`, are no longer handed out (already-placed machines open the
  matching Arcade screen; auctions are reached with `/hcm auction`). A tap on the Arcade
  Machine (or an older machine) opens it even when vanilla spawn protection or a protection
  plugin's "use" rule cancelled the tap, as `[Arcade]` join signs do (0.37.1): both spare ops,
  so a player who isn't op used to tap and get nothing. The economy check and, with
  `crafting.respect_town_perms`, the build-rights check still apply; one console line a player
  a day says such a tap opened a screen. A player in a world game is left alone, as before (the
  game's own guard says no to every block). A Bedrock tap with a hat in hand no longer puts the hat
  on when it lands on one of ours: a HomeCraft block, a join sign, or a Mini's head (catching a
  wild Mini, or opening a placed one's card).

---

## Finite-Stock Market (Phase 2.5)

A real commodities exchange with **finite, conserved stock** — not an infinite
vending machine. The market holds a real **stock** count per commodity:

- **Selling adds** to stock; **buying subtracts**. Stock never goes negative.
- **At zero stock an item is OUT OF STOCK** — you can't buy it at all.
- **Price is a function of stock:** empty ⇒ **ceiling** price (and unbuyable);
  full ⇒ **floor** price; `elasticity` shapes the curve, `inertia` glides it.
  This is the *usual* price: the live market adds a small mood on top (see
  [Live market (0.33)](#live-market-033)).
- **Buy/sell spread:** the market sells to you slightly above, and buys from you
  slightly below, the mid price — kills round-trip arbitrage.
- **Per-item starting stock:** staples (cobblestone) seed with generous stock
  (cheap & available); ores (gold, diamond) start at **0** → ceiling price and
  unbuyable until players sell some in.
- **Daily per-player sell limit** (anti-whale): caps money and/or units sold per
  local day (`clock.time_zone`); resets daily; bypass with `hcm.market.limit.bypass` or
  raise per rank. The live market's event limits (0.33) still apply to bypass holders.
- **Daily per-player buy limit** (anti-drain): the sell-side mirror, so no one
  drains a commodity the moment it's stocked. Same shape, same bypass node.
- **Per-item daily caps:** each catalog entry may set `max_daily_sell` /
  `max_daily_buy`, enforced per-player-per-item-per-day **on top of** the global
  caps — the tighter one wins. Rare items stay tight while commons run high volume.
- **Stock never reaches `full_stock`:** that value is the price curve's
  denominator, not a target — the market always keeps room to sell into.
  `initial_stock >= full_stock` is clamped to 85% with a warning.
- **Prices are hard-clamped to `floor`/`ceiling`** everywhere — stored, displayed,
  and quoted. Inertia may smooth price *within* the band, never outside it, and a
  price cached under an older config is snapped back into range on reload.
- **Price history** is snapshotted periodically (for the Phase 5 dashboard). Since 0.33 it
  records the displayed price, mood included; see [Live market (0.33)](#live-market-033).

Amazon side only; QuickShop is untouched. Money flows through **Vault** (cash is
infinite; only item stock runs dry). The store GUI arrives in Phase 3 — for now
these commands drive the engine:

| Command | Does |
|---|---|
| `/hcm market list` | Every commodity with its buy/sell price and stock. |
| `/hcm market price <item>` | Stock (vs full), buy/sell/mid price, floor/ceiling. While the live market runs, also the usual price, the mood and any badge. |
| `/hcm market history <item>` | Recent price/stock snapshots. |
| `/hcm market buy <item> <qty>` | Pay via Vault, receive items, stock −N (price rises). |
| `/hcm market sell <item> <qty>` | Hand over items, paid via Vault, stock +N (price falls). |
| `/hcm market resetstock <item\|all>` | **(admin)** Reseed stock from config's `initial_stock` **and** snap price onto the curve — the intended way to apply a new economy design. `all` asks for confirmation. |
| `/hcm market setstock <item> <amount>` | **(admin)** Set one item's stock (capped below `full_stock`), price recalculated. |
| `/hcm balance` | Your Vault money and Arcade tokens in one place. |

**Requires Vault + an economy plugin** (EssentialsX). Without one, buy/sell are
refused with a clear message (everything else still works).

**Tuning** lives in `config.yml` under `market`: `elasticity`, `inertia`,
`spread`, `default_full_stock`, `sell_limits`, `price_history`, and the `catalog`
(per-item `floor` / `ceiling` / `initial_stock` / `full_stock`). Edit and
`/hcm reload` — existing stock/price is preserved; new items seed fresh.

**Pricing (Phase 2.5.1):** price is a **geometric** curve of stock, so an equal %
stock change moves price a comparable % for any item (cheap staples no longer
whipsaw, dear items no longer sit still). Bulk orders **integrate** price across
the order — a large buy's total is the area under the rising price and the final
displayed price is where the order ended.

**Verify the engine (admin commands):**
1. `/hcm market price diamond` → starts **OUT OF STOCK** at the ceiling; `buy` is refused.
2. `/hcm market sell diamond 64` → market stock becomes **+64** and the price drops.
3. `/hcm market buy diamond 16` → stock falls, price ticks back up; `sell`/`buy` prices differ (spread).
4. `/hcm market buy cobblestone 600` → moves the price only a small %, not floor→near-ceiling.

---

## Store & Market GUIs (Phase 3)

**GUI-first — players never type market commands.** Everything is clickable
inventories; `/hcm …` stays admin/testing only.

- **The PC opens the Amazon Store.** Right-click a placed PC → paginated catalog
  with live buy price + stock. Click an item → pick a quantity → **checkout**:
  choose a shipping tier and pay (item cost + shipping) via Vault.
- **Shipping tiers** (from `config.yml` `shipping`): **3-Day free, 2-Day 10%,
  1-Day 20%** (percentage or flat, plus a Prime-style flat option). The order
  **delivers after the real-time delay** and is **collected at the PC** under
  **My Orders** (in-transit countdown → ready-to-collect). Orders persist and
  deliver on schedule across restarts.
- **Sell to Crate** (a button in the store): click to **sell now** at the live
  price against the same finite stock. Instant because you are the one delivering
  the goods — there is nothing to ship. Every sale **raises Crate's stock**, which
  is what moves the usual price (the live market's mood only adds a little on top).

  It is sell-only on purpose. It used to buy as well, at the live price with no
  shipping and no wait, and nothing would ever have made a player pick a shipping
  tier over that — which left the tiers, the Locker and in-transit orders as
  content that existed and was never used. Buying goes through the store, where
  Express already covers "I want it now" at about five minutes for a fifth more.

**Verify (needs Vault + EssentialsX):**
1. Craft/`/hcm give pc`, place it, right-click → the **Amazon Store** opens.
2. Order cobblestone with **1-Day** vs **3-Day** — see the shipping cost/ETA differ.
3. Set a tier's `real_hours` low (e.g. `0.02`), reload, place an order → it lands
   in **My Orders** as *in transit*, then flips to **ready**; click to collect.
4. Restart mid-transit → the order still delivers on schedule.
5. Open **Sell to Crate** → click an item to sell; stock rises and the price drops.
6. As a non-op, run `/hcm market buy cobblestone 1` → refused, and pointed at the
   store. Selling by command still works.

---

## Minis — Collectibles (Phase 4, core)

Rarity-tiered collectible heads (and, later, posed armor stands), all
**config-driven** under `minis:` in `config.yml`:

- **Assign a rarity; the style follows.** The `rarity_styles` palette maps each
  tier → pane colour, name colour, enchant glint, and default cap/price. Edit it
  once instead of styling every Mini.
- **Catalog** = hand-picked `series` → `entries` (name, `category`/Type,
  optional `texture` Base64 head value, `cap`, `price`, `craftable`). Entries
  inherit their series' rarity and the palette defaults unless overridden.
- **Minting** is the single source of truth: printing a Card, finding one in the wild / a crate / a natural spawn, or an admin
  give, **mints** a uniquely-tagged copy — a per-copy UUID in the item's PDC
  (anti-dupe), the type id, and the **Mint #N**. Caps are enforced; circulation
  is tracked (`minted − destroyed`).
- **Museum GUI (browse-only)** — a button on the PC store (or `/hcm museum [id]`):
  browse every Mini with live **minted/cap**, **circulation** and the
  **Standard→Mint value appraisal**; click one for its detail card (who holds
  live copies, how to get one). Nothing is minted or bought here — Cards → Printer,
  wild drops, natural spawns and Arcade crates are the only mint paths.
- **Grades** are three stars on the name — ☆ Standard, ★★ Graded, ★★★ Mint
  (`minis.grades`) — rolled from the Mini's card odds at the Printer or when found.
  Rarity owns the colour and glint; the grade never competes for colour. Shiny is
  an independent finish. Copies from the old five-grade ladder migrate on sight.
- **Placed Minis glow** (`minis.effects`): a Display Case trophy, armor-stand Mini
  or natural spawn gets per-rarity particles, a name hologram, a hidden light,
  and (Epic+) a slowly rotating display; Legendary is full-bright with a totem
  burst on placement. Everything is cleaned up on break/unload/disable.
- **Wild drops** use **tag pools** (`tags:` on a Mini, `tag:` on a source), roll
  grade + Shiny, and mint the finished Mini straight to the finder with a server
  broadcast (hover the name for its tooltip; click to open it in the Museum).
  **NATURAL_SPAWN** sources place a claimable Mini head 24–48 blocks from a player
  with a "spawned near a player" hint; untouched, it slips away after a timeout.

**Admin/testing:** `/hcm mini list`, `/hcm mini give <id> [player]`,
`/hcm museum`.

**Verify:** `/hcm reload` → `/hcm mini list` shows the example Minis → `/hcm mini
give golden_idol` → check the item's tooltip (Type/Series/Rarity/Grade/Mint #);
load it into a Display Case and watch its effects; a capped Legendary stops at its cap.

*Deferred to follow-ups:* Vending Machine, Auction House, wild-drops, posed
armor-stand spawning, and the checkmark web-import.

---

## The Arcade, tokens & packs (0.31)

Tokens are earned by playing (login streak, playtime, quests, achievements, wild
hunts) and spent in the Arcade; they never become dollars, and nothing bought with
them can be sold for dollars. See DESIGN §3.9 and `docs/how-it-works.md` (the
player-facing guide, also in game with `/hcm guide`).

| Command | Who | What |
|---|---|---|
| `/hcm arcade` | `hcm.arcade.use` | The Arcade hub: Wallet, wild-Mini status, the Play row (games on), Prize Counter, crates, Scratch Ticket, Card Packs, Take a break, Quests, Achievements, My Looks, How It Works |
| `/hcm quests` | `hcm.quests.use` | Your daily and weekly quests |
| `/hcm achievements` | `hcm.achievements.use` | Your achievements, grouped, with progress |
| `/hcm guide [tokens\|minis\|wild\|arcade\|games]` | `hcm.guide.use` | How It Works |
| `/hcm trail` | all | My Looks (0.38; it was a switch). `/hcm trail <name>\|off\|toggle\|next\|hide\|show`: [see 0.38](#commands-038) |
| `/hcm looks` | `hcm.arcade.use` | My Looks: your hats, caps and trails (0.38) |
| `/trade [player]` | `hcm.trade.use` | The trade window (0.38): [see below](#the-trade-window-038) |
| `/hcm packs` | all / admin | The pack shop; admins get the pack editor |
| `/hcm tokens` | all | Your token balance |
| `/hcm arcade odds` | `hcm.arcade.use` | Players: one line per open game of chance (what it gives back). Admins: the per-stake detail, the Scratch Ticket RTP and each crate's value at counter prices |
| `/hcm tokens give\|set\|take <player> <n>` | admin | Adjust tokens (ledger source `ADMIN`) |
| `/hcm tokens audit [days] [player]` | admin | Tokens earned and spent, by source |
| `/hcm tokens history <player> [n]` | admin | A player's last n token changes |
| `/hcm give prize <id> [player]` | admin | Give back a lost prize, free (works out of season) |
| `/hcm candy` | `hcm.arcade.use` | Your candy apples, your Trick-or-Treat Bag and the next shower (0.37.1) |
| `/hcm candy now [player]\|status\|clear\|bag <player>\|add <player> <n>` | admin | Run the Candy Apple shower: a shower now, its status, clear the candy out, give a bag back, add to a count ([below](#the-candy-apple-shower-0372)) |
| `/hcm hunt spawn [rarity] [player]` | admin | A wild Mini now — with no player named it lands like a natural roll (a Mini Lure wins) |
| `/hcm hunt status\|clear` | admin | Live hunts; clear them |
| `/hcm mini repair-escaped [confirm]` | admin | Give back mint numbers old wild escapes burned (dry run first) |
| `/hcm config reset <section> [confirm]` | admin | Put `arcade` (or `arcade.<part>`), `games` (or `games.<part>`), `packs`, `minis.loot.natural`, `minis.effects` or `clock` back to the bundled defaults. Dry run without `confirm`; snapshots config.yml first. It never changes where a Games place stands: every `origin` and `half_gap`, `keep.area`, `keep.plot_gap`, `games.worlds` and `games.fresh.world` are kept as they are (the dry run lists them) |
| `/hcm homes refresh [player]` | admin | Recheck the +1 Home perk (re-reads Essentials' `sethome-multiple`) |

Every daily limit — the Arcade's, the market's and the Courier's — rolls over at local
midnight (`clock.time_zone`).

**+1 Home** (Prize Counter › Perks) adds to the homes a player already has. It needs a tier
per total under `sethome-multiple` in `plugins/Essentials/config.yml` (`hcm_2: 2`, `hcm_3: 3`,
… up to your biggest base + 2); a missing one refuses the purchase and logs the line to add.

---

## The token shop, My Looks and the Keepers (0.38)

0.38.0 rebuilds the Prize Counter around the owner's rule: **anything worn on the player runs out;
everything else is kept.** Hats and caps last 90 days and trails 30 days for 100 tokens, and a look
can be bought again at the same price. Trophies, golf balls, `/hat`, the extra homes, the Collectors
and the Keepers are yours for good. It adds a **Looks** tab and a **Keepers** tab, the trophy ladder,
golf balls, Party Time, Make it Day and Sunny Day, **My Looks**, and a switch that hides other
people's trails and parties. It is config revision 22 and database v38: see
[Upgrading to 0.38](#upgrading-to-038-revision-22) and [If you roll back to 0.37.3](#if-you-roll-back-to-0373).

### The shelf

| Tab | New or changed in 0.38 | Tokens | Lasts |
|---|---|---|---|
| Boosts | **Bouncy Boots** (jump boost) and **Floaty Feather** (slow falling), items like the other boosts | 6 each, 5 a day | 10 minutes when used |
| Boosts | **Make it Day!** | 20, 1 a day | at once, in the world you're in; refused at no charge while it is day ("It's already day!") |
| Boosts | **Sunny Day** | 20, 1 a day | 10 minutes of clear sky in your world; refused at no charge when it isn't raining ("It isn't raining!") |
| Hunt Gear | the Mini Radar and the Mini Lure | 25 / 40 | hidden (and out of crates) while the server has no wild hunt |
| Cosmetics | the **Snow, Star, Clover, Glow** and **Magic** trails, next to the Heart, Music and Sparkle trails | 100 | **30 days** (the old three were 7) |
| Cosmetics | **Party Time!** | 300, 1 a day | 10 seconds of harmless fireworks around everyone playing; one party at a time on the server |
| Cosmetics | the **Grand Firework Show** (0.38.1), next to the Firework Show (15, three seconds as ever) | 40 | 15 seconds of harmless fireworks with a big finale, when used; one at a time |
| Cosmetics | the **Firework Launcher** (0.38.1), a block you place: set up 3 near each other | 5 | for good (15 placed a player at once from 0.38.2; 3 in 0.38.1) |
| Cosmetics | the **Mega Firework Show** (0.38.1), fired from your Firework Launchers | 75 | a whole minute of harmless fireworks from 1-3 launchers, when used; one at a time |
| Cosmetics | the **Super**, **Ultra** and **Ultimate Firework Shows** (0.38.2), from 4, 5 and 10 launchers | 100 / 125 / 200 | a minute (the Ultimate a minute and a half), when used; one at a time |
| Cosmetics | the **Firework Remote** (0.38.2): tap launchers to pick them for your shows | 10 | for good (never used up) |
| Looks (new) | the **Creeper Hat** and the **Dragon Hat** (the game's own heads) | 120 / 150 | 90 days |
| Looks | the **Pink, Purple, Lime** and **Sky Caps** (dyed leather, no armour, never wear out) | 60 | 90 days |
| Looks | the six animal hats (Bunny, Panda, Fox, Penguin, Frog, Cake), moved from Cosmetics | 120 | 90 days; hidden until you paste a texture |
| Looks | ten **golf balls**: Pink, Purple, Lime, Sky, Orange, Red, Yellow and Black (40 each), Gold (250), Diamond (600) | | for good |
| Looks | the Pumpkin Cap 2026 and the Santa Cap 2026 (collectors), moved from Cosmetics | 250 | for good |
| Trophies | the **Arcade Trophy** costs a bit more each time: 750, 1,000, 1,250, then 1,500 | | for good |
| Trophies | the **trophy ladder**: Bronze 300, Silver 1,000, Gold 2,000, Diamond 3,500, Legend 5,000, each needing the one before | one each | for good |
| Trophies | the **Trophy of the Month** ("November 2026 Trophy #4") | 1,000, one a month | for good |
| Keepers (new) | the **Legend Crown** (with its own Royal Trail) 5,000; the **Aurora, Stardust** and **Frost** trails 3,000 each; the **Wizard Hat** and the **Knight's Helm** 2,500 each | one each | for good; never given or traded |

- **On the counter, one kind to a row (0.38.3).** Each tab's tiles stand in rows by kind, on the
  screen only: **Boosts** has the boosts and the Quest Reroll, then **Make it Day!** and **Sunny Day**
  from a new row; **Fireworks & Trails** (the tab that was "Cosmetics") has every firework thing (the
  shows, the Firework Launcher, the Firework Remote and Party Time!), then the trails from a new row
  (a collector trail first: Autumn Leaves 2026 until 30 November, Twinkle 2026 in December); **Looks**
  has the hats and caps, then the golf balls from a new row. Each kind starts its own row while the
  tab fits on one page; a tab that would need more than its four rows that way (say an owner adds a
  dozen hats) packs its tiles and pages as before. A row of a type a tab doesn't expect (a Mini Radar
  moved to Boosts) gets a row after the rest. Every other tab is one kind and looks as before. Nothing
  in `config.yml` moves: rows keep their order, their `tab:` and their prices, and the tab is still
  `COSMETICS` in config and on the website feed (`category: cosmetics`); only its label on the screen
  changed.
- **The Arcade Crate holds no hats any more** (hats are bought, never won): its hat share went to the
  Firework Show (weight 15 to 18), and its 1-day trail never draws a collector or a Keeper.
- **A trophy is named from its row** ("Bronze Trophy #3", "Bought by <name>"). The server hears about
  it ("✦ <name> got the Bronze Trophy #3!") at most once a minute a player. A trophy bought with a
  full bag goes to the Mailbox, never the ground. The ladder trophies wear the Arcade machine's head
  until you paste their pictures (`texture` on their rows).
- **Every limited buy is one transaction:** the charge, the limit and a trophy's number are written
  together, so a double tap on Confirm is charged once, and a failed save charges nothing ("That
  couldn't be saved - nothing charged. Tell an admin.").
- **Make it Day and Sunny Day act on the buyer's world** (`execute as <their uuid> at @s run time set
  day`, `... weather clear 12000`). If the command ran but nothing changed (still night, still raining),
  the tokens go back: "That didn't work - nothing charged. Tell an admin." Day and night are read on the
  world's clock (night is 12523 to 23477, the hours the sky is dark in clear weather), so a
  thunderstorm at noon is still day, and in the Nether or the End Make it Day is refused at no charge
  ("There's no day or night here!").
- **The firework shows (0.38.1).** A firework row's `seconds` (3-30, 3 when it doesn't say) is how
  long its show lasts, read from the row when the item is used, so an owner who changes it changes
  the shows already in bags too. The **Firework Show** is the same three seconds as ever (six bursts
  of two). The **Grand Firework Show** bursts twice a second for 15 seconds, three at a time, a few
  blocks further out and at a mix of heights, and ends a second later in a finale of nine at once,
  higher up. A show goes off around the player who uses it (Party Time is the one for everyone).
  **One long show (6 seconds or more) at a time:** using another while one plays says "Wait for your
  show to finish!" (at most once every 2 seconds, and never for the held tap that started the show)
  and the item stays in the hand. Short shows never wait, however many are stacked. **A long show
  stays out of the games,** as Party Time does: it ends when its player goes into a game or a Games
  world, so the rest of it never bursts on a course, and one used there says "Save your show for
  after the games!" and is kept. **A tap on a HomeCraft block** with a long show in the hand (the
  Arcade Machine, a join sign, a Mini, a placed Arcade Trophy) is that block's, as for a hat, and the
  show stays in the hand: use it on a plain block or the air. The three-second Firework Show plays as
  it always has in both cases. A show stops when its player quits. The Grand one is not in the
  Arcade Crate (the Firework Show still is). The **Mega Firework Show** is a long show too, played
  from Firework Launchers instead of around the player: [below](#firework-launchers-and-the-mega-firework-show-0381).
- **Party Time** sets off two fireworks around each player in an economy world every second, except
  anyone in a game or a Games world and anyone who hides other people's trails and parties (the buyer
  always gets theirs); "✦ <name> started a party!" goes out once. While one runs, another is refused
  at no charge ("A party is on right now - try again in a moment."). A party is on until its own last
  round, so one bought the moment the last ends always gets its full ten seconds.
- **Good to know:** a rented cap is a dyed leather cap and the mob hats are the game's own heads, so
  anyone can craft the look; what the tokens buy is that it can't be lost and comes back free. A
  creeper head also makes creepers notice you later (a game rule). The worn Keepers carry a small
  sparkle of their own (a **mark**) that nobody can craft.

### Firework Launchers and the Mega Firework Show (0.38.1)

The owner's "one more level at like 75 that is even bigger: 3 droppers that I have to set up, a full
blown show with 3 firing locations", then "maybe we do less at a time and spread out the show to like
a minute long; it would be for those special events".

**How to set up your launchers**

1. Buy three **Firework Launchers** on the Prize Counter's Fireworks & Trails tab (5 tokens each, yours for
   good).
2. Place them a few blocks apart, in a row in front of where you'll watch, with open sky above:
   each is a dropper pointing up. A tap on one says whose it is and how many you have set up ("Your
   Firework Launcher (2 of 15 set up). Use a Mega Firework Show near it!").
3. Stand within 32 blocks of them, facing them, and use a **Mega Firework Show** (75 tokens): tap a
   launcher, the ground or the air. "✦ Mega Firework Show! Look at the launchers!", and one line for
   the whole server ("✦ <name> started a Mega Firework Show!", at most once a minute a player).

- **The show** lasts one minute and then it's over: 81 rockets, a little more than one a second and
  never more than three at once until the finale. Single sparks walk from left to right, slow chases
  run across and back, then pairs, a few volleys from all three, a climb whose gaps get shorter, a
  breath, and a triple finale that steps up in height and ends in gold from every launcher. Each
  launcher has its own colours: the left one red, orange and yellow, the middle one lime, aqua and
  teal, the right one pink, purple and blue (left and right as you faced them when it started).
- **One or two launchers** near enough: it fires the same show from those. **None:** "Set up a
  Firework Launcher nearby first!", and the show stays in your hand.
- **Anyone's launchers** work: the nearest ones within range, whoever placed them. If one of those is
  in a show already: "Those launchers are in a show right now. Try again when it ends!", and it is
  kept (it never skips to farther ones). At most four Mega shows play on the server at once ("The sky
  is full of shows! Try again in a minute.").
- **It is your one long show:** while it plays a Grand show waits ("Wait for your show to finish!"),
  and a Mega show waits for a Grand one. It is refused in a game or a Games world ("Save your show for
  after the games!"). Every refusal keeps the item.
- **Walking away doesn't cut it short**, nor does teleporting or dying: it plays at the launchers. It
  ends early only if the launchers' area unloads (nobody near enough to keep it loaded), if you leave
  the server, or if the server stops, and then there is no refund. A launcher picked up during a show
  is skipped from then on.
- **The launcher** never opens, and hoppers, droppers and redstone do nothing to it. Each player may
  have 15 placed at once (0.38.2; 3 in 0.38.1), admins too; a sixteenth is refused and stays in the
  hand ("You already have 15 Firework Launchers set up. Pick one up to move it!"). A held tap, or a
  held place over the limit, says its line once, and again every 2 seconds while it is held. Only
  whoever placed it, or an admin, can pick
  it up ("This is <name>'s Firework Launcher. Only they can take it down."), and it comes back as a
  launcher. It takes a while to break by hand (a pickaxe is quicker), so a stray tap never knocks one
  down. Pistons, water, lava, explosions and withers leave it standing. Economy worlds only, like the
  other HomeCraft blocks. It is a prize: kept when you die, safe on the ground, never sold for money,
  traded only item for item.
- **To see it,** watch from within about 30-40 blocks: rockets much further off may not be drawn at
  all (the server's entity range and view distance). Under a roof a rocket bursts at the ceiling
  (harmlessly): keep the sky above the launchers clear. The rockets are real things in the world, so
  the switch that hides other people's trails and parties doesn't hide a Mega show.
- **A tap on another HomeCraft block** with the Mega show in the hand (the Arcade Machine, a join
  sign, a Mini) is that block's, and the show stays in the hand.
- Neither row is in the Arcade Crate. `/hcm give prize firework_launcher [player]` and
  `/hcm give prize firework_mega [player]` give one (admin).

Owner knobs: `arcade.launcher.material` (`DROPPER`, or `DISPENSER`; anything else is read as
`DROPPER`, with one WARN), `name`, `per_player` (`15`, 1-30; 0.38.1's `3`, 1-10) and `range` (`32`,
8-64 blocks); `skins.firework_launcher` (blank: a texture makes the launcher a head, which Bedrock
shows as a plain head); on the `firework_mega` row, `seconds` (`60`, 45-90) and `launchers` (`3`,
1-10 from 0.38.2). [The table below](#owner-knobs-038) has them all.

### The Firework Remote and the bigger shows (0.38.2)

The owner's "Let's make it so we can chain together up to 5 launchers!", "Or really as many launchers
as you feel like you could do!", and "a launcher tool that we can assign the launchers that we want to
use in the show. That way I can build launchers around the city, leave them there, and when I buy the
5 launcher show or the 4 launcher show or the 3 launcher show I can then simply tag/click on the
launchers I want to use". Then "a way to tag it so I can see what launcher is what on a map or in
real life", and "Is there any way we can see a map that would show them as well?".

**The four Mega shows**

| Row | Show | Launchers | Tokens | Length |
|---|---|---|---|---|
| `firework_mega` | Mega Firework Show (0.38.1) | 3 | 75 | a minute: 81 rockets |
| `firework_super` | Super Firework Show | 4 | 100 | a minute: 108 rockets |
| `firework_ultra` | Ultra Firework Show | 5 | 125 | a minute: 135 rockets |
| `firework_ultimate` | Ultimate Firework Show, for special events | 10 | 200 | a minute and a half: 396 rockets |

Every launcher of a show fires 27 rockets a minute in its own colours (ten colour sets, warm on the
left to cool on the right). The walks and chases sweep across every launcher, the pairs fire the
left, middle and right thirds, the volleys and the finale every launcher at once, ending in gold. The
Ultimate's extra half minute is an encore of waves, mirrored pairs and ripples, so it keeps the
minute's pace (about 4.4 rockets a second). Never more than 10 rockets go up in a tick before the
finale, nor 20 in it. With fewer launchers than the show has, it fires the same show from those. The
Mega show is 0.38.1's to the rocket. 100 tokens or more asks "are you sure?" first.

**Linking launchers with the Firework Remote** (10 tokens, Fireworks & Trails; yours for good, never used up)

1. Hold the Remote and **tap a Firework Launcher**: "✔ Linked as #1! (1 linked)". Tap the next one:
   #2, and so on, up to 10. The order you tap them is the order they fire: #1 is the first lane. The
   Remote works in either hand: in the off hand, keep the main hand free of other prizes (a Show Map
   or a block is fine).
2. **Tap a linked one again** to take it off: "Took #2 off your show. The ones after it moved up."
   An 11th says "Your show has 10 launchers already. Tap one of them to take it off first!". A held
   tap counts once.
3. **Use a show anywhere**: a Mega show fires from #1-#3, a Super from #1-#4, an Ultra from #1-#5 and
   an Ultimate from all 10, in that order, wherever they are.

- **Anyone's launchers** can be linked, as the shows already use anyone's. The Remote never fires
  anything by itself. A launcher that breaks leaves every set at once, and the later ones move up.
- **My Show:** tap the air or a plain block with the Remote (**on Bedrock, tap the ground**: a tap at
  the sky may send nothing). It lists your #1-#10, each as that number's coloured wool with the number
  on the stack, named with everything about it, so Bedrock shows it all without a long press: where it
  is from you, its x/y/z and whose it is ("#3 · north-east, 45 blocks · x 120 y 70 z -340 · yours",
  "#4 · not loaded (300 blocks north) · x .. · <name>'s", "#5 · in world_nether · x .."). "Not loaded"
  means a show can't fire from it right now (nobody is near enough for its area to run, the same test
  the show uses), so a tile that says which way and how far is one a show would fire from. Tapping a
  tile does nothing, so a stray tap never unlinks one.
  It has **Get my Show Map**, **Clear all** (after "are you sure?") and Close. During a holiday window
  it says "Halloween colours tonight!". A tap on a door, a chest or another HomeCraft block is that
  block's, as with any prize.
- **Holograms:** while you hold the Remote (either hand), each linked launcher within about 96 blocks
  that a show could fire from now has its number floating over it ("#3", and the owner's name under it
  if it isn't yours). Only you see yours, and they go when you put the Remote away. On Bedrock they
  show as name tags.
- **The Remote's name and lore** say how many are linked and list each one: "#3 · north-east, 45
  blocks · x 120 y 70 z -340" (or "#4 · in world_nether"), from where you stand when you switch to
  it, pick it up, buy it or change worlds (wherever it is in your bag). Bedrock shows the lore on a
  long press; the name ("Firework Remote (3 linked)") always.
- **A tap on a launcher without the Remote** says its number in your show: "Linked as #2 in your
  show."
- **The Show Map** (My Show, Get my Show Map): a real map, centred on you, 512 blocks across (each
  pixel 4 blocks: a city). It fills in as you walk with it, like any map. Your show's launchers are
  flags in their numbers' colours captioned "#1".."#10" (one off the map sits on its edge, still
  numbered); your other launchers are white X's; nobody else's are drawn, except the ones in your set.
  Only the map's own world is marked. **On Bedrock the captions don't show** (Geyser drops them): the
  flags are small squares in the numbers' colours and the X's black crosses, the same colours as the
  holograms and the My Show tiles. You have one Show Map: getting it again near the same spot gives
  the same map back (a new one is made 128 blocks away or more, or in another world), and it takes
  your other copies away: in your bag, on your cursor, in your ender chest, and the last one you
  dropped. A dropped Show Map is a plain map on the ground: it disappears after 5 minutes like any
  dropped item (get it again from My Show, for free), so it never piles up. One put in a chest or a
  frame stays there, like any map. It is a prize: kept when you die, never sold, and a cartography
  table makes no copies. It redraws whenever your set changes, even while you were away (a launcher
  broken then), and once when you join. (A smaller town reads better at 256 blocks: say if you'd like
  it.)

**How a linked show is used**

- It fires from the first launchers of your set that can fire, as many as the show has. One in
  another world, gone, or not loaded is skipped, and one line says so: "Skipped 2 of your linked
  launchers: 1 gone and 1 not loaded (nobody is near it)." With fewer than the show has, it fires the
  same show from those.
- **None can fire:** "None of your linked launchers can fire right now (3 not loaded (nobody is near
  them)). Go near them, or change them with your Firework Remote!", and the show is kept.
- **Far apart is fine, but loaded and seen are not the same.** There is no range limit for a linked
  set: a launcher fires while its area is loaded, which is within about 160 blocks of some player
  (the server's simulation distance; anyone's, not only yours). But a rocket is only drawn for a
  player within about 30-40 blocks of it. So launchers all over the city fire if people are near
  each, but you see the ones near you: **link the launchers near where you'll watch**, and use the
  Remote to switch sets between spots.
- Everything else is 0.38.1's: one long show at a time, nothing in a game or a Games world, a launcher
  in one show at a time (one of yours busy refuses the whole show, and the item is kept), at most four
  Mega shows on the server, and one server-wide line ("✦ <name> started an Ultimate Firework Show!").
- **No set** (nothing linked, or after Clear all): exactly as 0.38.1, the nearest launchers within 32
  blocks, left to right as you face them.

**Holiday shows** (the owner's "we can make this part of the holiday stuff too so we can make special
holiday firework shows"): during a holiday window, every long show (the Grand, Mega, Super, Ultra and
Ultimate shows; never the three-second Firework Show or Party Time) takes that holiday's colours, mixes
in its shape on about one rocket in four, ends in its colours, and its server-wide line names it
("✦ <name> started a Halloween Mega Firework Show!"). The Prize Counter's tiles say "Halloween colours
tonight!".

| Window (local dates, every year) | Colours | Shape |
|---|---|---|
| Halloween, 24-31 Oct | orange, purple, lime | creeper faces |
| Christmas, 18-26 Dec | red, green, white, gold | stars |
| New Year, 31 Dec - 1 Jan | gold, silver, white, aqua | big balls |
| Valentine's, 10-14 Feb | pink, red, white | balls |
| St Patrick's, 14-17 Mar | greens and gold | stars |
| Independence Day, 1-5 Jul | red, white, blue | bursts |
| Thanksgiving, 22-30 Nov | orange, brown, gold, red | big balls |

A show takes the look of the day it starts (in `clock.time_zone`) and keeps it to its end. They are
`arcade.holiday_shows` in config.yml: change the dates or colours (dye names or `"#RRGGBB"`, in
quotes), add your own, or `enabled: false`. The first window listed wins when two overlap; one that
can't be read is skipped with one WARN. Halloween is on from the first start of 0.38.2.

- `/hcm give prize firework_super|firework_ultra|firework_ultimate|firework_remote [player]` gives one
  (admin). None of the new rows is in the Arcade Crate.

### Kept or rented, at a glance

| Runs out (rented) | Kept for good |
|---|---|
| Hats and caps from the Looks tab: 90 days (Creeper, Dragon, the four caps, and the animal hats once switched on) | Collectors (caps and trails), Keepers (the Crown, the hats, the trails), trophies, golf balls, `/hat`, +1 Home, hats bought before 0.38, Firework Launchers, the Firework Remote |
| Trails from the Fireworks & Trails tab: 30 days; a crate's trail: 1 day | Boosts and firework shows are used up when they're used, not rented |

### Rented looks

- **The right is in the database; the hat is a key.** A rented hat or cap is an item bound to its
  owner (`hcm:bound_to`). It works only on its owner's head and only while the rental runs, so a lost
  one costs nothing: My Looks makes it again for free. A key that isn't its holder's is removed when
  it is seen.
- **It ends at local midnight** (`clock.time_zone`): a 90-day buy on 20 Oct is "yours until 18 Jan" and
  ends at 00:00 on 19 Jan. The date is in the name ("Pink Cap - until 18 Jan"), because Bedrock shows
  lore only on a long press.
- **Buy again** opens 7 days before the end and stays open until 30 days after it, **at the same
  price** (hats 120, the Dragon Hat 150, caps 60, trails 100). Before that a buy is refused at no
  charge ("You have it until 18 Jan. You can buy it again from 12 Jan."). A renewal adds its days to
  the last day. **Nothing renews by itself.**
- **The heads-up:** 7 days before the end, the day before, and at the end, a title (Bedrock reads
  titles: "Your Pink Cap: 7 days left", "Last day for your Pink Cap!", "Your Pink Cap went back to the
  shop") and a chat line. On Java the chat line has a clickable `[Buy again]`, which only opens the look
  screen: nothing is ever bought from chat. A heads-up waits while you're in a game or a Games world,
  and on Bedrock while any chest screen is open (the Arcade's cabinet games too, since the screen
  covers the title): it comes the minute after the screen closes. It comes about five seconds after
  joining; someone who was offline gets only the latest one due. A crate's 1-day trail ends with one
  chat line and no title or price, and so does a trail from before 0.38 (0.37 can't tell a crate's day
  from a bought trail, and ended every trail with one line). Ends that happened before the upgrade
  aren't said again. When several come at once, only those with a title of their own count toward
  "2 looks end soon", so two crate trails ending together bring no title up.
- **When a present is ending,** whoever gave it gets one chat line a week before ("The Lime Cap you
  gave <name> ends on 18 Jan."), with a Java `[Give it again]` that opens Give a present on that look
  and person. It comes with the receiver's own week-before heads-up; if they didn't come by that week,
  it comes with whichever of theirs comes first (the last day's, or the end's: "... ended on 18
  Jan."), so the giver always hears once. A giver who is offline then gets it at their next join, even
  after a restart (it waits in `game_prefs`).
- **At the end** the hat comes off, every key of that look is deleted when it is next seen, and a trail
  switches off. If the trail that ended was the one on, your newest kept trail (a collector or a
  Keeper) comes on instead ("Your Heart Trail ended - your Autumn Leaves 2026 are on now."); if a hat
  came off your head and a collector cap is in your bag, the cap goes on. My Looks keeps an ended look
  for 30 days, with Buy again.
- **A key stays with its owner:** it can't be placed, dropped, put in any container but your own ender
  chest, put on an armor stand, an item frame, a decorated pot, a shelf or an allay, traded or given.
  One that reaches the ground anyway is deleted (Wear it makes it again). An admin's `/invsee` or `/ec`
  of someone's things deletes nothing; a key left in a block's container is deleted when it closes.
  **A bundle or shulker box with a key inside** (only Creative can put one there) is held to the same
  rules: it can't be placed, dropped or put in a chest, and if one reaches a closed chest or the ground
  anyway, the key is taken out and everything else in it stays.
- **Hats bought before 0.38** (only possible where an owner pasted textures) stay exactly as they were:
  kept for good, placeable and tradeable. The first start of 0.38 logs one line: `Hats bought before
  0.38: none`, or who has which.
- Rented hats can't be placed as blocks. Trophies still can.

### My Looks

Open it from the Wallet (its slot 16, "My Looks"), with `/hcm looks` or `/hcm trail`, or from the
Keepers tab.

- **The top row:** what's on your head (tap to take it off; it stays in My Looks) and your trail (tap to
  switch it off, and tap again to switch the last one back on). A collector cap or any other helmet on
  your head is named there too ("On your head: Pumpkin Cap 2026 (yours for good)"), with no tap.
- **Hats & caps** and **Trails**, 16 of each a page, every tile named with its state: "✔ on your head",
  "until 18 Jan", "6 days left" (and the stack shows the days left, so a child who can't read still sees
  a small number), "ended", or "yours for good". Collector caps are listed too, with where each one is:
  "on your head", "in your bag", "in your ender chest" or "not with you".
- **One tap acts:** a hat tile wears it (made again if it was lost), a trail tile switches it on, and a
  collector cap in your bag or off-hand goes on your head. The
  worn hat, the trail that's on and an ended look open the look screen: Wear it or Take it off, Turn it
  on or off, and **Buy again** while its window is open.
- **Slot 46, "Other people's trails and parties: Shown - tap to hide"** (an ender eye; an ender pearl
  while hidden), just for you: it hides other players' trails, the Keepers' marks and the Party Time
  fireworks around you. Your own trail always shows to you. `/hcm trail hide` and `/hcm trail show` do
  the same.
- "Get more looks" and "Get more trails" go to the Prize Counter.

### The Keepers

The adults' long goals. They are built into the plugin, like the Collectors, so no config edit can
change or remove one. One each, kept for good, bound to their owner, never a present, never traded.

| Keeper | Tokens | What it is |
|---|---|---|
| **Legend Crown** | 5,000 | a gold crown with a trim and a glint, numbered "No. 1", "No. 2"...; it comes with its own **Royal Trail**, totem sparkles just over the crown |
| **Aurora Trail** | 3,000 | green and purple lights floating up around you |
| **Stardust Trail** | 3,000 | golden sparkles drifting down behind you |
| **Frost Trail** | 3,000 | icy sparkles and snow at your feet |
| **Wizard Hat** | 2,500 | a midnight-blue hat with golden swirls; its mark is a little magic |
| **Knight's Helm** | 2,500 | a shining knight's helmet with a gold trim, no armour; its mark is a tiny flame |

- **The Keepers tab** is a shelf: the Crown on top, the three trails, the two hats, and My Looks
  below. A Keeper you don't own reads "<name> - 5000 tokens"; one you own, "Yours! Tap to wear it",
  or "✔ Wearing it" for the trail that's on and the hat on your head.
- **A buy is one transaction:** the claim, the rights kept for good (the Crown writes its Royal Trail
  too), the Crown's number and the charge, so a double confirm is charged once. A hat goes on your
  head (or into your bag, or My Looks), a trail switches on, and the Crown switches its Royal Trail on.
- **The mark:** a worn Keeper shows one puff of its own sparkle over the head every 2 seconds while you
  walk. The Crown's mark is its Royal Trail's puff, and it isn't drawn while the Royal Trail itself is
  on. A mark isn't a trail: it never counts as "the trail that's on".
- **Every trail and mark is sent to each viewer:** within 32 blocks, who can see the wearer and doesn't
  hide others. None shows in a game, a Games world, in spectator mode or while invisible, so a vanished
  admin's trail doesn't give them away. As before, only while walking and one trail at a time.
- The Knight's Helm is iron, so no furnace smelts it.
- **The daughter has no Keeper** (the owner's open question, answered by default): she sees the Crown,
  but a Keeper can't be given, not even by you. One of her own at about 600 would be a new row in the
  plugin.
- `/hcm give prize keeper_<id> <player>` gives one back free (it claims the row; the Crown keeps its
  number). The Royal Trail comes with the Crown: giving it alone answers "That comes with the Legend
  Crown: give the Crown."

**The look session (once, after installing 0.38.0, about 15 minutes; you on Java, her on her Bedrock
screen).** For each Keeper, `/hcm looks preview <id>` puts a stand two blocks in front of you wearing
it, or with the trail and its mark around it, for 30 seconds; it claims nothing. Look on both screens,
then keep `default` or set `fallback` for each in `arcade.keepers.looks`, and set
`arcade.keepers.marks: "off"` if a sparkle is too much on her screen. Judge the Royal Trail and
Stardust's sparkle on her screen first: they may burst on Bedrock. Restart once at the end; owned
Keepers change to the picked look at the next check (within a minute). A look neither form fixes is a
change for 0.38.1.

| Keeper | `default` | `fallback` |
|---|---|---|
| Legend Crown | gold leather, the spire trim in redstone, a glint; drawn as a golden helmet on Java | the spire trim in diamond, no glint |
| Wizard Hat | the flow trim in gold | the silence trim in amethyst |
| Knight's Helm | the sentry trim in gold | the ward trim in gold |
| Royal Trail (and the Crown's mark) | totem sparkles | gold honey drips |
| Aurora Trail | scrape, then reverse-portal sparkles | scrape, then portal sparkles |
| Stardust Trail | wax sparkles twice, then a crit sparkle | wax sparkles twice, then nectar drips |
| Frost Trail | dolphin sparkles, then snowball puffs | snowball puffs alone |

At startup the Keeper self-test builds every worn Keeper in both forms and checks every trail step and
mark: one WARN for anything missing. If the Crown's Java-only parts (its golden-helmet look) don't take,
the Crown is made without them (the plain gold cap on both editions), with one WARN. Whether the
golden look shows on a real Java client is one of the look session's checks.

### The Arcade Trophy opens the Arcade

- **Tap a placed Arcade Trophy and the Arcade opens,** with every rule the Arcade Machine has: the
  economy world (or a Games world the Games use), a tap another plugin cancelled, and build rights when
  `respect_town_perms` is on. Three more: sneaking passes the tap through (so she can build next to her
  trophy shelf), `hcm.arcade.use` is checked ("You can't use the Arcade."), and a Bedrock tap on it
  while holding a hat doesn't put the hat on.
- Only the Arcade Trophy does this. The ladder trophies wear the same head until you paste their
  pictures, so a Bronze Trophy tap does nothing.
- It keeps its name and number, and only whoever placed it (or an admin) can break it (0.37.3). New
  ones say "Place it and tap it to open the Arcade!". A trophy placed before 0.37.3 works too.

### Golf balls

A golf ball is an unlock you keep, not an item. **Pick your ball** lists the balls you own first, then
your Minis (Java), then the plain white ball, and **a shop ball shows on both editions**: on Bedrock it
replaces the white block. A ball keeps working if its row is switched off later, and its colour never
changes how it rolls.

### Give a present (0.38)

**Give a present** moves to slot 47 and shows on the Fireworks & Trails and Looks tabs. It now covers rented
looks (a first buy, or buying again for someone whose window is open), golf balls and the collectors.
Never a Keeper ("Keepers can't be given."), a perk, a trophy or a boost.

- **Which present?** lists every look, trail, ball and collector on sale with its price, 36 a page.
- **Who is it for?** says why a name can't be picked, in the name: "has it until 18 Jan", "has it",
  "not here", "in a game". The confirm shows the price for that person (the buy-again price when their
  window is open).
- A rented hat as a present never fails for room: it goes on their head, else into their bag, else
  into My Looks.
- The giver is remembered and told when the present is a week from ending, or later if its receiver
  wasn't on that week (above).
- `arcade.collectors.gifting: false` switches every present off.

### On Bedrock (0.38)

- Notices are titles; every choice is a chest tile; the facts are in the tile's name.
- A tap on the ground holding a rented hat or a Keeper hat wears it: a key is never placed, so a tap
  never drops a head.
- Every shipped worn look is a vanilla item: the game's mob heads, dyed and trimmed leather caps, a
  gold crown, an iron helm. A cap may show a 1-point armour bar and the Knight's Helm 2: only a picture.
- **The six animal hats need a texture, and Geyser for her screen.** They stay hidden while
  `texture: ""`. To switch one on, paste a minecraft-heads.com "Value" into its `texture`, add its skin
  hash to Geyser's `custom-skulls.yml`, and check it on her screen with `/hcm looks preview <id>`.
- Keeper trims, the Royal Trail's and Stardust's sparkles, the trophy tap and the preview stands are
  the look session's live checks.

### Commands (0.38)

| Command | Who | What |
|---|---|---|
| `/hcm looks` | `hcm.arcade.use` | My Looks |
| `/hcm looks renew <id>` | `hcm.arcade.use` | the look screen for one look (the `[Buy again]` link) |
| `/hcm looks gift <id> <player>` | `hcm.arcade.use` | Give a present on that look and person (the `[Give it again]` link); nothing is bought from chat |
| `/hcm trail` | all | **opens My Looks** (it was a switch) |
| `/hcm trail <id>` / `off` / `toggle` | all | switch a trail on, off, or off and back on (unchanged) |
| `/hcm trail next` | all | your next trail, then off after the last |
| `/hcm trail hide` / `show` | all | hide or show other people's trails, marks and parties, just for you |
| `/hcm looks list <player>` | admin | each look: its id, kind, end (or "for good" / "ended") and the last heads-up sent |
| `/hcm looks give <player> <id> [days]` | admin | a look free: a rental for its row's days (or `[days]`), a Keeper for good (a Keeper refuses `[days]`, since nothing ends one: `/hcm looks preview` shows one without giving it); it arrives like a present, with you as the giver. Their line and yours say where the key went: "It's yours until 23 Oct! It's on your head!" (or "in your bag", or "in My Looks - tap Wear it" when the head and the bag had no room). From the console it is a plain give, with no present moment and no giver: one chat line ("✔ Lime Cap - It's yours until 23 Oct! ...") |
| `/hcm looks end <player> <id> [days]` | admin | end it now; with `[days]` (a decimal, `5` or `0.5`) move its end to now + days, to try the heads-up |
| `/hcm looks preview <id>` | admin | the look on a stand in front of you for 30 seconds (a trail around it for 10); claims nothing |
| `/hcm account move <from> <to> [confirm]` | admin | move every economy record of one account to another ([below](#her-own-java-account-later)) |
| `/hcm give prize <id> [player]` | admin | as before, and now Keepers too (not a golf ball: it is an unlock, so Give a present gives one); from 0.38.2 also `firework_super`, `firework_ultra`, `firework_ultimate` and `firework_remote` |

### Owner knobs (0.38)

| Key | Default | What it does |
|---|---|---|
| `arcade.keepers.on_sale` | `true` | `false` = Keepers nobody owns yet aren't sold; owned ones keep working and still show on the tab |
| `arcade.keepers.looks.<id>` | `default` | `default` or `fallback` for each of the seven Keepers (the look session above); any other value reads `default`, with one WARN |
| `arcade.keepers.marks` | `"on"` | `"off"` = no marks. Keep the quotes: YAML reads a bare on/off as true/false (either is read) |
| `renew_tokens` on a hat row | (none) | a lower price to buy that hat again; trails never read it |
| `days` on a hat row | `90` | how long it lasts (1-365) |
| `seconds` on the `party_time` row | `10` | how long a party lasts (5-30) |
| `seconds` on a firework row (0.38.1) | `3` | how long its show lasts (3-30): `firework_grand` ships `15`. A value out of range is brought into it, with one WARN |
| `launchers` on a firework row (0.38.1) | (none) | 1-10 (1-3 before 0.38.2): a Mega Firework Show from that many Firework Launchers (the ones its user linked with a Firework Remote, else the nearest); its `seconds` are then 45-90 (60 when it doesn't say). `firework_mega` ships `launchers: 3`, `firework_super` `4`, `firework_ultra` `5` and `firework_ultimate` `10` (`seconds: 90`) |
| `arcade.launcher.material`, `arcade.launcher.name` | `DROPPER`, `"&6Firework Launcher"` | the Firework Launcher's block and name (0.38.1): a `DROPPER` or a `DISPENSER` (anything else is read as `DROPPER`, with one WARN) |
| `arcade.launcher.per_player` | `15` (0.38.2; `3` before) | launchers one player (admins too) may have placed at once (1-30; 1-10 before) |
| `arcade.launcher.range` | `32` | how far from whoever uses a Mega show with nothing linked its launchers may stand (8-64 blocks) |
| `arcade.holiday_shows` | seven windows, `enabled: true` | the holiday shows (0.38.2): each window's `id`, `name`, `from`/`to` (`"MM-DD"`), `colours`, `fades` and `shape` ([above](#the-firework-remote-and-the-bigger-shows-0382)) |
| `skins.firework_launcher` | `""` | a head texture makes the launcher a head instead of a dropper |
| `games.everyday_cap` | `0` (off) | all arcade goals (each game's daily challenge) together, a day; `15` stops a grinder out-earning everyone ([below](#the-token-shops-economy-038)) |
| `trade.*` | | [the trade window](#the-trade-window-038) |

The keys are new: the first start of 0.38 writes them into your config.yml with their comments.

### Upgrading to 0.38 (revision 22)

The first start runs config revision 22 (`ShopMigration`) and the database migrations v37 (five
columns on `cosmetics_owned`: the wardrobe) and v38 (the trade log). Each migration block and its
version are written in one transaction, so a block is never half done. Revision 22 changes only what
still holds the value 0.35-0.37.3 shipped:

- the Heart, Music and Sparkle trails last 30 days ("for a month");
- the six animal hats move to the Looks tab as 90-day rentals; a hat you only gave a picture keeps
  your picture, with one INFO;
- the Arcade Trophy gets its rising price (and a lifetime limit of 99, which is what counts them);
- the 32 new rows are appended at the end of `arcade.prizes`, whatever you did with the old ones (a
  shipped row you deleted is not put back; an id you already use for a row of your own is kept, with
  one WARN);
- the Arcade Crate loses its hat row;
- three comments are refreshed where they are still the plugin's own words.

A row you changed is kept, with one WARN and the new row as a line to paste. The console reads
"Config migration: Prize Counter - 32 new rows (...); 10 rows updated (...). Rows you wrote yourself
are unchanged.", "Config migration: the Arcade Crate no longer holds hats ...", the database migrations
v37 and v38, and "Hats bought before 0.38: none". Trails already bought keep their end; buying again
adds 30 days.

### Upgrading to 0.38.1 (revision 23)

The first start runs config revision 23 (`GrandShowMigration`); there is no database change. It
changes only what still holds the value 0.38.0 shipped (and 0.37.1-0.37.3 before it, for the candy):

- the **Grand Firework Show** (`firework_grand`) goes in right after `firework_show`, once, and only
  while no row has that id (a `firework_show` you deleted puts it at the end of the list instead; an
  id you already use for a row of your own is kept, with one WARN and the line to paste);
- the **Firework Launcher** (`firework_launcher`) and the **Mega Firework Show** (`firework_mega`) go
  in right after it, the same way (each once, only while no row has its id; your own row with one of
  those ids is kept, with one WARN and the line to paste);
- the **Candy Apple shower** gets gentler: `every_minutes` 20 → 60, `last_day_every_minutes`
  10 → 30 and `apples_per_shower` 6 → 3 ([below](#the-candy-apple-shower-0371)). A value you changed
  is yours and stays, with one WARN naming the new default, and the INFO line says only what the
  values that moved now mean. If your own `every_minutes` is under 30, one more WARN says the last
  day now gets fewer showers than the others, and what to set;
- the Prize Counter's comment is refreshed where it is still the plugin's own words (its firework
  line, and the launcher's);
- the new keys `arcade.launcher` and `skins.firework_launcher` are written in by the backfill, with
  their comments.

The console reads "Config migration: Prize Counter - added the Grand Firework Show (firework_grand:
15 seconds of fireworks with a big finale, 40 tokens) after the Firework Show, the Firework Launcher
(firework_launcher: set up 3 for a Mega Firework Show, 5 tokens) after the Grand Firework Show and the
Mega Firework Show (firework_mega: a minute of fireworks from 3 Firework Launchers, 75 tokens) after
the Firework Launcher.", "Config migration:
arcade.events.candy - every_minutes 20 → 60, last_day_every_minutes 10 → 30, apples_per_shower
6 → 3 (a gentler Candy Apple shower: a shower an hour, every half hour on the last day, 3 candy
apples each)." and "Config migration: config_revision 22 → 23." A `/hcm reload` does the same and
restarts the candy with the new settings. Firework Shows already in bags stay three-second shows.

### Upgrading to 0.38.2 (revision 24)

The first start runs config revision 24 (`FireworkRemoteMigration`); there is no database change (a
player's linked launchers and Show Map are two rows each in `game_prefs`). Revision 23 is not run
again. It changes only what still holds the value 0.38.1 shipped:

- the **Super**, **Ultra** and **Ultimate Firework Shows** (`firework_super`, `firework_ultra`,
  `firework_ultimate`) and the **Firework Remote** (`firework_remote`) go in right after
  `firework_mega`, each once, only while no row has its id (a `firework_mega` you deleted puts them at
  the end of the list; your own row with one of those ids is kept, with one WARN and the line to
  paste);
- `arcade.launcher.per_player` 3 → 15 (a value you changed is yours and stays, with one WARN naming
  the new default);
- the Prize Counter's comment and `arcade.launcher`'s are refreshed where they are still the plugin's
  own words;
- the new `arcade.holiday_shows` section is written in by the backfill, with its comment.

The console reads "Config migration: Prize Counter - added the Super Firework Show (firework_super: a
minute of fireworks from 4 Firework Launchers, 100 tokens) after the Mega Firework Show, ... and the
Firework Remote (firework_remote: tap launchers to pick them for your shows, 10 tokens) after the
Ultimate Firework Show.", "Config migration: arcade.launcher - per_player 3 → 15 (each player may
have 15 Firework Launchers placed at once, enough for the Ultimate show's 10)." and "Config
migration: config_revision 23 → 24."

### Parent notes

- `/hcm looks list <her name>`: what she has and when each one ends.
- `/hcm trades show <id>`: exactly what went in a trade, and its Mailbox rows.
- `/hcm give prize <collector id> <her name>` gives back a collector she traded away, out of season
  too.
- The PC's **Trade** site has a **Trade requests: on / off** tile: one tap switches her requests off.
- **Try things on a free look,** never on what she paid for: `/hcm looks give <her name> cap_lime 2`.
  Anything that ends, clears or spends on her account uses a free test look, or your own account.

### Her own Java account, later

**Move her things before linking, while both accounts can log in. Linking counts as a new account.** A
Bedrock player linked to a Java account through Floodgate joins with the Java account's id, so
everything saved under her Bedrock id stays behind; an unlinked Java account is a new account too.

1. `/hcm account move <from> <to>` lists what would move. With `confirm` it moves every economy record
   in one transaction: tokens (added, with one ledger line on each side), every buy, limit and claim
   (golf balls, collectors, Keepers, the Arcade Trophy count), every look and trail, the Crown's
   number, her settings (her golf ball, the hide switch, trade requests), achievements, quests,
   counters, binder Cards and every Mini she owns. It is refused, with nothing changed, when the new
   account already has one of the same looks, claims or Keeper numbers, owns a Mini, or either account
   is in a game. **So move first and trade second:** Minis traded over first would make the new account
   own them, and the move would be refused (it says so: trade them back, move, then trade them over).
2. Her **items** are in the old account's inventory, and they stay there after the move. While both can log in at once (her Bedrock window
   and the new Java window on the same PC), she trades them across in the trade window. Her rented hats
   and Keepers can't be traded and don't need to be: the move carries the rights, and Wear it makes new
   keys. A collector cap trades back to the account that holds its claim.

### If you roll back to 0.38.1

The jar alone: 0.38.1 reads `config_revision: 24`, runs nothing and says once that the config was
written by a newer HomeCraft (0.38.2 changes no schema). While rolled back:

- 0.38.1 reads a firework row's `launchers` as 1-3, so **the Super, Ultra and Ultimate rows are
  Mega Firework Shows** from the 3 nearest launchers (one WARN each), still at 100, 125 and 200
  tokens. An unused one plays its own show again after the upgrade (the show comes from the row when
  it is used), but **one used while rolled back is spent as a Mega show**;
- `type: remote` is unknown, so **the `firework_remote` row is skipped** with one WARN and isn't sold.
  A Remote already in a bag does nothing (it is a recovery compass, still a kept prize that can't be
  sold) and works again after the upgrade;
- a Show Map is a plain map (its terrain, no flags);
- `per_player: 15` is read as 10, with one WARN: nobody's launchers go, but a player with 10 or more
  placed can't place more until the upgrade (0.38.1 refuses at 10), and one with more than 10 sees their
  tap and place lines read e.g. "(12 of 10 set up)";
- the holiday section is ignored: every show has its own colours;
- linked sets stay in `game_prefs`, untouched, and are back after the upgrade. Launchers are 0.38.1's
  own block: nothing to pick up.

**For a rollback longer than an evening,** set `enabled: false` on the `firework_super`,
`firework_ultra` and `firework_ultimate` rows (and back to `true` after the upgrade). Upgrading again
doesn't run revision 24 again (the file says 24).

### If you roll back to 0.38.0

**Pick up every launcher before rolling back to 0.38.0.** 0.38.0 doesn't know the Firework Launcher:
a placed one would act as a retired Mini Workbench, and anyone who can build there (not only whoever
placed it) may break it into a Mini Workbench item, which is no longer a prize. Picked up, it waits
in the bag. **Don't place one until the upgrade:** 0.38.0 places a launcher as a plain dropper, which
breaks into a plain dropper, so that launcher is gone for good.

Then the jar alone: 0.38.0 reads `config_revision: 23`, runs nothing and says once that the config
was written by a newer HomeCraft. While rolled back:

- 0.38.0 doesn't know a firework row's `seconds`, so **the Grand Firework Show row is read as a plain
  Firework Show**: it still sells for 40 tokens and plays three seconds, and any number play at once.
  One bought before or during the rollback is not spent by that: an unused one plays its 15 seconds
  again after the upgrade (the length comes from the row when it is used), but **one used while
  rolled back is spent as a three-second show**, so keep them for after the upgrade;
- it doesn't know `launchers` either, so **the Mega Firework Show row is a plain Firework Show too**,
  at 75 tokens; an unused Mega show plays its minute again after the upgrade, and one used while
  rolled back is spent the same way, as three seconds around its player. The `firework_launcher`
  row names a block 0.38.0 doesn't know, so it is skipped with one WARN and isn't sold;
- the candy stays gentle (every 60 minutes, 30 on the last day, 3 apples): those are values in your
  file, which 0.38.0 reads as they are.

**For a rollback longer than an evening,** set `enabled: false` on the `firework_grand` and
`firework_mega` rows (and back to `true` after the upgrade). Upgrading again doesn't run revision 23
again (the file says 23).

### If you roll back to 0.37.3

The jar alone is the usual way back: 0.37.3 reads `config_revision: 22` and runs nothing, and says
once each that the config and the database were written by a newer HomeCraft. While rolled back:

- the Looks rows show under their old tab with a WARN each, and the caps and mob hats are hidden;
  golf ball and Party Time rows are skipped, and owned balls play white;
- `limit: per MONTH` is ignored, so **the Trophy of the Month is unlimited**, and `only_if` is ignored,
  so **Make it Day and Sunny Day sell at noon and in sunshine**;
- **every trophy bought while rolled back is an "Arcade Trophy #N"**: 0.37.3 names and numbers every
  trophy row as the Arcade Trophy, so a Bronze to Legend Trophy (or a Trophy of the Month) bought then
  keeps that name after the upgrade, its one-for-good buy is used up, and the Arcade Trophy's own
  numbers skip the ones it took. Nothing renames it;
- a hat bought while rolled back is a plain prize hat, kept for good after the upgrade; rental keys
  are ordinary prize hats (wearable, placeable, droppable) until the upgrade, when the checks delete a
  key that ended or isn't its holder's, and Wear it makes it again;
- Keeper items lose their guard (a chest or a drop can move them; prize safety still keeps them on
  death), and keeper trails don't show until the upgrade;
- no trade can lose anything, and the log stays; the Mailbox rows of a trade that didn't finish stay
  held until `/hcm trades settle` after the upgrade.

**For a rollback longer than an evening,** set `enabled: false` on the `trophy_bronze`,
`trophy_silver`, `trophy_gold`, `trophy_diamond`, `trophy_legend`, `trophy_month`, `make_it_day` and
`sunny_day` rows (and back to `true` after the upgrade). Upgrading again doesn't run revision 22
again (the file says 22); a row deleted while rolled back is not added back (paste it from the WARN
lines, or `/hcm config reset arcade.prizes`).

**A clean rollback** (only for damaged data): stop the server, copy
`backups/config-<stamp>-pre-migration.yml` over `config.yml` and `backups/hcm-<stamp>-pre-migration.db`
over `homecraft.db` (both written at 0.38.0's first start). That **loses every token, buy, trade and
Mini move since the upgrade.** A revision-21 config with the v38 database then runs revision 22 again
safely.

---

## The trade window (0.38)

Two players, one screen: both put things on the table, both press Ready, and it swaps in one go.
**Nothing leaves a bag until then**, Minis change owner, what doesn't fit goes to the Mailbox, and
money can go in, except in a trade with an Arcade prize. Tokens never. Every trade is logged.

### How to trade

1. **Ask.** `/trade <name>`, or crouch and right-click them **with an empty hand** (a held boost,
   firework, hat or Mini would also fire on that click). Or the PC's **Trade** site: pick a green name;
   a grey one says why not ("not here", "busy", "trades off"). If another plugin owns `/trade`, use
   `/hcm trade <name>` or `/homecraftmanagement:trade <name>`.
2. **They answer within 30 seconds.** Java gets a chat line with clickable `[Trade]` and `[No thanks]`
   (`/trade accept` / `/trade deny`; the click itself runs `/homecraftmanagement:trade ...`, so it works
   even where another plugin owns `/trade`, and the hints then say `/hcm trade`); crouch-clicking back
   accepts too. The asker sees "Waiting for
   <name>... (25)". **A "Trade?" screen opens** (the asker in the middle, Yes on the right,
   No thanks on the left; on Bedrock since 0.38, on Java too since 0.38.4, with the chat buttons
   still under it), but only while no chest, crafting table or other screen is open and nothing
   is on their cursor, so it never closes a chest or drops a stack. Until then they get the chat line and
   a reminder over their hotbar every 10 seconds, and the screen opens as soon as they are free. Esc is not
   an answer, and the screen closes by itself when the request runs out or is called off. **A yes waits
   the same way:** if the asker opened a chest or a crafting table meanwhile, or carries a stack, the
   windows open the second both have nothing open ("<name> said yes! Close what you have open and the
   trade starts."), and a yes that can't start within the request's 30 seconds just runs out ("didn't
   start in time - nothing changed hands"). A present that arrives mid-trade plays over the window and
   leaves the trade going.
3. **The window** (54 slots): your table on the left, theirs on the right, money and Ready along the
   bottom. Click a stack in your bag to put it all on the table (right-click: one more); click your
   thing on the table to take it off (right-click: one fewer). **On Bedrock** a tap on a bag stack puts
   it all on, a tap on a bag stack that is already on adds one more, and a tap on your thing on the
   table **halves** it. So she can give 3 of her 20 candy apples: tap the stack (20), tap the table
   three times (10, 5, 2), then tap the stack once more (3). The book in the corner says so ("Tap your
   things to add. Tap them on the table to take half back."); the book itself does nothing. Armour and
   the off-hand can't be offered. The table shows pictures: the real things stay in each bag until the
   swap.
4. **Money:** `- $10` / `+ $10` on either side of "You give $0"; tap the middle to change the step ($1,
   $10, $100, $1,000). It can't go past your balance. It reads "No money with Arcade prizes" while a
   prize is on either table, and "No money here" without Vault.
5. **Ready.** Both press Ready ("READY ✓"). Any change to either side un-readies both and makes Ready
   wait 1.5 seconds ("Look again..."). When something you'd get won't fit your bag, your Ready says so:
   "READY ✓ (2 to Mailbox)". **Giving something away for nothing needs a second tap:** the first tap
   turns Ready yellow, "Give it away? Tap again", for 5 seconds, and the middle tile shows what is
   leaving. A tap less than 0.6 seconds after the first (a quick double tap) only asks again.
6. **3, 2, 1, swapped.** The swap happens in one tick: "Traded!", what you got, and "✉ 2 things from the
   trade are in your Mailbox (PC or Mailbox)." when some didn't fit.

Close the window, quit, die, change world or game mode, or get moved more than a block, and the trade
just stops. Nothing has moved, so there is nothing to give back. A server stop or a crash before the
swap moves nothing either. If something else takes from a stack on your table while the window is open
(another plugin, `/invsee`), the table follows within half a second and both press Ready again: "Your
Dirt changed - 32 on the table now.", or "... it's off the table." when none is left.

### What can't be traded

| Thing | What the table says |
|---|---|
| A game's kit item | "Game items stay in the game." |
| A Keeper | "<item> is yours for good - it can't be traded." |
| A rented look | "Rented looks can't be traded." |
| A Courier package | "Deliver the package first." |
| A Museum display copy | "Display copies can't be traded." |
| The Trick-or-Treat Bag | "Your bag stays with you." |
| Anything in `trade.refuse_items` | "That can't be traded." |
| A collector cap the other player already has while you hold its claim too, or one nobody holds a claim for | "<name> already has the <item>!" / "This cap can't be traded - ask an admin." |
| Bags inside bags too deep to check, or a container that can't be read | "Too many bags inside bags - take some out first." |

A shulker box or bundle holding one of these is refused with the reason for what is inside it. Each
check runs when something goes on the table and again on the real stacks at the swap. Trails, golf
balls, homes and tokens aren't items, so they are never in a trade (Give a present carries them).
Everything else can go: Minis, Cards, packs, filament, HomeCraft blocks, any vanilla item, and Arcade
prizes item for item (trophies, boosts, fireworks, collector caps).

### Money and barter

- Dollars go through Vault, only in the swap; tokens have no field at all.
- **No money in a trade with an Arcade prize** on either table: adding money then, or a prize while
  money is set, is refused ("Take the money off first - Arcade prizes can't be sold."). A prize may go
  for a Mini or for diamonds: that is barter between players, and it creates no money (a prize dropped
  for someone does the same today). `trade.money: false` makes every trade items only.

### Minis and collectors

- A Mini that changes hands changes owner in the same transaction as the trade: the Museum, its card's
  Owner line, the collection achievements and the golf ball follow. Its sale history says "(traded)"
  or "(gift)" with no price, and its value is still read from its last sale with a price.
- The same Mini can't be on both tables, or on a table and in a Vending Machine, a Display Case or the
  Auction at once: that Mini is refused, with a WARN in the log ("Mini <uid> is on the table and in a
  listing - a copy?").
- A collector cap's claim moves with it, so its new owner "has it". A cap going back to the account
  that holds its claim (after an account move) moves no claim.

### The Mailbox and the log

- What doesn't fit goes to the Mailbox, never the ground.
- Every trade is logged: `/hcm trades [player] [n]` (one line each, 10 by default; a name the server
  has never seen is said so, "No player called '<name>' has been here."), `/hcm trades show
  <id>` (everything that went, and its Mailbox rows with what each holds). A trade cancelled with
  something on the table keeps a short summary. The log keeps 90 days (`trade.log_keep_days`).
- **A trade the server didn't see finish** logs one WARN at the next server start, and `/hcm trades
  show <id>` says which way to settle it. Nothing is settled on its own: no bag, Mailbox row, Mini owner
  or claim moves until you run the settle. The swap marks each bag with the trade (its number and when
  it happened) as it hands things over, and the mark is saved with the bag, so the next start reads
  which bags came back from after the trade and writes that on the trade. Each later start reads it
  again (except "played on", below), counting only the trade's own mark: both bags reading otherwise
  (a world folder put back) replace the answer, and one bag reading against it while the other can't
  say makes it "couldn't be read" (the WARN then adds "an earlier start read its bags as ..."). A
  later trade's mark never changes it. A player the server has no saved data for (a missing or unreadable file, a world folder
  that isn't there yet), and a player file written since the trade without its mark (a reset player,
  a fresh world), are never taken for a bag from before the trade: that bag couldn't be read. A
  plugin reload reads nothing (the bags in memory can't say what is on disk); only a server start
  does.
  - **Neither bag was saved** (a hard stop in the few milliseconds of the swap): "Trade #12 between <a>
    and <b> didn't finish - neither bag was saved with it, ... /hcm trades settle 12 void (release would
    hand out copies)". Each bag still holds its own offer, so nothing is lost; money may already have
    moved. **Void it:** releasing it would double its Mailbox rows.
  - **Both were** (a stop just after the saves, or marking it done failed): "... both bags were saved
    with it, so its held Mailbox rows are owed: /hcm trades settle 12 release". **Release it:** a void
    is always refused here, since it would lose them.
  - **Only one was** (a stop between the two saves): what that player gave is in no bag, and what the
    other gave is in both. The WARN names both: "... take what <b> gave (64 Oak Log, 64 Oak Log, 64
    Oak Log) out of <a>'s bag, less what /hcm trades show 12 lists as held for <a> ..., then /hcm
    trades settle 12 void <a>: what <a> gave goes to their Mailbox". `show` names what each Mailbox
    row holds ("#41 HELD for <a>: 40 Oak Log"): that part goes with the trade, so take out only the
    rest (here 152 logs, not all 192: <a>'s own logs stay), then run `void <a>`: the held rows go,
    and what <a> gave goes to their Mailbox ("Back from your trade with <b>") from the trade log. <a>
    doesn't need to be online. (A trade an earlier 0.38 build kept too big to log says to give that
    part back by hand.) This is named only when nobody played after the swap; see the next case.
  - **Only one reads as saved, but they played on** (a bag save that didn't reach the disk while both
    kept playing, or a later trade by the saved player): what each gave may have moved on since (the
    other's bag, a chest, a shelf, another trade), so `void <a>` could hand out a copy. The WARN says
    "only one bag reads as saved with it, but they played on after the swap ...: look at both bags
    before you settle it" and names no verb. Look, then settle as for a bag that couldn't be read.
  - **A bag couldn't be read:** look at both bags (`show` reads each one now), then `release` if both
    hold the trade, `void` if neither does, or `void <player>` if only that player's does (take what
    the other gave out of it first, less what `show` lists as held for that player, which goes with
    the trade, as above; what that player gave goes to their Mailbox again, so only when it is nowhere
    else). Or put the missing folder back and restart: the start reads them again.
  - **A bag save didn't reach the disk** while the server kept running (the server's own "Failed to
    save player data" line: vanilla only logs it, so the swap checks the player's file after each
    save): the trade waits, and its players read "✉ 2 things from the trade will reach your Mailbox
    once the trade is checked." While the server runs that bag still holds the trade, so every settle
    is refused: put right what stopped the save (disk space, who owns the file), then restart the
    server, and the start reads where both bags are.

  A verb that doesn't fit is refused and names the one that does. `release` hands the Mailbox rows
  out (and marks it done); `void` deletes them (and marks it void); `void <player>` also sends that
  player's own offer to their Mailbox. A void also puts each Mini's owner and each collector claim the
  trade moved back where it was (and deletes the trade's price-0 sale rows), except one that has moved
  on since, which it names: a Mini sold or traded again since, or a Mini or cap a later trade that went
  through carried (say the two of them did the trade again before you settled it). **Two waiting trades
  that moved the same Mini or cap** (she gave it, then wanted it back) are voided newest first: a void
  of the older one is refused while the newer one waits ("trade #13 moved Mini ... after this one and is
  still waiting: settle #13 first"), even with `confirm`, since voiding the older first would leave the
  Mini's owner or the claim with the wrong player. **If you looked at both bags and
  the read is wrong** (a player file or world folder from an older copy was read), add `confirm`:
  `release confirm` releases whatever the read, and `void confirm` or `void <player> confirm` voids
  against it; the trade's log line says it was confirmed over the read. Money is never paid back: the
  WARN, `show` and the settle name what each paid, with each balance just before the swap and now, so
  you can see what really moved and set right only that (a payment a failed deposit already gave back
  isn't named).
- **Putting a player file or world folder back never reopens a trade.** A trade is marked done only once
  both player files changed after the swap, and no start reads it again: its Mailbox rows, Mini owners
  and claims stay as the trade left them. A file put back from before a trade undoes that trade in that
  bag only, like anything else the player got since the backup. `/hcm trades <player>` lists the trades
  since your backup, and `show <id>` reads each bag now ("<a>'s is from before it"); set right by hand
  only what you want undone.

### Where trades work

Both players in the same world, an economy world that isn't a Games world, home from every game, alive,
and in Survival or Adventure (a Creative client can copy any stack, so neither Creative nor Spectator
trades). `trade.max_distance` (0 = anywhere in that world). **Every economy world must share one
Multiverse-Inventories group,** since the Mailbox opens in each (`/hcm games check` warns).

One request at a time per player, at most 3 a minute; after a no, a timeout or the asker calling it off,
that pair waits 30 seconds. `/trade off` (or the PC's Trade requests tile) stops people asking you, and
`/trade on` lets them again. `/trade cancel` takes your request back, or leaves the trade you are in.

### Commands and permission

| Command | Who | What |
|---|---|---|
| `/trade` | `hcm.trade.use` | the picker: who to trade with, and Trade requests on / off |
| `/trade <player>` | `hcm.trade.use` | ask |
| `/trade accept\|deny [player]` | `hcm.trade.use` | answer |
| `/trade cancel` | `hcm.trade.use` | take your request back, or leave your trade |
| `/trade on\|off` | `hcm.trade.use` | let people ask you, or not |
| `/hcm trade ...` | `hcm.trade.use` | the same, for when another plugin owns `/trade` |
| `/hcm trades [player] [n]` | admin | the last trades, one line each |
| `/hcm trades show <id>` | admin | one trade in full, and its Mailbox rows |
| `/hcm trades settle <id> release\|void [player] [confirm]` | admin | a trade the server didn't see finish |

`hcm.trade.use` is new and defaults to true. A player without it can't trade and can't be asked.

### Owner knobs (`trade`)

| Key | Default | What it does |
|---|---|---|
| `enabled` | `true` | the window's switch |
| `request_seconds` | `30` | how long a request waits for an answer (10-600) |
| `countdown_seconds` | `3` | the 3, 2, 1 once both are ready (1-10) |
| `change_lock_ms` | `1500` | after any change, Ready waits this long |
| `max_distance` | `0` | blocks apart; 0 = anywhere in the same world |
| `money` | `true` | `false` = items only |
| `log_keep_days` | `90` | 0 = keep the log for ever (a trade waiting to be settled is never pruned, nor any trade after it) |
| `refuse_items` | `[]` | more things that can't be traded: material names, or `pdc:<namespace>:<key>` for another plugin's tag |

The section is new: the first start of 0.38 writes it, with its comments. A number out of its range is
squeezed into it with one WARN naming the key.

### Not yet seen on a Bedrock screen

Two things have no live test yet: a Bedrock tap on a bag stack in the trade window, and a crouch and
right-click on a player from Bedrock. If the crouch and right-click doesn't reach the server, the
"Trade?" screen, `/trade` and the PC's Trade site still cover her: they ask and answer. **Nothing covers
the bag tap:** it is the only way to put a stack on the table, so if it doesn't arrive she can still
open a trade, receive things and give money (the money tiles are ordinary taps), but can't offer an
item until a fix ships.

---

## Halloween 2026 (0.37.1)

0.37.1 adds the first **collectors**: holiday looks you keep for good, sold only in their season,
with the year in the name. They can be bought for yourself or given as a present to someone online.
It also keeps every prize safe (below). It also brings the Candy Apple shower.

### Collectors

| Collector | Price | On sale (local dates, `clock.time_zone`) | What it is |
|---|---|---|---|
| **Pumpkin Cap 2026** (`cap_pumpkin_2026`) | 250 tokens | 1 to 31 Oct 2026 | An orange leather cap with a green vine trim. No armour, and it never wears out. Right-click the air to wear it; on Bedrock a tap on a plain block works too |
| **Autumn Leaves 2026** (`trail_leaves_2026`) | 400 tokens | 1 Oct to 30 Nov 2026 | A trail of orange leaves that fall from your shoulders as you walk |

- **Yours for good.** One of each per player, ever. They never run out, and no crate hands one
  out. Each cap carries its number ("No. 3"), and the cap and its tile say "Halloween 2026
  collector" and "Yours for good!".
- **On the counter** the cap is the first tile of the Looks tab's hats row and Autumn Leaves heads
  the trails row (the second row) of the Fireworks & Trails tab (the tab that was "Cosmetics"), each
  with "On sale until 31 Oct".
  The cap leaves the shop at midnight going into 1 November (Chicago time on the shipped clock),
  the trail on 1 December. Out of season a collector is off the counter and the website feed, and
  can't be bought or given. What players own keeps working: the cap is the item itself, and an owned trail
  still switches on.
- **Buying one for yourself** is the tile's own tap, with a confirm (both cost over 100). The cap
  goes on your head if nothing is there, otherwise into your bag: a buy never takes your helmet off.
  With no free slot: "Make room in your bag first — nothing charged." A bought trail switches on.
- **The Wallet's My Looks tile** (slot 16; until 0.38 it stepped through your trails) opens My Looks,
  which lists every trail you own: one tap switches one on, and a collector trail reads "yours for
  good" instead of an end date. `/hcm trail next` still steps to the next trail you own, then off.
- **Built into the plugin,** not rows in `arcade.prizes`, so there is no config revision and no
  edit or `/hcm config reset arcade` can take one away. A row of your own with a collector's id, or
  an id starting `candy_` or `bag_trick_or_treat_`, is skipped with a WARN. The prices and dates
  are fixed. Next year's are new ids (`cap_pumpkin_2027`), and a shipped id is never removed or
  renamed, because an owned trail shows only while its row exists.
- **One claim, written first.** The receiver's lifetime row in `prize_purchases` is written before
  any token moves, so a double tap on Confirm, a second giver or a failed database write can't sell
  a second one. If the charge or the hand-over then fails, the claim is undone and nothing is
  charged.
- At startup a self-test builds the cap and checks its look, its zero armour and its tag, and that
  the leaves particle needs no data. Each problem is one WARN. So is a clock on UTC (a blank or
  unknown `clock.time_zone`), which would end Halloween at 7 PM in Chicago.

### Christmas 2026 (0.37.3)

Two more collectors, for Christmas: kept for good, one each, sold only in their season and given
as presents, all exactly as Halloween's above.

| Collector | Price | On sale (local dates, `clock.time_zone`) | What it is |
|---|---|---|---|
| **Santa Cap 2026** (`cap_santa_2026`) | 250 tokens | 1 to 31 Dec 2026 | A red leather cap with a white band (the vanilla rib trim in quartz). No armour, and it never wears out. Worn like the Pumpkin Cap |
| **Twinkle 2026** (`trail_twinkle_2026`) | 400 tokens | 1 Dec 2026 to 6 Jan 2027 | A trail of little sparks at your feet as you walk |

- **The season is in the line.** The cap and both tiles say "Christmas 2026 collector", in red
  (Halloween's line stays gold), and "Yours for good!". Twinkle is a 2026 collector, though it is
  sold into January.
- **On the counter from midnight going into 1 December** (Chicago time on the shipped clock): the
  cap as the first tile of the Looks tab's hats row and Twinkle heading the trails row (the second
  row) of the Fireworks & Trails tab (the tab that was "Cosmetics" before 0.38.3). The cap leaves at
  midnight going into 1 January, Twinkle at
  midnight going into 7 January. Before 1 December neither is on the counter, in Give a present or
  in the website feed. Don't use `/hcm give prize` to look at one early: given to a player, it is
  their one Santa Cap.
- **Give a present** offers both through December, and Twinkle alone from 1 to 6 January. Its tile
  now reads "Buy a collector for someone who's online", with no season in it.
- **On Bedrock** the cap is dyed leather like the Pumpkin Cap, so the red shows either way; if the
  Pumpkin Cap's trim shows on a Bedrock screen, the Santa Cap's band will too. Twinkle's particle,
  `ELECTRIC_SPARK`, is in Paper 26.2 and 26.3 and needs no data, so Twinkle is sold on both.
- **The startup self-test** checks the Santa Cap (its red, its band, its zero armour and its tag)
  and Twinkle's particle as it does Halloween's: one `Self-test: collector … OK` line each, four in
  all, and a WARN for anything missing.
- No config edit and no config revision: like Halloween's, they are built into the plugin.

### Give a present

From 0.38 a present can also be a rented look or a golf ball, and the tile is in the bottom row of the
Fireworks & Trails and Looks tabs: see [Give a present (0.38)](#give-a-present-038). The rest is as below.

- **The Give a present tile** (a cake, top right of the Fireworks & Trails tab) shows while a collector is
  on sale and `arcade.collectors.gifting` is true. Tapping a collector's own tile only ever buys it
  for yourself, so a child looking at her cap can't give it away by accident.
- **Three screens, every one Bedrock-safe:**
  1. **Which present?** Each collector on sale, with its price. One you can't afford says "You need
     N more tokens."
  2. **Who is it for?** Everyone else online that you can see, by name: paper on Bedrock, their
     head on Java. Only green names can be picked. The others say why: "has it", "bag full" or
     "not here" (another world, the Games world, or in a game).
  3. **The confirm,** "Give Pumpkin Cap 2026 to <name>?", whose middle tile is **the person**, not
     the item, so it never looks like a buy.
- **Checked before any token moves, in this order;** the first failure is the message, and nothing
  is charged:
  1. the economy runs in the giver's world;
  2. gifting is on, and the collector is on sale;
  3. the receiver is online, the giver can see them (a vanished admin is "not online"), and it
     isn't the giver;
  4. the receiver is in an economy world, not the Games world, and not in a game (a game's
     inventory restore would wipe a present);
  5. they don't have it yet;
  6. for a cap, there is room for it (an empty head, or a free bag slot);
  7. the giver can pay.
- **The receiver's moment:** "A present!" on screen, a fanfare, a harmless firework bursting right
  in front of them (nearer when a wall is close), hearts, and the cap goes straight onto their
  head. A helmet they were wearing goes into their bag; one with Curse of Binding stays on, and the
  cap goes into the bag. A trail present switches on with a puff of leaves in front of them. If one
  of the plugin's menus is open on their screen (the Prize Counter, the Arcade, a crate), it is
  closed first, so nothing plays behind it. **A Games screen is left open** (any of them: the Games
  menu, high scores and Take a break too), **so a game goes on:** an arcade cabinet, a friend's
  Connect Four or Tic-Tac-Toe match and a Daily board's scored try are never ended by a present, and
  the moment plays over the screen.
- **The giver's menu closes** (so it doesn't hide the moment) with "✔ You gave the … to …!".
- Every present costs the giver the full price, and it is one of each per receiver for good. A
  present never goes on the ground, to someone offline or into a game. It can't be undone:
  `/hcm tokens give` is the remedy for a mistake, and `gifting: false` turns presents off.

### On Bedrock

- The cap is a dyed leather helmet with a vanilla trim, not a player head (Bedrock can't draw head
  textures reliably), so it looks the same on a Bedrock screen. Whether Bedrock draws the trim on
  someone else's helmet is not proven; the orange shows either way.
- **Bedrock's armour bar may show 1 point** while the cap is worn. That is only a picture: the
  server counts 0 armour.
- The trail's particle, `ORANGE_POPLAR_LEAVES`, is mapped by current Geyser. If the leaves don't
  show on a Bedrock screen, update Geyser.
- The orange poplar leaves are new in Paper **26.3**. **On 26.2 the trail is not sold or given:** it
  has no counter tile, "Give a present" doesn't offer it, the website feed leaves it out, and
  `/hcm give prize trail_leaves_2026` answers "That trail can't show on this server yet." One
  already owned stays in the database and shows after the upgrade to 26.3. The collector self-test's
  WARN at startup says why (and an owned trail switched on logs that its particle is missing when
  its owner joins).
- Bedrock shows lore only on a long press, so the year is in the name as well.

### Prizes are safe (every prize, for everyone)

- **Kept when you die.** Every prize stack goes from your drops to what you keep (when
  `keepInventory` is off). A grave plugin such as GravesX builds its grave from the drops, so a
  prize stack is never in a grave and never copied; a last check before the grave plugin takes out
  any prize another plugin put back, with one WARN. A prize bundle holding anything but candy drops
  like any other item. **A prize inside a plain bundle or shulker box is not a prize stack:** it
  drops with its container, into a grave if you have one, and is not protected on the ground. Carry
  collectors loose.
- **On the ground** a dropped prize (not one inside a dropped container) never despawns, burns or
  blows up, and no mob picks it up. **The void can't be saved.** The one exception is a Show Map
  (0.38.2): it is free to get again from My Show, so a dropped one is a plain map and despawns.
- **A dropped collector** can be picked up again only by the player who dropped it, and no hopper
  takes it. Other prizes can still be handed over by dropping them, as before.
- **Taking a worn collector off** by right-clicking with another hat needs room in the bag, or it
  is refused: a collector is never dropped on the ground.
- **Workstations:** a cauldron won't wash a prize ("That's a prize - it stays just as it is."), and
  an anvil, a smithing table, a grindstone or an enchanting table won't change one. Crafting,
  crafters, brewing and villager trades already refused prizes.
- **A placed hat or trophy (0.37.3)** can be broken only by whoever placed it, or an admin
  ("That trophy belongs to <name>."). The same prize goes back into their bag, or their Mailbox
  when the bag is full, never on the ground. Pistons, water, lava, TNT and a wither leave it
  standing. One placed before 0.37.3 doesn't know who placed it, so anyone can still break it (and
  gets it in their bag).
- **A prize packed deep inside bundles (0.37.3)** can't be sold either: a bundle or shulker box
  holding anything more than four containers in, or one that can't be read, counts as a prize.

### Owner knobs (`arcade.collectors`)

| Key | Default | What it does |
|---|---|---|
| `on_sale` | `true` | `false` takes this season's collectors off the counter and out of presents. Owned ones keep working |
| `gifting` | `true` | `false` hides Give a present and refuses presents (from 0.38 every present: looks, golf balls and collectors). Buying for yourself still works, and `/hcm give prize` ignores it |

Both keys are new: the first start of 0.37.1 writes them, with their comment, into your
config.yml. `config_revision` stays 21.

### Giving back a lost prize: `/hcm give prize <id> [player]` (admin)

- Gives a Prize Counter row or a collector, free, to you or the named online player. It works out
  of season and ignores the limits and "you have this", because giving it back is the point. A
  collector's claim is written if it is missing, so a restore never counts twice. Tab completion
  offers the ids.
- The player must be home from every game ("<name> is in a game. Try again when they're back."),
  and an item needs room in their bag: nothing goes on the ground. A +1 Home isn't an item:
  `/hcm homes refresh <player>` gives back the homes they bought. Nor is a golf ball (0.38), an
  unlock kept by its claim: it is refused with "A golf ball is an unlock, not an item: Give a present
  on the Prize Counter's Looks tab gives one." A rented hat or cap goes through `/hcm looks give`.
- **Typed by you for someone else, a collector is a present:** "A gift from <you>" on the cap, and
  the whole moment above. To yourself or from the console it is a plain give-back ("… is yours
  again!"). Each one is logged as `Admin <sender> gave <id> to <player>`.

### If you roll back to 0.37.0

The collectors are hidden (nothing is sold or given), and owned collector trails stop showing until
you upgrade again. Their rows stay in the database, so nothing is lost. Caps already handed out stay
in players' bags, and prizes drop on death again.

### The Candy Apple shower (0.37.1)

Candy apples fall from the sky around each player in an economy world through 31 October 2026,
with a "Trick or treat!". Each player's candy is their own: only they see it, and only they can
pick it up. Finding 31 earns the **Trick-or-Treat Bag 2026**, and the shower switches itself off
after 31 October with nothing to edit.

- **When.** Every hour, at ten past (`clock.time_zone`), for everyone at the same moment. On
  31 October every half hour, at :10 and :40. (Until 0.38.1: every 20 minutes, every 10 on the last
  day, six apples; see the knobs below.) A shower that would start inside the Games' restart hold
  (from 5 minutes before a restart to the end of its minute) is skipped, because candy isn't saved
  and the restart would wipe it: on the shipped 04:00 and 16:00 none is, since no shower starts on
  the hour. A start or a `/hcm reload` partway through a slot waits for the next one.
- **A welcome shower.** On a player's first join of each local day they get a shower of their own
  30 seconds later (if the checks below pass then), so nobody waits up to an hour for the first
  one. A restart can give one more.
- **The show, for that player alone:** "Trick or treat!" on screen, a chime and a high, quiet
  giggle, the candy bar for 3 seconds, and three candy apples falling one every half second, 2-4
  blocks away, mostly in front of them. Witch sparkles follow each one down, it lands with a
  "plop" you can hear from where it is and a puff of green sparkles, and a green sparkle marks it
  every second until it is picked up. Under a roof or a tree the candy pops up from the floor 2-3
  blocks away instead.
- **Where it never goes:** at a player's feet or within reach of a player who doesn't move (so
  standing still collects nothing), behind a wall, in a hole deeper than one step, into lava,
  water, fire, a cactus, a berry bush, powder snow, a cobweb or a portal. An apple with nowhere to
  go is tried again every second for 10 seconds, then dropped: nothing spawns and nothing counts.
- **Who gets one.** Everyone online, checked at each shower in this order; the first that fails is
  the reason `/hcm candy now` prints:
  1. dead or sleeping ("not here");
  2. a spectator;
  3. not in an economy world;
  4. in the Games world;
  5. not in the Overworld: the Nether or the End, even an economy one ("not the Overworld"; 0.38.6);
  6. in a game, a race, a golf round, Falling Floors or the Clubhouse, or on the way back ("in a game");
  7. idle 5 minutes or more ("idle N min");
  8. gliding, or flying more than 2 blocks up; in lava; in water; in a boat or minecart;
  9. 12 of their candies already out (120 on the server).

  **Creative players get the shower,** the count and the bag, but never tokens.
- **Only yours.** Each candy is hidden from everyone else, on Java and on Bedrock, and only its
  owner can pick it up (`admins_see_all` lets admins see it too). Two never merge, no mob or hopper
  takes one, and a portal removes it. It lasts 3 minutes. Candy isn't saved: a restart, a
  `/hcm reload` or a quit removes it, and so does leaving the world or going into a game.
- **Eating one.** A **Candy Apple** gives Speed I or Jump Boost I for 20 seconds, with hearts and
  "Yum! You feel speedy!" (or bouncy). On Java it can be eaten when full. **On Bedrock a full
  player** (on Peaceful that is everyone, always) **eats it by holding it and tapping the ground or
  the air**, one every 1.6 seconds while the tap is held: Bedrock doesn't know a full player may
  eat it. A tap on a chest or a door still opens it. A **Golden Candy Apple** gives a golden
  apple's effects plus Speed II for 30 seconds, sparkles, "GOLDEN!" and a firework in front of
  them. The sparkles go in front of the eater's eyes, and others within 32 blocks see them at the
  eater's head. Candy dropped with Q can be shared and eaten by anyone, but it never counts.
- **Golden ones.** 4 in every 100 apples. Every shower's third apple is golden until the player
  has picked up their first golden one, so a child's first shower always has one. A falling golden
  apple shows "Golden!" above it. Picking one up plays "GOLDEN!" with a firework and pays **5
  tokens, at most 10 a player a local day**, read from the token ledger, so a restart doesn't
  reset it. The cap is apart from the games' 60 a day. "Candy Apples" is its own line in the
  token history and in `/hcm tokens audit` (ledger source `EVENT_CANDY`). Nothing is paid in
  Creative or after the window, but the moment still plays.
- **Counting.** Every shower candy a player picks up counts: a pop, the action bar "Candy apples:
  17 / 31", a yellow bar that fills toward 31 for 5 seconds, and a chime at 10, 20 and 30. **A full
  bag still counts:** standing on your own candy with no room for it counts it, and it is eaten
  on the spot. A golden one counts 1, like a red one. The count is per player and per year
  (`player_counters`, `candy:2026`), so next year starts from 0.
- **The Trick-or-Treat Bag 2026.** An orange bundle with "You found 31 candy apples!",
  "Halloween 2026 collector" and "Yours for good!". It arrives in the player's bag the moment the
  31st is picked up, with a fanfare, a title and a firework. It is a collector: one each, kept on
  death, never despawning, only its owner can pick it up when dropped, and it is not on the
  counter, in a crate or giftable. **It takes only candy apples** ("Only candy goes in this
  bag."). Tapping it while looking at the ground or the air plays a chime, a giggle and witch
  sparkles.
- **A bag that waits.** With no free slot, the player reads "Make room in your bag for your
  Trick-or-Treat Bag!" once, and admins online read "<name>'s bag is full, so their
  Trick-or-Treat Bag is waiting." once a shower. In a game, the Games world or another world
  nothing is said. Either way the bag appears the moment there is room and they are home, and on
  their next join or `/hcm candy`. It is marked as given before it is handed over, so a failed
  write can never give two; a lost one comes back with `/hcm candy bag <player>`.
- **Off by itself.** From midnight going into 1 November no candy falls, every candy out is
  removed, the bars go, and the log says "The Candy Apple shower is over for 2026."
  `/hcm candy now` then answers "The Candy Apple shower is over for this year." A bag still owed
  can be claimed after that, on a join or with `/hcm candy`. Next year, set `from` and `to` to the
  new dates: the year in the count, the names and the bag comes from `from`, so 2027 starts from 0
  with a "2027" bag.
- On their first join of a local day (every join before 0.38.6), while the shower runs, each player reads "✦ Candy apples fall every 60 minutes until
  31 Oct! You've found 17 of 31."

#### Owner knobs (`arcade.events.candy`)

| Key | Default | What it does |
|---|---|---|
| `enabled` | `true` | The shower's switch (after `/hcm reload`). Counts and bags stay. `arcade.enabled: false` stops it too |
| `from`, `to` | `"2026-10-01"`, `"2026-10-31"` | The window: local dates (`clock.time_zone`), both days included. Keep the quotes (a bare date is read too). A date that can't be read, or `from` after `to`, turns the shower off with one WARN. A window over 62 days or across a year still runs, with a WARN |
| `every_minutes` | `60` (0.38.1; `20` before) | A shower this often (10-120), counted from local midnight plus `offset_minutes` |
| `offset_minutes` | `10` | The day's first shower, in minutes after midnight (0 to `every_minutes` - 1) |
| `last_day_every_minutes` | `30` (0.38.1; `10` before) | On the last day (`to`), a shower this often instead (10-120; `0` = as `every_minutes`) |
| `apples_per_shower` | `3` (0.38.1; `6` before) | Candy apples per player per shower (1-12) |
| `golden_percent` | `4` | The chance in 100 that an apple is a Golden Candy Apple (0-100) |
| `golden_tokens` | `5` | Tokens for each Golden Candy Apple picked up (0-20) |
| `daily_token_cap` | `10` | The most tokens a player gets from candy in a local day (0-50) |
| `goal` | `31` | Candy apples to find for the Trick-or-Treat Bag (1-200) |
| `admins_see_all` | `false` | `true`: every `hcm.admin` online sees everyone's candy too, to help a child find hers. Only its owner can pick it up, and the sounds and sparkles stay theirs |

Every key is new: the first start of 0.37.1 writes them, with their comment, into your
config.yml, after `collectors:`. A number out of its range is brought into it, with one WARN.
`config_revision` stays 21, and `/hcm config reset arcade.events.candy` puts the section back.

**Gentler from 0.38.1** (the owner's "you can tune back the candy apples"): config revision 23 moves
`every_minutes` 20 → 60, `last_day_every_minutes` 10 → 30 and `apples_per_shower` 6 → 3 wherever
they still hold what 0.37.1-0.38.0 shipped. An owner who changed one keeps theirs, with one WARN
naming the new default ([Upgrading to 0.38.1](#upgrading-to-0381-revision-23)).

#### Commands

| Command | Who | What |
|---|---|---|
| `/hcm candy` | `hcm.arcade.use` (everyone) | "You've found 17 candy apples. 14 more for the Trick-or-Treat Bag! Next shower at 7:10 PM." A bag that is waiting is tried again |
| `/hcm candy now [player]` | admin | A shower now for everyone online, or the named player: one line each, "showered" or the reason they were skipped. Refused outside the window or while switched off |
| `/hcm candy status` | admin | On or off; the window and its zone; the next shower (and one a restart skips); the candy out; each online player's count, candy out, idle minutes and bag; and "Pumpkin Cap on sale until 23:59 on 31 Oct (America/Chicago)" |
| `/hcm candy clear` | admin | Removes every candy out. Nothing is counted |
| `/hcm candy bag <player>` | admin | Gives a Trick-or-Treat Bag back, free (room needed, home from every game), and marks it given. Logged as `Admin <you> gave a Trick-or-Treat Bag 2026 to <player>` |
| `/hcm candy add <player> <n>` | admin | Adds 1-200 to a player's count, then checks for the bag: the way to test the bag without finding 31. Logged as `Admin <you> added <n> candy apples for <player>` |

Inside a world game `/hcm candy` is refused, like every `/hcm` command except play, leave, games
and help.

---

## Thanksgiving 2026 (0.38.6)

0.38.6 brings six Thanksgiving things in one update, all built so the youngest player needs no reading:
every cue is a tap, a sound, a title, a firework or a bar that fills, and every reward is per player, never
first-only. The nephews get the same prizes she does, never more.

| What | When (local dates, `clock.time_zone`) | Where |
|---|---|---|
| [The Harvest Basket](#the-harvest-basket) | From the update to 29 Nov 2026 | Treats fall around each player |
| [Catch the Turkey](#catch-the-turkey) | 22 to 29 Nov 2026 | A big turkey of your own in front of you |
| [The Family Feast](#the-family-feast) | 22 to 29 Nov 2026 | The Feast Pot at home; the tables in the Clubhouse |
| [Feast Week at Crate](#feast-week-at-crate) | 22 to 30 Nov, every year | Crate's food prices |
| [The show colours](#thanksgiving-show-colours) | 22 to 30 Nov, every year | The long firework shows |
| [The Turkey Hat and the Pilgrim Hat](#the-turkey-hat-and-the-pilgrim-hat) | November 2026 | The Looks tab; the basket |
| [The Turkey Mini 2026](#the-holiday-collection-and-the-turkey-mini-2026) | 22 to 29 Nov 2026 | The Feast and the turkey |

**Overworld only.** The basket and the turkey come only to a player in the Overworld of an economy world,
never the Nether or the End (the Nether worlds are economy worlds now, and treats through a Nether roof or a
turkey by lava are no place for a child). Since 0.38.6 the Candy Apple shower is Overworld only too. None of
them ever comes in the Games world, a game, a race or the Clubhouse, or to anyone idle 5 minutes or more.

**Your own rows win.** The update adds the Thanksgiving show window, Feast Week, Crate's foods and the
Holiday Collection to your config.yml (revision 26). A row whose id you already have is kept exactly as you
wrote it, with one INFO line if it differs from ours; nothing of yours is ever replaced or warned about.

### The Harvest Basket

The Candy Apple shower's twin for November. **Three times a day at random times** (0.48.1; new times every day,
never from 2 to 8 in the morning; before that, once an hour at :40 and every half hour on 29 Nov) each
player hears a chime and a bell and sees "Harvest time!" / "Treats are falling!". Three treats fall in front
of them with orange dust: **Cornbread 2026**, **Pumpkin Pie 2026** and **Baked Potato 2026**. Only you see
and pick up your own. A bar, `Harvest Basket 17 / 26`, fills as you collect.

- **A welcome shower** 30 seconds after your first join of a day, and the "treats fall every ..." chat line
  on that first join only (candy now does the same).
- **The Golden Pie.** Every shower's third treat is a Golden Pie, with gold dust and a glint, until you
  have picked up your first. Then 4 in 100 are. Picking one up plays "GOLDEN!" with a firework and pays
  **3 tokens, at most 6 a player a local day** (ledger source `EVENT_HARVEST`, "Harvest Basket"). Nothing is
  paid in Creative, but the moment still plays.
- **The Pilgrim Hat 2026** at 26 treats: a black cap with a gold band, kept for good, shown in My Looks,
  with a firework and "Pilgrim Hat! / Yours to keep!". The mark is written before the hat is handed over.
  With no room in the bag, or while in a game, it waits and is tried again every second. A lost one comes
  back with `/hcm harvest hat <player>` or `/hcm give prize cap_pilgrim_2026 <player>`.
- **Eating one** gives a short warm boost; a Golden Pie gives Speed and Absorption. **On Bedrock a full
  player eats any treat by holding it and tapping**, the Golden Pie included. A tap on the Feast Pot never
  eats a treat: it puts the treat in the pot.
- **Nothing can be placed, planted or sold.** The treats are tagged prizes made from bread, pumpkin pie
  and baked potato (no pumpkin, carrot, potato or wheat), so crafting, furnaces, villagers and Crate refuse
  them. A treat on the ground despawns like candy; one carried is kept on death.
- Counts are per player per year (`harvest:2026`, `harvest:2026:golden_seen`, `harvest:2026:hat`). An
  account move keeps the larger count and the hat mark. Live treats are never saved.
- **Off by itself** after 29 Nov ("The Harvest Basket is over for 2026."). Each shower keeps its own caps
  if you ever make the candy and basket windows overlap.
- **If her Golden Pie shows no glint on Bedrock,** change `HarvestItems.GOLDEN_MATERIAL` to
  `GOLDEN_CARROT` in a later build; the tap rule follows it.

### Catch the Turkey

**Six times a day at random times** (0.44.0: new times every day, the same for everyone, spread over the
day but **never from 2 to 8 in the morning**; three minutes each), **every player gets their own big
turkey** 4 to 6 blocks in front of them, in sight, on dry ground with no lava or fire beside it. It gobbles, the title says
"Gobble gobble! / Catch the turkey!", and sparkles hover over it.

- **A tap catches it,** Java or Bedrock, as a hit or a use, empty hand or any item. Everyone who catches a
  turkey in a run gets the same prize, once that run: a firework, "You caught the turkey!", a level-up
  chime, a **Turkey Feather 2026** (into a free slot; skipped quietly with none) and **3 tokens** (Survival
  and Adventure only, at most 6 a day; ledger source `EVENT_TURKEY`). If her uncles tap hers first she can
  still catch it: **it never runs away and stays until the run ends**. Tapping again only clucks.
- **The Turkey Mini 2026** (a turkey; 0.44.0: Catch the Turkey's own Mini, the Feast's is the Cooked
  Turkey): **for sure on the last three days** (27-29 Nov, `catch_up_last_days`) to anyone who catches a
  turkey and doesn't have it yet (the owner: "Just make sure Lilah gets a turkey"); before them a 5 in 100
  chance per catch (`mini_chance_percent`). **At most one per player** for the season, while the Mini's window is open and under its cap. A catch with a full bag
  doesn't roll, so the chance is kept for a later catch and no Mini is ever dropped on the ground.
- **No welcome turkey** since 0.44.0 (the owner: "a special event so not every single time someone logs
  in"); `welcome: true` brings back one of your own 90 seconds after your first join of the day, counted
  only for its owner and never twice in a day. Each catch is saved before the prize, so nothing pays twice.
- **A catch-up turkey** (0.44.0, the owner: "I worry because I am limiting Lilah to only an hour a day ...
  that she would miss out ... within the last 3 days"): **on the event's last three days** (27-29 Nov),
  anyone who has played **10 minutes** that day without catching a turkey gets **one of their own**, once a
  day, wherever they are (home or the Hub). Same prize as a run; it counts for the Mini's chance like any
  catch. `catch_up: false` turns it off; `catch_up_minutes` sets the wait (1-60), `catch_up_last_days` the
  days (0 = every day).
- **In the Hub too** (0.44.0): see [The Hub](#the-hub-0440). A run's start tells everyone "Gobble gobble!
  Turkeys are out" with a **[Go to the Hub]** link.
- **Nothing can hurt or misuse it:** no damage, leads, breeding, eggs, riding, name tags, mobs going after
  it, portals or teleports. It is never saved; leftovers are removed at start and when a chunk loads. At the
  end of the run it waddles home with a poof.
- Runs inside the Games' restart hold are skipped. A welcome turkey that would start inside the hold, or
  still be running at the restart, waits: it comes after the restart, when she is back. Before 22 Nov (or
  with the switch off), `/hcm turkey now` is a **test run**: you get the turkey and the catch moment, but no
  claim, feather, tokens or welcome mark.

### The Family Feast

The family fills a feast table together. Food goes in at the **Feast Pot**, one block an admin picks in the
home world (`/hcm feast pot`). The tables in the Clubhouse show the progress.

- **The Clubhouse's pot (0.44.0):** inside the Clubhouse your own things (your food too) wait at home: the
  Games world keeps its own inventory. So **a tap on the pot on the Clubhouse's feast table shows the
  family's total and one big button, "Take me to the Feast Pot"**: the visit ends, your things come back,
  and you arrive right beside the home pot, facing it, ready to put food in. Before and after the Feast's
  dates the Clubhouse pot only bubbles. In an owner-built room (or one with its feast spot moved) it stands
  one place on from the end of the plates' first row. (0.42.0 tried to take food from home through this
  pot; on a server whose Games world has its own inventory, as it must, it found none.)

- **At the home pot:** a floating "Feast Pot" name and slow sparkles. **A tap holding food puts in one item**,
  with a munch and a chime that rises as the table fills, and a 5-second family bar. **A sneak-tap** (Java
  only) puts in the stack, up to 40 points a player a local day. On Bedrock every tap puts in one item, even
  crouched: on a tablet crouch stays on by itself, and she shouldn't lose a stack of pies to it. An
  empty-hand tap shows the bar. Points: bread, baked potato, cookie, apple, carrot, cooked fish and melon 1;
  cooked meat, stews, beetroot soup and golden carrot 2; pumpkin pie and rabbit stew 3; cake 6. **Her
  Harvest Basket treats are welcome** at their normal points. Candy, prizes, kit items and other named items
  get a soft low note and stay in the hand. Creative counts.
- **The pot can't be broken** while the Feast is open (an admin sneaking can), blown up, pushed or burnt.
- **In the Clubhouse:** the Great Hall's two banquet tables either side of the runner (0.40.0), and the
  Feast Pot on the 3 x 3 table south of them (0.44.0: its button takes you to the real one). Twenty plates
  fill with food as the total grows, and a line reads `Family Feast 137 / 150` with a bar.
- **When the table is full** (150 points): every helper is paid **20 tokens once** (ledger source
  `EVENT_FEAST`, paid even when offline), each helper who is home gets **one Cooked Turkey 2026** Mini and their
  own moment ("The Feast is ready! / Thank you, everyone!", a firework), everyone online reads
  "Thankful for: Dad, Sam, Lee and Lily!" in the order of their first gifts, and a 30-second show goes up
  over the pot. One loaf counts the same as a stack of pies. **The Mini goes straight into the bag,
  never on the ground:** a helper with a full bag gets it the second a slot is free (inside the window). If
  one ever fails to arrive (the log says "could not get their cooked_turkey_2026"), `/hcm mini give
  cooked_turkey_2026 <player>` gives it back, inside its window.
- **A helper who missed it** (offline, or in a game) gets the same Mini and their own moment the
  first time they are home inside the window; in the Clubhouse the room's ceremony plays when a helper who
  hasn't seen it walks in. Late helpers (after the fill, until 29 Nov) are paid at once. **Outside the
  window nothing is given**, so a helper who first comes back after 29 Nov gets their 20 tokens (paid at the
  fill) but no Turkey Mini.
- "Nothing here moves a token" stays true of the Clubhouse: the arcade pays, never the room.
- **Try it on a test edition first** (below): `edition: "test"` keeps its points, markers and pay apart
  from the real one, mints no Turkey Mini, and `/hcm feast reset confirm` clears it. The reset is refused
  for a year edition once its table has filled or anyone has been paid or given a Turkey Mini, so the real
  Feast never gives anything twice.

### Feast Week at Crate

From 22 to 30 Nov every year, bread, baked potatoes, cooked chicken, carrots and pumpkins cost about 4% less
at Crate, with the headline "Feast week! Food for the family table costs a little less." Crate now sells
**pumpkin, carrot, potato, bread, baked potato and cooked chicken** for good (added after wheat). Pumpkin
is priced below wheat. Bread ($0.50-$1.90) always sells for less than three wheat cost, and a baked potato
($0.10-$0.19) for less than a potato, whatever the stock and the mood, so cooking to sell at Crate never
pays. Buying them ready-made is the bargain. Remove the rows to stop Crate trading them.

At start, a season naming an item Crate doesn't sell logs one WARN listing those items: with your new
seasons it names blue_dye, egg, emerald, firework_rocket, green_dye, melon_slice, red_dye, sugar and
sweet_berries. Those parts of the seasons do nothing until Crate sells the item.

### Thanksgiving show colours

From 22 to 30 Nov every year, every long show (Grand, Mega, Super, Ultra, Ultimate) comes in orange, brown,
gold and red with yellow fades, mixed with large balls ("Thanksgiving Mega Firework Show!"). The 3-second
show and Party Time don't change. The dates are MM-DD, so they cover Thanksgiving every year.

### The Turkey Hat and the Pilgrim Hat

| Collector | Price | On sale | What it is |
|---|---|---|---|
| **Turkey Hat 2026** (`cap_turkey_2026`) | 250 tokens | 1 to 30 Nov 2026 | A brown leather cap with a red stripe, on the Looks tab, "Thanksgiving 2026 collector". Can be given as a present; on Bedrock the brown is the whole look |
| **Pilgrim Hat 2026** (`cap_pilgrim_2026`) | earned only | never | A black cap with a gold band, from 26 Harvest Basket treats. Never on sale, never a crate prize, never a present |

Both are collectors (one each, kept for good). An earned collector gets no tile and can't be bought.
`/hcm give prize cap_pilgrim_2026 <player>` gives a lost one back. Ids starting `harvest_` or
`turkey_feather_` are reserved, like `candy_`.

### The Holiday Collection and the Turkey Mini 2026

A new Mini series, **Holiday Collection** (EPIC), for Minis you can only earn at their holiday. Its Minis
are the **Turkey Mini 2026** (a turkey: Catch the Turkey's) and, since 0.44.0, the **Cooked Turkey 2026**
(the Family Feast's), cap 20 each, **one of each per player at most**.

- A Mini with `event_only: true` is **never in a random draw**: not in Card Packs (`tag: ''` included), not
  the Arcade Crate's `card` reward (`tag: '*'` included), not the Rare Card, not wild drops or the wild hunt.
  It has no Cards, so the Printer, the Binder and trade-in never see one, and the Card Binder counts only
  Minis that have Cards. Only event code mints it, one Standard copy each, so her copy is as good as
  anyone's, and never onto the ground: a full bag waits for a free slot. `/hcm mini give <id> <player>` is
  the one admin way, to give back a Mini an event owed but couldn't mint: it gives one Standard copy only
  inside the window, under the cap and into an empty slot, and the log names the admin.
- Only between `earn_from` and `earn_to` (both days included, `clock.time_zone`). After `earn_to` it is
  **closed for good**; copies already owned keep working and can be traded. The Museum shows "Earn: 22 Nov -
  29 Nov 2026", then "Closed". The cap still counts.
- The Cooked Turkey 2026 comes from the Family Feast (one per helper); the Turkey Mini 2026 now and then from
  Catch the Turkey (one per player at most). At the cap, extras simply stop. (Before 0.44.0 the Turkey Mini
  was both events' Mini.)

**Your commented-out Holiday Collection block.** The update added the Turkey Mini 2026 to a live "Holiday
Collection" series in your config.yml (or, if you already had that series live, to it), so it is earnable
now. To add it, the update re-saves config.yml, which keeps comments only on keys, not inside lists: **if
your commented-out block sat between two series it is gone from config.yml**; if it was the last thing in
the list it is still there, just above `grades:`. Either way your copy is in
`backups/config-<stamp>-pre-migration.yml` (the start log's "Config backup (pre-migration): ..." line names
it). Take the rows from there (or from where it now sits), **leave out the Turkey Mini 2026 row** (it would
be a duplicate), and add each of the others to the live Holiday Collection's `entries:` only when it has its
head Value and its event exists in the plugin.

### Owner knobs

| Section and key | Default | What it does |
|---|---|---|
| `arcade.events.harvest.enabled` | `true` | The Harvest Basket's switch (after `/hcm reload`). Counts and hats stay |
| `arcade.events.harvest.from`, `to` | `"2026-11-01"`, `"2026-11-29"` | Its window, both days included. A missing `from` reads 1 Nov |
| `arcade.events.harvest.random_a_day` | `3` | 0.48.1: this many showers a day at random times (0-24), in place of the clock below. `0`: by the clock |
| `arcade.events.harvest.every_minutes`, `offset_minutes`, `last_day_every_minutes` | `60`, `40`, `30` | How often it falls by the clock, as candy's (only while `random_a_day` is 0) |
| `arcade.events.harvest.apples_per_shower`, `golden_percent` | `3`, `4` | Treats per shower, and the chance in 100 of a Golden Pie |
| `arcade.events.harvest.golden_tokens`, `daily_token_cap` | `3`, `6` | Tokens per Golden Pie, and the most a day |
| `arcade.events.harvest.goal` | `26` | Treats for the Pilgrim Hat |
| `arcade.events.harvest.admins_see_all` | `false` | `true`: admins see everyone's treats too, to help a child find hers |
| `arcade.events.turkey.enabled`, `from`, `to` | `true`, `"2026-11-22"`, `"2026-11-29"` | Catch the Turkey's switch and window |
| `arcade.events.turkey.every_minutes`, `offset_minutes`, `run_minutes` | `240`, `50`, `3` | 1440 / every_minutes runs a day (six), three minutes each; with `random_times: false`, at 00:50, 04:50 ... 20:50 |
| `arcade.events.turkey.random_times` | `true` | 0.44.0: the runs at random times (new each day, the same for everyone) |
| `arcade.events.turkey.quiet_from_hour`, `quiet_to_hour` | `2`, `8` | 0.44.0: no run from 2 to 8 in the morning (the same hour: none) |
| `arcade.events.turkey.welcome` | `false` | `true`: a turkey of your own 90 s after your first join of the day |
| `arcade.events.turkey.hub_stampede`, `hub_stampede_minutes`, `hub_stampede_radius` | `100`, `10`, `80` | 0.44.0: turkeys let loose in the Hub at each run, everyone's to catch (0 = none) |
| `arcade.events.turkey.catch_up`, `catch_up_minutes`, `catch_up_last_days` | `true`, `10`, `3` | 0.44.0: on the last 3 days, a turkey of your own after 10 minutes' play, once a day, if you haven't caught one that day |
| `arcade.events.turkey.scale` | `2.0` | How big the turkey is (1.0-3.0) |
| `arcade.events.turkey.tokens`, `daily_token_cap` | `3`, `6` | Tokens per catch (once a run), and the most a day |
| `arcade.events.turkey.feather` | `true` | A Turkey Feather 2026 with each catch |
| `arcade.events.turkey.mini_chance_percent` | `5` | The chance in 100 a catch also gives a Turkey Mini (one extra a player, at most) |
| `arcade.events.feast.enabled`, `from`, `to` | `true`, `"2026-11-22"`, `"2026-11-29"` | The Family Feast's switch and window |
| `arcade.events.feast.edition` | `"2026"` | The edition its points, markers and pay are kept under. `"test"` to try it, then back to `"2026"` |
| `arcade.events.feast.goal` | `150` | Points to fill the tables (10-2000) |
| `arcade.events.feast.daily_points_per_player` | `40` | The most one player adds in a local day (0 = no limit) |
| `arcade.events.feast.tokens` | `20` | Tokens for every helper when it is full, once each |
| `arcade.events.feast.creative_helpers_paid` | `true` | `false`: a helper who only gave in Creative is not paid (the moment is everyone's either way) |

The three sections are new: the first start of 0.38.6 writes them, with their comments, into your
config.yml. `/hcm config reset arcade.events.harvest` (or `turkey`, `feast`) puts one back.

### Commands

| Command | Who | What |
|---|---|---|
| `/hcm harvest` | everyone | Your treats, your Pilgrim Hat and the next shower |
| `/hcm harvest now [player]` | admin | A shower now; one line each, "showered" or why not |
| `/hcm harvest status` / `clear` | admin | Window, next shower, treats out and each player's count / remove every treat out |
| `/hcm harvest hat <player>` | admin | Give the Pilgrim Hat back, free, and mark it |
| `/hcm harvest add <player> <n>` | admin | Add to a count, then check for the hat (test it on your own account, never hers) |
| `/hcm turkey` | everyone | The next turkey, and how many you caught today |
| `/hcm turkey now [player]` | admin | A run now (a test run outside the window: no claim, feather, tokens or welcome mark) |
| `/hcm turkey status` / `clear` | admin | Live turkeys, runs, seconds left, catchers / remove every turkey |
| `/hcm feast` | everyone | The table's progress and your gifts |
| `/hcm feast pot` / `pot clear` | admin | Make the block you look at (within 5 blocks, Overworld economy world) the Feast Pot / forget it |
| `/hcm feast status` | admin | Total and goal, helpers, done and shown, the pot ("pot: missing" if the block changed), the edition |
| `/hcm feast test` | admin | Play the home ceremony at the pot, and the room's if you are in the Clubhouse. No markers, no pay |
| `/hcm feast reset confirm` | admin | Delete everything of the configured edition. Refused for a year edition once it has filled |
| `/hcm games clubhouse feast` | admin | An owner-built room's feast table: stand on it facing across it (ten plates to your right, ten ahead) |

### Owner flags

- **Thanksgiving moves.** The show window and Feast Week are MM-DD and repeat every year; 22-30 Nov covers
  Thanksgiving in every year. The basket, the turkey, the Feast and the Turkey Mini are dated 2026: next
  year needs new dates (and a new edition, a new Mini row).
- **Crate keeps the six foods for good.** Remove their `market.catalog` rows to stop.
- **Feast Week is small on purpose:** the plugin caps every predictable season at 4.5%.
- **Creative gifts count** at the Feast Pot, under the same daily cap, and `creative_helpers_paid: true`
  pays a Creative helper too. Set it to `false` to keep "Creative earns no tokens".
- **The feast tables stay in the Clubhouse all year** as furniture (the room's plan has no dates). Only the
  food on them is seasonal.
- **Test on your own account and a "test" Feast edition,** so her real Thanksgiving moments are still
  waiting for her.

### If you roll back to 0.38.5

The jar alone; 0.38.6 changes no schema. 0.38.5 reads `config_revision: 26`, runs nothing and logs one WARN.
It ignores the `harvest`, `turkey` and `feast` sections and the new ledger source names. The show window,
Feast Week and Crate's six foods keep working (they are plain rows); remove the catalog rows by hand to stop
Crate trading them. The Holiday Collection's `event_only`, `earn_from` and `earn_to` are not read by 0.38.5,
so **the Turkey Mini 2026 becomes an ordinary EPIC Mini there, in Card Packs, the crate's card reward and
the Rare Card** (it has no tags, so not in the wild), and Cards of it can be printed. Keep a rollback short;
don't delete the row while anyone owns one. **For a rollback longer than an evening,** first set the
`turkey_mini_2026` row's `cap:` to the number already minted (the Museum shows it; `0` before 22 Nov):
0.38.5 then treats it as minted out and leaves it out of packs, the crate's card reward and the Rare Card.
Put `cap: 20` back after upgrading again. **Don't edit Minis in the Admin Studio while on 0.38.5:** it
rewrites `minis.series` without `event_only`, `earn_from` and `earn_to`. If you did, put
`event_only: true`, `earn_from: "2026-11-22"` and `earn_to: "2026-11-29"` back on the `turkey_mini_2026`
row before upgrading, because the upgrade won't (revision 26 has already run), and the Turkey Mini would
stay an ordinary pack Mini for good. The Turkey and Pilgrim Hats stay as items but drop
out of My Looks until the upgrade. Live treats and turkeys were never saved; basket treats in bags stay
tagged prizes (still unplaceable), but a dropped one doesn't despawn in 0.38.5. The Clubhouse converges back
to its 0.38.5 plan at its first start, and the plates are swept. Feast points, rewards and markers stay in
the database, unused; the Feast Pot is an ordinary block. Upgrading again runs no step twice.

---

## Games (0.35)

Games to play for tokens, next to the Crates and the Scratch Ticket: five **games of chance**,
eight free **arcade cabinets** (little video games in a menu), and **time trials** and **mini
golf** in a world of their own. All of it sits behind **`games.enabled: false`**, so installing
the jar changes nothing until you set `games.enabled: true` and run `/hcm reload`. DESIGN §3.12
says how it is built; [`docs/how-it-works.md`](docs/how-it-works.md) is the players' version.

**The events batch** adds things to do together and a weekly goal, on the same house rules:
**warm-ups** before a timed run (on as shipped: `games.trials.warmup_seconds: 180`), **Race with
friends** (party races on any time-trial course but a Dropper) and **golf together** (with a hole
clock: 2:00, longer on Golf of the Week's long holes), the **Weekly Cup** (on as shipped, on Fresh parkour, Sky Rings, Ice Boat and Dropper
courses), **the Dropper** (two Fresh Courses, on inside `games.fresh`, which itself ships off), and
two that ship off: **Race Night** and **Falling Floors**. See [Time trials](#time-trials), [The
Weekly Cup](#the-weekly-cup), [Mini golf](#mini-golf), [The Dropper](#the-dropper), [Falling
Floors](#falling-floors) and [Race Night](#race-night); `docs/games-guide.md` is the players' and the
web developer's version.

**Course Variety (0.36)** changed two of the Fresh Courses, and nothing a builder made by hand:
**Adventure Golf** (Golf of the Week and Tiny Golf: eleven new hole shapes, a weekly variety quota,
sand that slows the ball, ponds and a creek in play on Medium and Hard holes only, trees, hills and
tee signs that name each hole's feature) and the Ice Boat's first **Mountain Run** (a short downhill
spiral round the viewing stand). The same release moved every Games place out of sight of the others
and added a built-in void world (see "Where they are" in [Fresh Courses](#fresh-courses)). 0.37
replaces both of those courses again (below).

**Golf v4 and Mountain Run v2 (0.37)** answer the owner's first ride on 0.36. **Golf of the Week**
has real hole lengths, par 2 to par 5 (8 to 52 blocks), so every club has a job: Drive off the tee,
Swing or Chip to lay up short of a corner pond, Putt and Tap on the green. Par is what a first-time
player usually takes, so a course is about par 30-31, and Golf of the Week and Classic Golf get bigger
areas (128 x 16 x 224 a half, at x 8768). Tiny Golf stays short and dry for the youngest. The Ice
Boat's **Mountain Run v2** is a real mountain (480 x 176 x 640 a half, north of everything at z 2880):
a 2-3 minute run from the summit down to a viewing stand at the bottom, as the **Winding Road** (a
fast, flowing road for racing, which Race Night always races) or the **Slalom** (back and forth
through red and blue gates), chosen each week or set in config (`style`). The moved areas need nothing
typed: config revision 21 gives each its new spot, and the old areas empty themselves. Ice Boat still
ships off: preview and ride it first. See [Golf v4](#golf-v4), [Ice Boat: the Mountain
Run](#ice-boat-the-mountain-run) and "When an update moves or grows an area" in [Fresh
Courses](#fresh-courses).

**The token balance (0.37)** pays the skill games about **a token a minute of first-time play**, the
same rate as the quests: a course's first finish of the week 10 to 25, a cabinet's daily goal and
each medal 5, today's pick 5, the Weekly Cup 10 to enter with a 20 top-up, Race Night 20/12/8, and
the day's cap on all skill games 60 (it was 6). Games of chance, quests, achievements and prices are
unchanged; the Scratch Ticket comes into the 85-95 band. Config revision 20 moves every value you
haven't changed. See [The token balance (0.37)](#the-token-balance-037).

**The Mountain Run, wider and downhill (0.37.1)** answers the owner's ride on 0.37.0 ("the track is
just so skinny", "it wasn't really downhill"). The **Winding Road** is 18 blocks wide on Easy, 15 on
Medium and 14 on Hard (it was 9 / 7 / 7), the same width at every drop, bend and checkpoint; the
Slalom keeps its 15 / 13 / 11. Every run falls further, with more of the drops along the long rows.
In the release soak (300 plans a style and tier; 0.37.0's code in brackets) a Medium road falls a
median 47 blocks in 30 drops, 18 of them Big Drops (36 in 25 with 12 big; the owner's ride fell 35),
Easy 33 (22), Hard 50 (45), and the Slalom 20 / 27 / 31 on Easy / Medium / Hard (10 / 18 / 22).
Three times the fall doesn't fit at the same length, so 0.37.1 measures how far boats really jump,
for 0.38 to use (`/hcm games boat flights`). Snow replaces the sand on the run-offs, the drifts to
steer round and the stop after the finish; Medium keeps at most one boost strip of blue ice; the
wall arrows point the way you are going; the forest's trees have round tops; and a landing kicks up
a little snow. A crash late in the stretch after a Big Drop can send you back up to about 66 blocks
(it was 60). Ice Boat still ships off: preview and ride it first. 0.37.1 also brings **Halloween 2026
Step 1**: the Pumpkin Cap 2026 and Autumn Leaves 2026 collectors, Give a present, and prizes kept
safe for everyone. See [Ice Boat: the Mountain Run](#ice-boat-the-mountain-run) and [Halloween
2026](#halloween-2026-0371-0372).

### What players get

- **The Games screen:** `/hcm play`, or the Arcade hub's **Play** row. Tabs for All, **Luck**
  (games of chance, plus links to the Scratch Ticket and each crate), **Cabinets**, **Courses**,
  **Golf** and **Together** (Race Night and Falling Floors; it shows only while one of them is
  open). The bottom row has Today's pick (46), High scores (47), Take a break (48) and How
  the games work (50). A closed game shows no tile at all.
- **`/hcm play <game>`** opens one game, rules first. **`/hcm play <course>`** from chat or a join
  sign skips the course screen and starts a time trial (after the warm-up choice while warm-ups are
  on; its tile on the Games screen opens the course screen first); a golf course always opens its
  course screen. `/hcm play blackjack` opens Twenty-One.
- **The hub's rows** (0.38.3; the owner: "a quick reorganization of the Arcade now that we have
  added all the stuff its a bit out of place"): the **Wallet** and the wild-Mini tracker on top;
  **Play** (the second row, only while the games are on): All games, Today's pick, Courses, Mini
  golf, Cabinets, **Together** (while Race Night or Falling Floors is open), **The Clubhouse - 2
  here** (while it's open; a click goes in) and **High scores**; then the Prize Counter's tabs;
  **Luck**: the crates, the Scratch Ticket, **Card Packs**, **Games of luck** (the Games screen's
  Luck tab) and **Take a break**; **You**: Quests, Achievements, **My Looks**, How It Works, and
  **Give a present** while one can be given. The crates and the Scratch Ticket follow Take a break
  as before: a player on a break sees the "Taking a break" tile in their place, and one without
  `hcm.games.chance` sees none of them (and no Games of luck). Take a break and Card Packs show with
  the games off too. **Courses** lights only while there is a course to play (an open course, or
  Fresh Courses), and **Mini golf** while Mini golf or Fresh Courses (its set is on the Golf tab too)
  is open; a kind with nothing open is a grey "closed" tile. With the games off, the Play row
  is border and the rest is the same.
- **Today's pick:** one skill game or course a day, the same for everyone, changing at local
  midnight. Its first finish of the day pays `games.featured_bonus`. A game of chance is never
  the pick. An admin who pins `trials` or `golf` makes every course of that game the pick.
- **High scores:** your best on a board, then its top ten with their names. Only the website
  feed leaves names out.
- **Take a break:** the Wallet's blue bed (slot 51), the hub's Luck row, the Games screen, or
  `/hcm play break`. A player sets their own daily limit on the tokens they put into games of
  chance, or pauses them for 1, 7 or 30 days. It works while the games are off, and it also
  covers Crates, Scratch Tickets and Card Packs bought with tokens.
- **Invites:** Connect Four and Tic-Tac-Toe can be played against a friend, and Coin Flip is
  always two players. Every invite opens a **Play?** screen (below); Java players can also click
  **[Accept]** in chat, and anyone can type `/hcm play accept` (or `deny`). Friend-game invites
  are on until a player turns them off; Coin Flip invites are off until the player turns them on,
  on the Take a break screen.
- **The Play? screen (0.38.4).** Every invite (a party race, golf together, Coin Flip, Connect Four or Tic-Tac-Toe against a friend, a ride along, a race challenge) opens a small
  **Play?** screen on the player it is for: **✗ Not now** on the left (slot 11), the asker's tile in
  the middle (13: "<name> invites you: Party race", with what it is and the seconds left ticking in
  its lore), **✓ Yes** on the right (15), the same places as every confirm screen and the Trade?
  screen. It opens only when nothing else is open (so it never closes a chest), the cursor is empty
  (so nothing is dropped) and the player isn't in a world game, unless they are hanging out in the
  Clubhouse, where party and ride invites reach them anyway. If it can't open right then, the chat
  line stays and the screen is tried again each second until it has opened once; after that it is
  never opened again for that invite (Esc is not an answer: the invite waits in chat until it runs
  out). It closes itself when the invite runs out, is called off, or is answered another way (a
  Java click on [Accept]/[Deny], `/hcm play accept|deny`, the Games screen's glowing book). Java
  keeps the clickable [Accept] [Deny] in chat as well; Bedrock keeps the typed line as the fallback.
  A yes on Coin Flip opens its own Confirm screen over the Play? screen (the second ✓ is what moves
  tokens, as before). The daughter's way to say yes: she can't click chat or type.
- **`[Arcade]` join signs:** an admin writes `[Arcade]` on line 1 and a game or course id on
  line 2. A tick later the sign reads **[Arcade] / the game's name / Click to play** and is
  waxed. A click opens the game through the same checks as `/hcm play`. Anyone else who writes
  `[Arcade]` loses that line, even while the games are off, so nobody can make an
  official-looking sign.

### House rules

- **Tokens only.** No game takes or pays dollars, items that can be sold, Cards or Minis. The one
  thing a world game hands you is its kit, and the kit never leaves the game.
- **Every game of chance gives back less than it takes.** Each is worked out, stake by stake, to
  give back between 85 and 95 of every 100 tokens put in, over lots of plays. Config picks the
  target (`rtp`, shipped 90); the 85-95 band is locked in code. A stake that can't land inside it
  is dropped with one WARN, and a game with no stake left stays closed.
- **The odds are shown before you play, from the same numbers the game plays with.** The screen
  says "gives back about 89 of every 100 tokens" (the engine's own number, floored: never the
  config's 90), what each result pays and how often, your plays left and today's tokens.
  `/hcm arcade odds`, the How It Works page and `/api/arcade` read the same engine.
- **Decided first, then shown.** The tokens in, the result and the tokens back are saved in one
  step before any animation. Closing the screen early just prints the result.
- **No near misses, nothing dressed up.** Reels and the Wheel show exactly what was drawn, and a
  spinning frame never shows a paying line. After a loss the screen says "No win this time.":
  no teasing line, no play-again button, no win sound. Getting some tokens back is never called
  a win, and getting exactly your tokens back reads "Your 10 back". A win gets a private title at
  most: no fireworks, no shout.
- **Daily limits.** Each game of chance has its own plays a day (`daily_limit`), and
  `games.chance_daily_tokens` (100) caps the tokens a player puts into all of them in a day. The
  lowest of that, the player's own limit and an admin's limit applies.
- **A cooldown.** Two plays of a game of chance are at least `games.click_cooldown_ms` apart
  (600 ms, never under 250). A click that comes sooner does nothing, silently.
- **Take a break leans the careful way.** A lower limit starts now. A higher one, or none, waits
  `games.break.raise_delay_days` (7) and then starts at midnight. A pause can be made longer,
  never shorter. A parent or admin can set a limit or pause the player can't lift. If the
  settings can't be read, games of chance stay closed.
- **Finished fairly after a crash.** A card game left open (a quit, a restart, or 10 minutes
  untouched) is finished for the player by a fixed rule: Twenty-One stands, and Higher or Lower
  cashes out (a run with no guess yet takes the likelier side first). The player is told on their
  next join. A round is never paid twice, and a round whose game can't finish it gives the
  tokens back.
- **Nothing rewards playing a game of chance:** no quest, achievement, featured bonus or skill
  reward. Skill games pay capped rewards (about a token a minute of first-time play), and scores
  always count.
- **A game that breaks switches itself off** ("That game is taking a break. Try another one!")
  until `/hcm reload`. Its screens close, its world sessions end and its open rounds are
  finished. The rest of the plugin carries on.

### The token balance (0.37)

"4 is nothing - that is like walking 1000 blocks and you get 3 tokens." The quests pay about **a
token a minute of effort** (walk 1,000 blocks, about four minutes, for 4; catch 8 fish for 5), but
the games paid three to ten times less: a 9-hole Golf of the Week round paid 3, and
`skill_daily_cap: 6` held every game together to 6 tokens a day. 0.37 pays the games on the same
rule, **about a token a minute of first-time play**, and raises the caps so a normal evening never
meets them, while everything that repeats daily stays capped and everything new each week is paid
once per set.

| Area | Key | Was | Now |
|---|---|---|---|
| Common | `skill_daily_cap` | 6 | **60** |
| | `featured_bonus` (today's pick) | 1 | **5** |
| Solo cabinets (6) | `milestone_reward` (each medal, now paid whole) | 1 | **5** |
| | `daily_reward` | 1 | **5** |
| | `daily_cap` | 2 | **15** (the goal and two medals) |
| Connect Four, Tic-Tac-Toe | `daily_reward` / `daily_cap` | 1 / 1 | **5 / 5** |
| Time trials | `first_clear` easy / medium / hard / extreme | 5 / 10 / 20 / 40 | **10 / 15 / 25 / 50** |
| | `weekly_best_bonus` / `course_of_week_bonus` | 5 / 2 | **10 / 5** |
| | `daily_cap` | 4 | **40** |
| Mini golf | `par_reward` / `hole_in_one_reward` / `first_clear` | 2 / 1 / 5 | **5 / 3 / 15** |
| | `daily_cap` | 4 | **50** (every golf course together: Golf of the Week's 25 and Tiny Golf's 10 first finishes, par 5 and three holes-in-one 9 fit one day, 49) |
| Fresh Courses | `rewards.clear_weekly`: Easy, Parkour, Hard, Sky Rings, Golf, Tiny Golf, Ice Boat, Easy Dropper, Dropper | 2, 3, 4, 3, 3, 2, 3, 2, 3 | **10, 15, 20, 15, 25, 10, 15, 10, 15** (a set: 120, or 135 with the boat) |
| | `rewards.clear_daily` (same order) | 1, 2, 3, 2, 2, 1, 2, 1, 2 | **5, 8, 10, 8, 12, 5, 8, 5, 8** |
| | `star_goals.weekly_tokens` / `daily_tokens` (the goals stay [6, 12] / [10, 25]) | [1, 2] / [1, 1] | **[5, 10] / [5, 10]** |
| | `daily_cap` (the Star Chart) | 2 | **15** (both goals in one day) |
| Weekly Cup | `entry` / `server_topup` | 5 / 10 | **10 / 20** (nobody timed in a Cup of 2 or 3 loses) |
| Race Night | `prizes` / `finisher_prize` | [5, 3, 2] / 1 | **[20, 12, 8] / 5** (`prize_events_per_week` stays 3) |
| Falling Floors | `daily_reward` / `milestone_rewards` / `daily_cap` | 1 / [1, 2, 3] / 3 | **5 / [5, 10, 15] / 35** (a first 2:00 round passes all three milestones: 5 + 10 + 15 + the daily 5) |
| Scratch Ticket | `arcade.lotto.payouts` | 0×25, 3×40, 8×22, 20×9, 50×3, jackpot×1 (77.6%) | 0×25, 3×40, **10**×22, **25**×9, **60**×3, jackpot×1 (**89.5%**); a ticket still costs 10 (moved only with the ticket's price and jackpot as shipped: see below) |

**Unchanged on purpose:** every game of chance (stakes, daily limits, the 85-95 target, `max_payout`
250 and `chance_daily_tokens` 100, which is now about half as large next to what a player earns);
quests and achievements (already on the token-a-minute rate); the login streak and playtime; the
Prize Counter, crates, packs and the Rare Card (to retune after two weeks of the new income: read
`/hcm tokens audit 14`). More to spend tokens on is coming in a later update; this release only
changes what the games pay.

**The limits that moved with it:** Race Night pays at most **30** a player a night (was 5), each prize
0-30 and the finisher prize 0-10; Falling Floors' rewards are 0-50 (were 0-10). **A cabinet's medal is
paid whole**, like Falling Floors' and the Fresh Courses' rewards: one today's token limit can't pay in
full pays nothing, isn't used up, and is paid by the next run that reaches it on another day ("You've
reached today's token limit - reach this medal again another day for its tokens."). **A reward paid
whole that can't fit a cap is announced** at load, one WARN naming both keys (a Fresh first finish
against `games.trials.daily_cap` or `games.golf.daily_cap`, a Star Chart goal against
`games.fresh.daily_cap`, a Falling Floors or cabinet medal against its `daily_cap`, Falling Floors'
three milestones together against its `daily_cap` (one round that first lasts 2:00 passes them all),
and each against `games.skill_daily_cap`); it changes and closes nothing. A cap of 0 is never warned
about. The same load WARNs a Weekly Cup top-up under twice its entry ("games.cup.server_topup 15 is
less than twice games.cup.entry 10, so in a Cup of 3 where everyone sets a time, third gets back 9 of
the 10 they paid - ..."), and a Scratch Ticket outside the 85-95 band (below).

**What an evening pays now** (the quests, streak and playtime unchanged):

- **The owner, a 2-hour weeknight:** Hard Parkour's first finish this week 20 and Sky Rings' 15
  (time trials 35 of 40), today's pick 5, the Snake and Mini Match goals 5 each, the Star Chart's
  6-star goal 5: **55 from the games** (it was 6), about 77 with everything else (was about 28).
- **The helper, an hour:** Parkour 15, Easy Dropper 10, the Whack-a-Zombie goal 5, today's pick 5:
  **35** (was about 5).
- **The 4-year-old, 45 minutes with help:** Tiny Golf 10, par 5 and a hole-in-one 3, the
  Whack-a-Zombie goal 5, a Mini Match bronze 5, today's pick 5: **33** (was 6).
- **A new set's Monday, the cap's worst case:** Parkour 15, Hard Parkour 20 and Golf of the Week 25
  reach 60; par, holes-in-one and the pick then read "You've won all the game tokens you can today".
  Golf first instead (25 + 5 + 3 + Parkour 15 = 48), and Hard Parkour's 20 waits for another day of
  the set: a 5-10 minute replay.

A week roughly doubles (the owner about 205 → 460, the 4-year-old about 100 → 230), and every bound
stays hard: the capped games pay at most 60 a day, new content at most about 155 a week, first clears
once ever, Race Night at most 3 prize nights a week, and a Cup pays out only what went in plus 20.

**Upgrading (config revision 20).** On the first start, every value in the table above that still
holds what 0.35 and 0.36 shipped moves to the new one, with its comment (the old "Keep each at or
under 4" and "(each 0-10)" lines go), and the console has one INFO line per section ("Config
migration: games.trials - first_clear 5/10/20/40 → 10/15/25/50, weekly_best_bonus 5 → 10, ...").
A value you changed is yours: it stays, with one WARN naming it and the new default ("kept
games.cup.entry = 7 because you have changed it (the new default is 10)"), and keeps its comment. **The
Scratch Ticket moves as one unit:** its prizes move only while its price (`ticket_tokens`) and its
jackpot (`seed`, `per_ticket`, `cap`) are each missing or still 0.36's 10, 50, 1 and 1000, because its
return is all of them together; a ticket you retuned through any of them keeps its prizes, with one WARN
naming the key you changed and both returns ("Config migration: kept arcade.lotto.payouts = [...]
because you have changed arcade.lotto.ticket_tokens = 9 (shipped 10), and the ticket's return is all of
them together: yours gives back 86.2%, and the new prizes [...] would give back 99.4% ..."). A key that
isn't in your file is written by the backfill as usual. The comments 0.35 or 0.36 wrote on the keys
that changed (the `games` header, `games.fresh.world`, `slots` and `archive`, and Race Night's) are
refreshed from the bundled file, but only where they are still exactly the plugin's own words: a
comment you edited is never touched. config.yml is copied first to
`plugins/HomeCraftManagement/backups/config-<date>-pre-migration.yml`, so you keep the old values.
Nothing changes in the database: the caps re-count from today's rows; a Weekly Cup already open when
you upgrade keeps the fee its entrants paid (5), for newcomers too, until it settles, so everyone in one
Cup pays the same (refunds are exact), and the next week's Cups cost 10; a Race Night in progress keeps
its prizes; the current Fresh set pays the new amounts from the restart (a first finish already paid at
the old amount isn't topped up); and the Star Chart's tokens change from next week (a week's goals are
fixed once shown). No command is needed: `/hcm tokens audit 1` the next evening shows the new
amounts.

#### The token shop's economy (0.38)

The prices come from re-running the economy model with the owner's rules (buy again at the same price,
the animal hats hidden, no everyday cap). Week 1 is Mon 19 Oct 2026; each player's habits are guesses,
so after two weeks live, `/hcm tokens audit 14 <player>` replaces them.

| Income a week | Owner | Helper | Daughter |
|---|---|---|---|
| Login streak / playtime | 35 / 10.5 | 14 / 5 | 35 / 5.2 |
| Daily / weekly quests | 77.5 / 39.2 | 33.2 / 19.6 | 19.5 / 13.3 |
| Games: a Fresh set / daily repeatables | 143 / 112 | 115 / 70 | 33 / 70 |
| Weekly Cup, net | 56 | 24 | 0 |
| **Total** | **473** | **281** | **176** |

| Target | 0.38 | Verdict |
|---|---|---|
| Over 12 weeks each player spends 75-100% of what they earn | 99 / 89 / 98% | pass |
| The next want is at most 2 weeks of saving; hers a look in 1.5 | she saves 88 a week: a cap 0.7 weeks, a hat 1.4, the Dragon Hat 1.7, a collector cap 2.8, a collector trail 4.5 | pass |
| Tokens held grow less than 15% of what is minted | 7% in year 1, 4% over two years (8% / 4% if the adults craft their keeper hats; 11% / 0% with no Keepers at all) | pass |
| Games of chance under 10% of income | the owner 7%, the helper 6% | pass |
| Something to renew for everyone | renewals, trails, parties, collectors, Keepers, the Monthly | pass |

The Keepers are the adults' long goals: a keeper hat is about 10-13 weeks of an adult's saving, a
keeper trail 11-15, the Crown 19-26. **The everyday cap** (`games.everyday_cap`) ships off: a player
who grinds every daily challenge makes about 653 a week against the others' 543; `15` closes that gap
(their first three goals each day pay; the Guide's Daily challenge tile and a chat line say so) and
costs the owner about 20 a week. A `daily_reward` bigger than the cap gives one WARN at load. **The
daughter's streak and playtime count in the Games world** (0.38): a day she spends there pays her
login streak and playtime tokens like an economy world, still once a day; the achievement check still
waits for an economy world.

**For the youngest (optional):** `/hcm games break <player> limit 25` sets a daily limit on the
tokens they can put into games of chance that they can't lift, or `/lp user <player> permission set
hcm.games.chance false` takes the games of chance away from them altogether.

### Owner knobs (`games`)

Everything under `games:` reloads with `/hcm reload`. A value out of range is clamped with one
WARN naming the key. A value that can't be read at all closes what it belongs to: junk in these
common keys turns the games off, junk in one game's block closes that game.
`/hcm config reset games` (or `games.<part>`) puts it back as shipped, all but where the Games places
stand: every `origin` and `half_gap`, `keep.area`, `keep.plot_gap`, `games.worlds` and
`games.fresh.world` stay as they are (the dry run lists them as kept), since putting those back would
move what is built. Places you set move by hand only (see "Moving an area by hand"); one an update
moves or grows is moved, and its old area emptied, by itself ("When an update moves or grows an area").

| Key | Default | Meaning |
|---|---|---|
| `enabled` | `false` | The master switch. Off, the rest of the plugin is exactly as before |
| `worlds` | `[games]` | The Games worlds: where courses are built and world games pay. Read-only for non-admins while the games are on |
| `play_worlds` | `[]` | Extra worlds (besides the economy worlds and `worlds`) where the games open, such as a hub that isn't an economy world |
| `click_cooldown_ms` | `600` | The pause between two plays of a game of chance (never below 250) |
| `chance_daily_tokens` | `100` | Most tokens a player can put into all games of chance in a day (`0` = off, at most 10000). While the games are on it also counts Crates, Scratch Tickets and token Card Packs |
| `max_payout` | `250` | Most any single play of a game of chance can pay (never below the game's largest stake) |
| `skill_daily_cap` | `60` | Most tokens all skill games together pay a player in a day (first clears, Cup and Race Night prizes don't count). Keep it at least as big as the biggest reward paid whole (the plugin WARNs at load when one can't fit) |
| `everyday_cap` | `0` | 0.38: most tokens every game's daily challenge (the arcade goals) together pays a player in a day, inside `skill_daily_cap`, paid partly like the other caps. `0` = no cap (as shipped); `15` stops a grinder out-earning everyone (their first three goals each day pay, and the Guide and a chat line say so). A `daily_reward` bigger than it gives one WARN at load (0-1000) |
| `featured` | `auto` | `auto` picks a skill game or course each day; a game or course id pins it (`/hcm games feature`). `trials` or `golf` pins every course of that game |
| `featured_bonus` | `5` | Tokens for the first finish of today's pick (counts toward `skill_daily_cap`) |
| `feed_top` | `5` | The website's leaderboards: how many of each game's and course's best scores `/api/arcade` lists as `top` (0-25; 0 = none). Past Fresh courses list at most 3. Names only with `web.dashboard.arcade_show_names` |
| `restart_times` | `["04:00", "16:00"]` | When the host restarts the server each day: the minute it actually stops, not when its warnings start (quoted 24-hour times in `clock.time_zone`; midnight is `"00:00"`). Just before each one, and through that minute until the server stops (a server back up inside the minute isn't held for the restart it just had), nothing a restart would cut off starts: courses and golf, a new Twenty-One or Higher or Lower hand (an open one plays on), a cabinet's scored daily try (today's board isn't dealt until after, and the try is kept; practice after a used try and Classic play go on). Spins and flips aren't held, and the plugin sends no warnings of its own. `[]` = off; an entry that isn't a time is dropped with a WARN |
| `restart_hold_minutes` | `5` | How many minutes before each restart that hold starts (1-60) |
| `break.daily_choices` | `[10, 25, 50, 100]` | The daily limits a player can pick (they can also pick none) |
| `break.pause_days` | `[1, 7, 30]` | The pauses a player can pick, in days |
| `break.raise_delay_days` | `7` | How long a raised or removed limit waits before it starts (at least 1) |

### Games of chance

| Game (`/hcm play` id) | How it plays | Tokens in | Gives back, as shipped |
|---|---|---|---|
| **Ore Slots** (`ore_slots`) | Three reels, one line. Three the same pays that ore's line, a Wild stands in for any ore, two the same pays ×2, Stone never pays | 1, 2, 5 | 89.9% at every stake |
| **Twenty-One** (`twenty_one`, or `blackjack`) | Beat the Arcade's hand without going over 21. Hit, Stand, or Double on your first two cards. The Arcade draws to 17 and stops on any 17. At 5 in, a win gives back 9, Twenty-One! 11, and a doubled win (10 in) 18 | 5, 10, 20 | 89.7% with the best play |
| **The Wheel** (`wheel`) | 24 spaces, all just as likely, each showing what it gives | 5, 10, 20 | 87.5%, 89.5%, 90.0% |
| **Higher or Lower** (`higher_lower`) | Guess the next card. Each right guess grows the pot; cash out any time after one. Aces are high; the same card loses | 10, 20, 50 | 89.6%, 90.0%, 89.7% |
| **Coin Flip** (`coin_flip`, ships off) | Two players near each other put in the same; one flip. The winner gets 9, 18 or 45 and the rest is gone | 5, 10, 25 | 90.0% |

The percentages are the engines' exact values floored to one decimal, as admins and the website
see them; players read the whole number ("about 89"). Change an `rtp` and reload: the game works
its payouts out again and shows the new number, with an INFO line if only a value above the
target fits.

| Key | Default | Meaning |
|---|---|---|
| `<game>.enabled` | `true` (`coin_flip`: `false`) | The game's own switch |
| `<game>.stakes` | as above | The tokens a player can put in (1-1000 each; Ore Slots shows at most 7) |
| `<game>.daily_limit` | Ore Slots `50`, Coin Flip `5`, the rest `30` | Plays per player per day |
| `<game>.rtp` | `90` | Target tokens back per 100 put in; held to 85-95 in code |
| `ore_slots.reels.<coal\|copper\|iron\|gold\|diamond\|wild>` | `10`, `8`, `6`, `4`, `2`, `2` | How often each lands (0-10000). Turn one off with 0, never by deleting it. Stone's weight is worked out |
| `ore_slots.pays.<two\|coal\|copper\|iron\|gold\|diamond\|wild>` | `2`, `4`, `6`, `10`, `20`, `40`, `50` | What a line pays, as a multiple of the tokens in (three wilds at 5 in = 250, the `max_payout`) |
| `twenty_one.natural_bonus` | `1.5` | A two-card 21 adds this many times what a normal win adds (1-3) |
| `wheel.segments` | 24 spaces: 13 × 0, 5 × 1, 3 × 2, 2 × 4, 1 × 5 | Clockwise from the top-left: 0 is nothing, 1 your tokens back, above 1 a win scaled per stake. Nothing between 0 and 1. A list of 8 or 12 repeats around the ring |
| `higher_lower.max_multiplier` | `20` | Cash out automatically at this many times the tokens in (or `max_payout`, if lower) |
| `higher_lower.max_guesses` | `10` | Cash out automatically after this many right guesses |
| `coin_flip.pair_daily_limit` | `2` | Flips between the same two players per day |
| `coin_flip.max_distance` | `32` | How close the two must be, in blocks (0 = anywhere in the same world) |
| `coin_flip.invite_seconds` | `60` | How long an invite stays open (10-600) |

Every flip is logged with both names and its seed, and a flip that was called off is logged with
why.

### Arcade cabinets

Free to play. Each solo cabinet has three one-time **milestones** (bronze, silver, gold), each
paying 5 tokens once ever, and a **daily challenge**: today's board is the same for everyone, the
first try is the scored one, and meeting the goal pays 5 tokens. Later tries are practice. A medal
is paid in full or not at all: one that today's token limit can't pay whole pays nothing and isn't
used up ("You've reached today's token limit - reach this medal again another day for its
tokens."), and the next run that reaches it on another day pays it. A personal best is announced
but pays nothing, and friend games never pay.

| Cabinet (`id`) | The game | Daily goal | Milestones |
|---|---|---|---|
| **Creeper Sweeper** (`creeper_sweeper`) | Dig every safe square of a 9×5 board; easy, normal or hard. The first dig is always safe | Clear today's board | Clear times per difficulty |
| **Ore Merge** (`ore_merge`) | Slide and merge ores from coal up to a dragon egg | Make a diamond | Biggest tile: 256, 512, 1024 |
| **Snake** (`snake`) | Turn left or right to eat apples; a little faster every 5 apples | 15 apples | 10, 20, 30 apples |
| **Mini Match** (`mini_match`) | Find the 8 pairs of Minis in as few flips as you can | 24 flips or fewer | 30, 24, 20 flips |
| **Simon Says** (`simon_says`) | Repeat the growing pattern of lights and notes | A pattern of 8 | 5, 10, 15 |
| **Whack-a-Zombie** (`whack_a_zombie`) | Bonk zombies (+1), not villagers (−1), for 30 seconds | 20 points | 15, 25, 35 points |
| **Connect Four** (`connect_four`) | Four in a row on a 7×5 board, against the Arcade (easy, normal, hard) or a friend | The day's first win against the Arcade on normal or hard | none |
| **Tic-Tac-Toe** (`tic_tac_toe`) | Against the Arcade (easy, or hard, which never loses) or a friend | The day's first easy win, or a draw or better on hard | none |

| Key | Default | Meaning |
|---|---|---|
| `<cabinet>.enabled` | `true` | The cabinet's own switch |
| `<cabinet>.milestone_reward` | `5` | Tokens for each milestone, once ever and in full (the six solo cabinets). The plugin WARNs at load if it is bigger than `daily_cap` or `games.skill_daily_cap` |
| `<cabinet>.daily_reward` | `5` | Tokens for the daily goal |
| `<cabinet>.daily_cap` | `15` (`connect_four`, `tic_tac_toe`: `5`) | Most tokens that cabinet pays a player a day (the daily goal and two medals). `games.skill_daily_cap` still applies on top |
| `<cabinet>.milestones` | as above | Three values (bronze, silver, gold), each better than the last. Mini Match's can't ask for fewer than 8 flips, nor Simon Says' for more than 99 |
| `creeper_sweeper.mines.<easy\|normal\|hard>` | `6`, `8`, `10` | Creepers per board (1-30). The daily board uses normal's |
| `creeper_sweeper.milestones.<easy\|normal\|hard>` | `[180, 90, 45]`, `[240, 120, 75]`, `[300, 180, 120]` | Clear times in seconds (at or under) |
| `snake.tick_java` / `snake.tick_bedrock` | `6` / `10` | Ticks between moves (3-40; 20 = 1 second). It speeds up, never below 3 |
| `whack_a_zombie.seconds` | `30` | How long a round lasts (10-120) |

A player in creative or spectator mode, or in a world where games aren't played, earns nothing
("No tokens can be earned here — scores still count!"), and a one-time reward stays there to earn
later. Today's board there is practice, and the scored try waits for later. Past a cap: "You've
won all the game tokens you can today — scores still count!".

Games screens ignore a double click's extra clicks, and hold clicks for a moment after a board is
dealt, after a "click again" is armed, and after each Twenty-One or Higher or Lower move, so a
double click can't dig a board that just appeared, confirm a quit or take a card nobody saw. The
daily boards are seeded from a secret only the server knows, so nobody can work tomorrow's board
out ahead of time. Creeper Sweeper's daily board arrives already dug open, so its clock starts
when it is dealt.

### Time trials

Parkour, elytra and boat courses in the Games world, built by admins and kept in the database.
Each open course is its own tile on the Courses tab ("River Run (Boat · Medium) - best 1:02.3")
and its own `/hcm play <course>` id; `/hcm play trials` lists them all, easiest first. Tiers are
Easy, Medium, Hard and "Why did we build this?".

- **Starting.** `/hcm play <course>` typed in chat, an `[Arcade]` join sign, or
  `/hcm play <course> <player>` (admins and the console) skips the course screen (while warm-ups
  are on it first asks "Warm up (3:00)" or "Go straight to the timed run"). A tile on the Games
  screen, the course list or the hub's Today's pick opens the **course screen** first: the rules,
  your best, this week's best, the record and who holds it, what it pays, and Start.
- **A run.** You arrive at the start line (from 0.38.3 by way of the Clubhouse first, see [The
  Clubhouse](#the-clubhouse)) with only the course kit: Back to checkpoint and Leave
  game (click twice), plus a worn elytra and the course's rockets on an elytra course (Sky Rings: 8
  for the whole run, none at the rings; a hand-built course: 3, back to 3 at every ring), or a boat
  of your own on a boat course. A 3-2-1 countdown holds you at the start (you can
  still look around), and the clock starts on "Go!". Reach every checkpoint in order, then the
  finish. On a Fresh Courses parkour course a checkpoint counts with your feet up on its pad, not
  while falling past it or under it (0.37.1). From 0.37.3 the feet must be over the pad itself too:
  a checkpoint or the finish counts anywhere on its pad, corners included, or a hair past its edge
  (a Bedrock player standing on the very edge still counts), but never from a jump that fell short
  beside it, one that hit its side and slid down, or the edge of the pad before it. A hand-built (or
  kept) course's checkpoints count anywhere in their sphere, as they always did. Each move is
  checked as the line it really travelled, so a fast glide through a ring counts and no checkpoint
  can be skipped. The action bar shows the clock and the checkpoints so far, and since 0.38.4 how
  a solo run compares with your own best (see **Checkpoint splits** below).
- **Going wrong** sends you back to your last checkpoint, facing the next one, and the clock keeps
  running. On parkour that's a fall `fall_depth` (6) blocks below the lower of the last and next
  checkpoint, or below the course's own fall height. On elytra it's landing or touching water
  anywhere but the start, a checkpoint or the finish. On a boat it's getting out. Anywhere, it's
  the void, or a short teleport by someone else (a long one ends the game).
- **Bumping in races, by tier (0.37.1).** In a race (Race Night, a party race, the Clubhouse's) on an
  Easy or Medium course nobody pushes anybody, from seating to the finish or Leave game. Hard and
  harder keep vanilla bumping. Boats bump on every tier. A run on your own is as it always was.
  (Geyser doesn't pass the no-push team's rule to a Bedrock client, so a Bedrock player's own
  client may still nudge them a little; the Java player no longer pushes, or is pushed.)
- **Fair play.** Flying, a game mode other than adventure, any potion effect, a walk speed other
  than the usual 0.2 (`/speed`) or a boosted movement voids the run the moment it's seen ("This
  run won't count - …"); you can still finish it for fun. Movement means movement speed, jump
  strength, step height, gravity and safe fall distance, and from 0.37.3 the watch judges what they
  add up to, never a modifier's name: a run is voided only when one is boosted past an honest
  run's, a speed above a vanilla sprint's 0.13, a higher jump, step or safe fall than a player's
  own, or a base raised past the player's own. Gravity must stay the player's own either way
  (lighter is a longer jump or glide, heavier a faster Dropper fall or dive). Sprinting (under any
  name), powder snow and anything else that only slows never void. So another plugin's speed boost
  while walking passes until you sprint with it, since until then it is no faster than an honest
  sprint. At the finish, a run quicker than the course's shortest time (`min_seconds`) doesn't
  count, and nor does a leg between two checkpoints covered faster than the kind allows (parkour
  14, elytra 80, boat 75 blocks a second, over the gap between the two checkpoints' spheres). Either way the finish says "That run didn't count."
  with why, and nothing is recorded. Every leg gets 0.05 s of slack, and a server stall (over
  250 ms between two ticks) never voids an honest run: a leg it touched isn't checked. Nothing is
  recorded either for a run whose course changed layout while it ran, or was deleted and made
  again. The red line says what tripped it: the attribute, its value against the honest one, its
  base and every modifier on it ("your movement changed (minecraft:movement_speed 0.156, over 0.13;
  base 0.1; minecraft:sprinting 0.3 multiply_scalar_1; someplugin:boost 0.2 multiply_scalar_1)"),
  and for a finish too fast, which leg and how fast. The console gets one "Time trials: ..." line a
  void, with when it fired ("at Go" or "3.2 s in", from that player's own Go, so a racer who set off
  late still reads "at Go") and whether the player was sprinting, and
  **`/hcm games movement [player]`** (admin) shows what the watch reads on a player now: each
  watched attribute's base and the player's own, its value and the most an honest run has (the
  only one, for gravity), VOIDS when it is past that, and every modifier. The first time a run sees a
  modifier other than vanilla's sprint or powder snow on a watched attribute, boost or not, the
  console notes it once ("Time trials: <name> carries someplugin:boost 0.2 multiply_scalar_1 on
  minecraft:movement_speed (not vanilla's sprint or powder snow); ..."), so whatever another plugin
  or a datapack puts on players is named.
- **Nobody else can touch a run.** For anyone in a world game, an effect from anything but a
  plugin or the `/effect` command (a splash potion, a beacon, an arrow), all knockback (a wind
  charge, a hit) and a fishing rod reeling them in are cancelled. A bystander can't spoil a run,
  or carry it across a gap.
- **The finish.** The time goes on the course's all-time board and this week's board. Chat shows
  your time, "★ Your first finish…" or "★ New best!", then the record and who holds it (or "★ New
  course record!"), and "★ Best time this week!" when you set it without setting the record. "Your
  first finish" shows only when that first finish is being paid now: after a layout change clears
  the board, a later finish reads "★ New best!". Then you're sent home with your things, and a
  result screen offers Play again.
- **Rewards:** a course's first finish pays by tier, once ever and outside every cap; setting the
  week's best time on a course pays `weekly_best_bonus`, once per course per week; finishing the
  course of the week pays `course_of_week_bonus`, once a day; and today's pick (the course, or any
  course while `trials` is pinned) pays `games.featured_bonus`. A new personal best pays nothing.
  A course's tile shows "First finish: N tokens" only while you haven't had it, and the course
  screen's tokens item names the amount or says it's done. The course of the week is picked by
  the week (the same week as the weekly quests) unless an admin pins one.

| Key | Default | Meaning |
|---|---|---|
| `trials.enabled` | `true` | Every time-trial course's switch |
| `trials.first_clear.<easy\|medium\|hard\|extreme>` | `10`, `15`, `25`, `50` | Tokens for a course's first finish, once ever, by tier (not capped; changing the tier later pays nothing more) |
| `trials.weekly_best_bonus` | `10` | Tokens for setting the week's best time on a course (once per course per week) |
| `trials.course_of_week_bonus` | `5` | Tokens for finishing the course of the week (once a day; counts toward `games.skill_daily_cap` only) |
| `trials.daily_cap` | `40` | Most tokens time trials pay a player a day (first clears don't count; Fresh Courses' first finishes do, so keep it at least as big as the biggest of them) |
| `trials.fall_depth` | `6` | Parkour: blocks below the lower of the last and next checkpoint that count as a fall |
| `trials.min_seconds` | `5` | A run faster than this doesn't count (a course can set its own) |
| `trials.warmup_seconds` | `180` | A warm-up's length before a timed run; `0` turns warm-ups off (0-600) |
| `trials.party_max` | `8` | The most racers in one party race (2-12) |

<!-- ---- WP-R1: warm-ups, party races and race mode ---- -->
**Warm-ups.** While `warmup_seconds` is above 0, starting a course (Start on its screen,
`/hcm play <course>`, a join sign, Play again) first asks "Warm up (3:00)" or "Go straight to the
timed run". Going straight is the run as it always was. A warm-up takes you to the start and lets
you run the course freely, as many laps as you like: checkpoints guide you and Back to checkpoint
works, but nothing is timed for the record, recorded, paid, or counted for the Weekly Cup. The
action bar reads "Warm-up 2:14 left - not counted", and each lap says "Warm-up lap: 0:48.2 (not
counted)" and goes round again from the start. On a one-way course such as the Ice Boat's Mountain
Run each go is a run from the top, and the words say so: "3:00 of free runs" and "Warm-up run:
0:42.1 (not counted)". When the time is up, or you tap the **Start timed run** kit
item, you go back to the start and the normal 3-2-1 begins; that run is timed and counted as
usual. A run gets one warm-up, and a restart due soon (the restart hold) ends it at once. An admin's
test run never warms up, and the Dropper has its own practice drop instead.

**Racing together (0.68.0; it was Race with friends).** Any open time-trial course (hand-built, Fresh or Classic;
parkour, elytra or boat) and every Dropper can be played together, any time, free and just for fun: the group's leader
taps it on the **Play together** screen, or types `/hcm play race <course>`, and the big green Go takes the group. Up to
`games.trials.party_max` race at once. Everyone goes to one grid and starts on **one shared 3-2-1** (after a shared
warm-up, only if the leader picks it): boats in rows of two behind the start line (single file on a narrow track),
runners and flyers on the start itself. A bar shows your place ("2nd of 5 · Lap 1/2"), finishes and photo finishes go to
the group, and the results (the Clubhouse board and its **Results** item, or a results screen at home) rank everyone. The
race waits for everyone, up to `games.group.race_minutes` after Go. Each racer's finish is also their **normal counted
run** on the course, exactly once and under every fair-play rule: its boards, its first finish and other rewards, and the
Weekly Cup. A race together has no entry, no fees and no prizes of its own. Boats bump, as at Race Night; on an Easy or
Medium course runners and flyers can't push each other (they are on the `hcm_nopush` scoreboard team while they race, and
back on any team they were on before as soon as their run ends), and on Hard they bump. Anyone can leave at any time and
the others carry on; a disconnect is the same. A restart due soon refuses a new start (and ends a shared warm-up:
straight to the grid), and a course held for Race Night can't be raced: when Race Night takes the track, a race still on
it is called off, its racers go home with their things, and nothing they hadn't finished counts.

**Checkpoint splits (0.38.4).** On a solo run, each checkpoint's action-bar line gains how the run
compares with your own best run on that course: **+0.4 s** in red (behind) or **-0.6 s** in green
(ahead), tenths rounded down. At the line a sentence says where it went: "Faster than your best
from checkpoint 3." / "Behind your best from checkpoint 2." / "Faster than your best on the last
stretch." / "Level with your best all the way." The times are stored only on a personal best, per
course **and** layout (`game_splits`, schema v39), so a Fresh course's next edition (or an edited
course) starts fresh and an old run is never compared. Never shown in a party race, at Race Night
or in a warm-up, and never to anyone else. An account move leaves `game_splits` where it is, like
`game_scores`.

**Race mode** is the engine party races and Race Night share: racers are held on the grid until one
go tick and all start on one clock, a finish is judged on the course as it is (its layout, and the
still-standing rule for Fresh Courses), finishers wait on Fresh Ice Boat's **viewing stand** (a railed
platform the boat planner builds into every layout from its algo 2 on: in the middle of the track up
to 0.36, and on Mountain Run v2 a white platform at the bottom, beside the finish, where racers park
facing north up the mountain), and a racer sent back to a checkpoint
is re-seated clear of the other boats. Where there is no stand, finishers go to the Clubhouse at the
line if it is open in the course's world, `party_after` / `race_night_after` is on and it isn't
closing for a restart; otherwise they go home. A boat that creeps off its grid spot before Go is
put back on it and starts once back, on the shared clock (it never gains a head start). A racer
whose trip to the track falls through (hands full, hurt) is dropped from the race at once, so
nobody waits for them.
<!-- ---- end WP-R1 ---- -->

**Building a course** (`hcm.games.admin`, standing in a `games.worlds` world; the full list is in
[Commands](#commands)):

1. `/hcm games course create <id> <parkour|elytra|boat> [tier]`. A course id is 2-32 lower-case
   letters, digits or `_`, starting with a letter. It can't be a game id or alias, another
   course, a Fresh Courses id (such as `fresh_parkour`), or one of `accept`, `deny`, `break`,
   `leave`, `invites`, `news`, `cup`, `watch`, `cheer`, `cheers`, `rider`. Nor can it be `auto`,
   which is how `/hcm games feature` lets the day pick.
2. Stand where it starts, facing the way it goes: `<id> start`.
3. At each checkpoint, in order: `<id> checkpoint add [radius]`. The default radius is 1.5 for
   parkour, 4 for elytra and 3 for boats (0.5-16, at most 128 checkpoints). A point is a sphere
   around your feet, so on parkour stand on the pad: set while flying, it hangs in the air and a
   player on the pad may have to jump for it. `checkpoint add` and `finish` warn you then (they
   don't refuse), and `/hcm games check` lists any such point.
4. `<id> finish [radius]`, then `<id> test` (a run that records nothing and says whether it would
   have counted) and `<id> enable`.

**Layout edits** are the start, a checkpoint added or removed, the finish, and the fall height.
Each bumps the course's layout number (`rev`) and clears its all-time and this week's times, since
a time on the old layout isn't a time on the new one. When there are times to lose, the command
asks you to type it again with `confirm` on the end. The tier, name, shortest time and switches
aren't layout. Deleting a course clears every board of it; first clears already paid stay paid.
A fall height must be under the course's lowest point (the start, a checkpoint or the finish),
or every run would go straight back, and not under the world's floor, where no run ever gets. A
start, checkpoint or finish at or under the fall height is refused too.

<!-- ---- cup (WP-C) ---- -->
#### The Weekly Cup

A course can run a **Weekly Cup**: a player pays a small entry once per course per week
(`games.cup.entry`, 10 tokens: "Enter this week's Cup: 10 tokens. Best time wins the pool."), and
their best counted time that week, from a run started after entering, is their Cup time (a party
race's finish counts: it is a normal run). Warm-ups, practice drops, test runs, Race Night heats and
runs that didn't count never set one. The course screen (slot 24, right of the way out), the party
screen (slot 44) and the course's tile show the pool live ("Cup pool: 70 tokens · 5 in"; the live
pool counts the top-up once 2 or more are in, and it is paid only if 2 or more set a Cup time).
At the week's rollover (the quests' week start at 04:00, when Fresh Courses change) the pool is
shared by Cup time: 70/30 with 2 Cup times, 50/30/20 with 3 or more, rounded down with the rest
to 1st. An entrant with no Cup time gets no share: their entry stays in the
pool, so the Cup stops taking entries in its last `games.restart_hold_minutes` (5) before the
rollover, and during a restart hold that runs into them ("This week's Cup is nearly over, so it takes
no new entries."): no run started then could set a Cup time. It is settled once, and a rollover the
server was down for is settled at the next start. The
server keeps nothing: the pool is every entry, plus `games.cup.server_topup` (20) when 2 or more
set a Cup time. A lone entrant, fewer than 2 Cup times, a Cup an admin calls off, or a course
deleted, changed (a layout edit, or a Fresh course re-rolled) or closed mid-week gets every entry
back, with the reason. Cup prizes aren't under the
daily skill caps: it's the players' own pool, and a cap would destroy tokens. Nothing in it is
chance, so Take a break's chance rules don't apply; `/hcm play cup off` hides it for a player.
Fresh parkour, Sky Rings, Ice Boat and Dropper courses run one by default (while Fresh Courses
change once a week), and take entries once the week's own course is up ("The Cup starts when
this week's course is up"); a hand-built course only after `/hcm games cup on <course>`. Admins
have `/hcm games cup status [course]`, `on|off|default <course>`, `settle <course> confirm` and
`void <course> confirm` (see [Commands](#commands)).
Deleting, closing (`disable`) or changing the layout of a course whose Cup has entrants asks for
`confirm`, then refunds them; a deleted course's Cup switch goes with it.

**For the owner:** an entry pool can mean the youngest players pay into a pool the oldest win.
It is small, opt-in per player and refunded when a player is alone. With the top-up at twice the
entry (the shipped 10 and 20), **nobody who sets a Cup time in a Cup of 2 or 3 gets back less than
they paid**: 2 in share 40 as 28 and 12; 3 in share 50 as 25, 15 and 10. Only a 4th entrant or
later can lose the entry. Keep `server_topup` at least twice `entry` to keep that true (the top-up goes
up to 200, so it can for every entry; below twice the entry the games WARN at load, naming who would
lose and the top-up that fixes it, and change nothing). Everyone in one Cup pays the same: a Cup charges
what its first entrant paid until it settles, so a changed `entry` counts from the next Cup. To switch the Cup off
server-wide, set `games.cup.enabled: false` and `/hcm reload`: nobody can enter, and Cups already
paid into still finish their week and pay out or refund. A `games.cup` block that can't be read
does the same until it is fixed (`/hcm games cup status` says "entries closed (games.cup can't be
read - see the console)").

| Key | Default | Meaning |
|---|---|---|
| `cup.enabled` | `true` | `false`: no new entries and no Cup on the screens; Cups already paid into still finish their week and pay out or refund |
| `cup.entry` | `10` | Tokens to enter one course's Cup for one week (1-100). A Cup already open keeps charging what its first entrant paid |
| `cup.server_topup` | `20` | Tokens the server adds to a pool in which 2 or more set a Cup time (0-200); never with fewer. At twice `entry`, nobody timed in a Cup of 2 or 3 loses (less WARNs at load) |
<!-- ---- /cup ---- -->

### Mini golf

Mini golf in the Games world, where **your Mini is the ball**. Each open course is its own tile
on the Golf tab ("Meadow Links - 9 holes, par 27") and its own `/hcm play <course>` id;
`/hcm play golf` lists them.

- **Starting.** Golf always opens the **course screen** first, however you get there (a tile,
  `/hcm play <course>`, a join sign): the holes and par, your best, the record, **Pick your
  ball**, How to play and **Start**. Only Start takes you anywhere.
- **Pick your ball:** a golf ball you bought (0.38, the Looks tab: eight colours, Gold and Diamond),
  or any Mini you own that has a head. Only a Mini's look is borrowed, on a plain new head: the Mini
  itself stays in your collection, untouched. The choice is remembered. With neither it's a plain
  white ball, and so is a picked Mini you no longer own. **A bought ball shows on both editions**;
  otherwise a Bedrock player's ball is a white block (Bedrock can't draw head textures reliably). A
  ball's look never changes how it rolls. A Bedrock player sees their ball only when this server
  knows they are on Bedrock: `/hcm games check`'s Bedrock players line says whether Floodgate answers,
  and what to fix on the proxy when it doesn't (0.38.7).
- **Playing.** Start takes you to hole 1's tee with only the kit: five clubs (Tap, Putt, Chip,
  Swing and Drive, power 1 to 5), Go to my ball, Reset ball (+1 stroke), Scorecard and Leave game
  (click twice). Any click with a club putts the ball the way you look, once it's still and you're
  within 4 blocks. Slime bounces, ice slides, and soul sand, soul soil and honey slow it down; a
  half-block step is climbed only at speed. Water, lava or leaving the hole's bounds puts it back
  on your last spot, +1 stroke. A fast ball can roll over a flush cup; a slow one drops in. A
  ball that drops into the hole, or stops anywhere on the cup block, is in. A ball still rolling
  after 30 seconds is stopped where it is.
- **Fresh golf's three rules** apply only to Fresh Courses' golf from golf planner algo 3 on
  (Adventure Golf and Golf v4, a Classic Golf recall of one, or a course kept from one): smooth
  sandstone is sand and slows the ball like soul sand, a ball that comes to rest over water has
  fallen in (+1, back to its spot), and a ball that only wobbles on the spot at a step comes to rest
  within about a second. A hand-built course plays exactly as before, its smooth sandstone ordinary
  stone. See [Golf v4](#golf-v4) and [Adventure Golf](#adventure-golf).
- **Picked up.** Once the ball stops with the strokes at par + `max_over_par` (3), the hole is over
  and scores exactly that.
- **Between holes** the scorecard shows for 5 seconds (or until Next hole). After the last hole
  your score goes on the course's board (strokes, lower is better), the rewards are paid, you go
  home with your things, and the final scorecard offers Play again. Several players can play one
  course at once, each with their own ball; balls don't meet.
- **Golf together** (owner decision D4). The group's leader taps the course on the **Play together** screen (or opens it
  with `/hcm play golf <course>`): up to 4 play, and the leader's Go takes everyone to hole 1 at once. Everyone plays the same hole at the same
  time, each with their own ball; a player whose ball is in waits, and when every ball is in (or
  picked up) everyone moves to the next tee together. The first ball of a hole in starts the
  **hole clock** (on the action bar of anyone still out, and "picked up in 1:45" in the card's
  Still playing name): 2:00, or on a Golf v4 course (golf planner algo 4 on, kept ones too) by the
  hole's par, max(2:00, 30 s × (par + 1)): 2:00 for par 2 and 3, 2:30 for par 4, 3:00 for par 5 and
  3:30 for par 6 (the shared card's hover says the hole's own clock). When it runs out, every ball
  still out is picked up at par + `max_over_par`. The kit's Scorecard (and the card between
  holes) is the **shared scorecard**: one row per player, 8 holes a page, and at the end the group
  ranking (fewest strokes first, level totals sharing a place). Each round is a normal round for
  the boards and rewards, with nothing extra for being in a party, recorded once at the player's
  own last hole (on the day and set it was played); after that they stay only for the shared card.
  Leaving is fine at any time (your row stays as "left" and the others carry on; after your last
  hole it stays as played and your round is kept); if you were the last ball out, the hole ends. A
  friend whose trip to the course never arrives stops being waited for within a second, and the
  others are told. After
  the round the party opens again: "Play again together". A restart hold refuses a new start.
- **Rewards:** a course's first finish (once ever, outside every cap), finishing at par or better
  (once per course per day), each hole-in-one in a round you finish (once per hole per day; the
  title says "Hole in one!", with a harmless firework), and today's pick (the course, or any
  course while `golf` is pinned). A new personal best pays nothing. A round left early records
  nothing, and nor does one on a course an admin closes or changes the layout of: either ends
  the round at once.
- **The ball is only a picture.** Entities follow the game's own physics to draw it: an item
  display for Java players, a small invisible marker stand for Bedrock players. Nobody can pick
  it up, push it or hit it; it is never saved with the world, and any left by a crash are swept at
  start and whenever a chunk loads.

| Key | Default | Meaning |
|---|---|---|
| `golf.enabled` | `true` | Every mini golf course's switch |
| `golf.par_reward` | `5` | Tokens for finishing a course at par or better (once per course per day) |
| `golf.hole_in_one_reward` | `3` | Tokens for a hole-in-one in a round you finish (once per hole per day) |
| `golf.first_clear` | `15` | Tokens for a course's first finish, once ever (not capped) |
| `golf.daily_cap` | `50` | Most tokens mini golf pays a player a day, every golf course together (first clears don't count; the Fresh first finishes do: Golf of the Week's 25 and Tiny Golf's 10, with par 5 and three holes-in-one 9, make 49, so both fit one day in either order) |
| `golf.max_over_par` | `3` | Strokes over par before a hole is picked up |

**Building a course** (`hcm.games.admin`, standing in a `games.worlds` world; the full list is in
[Commands](#commands)):

1. `/hcm games golf create <id> [name…]` makes a closed course in the world you stand in. An id is
   up to 32 lower-case letters, digits or `_`, starting with a letter, and can't be a game id or
   alias, another course, a word `/hcm play` keeps, or `create`, `list`, `help` or `auto`.
2. On each hole's tee, facing down the hole: `<id> hole add <par>` (par 2-6; at most 18 holes).
3. Look at the cup block (within 6 blocks): `<id> hole <n> cup`. The cup is the block the ball
   ends up resting on: the floor of a sunken hole, a bottom slab, or a block flush with the green.
   `cup` refuses a block with nothing to rest on (air, a flower), anything under 0.2 of a block
   high (carpet, a thin snow layer, a trapdoor laid flat, a lily pad) and hollow blocks (a
   cauldron, composter or hopper). A hollow block sitting on the cup is fine: a ball stuck in it
   counts. Stand at two opposite corners of the hole: `<id> hole <n> bounds 1` and `bounds 2`.
   Out of bounds is leaving that box across the ground, or dropping more than 2 blocks below its
   lower corner.
4. `<id> enable` opens it once every hole has a tee, a cup and both corners, with the tee and cup
   inside the bounds.

**Layout edits** are a tee, a cup, bounds, and adding or removing a hole. Each bumps the course's
`rev` and clears its high scores, after a trailing `confirm` when there are scores to lose. It
also ends every round on that course at once: the players read "<Course> was changed by an
admin, so this round can't count. Your things are back." and go home. Par and the name aren't
layout. Closing or deleting a course sends anyone playing it home too. A player still on the way
to the first tee when the course is closed, changed or deleted goes straight home.

### Fresh Courses

Right after the 04:00 restart, the plugin builds a new set of courses by itself: **Easy Parkour,
Parkour and Hard Parkour** (three courses, each with its own board), **Sky Rings** (an elytra course:
a 1-2 minute loop round a huge square of sky through 20 rings with 8 rockets to spend; a white ring
means climb; a rainbow ring is a glide or a level leg, fast or one rocket), **Golf of the Week** (9
holes of four lengths, par 2 to 5) and **Tiny Golf** (3 short holes for the youngest), both with sand, ponds, trees and hills
(see "Golf v4" below), and two droppers, **Easy Dropper** and **Dropper** (see "The Dropper" below).
**Ice Boat**, a 2-3 minute run down a whole mountain, the Winding Road or the Slalom (see "Ice Boat:
the Mountain Run" below), ships switched off. By default a new set goes up **every Monday** and stays all week;
it can also change every day, or every few days (`cadence`, below). Everyone gets the same courses.
Kids earn 1 to 3 stars on each course in each set (1 just for finishing) and fill a weekly **Star
Chart**. Nothing is built by hand, and your own courses are never touched.

**Turning it on (once):** set `games.fresh.enabled: true`, then `/hcm reload`. The first set is up
within about two minutes; `/hcm games gen status` shows each course, how often they change and when
next. That's all.

**How often they change (`games.fresh.cadence`).** One setting, three kinds of value:

| `cadence` | New courses | Golf's big course is called |
|---|---|---|
| `weekly` (shipped) | every Monday at 4:00 AM (`rebuild_day` picks another day, `rebuild_at` another time) | Golf of the Week |
| `daily` | every day at 4:00 AM | Golf of the Day |
| `3` (any number of days from 1 to 28) | every 3 days at 4:00 AM, on fixed dates: counted from the first `rebuild_day` on or after 5 Jan 2026, so `/hcm games gen status` can tell you the next one and it never depends on when you changed the setting | Fresh Golf |

- Change it and `/hcm reload`: **the courses that are up now stay** until the first change day of
  the new setting (or their own end, if that comes first) - never rebuilt halfway through just
  because the setting changed. Weekly to daily: they stay until the next 4:00 AM, then change every
  day. Daily to weekly: today's stay until the next 4:00 AM, then the week's set goes up and stays
  until the next Monday. This holds across a restart. `/hcm games gen reroll` still replaces one at
  once.
- Moving `rebuild_day` works the same way, with one catch: **moving the change day later keeps
  this set until the new day comes round.** Sets are numbered (`7:38` is the week of Mon 28 Sep),
  and a new day before the next Monday would give the set that is up its own number again. That
  day is not a change, so the courses stay until the new day a week later (up to six extra days;
  accepted as is). Monday to Friday, changed on Wed 30 Sep: the week's courses stay through Fri 2
  Oct, the new set goes up on Fri 9 Oct, and from then on they change every Friday.
  `/hcm games gen status` always shows the real date ("next: Fri 9 Oct 4:00 AM").
- Anything `cadence`, `rebuild_at` or `rebuild_day` can't use (a typo, `cadence: 30`) is one WARN in
  the console and the shipped value (weekly, 04:00, the quests' week start); it never switches the
  courses off.
- Each set has its own boards, its own first-finish token and its own stars; the Star Chart is per
  week whatever the cadence.

**Where they are.** In your existing Games world (`games.fresh.world: ""` means the first of
`games.worlds`), far from spawn and high in the sky. Everything the games build stands in x
1760-9599, z 2880-10367, y 96-303: the courses and the Classics in two columns (x 6080 and x 7488,
z 4096-7967), Sky Rings' loop of sky at the top of the first (x 6080-7679, z 4096-4607, y 128-303:
each half a 512 x 176 x 512 square), Golf of the Week and Classic Golf in a column of their own
(x 8768-9599, z 4096-5119, their halves 128 x 16 x 224 from v4), the Ice Boat's Mountain Run north
of everything (x 6080-7615, z 2880-3519, y 96-271: a whole mountain, each half 480 x 176 x 640),
Classic Sky Rings to the west (x 1760-3359, z 3328-3839, the same size as Sky Rings'), the Clubhouse
and Falling Floors south of them (z 8544), and the kept courses' plots to the west (from x 1760,
z 7296). **Every place is 576 blocks (36 chunks) from every other**, a
course's own spare half included, so from any course players see only that course, whatever view
distance the server uses (the server sends chunks up to its view distance plus one; 576 blocks is
clear up to view distance 34, and Paper's largest is 32). Each course owns two halves 576 blocks
apart along x: the current course stands in one while the next is built and checked in the other,
and the switch is one database write, so nobody ever plays a half-built course and a run already
going always counts. The old half is emptied once nobody is on it.

- **Three distances.** A course isn't built within 16 blocks of a hand-built course, the world's
  spawn or `safe_spot`, nor within 32 blocks of another of the games' places (another course, a
  Classic, Falling Floors, the Clubhouse; the kept courses' area must stay 16 blocks from every
  course, or keeping is off); 576 keeps it out of sight. A place closer than 576
  still works: `/hcm games check` warns that players can see it (see "What players can see").
- **Keep this sky free ("don't build here").** Don't build anything at y 96 or above in the Games
  world between x 1760 and 9599, z 2880 and 10367 (further south if you raise `keep.max_plots`: 36
  plots reach z 12191, 100 plots z 22223). A spot with your blocks in it isn't used: that course stays
  off and says where.
- **The world border must be at least 21,000 across** (centred on 0,0; vanilla's is 60 million).
  A course, the Clubhouse or the arena past a smaller one stays off, a kept-course plot past it is
  never used, and `/hcm games check` names each.

- **Nothing of yours is ever cleared.** The first time a course uses its area, the area is checked
  block by block. If anything is there (a mountain top, a build), that course stays off and
  `/hcm games gen status` says how many blocks and where the first is: "Region has 1,234 blocks
  that aren't Fresh Courses' (first at x,y,z)". Then either run `/hcm games gen claim <course>
  confirm` to clear that area, or use a flat world (below). A course is also refused, with a line in
  the console and in status, when a hand-built course is within 16 blocks of its area, when the
  world's spawn (or `safe_spot`) is, when a hand-built course already uses its id, or when its area
  comes within 32 blocks of the Falling Floors arena (`games.falling_floors.origin`) or the Clubhouse
  (`games.clubhouse.origin`), on or off; `claim` is refused then too, so it never clears one of your
  courses, the spawn, the arena or the Clubhouse.
- **A flat world instead** (the fallback when your Games world has hills; no extra plugin needed):
  1. `/mv create games_fresh normal --world-type flat --no-structures` (Multiverse-Core 5; on 4.x
     it was `-t flat -a false`; check `/mv create --help`).
  2. `/mv modify games_fresh set gamemode adventure` and `/mv modify games_fresh set difficulty
     peaceful`.
  3. Add `games_fresh` to `games.worlds`, and to the **same Multiverse-Inventories group** as your
     Games world (see "Turning it on, and the Games world", step 4).
  4. Set `games.fresh.world: games_fresh`, then `/hcm reload`.
- **Nobody can change them.** While Fresh Courses is on, placing, breaking, buckets, signs, fire,
  pistons, explosions and the like are refused inside its areas for everyone, admins included
  ("This area is built by Fresh Courses - use /hcm games gen"). WorldEdit can't be stopped; the
  next restart (or `/hcm games gen rebuild`) puts the blocks back.
- **At every start, and after a crash,** every course is checked against its plan before it opens,
  and anything the world didn't save is put back first (the console says so: "Fresh Courses: checked
  fresh_dropper_easy in half A - 0 blocks healed; it is open."). The smallest courses are checked
  first, so the Droppers open within seconds of a restart. The Mountain Run (1,200 chunks a half) is
  checked by a sample of its chunks when the world was saved since its last full check ("... by a
  sample of N of its 1200 chunks ... - it is open; the whole half is checked once nothing else is
  being built"), so it opens within seconds too, and is checked whole a minute or so later with the
  course open (if that whole check finds anything to put back, a SEVERE says so and that "it stayed
  open"); after a crash, or when the sample finds a difference, it is checked whole first, closed
  (about a minute). Only a layout today's planner made is checked against its plan: one an older
  planner version made (or a newer one, after a rollback) gets the quick structure check instead, keeps
  its blocks, and logs one WARN ("... was made by an older version of its planner, so only its
  structure was checked; the new version builds from the next set."). A spare half known to be empty
  isn't loaded at all. A build a restart
  interrupts simply carries on after it. A course that can't be vouched for (say `trials.fall_depth` was lowered and
  one of its jumps would now send players back) stays closed and is replaced by a new one for the
  same set (a pinned course is built again from its seed), on a fresh board.
- **In that world** (`world_rules: true`): no mobs, fire or weather, no random ticks, always noon.

**A void world** (the best look: only sky round the courses, nothing below them). The plugin has a
void world built in: no ground, caves, trees, mobs or structures, the_void biome everywhere, and a 5 x
5 smooth-stone platform with a light at its spawn (0, 100, 0), there from the first load, so nobody
arriving falls. Someone who drops off a course is put back on it, as in any Games world.

1. `/mv create sky normal -g HomeCraftManagement` (the same on Multiverse-Core 4 and 5; `-g` names the
   generator, and anything after `HomeCraftManagement:` is ignored).
2. `/mv modify sky set gamemode adventure` (Multiverse-Core 5; on 4.x `/mv modify set mode adventure
   sky`).
3. Put `sky` in your Games world's Multiverse-Inventories group, or give it one of its own (see
   "Turning it on, and the Games world", step 4).
4. `games.worlds: [games, sky]` and `games.fresh.world: sky`, then `/hcm reload`. Fresh Courses, the
   Classics, the kept courses, the Clubhouse and Falling Floors are built in `games.fresh.world`;
   hand-built courses stay in `games`.

Do this **before** anything is built. Once courses stand in a world, changing `games.fresh.world` is a
move by hand (below): clear first. `/hcm games check` says for each Games world whether it is void
("Games world 'sky' is void (nothing below the courses)") and warns when a world's spawn has nothing
under it ("... someone arriving there would fall").

**After a restart.** The generator isn't saved with the world: at every start Multiverse makes `sky`
again and asks for HomeCraftManagement's generator by name, and the server hands out only the
generator of a plugin that is already running. So HomeCraftManagement starts before Multiverse-Core
(plugin.yml: `loadbefore: [Multiverse-Core]`; neither Multiverse plugin is a soft dependency), and
`sky` stays void after every restart. Nothing else changes for you: the games wait a tick for their
world, and a game going on during a stop still gives every player their own things back before
Multiverse-Inventories saves them. Make `sky` with Multiverse only (not in `bukkit.yml`, which the
server reads before any plugin is running), and check it once:

1. Make `sky` (above), stand in it, and look: nothing below the platform.
2. Restart the server. In the start-up log, HomeCraftManagement is enabled before Multiverse-Core, and
   there is no line "Could not set generator for world 'sky'".
3. `/hcm games check` still says "Games world 'sky' is void (nothing below the courses)".
4. Fly a few hundred blocks from the platform, into chunks nobody has been to yet: still only sky.

If the check says "isn't a void world" after a restart, the chunks made since then have ordinary
ground, biomes and mobs: don't build there. Make sure HomeCraftManagement's jar is this version, then
delete the world with Multiverse (`/mv delete sky`, then confirm) and make it again (step 1 of the list
above).

**When an update moves or grows an area** (v4: Golf of the Week and Classic Golf grow to 128 x 16 x
224 and move to x 8768; the Ice Boat's Mountain Run grows to 480 x 176 x 640 and moves north to z
2880; Sky Rings v3: Sky Rings grows to 512 x 176 x 512 where it stands, at x 6080, z 4096, and Classic
Sky Rings, the same size, moves west to x 1760, z 3328; the Long Drop: the Dropper and Classic Dropper
grow to 64 x 144 x 16 at the same spot), nothing is asked of you. Config revisions 21 and 25 move each
shipped spot you never changed (the console: "Config migration: the bigger Golf v4 and Mountain Run v2
areas get their new spots (Golf of the Week [7488, 160, 4096] -> [8768, 160, 4096]; ...)", and "...
the bigger Sky Rings areas get their new spots (Classic Sky Rings [6080, 128, 4992] -> [1760, 128,
2880])"). Sky Rings itself keeps its spot: its old 128 x 176 x 320 course is emptied and the big loop
is built over it, in 2-3 minutes after the restart ("fresh_rings's area changed with this version ...
emptied by itself"). Config revision 25 also changes the Dropper's mix you never changed ("Config
migration: the Dropper's shipped mix EEMMH becomes EEMHX (level 5 is the Long Drop)"; a mix of your own
stays, with one WARN naming `/hcm games gen mix fresh_dropper EEMHX`; a mix set by that command wins
over the file as always, and one with no X gets a WARN at each start naming the same command, so run it
again if you want the Long Drop there), and the taller halves need
no spot change: the Dropper is rebuilt where it stands, its old 64-tall area emptied first, pools
before walls. An origin you set yourself stays, with one
WARN naming it and the shipped spot, and the course grows in place there if it fits (`/hcm games
check` says if it doesn't). A `half_gap: 32` that 0.35's layout wrote goes with its old spot; one beside
0.36's spot is yours and stays, with one WARN (its spare half is then in sight: take `half_gap` out for
the shipped 576). At the restart the old course stays closed where it stood (an INFO,
"Fresh Courses: fresh_golf's course from before this version stays closed in its old area; a new one
is built in its new area once that is checked.", and `/hcm games check` reads "Golf of the Week: area
fits, moving to its new area, its new course is on its way"), and a new one is built at the new spot,
in the other half from the old live one: this set's next course, on a fresh board (its set key gains an
`r1`, like `7:38r1`), and a first-finish reward isn't paid twice ("Fresh Courses: fresh_golf stands in
its new area now (...): a new course for ... on a fresh board; its first-finish reward isn't paid
twice."). A course that was off (Ice Boat ships off) stays off, and its next preview or build goes to
the new spot. Its old area is emptied by itself: only once nothing else is being built (so the course is down as briefly as
it can be), the water drained before any wall goes, and only the plugin's own blocks taken away
(anything else is left where it is and listed, and is yours to take away by hand once the area is
let go). Anyone standing in an old area is moved out first, except someone playing on the course's own
new halves; someone who logged out over an old area and comes back after it was emptied is moved to
safety before they can fall ("Fresh Courses: <name> joined over an area that was emptied while they were
away (...): moved to safety before they fell."). Nothing is written if something of yours, a kept
course, the Clubhouse or the arena is within 16 blocks of the old area: it stays guarded and listed,
with one WARN. `/hcm games check` shows each old area ("Golf of the Week moved to its new area; its old
area is empty") and what is in the way of one; `/hcm games gen tidy <course> confirm` (also called
`retire`) empties one by hand. A stop in the middle is finished at the next start. An emptied area stays
guarded until the world has been saved twice (Paper's autosave, every 5 minutes by default) or the next
start finds it still empty; only then is it let go. If the server is killed before that save, the old
blocks come back with the world, and the next start empties them again (a WARN says so). If config.yml
can't be written at the update (a read-only file, a full disk), the areas that update moves stay where they were
built, closed, and nothing is built or emptied for them until it can: the console says why (SEVERE),
and `/hcm games check` has a FAIL for each ("…: config.yml couldn't be saved at this update …", fix: "make
config.yml writable (the SEVERE at the start says why it couldn't be saved), then restart; nothing is
built or emptied there meanwhile"). Fix the file and restart (or `/hcm reload`): the areas then move as
at a normal update, with no "moved" WARN.

**Moving an area by hand.** Nothing you set moves by itself: a place stays where it was built until you
empty it and give it another spot. Change an `origin` (or `half_gap`, or `games.fresh.world`) without
emptying first and the course is treated as a new one: a new course on a fresh board at the new
spot, and the old blocks left standing (a Dropper's or a golf course's old area stays guarded, its
water with it, until you empty it with `/hcm games gen tidy <course> confirm`, which drains it first:
status says "drain first").

- **A Fresh course:** `/hcm games gen clear <course> confirm` (both halves emptied, water first, and
  the course switched off; its board and stars stay). Then change `games.fresh.slots.<course>.origin`
  (and take out its `half_gap`, or set it to 576), `/hcm reload` and `/hcm games gen on <course>`: the
  new area is checked empty and the next course is built there.
- **A Classic:** `/hcm games gen unrecall <classic> confirm` (it empties both halves once nobody is on
  them) and wait for the console's "<classic>'s halves are empty" (status says "empty"). (Classic Sky
  Rings' move west with Sky Rings v3 was the update's, not yours: nothing to do.) Then change
  `games.fresh.classics.slots.<classic>.origin` (and its `half_gap`) and `/hcm reload`: the console
  says "Its old halves were emptied first", and the next recall checks the new spot empty and is
  built there. Changed before its halves are empty, it WARNs and leaves the old halves as they are (a
  Classic Dropper's or Classic Golf's stay guarded until `/hcm games gen tidy <classic> confirm` empties
  them, water first).
- **The Clubhouse** (`games.clubhouse.origin`) and **Falling Floors** (`games.falling_floors.origin`):
  change the origin and `/hcm reload`. The new box must be empty; the old room's or arena's blocks stay
  where they are, for you to take down.
- **Kept courses** stay where they were kept. `keep.area` and `keep.plot_gap` only place the courses
  kept from then on.
- **A typo in a spot** (say `half_gap: "32"` in quotes, or an origin with a word in it) never moves
  anything: that course or Classic stays where it stands, switched off (even after `/hcm games gen on`),
  until the value reads again; the WARN names the key and `/hcm games gen status` says why. A bad
  `enabled` or tier switches the course off where its origin puts it. An unreadable
  `games.clubhouse.origin` or `games.falling_floors.origin` closes that room until it is fixed. Nothing
  is ever built at the shipped spot in its place. (A key that is missing is different: the next start
  fills it in from the shipped config.yml. On a server that kept 0.35's spots, don't delete an `origin`
  or `half_gap`, or write a course as a bare `false`: write the value you want instead.)
- A spot 576 blocks from every other place (x and z) is out of sight; `/hcm games check` shows what
  can still be seen. The shipped spots (config.yml) are all free once nothing else is built there.

**What players can see** (`/hcm games check`, after the Clubhouse). One OK line per Games world (void
or not), a WARN for a spawn with nothing under it, then the view distance the server really uses (the
largest of the Games world's view and send distances and every online player's send distance there;
the server's own when the world isn't loaded), then either "Nothing else built by the games can be
seen from any course, the Clubhouse or the arena (view distance 10; the closest two places are 36
chunks apart, clear up to view distance 34)" or one WARN per pair of places close enough to see each
other, nearest first (at most 8, then "...and N more"), like "From Tiny Golf, players can see the
Clubhouse (9 chunks away; view distance 10)", each with how to move one by hand, and the view distance
that would hide them when there is one. Places are the courses' and Classics' halves, the kept
courses' plots, the Clubhouse, the arena, the Race Night stands set for kept and hand-built courses
("From the Race Night stand of "Cool Jumps", players can see Sky Rings", fixed with `/hcm games event
stand <course> set` nearer its course), the world's spawn and `safe_spot`. Two spots where nothing is
built (the spawn, `safe_spot`, a stand) are never a pair, nor is a stand and its own kept course. It is
never a FAIL: a course that can see another still works.

**Coming from 0.35 (a server that already built).** At the first start after the update, before the
games start, the plugin looks in its database for anything 0.35 built: a Fresh set or a claimed area,
a Classic holding a recall, a kept course, the Clubhouse or the arena claimed. **If there is anything,
every Games place keeps its 0.35 spot and shape:** config.yml gets the 0.35 origins written out,
`half_gap: 32` under each course and Classic and `keep.plot_gap: 0`, and the console WARNs once.
Nothing is moved, rebuilt or rerolled; boards, codes and kept courses stay as they were. `/hcm games
check` then says so ("This server had built Games places before the update, so on 30 Sep 2026 every
one kept its 0.35 spot and shape") and lists which places can see each other, each with how to move
it by hand (above). If nothing was built, every spot you never changed takes the new layout; one you
set yourself stays, with `half_gap: 32` (or `plot_gap: 0`) so its shape stays too, and a WARN names
it. A fresh install needs none of this: its config.yml is the new layout. The answer is found once and
stored (`gen.layout.guard` in `hcm_meta`); a stop halfway just finds the same answer at the next
start, and the games don't start until it is stored. If config.yml can't be written at that start (a
read-only file), the console says so and the games stay off until it can: they never start on a file
that doesn't hold the answer yet. Never delete the `gen.layout.guard` row: if it is ever damaged the
console names the word to write back (`legacy|...` or `new|...`). `/hcm config reset games` (or
`games.fresh`, `games.clubhouse`, `games.falling_floors`, ...) never puts the new spots in: it leaves
every `origin`, `half_gap`, `keep.area`, `keep.plot_gap` and the Games worlds as they are (the dry run
lists them as kept).

**Stars and tokens.** Parkour and Sky Rings: 3 stars under the gold time, 2 under the silver time
(both fixed when the course is made, from its expert time: see `stars`), 1 for finishing. Sky Rings'
expert time is 0.8 x the autopilot's own flown lap, and it has star factors of its own (`stars.rings`:
gold 1.4, silver 2.0, so about 1:22 and 1:57 on easy). Golf: 3 at
par or better, 2 within one stroke per three holes over par, 1 for finishing. Only a counted run
earns stars. The first counted finish of each course in each set pays from `rewards`, about a token a
minute of first-time play: weekly Easy 10, Parkour 15, Hard 20, Sky Rings 15, Golf of the Week 25,
Tiny Golf 10, Ice Boat 15, Easy Dropper 10, Dropper 15 (a set pays 120, or 135 with the boat); daily
Easy 5, Parkour 8, Hard 10, Sky Rings 8, Golf 12, Tiny Golf 5, Ice Boat 8, Easy Dropper 5, Dropper 8;
every 2 to 6 days, in between (`round(daily + (weekly - daily) * (days - 1) / 6)`: Parkour every 3
days pays `round(8 + 7 * 2 / 6)` = 10). A finish pays by its own set's length: after a switch from weekly to daily, a finish on the
weekly set still up pays the weekly amount, and the first daily set pays the daily one. A second
finish in the same set, or a finish on a reroll of it, pays no second first-finish token. A course's
first finish ever pays the usual first clear once; golf pays par and holes-in-one once per set. The
Star Chart pays each goal its own tokens: at 6 stars (+5) and 12 stars (+10) a week when weekly, 10
(+5) and 25 (+10) when daily, and in between for 2 to 6 days - never above 80% of what the week's
courses can give. A run's stars go on the chart of the week it is played in, even when its set
began the week before. **A week's goals are fixed** the first time they are shown or paid, so
switching a course off (or the cadence) mid-week changes next week's goals, not this week's - even
when that leaves the top goal above 80% of what the courses still on can give (accepted: goals never
move under a player's feet).

**All or nothing.** The daily caps still apply, and no shipped amount is above a cap that pays it:
a reward paid whole must fit every cap it counts toward, and when one doesn't (a cap lowered, a
reward raised), the console WARNs once at load, naming both keys ("games.fresh.rewards.clear_weekly.
fresh_golf 25 is more than games.golf.daily_cap 20, so it can only ever pay 20 - raise the cap or
lower the reward"). It only warns: nothing is changed or closed. A set's
first-finish token and a Star Chart goal are paid in full or not at all: if what is left of today's
caps (the course game's or the server's) is smaller than the reward, nothing is paid and nothing is
used up, and the player reads once "You've reached today's token limit - finish it again another day
this week for its tokens." when the set is weekly (every 2 to 6 days: "... finish it again another
day before the courses change for its tokens."; daily, where the set has no other day: "You've
reached today's token limit - your time and stars still count!"; a Star Chart goal always reads the
weekly line). A finish on another day of the same set pays it (a goal: any counted
finish later that week). Every other reward keeps paying what is left of the caps. The parkour, Sky
Rings, Ice Boat and Dropper courses share `games.trials.daily_cap` (40 a day), the golf courses
`games.golf.daily_cap` (50), the Star Chart `games.fresh.daily_cap` (15, both weekly goals in one
day), and every skill game together `games.skill_daily_cap` (60). So a player who plays a whole
weekly set in one day earns at most 60 tokens that day (plus the once-ever first clears), and the
rest waits on the other days of the week: Parkour 15, Hard Parkour 20 and Golf of the Week 25 make
60, and a finish that doesn't fit whole after that pays on another day of the set.

**What players see.** `/hcm play fresh_courses` (the Fresh Courses tile on the Courses and Golf
tabs) opens "This week's courses - Mon 28 Sep-Sun 4 Oct" ("Today's courses" when daily, "The
current courses" for any other cadence): one tile per course, whose NAME carries the player's stars
in this set, a golf course's holes and par, and its **course code** ("Hard Parkour - ★★☆ · Course
code HARD-40"); then the four Classics (Classic Parkour, Classic Sky Rings, Classic Golf and
Classic Dropper: a course an admin brought back, one being built, or empty
with the tip "Loved an old course? Tell an admin its course code..."), the Star Chart (this week's
stars, the next goal and what it pays) and How stars work. Every line follows the cadence: "This
week's best", "Your best this week", "First finish this week: +10 tokens", "(new this week)" on a
course's Courses-tab tile and "(last week's)" while the new set is still being built; "today" only
when daily. A finish ends with the course code in chat ("Course code HARD-40"), and the course and
result screens show it in their header's NAME. `/hcm play fresh_parkour_tiers` is "Parkour Levels".

| Key | Default | Meaning |
|---|---|---|
| `fresh.enabled` | `false` | Fresh Courses' switch (also needs `games.enabled`) |
| `fresh.world` | `""` | The world they are built in; `""` = the first of `games.worlds` (it must be listed there) |
| `fresh.cadence` | `weekly` | How often the courses change: `weekly`, `daily`, or a number of days from 1 to 28 (like `3`). Junk: one WARN, weekly |
| `fresh.rebuild_at` | `"04:00"` | When a new set starts (`clock.time_zone`, in quotes); keep it at a restart |
| `fresh.rebuild_day` | `""` | The day a weekly set starts (`"monday"`); `""` = the quests' week start (`arcade.quests.week_starts`). Other cadences count their days from it too. Moving the change day later keeps this set until the new day comes round (see above) |
| `fresh.startup_delay_seconds` | `60` | After the server is up, before the first build |
| `fresh.avoid_before_restart_minutes` | `15` | No build starts this close to one of `games.restart_times` |
| `fresh.retry_minutes` | `30` | A failed build is tried again after this |
| `fresh.max_tries_per_day` | `4` | Tries per course per day; after that the last course stays up until the next day |
| `fresh.clear_wait_minutes` | `20` | How long a player still on a course the next build needs gets (after a second quick reroll only) |
| `fresh.keep_days` | `35` | Course boards and star rows older than this are pruned; each course always keeps its last 8 sets (Star Charts: 12 weeks) |
| `fresh.world_rules` | `true` | No mobs, fire, random ticks or weather in that world; always noon |
| `fresh.safe_spot` | `""` | "x y z" where people standing in a building area are moved; `""` = the world's spawn |
| `fresh.daily_cap` | `15` | Most Star Chart tokens a player earns a day (a goal is paid whole or waits for another day that week) |
| `fresh.announce` | `true` | When a new set is up, each player reads one chat line about it, once per set: "New courses this week! Easy, Parkour, Hard, Sky Rings, Golf and Dropper - /hcm play" ("today" when daily, "new every 3 days" for 3). It waits until every course of the set is up (or 15 minutes after the first), for players in a world the games are played in and not in a world game, and until a screen is closed (or a minute). Players who log in later read it a few seconds after joining. `/hcm play news off` turns it off for one player; `false` for everyone |
| `fresh.rewards.clear_weekly.*` / `fresh.rewards.clear_daily.*` | see above | Each course's first-finish tokens at a weekly and at a daily cadence; other cadences are worked out from the two. Paid whole or not at all (on a day whose caps can't hold it all, nothing is paid and it waits for another day of the set). An amount bigger than a whole day's cap (the paying game's `daily_cap`, or `games.skill_daily_cap`) pays that cap once; the plugin WARNs at load when the configured cadence's amount is bigger than either |
| `fresh.star_goals.weekly` / `.weekly_tokens` | `[6, 12]` / `[5, 10]` | The weekly Star Chart goals and what each pays, at a weekly cadence (a week's goals are fixed once shown: a change counts from the next week) |
| `fresh.star_goals.daily` / `.daily_tokens` | `[10, 25]` / `[5, 10]` | The same at a daily cadence |
| `fresh.budget.*` | `500` / `5000` / `4` / `4` / `2` / `40` | Blocks per tick online / idle, ms per tick, snapshots per tick, chunk loads at once, and the average tick time (ms) above which building pauses (it goes on below 3/4 of it) |
| `fresh.stars.gold.*` / `fresh.stars.silver.*` | easy 2.0 / 3.0, medium 1.5 / 2.2, hard 1.25 / 1.8 | The 3-star and 2-star times as a factor of each course's expert time (tune after the first week) |
| `fresh.stars.rings.gold` / `.silver` | 1.4 / 2.0 | Sky Rings' and Classic Sky Rings' own factors on every tier (their expert time is a flown lap, so easy's 2.0 / 3.0 gave every clean run three stars). Set them to 2.0 / 3.0 for easy's |
| `fresh.slots.<course>` | see config.yml | Each course: `enabled`, `tier` (or `mix` of golf holes, E/M/H) and `origin` (x y z of its area, x and z a multiple of 16). Move one by hand only (see "Moving an area by hand") |
| `fresh.slots.<course>.half_gap` | not set (576) | Optional: blocks between a course's two halves along x (32-4096, a multiple of 16). 576 keeps the spare half, where the next course is built, out of sight; a server that built in 0.35 has `32` written |
| `fresh.slots.fresh_boat.style` | `random` | Which Mountain Run v2 the Ice Boat makes: `random` (each week's own, the Winding Road or the Slalom, about half and half; the Winding Road every week while Race Night is on), `road` (always the Winding Road) or `slalom` (always the Slalom; Race Night then holds no night on it, and `/hcm games check` says so). Anything else: one WARN, random. A week already built keeps its style: a change counts from the next build (`/hcm games gen reroll fresh_boat confirm` makes one now) |

The courses (their ids are also their `/hcm play` ids): `fresh_parkour_easy`, `fresh_parkour`,
`fresh_parkour_hard`, `fresh_rings`, `fresh_golf`, `fresh_tiny_golf`, `fresh_boat` (off), and the
droppers `fresh_dropper_easy` and `fresh_dropper` (on, with the rest of Fresh Courses; see "The Dropper" below).
`/hcm play fresh_courses` opens the Fresh Courses screen and `/hcm play fresh_parkour_tiers` the
parkour level picker.

**Picking a good course.** Don't like how this week's came out? **Regenerate it**:
`/hcm games gen regenerate <course> confirm` (or `retry`, the same as `reroll`) makes a new one
for this week on a fresh board; anyone on the old one finishes first, and a running Weekly Cup there
is called off and refunded. Or find next week's a week early: `/hcm games gen preview <course> next`
builds a candidate for next week (next week's tier or mix, a random seed it tells you) in the spare
half, where nobody can play it; `/hcm games gen test <course>` takes you round it on a test run (its
real start, checkpoints, finish, clock and kit; nothing is recorded or paid; golf is walked with
`tp <course> idle`); don't like it, preview next again for another; like it,
`/hcm games gen choose <course>` makes it next week's course. Monday 4:00 AM it goes up as usual, on
fresh boards with its own course code (the website shows its code and seed), with almost nothing
left to build, and the week after goes back to normal. `/hcm games gen unchoose <course>` changes
your mind; `/hcm games gen status` shows "next set: chosen seed ...". The same tools are on each
Fresh course's own screen for admins: the **Admin tools** item (bottom left) opens "Make a new
course now (regenerate)", "Build one to try (preview)", "Build next week's to try (preview next)",
and once a preview stands "Try the preview (test run)", "Use it now (promote)" and "Use it next week
(choose)"; regenerate, promote and choose ask "Sure?" first. A Yes acts only on the preview its Sure
screen showed: if a new one was built while it was open, nothing happens and it says so; and promote
and choose wait while the course is being built (its name says so). A pick that a later change
drops (another tier, a fall depth that shapes it differently, a moved rebuild day, in config or by
command) says so on the Admin tools and in `status` until its week is over or you pick again, across
restarts. Players never see them.

**Trying a course that is switched off** (new in 0.36, for Ice Boat, which ships off). `preview`,
`preview next`, `test` and `tp <course> idle` work on a Fresh course that is switched off (Fresh
Courses itself must be on). The first preview checks and claims its area like a first build would
(foreign blocks: "Region has N blocks that aren't Fresh Courses' ... - /hcm games gen claim <course>
confirm clears them"), builds into the spare half and never opens it: every reply ends "<Course> stays
off: only an admin's test run can play the preview, and nothing is recorded or paid. Switching it on
(/hcm games gen on <course>) opens its own course for this set, not the preview." `promote` and
`choose` need the course on (they say what to do instead), and the Admin tools leave out "Use it now"
and "Use it next week" while it is off. `on` builds the set's own course in the spare half, over the
preview, and opens it once built ("Ice Boat is on. Its course for <set> is built next, in half A over
the preview there, and opens once it's built."); a preview still on its way is dropped. To open on a
course you have ridden: `plan <course>` names this set's seed, `preview <course> <that seed>`, `test`,
then `on` builds that same course. A restart forgets a preview made while off (its blocks stay):
preview again before `test`.

**Commands** (`hcm.games.admin`). `reroll` (and `retry`/`regenerate`), `clear` and `claim` (to clear
an area) need `confirm`; `promote` needs it when the course's board already has times, and `choose`
when it would replace another pick. `reroll`, `preview` (and `preview next`), `test` and `promote`
are refused within `avoid_before_restart_minutes` of a restart. Every change is logged with who made
it.
The course and golf editors refuse a generated course ("This course is made by Fresh Courses - use
/hcm games gen.") and anything of a hand-built course within 16 blocks of a Fresh Courses area: a
point, a checkpoint or finish with its radius, a golf hole's whole bounds box.

| Command | What |
|---|---|
| `/hcm games gen status [course]` | First how often the courses change and when next ("weekly (Mondays at 4:00 AM) · next: Mon 5 Oct 4:00 AM (in 6d 14h)"), then each course: on or off, its tier or mix, which set is live (and its key, like `7:38`), its half, rev and seed, who is playing it, and the last build (plan time, blocks, ticks, chunks, verify). With a course (e.g. `/hcm games gen status fresh_boat`): its set's key and end, its area and pin too; for Ice Boat also its style rule ("style random: each week's own (Winding Road or Slalom); this set's is the Winding Road") and the server's ice values ("ice on this server: packed 0.98, plain 0.98, blue 0.989; snow 0.6, smooth sandstone 0.6", yellow and ending " - the planner's model assumes 0.98 / 0.989 / 0.6" when one differs). The overview (no course) shows neither. A course an update moved adds its old area's state ("its old area (...) is emptied by itself once nothing else is being built") |
| `/hcm games gen plan <course> [seed\|next]` | A dry run, no blocks: what a build would make (its blocks, hash and the planner's own summary), for this set or the `next` one |
| `/hcm games gen preview <course> [seed]` | Build a new course into the spare half without switching, to try it (`test`) or walk it (`tp <course> idle`). The next scheduled build clears it away (unless it was chosen: see `choose`). Works while the course is switched off too: the first one checks and claims its area, and the course stays closed (see "Trying a course that is switched off") |
| `/hcm games gen preview <course> next [seed]` | A candidate for the NEXT set: its tier or mix and settings, and a seed (random unless you give one; the reply says it), in the spare half. Previewing again replaces it |
| `/hcm games gen preview fresh_boat [next] [seed] style:road\|slalom` | Ice Boat only: a preview of that Mountain Run v2 style (the word goes anywhere after the course). The seed is picked to be that style; a seed you type is used as typed, with a note when it is the other style. Every Ice Boat preview reply says which it is ("... is on its way into half A. It is the Slalom.") |
| `/hcm games gen test <course>` | A test run on the preview: its real start, checkpoints, finish, clock and kit (the Dropper offers its practice drop as usual). Records nothing: no board, token, star, Cup time, quest or achievement. Refused with no preview ("No preview yet - /hcm games gen preview <course> first"), near a restart, and while the course is off for a problem ("Ice Boat is off: Region has ..."); a course that is only switched off can be tested. Golf previews are walked instead (`tp <course> idle`) |
| `/hcm games gen promote <course> [seed] [confirm]` | The preview (of this set) becomes the current course, on a fresh board. With a seed, only while the preview is still that seed (what the Admin tools' Yes sends). Refused while the course is switched off |
| `/hcm games gen choose <course> [seed] [confirm]` | The preview's seed becomes the course of exactly the next set: it goes up at the scheduled change on fresh boards, with its own course code and seed on the website, and the set after goes back to its own seed. Kept across restarts (the spare half keeps the chosen preview, which is checked again after a restart, so the change has very little to build). `confirm` when it replaces another pick. With a seed, only while the preview is still that seed. The pick is built at the change as it was tried, even when its seed is the live one's. Refused for a Classic, while the course is off or being built, with no preview, or when the preview was built at another tier, mix or (medium and hard parkour) fall depth. A waiting pick is dropped if the tier or mix changes, if a `fall_depth` change would reshape it, or if a `cadence` or `rebuild_day` change moves the next set. You, the console, `status` and the Admin tools are told (the last two until that set is over or you pick again, across restarts), and you choose again. Its pin, if any, comes back after it |
| `/hcm games gen unchoose <course>` | Cancel the pick: the next set gets its own new course |
| `/hcm games gen reroll <course\|all> confirm` | A new course for the current set, on a fresh board; anyone playing the old one finishes there, and a running Weekly Cup on it is called off and refunded. No second first-finish token |
| `/hcm games gen retry\|regenerate <course\|all> confirm` | The same as `reroll` |
| `/hcm games gen rebuild <course>` | Check the current course against its plan and put back anything missing (same course). After a `clear`, its area is checked for other blocks first and a new course is built |
| `/hcm games gen on\|off <course>` | Open or close one (kept across restarts). `off` ends runs on it ("Easy Parkour is closed for now."); its blocks stay |
| `/hcm games gen tier <course> <easy\|medium\|hard>` | Its difficulty from the next build (kept across restarts). A change drops a waiting pick: choose again |
| `/hcm games gen mix <golf course\|dropper> <E, M and H>` | The big golf course's or Tiny Golf's holes, or a dropper's levels, from the next build (like `EEEMMMMHH`, `EEMHX`; a dropper may hold an X, the Long Drop, where its half is 144 tall: the Dropper's, not Easy Dropper's). A change drops a waiting pick: choose again |
| `/hcm games gen pin <course> <seed\|live> [days]` / `unpin <course>` | Keep a good course: the same blocks in every new set (each on fresh boards) until unpinned, or for that many days. A pin ends by itself after its days; one made before a plugin update that changed that course's generator is ignored (the console and status say so). `pin <course> live` is refused, and nothing is pinned, when the course up now was made by an older planner (after an update: "... so it can't be made again after the update"); it stays until its set ends, and `/hcm games gen keep <course> current <new-id> confirm` keeps it for good. A typed seed that an archived set of an older planner was made from is pinned, with a warning: the pin makes a new course from that seed, and the reply says how to have the old one back as it was (`recall <code>`, or `keep`) |
| `/hcm games gen tp <course> [live\|idle]` | Go to the current course, or the spare half |
| `/hcm games gen claim <course> [confirm]` | Count what is in a new area; with `confirm`, clear it and let the course use it (refused while a hand-built course or the spawn is within 16 blocks) |
| `/hcm games gen clear <course> confirm` | Empty both halves and switch the course off (do this before moving a course's `origin`: see "Moving an area by hand") |
| `/hcm games gen tidy <course> [confirm]` (also `retire`) | The old area a course (or Classic) left when an update moved or grew it, or an owner's move left: lists it, and with `confirm` empties it now (only the plugin's own blocks, water first; anything else stays and is listed). An area an update moved is emptied by itself, so this is the fallback (see "When an update moves or grows an area") |

The overrides (`on`/`off`, `tier`/`mix`, `pin`, `choose` (a one-set pin), rerolls per set, the claimed area, and the schedule
with when it was first seen) live in `hcm_meta` under `gen.*`, with (from 0.37) an area an update left
behind (`gen.<course>.old`, with the sizes it was claimed at; marked emptied until the world is saved),
the last one emptied (`gen.<course>.retired`, shown in `/hcm games check` for 14 days) and what is known
to be on disk in each half (`gen.<course>.ondisk`, for the quick boot check). Generated courses are ordinary
`game_courses` rows with a `gen:` block (its `day` is the set's first day, its `cadence` the set's
length), and their boards are ordinary `game_scores` rows: `gfresh:<course>:<set>` (that course's
board for one set; the set is `<days>:<number>`, like `7:38` for the week of 28 Sep 2026, so a daily
and a weekly set never share one), `gstars:<course>:<set>` and `gweek:<week>` (the Star Chart). No
new tables.

<!-- ---- Golf v4 (GOLF-V4-SPEC) ---- -->
#### Golf v4

New in 0.37 (golf planner algo 4): **Golf of the Week and Classic Golf have real hole lengths, every
club has a job, and par is honest.** In 0.36 every hole had to fit a 20 x 40 plot, so its lane was
12-20 blocks long. The clubs roll Tap 2, Putt 4, Chip 6, Swing 9 and Drive 13 blocks on flat turf, so
Swing and Putt played every hole, Drive was never needed, and a first-time player shot two under
par. The clubs are unchanged; the holes grew. Hand-built golf courses don't change at all.

| Length class | Par | Path, tee to cup (every hole stays inside its class's band; most measure near its short end) | What it is |
|---|---|---|---|
| S | 2 | 8-12 | A short straight, sometimes with a hump, sand, a tree, a ramp, an island green or a pond to look at |
| M | 3 | 16-25 | A longer straight or a dogleg with a piece: sand, a hill, a creek, a pond, trees, ice, terraces, two ways, the volcano; a guarded par 3 |
| L | 4 | 27-38 | A dogleg, a Swing layup (two legs, or three: an S-bend after it), a Chip layup, an S-bend or a long straight with a piece |
| X | 5 | 40-52 | Two or three legs: S-bends, long doglegs, a hairpin, a Swing layup; or a long straight of 44-50 with a bunker and a hill |

- **Measured lengths** (300 weekly courses): par 2 holes are 7-13 blocks (median 9), par 3s 15-25
  (most 16-21), par 4s 26-34 (most 26-31), par 5s 39-45 (most 39-42), and the long straight par 5
  44-50. A hole measures its par near the short end of its class's band: a first-timer pays a stroke
  for every awkward corner, so a longer routing measures a par more and is drawn again. Courses run
  about 190-225 blocks.
- **The mix keeps its meaning.** A mix's Easy holes take the lengths S, S, M in turn, its Medium holes
  M, M, L, L and its Hard holes L, X (X, X one time in three), shuffled within each tier. Golf of the
  Week's `EEEMMMMHH` gets S2 M3 L3 X1 or S2 M3 L2 X2, about par 30-31. (Tiny Golf's Easy holes take S,
  M and one more of either.)
- **Every club has a job.** Drive off the tee on the long holes. Swing to **lay up** short of a corner
  pond: on a Swing layup a Drive aimed across the corner splashes and a Swing stops at the elbow; on a
  **guarded par 3** the tee shot is a Swing past a corner pond, with water behind the green too. Chip
  on a **Chip layup** (a rock at the inner corner keeps your aim straight on, so a Swing reaches the
  pond and a Chip doesn't) and for approaches. Putt and Tap on the green. Every green on a 40 x 64
  plot has 4 rows of **run-out** behind the cup, so a Drive at the cup rolls on past instead of
  banking back in off the wall. Every course of 7 holes or more is dealt one Swing layup and one Chip
  layup, and about every other course a guarded par 3 (each at most once; the Swing layup is a par 4
  unless only a par 5 can take it, and never makes both par 4s layups), each checked on the real ball physics along the line a first-timer
  actually aims, and the planner draws holes again until a first-timer chooses Putt, Chip and Swing at
  least 4% of the time each (the summary's `clubs:` line says "met", or "MISSED" if it never could; a
  course is never held back for it). A first-timer with only Tap, Putt and Drive in the bag takes
  strokes more on every course: the middle clubs are worth having.
- **Honest par.** Par is what a first-time player usually takes. A model first-timer plays every hole
  64 times on the real ball physics (it aims at the furthest point of the lane it can see, picks the
  club that ends nearest the cup, takes the wrong club one time in four, and aims a few degrees off),
  and par is its average, rounded, which must be the hole's class par. Every hole's par is its class
  par: the planner balances the course by drawing holes again, each time to a shape the course
  doesn't already have, until its total is within one stroke of the summed averages (it aims for
  0.6). A first-time player scores about half a stroke over par. The sloppy kid player still always
  finishes within par + 2, never wet, always on the lane.
- **No hole twice.** A course never has two holes of the same design and shape (mirrored or not), nor
  the same design twice in a row.
- **Tee signs:** Adventure Golf's (below), plus "Lay up short / of the water" (every layup and the
  guarded par 3), "Dogleg / left" or "Dogleg / right" (the way it turns as you face it from the tee)
  and "Three legs / use every club".
- **The same block rules as Adventure Golf:** sand slows the ball, ponds and the creek are in play
  only on Medium and Hard holes, trees, walls where a ball could reach, the wobble rule, and a ball at
  rest over water has fallen in (see [Adventure Golf](#adventure-golf)).
- **The plots** are 40 x 64, 4 apart in a row and 16 between rows, three to a row: 9 holes need a
  128 x 224 half, so Golf of the Week's and Classic Golf's halves are 128 x 16 x 224, at x 8768 (see
  "Where they are").
- **Tiny Golf stays as it was:** 3 short holes on its 20 x 40 plots in its own small area (64 x 16 x
  48, where it was), par 2-3, and never water in play, whatever its mix. Its holes come from the same
  designs, at their shortest (S and M holes only), with its one-row greens, and its
  par is what a young child usually takes: the kid player always finishes within par + 1.
- **Older layouts keep their rules and their size.** An Adventure Golf course (algo 3), live,
  archived, recalled into Classic Golf (it stands in a corner of the bigger half) or kept, keeps its
  own 20 x 40 plots, its par and the 2:00 hole clock. A `seed:` recall or keep of an Adventure Golf
  edition makes the same holes again, at their own 64 x 128 size (Tiny Golf's 64 x 48), with the frozen
  Adventure Golf planner, so its board and records are truly its own. Only an edition whose version has
  no frozen copy (0.35's algo-2 golf) is made by today's planner: the reply says so ("made again with
  today's golf (v4): not the same holes"), a recall of one keeps the original's board, and a keep of one
  starts on an empty board. A kept Golf v4 course fits a keep plot and keeps its longer hole clock, and
  `/hcm games golf <id> info` says what a kept course was kept from ("Kept from Golf v4: its smooth
  sandstone plays as sand, a ball that stops over water falls in (+1, back to its spot), and a group's
  hole clock grows with par, as when it was made." or "Kept from Adventure Golf: ...").
- **Golf together:** the hole clock grows with par on a Golf v4 course: 2:00 for par 2 and 3, 2:30
  for par 4, 3:00 for par 5 (see "Golf together" in [Mini golf](#mini-golf)).
- **Planning** runs on the planner thread and takes a few seconds a course (every putt simulated is
  counted work, so a seed gives the same course on any host). `/hcm games gen plan fresh_golf` shows:
  - "Golf of the Week: 9 holes, par 31, ... putts simulated (golf v4: par from the first-timer, ...
    over the course; every hole its class's par; kid within par + 2)";
  - one line per hole: its class and recipe, its legs, the first-timer's mean, E (the fewest putts
    found), par, K (the kid's worst) and the try, then its features; a hole drawn again to balance
    the course or for the club gate says "(try N, drawn again to settle the course)". A moved par is
    rare (an M hole at exactly 26 blocks raised to par 4, about one course in 300) and reads "(its
    class's 3, a stroke up to balance the course)"; for example "hole 8: L L_LAYUP_BEND 8 up, 11
    across, 13 up, a corner pond 3 deep, 8 along - mean 4.16, E 3, par 4, K 5 (try 2); water, layup,
    three legs";
  - "quota: water 2/2, sand 1/1, height 2/2, trees 1/1, big drop 1/1, layup 1/1, chip layup 1/1,
    guarded par 3 1/1, three legs 1/1, two legs 3/3 (deal ...)" (guarded par 3 0/0 on a week
    without one);
  - "clubs: Tap ..%, Putt ..%, Chip ..%, Swing ..%, Drive ..%; Putt, Chip, Swing 4%+ each: met": how
    often the first-timer chose each club.
- **No new settings.** Lengths, recipes, par and the quota are part of the planner's version, so a pin
  or a pick always names the same blocks.

**Verify in game**

1. `/hcm games gen plan fresh_golf`: 9 holes, par about 30-31, the classes S, M, L and X, a quota
   line and a `clubs:` line ending "met".
2. On a "Lay up short / of the water" hole, a Drive from the tee aimed across the corner splashes; a
   Swing (a Chip on a short layup) stays dry.
3. A "Dogleg left" or "Dogleg right" sign matches the way the hole turns.
4. Tiny Golf: 3 holes, par 2-3, no water in play.
5. Golf together on a par-5 hole: "Hole clock: 3:00 to finish this hole - then any ball still out is
   picked up."
<!-- ---- end Golf v4 ---- -->

<!-- ---- Course Variety (COURSE-VARIETY-SPEC) ---- -->
#### Adventure Golf

New in 0.36 (golf planner algo 3): **Golf of the Week and Tiny Golf were Adventure Golf.** Since 0.37
new courses are [Golf v4](#golf-v4) (above), which keeps Adventure Golf's sand, water, trees, wobble
rule and tee signs; what follows is how an Adventure Golf layout (still in the archive, recalled or
kept) was made and plays. Each hole is drawn from a shape with seeded lengths, widths and a mirror,
and proven before a block is placed: the planner has eleven more shapes than before, sand, water and
trees to draw with, and a weekly quota that makes every course a mix of them. Hand-built golf courses
don't change at all.

| Shape | Tiers | What it is |
|---|---|---|
| Sand trap | Easy, Medium | Easy: a flush 3 x 3 patch of sand before the cup. Medium: a sunken bunker across the middle, with turf either side |
| Hump | Easy | A slab up, two or three rows a block up, a slab down, then the cup |
| Hill | Medium | Slab steps up to a crest a block up, then a 1-block lip down, the cup past it |
| Volcano | Hard | The cup on a summit two blocks up, ringed by a terrace: too soft stops on the terrace, too hard rolls off the far side |
| Terraces | Medium, Hard | The tee two blocks up, a drop to one up, a drop to the turf and the cup; the terraces' edges are light blue glass (the "glass waterfall"). Hard: a pond beside the bottom terrace |
| Dogleg down | Medium, Hard | A right-angle dogleg whose first leg is a block up and drops at the corner. Medium: a slime bank at the corner; Hard: a sunken bunker there |
| Tree garden | Easy, Medium, Hard | A straight with trees in play: 1 on Easy, 1-2 on Medium, 2-3 on Hard |
| Pond side | Easy, Medium | Easy: a pond beyond the side wall, to look at. Medium: a pond along one side of the lane, no wall between |
| Island pond | Hard | A causeway with water both sides, to a green with water round it |
| Two ways | Medium, Hard | The lane splits round a tree island: a short way past a pond (sand first on Hard) or a long dry way |
| Creek | Medium | A creek across the lane with a 3-wide turf bridge |

The eight shapes it had (straight, bumpers, ramp, dogleg, ice run, island, S-bend, narrow ice) are
still dealt, and the flat safe straight is still the fallback a hole always has.

- **The weekly variety quota.** Each tier's shapes are dealt in a seeded order, and of 64 deals the
  course takes the first that gives it its targets (or the one that comes closest): 7 holes or more
  (Golf of the Week's 9) 2 holes with water in play, 2 with sand, 3 with height (a ramp, a raised
  green, a hump, a hill, the volcano, terraces or the dogleg down), 1 tree hole and 1 big drop (a
  whole block the ball flies off: a hill, the volcano, terraces or the dogleg down); 4-6 holes 1, 1,
  2, 1 and 0; Tiny Golf's 3 holes a sand hole, a height and a tree garden or a pond to look at. Each
  target is capped at what the mix's tiers can hold (water in play needs Medium or Hard holes). A
  hole that fails its proof falls back to another shape, so a course can end up short of a target;
  `/hcm games gen plan <course>` says what it got, a line per hole with its features and then
  "quota: water 2/2, sand 2/2, height 3/3, trees 1/1, big drop 1/1 (deal 0)".
- **Sand** is smooth sandstone, flush with the turf or a sunken bunker half a block down, and slows
  the ball as soul sand does. Tee sign: "Sand is slow! / Hit it harder".
- **Ponds and the creek are in play only on Medium and Hard holes.** Easy holes never have water in
  play (an Easy pond is behind the wall, to look at), and **Tiny Golf never deals a shape with water
  in play, whatever its mix**. Into the water is the usual "Splash! Back to your last spot, +1
  stroke.", and a ball that comes to rest over water (hanging on a pond's edge) has fallen in too.
  A pond is one block deep and sealed, never beside the tee or within 2 blocks of the cup's ring;
  anyone who walks in can step straight out. On a hole with water in play, par is the safe line:
  every putt of the expert's line is proven to stay dry a few degrees either side.
- **Trees.** Trees in play are log trunks with real leaves above head height, kept clear of the tee
  and the cup so the flag is always seen from the tee: putt round them or bank off a trunk. Every
  plot also has 2-5 trees of oak, birch or cherry on moss planters, outside the hole where no ball
  goes. Leaves are placed as they would grow, so they never decay and verify never sees them change.
- **The wobble rule.** A soft putt can wedge the ball's edge against a half-block step, where it
  jiggles on the spot. On Adventure Golf a ball that only wobbles on the spot for about a second
  comes to rest on what is under it: in the cup if that is the cup, a splash if it is water. (On
  every other course a ball still rolling after 30 seconds is stopped where it is, as before.)
- **Tee signs** say what the hole holds, under "HOLE n" / "Par p": a pond, creek or island "Mind the
  pond! / Splash = +1"; sand "Sand is slow! / Hit it harder"; a hump or hill "Up and over / the
  hill!"; terraces "Down the steps! / Watch it roll"; the volcano "Up the volcano! / Not too hard!";
  trees "Bank off the / trees!"; two ways "Pick a path! / Short or safe?"; the dogleg down "Round the
  bend / and down!"; anything else (Easy's pond to look at too) "Hit the ball / to the flag!".
- **Still proven.** Par is the expert's fewest putts plus 1 (Easy holes par 2-3, Medium and Hard
  3-4); the sloppy player always finishes within par + 1 and is never wet; every spot a ball comes to
  rest on is lane; and the expert's line is played again on the real blocks after every build and
  boot. Walls stand where a ball could reach them: a block above the lane beside them, higher where a
  ball flying off a lip could get there.
- **Recalled and kept courses keep the rules.** A Classic Golf recall of an Adventure course plays
  Adventure Golf's rules, and so does a course kept from one (`/hcm games golf <id> info` says "Kept
  from Adventure Golf: its smooth sandstone plays as sand, and a ball that stops over water falls in
  (+1, back to its spot), as when it was made."). Hand-built courses, and golf layouts from an older
  planner, play exactly as they always did: smooth sandstone is ordinary stone there.
- **Water, safely**, as for the Dropper: ponds are written last with no physics and drained first,
  the area guard stops any flow into or out of a golf area, `clear` drains them first, and a golf
  course whose `origin` moves without a `clear` keeps its old area guarded ("drain first": `/hcm games
  gen tidy <course> confirm` empties it, ponds first). The boot
  check of a golf layout from an older planner (or a Classic Golf course re-made from a seed whose
  version can't be made exactly)
  scans every hole's whole plot, a pond to look at included, and only full blocks count as sealing a
  pond (not a slab, sign or leaves): a gap keeps that course closed, logs a SEVERE line that contains
  "a pond isn't sealed", and a new course is built.
- **No new settings.** Shapes, quotas and the rules are part of the planner's version, not config,
  so a pin or a pick always names the same blocks. `fresh_golf.mix` (`EEEMMMMHH`) and
  `fresh_tiny_golf.mix` (`EEE`) are as before; the quota adapts to any mix.

**Verify in game** (on Java and on Bedrock)

1. `/hcm games gen plan fresh_golf`: one line per hole with its shape and features, and the quota
   line. `/hcm games gen tp fresh_golf` and walk it: each tee sign names its hole's feature.
2. On a Medium pond hole, putt into the pond: "Splash! Back to your last spot, +1 stroke.", and the
   ball is back where you putted from. Roll one gently onto a pond's edge: it falls in the same way.
3. The wobble: roll the ball gently until it rests against the lip of a sunken bunker or a slab
   step, then tap it (club 1) straight into the lip. It jiggles for about a second and comes to rest
   on the lower side, never hanging in the air; putting again from there plays normally.
4. Putt across sand: the ball slows sharply. A soft tap may stay in a sunken bunker; a harder putt
   gets out.
5. Terraces, the volcano and a hill: the ball tumbles down the steps and keeps rolling, and nobody
   and no ball is ever trapped.
6. Walk into a pond and out again, on Bedrock too: you can always step out.
7. Play under trees: the flag is visible from the tee, and jumping only bumps the leaves.
8. Tiny Golf: no hole has water in play (a pond, if any, is behind the wall).
9. `/hcm games gen rebuild fresh_golf`, `/hcm games gen reroll fresh_golf confirm` and a restart
   with a pond hole up: no water ever flows.
10. A hand-built course with smooth sandstone in it plays as it did: the ball doesn't slow there.
11. After a week of daily sets: the console shows no blocks put back on leaves, ponds or sand, and no
    leaves have decayed.

#### Ice Boat: the Mountain Run

New in 0.37 (boat planner algo 4): **Mountain Run v2.** The 0.36 Mountain Run was a short spiral in a
box 16 blocks tall: about 40 seconds, 7 blocks down, tight bends that all turned the same way ("a
twisted circle"). v2 is a whole mountain. Each half is 480 x 176 x 640 (north of every other area:
see "Where they are"); the start is on the summit and the finish at the foot, in front of a viewing
stand. The track folds down the face from side to side in 5 to 8 long rows, joined by wide turns that
alternate left and right, and each row mixes long straights, sweeping bends, S-curves and drops, so it
flows instead of "go fast, turn, go fast, turn". **0.37.1 (algo 5) makes the road twice as wide and
the run more downhill:** the owner found 0.37.0's 7-wide road "just so skinny" and the run not
"really downhill", so the Winding Road is 18 / 15 / 14 wide with no narrow bits at the drops, every
tier has many more Big Drops, and more of the drops stand along the rows.

A run is planned for **2 to 3 minutes**: a model boat rides it in 100-130 s on an Easy road, 120-150 s
on a Medium or Hard road, and 90-120 s on an Easy Slalom and 105-135 s on a Medium or Hard one (its
model time, T_m), and people are slower. A wide road is ridden faster than the 7-wide one was (the
owner rode that at 0.60 of the model's pace, and the 13-wide Slalom at about 0.83-0.9): ridden at
0.75-0.85 of the model's pace, a Medium road (T_m 137.6 s and about 3,200 blocks on the release soak's
median plan) takes about 2:40-3:05, or 2:33-2:46 at the owner's Slalom pace. That is an estimate, not
a promise.

**Two styles,** read from the week's seed:

| | The Winding Road (for racing) | The Slalom (for solo runs) |
|---|---|---|
| The track | A road 18 wide on Easy, 15 on Medium, 14 on Hard (0.37.0's was 9 / 7 / 7), the same width at every drop, bend and checkpoint | A corridor 15, 13 or 11 wide |
| What is on it | Long straights, sweepers, S-curves, wide hairpins; chicanes on Medium and Hard; snow run-offs on the outside of the tight bends and snow drifts to steer round (with ice both sides), pick-a-path splits round a tree island, an ice cave on Easy, a cave or a tunnel through the rock on Medium (one of them dealt every time), tunnels on Hard, a forest on Medium and Hard; on Medium at most one boost strip of blue ice, on a straight; on Hard one or two blue-ice straights, each ending in a hop that takes the extra speed off. Pieces stand on straights and (all but splits and boost strips) on wide bends; a run often gets a piece or two fewer than its tier's deck where they don't fit (about one Medium or Hard run in ten misses three or more) | Sets of red and blue gate fences down the slope ("SLALOM / 8 gates / Go through / the gaps!"): ride through the gaps, back and forth; open runs with drops between the sets |
| Race Night | Always races it | Never: a night refuses it |

- **The width.** The road is its tier's width from the start pit to the finish: there are no 7-wide
  necks at the drops any more. It is wider only on the outside of a tight bend (its 2 columns of snow
  run-off) and where it bulges out by 2 a side round a snow drift or a split, and narrower only where
  the forest's trunks or a split's island stand in it. The release soak's 1,800 plans had no narrow
  spot.
- **The pieces placed.** In the release soak (300 plans a tier) a run placed 89% of the pieces dealt
  to it on Easy, 84% on Medium and 90% on Hard. An Easy run has its ice cave (300 of 300) and its snow
  drift (299 of 300); a Medium run places 89% of its snow drifts, almost always its cave or tunnel
  (352 of 370), and a forest on 244 of 300; a Hard run almost always has its forest (298 of 300). A
  split is 16-22 blocks long and a drift 18-22, and the road opens out round each as sharply as in
  0.37.0.
- **Drops** are 1 block (HOP!) or 2 (BIG DROP!), never more, and every tier has Big Drops now. The
  release soak's median run (0.37.0's in brackets, from a 40-plan soak of its code):

  | | Drops | Big Drops | Blocks down in all |
  |---|---|---|---|
  | Road Easy | 23 (18) | 10 (4) | 33 (22) |
  | Road Medium | 30 (25) | 18 (12) | 47 (36) |
  | Road Hard | 31 (29) | 19 (16) | 50 (45) |
  | Slalom Easy / Medium / Hard | 13 / 16 / 17 (10 / 14 / 15) | 7 / 12 / 14 (0 / 5 / 7) | 20 / 27 / 31 (10 / 18 / 22) |

  A Medium road falls 46-55 blocks over its 300 plans (the owner's 0.37.0 ride fell 35, in 23 drops).
  More of the drops stand along the long rows, not only before the turns: on a typical Medium or Hard
  run every row falls at least 5 blocks. **Why not three times the fall:** each Big Drop needs about 63
  blocks of straight before the next one can stand (its flight zone is sized for any boat at the 75 b/s
  speed cap with no air drag), and the runs already use their straights; three times a Medium road's
  fall (about 108 blocks) would need a road about twice as long. The flight recorder (below) measures
  how far boats really jump, so 0.38 can stand the drops closer together. A staircase of 2 or 3 drops
  down one straight has its own THE CLIFFS! sign: "THE CLIFFS! / 3 big drops!" when every step is 2
  blocks, otherwise "THE CLIFFS! / 3 drops ahead!". Every run ends with the **Final Drop** just before
  the finish (its sign: "FINAL DROP! / Then the gold / finish line!"), a Big Drop wherever it fits (a
  hop only where it doesn't; it was 2 blocks on all 90 plans probed). Every drop lands on a straight.
  Packed ice only on Easy.
- **The style** (`games.fresh.slots.fresh_boat.style`, shipped `random`): each week's own, about half
  and half, but **the Winding Road every week while Race Night is on** (the owner: racing is the
  Winding Road, the Slalom is for solo runs). `road` or `slalom` makes every week that one. The style
  is a function of the seed alone, so the engine picks the week's seed to be the style it wants; a pin,
  an admin's pick or a typed seed is used as given. A week already built keeps its style: switching
  Race Night on (or changing `style`) counts from the next build, and the status, `/hcm games status`
  and `/hcm games check` say how to make a new one now. `/hcm games gen status fresh_boat` gives the
  rule: "style random: each week's own (Winding Road or Slalom); this set's is the Winding Road" (with
  Race Night on: "... the Winding Road every week while Race Night is on").
- **The start** is a pit on the summit, its sign "WINDING ROAD / Medium run / It's a long / way down!"
  or "SLALOM! / Medium run / Weave through / the gates!". The automatic grid seats 12 boats in rows of
  two.
- **Signs** stand on the wall 10 blocks before what they announce: HOP!, BIG DROP!, THE CLIFFS!, FINAL
  DROP!, HAIRPIN "Ease off!", CHICANE "Right, left!" or "Left, right!" (the way its first bend goes),
  SNOWY BEND "Snow is slow, ice is fast!" (before a tight bend with snow on its outside), SNOW DRIFT!
  "Stay on the ice to go fast!", PICK A PATH! "Left or right?", ICE CAVE and TUNNEL "Lights on!",
  FOREST "Weave through the trees!", the Slalom's gate sets, and HALFWAY! "Keep going!" by the
  checkpoint half way down. **Arrows in the walls point the way you are going**, on both walls, every
  40 blocks and just before every bend, each with a wood cap over it (0.37.0's pointed up or down on
  most faces). The walls are stripped spruce with glass on top, 2 above the ice (and above every drop's
  flight zone).
- **Checkpoints** are about 45 and never more than about 60 blocks apart, or 66 across a Big Drop (a run
  has about 50-75; up to 128 are allowed), with at most one drop between two. A reset puts you at the
  last one, on flat ice (never on snow), facing down the track, so a crash just after a Big Drop sends
  you back to the checkpoint about 8-11 blocks before it. **Most checkpoints are quiet:** the action
  bar shows "Checkpoint 37/74 · 1:12.4" with a soft ping, and the big title shows only at every 10th, at
  "Halfway!" (the same checkpoint for every racer, wherever they started on the grid) and at "Final
  drop!" before the Final Drop.
- **Falling off the track** goes back to the last checkpoint: a boat more than 4 blocks under the lower
  of its leg's two checkpoints is off the track (never looser than the course's own fall height). So
  do Back to checkpoint and getting out of the boat (sneak on Bedrock), as on every boat course.
- **The viewing stand** is a 7 x 7 white platform with a glass rail at the bottom, beside the finish
  (the half's middle, 40 blocks in from its south edge, 5 above the finish ice), with a clear line of
  sight to the finish line and no ice within 12 blocks. Finishers (party races and Race Night) park
  there facing north, up the mountain, and Watch live starts 6 above it looking north. How much of
  the mountain shows from it depends on the server's view distance: the finish and the lower slopes,
  and more the higher it is, but never the summit, 34 to 36 chunks away (Java's largest view distance
  is 32). The road now cuts only 2 blocks into the hill on its uphill side (it was 5), so about a fifth
  of the track shows from the stand (20-23% on three Medium plans measured before release), where
  0.37.0's showed about an eighth (12% on the owner's seed). From the start you still see none of the
  run's lower half.
- **The mountain**: a stone and snow summit 30-40 blocks above the start, a cliff rim behind it,
  ridges along the sides, snow on the top quarter, stone on the steep faces, moss elsewhere, spruce
  higher up and oak and birch lower down, all kept clear of the track; moss in the valley round the
  stand. **In the forest** the trees have round tops (0.37.0's were cut flat), more trees stand in both
  walls, and a split's island tree is a round ball. Scenery only: nothing on it is in play, and no
  water anywhere.
- **Stars** come from the model time: the reference is 0.8 of T_m, and the tier's factors (`fresh.stars`)
  multiply it, so on Medium gold needs about 0.83 of the model boat's pace and silver about 0.57 (on a
  Medium road whose model run is 2:18, the release soak's median: gold about 2:45, silver about 4:02).
- **The tile** says the style and the drops: "Ice Boat - Winding Road · 30 drops · ★★☆".
- **A test run** (`/hcm games gen test fresh_boat`) ends "Test run - nothing was recorded. It would have
  counted. Top leg speed 38 b/s.": the fastest leg between two checkpoints (a leg a server stall
  touched is skipped). It is about 40 or less on packed ice, and a little more on a Hard blue straight,
  because drops stand on it (73 is the most any blue stretch could ever reach).
- **The best jump and the landing snow** (0.37.1). A Mountain Run's finish (a test run and a race too)
  adds one quiet line, "Best jump: 12.4 blocks": the run's longest flight off a drop that was measured
  cleanly (no line when there is none). Where a boat lands off a drop, a small puff of snow kicks up
  off the ice, about 6 bits off a hop and 14 off a Big Drop, seen by everyone near; at most one every
  half second a run, and none while a run is being put back or once it is over. There is no sound and
  no title or action-bar text.
- **Races.** A party race there waits max(120 s, ⌈1.25 T_m⌉) after the first finisher (150 s on a
  2-minute run, about 2:52 on a Medium road of T_m 137.6 s), and a party race started on the Slalom
  gets a heads-up: "Heads up: Ice Boat is the Slalom this week. The gates are narrow and boats bump, so
  give each other room!". Race Night's windows grow with the track (see [Race Night](#race-night)).
- **Still proven.** Before a block is placed, every run is proven from its blocks alone
  (`MountainValidator`): downhill only (a boat can't climb), drops of at most 2, walls 2 above anything
  a boat can reach and round every drop's flight zone, at most one drop and at most about 60 blocks
  between two checkpoints (66 across a Big Drop), checkpoints nobody can skip, resets facing down the
  track, snow and sand counted as slow ground, a real descent (a floor and a cap per style and tier),
  12 grid spots, the stand's clearance and sight line, the Final Drop in the finish's own leg, at most
  128 checkpoints and 400,000 blocks. The planner scores cheap candidates on the line model and a
  **flow score** (turns both ways, no beat repeated over and over, speed carried through the bends, few
  hard brakes), builds and proves the best few (on the Winding Road, the ones whose every row falls most
  evenly first), and if none is proven falls back to a fixed proven layout for the style and tier, so
  the course is never missing. The release soak's 1,800 plans were all proven, with no fixed layout
  needed.
- **Size.** About 310,000-378,000 blocks a run (the release soak's 1,800 plans: a road 327,000-378,000,
  the Slalom 309,000-352,000). Planning takes about 1-8 seconds on the planner thread (in the soak,
  which runs without the online throttle, a Medium road took 2.6-6.4 s and no plan more than 8.3 s),
  and about 1-10 on a live server, where the planner rests 2 ms after every 10 ms of work while anyone
  is online; every plan-sized step (the proof, the archive copy, the build index) stays off the main
  thread. The first build in the new area checks the area first (2 x 1,200 empty chunks), so it takes
  a few minutes; later builds pause above `budget.pause_above_mspt` like any other.
- `/hcm games gen plan fresh_boat` shows 5 lines (your numbers differ; these are a Medium road's):
  "Ice Boat v5 medium: Winding Road, 3,251 blocks, 7 bands (3 hairpins, 4 elbows, 0 bulbs), candidate
  59 (9 kept), build 1" (the length is the track's, or "the safe road after ..." when the fixed layout
  was used; a build whose proof failed near a piece is built again without only the pieces near that
  spot and ends "(1 piece left out for the proof)"); "flow 0.81 (carry .75, balance .89, period .33,
  variety .68, brakes 0.0/km) - model T_m 137.5 s"; "drops 30 (17 big, 47 down), Final Drop 2 (54
  before the finish) - staircases 1 - pieces 6 of 6 (snow drifts 2/2, splits 2/2, caves 1/1, tunnels
  0/0, forests 1/1, boosts 0/0), blue straights 0, run-offs 12 - trees 320" (each kind placed of
  dealt, so a thin deck shows in the preview; on the Slalom "gate sets 3 (18 gates)"); "grid 12
  (double) - checkpoints 66 - stand at the bottom - 370,904 blocks"; and "reference 110.00 s for the
  stars (0.8 of T_m 137.5 s), shortest 26 s - seed ...".
- **The flight recorder** (0.37.1). The proof keeps every drop's flight zone clear for a boat that
  leaves the lip at the 75 b/s speed cap with no air drag, plus a margin for Bedrock: 38 blocks off a
  hop and 49 off a Big Drop. Real boats on packed ice (at most about 40 b/s, slowed by the air) should
  fly about 10-13 off a Big Drop. So every Ice Boat run on a Mountain Run v2, a test run of a preview
  included, is measured: each flight off a 1- or 2-block drop, its take-off speed and its length, and
  the edition (Java or Bedrock), never the player's name. It changes nothing about the ride. At the
  end of each run the console gets one INFO line, like "Ice Boat flights (Java, road medium): 31 drops;
  2-block: 18, longest 12.4 at 39.8 b/s, p90 11.9; 1-block: 13, longest 8.1 at 38.2 b/s, p90 7.7"
  (", not finished" for a run that ended before the finish; "18 (2 lagged)" when a server hitch
  blurred some flights, which are counted but not measured). **`/hcm games boat flights`** (admin)
  prints the last 10 of those lines, then the longest 1- and 2-block jump per edition since the restart
  (and the all-time longest when that is longer) next to what the safety rule allows: "Longest 2-block
  jump (Java): 12.4 blocks at 39.8 b/s, fastest take-off 40.1 b/s (the safety rule allows 49)". With
  nothing recorded yet it says so. The last 50 runs are kept in memory, the all-time longest in the
  database (`hcm_meta`). These numbers decide how close together the drops can stand in 0.38, for more
  fall on the same length; the drops stay at most 2 blocks.
- **Keep and the archive.** A Mountain Run v2 can't be kept ("Mountain Run v2 courses are too big to
  keep; they stay in the archive"); there is no Classic boat slot to recall it into, and a recall says
  so without sending you to a keep ("Ice Boat has no Classics slot, and BOAT-1 can't be kept: ..."). Its archive row is
  about 50-70 KB (stored compact; twelve 0.37.1 plans measured 54-65 KB), and `history <code>` answers a
  moment later, because the row is read off the main thread.
- **0.37.0's road** (algo 4, 7-9 wide) keeps its own rules wherever one exists: a live one keeps its
  blocks, board and stars until its set ends and is judged by 0.37.0's proof (60 across every leg,
  sandstone), and its archive rows read exactly. A pin made on 0.37.0 is not used: the status shows
  "(not used: it was made for boat planner v4 and this is v5)", the console says so once, and
  `/hcm games gen unpin fresh_boat` clears it.
- **0.36's spiral** (algo 3) keeps its own rules and size wherever it is still stored (the archive, a
  kept course): 64 checkpoints at most, the old proof, the "5 drops" tile. A preview of one left in the
  old area is emptied with that area (see "When an update moves or grows an area").

**Before switching it on (the owner's checklist).** Ice Boat ships off. The drops are still at most 2
blocks with the same flight numbers, so the 0.36 boat test strip (Gate 0) isn't needed again: preview
and ride it instead.

1. `/hcm games gen status fresh_boat` shows it off, with its style rule and the ice values line
   ("ice on this server: packed 0.98, plain 0.98, blue 0.989; snow 0.6, smooth sandstone 0.6"; if it is
   yellow, a value differs from the planner's model: note which). A pin left from 0.37.0 shows "(not
   used: ...)": `/hcm games gen unpin fresh_boat`.
2. `/hcm games gen preview fresh_boat style:road`: "A preview of Ice Boat (seed ...) is on its way into
   half A. It is the Winding Road. Ice Boat stays off: ...". The first preview in the new area checks
   and claims it first, and a first 0.37.1 preview writes over the 0.37.0 one, so allow a minute or
   two more; then "The preview of Ice Boat is ready in half A (seed ...)".
3. `/hcm games gen plan fresh_boat <that seed>` (the seed from the "ready" line): "Ice Boat v5 ...", and
   on a Medium road its pieces line (usually "snow drifts 2/2" and "forests 1/1"; one of them short is
   normal).
4. `/hcm games gen test fresh_boat` on Java, then again as a Bedrock admin, and `/hcm games gen tp
   fresh_boat idle` to walk it. Do the *preview* checks below. Then `/hcm games boat flights`: your
   runs' lines and the longest jumps.
5. The same with `style:slalom` (a new preview replaces the last).
6. With Race Night planned, switch it on first (`games.race_night.enabled: true`, `/hcm reload`), so
   `plan` and `on` pick the Winding Road.
7. On one day, so the set doesn't change: set the tier you want live. For this set's own course,
   `/hcm games gen plan fresh_boat` names its seed and style: `preview fresh_boat <that seed>`, wait for
   "ready", `test`. For another seed you liked: preview it, `test`, then `/hcm games gen pin fresh_boat
   <seed> 1`.
8. At a quiet hour, `/hcm games gen on fresh_boat`: "Ice Boat is on. Its course for <set> is built next,
   in half A over the preview there, and opens once it's built." (`on` before "ready" drops the
   preview; the set's course still opens, untested.)
9. Ride it live (`/hcm play fresh_boat`), then the checks marked *live*. If anything is wrong,
   `/hcm games gen off fresh_boat`: runs end, the course closes, its blocks stay.
10. Later weeks: `preview fresh_boat next` (with a `style:` if you like), `test`, `choose fresh_boat`.

**Verify in game** (each on Java and on Bedrock)

1. *Preview:* both styles from the top to the bottom: the drops feel like hops, the bends flow, turns
   go both ways, no boat breaks or throws you out. The test summary's top leg speed is 40 b/s or less
   on packed ice (73 or less on a Hard blue straight).
2. *Preview:* flying over the Winding Road: the road is the same width at every drop, bend and
   checkpoint (18, 15 or 14), wider only round a snow drift or a split and on a tight bend's run-off,
   and narrower only where the forest's trees or a split's island stand in it.
3. *Preview:* the run-offs and the drifts are snow, with ice round both sides of each drift. At a
   SNOWY BEND, go wide on purpose: you slow right down on the snow, you're never stuck, and you're not
   sent back.
4. *Preview:* standing on the ice, the magenta arrows on both walls point the way of travel.
5. *Preview:* the forest's tree tops are round, with trees standing in the walls too.
6. *Preview:* quiet checkpoints: the action-bar line and a soft ping; the big title at checkpoints
   10, 20, ..., at "Halfway!" by the HALFWAY! sign, and at "Final drop!" just before the last drop.
7. *Preview:* steer off the track at a drop or a run-off: you are back at the last checkpoint within
   about 4 blocks of falling, facing down the track. Right after you land a BIG DROP, tap Back to
   checkpoint: you are back at the checkpoint just before that drop, on ice, facing down the track.
8. *Preview:* landings kick up a little snow, with no sound and no text on screen, and the finish
   shows "Best jump: N blocks".
9. *Preview:* the Slalom's gates are easy to read, the fences turn you and never trap you, and the
   corners behind them are fine to drive into.
10. *Preview:* stand on the viewing stand: the finish line is in clear view and nothing stands over
    the platform.
11. *Live:* the tile reads "Ice Boat - Winding Road · N drops · ★★☆" (or Slalom).
12. *Live:* finish a party race: you park on the white stand at the bottom, facing north up the
    mountain. Watch live from the Clubhouse starts about 6 above the stand, looking north.
13. *Live:* 3-4 boats over THE CLIFFS together: nobody leaves the track, and any accident resets at the
    leg's floor.
14. *Live:* a warm-up: each run at the finish goes back to the summit.
15. *Live:* the tick time stays even while a run is planned, built and switched to (no hitch at the
    plan, the build's start or the flip).
16. `/hcm games gen status fresh_boat`: the ice values line is grey (every value is the model's).
17. `/hcm games gen history <its code>`: "Plan: N blocks, hash H (it can be brought back exactly)";
    `/hcm games gen keep <its code> x confirm`: "... too big to keep ...".
18. `style: fast` and `/hcm reload`: one WARN, "games.fresh.slots.fresh_boat.style should be random,
    road or slalom, not "fast" - using random". Put it back.
<!-- ---- end Course Variety ---- -->

<!-- ---- dropper (EVENTS-DROPPER-SPEC §B.1, WP-D) ---- -->
#### The Dropper

Two more Fresh Courses, new with every set and **shipped on** (like the others, they are built only once
`games.fresh.enabled` is on): **Easy Dropper** (3 easy levels) and
**Dropper** (5 levels, easy to the Long Drop). A level is a glass shaft in its own colour: step off a lime
ledge ("LEVEL 2 of 5 / Step off and / fall into the / WATER!"), steer through the holes in the
coloured floors below, and land in the water at the bottom. On Easy every hole on the way down is
ringed with glowing sea lanterns ("follow the light") and the whole floor is water. The Dropper's
levels 1-4 are E, E, M and H as before; its level 5 is **the Long Drop** (the letter X): 128 blocks
straight down (2.7 times a Hard level's 48) through 8 unlit plates that arrive every 0.3 s, about half
of them with one or two false holes beside the real one, and a hole line that keeps sliding sideways
all the way to a 6-wide pool. Its sign reads "LEVEL 5 of 5 / THE LONG DROP / steer all the / way down!": keep
steering to the water, because stopping over a hole you have just found usually puts you on the next
plate. Expect bonks on a first visit; a clean run is a second- or third-visit thing. A splash clears
the level ("Level 2! of 5 - keep going!") and a quarter of a second later you are on the next ledge;
the last splash is the finish ("Splash! 0:21.4 · ★★★"). Landing on anything but water (the rim of a
pool too, even with half of you over the water: only a body wholly over the water splashes) is a **bonk**:
"Bonk! Back to the top of level 2.", the clock keeps running, and the first one adds the tip "Steer
while you fall to go through the holes!". The result screen says "No bonks - perfect drop!" or
"Bonks: 2". Every level is proven solvable before it is built: a walk-only witness path with room to
spare, and 171 late and sloppy walk-only pilots per level, all in vanilla physics.

- **Practice drop** (the owner's warm-up, D3): before the timed drop, the hotbar offers **Practice
  drop (not timed)** and **Go straight to the timed run**. A practice drop is one untimed drop of
  level 1 ("Practice drop - not counted"); it ends at its first splash, its first bonk, or **Start
  timed run**, then you are back on the ledge for the 3-2-1. It is never timed, recorded, paid or
  counted for the Weekly Cup, and its bonks don't count. One per run; `games.trials.warmup_seconds: 0`
  turns it off with the other warm-ups.
- **Score and rewards:** the time from Go to the last splash, lower is better, on the set's board.
  Stars use the mix's rounded tier (EEE is easy; any mix with an X is hard, so the Dropper is a
  **Hard** course): 3-star times of about 20 s on Easy Dropper and 24 s on the Dropper (2 stars at
  35 s), and **3 stars on a Hard dropper need a run with no bonks**: a gold time with a bonk is 2
  stars and the result says "Gold time, but a bonk: 3 stars on a Hard dropper need a clean run"
  (Easy and medium droppers keep stars by time alone). First finish in a set: Easy Dropper 10 tokens
  a week (5 a day), Dropper 15 (8 a day), under `games.trials.daily_cap` like the other trials; the
  first clear once ever by tier (the Dropper's is hard's 25, to an account that has never cleared the
  Dropper: one paid before 0.38.5 is not paid again); the Star Chart counts its stars. A clean
  counted run unlocks the achievement "Reach the
  bottom of a Dropper with no bonks" (20 tokens; config revision 18 adds it to an unedited list, or
  WARNs with the line to paste).
- **Fair play:** as any time trial (flying, potions - slow falling too - or a changed gravity or a
  longer safe fall void the run). The game's own hops to the next ledge are never speed-checked;
  a run quicker than 90% of the levels' walk-off falls doesn't count. A run going at the weekly change
  finishes and counts on its own set's board. Two fallers in one shaft can't push each other (a
  no-push scoreboard team for the run; a player on another plugin's team, for nametags, goes back on
  it when the run ends).
- **Water, safely:** water only ever sits in sealed pools at least a block inside the area, written
  with no physics, after every wall of the area is up, and drained before any wall is taken down; the
  area guard stops water flowing into an area **and out of one**; verify puts back a missing water
  block like any other. Time Trials holds every Dropper course's pools itself too, so no pool spills
  even while Fresh Courses is off; a kept Dropper's plot keeps its water in; and a Dropper whose
  `origin` is moved without a `clear` keeps its old area guarded ("drain first": `/hcm games gen tidy
  <course> confirm` empties it, pools first; status lists it) (see "Moving an area by hand").
- **Where:** in the east column: half A x 7488-7551 and half B x 8128-8191, z 6768-6783 (Easy
  Dropper, y 160-223, 64 x 64 x 16, unchanged by the Long Drop) and z 7360-7375 (Dropper, y 160-303,
  64 x 144 x 16); Classic Dropper (recalls of either) at z 7952-7967, 64 x 144 x 16 too, so every
  past Dropper you archived, 64-tall or 144-tall, still recalls into it (an older 64-tall edition
  stands at its own size in the half's corner). The keep plot size is unchanged (144 fits its 176).
- **Admin:** `/hcm games gen on fresh_dropper` (or `slots.fresh_dropper.enabled: true`) and it is built
  with the next set, or at once with `/hcm games gen reroll fresh_dropper confirm`. `/hcm games gen mix
  fresh_dropper EMHHX` changes the levels (1-5 of E, M, H and X; an X only where the half is 144 tall:
  `/hcm games gen mix fresh_dropper_easy EEX` is refused with "an X level needs a half at least 141
  tall (this one is 64): X is for the Dropper", and a `mix: EEX` in the Easy Dropper's config row
  switches it off with that WARN) from the next build; `XXXXX` is allowed (five Long Drops). To have
  the old Dropper back without a deploy: `/hcm games gen mix fresh_dropper EEMMH` and a reroll (the
  old shape, 80 blocks higher in the taller half; it is then a medium course again, no clean-run
  rule). Droppers can't be
  made by hand (`/hcm games course create <id> dropper` is refused); keep one instead. A kept dropper
  can be renamed, re-tiered, enabled, tested and featured, but not re-shaped.

| Key | Default | Meaning |
|---|---|---|
| `fresh.slots.fresh_dropper_easy` | `{enabled: true, mix: EEE, origin: [7488, 160, 6768]}` | Easy Dropper (64 x 64 x 16: E, M and H levels only) |
| `fresh.slots.fresh_dropper` | `{enabled: true, mix: EEMHX, origin: [7488, 160, 7360]}` | The Dropper (at most 5 levels; 64 x 144 x 16, so an X fits; EEMMH before the Long Drop, moved by config revision 25) |
| `fresh.rewards.clear_weekly.fresh_dropper_easy` / `.fresh_dropper` | `10` / `15` | First finish in a weekly set |
| `fresh.rewards.clear_daily.fresh_dropper_easy` / `.fresh_dropper` | `5` / `8` | First finish in a daily set |
| `fresh.classics.slots.fresh_classic_dropper.origin` | `[7488, 160, 7952]` | Where Classic Dropper is built |
| `trials.warmup_seconds` | `180` | 0 turns off the practice drop (and the other warm-ups) |

**Verify in game** (Java and Bedrock):

1. With Fresh Courses on (both droppers ship on and are built with the rest of the set), `/hcm games
   gen status` shows `fresh_dropper_easy` and `fresh_dropper` live; on the first set the Fresh
   Courses screen shows "Easy Dropper - 3 levels · Course code EDROP-1" and "Dropper - 5 levels ·
   Course code DROP-1". `/hcm games gen reroll fresh_dropper confirm` (and the same for Easy) makes
   a new one within about 2 minutes, with the next code (DROP-2).
2. Open Easy Dropper's screen: the Start tile reads "Start - practice drop optional" (Bedrock too).
   Start it: the hotbar shows Practice drop (not timed) and Go straight to the timed run.
   Take the practice drop: nothing is timed, and the splash puts you back on the ledge for the 3-2-1.
3. Finish Easy Dropper on a tablet without sprinting, following the lights.
4. Finish the Dropper on Java cleanly: 3 stars (under the gold time) and "No bonks - perfect drop!".
   (The proof is Java physics; keep Bedrock on the Easy Dropper.)
5. Land on a coloured floor on purpose: "Bonk!", back on that level's ledge, the clock still running,
   and the result says "Bonks: 1".
6. Stand on the light-blue floor beside a Medium pool: bonk. Land on the rim of a Hard pool with half
   of you over the water: bonk too, not a splash.
7. `/effect give @s slow_falling` mid-run: "This run won't count".
8. Stand in a pool during `/hcm games gen preview fresh_dropper`: you are moved out. After the build
   there is no flowing water anywhere near the area.
9. `/hcm games gen reroll fresh_dropper confirm` while someone is mid-run: their run finishes and
   counts on the old board.
10. Set `games.trials.warmup_seconds: 0` and `/hcm reload`: the practice drop is no longer offered.

**Verify the Long Drop** (after the update that brings it):

1. The console shows "Config migration: the Dropper's shipped mix EEMMH becomes EEMHX" and, at the
   restart, "Fresh Courses: fresh_dropper's area changed with this version: its halves are 64 x 144 x
   16 now ..., the pools drained first"; `/hcm games gen status` shows the old area emptied, then the
   Dropper rebuilt (a new course code, `r1` on its set key); the Easy Dropper is untouched, still at
   y 160-223 with its old blocks and code.
2. `/hcm games gen plan fresh_dropper` shows "level 5 (X, purple) ... pool 6x6", a witness line ending
   in a held direction (like `S4 W9 S12 E8 N*`), "... ticks flown, 0 straight".
3. Stand on level 5's ledge (y 296): the sign reads "LEVEL 5 of 5 / THE LONG DROP / steer all the /
   way down!", the water is 128 blocks down, the plates are unlit, some with extra holes.
4. On Java, walk off aiming at the holes and keep steering: you get wet eventually; expect bonks; each
   bonk returns you to the top of level 5 with the clock running.
5. The Dropper tile reads Hard, "★★ under 0:35 · ★★★ under 0:24"; a finish with any bonk inside 24 s
   shows two stars and the line "Gold time, but a bonk: 3 stars on a Hard dropper need a clean run", and
   its next-star line reads "Next star: a run with no bonks under 0:24."; a clean finish inside 24 s shows three stars and "No bonks - perfect drop!"; the first clear pays 25
   once, to an account that has never cleared the Dropper (one paid before 0.38.5 is not paid again).
6. `/hcm games gen mix fresh_dropper_easy EEX` is refused ("an X level needs a half at least 141 tall
   (this one is 64)"); `/hcm games gen mix fresh_dropper XXXXX` is accepted and the reroll builds five
   Long Drops.
7. `/hcm games gen recall fresh_dropper <an old DROP code>` places the old 64-tall EEMMH edition in
   Classic Dropper and it plays as before.
8. A child plays the Easy Dropper exactly as last week (Bedrock included).
<!-- ---- end dropper ---- -->

#### Bring back or keep a course

Every set that goes up is archived with its whole layout, its **course code** (`HARD-40`: the
course's code word and how many sets it has had, never reused), its dates, seed and board.
`games.fresh.archive.keep` (0 = forever) removes old ones after that many days; kept and recalled
ones never go. A course's layout is a few KB in the database and a Mountain Run v2 about 50-70 KB
(stored compact, in the archive's version 2 format; older rows still read), so a year of weekly sets
for every course is a few MB with Ice Boat on (Ice Boat's own about 3 MB). Players see the code on
every Fresh course's tile, on its screen and in the finish line, so they can ask for a favourite back.

| Command | What |
|---|---|
| `/hcm games gen history <course\|all> [page]` | The archive, 8 a page, newest first: code, dates, short seed, record, plays, and whether it is kept or back now |
| `/hcm games gen history <code>` | One set, with its top 5 |
| `/hcm games gen recall <code> [days\|forever] [confirm]` | Bring it back into its Classics slot (Classic Parkour, Classic Sky Rings, Classic Golf or Classic Dropper) for `games.fresh.classics.days` (7) or as asked. `confirm` only when someone is playing that Classics slot |
| `/hcm games gen recall <classic\|parkour\|rings\|golf\|dropper> <course> <last\|number\|date 2026-10-05\|seed:<hex>> [days\|forever]` | The same by course and set; `seed:` makes it again from its seed (marked "(re-made)"): the same course when its version has a frozen planner (an Adventure Golf edition is the same holes), otherwise with today's planner, which the reply says ("made again with today's golf (v4): not the same holes"; its board is still the original's) |
| `/hcm games gen unrecall <classic> [confirm]` | Close a Classics slot. Its halves are emptied once nobody is on them, but only where the slot has claimed its area: a Classic whose area was never claimed (Classic Golf after this version moved it, if nothing was recalled there since) clears nothing ("<Classic> is closed. Its area isn't claimed, so nothing is cleared there."; its next recall checks the area first) |
| `/hcm games gen keep <code> <new-id> [name…] [--fresh-board] confirm` | Keep it for good as a normal course (`/hcm play <new-id>`) in the next free plot of the keep area, with its records copied (not with `--fresh-board`) |
| `/hcm games gen keep <course> [current\|last\|number\|date d\|seed:<hex>] <new-id> …` | The same by course and set. A `seed:` keep of a version with no frozen planner (a 0.35 course) is made by today's planner and starts on an empty board ("It is made again with today's golf (v4): not the same holes as X, so its board starts empty.") |
| `/hcm games gen plots`, `clear-plot <n> confirm`, `claim plot <n> [confirm]`, `tp plot <n>` | The keep area's plots |

- A course up now can't be recalled (by `current`, its code, its number or its date): recall an older one.
- A set is kept once: a second keep of it is refused and names the course it was kept as (clear
  that plot to keep it again). A course whose half doesn't fit a plot (144 x 176 x 336) can't be kept:
  a Mountain Run v2 says "Mountain Run v2 courses are too big to keep; they stay in the archive", and
  Sky Rings can't be kept, like the Ice Boat ("Sky Rings courses are too big to keep; they stay in the
  archive": a v3 loop is 512 x 176 x 512). Golf v4 (128 x 16 x 224) fits. A Sky Rings course from
  before v3 isn't recalled into the new Classic either ("made by Sky Rings v2 ... it stays in the
  archive"). `keep <course> last` without an id is refused ("Give the new course
  an id too").
- The keep area is hand-built territory that nothing guards, so every keep checks its plot is empty
  first, however often it was cleared before; blocks there refuse it, and `claim plot <n> confirm`
  clears them. `claim plot <n>` (and every plot job) is refused while keeping is off (the keep area
  too near a Fresh Courses area, or within 32 blocks of the Falling Floors arena or the Clubhouse),
  when the plot overlaps a kept course's old plot (the keep area moved), or when a registered course
  stands in it or within 16 blocks: it says which, and changes nothing.
- Refused within `avoid_before_restart_minutes` of a restart: recall and keep. A keep, clear-plot or
  claim plot still waiting when that window begins isn't started (its admin is told to run it again
  after the restart); one cut off by the restart after it began building goes on after the restart.
- **A recalled course plays on its original set's board**, so its old records are the ones to beat,
  and its first-finish token is the original set's: whoever had it back then isn't paid again, a new
  player is, once. Its stars are its own, so they count toward this week's Star Chart. A kept course
  is a normal course: the usual boards and rewards, edited with `/hcm games course|golf`.
- Example: kids loved HARD-40? `/hcm games gen recall HARD-40` puts it in Classic Parkour for a
  week; `/hcm games gen keep HARD-40 dragon_run "Dragon Run" confirm` keeps it for good as
  `/hcm play dragon_run`.

| Key | Default | Meaning |
|---|---|---|
| `fresh.archive.keep` | `0` | Days an old set stays in the archive after it was replaced; 0 = forever (kept and recalled sets never go) |
| `fresh.feed_history` | `26` | The website's `freshHistory`: at most this many past sets per course |
| `fresh.classics.days` | `7` | How long a recall lasts unless it says otherwise |
| `fresh.classics.slots.<id>.origin` | see config.yml | Where each Classics slot is built (32 blocks from every other area; the shipped spots are 576 apart, out of sight). A bare `[x, y, z]` works too |
| `fresh.classics.slots.<id>.half_gap` | not set (576) | Optional, as for a course: blocks between its two halves |
| `fresh.keep.area` | `[1760, 128, 7296]` | Where kept courses go: plots 144 x 176 x 336, six to a row, rows along z; 16 blocks from every Fresh Courses area, or keeping is off. Each plot must be inside the world border (24 plots reach z 10367) |
| `fresh.keep.plot_gap` | not set (576) | Optional: blocks between neighbouring plots (0-4096, a multiple of 16). 576 keeps kept courses out of sight of each other; a server that kept courses in 0.35 has `0` written (its plots touch) |
| `fresh.keep.max_plots` | `24` | How many plots |

**Verify in game** (on Java and on Bedrock, before switching it on for the family)

1. `games.fresh.enabled: true`, `/hcm reload`. Within 3 minutes `/hcm games gen status` shows
   "weekly" and next Monday 4:00 AM, and every course live for this week; `/hcm games status` says
   "8 courses up for ..." (the six plus the two droppers). On Tuesday the courses are the same.
2. Set `games.fresh.cadence: daily`, `/hcm reload`: status says "daily", the current courses stay
   and it says they stay until the next 4:00 AM; after 4:00 AM they are new, and new every day.
3. Set `games.fresh.cadence: 3`, `/hcm reload`: status shows the next change date on the fixed
   3-day grid, and the courses change on that day.
4. Finish Easy Parkour on a tablet without sprinting, and every other parkour tier on Java (Hard's
   tightest jump is the one to watch on Bedrock).
5. Fly Sky Rings: spend a rocket on each white ring, try a level leg at speed with none, miss a ring on
   purpose and fly on from it.
6. Play Tiny Golf at par, then play one hole badly on purpose: it finishes by par + 1 without the
   ball being picked up.
7. `/hcm games gen reroll fresh_golf confirm` while someone plays the big golf course: their round
   finishes and counts on the old board; the new course is up a few seconds later.
8. Stop the server with `kill -9` during a `reroll`. After the boot the old or the new course opens
   intact (the console may say it put blocks back).
9. Stand in the spare half during `/hcm games gen preview <course>`: you are moved out ("A new
   course is being built here, so we moved you somewhere safe.").
10. Try to break a block of a course as an admin: "This area is built by Fresh Courses - use /hcm
    games gen".
11. In Easy Parkour, land on the outside corner of a blue checkpoint where the path turns and hop on
    at once: the checkpoint still counts (and the finish after it).
12. The big golf course's and Tiny Golf's ramp and island holes have walls two blocks above the
    approach (one above the raised green): check a ball can't leave and a player can step out from
    the green.
13. `/hcm play fresh_courses`: the title says "This week's courses", the header the week's dates,
    and each tile's name ends "Course code HARD-1" (and so on); finish Easy Parkour: the chat says
    "Course code EASY-1" and "First finish this week", never "today".
14. Set `games.trials.daily_cap: 25` and `/hcm reload` (the shipped 40 holds both). On one day,
    finish Easy Parkour for the first time this week (+10 of the 25), then Hard Parkour for the
    first time: 15 left and 20 asked, so no "first finish this week" token (the once-ever first
    clear, which no cap limits, still pays), and one line "You've reached today's token limit -
    finish it again another day this week for its tokens."; `/hcm tokens history <you>` shows no
    Hard Parkour "first finish this week" line. The next day a finish pays the week's 20. Then set
    `games.trials.daily_cap: 10` and `/hcm reload`: the console WARNs once for each first finish
    bigger than 10 ("games.fresh.rewards.clear_weekly.fresh_parkour_hard 20 is more than
    games.trials.daily_cap 10, so it can only ever pay 10 - ..."); on the next set, Hard Parkour's
    first finish on a day with nothing else earned pays 10 (the whole cap) and says "You've won all
    the game tokens you can today", never "another day". Put `daily_cap` back to 40.
15. Finish a Fresh course twice on two days of the same week: the second pays no first-finish token.
16. `/hcm games gen history fresh_parkour_hard` → the week's course is HARD-1 "(up now)" with its seed.
17. `/hcm games gen recall HARD-1` (the next week) → "Bringing back HARD-1…"; within a minute
    `/hcm games gen status` shows `fresh_classic_parkour holds HARD-1 …`; the Fresh Courses screen's
    Classic Parkour tile is gold, "Classic: Hard Parkour (week of …) · Course code HARD-1", with
    "Back until …"; `/hcm play fresh_classic_parkour` plays it, and its board shows last week's times.
18. Finish it as someone who cleared it last week → no first-finish token; a new player → the token.
19. `/hcm games gen unrecall parkour` → closed; its tile reads "Classic Parkour - empty" with the tip.
20. `/hcm games gen keep HARD-1 dragon_run "Dragon Run"` → what it would do; add `confirm` → "Kept!";
    `/hcm play dragon_run`; `/hcm games course dragon_run info` shows a normal course.
21. Picking a good course: `/hcm games gen preview fresh_parkour next` → "A preview of Parkour for
    Mon 5 Oct-Sun 11 Oct (medium, seed …)", then "… is ready in half B". `/hcm games gen test
    fresh_parkour` → you are at the preview's start with the course kit; finish: "Test run - nothing
    was recorded", and "Play again" takes you round the preview again. `/hcm games gen choose
    fresh_parkour` → "Parkour's course for Mon 5 Oct-Sun 11 Oct is this preview"; status shows "next
    set: chosen seed …". After Monday's change `/hcm games gen status fresh_parkour` shows the chosen
    seed live and its last build with (almost) no ops; the week after, a new seed of its own.
22. As an admin, open Parkour's screen: bottom left, "Admin tools - new course, preview, try it,
    pick one". Its "Admin: Make a new course now (regenerate)" asks "Sure?" first; as a player, the
    item isn't there.

### Falling Floors

<!-- ---- Falling Floors (EVENTS-DROPPER-SPEC §B.3, WP-F) ---- -->
TNT Run without any TNT: three glass floors hang in the sky above the Games world, and every block
you step on turns red and falls away half a second later. **Nothing explodes**: a block turns red,
then it's gone. The last one standing wins; alone it's "how long can you last?". It ships switched
off (`games.falling_floors.enabled: false`).

- **Joining is one tap.** `/hcm play falling_floors` (or `/hcm play tnt_run`), or its tile on the
  **Together** tab ("Falling Floors - 2 playing · join!"), takes you straight into the **gallery**, a
  railed walkway round the arena's edge. As in every world game your things are kept safe and come
  back when you leave. The gallery is the lobby, the stand and where you go when you're out; it is
  glass, walk and rails (no mob can spawn on glass), and its rails are 2 high on both sides, so
  nobody can jump in or fall out. The kit's **Leave game** (click twice) or `/hcm leave` is the way
  home.
- **A round.** In the gallery the kit has **Ready**, **Play solo** (only while you're alone, with
  `solo` on) and **Leave game**. A round starts after a 10-second bar once `min_players` (2) press
  Ready, or by itself 20 seconds after a second player arrives. Everyone in the gallery plays, up to
  `max_players`. Players go to spread-out spots on the top floor two a tick, wait 3-2-1 (held in
  place), then the floors start falling; anyone the server couldn't move to a spot watches that
  round from the gallery instead. Nobody can push anybody during a round: the round's players are on
  a main-scoreboard team, `hcm_nopush`, that never collides. A player on another plugin's
  main-scoreboard team (nametag colours, say) comes off it for the round and goes back on it after.
- **The floors.** Three floors 8 blocks apart: yellow on top, pink, light blue at the bottom. A block
  you stand on turns red at once and is gone `fade_ticks` (10 ticks) later, so standing still or
  jumping in place doesn't help: keep moving. Fall below the bottom floor and you're out, back in the
  gallery with your time ("You lasted 0:42 - 3rd of 6!"). After `round_seconds` (180) the edges fall
  in, one ring every 2 seconds, so every round ends. Players out on the same tick share their place.
- **A new arena every week**, the same for everyone: each floor is a disc, a rounded square, a ring
  with an island, a plus or a diamond, about 450 blocks, with no walls (a wall top would be a safe
  spot).
- **Between rounds** the arena puts itself back: every block of the box is checked against the
  week's plan and fixed (about 1,400 blocks at `reset_blocks_per_tick` 400, at most 3 ms a tick,
  paused above 40 MSPT), and the lobby opens on whole floors a couple of seconds after the results.
  Anyone in the arena who isn't in the gallery is moved out of the way first.
- **Scores and tokens.** Solo times go on this week's solo board (`ffsolo`, longest first) and
  multiplayer wins on this week's wins board (`ffwins`, a count). Tokens are the normal skill rewards,
  under `daily_cap` (35): **5** for your first full round of the day (a round played out with others,
  or 20 seconds solo), the solo milestones of 30, 60 and 120 seconds (**5**, **10**, **15**, once ever,
  each paid in full or waiting for another day), and today's pick. **A win pays nothing extra**, so there's nothing to gain by taking turns to lose.
  Leaving a round earns nothing. Lasting a whole minute counts toward the "Last a whole minute on
  Falling Floors" achievement (15).
- **The restart hold:** in the minutes before a scheduled restart no new round starts (and nobody
  new comes in); a round already going finishes. A countdown or solo round also doesn't start when
  it might still be going at the next restart (at its longest: the 10-second countdown,
  `round_seconds`, then about 40 seconds more while the edges fall in), and `/hcm games check` warns
  when `round_seconds` is longer than `games.restart_hold_minutes`.
- **Safety.** The arena is one box, 48 x 40 x 48 at `origin` (shipped x 6688-6735, y 176-215, z
  8544-8591, 576 blocks from everything else). Before anything is written it must be 32 blocks from
  every Fresh Courses area
  (switched on or not), the kept courses and the Clubhouse, 16 from every hand-built course and from
  the world's spawn and `games.fresh.safe_spot`, and inside the world's heights and border. The
  first time, the box must be empty: anything in it closes the game, touching nothing, until `/hcm
  games floors claim confirm`. After that nobody, admins included, can change a block in the box
  while the game is on ("This is the Falling Floors arena - it puts itself back. Use /hcm games
  floors."), and during a round the only blocks that change are floor blocks turning red, then air
  (at most 128 a tick). After a crash, the next start puts every floor back before anyone comes in,
  and everyone's things come back as from any world game. A reset that can't put the floors back
  three times closes the game and names where; `/hcm games floors reset` opens it again.

| Key | Default | Meaning |
|---|---|---|
| `falling_floors.enabled` | `false` | The game's switch |
| `falling_floors.origin` | `[6688, 176, 8544]` | The box's lowest corner; x and z are rounded down to the 16-block grid |
| `falling_floors.fade_ticks` | `10` | How long a stepped-on block stays red, 6-20 ticks |
| `falling_floors.min_players` | `2` | Ready players that start the countdown |
| `falling_floors.max_players` | `12` | Most players in the arena, 2-16 |
| `falling_floors.solo` | `true` | Whether a lone player may play a solo round |
| `falling_floors.round_seconds` | `180` | Then the edges fall in, 30-900 |
| `falling_floors.reset_blocks_per_tick` | `400` | How fast the reset between rounds writes |
| `falling_floors.daily_reward` | `5` | Tokens for the first full round of the day (0-50) |
| `falling_floors.milestones` | `[30, 60, 120]` | Solo seconds for the three milestones |
| `falling_floors.milestone_rewards` | `[5, 10, 15]` | Tokens for each milestone, once ever and in full (each 0-50) |
| `falling_floors.daily_cap` | `35` | Most tokens Falling Floors pays a player a day: every milestone and the daily, since one round that first lasts 2:00 passes all three (5 + 10 + 15 + 5). Below their sum the games WARN at load |

**Verify in game** (on Java and on Bedrock, before switching it on for the family)

1. `games.falling_floors.enabled: true`, `/hcm reload`. Within a few seconds `/hcm games floors
   status` shows "lobby" and "resets: 1 done", and `/hcm games check` says "Falling Floors: box fits
   (...), claimed, floors ready".
2. On a tablet, `/hcm play tnt_run`: you're in the gallery holding Ready, Play solo and Leave game.
3. Play solo and stand still after Go: the block under you turns red, then it's gone. Fall through the
   three floors: you're back in the gallery with "You lasted 0:..!".
4. Three players: two press Ready, the bar counts 10, everyone is on the top floor, 3-2-1, Go. The
   last one standing wins: the results go to the gallery, the win is on this week's wins board, and
   the winner's tokens are the same as everyone else's.
5. The next round starts on whole floors a couple of seconds after the results.
6. Stop the server mid-round: after the restart `/hcm games floors status` shows a reset first, the
   floors are whole before anyone can come in, and everyone's things are back.
7. As an admin, try to break a floor or gallery block: refused, naming `/hcm games floors`.
   `/hcm games floors tp` (refused until the floors are built and checked) takes you to the gallery
   to watch.
<!-- ---- end Falling Floors ---- -->

### The Hub (0.44.0)

The owner: "We have this huge Spawn that players join into the first time ... we dont use it at all ... do
the event in the First spawn/hub so it simply gets used ... we need a way for all players to simply get to
and back from the world we play in", and "a 'Bag' that you take home with you and that is the only thing
you keep from that world".

**Going.** One tap: the **Hub** button (top left of `/hcm arcade`), the Hub tile on the Games screen's
Together tab, `/hcm hub`, or `/hcm play hub`. Like visiting the Clubhouse: **your things stay safe at
home** (saved first, the same way every game saves them), and you arrive in the Hub in Adventure mode with
a small kit:

- **Your Bag** (a bundle, slot 5): tap it to see what's in it.
- **Leave game** (a door, slot 9): click twice to go home. Your things come back, and so does your Bag.

Nothing comes in with you, so nobody flies, builds or brings gear: it's fair for everyone (the Hub's world
is read-only for everyone but admins, as every Games world is).

**The Bag.** Whatever you win in the Hub (a turkey's feather, a Turkey Mini) lands in your inventory there,
and the Bag's screen shows it. When you leave, it is banked before your things come back and **handed over
at home**: written first, never dropped, and anything that doesn't fit waits for `/hcm leave`. That is the
games' own carry, which already brings home anything that reaches a player during a game.

**Events in the Hub.** (An event can later set its own rules for the Hub, such as building or flying.)

- **Catch the Turkey:** Hub visitors get their own turkey in every run, as at home. Its tokens pay as at
  home (the day's cap is the same); the feather and any Turkey Mini go in your Bag. If you go to the Hub (or
  home) mid-run with a minute or more left, a new turkey meets you there.
- **The Turkey Stampede:** the owner: "place like 100 turkeys all over the hub ... and let us go nuts and
  catch as many as we can ... a much more fun group event". At each run's start, **100 turkeys** are let loose
  within 80 blocks of the Hub's arrival spot (on open ground, in loaded chunks), dashing about and gobbling,
  for **10 minutes**. Everyone visiting the Hub can catch **as many as they can**: a tap and it poofs, and the
  action bar counts yours. **Each catch rolls the Turkey Mini's chance** (still one a player, and for sure on
  the last three days) and pays tokens under the day's cap. At the end everyone reads how many they caught.
  Your own turkey and its feather come as well; the stampede is extra. `hub_stampede` (0 = none),
  `hub_stampede_minutes` and `hub_stampede_radius` under `arcade.events.turkey`. **`/hcm turkey stampede`** (admin) lets one
  loose now, to try it: before 22 Nov the catches count but give no tokens or Mini.
- **The shout:** when a turkey run starts, everyone not in the Hub reads "Gobble gobble! Turkeys are out.
  Catch yours here, or with everyone at **[Go to the Hub]**". The link is a click (Java; on Bedrock use the
  Arcade's Hub button).
- The Family Feast's pot stays in the home world: food can't come into the Hub (your food is at home).

**Setting it up (once):**

1. The Hub's world may have **its own Multiverse-Inventories group**, or share your main world's (0.46.0: the
   owner's does, and is an economy world as well). Either way a visit saves your things first and gives you
   the kit, and they come back when you leave. With its own group nothing you carry at home is ever in the
   Hub's world at all, which is the tidier of the two.
2. Add it to **`games.worlds`, after your Games world**: `worlds: [games, fairyhub]`. Never first: the
   first one is where the Clubhouse, Fresh Courses and Falling Floors look when their own world isn't set.
   `/hcm games check` then checks its inventory group and game mode with the other Games worlds (on a Hub that
   shares the main world's group or is an economy world it says so: that is the check's advice for a Games
   world, not a fault in the Hub).
3. `/mv modify fairyhub set gamemode adventure` (the check asks for it).
4. Stand where visitors should arrive and type **`/hcm games hub here`** (without it they arrive at the
   world's spawn). `/hcm games hub status` says whether it's open, or why not, and who's in.
5. `/hcm reload`. The Hub button shows in `/hcm arcade` once it's open.

New players still arrive in the Hub on their first join and walk through its portal as before; they aren't
visiting (no kit, no session) and the Hub's world is read-only for them too.

| Key | Shipped | What it does |
|---|---|---|
| `games.hub.enabled` | `true` | Whether anyone can go (with `games.enabled`) |
| `games.hub.world` | `fairyhub` | The Hub's world: in `games.worlds`, with its own inventory group |

### The Clubhouse

<!-- ---- The Clubhouse (CLUBHOUSE-SPEC, WP-CH) ---- -->
One room in the Games world where racers wait before a race, courses and mini golf start, and
everyone hangs out after: "a waiting room, and the same room after the race so folks can hang out
and joke around and talk about what happened." Since 0.38.3 a Start on a course or a mini golf
course takes you through it (the owner: "Can you make it so we go to the clubhouse when click into
a game? I just feel like the clubhouse isnt really used"), and its walls show the week's best runs,
who is playing right now and your own stats. It is part of the world games, not a new game: you are in it inside your normal world-game
session, so your things are kept safe and come back when you leave. It ships switched on
(`games.clubhouse.enabled: true`), builds itself, and **while it is off, not built or not checked,
every race and round works exactly as before**.

- **The room (0.40.0: a golf club; the owner: "more clubhouse-like, like a golf club... a big room you
  could decorate for each holiday").** 32 x 16 x 32: dark-oak panelling to the chair rail, cream plaster
  above, tall paned windows, a coffered dark-oak ceiling under the glass roof, and two rows of tall
  columns with lantern sconces that split it into rooms while leaving every board in sight. Each wall's
  board hangs on a framed dark panel, like a club's leaderboard.
  - **The Great Hall** (the middle, north): the podium on a green under the results board (2 x 2
    plinths of gold, iron and copper, 1st on the room's middle line), a red runner up the aisle, two
    banquet tables in white cloth with chairs (gaps between them, never a bench) and candles down the
    middle, a 3 x 3 table south of each on the same line, the **Feast Pot** (a cauldron) centred on
    the west one and flowers on the east one, two chandeliers and the club's green banners. The room to
    dress for a holiday.
  - **The 19th Hole** (west): a bar with a back bar and four stools, a reading nook with the jukebox in
    the middle of a wall of books and two armchairs, and two armchairs by a brick fireplace (an iron
    screen in front of the fire, so nobody steps on it).
  - **The Trophy Gallery** (east): the trophy case on a dark-oak cabinet under the east wall's board,
    two armchairs facing it, a putting green with a red flag in its cup (north) and a card table (south).
  - **The Foyer** (the middle, south): sixteen spread-out arrival spots on black and white marble under
    Now playing, so nobody lands on top of anybody.
  - The hall and the foyer mirror about the room's middle line, everything odd-sized is centred on a
    line of its own, and the walls are high with the roof closed: no way out on foot. **No dark corner:**
    the floor isn't glass any more, so the room is lit instead (a mob spawns only at block light 0):
    hidden lights under the rugs and the runner, sconces, chandeliers, pendants, lamps, candles and the
    fire give every spot a mob could stand on light 6 or more, day and night (a test floods the plan's
    light). The room is rebuilt once at the first start of 0.40.0 (the plan's ALGO goes 3 -> 4; it is
    closed while it builds and verifies, a minute or two).
  - **Cushions (Paper 26.3).** Every chair, stool and armchair gets a cushion: green in the hall, red at
    the bar and the card table, brown on the armchairs. Anyone can sit on one (tap it), in the room's
    game session too, and get up again; nobody can break one or take it as an item. They are never
    saved, are put back once a second while the room is open (one whose chunk unloaded comes back) and
    come down when the room closes. **On 26.2 there are no cushions:** the chairs stay bare and the
    status says so. An owner-built room gets none (its chairs are yours). `/hcm games clubhouse status`
    shows "cushions: 34 of 34".
- **Visit any time:** `/hcm play clubhouse`. The kit: **Go!** (slot 0, the leader's, while a
  race is being set up), **Play together** (slot 1: a picture for every game your group can play),
  **Results** (slot 2: named "Results - your last run" after a solo run or round here and "Results -
  the last race" otherwise, whichever is newer), **Go now** and **Stay here** (slots 3 and 5, while you're on your way to a
  course or a round), **Watch live** (slot 4, while a race is going), **Games** (slot 6, pick a
  game), **My stats** (slot 7, while the boards are on: your times and tokens, as a screen) and
  **Leave game** (slot 8, click twice). Visiting also works from the Games screen's **Together** tab
  ("The Clubhouse - 2 here · visit!", while it's open) and the Arcade's Clubhouse door. No damage, no
  pushing, and nobody can change a block of the room. Chat is normal chat.
- **Before a party race** every member of the lobby can tap **Go to the Clubhouse** on the party
  screen and wait there. When the host presses Start, everyone waiting is taken straight to the grid;
  members who didn't go are seated exactly as before. It's optional.
- **Before Race Night** the join message and the Race Night screen offer **Wait in the Clubhouse**;
  racers there are taken to the grid at seating time. Nothing else about the night changes.
- **After a party race** a racer who finishes (or doesn't) comes back to the Clubhouse instead of
  going home ("Back in the Clubhouse! Look at the board for the results."). When the race is over the
  board shows the order, times and gaps, and the host's party screen has **Race again**, which takes
  everyone still in the Clubhouse back to the grid. While a party is racing, its screen hides **Go to
  the Clubhouse** and **Take a rider** (like Invite, Ready and the Cup); **Watch** stays for anyone not
  in the race.
- **After Race Night** everyone goes to the Clubhouse. The night's top three stand on the podium,
  "Photo time!" shows for 10 seconds, a firework (no damage) goes off over 1st, and the board shows
  the night's standings. Ties on points follow the night's own ranking.
- **After golf together** the group comes to the Clubhouse and the board shows the group's order.
  **Play again together** works from there: the Results item's card offers it, and the host's Start
  on the golf party screen takes everyone waiting in the Clubhouse straight to hole 1.
- **Courses and mini golf start here** (`solo_first`). Start on any course (every kind, the Dropper
  too) or mini golf course: from its screen, Today's pick, a Fresh Courses or Weekly Cup screen, a
  join sign, `/hcm play <course>` or Play again (the warm-up choice still comes first, and is kept
  across the trip) brings you into the Clubhouse first. The title says "Off to Sky Rings!", the
  action bar counts down "Sky Rings in 5" (`first_seconds`), then you're taken to the start and the
  usual 3-2-1 runs. **Go now: Sky Rings** (slot 3) skips the wait; **Stay here - hang out** (slot 5)
  stays, and you start again from **Games**. While a trip is waiting you're never timed out.
  Straight to the start, exactly as before, when the Clubhouse is off (or still building, or failed
  its check), the course is in another world, the restart hold is on (the start is refused as
  before), you have a rider booked, it's an admin's test run, or you're in another game. If the
  hand-out can't be made (the restart hold began, the course closed) you stay in the Clubhouse and
  read why.
- **After a solo run or a round alone** (`solo_after`) you come back here instead of going home
  ("Back in the Clubhouse! Sky Rings 1:23.4"; golf: "Back in the Clubhouse! Tiny Golf 24 strokes (2
  under par)"), and your own results screen (golf: the scorecard) opens a moment later. **Play
  again** takes you straight back to the start line or hole 1: no trip home, no inventory swap.
  **Back to the courses** lists them. These results are yours only: the board and a party race's or
  golf group's Results aren't touched, and your Results item shows yours until a newer race result
  comes. A run with a rider, a test run, a course in another world, or the Clubhouse closing for the
  restart ("The Clubhouse is closed for the restart, so you're going home.") goes home as before.
- **Leave game** partway through a run or round that started from the Clubhouse brings you back
  there ("You left the course - back in the Clubhouse. Leave game again takes you home."; nothing of
  the run is recorded, as with any Leave game). **Leave game** in the Clubhouse takes you home with
  your things. `/hcm leave` always goes straight home.
- **The Games item** opens the Games screen in the Clubhouse: courses, Fresh Courses, the Weekly Cup
  and golf start from here (handed straight to the start), and cabinets (Snake, Connect Four,
  Tic-Tac-Toe and the rest) play right here on their screens; a Connect Four or Tic-Tac-Toe invite
  reaches you here, and a cabinet screen open keeps the 30-minute clock still. Games of luck, crates,
  the Scratch Ticket, Card Packs, Falling Floors and Race Night are played outside: "That one isn't
  played in the Clubhouse - tap Leave game first." The Arcade, the Wallet and the guide still don't
  open inside a game.
- **The boards** (0.38.3, `boards`): the walls give you a reason to hang out.
  - **The results board** is on the north wall. While a party race, Race Night or golf group is going
    it shows the live positions (place, name, lap or checkpoint, gap; golf: the group's card), at
    most once a second. When it ends, it shows the final result.
  - **This week's best** is on the east wall. It shows each course's fastest run this week and who
    ran it, eight to a page. Then comes a page with the week's best golf round (fewest strokes
    against par), Today's pick and its bonus, and each Weekly Cup's leader. Last come the all-time
    records. Pages turn every 8 seconds. It starts again with the weekly boards: a hand-built
    course's week turns with the weekly quests' `arcade.quests.week_starts` at midnight, the Cup's with the Cup
    at 04:00. A Fresh course or a golf course keeps each player's best, so it counts on this week's
    page only if that best was set this week.
  - **Now playing** is on the south wall. It shows who is in which game right now and how far along,
    for example "Sam - Sky Rings - ring 3 - 0:41", "Lee - Tiny Golf - hole 4", "Ana - Snake" or
    "Max - in the Clubhouse". Games come first, then cabinets, then the Clubhouse. It shows up to
    seven rows ("and 3 more"), with "Cheer them on: /hcm play cheer" while anyone is in a game.
    Cheers reach the racers of a party race, Race Night or golf together, and with no race going,
    everyone on a solo run (the clock running or warming up) or in a round alone.
  - **My stats** is on the west wall, and you see only your own. It shows your runs this week, the
    tokens you won from games this week, your best golf round, and your personal bests with your
    place on each course ("Sky Rings 1:02.4 #2"). The **My stats** item opens the same numbers as a
    screen, with every course you've played. Tokens from games are the ledger's winnings from the
    skill games, courses, Fresh Courses' goals, the Dropper, Race Night, Falling Floors and Weekly
    Cup prizes. They never include games of chance, and never count a Cup entry or its refund.
    Tokens never become money.
  - The shared boards show only names, times and scores the high-score boards already show.
- **NEW RECORD! (0.38.4).** When a solo run or a round alone that set the course's all-time record
  lands back in the Clubhouse (`solo_after`), everyone in the room sees the title **NEW RECORD!**
  (small line: who, which course, the time), the kid-safe burst goes up over the podium, and chat
  reads "<name> set a new record on <course>: <time>". Outside the Clubhouse (the switches off,
  another world, a rider, a test run) a harmless burst goes up where the player stands instead; a
  round "changed while played" is never a record.
- **The trophy case (0.38.4; on the east wall's cabinet under the east board since 0.40.0, the labels
  flat on the wall since 0.39.1).** A row of item frames, one per
  all-time record on the Fame board's list (the courses first, then golf): a gold ingot for a
  course's record, a golf ball for a golf course's, each with a label over it in three short lines:
  the course, the time or score, and who holds it (0.38.7; before, one long line that ran into the
  next label). Every other label hangs a block higher, so labels never touch, on Bedrock too, where
  they show as name tags. At most 8 (the board's rows). Nothing to tap: a frame can't be turned,
  popped or taken, and like the boards it is redrawn from the boards' cache (read every 30 s while
  anyone is in) and swept at every start, so a crash leaves nothing behind. Owner-built rooms: stand
  where the first frame goes, your back to the wall, facing into the room, and run `/hcm games
  clubhouse trophies`; the row runs to your right, **a frame every other block, so eight frames need
  15 blocks of wall** (0.38.7; before, the frames were side by side over 8 blocks). Without it there
  is no trophy case (nothing fails). **A room set up before 0.38.7:** the same spot now reaches 15
  blocks, and nothing checks the wall, so walk it: if the row would run past a corner, into a side
  wall or across a doorway, stand further left and run `trophies` again.
- **The jukebox (0.38.4; since 0.75.0 in the Rose Corner, the pink corner by the yellow road; in a lower Clubhouse in the
  19th Hole's wall of books).** A real jukebox. Tap the jukebox, Java or Bedrock, or tap
  **Songs** on the Games screen's Together tab while you are inside, and a Songs screen lists every
  record the server knows (22 in this build), its title in the name. Tap one: "Sam picked Pigstep"
  and it plays for the room; tap another while one plays and it goes next ("Next: Cat"); **Quiet**
  stops it. The disc is the room's: it is never an item anyone gets, it comes out when the music
  runs out, when the room closes or moves, and when the plugin stops, and a disc left by a crash is
  taken out when the room opens. The sound is the ordinary jukebox block sound (Geyser plays it
  like any jukebox); the Sound Muffler has no jukebox group, so the owner's zones can't hush it.
  Owner-built rooms: place a jukebox, stand on it and run `/hcm games clubhouse jukebox`. Without
  one there is no music. The generated room gains the corner once at the next start (the plan's
  ALGO goes 1 -> 2 and the room converges: only the corner's blocks are written).
- **The family week (0.38.4).** Points per player per week: a finished run 1, a personal best 2,
  the week's best 3, a record 5, a party race win 3 (at least two racers), a round of golf 1, a
  hole-in-one 3, a cheer given 1 (one that someone racing heard; at most one cheer every 10 s) - at
  most 10 points a day each, so the youngest can keep up and nothing can be farmed. Every write is
  once per event: a voided or test run never scores, and a re-shown result writes nothing. The Fame
  board's fourth page, **Family week**, lists everyone ("1. Sam 14 pts - 3 wins"; "No points yet
  this week - go play!" before anyone scores), and My stats says "This week: 9 pts, 2nd" (on the
  wall, where it takes the row of the fourth personal best: the wall now shows three, the screen
  still shows them all; and on the screen's new tile at slot 20). **The week is the wall boards'
  week:** it turns at local midnight on `arcade.quests.week_starts`, NOT at the Weekly Cup's 04:00.
  **The ceremony:** when the week turns, the first time at least two of last week's top three are in
  the room (within the next 7 days, and not while the room is sending everyone home for a restart or
  another Photo is waiting), they are placed on the podium, "Photo time!" with "Last week's top
  three" shows for everyone in the room, the firework goes up over 1st and the room reads "Last
  week: 1. Sam, 2. Lee, 3. Ana". Once a week, kept across restarts (`gen.clubhouse.week.done`,
  written before the podium, so a crash never repeats it). It can run up to about 30 s after the
  second of them walks in (it waits for a boards' read that carries the new week). Points never
  become tokens or money.
- **The feast tables (0.38.6; the Great Hall's banquet tables since 0.40.0).** Two white-cloth tables,
  3 x 5 each, either side of the runner up to the podium, ten plates on each table's outer rows. They
  are the Family Feast's progress: 20 plates fill with food as the
  family puts food in the Feast Pot at home, and a line reads "Family Feast 137 / 150" with a bar. A
  helper who hasn't seen the full table gets the room's ceremony when they walk in (a title, the
  "Thankful for" line and 20 s of bursts). The tables stay all year as furniture; the food is only
  there while the Feast is open. The plan's ALGO goes 2 -> 3 and the room converges at the next start.
  The room pays nothing: the Feast pays from the arcade. See [The Family Feast](#the-family-feast).
- **Locked in place.** Every board hangs flat on its wall like a sign, facing into the room, just off
  the wall, and big enough to read from anywhere in the room. They used to turn to face whoever
  looked at them, half into the wall from the side.
  - **On Bedrock**, Geyser draws each board as a floating name tag (a Java text display reaches
    Bedrock as an invisible armor stand's name tag; Geyser carries over neither the locked facing
    nor the size). A name tag always turns to face you and is smaller, but the words are the same.
  - The boards are floating text only: the room's blocks never change, so it isn't rebuilt or
    checked again.
  - The database is read off the main thread: every 30 seconds while someone is in the Clubhouse,
    and a few seconds after someone arrives or comes back from a finish. Nothing is read while it's
    empty.
  - `boards: false` takes down This week's best, Now playing and My stats, and the My stats item.
    The results board stays.
- **Watchers.** Anyone can come and watch without racing: **Watch** on the party screen and the Race
  Night screen, or `/hcm play clubhouse`. A watcher is never put in a race, never counted and never
  paid, and is on no racer list.
- **Watch live.** **Watch live** in the Clubhouse kit (while a race or golf group is going), or
  `/hcm play watch [<player>]`, takes you to the course being raced, in **spectator mode**: fly round
  it, look into the Dropper's shafts, follow a racer by clicking them. On a Mountain Run v2 you start 6
  above the viewing stand at the bottom, looking north up the mountain. You can't leave the course's
  area (a move out of it just stops at the edge, and the area never reaches below the world's floor)
  and can only follow players in that race or group. Other players
  don't see you at all; watchers see each other. The action bar shows the race's positions
  ("Watching live" before there are any), then "| /hcm play clubhouse to go back"; `/hcm play
  clubhouse` brings you back in adventure mode with the kit, and so does the race's end, in time for
  the results and the photo. Every way out (Leave game, a quit, the restart hold, the games off, a
  crash) puts back the game mode you came with; a watcher who leaves or quits is first brought down
  to the Clubhouse's floor, never left in mid-air where they flew.
- **Cheer.** `/hcm play cheer` sends the racers "<name> cheers for you!" on the action bar, once
  every 10 seconds; with no race going (0.38.3) it reaches everyone on a solo run or in a round alone,
  the ones Now playing shows, and with nobody in a game: "Nobody's in a game to cheer for right now."
  A racer who'd rather not: `/hcm play cheers off` (kept; `on` turns them back on).
- **Ride along.** A boat driver can take **one** passenger in the back seat, on a solo boat run, a
  party race or Race Night: **Take a rider (back seat)** on a boat course's screen, on the party screen
  of a boat course, and on the Race Night screen once joined, or `/hcm play rider <player>`. It's an
  invite (key `rider`: the Play? screen, [Accept] on Java, `/hcm play accept`; `/hcm play invites off` covers
  it). The rider hops in behind the driver at every start, grid and re-grid, holds the item "Riding
  with <driver> - hold on tight!", can't get out mid-run, and is never timed, counted, paid or on a board.
  Their **Leave game** ends only their ride; when the driver finishes, stops, leaves or disconnects,
  the rider goes with them (to the Clubhouse after a party race or Race Night, home after a solo run),
  their things back. A ride that waits in the Clubhouse goes on at the driver's next race from there
  (Race Night on a track with no viewing stand, a party's Race again), and ends when either leaves
  the Clubhouse or after 5 minutes with no race. A rider can't be pushed by other players. Off the
  boat (the driver on the stand) the rider is held to the stand by the racers' own rule and radius
  (`stand_radius`), so a rider is never on the racing line (being unpushable doesn't stop a boat a
  player is driving), and elsewhere is kept within 4 blocks of the driver. Nobody racing, watching, in
  a party or in another game can ride, nor anyone the play gate would refuse (no `hcm.games.play`, or
  not in a world games are played in: the picker leaves them out, `/hcm play rider` refuses them, and
  the gate is asked again on Accept and when they get in), and no new rides start in the restart hold. A passenger doesn't change a boat's speed, so the driver's run
  counts as normal; with `games.trials.rider_runs_count: false` a run with a rider (at any point of it)
  is just for fun (no board, record, rewards or Cup time, told before the invite and in the finish
  line; in a party race the driver's place still stands) and Race Night takes no riders. Ride along is
  part of the Clubhouse: while it isn't open (off, or not built and checked) there's no Take a rider
  anywhere.
- **Time limits.** None since 0.85.1. With `max_minutes` above 0, anyone in the Clubhouse so long with no race
  or party going is sent home, with a warning a minute before; never out of the Game Parlor. In the restart hold nobody new comes in, except arriving from
  a game already going: a party race, golf group or Race Night that ends then still brings its players
  here, and so does a solo run or round alone that started through the Clubhouse. Everyone there is
  sent home a minute after the hold starts (or after they arrive), with a
  warning, and always at least 5 seconds before the restart's minute (sooner than the minute with
  `restart_hold_minutes: 1`), so nobody is in it across a restart. From 66 seconds before the restart
  to the end of its minute, too late for that minute, it takes nobody at all: a party race or golf
  group that ends then sends its players home with their things, reading "The Clubhouse is closed for
  the restart, so you're going home.", and a Race Night sends its racers home with the night's own line
  (its results skip the board). With a one-minute hold that is the whole hold. After a crash, their
  things come back at the next join as from any world game.
- **One place at a time.** From the Clubhouse, the Games item (or `/hcm play <course>`) starts
  courses and golf and opens the cabinets; everything else says "That one isn't played in the
  Clubhouse - tap Leave game first." From any other world game, another game still says "Finish your
  game first (/hcm leave)". Going from the Clubhouse to a race, a course or a round hands your
  session over; nothing is saved or given back twice.
- **Nothing here pays or counts.** The Clubhouse moves no tokens and counts toward no board, quest,
  achievement or Cup; a race from it is the same race as always. A run or round started from the
  Clubhouse is the same run as always: times, boards, the Weekly Cup, Today's pick's bonus and
  rewards count exactly as from home.
- **Safety.** The generated room is one box, 32 x 16 x 48 at `origin` (0.41.0: the main room's 32 x 16 x 32
  and, in its last 16 rows, the side rooms; shipped x 6080-6111, y 160-175, z 8544-8591, 576 blocks from
  everything else), checked like the Falling Floors arena: 32
  blocks from every Fresh Courses
  area, the kept courses and the arena, 16 from hand-built courses, spawn and `games.fresh.safe_spot`,
  inside the world's heights and border. The first time, the box must be empty: anything in it closes
  the Clubhouse, touching nothing, until `/hcm games clubhouse rebuild confirm`. It is built with the
  Fresh Courses writer (3 ms a tick, paused when the server is busy), checked block by block, and
  nobody comes in until the check passes; a failed check closes it, and every flow goes back to
  today's. Nobody, admins included, can change a block of the generated room while it's on.
- **Your own room.** Build one by hand, stand where visitors should arrive and run `/hcm games
  clubhouse here` (in a Games world: another world is refused, and `/hcm games check` warns about a room
  stored in one); set the podium with `/hcm games clubhouse podium <1|2|3>` and the results board
  with `/hcm games clubhouse board`. Stand where it goes with your back to the wall, facing into the
  room: it hangs facing the way you face, squared to north, east, south or west, at 1.5x. Set the
  walls' boards the same way with `board fame` (this week's best), `board playing` (now playing) and
  `board stats` (my stats). They're optional: a wall with no board set shows nothing. `/hcm games
  clubhouse status` lists them. A results board set before 0.38.3 keeps the way you faced then, so if
  it faces the wall, set it again. The trophy case and the jukebox (0.38.4) are set the same way:
  `trophies` where the first frame goes (your back to the wall; the row runs to your right, a frame
  every other block, 15 blocks for eight) and
  `jukebox` standing on a real jukebox, and `feast` (0.38.6) standing on the feast table facing across it
  (ten plates to your right, ten ahead); all optional, and status lists them as "not set (optional)". Nothing is built or guarded then. `/hcm games clubhouse generated`
  goes back.
- **Your things.** Nothing in the Clubhouse ever empties your inventory: a kit change takes only the
  kit, and anything that arrives while you're in it (an auction win, a Mini) comes home with you.

#### Upstairs: the secret trophy room and the Game Parlor (0.43.0)

Two rooms over the side rooms (the box is the same 32 x 16 x 48; they use its top half, y 9-15 from the
corner). Each has its own walls, a glass roof and lights; you reach them by tapping, not by stairs.

**The secret trophy room** (over the Trophy Room). The owner: "her own little trophy room (make it a secret
room) that shows all her high scores."

- **The way in** is a dark-oak door standing against the Trophy Room's back wall, east of the podium
  (0.45.0; it was a gold star on that wall). One tap, either click: a whoosh, a sparkle, and you're in.
  **Everyone can** (0.44.2: `hcm.clubhouse.secretroom` is everyone's by default, since the room only ever
  shows each player their own trophies). Take it from someone with `/lp user <player> permission set
  hcm.clubhouse.secretroom false`: they see no door and get no message.
- **Every visitor sees only their own trophies.** They're drawn for that player alone, so two visitors stand
  in the same room and each sees their own shelves. Your head and name stand on the pedestal in the middle.
- **Trophies come from what the games already keep**, with no new scoring: **firsts** (first arcade game,
  first race, first round of golf), **games played** (5, 10, 25, 50, 100: every run of every skill game,
  never a game of chance), and a **best** for every board you have one on: each cabinet's Classic (its cup
  is the medal it reached: gold, silver or bronze), each course's time, each golf course's strokes.
- **A new trophy bursts once**, with sparkles and a fanfare, the first time you come in after earning it
  (remembered per player).
- The door on its north wall takes you back to the Trophy Room.
- `secret_room.enabled: false` (under `games.clubhouse`) doesn't build it.

**The Game Parlor** (over the Arcade Room). The games of chance as machines you tap: two Ore Slots, the
Wheel, Coin Flip, Twenty-One and Higher or Lower. They run through **the same gate as anywhere else**:
`hcm.games.chance`, the day's `chance_daily_tokens`, Take a break and the cooldowns.

- **The way in (0.75.0)** is a secret book in the library upstairs; where exactly stands in `config.yml` above
  `games.clubhouse.parlor`, and `/hcm games clubhouse status` tells an admin. **Crouch and tap it.** The door inside leads
  back to the same bookcase. (In a lower Clubhouse it is a plank of the north wall.) The first time somebody who is no admin and
  can open it is online with an admin, the admins read so once, with the command that locks them out.
- **Until 0.74.0** it was a secret book (0.52.1; the owner's four-year-old walked straight up to 0.50.0's lever and into the
  Parlor): in the 19th Hole's reading nook, the wall of books, **the top row, second book from the south end** (the
  end nearest the fireplace). **Crouch and tap it**: a plain tap does nothing at all, and nothing is drawn on it.
  (0.50.0-0.52.0: a small lever beside the books; 0.45.0-0.49.0: a glowing gold star; before that, a door.) Nothing marks it. It needs **`hcm.clubhouse.parlor`** (new in 0.45.0, everyone's by default) **and**
  `hcm.games.chance`: without both the book does nothing even crouched, and a machine does nothing. Lilah's path (foyer, hall,
  Arcade Room, Trophy Room) never passes it. **To lock the Parlor down:** `/lp group default permission set
  hcm.clubhouse.parlor false`, then give it to the adults with `/lp user <player> permission set
  hcm.clubhouse.parlor true`.
- Inside, a Clubhouse visitor may open a game of chance (anywhere else in the Clubhouse they still can't).
  The rest of the gate is unchanged.
- Green felt floor, two card tables with chairs, a brass rail, lanterns from the beams. The door on its
  north wall takes you back to the 19th Hole.
- `parlor.enabled: false` (under `games.clubhouse`) doesn't build it.

##### The slot machines (0.48.0)

Four machines, each a game of its own, each with its own symbols and its own feel. They all give back about the same
share (each screen says exactly what, worked out from its own paytable); what differs is how often a machine pays
and how much.

| Machine | Played for | How it feels | Shipped numbers |
|---|---|---|---|
| **Ore Slots** (`ore_slots`) | tokens, or dollars with money play | The classic: something comes back about 1 spin in 3 | stakes 1, 2, 5; top line 50x |
| **Nether Slots** (`nether_slots`) | tokens, or dollars with money play | Rare and big: a spin pays about 1 in 12, two the same pays nothing | stakes 1, 2; lines 6x to 100x, three Wilds 125x |
| **The Motherlode** (`motherlode`) | **$5 a spin**, money only | The big pot: three Wilds (about 1 spin in 594) takes it all | pot starts at $50; every spin adds 25 cents |
| **Farm Slots** (`farm_slots`) | **$1 a spin**, money only | The small pot, taken often: three Wilds about 1 spin in 146 | pot starts at $10; every spin adds 5 cents |
| **Deep Mine** (`deep_mine`, 0.49.0) | tokens, or dollars with money play | Three rows, all of them lines: at least one row pays about 92 spins in 100 | stake per row 1, 2, 5 (a spin costs 3, 6, 15); lines 3x to 16x the row's stake |
| **Mob Slots** (`mob_slots`, 0.49.0) | tokens, or dollars with money play | A bonus round: three Creepers (about 1 spin in 182) give 5 free spins | stakes 1, 2; lines 2x to 20x |

- **Deep Mine's three rows.** You pick what goes on each row, and a spin costs three times that: all three rows are
  always played. Each row is a line of its own, drawn and paid exactly like a one-line machine's, so two or three
  rows can pay on the same spin; the screen says what each winning row paid and the total. In dollars the chips
  build the per-row amount, and a chip is offered only while the whole spin still fits the biggest stake ($15 a row
  is the most with the shipped $50). Deepslate ores; the Wild is a lantern.
- **Mob Slots' free spins.** The Creeper is this machine's Wild: it stands in for any drop, and three of them pay
  the top line **and** give `free_spins` (shipped 5) free spins at the same stake. They are played at once, one
  after another on the screen with a running total; a free spin that lands three Creepers pays its line but gives
  no more. The whole round (the first spin and its free spins) is decided and paid as one before anything is
  shown, and "gives back about N" on its screen is the whole round's exact return, the free spins counted.
- **Never over the cap.** Neither machine can decide a round that pays more than the round's cap: Deep Mine's rows
  are each held to a third of it, and a Mob Slots spin to a sixth (one spin and five free spins), by how the tables
  are solved, never by cutting a total afterwards.

- **The pot machines.** One set price, no chips. A share of every spin (`feed_percent`, shipped 5) goes into that
  machine's pot, which everyone can read on the machine in the Parlor ("The Motherlode · $212") and on its screen.
  Three Wilds takes the whole pot: the starting amount is the three-Wilds line's own pay, and what the spins added
  is paid on top, once. Whoever is in the Parlor is told a moment later (0.75.0: nobody outside it) (after the reels have stopped), and the console
  logs it. The pot then starts again. The lines pay a little less than on Ore Slots because of the share that goes
  to the pot; lines and pot together give back what the screen says.
- **Money only means money only.** A pot machine never takes tokens. It needs `hcm.games.money` and the Parlor like
  all money play, counts against the day's money limit (50 spins of The Motherlode is the $250 day), and Take a
  break's pause stops it. Its price needn't be one the chips can make.
- **The pot is safe.** It is kept in the database, so a restart keeps it. It is set back to its start before it is
  paid, so it can never be paid twice; if the economy won't take the payment it is kept for the player and paid
  within a minute of it working again. A pot that can't be read is neither fed nor paid until it can be.
- **A cap.** No pot grows past `/hcm games parlor pot cap <dollars|off>` (shipped $1000); at the cap, spins simply
  stop adding to it. `/hcm games parlor` shows each pot, the cap, and what was taken from pots today.
- **Where they stand.** Along the Parlor's back wall beside the ticket booth: Nether Slots, Farm Slots, the booth,
  The Motherlode, and since 0.49.0 Deep Mine and Mob Slots (models `machine_deepmine`, `machine_mobs`). They are displays, so nothing is rebuilt and a saved room gets them too; in an owner-built room,
  stand where one goes and type `/hcm games clubhouse parlor <game>`. A machine whose game is switched off isn't
  drawn. Models: `machine_nether`, `machine_farm`, `machine_motherlode` (placeholders until you drop your own in).
- **Their numbers are in config.yml**, like every machine's: `games.nether_slots`, `games.motherlode` and
  `games.farm_slots` have the same keys as `games.ore_slots` (with their own symbol names under `reels` and `pays`),
  and the pot machines add `feed_percent`. Each is solved exactly: a stake that can't give back 85 to 95 of every
  100 is left out with a WARN, as on Ore Slots.

##### NPCs in the world games (0.52.0)

The NPC players (0.51.0) join the multiplayer world games too. The same rules hold: their names carry the gear and
stars, nothing they do is real, and each player's NPC setting (and a parent's lock) decides.

- **When they join.** A real player waits alone in a game's lobby for `games.cpu.join_after_seconds` (20); then an
  NPC joins, then another every 8 seconds, up to 3, only into places no real player has, and only while every real
  player there has NPCs on. A real player who arrives takes an NPC's place. An NPC plays one world game at a time.
  NPC-only "show" rounds never run in the world games.
- **Racing with friends (parkour, elytra rings, boat).** NPCs sit in the party lobby (the host may then start alone)
  and race from grid spots behind the real racers (the real grid is unchanged). Each follows the fastest real run of
  that course since the server started (recorded in memory), or else the checkpoints at the record holder's pace, or
  else the checkpoints at a set pace; hard NPCs are close to it, easy ones much slower and sometimes stop or go back
  a checkpoint. They show in the race's places, bossbar, chat ("Ozzie ⚙ NPC came 1st!") and results; the race never
  waits for them, and every real racer's board, reward, Weekly Cup time and party win are worked out as if they
  weren't there. Boat NPCs are shown seated (a real boat would bump yours); elytra NPCs glide where the game allows.
- **Race Night.** While everyone on the night's list has NPCs on, NPC boats fill a race up to 4 racers, on grid spots
  no one has. They appear only in the night's chat ("no points"): never in its standings, points or prizes.
- **Falling Floors.** NPCs play your round with you, stepping between tiles by the real floor (they never change a
  block; their own steps show as red dust); an easy one sometimes waits too long and drops. "Ozzie ⚙ NPC lasted 42 s"
  is told to the round; results, rewards and the wins board never see them.
- **The Floor Is Lava.** In Group they join at once, in Challenge from the next round; they walk the room and climb
  when the warning comes (easy ones later and slower). A touch of the lava puts them back on dry ground (Group,
  Little) or out (Challenge, "lasted N rounds"). They never collect stars or change a count. **Little** (Lilah's):
  at most one NPC, always easy, and only when everyone in the room has NPCs on and set to easy.
- **Golf together.** NPCs join the group's card from the first tee and play strokes drawn by level (easy about par+2
  a hole, medium par+1, hard par): a swing, the ball's arc to the cup, a walk. The group never waits for them and
  every real row, round and reward is unchanged.
- **Not yet seen on a server:** The Floor Is Lava's Group was watched on the test server (three NPCs came to play,
  bodies in the room, no errors); the races, Race Night, Falling Floors and golf have been tested only in code.

##### NPC players (0.51.0)

Computer players for when the server is quiet. The owner chose the wording: they are **NPCs**, and their name always
carries a gear and their level in stars, **Tansy ⚙ ★★★**, so nobody, Lilah included, mistakes one for a real player.

| NPC | Level | How they play | Skin (built-in; since 0.77.0, Pip 0.77.2, each has a look of their own with the pack) |
|---|---|---|---|
| Pip | ★ easy | chatty: waves and cheers most | Sunny |
| Biscuit | ★ easy | has a favourite racer (the Rabbit) | Kai |
| Wren | ★★ medium | careful: small pretend stakes, never doubles | Noor |
| Mabel | ★★ medium | has a favourite racer (the Pig) | Makena |
| Ozzie | ★★★ hard | bold: big pretend stakes, quick | Efe |
| Tansy | ★★★ hard | careful | Zuri |

- **Clubhouse regulars.** (0.53.0: they **walk**: in from the front door, between their places and out again, at a
  person's pace, around anyone in the way, on paths worked out from the room's plan.) While anyone is visiting, `regulars` (3) NPCs are about: on the bar stools having a drink,
  in the Great Hall's chairs and armchairs, at the Arcade Room's cabinets and the Trophy Room's cups, at the Parlor's
  slot machines (only for players who can see the Parlor), by the Mob Races table cheering a finish, and at the
  Twenty-One table. They move every minute or two and wave when you come near. They can't be hit, pushed or moved.
- **The Twenty-One table.** An NPC sits down when you've sat alone for `join_after_seconds` (20), and now and then a
  couple play a round on their own when the table is empty. They play basic strategy (easy ones make more mistakes)
  with **pretend chips**: no stake, no round, no payout. They always give a seat to a real player, between rounds,
  and you can tap an NPC's seat to send it away.
- **Mob Races.** Once a real player has entered, up to two NPCs may enter too and cheer their pick. A race never
  runs with only NPCs, and they never change anyone's pay.
- **Connect Four, Tic-Tac-Toe:** "Play an NPC" picks an opponent (the stars show how good it is). Easy ones make
  silly moves; hard ones look ahead (Tic-Tac-Toe's hard is perfect). **Coin Flip:** a pretend flip with an NPC ("no
  tokens move"). NPC games pay no tokens and record no score.
- **Nothing real.** NPCs never earn or spend tokens or money, never appear on any board, best, trophy, the Weekly Cup
  or the secret room, and never count as players online.
- **Each player's own setting:** the NPC tile on the Games screen, or `/hcm play npc [on|off|easy|matched|any]`. Off:
  no NPCs in your games and none drawn for you. **Easy:** every NPC in a game you're in plays easy (whatever its own
  level). **Matched:** they play near your own record against NPCs. **Any:** each plays at its own level.
- **A parent's or admin's lock:** `/hcm admin` → **Player game settings** → a player → set and lock (Lilah: easy,
  locked), or `/hcm games npc player <player> show|set <on|off> <level>|lock <on|off> <level>|unlock`. A locked
  player sees "Set for you".
- **Names and skins:** `/hcm admin` → **NPC players**, or `/hcm games npc skin <npc> default:<name>[:slim]|player:<minecraft name>|texture:<value> [signature]|reset`
  and `/hcm games npc name <npc> <name>|reset`. A skin that can't be loaded falls back to the NPC's own built-in one.
- **Server-wide:** `games.cpu.enabled`, `regulars` (0-6), `join_after_seconds`.
- **Seen on the test server:** three regulars about the Clubhouse, and an NPC (Tansy ⚙ ★★★) sitting down at the
  Twenty-One table after the bot sat alone, playing pretend chips; no errors. Not yet seen: the NPCs' skins on a
  real client, sitting poses, Bedrock.
- **Coming next:** NPCs in the world games (racing parkour, rings, boat, Race Night, Falling Floors, golf, and The
  Floor Is Lava's Group and Challenge).

##### The Floor Is Lava (0.50.0)

Lilah's game (the owner: "is there any way we can add a game for Lilah 'The Floor Is Lava'"). Its own playroom
in the Games world, built of blocks that can't burn: a sofa with a footstool, a coffee table with book steps, toy
blocks, a toy chest and a tall bookcase, seven heights of ground, every step half a block, lit everywhere, with a
glass roof. Nothing she needs is words.

- **The loop.** The floor is safe and stars float about (walk into one: a chime and a sparkle). Then a rumble and
  a glow, and the floor fills with real lava, one layer at a time; anyone on the furniture is safe. Then it drains
  and the next stars come out (`safe_seconds` 25, `lava_seconds` 12; Challenge uses half of both).
- **Little.** Nobody can lose. Touch the lava: a sizzle, a puff of smoke, and you are on the nearest dry spot,
  facing into the room, no harm done. The round ends when every star (`stars`, 10) is collected: fireworks, a
  fanfare, the big green play-again picture and a door out. Its best is a trophy in the secret room.
- **Group.** Everyone together, one shared star count (a bar, no reading); `rounds` (5), the lava a block higher
  each round. Touching it costs the group a star (never below none). A best to beat.
- **Challenge.** The lava rises a block every round and never goes back down. Touch it and you are out, watching
  from the gallery up on the bookcase; the last one standing wins (alone: how many rounds you lasted).
- **Harmless.** No damage, no fire, no hunger, no drowning in the room; the lava is placed and taken away block by
  block by the game, never flows, burns nothing, and every stop (the round over, everyone gone, a restart, a
  crash) leaves the room as it was built, with no lava.
- **Getting in.** The Floor Is Lava's cabinet (`cabinet_lava`; without the pack a lava bucket over a plain cabinet)
  stands in the Clubhouse's Arcade Room, in the first cabinet place that only repeats a game. One tap starts Little
  for that player (a second child joins the same round) and brings them back to the cabinet when they leave, tap
  "All done", or 90 seconds after the end. From the Games screen or `/hcm play floor_is_lava` the three modes are
  offered (pictures first); Group and Challenge wait a moment for others and can be started alone.
- **Scores.** Boards `lava:little` (stars), `lava:group` (the shared total), `lava:challenge` (rounds lasted), each
  shown in the secret room as "your best". No tokens.
- **Admin.** `/hcm games lava status|rebuild|claim [confirm]|tp`; `/hcm games check` checks the room. Settings under
  `games.floor_is_lava`: `enabled`, `origin` (must stay 32 blocks from every other place HCM builds), `max_players`
  6, `stars` 10, `safe_seconds` 25, `lava_seconds` 12, `rounds` 5.
- **0.57.0: harder, and never the same** (the owner: "WAY too easy ... you just know how it works and there is no
  mystery in it anymore"). The cabinet opens a picker: a star (Little), a lava bucket (Group) and a golden helmet
  (Challenge), side by side, with one, two or three blocks of magma under each. The room is 48 x 48 and its 11 pieces
  (sofa, coffee table, toy chest, two toy staircases, two cushions, four stools) take a new seeded layout every game,
  and in Group and Challenge every round from round 2 (3 s / 2 s of sparkles and a hum while the floor is safe; whoever
  stands on a piece rides along, anyone a piece lands on is lifted onto it). Every layout is checked before it is used:
  each piece reachable by steps or a jump, dry places at every lava height. Timings are drawn per phase: Little safe
  19-25 s, lava 9-12 s; Group safe 11-17.5 s, warning 2.5-4 s, lava 12-17 s; Challenge safe 7-11 s (shorter each round),
  warning 1.5-2.5 s, lava 7-11 s. Stars come out on the furniture during the lava. Group: a star goal each round (4 +
  the round, more with more players) and `hearts` (3); a missed goal costs a heart. Challenge: out on a touch, or for a
  round without your star (two from round 4). Surprises from round 2: a piece that wobbles and sinks, lava on one
  glowing side first, a fast rise, a star shower, a bouncy slime cushion (Little: now and then a shower or the
  cushion). NPCs ride and hop too. Boards `lava:group2` and `lava:challenge2` (the old bests stay as trophies).
  Settings `moving_room`, `surprises`, `hearts`.
- **Not seen on a server yet:** the room's look, the climbs with a Bedrock controller, the sounds' loudness, and the
  orange tint of standing in lava (fire resistance doesn't take it away).

##### Texas Hold'em (0.57.0)

A card table in the Game Parlor where 2 to 6 players play no-limit Hold'em against each other; the Arcade only deals
and keeps nothing. Tap the table (or `/hcm play holdem`) for three tables:
- **Friendly:** free play chips (`friendly_chips` 200, again when you run out); NPC players sit in when it's quiet (up
  to `npc_seats` 4), each reading the cards as well as its level lets it (easy plays along, hard counts pot odds and
  bluffs now and then); the easy lock makes them gentle. No tokens, no money.
- **Tokens:** 1 chip = 1 token, buy in with `buy_ins` (20, 50, 100). **Money:** 1 chip = $1, for players who may play
  for money, built from the Parlor's chips. Real players only at these two.
- Chips are paid back when you get up between hands. Buy-ins go through the usual checks (the day's limits, Take a
  break, `daily_limit` 10 a day). If the server stops mid-hand that hand is called off and everyone gets the chips they
  had before it. Blinds move every hand; nobody is on a clock until someone taps Hurry Up; a player who closes the
  screen is checked or folded for after `away_seconds`, then stood up.
- Admin: `/hcm games holdem status|stop [friendly|tokens|money|all]`.

##### Bingo Night and Picture Bingo (0.57.0)

- **Bingo Night** (Parlor machine, or `/hcm play bingo`): buy 1 to 4 cards (`card_price` 10 tokens or `card_dollars`
  $10). The first cards start a `gather_seconds` (20) wait for everyone else, then a number is called every
  `call_seconds` (2) and your cards daub themselves. The first line wins part of the prize, the first four corners the
  bigger part (`corners_share` 60); cards that make it on the same call share it. The prize is sized by the cards in
  play so every card gives back `rtp` (90) of every 100 over time; a round always has at least `room_cards` (8): NPC
  players and the room's own cards fill it, and what they win is play chips. Everything is decided when the calling
  starts, so a crash never loses a card.
- **Picture Bingo** (`kid_bingo`, free, its own cabinet in the Arcade Room): a 3 x 3 card of animal pictures round a
  star; the caller shows each animal big and plays its sound, matching squares light up by themselves, and three in a
  row wins fireworks and `prize` (2) tokens (up to `daily_cap` 10 a day). The owner, Lilah and NPCs can share a round.

##### Video Poker and Creeper Fuse (0.57.0)

- **Video Poker** (Parlor machine, `/hcm play video_poker`): Jacks or Better for 1, 2 or 5 tokens (or chips' dollars).
  Tap cards to hold (they say HELD), Draw once; the pay table on screen pays the hand (Royal 100, Straight Flush 50,
  Four 25, Full House 6, Flush 5, Straight 4, Three 3, Two Pair 2, Jacks or Better your stake back). Counted exactly
  over every deal, hold and draw: the best play gives back 93.48 of every 100. A hand you walk away from is drawn for
  you with the best hold. Pay table under `games.video_poker.pays` (refused outside 85-95).
- **Creeper Fuse** (Parlor machine, `/hcm play creeper_fuse`): one fuse for everyone in the Parlor. Put in 10, 20 or 50
  tokens, then the multiple climbs from 1.00x (doubling every `double_seconds` 6, up to `top` 20x) while the creeper
  over the machine swells; Cash out any time, or set an auto cash-out. When it goes off (a bang and smoke, nothing
  broken) anyone still in gets nothing. Where it goes off is drawn before it is lit, so cashing out anywhere gives back
  `rtp` (94) of every 100 on average. A restart mid-fuse gives back the stake of everyone still in.

##### Real football on the big screen (owner only, Parlor only)

A real NFL game, acted out on the big wall over the sports bar by Minecraft players in football gear: **you say once which game,
and from then on it runs by itself**, from before the kickoff to the final whistle. With the remote there is nothing to type;
`/hcm games clubhouse football watch` does it as well.

- **The remote** (`games/clubhouse/ParlorRemote`, screens in `gui/games/football`). Whoever may use the football finds it in
  his hand on walking into the Parlor (the bar's first slot; while he leads a party race the sixth or fifth, which are free
  then), and it is gone as he walks out. It is a piece of the Clubhouse's kit, so it can't be dropped, put away, doubled or
  carried home, and nobody else gets one. A click anywhere opens it, and so does a click on the wall with the picture.
  Over the race table it does too, though the table's tap boxes reach up there; only a click on the table itself is the races'.
  - **Games**: what is on now, then the finished ones of the last days, the newest first, then those to come, twelve painted
    buttons to a page in the teams' colours. A yellow arrow with a line: half watched; a green tick: watched, and not
    only its end. Never a score, nor who won, nor that there was an overtime. A click on a finished game plays it from its
    kickoff; one that was begun asks first: go on, from the kickoff, or a quarter. A right click always asks.
  - **A game that is on** has a page of its own: watch live, from the kickoff, a quarter, go on where you stopped. And **big
    plays, SPOILERS**: nothing on the page tells how it stands until that is clicked. Then each big play has a button, the
    newest first, with what it was, quarter and clock, in the colours of the team that made it, and a click starts the
    television right there. A finished game has the same behind the same button.
  - **This TV**: 5 minutes back, the last big play, a play back, pause, next play, go live, what you missed; the sound, softer,
    louder; Hank as ever, seldom or not at all; on and off. On again means the game that was on last, from where he stopped if
    he was behind in it by choice, else the one that is on now. Before a game's first play only the sound and Hank are there.
  - **The score ticker and the small TVs of the Parlor** would tell what the remote doesn't: they leave out every NFL game that
    was not watched to its end on the big wall.
  - How far each game was watched is kept for the whole house (`gen.clubhouse.football_seen` in `hcm_meta`, the last 60).
    Last week's games are one more read of the feed's list, by the number of the week. The buttons are painted in code
    (`pack/RemoteArt`): a game's button is put together by the item itself out of two names, two colours and a day. Without
    the pack the same slots hold helmets in the teams' colours and plain things with their names.
  - `games.clubhouse.parlor.remote: false` takes it away, `remote_days` (8) is how long a finished game keeps its button.

- **Going to the game** (`games/clubhouse/Stadium`). On the Parlor's bar, between two stools, stands a football on a tee, seen only by
  whoever has the remote. A click on it, and he sits in the stands of a full-size stadium, where the game that is on the big
  screen is played by men as large as life: the same plays at the same moment, with the lines, the flag, both benches, a crowd
  that jumps up when the hosts score, the wave in a break, the score on a board 44 blocks wide, the light and the weather of the
  show, and the same sound. A blue cushion in the bar takes him to another seat at every click: low at midfield, high up over it (from
  there one sees how they line up), behind the left goal, behind the right goal, and round again. With nothing on, the click opens the games first, and the trip begins as soon as one is picked. Back
  to the bar, onto the same stool: the little stool in the bar, the lit door behind the seats, or the button on the remote. He
  stays a visitor of the Clubhouse all the while, so his things, a lost connection and a restart are what they always were.
  - The seat he chose last is his the next time too, also after a restart. Two who come or click together always find two seats
    beside each other; where every seat is taken the cushion goes on to the next place. The sound goes along from seat to seat, and Hank
    is not cut off. On arriving it stays dark until his computer was sent the whole building, two or three seconds.
  - It is as secret as the Parlor: who may not be there can't get in by any way, sees no name tag, no dot and no player on a map. And
    it has nothing of a game of chance: none can be played in there.
  - The stadium is a box of its own (176 x 48 x 112 blocks) far from everything in the Games world, built once after the house, when
    its place is empty and clear of every other area. Only what is the same every week is of blocks, all in greys; grass, lines,
    people and flags are displays in the colours of the two who play, there only while somebody is. With nobody in it, it costs nothing.
  - `games.clubhouse.parlor.stadium: false` takes the football off the bar; `stadium_origin` is the box's corner. `/hcm games clubhouse
    football stadium status` says whether it stands or why not, `rebuild` puts it there whatever is in the box.

- **Following a game** (`football/tv/LiveShow`, after the live page of the owner's own GridSim). Opened early it shows the
  empty field, both teams and when it starts, and the first play begins by itself. Opened in the middle it begins two plays
  back. Every play is shown whole, one after the other, with what belongs between two: the ball is brought, they come together,
  break the huddle and walk to the line. Is there no newer play yet, they wait in the huddle where it will go on (or lined up
  for the kickoff), stroll about, and the next play begins out of it. Only a really big play (a touchdown, a
  ball lost, a blocked kick, a safety, a run or pass of 40 yards and more, a kick brought back as far, a stop on fourth down late
  in a close game) is shown once more in slow motion, once, and only when nothing newer is waiting, with INSTANT REPLAY in the corner. A football pulls a banner over the picture before
  it (INSTANT REPLAY; FIRST HALF for the best of it at halftime) and a shorter one after it (LIVE), each with a soft whoosh: the
  scene changes behind it, so nobody sees a jump (`football/tv/Wipe`), and nothing comes later for it.
- **Rewind**, in a game that is on and in a finished one (`football/tv/Deck` are the buttons, for the commands and a remote
  control; `Marks` the rules). `back` goes back 5 minutes of the game's clock, `back 10` or `back 15` more, `back play`,
  `quarter`, `score`, `big` or `start` to the play, quarter, score or big play before, and the same again to the one before
  that; `forward` the other way, as far as they have played. `big` lists the big plays so far in chat (points, the ball lost,
  blocked kicks, stops on fourth down, 20 yards and more), a click goes there. From there on everything comes by itself and in
  full, and catches up in the breaks; `live` is the short way. Until then the corner says "5 MIN BEHIND" (or REWOUND), score,
  clock and timeouts are those of the play shown, and nothing tells of what comes, not even that the game is over. Whoever goes
  out finds it where he left it, after a restart too. `pause` and `resume` work in a game that is on as well.
- **What you missed.** Whoever comes in later, or back after a while, when points were scored meanwhile, reads once "You missed 2
  scores. [watch them] [go on live]", and not who scored. Watching them: those plays, one after the other, then live.
- **It may fall behind, and nothing is hurried or left out then**: the breaks of the real game catch up. The feed itself is
  about a minute behind the stadium. Halftime is a big card with the score and about how long it still lasts, and in between
  the best plays of the first half, one after the other. In any longer break there is something to read: the
  drive so far, and who has thrown, run and caught the most (`football/tv/SoFar`, counted from the plays that were shown; now
  and then a yard beside the official book).
- **The officials.** A play reworded, taken back or put in, a flag that turns out to be a play, an extra point that comes
  later: the place is found by the play's id, the score is put right and "Changed by the officials" is said, also when only
  the play turned out otherwise, as after a review. At halftime just the numbers are put right. Is there one more play after the
  final whistle, or was the whistle a slip of the feed, the "Final" card goes again until that play was seen.
- **When the internet is away** they wait, it says so, and all plays of that time are shown after it. `watch` typed meanwhile
  goes on looking by itself until the game is there. After the final whistle
  the score stays, and what is on next.
- **Nobody in the room:** after half a minute it is not read any more; whoever comes back joins the game as it is then, two
  plays back (unless he has rewound it: then it waits). After a restart of the server the game goes on by itself
  (`gen.clubhouse.football_live` in `hcm_meta`).
- **A finished game** plays from its kickoff the same way, waits while nobody is there, and knows `faster`,
  `slower` and `next` as well.
- **To try it out** without a game: a finished game as `football/live/<id>.json.gz` (or a folder `football/live/<id>` of
  answers recorded that evening) comes in as if it were on now, from `football/live/begin.txt` seconds after its kickoff.
- **It does not stop by accident.** A `show` that finds nothing (a slip of the pen, a game without plays yet) leaves the game
  that is on alone. Should the football itself ever fail, the log says why and only the screen goes off; the Clubhouse stays
  open, and the game is taken up again, unless that was tried in the ten minutes before.

- **The little field** (`games/clubhouse/MiniField`). Behind the lounge stands a low table, nine blocks by four, with a whole football field on
  it: the game of the big screen, at the same moment, played by men a hand high. One walks all round it and leans over it (sneaking brings the eye
  down to the grass). Everybody of the big picture is there in the round, in the same poses, with the same numbers: the twenty-two, the seven in
  stripes, the ball with its tail, the ring and the name of whoever has it, both lines and the orange stakes, goals, benches that jump, the hosts'
  flag after a touchdown, and three rows of little people who do the wave. The end zones are in the hosts' colour with their name, grass and lines
  take the light and the weather of the screen, and over it hangs a small scoreboard. A click on it opens the remote, where a button with a
  little field turns it off and on (`gen.clubhouse.football_field`). With nothing on an empty field lies there, and the click on it opens the games.
  As with the screen nobody outside the Parlor is told of any of it, and with nobody within sixteen blocks nothing of it is there. Whoever has not got the pack sees the bare table and the scoreboard: the men are pictures of ours.
  - In HCM's own Parlor the table is part of the room. In one the owner saved or changed before, the field brings its own wood when the floor
    there is bare; `football table here` puts it on the floor before you, `table clear` back, `table` says how it is, `table on|off` as the button.

`show` is for a single play, again and again until you ask for another.

- **Who sees it.** Only players who are in the Parlor and allowed there: nobody outside is ever sent any of it, and with
  nobody in there it is taken down. The command needs `hcm.football` (ops) as well as `hcm.games.admin` and
  `hcm.clubhouse.parlor`; anybody else gets the answer any unknown word gets, and no help or tab key tells of it.
- **Commands**, all after `/hcm games clubhouse football`: `watch [team|number]` (no word: the game that is on now, or the
  next one), `list [yyyymmdd]` (this week's games or a day's, without the scores of finished ones; click one to watch it), `show <game> q3 7:51` (the play at that quarter and clock; when a second one has the same clock, as a kickoff after a touchdown, he says so), `show <game> [play number or a word
  like touchdown, punt or timeout]`, `plays [from]`, `next`, `previous`, `back` and
  `forward [minutes|play|quarter|score|big|start]`, `big`, `live`, `missed`, `pause`, `resume`, `sky <auto|day|sunset|night|rain|snow>`,
  `sound <on|off|0-100|test>`, `hank <on|off|more|less|normal>`, `table [on|off|here|clear]`, `stop`.
  `<game>` is its number in the list, a team that plays this week (`bengals` or `cin`) or ESPN's id. A game saved as
  `<id>.json.gz` in the plugin's `football` folder needs no internet, nor does a roster saved as `roster_<team id>.json`.
- **What one sees.** The ball lies there, the huddle breaks, they walk to the line, a quiet moment, then the play (with
  `next` in a game that is on now, first the officials bringing the ball).
  They face where they run; the ball is a small block in the arm of whoever has it, a yellow ring under him and his name over
  him, its point on his helmet, and nobody ever hides him. Whoever could reach him goes for him: he brings him down, dives past
  him or is blocked. The pocket gets narrow and now and then somebody nearly has the passer. After a touchdown the beaten team
  walks off and the scorer has room to dance. The sentence comes when the end of the play has been seen.
  It is written like closed captions, white on dark glass over the foot of the picture, at most two rows, and everything else
  that is to be read comes the same way: the picture never moves or changes its size for words. Would it lie over the one with the ball, it
  stands up at the far side line. A very long one is told in fewer words rather than in small letters (a declined penalty goes first). (Without the server's resource pack the words have only their shadow, no glass.)
  Real numbers on the shirts and names from the teams' rosters (read once per team in the background; without them the
  men have no numbers at first), linemen broad, receivers lean, runners short and stocky by their real height and weight.
  Seven officials (arms up: touchdown or good kick; arms crossed: out of bounds; arms out: incomplete or missed), benches
  with men as big as those on the field and a crowd that jump when their side scores, orange stakes at the first down, a spike and a dance, the home team's flag
  after its touchdown, the wave in timeouts. The light is that of the hour the game was played at, unless you choose.
- **Sound: the stadium.** A murmur under everything, restless before the snap, a roar for the home team's touchdown and a
  groan for the guests', a few fans who came with them, boots, pads and the officials' whistles, all when one sees it and never
  before. On the downs that matter the house holds its breath while its own team has the ball, and is as loud as it can be
  against the guests. When a play is shown again the crowd gets smaller each time.
- **Sound in a game that runs by itself.** The murmur goes on through waiting, timeouts and halftime, and nothing else comes then:
  half as loud from an hour before the kickoff on, a little softer in the long break, and two and a half minutes after the final
  whistle everybody has gone home. Nothing is heard before the picture has shown it, and no play twice: not when the officials
  change it, and an instant replay has only the murmur and its banner's whoosh. Only after going back the stadium is there as the first time, and Hank
  for what he has not told yet (he remembers the last 200 plays, over a restart too). `pause` is silent, and at `faster` there is only
  the crowd. Whoever comes in during a play hears the stadium, and Hank from the next one on.
- **Sound: Hank "Whistle" Dugan**, the announcer, on an old microphone. He says good evening once, and from then on speaks only
  - on **big plays**: runs, passes and returned punts of 15 yards and more, any play of 40 and more, and every touchdown;
  - when a drive comes **inside the twenty** for the first time;
  - on **turnovers**: interceptions, lost fumbles, fourth downs that fail, blocked kicks, and a safety;
  - now and then a **thought of his own** after a long quiet stretch, three to five a game;
  - and goodbye when a game is over.

  While a game that is on makes one wait he now and then has such a thought too, but seldom. Is there a new play while he still
  talks, it waits for him two seconds at the most. A line that was never recorded is left out.

  That is about one play in six. At least two quiet plays lie between, except for touchdowns and turnovers. Only the short
  touchdown calls come twice in an evening: rather than repeat himself he keeps quiet, so in a third game running he speaks less.
  Cut off in the middle he has not said it. There is no word and no clapping for yards with a flag on those who won them. He is
  never heard over the snap, never tells what one has not seen yet, says nothing when a play is shown again, and no jokes when
  somebody was hurt. A low whistle comes before his word only when it was 40 yards or more. What he says
  stands next to the sentence while he says it, or at the other end of the picture if the one with the ball is there. The word about a long touchdown comes while they walk up for the extra point.
- **Louder, softer, off.** `sound 40` for everybody (it starts at 70), `sound off` for silence, `hank less` or `hank off` for him
  alone. Everybody can also turn it down for himself in the game's own sound options: the stadium is on the *Jukebox/Note
  Blocks* slider, Hank on *Voice/Speech*. It comes from the screen, so it is louder on the bar stools than by the door.
  `sound test` lets whoever is in the Parlor hear the crowd and a touchdown, with or without a play on. It needs the server's
  resource pack; without it (and on Bedrock) one only reads him. How it is set, and what he has said, outlives a restart; an evening
  ends when nobody has watched for three hours.
- **Who hears it.** The same as see it: it is sent to each player in the Parlor by himself and stops at once when he leaves, with
  `stop`, and when the room closes.
- **Where the sounds come from.** Hank is an artificial voice: nobody real speaks or was copied, and his lines are our own.
  See [the credits](#credits). An `.ogg` of your own at `assets/hcm/sounds/football/<name>.ogg` in a drop-in of CraftBridge's
  pack replaces ours.
- **What is real.** Where the ball was snapped, caught and stopped, who had it, the score, clock and down. How the
  twenty-two men move is acted out, and for the men the scorers don't name, so is who they are: men of that team who play
  such a place.
- **No spoilers.** The score changes only when the play is over, and while a game is on the big screen the ticker and the
  score TVs leave it out.
- **The wall** is not changed: no blocks, nothing saved. The picture stands just in front of it (made to cover a
  Collins screen that hangs there; not tried with one yet) and is gone after `stop`. Team names and colours, never a logo.
- **Where it comes from.** ESPN's public address, read in the background, once every 8 seconds at most while a game is on.
  It is unofficial and may stop one day.

##### The Sports Board (0.55.0)

Picks on tonight's real games, in dollars, in the Game Parlor. Behind the same doors as all money play: the Parlor,
`hcm.games.money`, money play on, the day's money limit (picks count toward it), the most a play may put in and the
most it may pay. No child ever sees it.

- **The wall board (0.56.0).** On the Parlor's east wall, 7 blocks wide: the games to start and what $10 on
  each side gives back, five at a time (0.57.1: every game on the board, the page turning every 8 seconds), kept up
  to date ("Lines are updating" while they are; "No games in the next 24 hours" when
  there are none). Tap it (either click) to open the board. A counter and three stools stand in front of it.

- **The lines.** Every `refresh_minutes` (5) HCM reads Kalshi's public market data (no account, nothing about any
  player is sent) for the games starting in the next `hours_ahead` (24) in `leagues` (shipped: nfl, nba, nhl, mlb,
  ncaaf, ncaamb; ncaawb, wnba or any Kalshi `KX...GAME` series can be added). Each game's "who wins" market gives each
  side's chance (the midpoint of its bid and ask, or the last trade). Sides under 5 or over 95 in 100, or that would
  pay back less than 1% over the stake, aren't offered.
- **What a pick pays:** `stake x rtp / chance`, so every pick gives back about `rtp` (90) of every 100 over time: a
  longshot at 15 in 100 pays about $60 for $10, a favourite at 79 in 100 about $11.40. Never over the Parlor's biggest
  payout (a side that would is offered only up to the amount that fits).
- **Making one:** pick a league, a side, chips, then a confirm screen that says exactly what is locked in. **The price
  is locked when you confirm**, whatever the market does after. Picks close when the game starts.
- **Results:** when Kalshi settles the market the winners are paid (online or not; if the bank refuses, it is kept
  and paid within a minute of working again), each pick once. A game called off gives the money back; a market still
  unsettled `settle_days` (7) after the game gives it back too. You're told in chat, or at your next join. **My
  picks** shows your open picks and how the last ones went.
- **If Kalshi can't be reached** the board says "Lines are updating" and takes no picks (one console WARN per
  outage); open picks wait. After a restart the last board shows at once but takes picks only after a fresh read.
- **Admin:** `/hcm games sportsbook status|refresh|settle <ticker> yes|no|void|off|on` (`settle` for a stuck market,
  logged; `off` stops new picks, settling goes on). `/hcm games parlor` counts picks in the day's money.
- **Settings** (`games.sportsbook`): `enabled`, `leagues`, `refresh_minutes` (2-60), `hours_ahead` (1-72), `rtp`
  (85-95), `settle_days` (1-30), `api_base` (https only).
- **Seen on the test server:** 86 games read live from Kalshi; the board's NBA/NHL/college tabs; a $10 pick on
  Detroit locked at $16.51 and shown in the status. Not yet seen: a real game settling (that takes a real game).

##### Lilah's Mob Races (0.54.0)

A free copy of Mob Races for the children, on its own track in the Clubhouse's **Arcade Room** (plan 11: the
Parlor's 8 x 3 table turned to run north-south at x 6-8, z 35-42, with a yellow and light-blue rug round it). It is a
skill/fun game (`kid_races`, "Mob Races" to players), never a game of chance: no stake, no Parlor rules, nothing on
the Luck tab.

- **Playing.** Tap the table: a chime, then six big pictures, one per racer (its colour, its egg, its number as the
  stack size, its stars). One tap on a racer enters. The race starts 15 seconds after the first pick, or at once when
  everyone in it taps the big green Go. The same race card as the Parlor's decides the winner, and the same tiny mobs
  run the race.
- **If your racer wins:** fireworks, a fanfare and **2 tokens** ("Hooray!"), paid like the other kid games' rewards,
  **10 a day at most**. Every racer pays the same. **If not:** a friendly sound and "X won the race! Hooray for X!";
  nothing is taken. Then the kid end screen: a big green play-again, All done.
- **NPCs** may join a race a real player is in (up to two, picking at random, never paid). A race with only NPCs
  never runs.
- **The Arcade Room** now has a cabinet place for every kid game, with no repeats: the five before, The Floor Is
  Lava's, and new cabinets for **Snake, Connect Four, Creeper Sweeper and Ore Merge** (models `cabinet_sweeper`,
  `cabinet_merge`, `cabinet_connect`; without the pack a creeper head, a diamond and red concrete). It is dressed with
  coloured lamps on chains, a glass case of mob plushies and wool bean bags (0.54.0's ball pit went in 0.54.1).
- **Settings** (`games.kid_races`): `enabled`, `prize` (2), `daily_cap` (10), `gather_seconds` (15), `race_seconds`
  (20). In an owner-built or edited room, build a table and use `/hcm games clubhouse arcade mob_races [clear]`.
- **Seen on the test server:** the Clubhouse rebuilt to plan 11; every kid game's cabinet once; the table's screen;
  a race picked, run and won, "+2 tokens ... Hooray!", the end screen.

##### Mob Races (0.50.0)

A model racetrack on a table in the middle of the Game Parlor: an oval of red-brown track round a mossy infield,
white rails, a checkered finish line, a little grandstand, flags and flowers. Six racers come out onto the track as
soon as someone enters a race (the track is empty between races): **1 Chicken** (red flag), **2 Pig** (pink), **3 Rabbit** (light blue), **4 Cow** (lime), **5 Fox** (orange)
and **6 Sheep** (yellow). They are real mobs made small, and they can't be hurt or pushed.

- **Playing.** Tap the table (any side of it) and a screen opens: the six racers as pictures, and what to put in
  (shipped 5, 10 or 20 tokens; dollars with money play, like the other Parlor games). One tap on a racer enters
  the race. The first entry starts a wait (`gather_seconds`, shipped 20) for anyone else in the room to join; the
  race starts sooner if everyone in it taps **Start now**. One entry per player per race.
- **The card (0.53.0): real odds, real stats.** Each race has a card, made when the race is first shown and fixed
  until it runs. Every racer has fixed ratings that suit it (Speed / Stamina / Start, 1-5: Chicken 3/2/5, Pig 2/4/3,
  Rabbit 5/1/4, Cow 1/5/2, Fox 4/3/3, Sheep 2/3/3) and today's **form** (-2 to +2). Their strength (the three
  ratings plus twice the form) sets each racer's exact chance of winning (held between 4% and 45%), and the winner is
  drawn by exactly those chances. Each racer's tile shows its chance ("wins about 1 race in 4"), what it pays at your
  stake, its stars, its form (▲/▼), its last 5 finishes on this server, and ✦ on the favourite, ➹ on the longest
  shot. **Pays follow the chance**: a favourite at 25% pays about 3.6x, a longshot at 5% about 18x, each set so it
  gives back about 90 of every 100 (85-95, never over the cap; a racer whose pay can't fit at a stake isn't offered
  there). No pick is a better deal than another; "How the odds work" on the screen says so. The board over the track
  lists each racer's chance and pay while entries are open, and the full finishing order after. NPCs pick by
  personality: the bold ones like longshots, the careful ones the favourite.
- **One race for everyone.** When entries close, one draw decides the whole race and every entry is settled at
  once, before a mob moves; the race on the table (`race_seconds`, shipped 25, for the winner) is the show of that
  result, with the racers passing each other on the way. A racer that wins pays the same whole amount on every
  stake (before 0.53.0: 27 back for 5 in, 54 for 10, 108 for 20; now it follows the racer's chance, see the card).
  Any other racer pays nothing. (Before 0.53.0 each racer won one race in six and all paid the same.)
- **Leaving.** Walk out of the Parlor before the race starts and your stake comes back ("Your 5 back"). Quit the
  server and it's finished for you by the same rule. Once the race has started your entry is already decided, so
  leaving changes nothing: you're told how it came out (or at your next join).
- **Limits.** `daily_limit` (shipped 30 races a day) and the day's token and money limits, Take a break and the
  play gate apply as on every game of chance. Ledger source `Mob Races`.
- **Where the table goes.** HCM's Parlor has it (plan 10; the first 0.50.0 start rebuilds the Clubhouse once). A
  saved, edited or owner-built room keeps its blocks, so there is no table until you build one, 8 long, 3 wide
  and one block high, stand on a corner of it facing along it, and type `/hcm games clubhouse parlor mob_races`
  (`... mob_races clear` takes the track off). `/hcm games clubhouse status` says where the track is, or why
  there is none.
- **Bedrock players** see the wooden table, the racers and the text, but may not see the dressed track (Bedrock
  doesn't draw block displays). The race and its result are the same.
- If the server doesn't let animals be (a plugin or world setting that removes them), the racers vanish; the
  races still run and pay, the console says so once.

##### The Twenty-One table (0.47.0)

Tap the Twenty-One card table in the Parlor and you sit down at it. **Up to four** can sit; a fifth is told the
table is full. Everyone at the table has the same screen open and sees the same cards: the Arcade's hand along the
top, a row for each seat (the player, their cards and total, and what they put in or how it came out), and your own
buttons along the bottom.

- **One shoe, one Arcade hand.** The cards come off the table's own 4-deck shoe in a real table's order: a card to
  each seat, the Arcade's up card, a second card to each seat, the Arcade's hole card. The seats then play in the
  order they sat down, and the Arcade draws to 17 once, for everyone. The shoe carries on from round to round and is
  shuffled fresh at the cut card (three quarters in) and whenever the table has emptied.
- **Each seat its own stake.** Pick what you put in (tokens, or dollars with money play: the same switch and chips
  as before), then click **Ready**. One seat can play for 5 tokens beside another playing for $25. Each hand pays by
  its own stake exactly as a hand alone does.
- **The cards come when every seat is ready.** A table of one never waits for anybody.
- **The pace is yours.** Nobody is ever on a clock by themselves. If the table is waiting on someone, any other seat
  can click **Hurry Up**: whoever it is waiting on then has **30 seconds**, shown to everyone. When it runs out, a
  seat that wasn't ready sits that round out (nothing of theirs goes in) and a seat that hadn't played stands. The
  clock is cleared the moment the table moves, and the next player is not on one until someone asks again.
- **Getting up.** Closing the screen frees your seat. With a hand out, the hand waits for you: tap the table again
  and it is still yours to play (or the others can Hurry Up, and it stands). A player who leaves the server
  mid-hand is finished by the same exit rule as a hand alone (they stand), and the table goes on.
- **The same gate.** Every seat's stake goes in through the same checks as a hand alone, at the moment the cards are
  dealt: the permission, Take a break, the day's limits, the hands a day, the balance. A seat whose stake is refused
  is told why and sits out; the others play. A Double is checked again when it goes in.
- **Safe across a crash.** Each seat's hand is its own saved round carrying its cards, the Arcade's two cards and the
  shoe's place, so any hand can be finished from its own record. The table itself is only memory.

Higher or Lower, Ore Slots and the Wheel are still played one at a time.

##### Money in the Game Parlor (0.46.0)

A player with **`hcm.games.money`** who is standing in the Parlor sees one more tile on Ore Slots, the Wheel,
Twenty-One and Higher or Lower: **Playing for tokens** (click: **Playing for money**). Nobody has the permission
until you give it (ops have it through `hcm.admin`):

```
/lp user <player> permission set hcm.games.money true
```

- **Chips.** Playing for money, the stake buttons become chips: **+$5, +$10, +$25**. Each click adds to the stake;
  the stake's own tile takes the chips back. The stake stays on the table for the next hand.
- **The same game.** Each game works out what it pays for the dollars put in exactly as it does for tokens: the same
  rules, the same target, the same band (it gives back 85 to 95 of every 100, and the screen says which). A stake
  that can't land in the band isn't offered ("not at this stake").
- **The limits.** No more than **$250 a day** a player, a stake no bigger than **$50**, and no play gives back more
  than **$500**. The game's own plays a day, Take a break's pause and the click cooldown all still apply. Money put
  in never counts against the day's token limit, and tokens never against the money limit.
- **Only in the Parlor.** Anywhere else there is no switch, and a hand can't be dealt for money. Coin Flip stays
  tokens only (it is between two players).
- **Safe across a crash.** The stake is taken from the player's balance (Vault) as the round is written, and put
  straight back if the round can't be written. A finished round records what it owes before it pays, and pays
  once; if the economy refuses or isn't there, the round keeps what it owes and it is tried again every minute and
  at start-up. A hand left open is finished by the game's exit rule (as a token hand is) and paid in dollars.
- **It is whole dollars**, in and out. The console logs every payment (`[Parlor] ...`).

**Everything is set by command** (admins, `hcm.games.admin`), and kept in the database:

| Command | What it does | Shipped |
|---|---|---|
| `/hcm games parlor` | What is set, and today's money in and given back | |
| `/hcm games parlor only on\|off` | Games of chance are played only in the Parlor (while the Clubhouse has one) | on |
| `/hcm games parlor money on\|off` | Playing for money | on |
| `/hcm games parlor limit <dollars\|off>` | The most a player may put in a day; `off` is no limit | 250 |
| `/hcm games parlor limit <player> <dollars\|off\|default>` | One player's own day limit; `default` follows everyone's again | |
| `/hcm games parlor stake <dollars>` | The biggest stake | 50 |
| `/hcm games parlor payout <dollars>` | The most one play gives back | 500 |
| `/hcm games parlor chips <a> [b] [c]` | The chips (one to three) | 5 10 25 |
| `/hcm games parlor ticket <dollars\|tokens>` | What a Scratch Ticket costs at the Parlor's booth (0.46.1) | 5 |
| `/hcm games parlor pot cap <dollars\|off>` | The most a slot machine's pot may hold (0.48.0) | 1000 |

**Only in the Parlor.** With `only on` (shipped) and a Parlor in the Clubhouse, a game of chance opened anywhere
else answers "That game is played in the Clubhouse's Game Parlor."; the Games screen, the Arcade's "Games of
luck" button (then: the crates) and `/hcm play`'s Tab don't offer them. Since 0.46.1 the Scratch Ticket goes
with them: off the Arcade, and bought at the Parlor's ticket booth. With no Parlor
(the Clubhouse off, `parlor.enabled: false`, or the room not built yet) they are where they always were, so
nobody loses the games by switching the Clubhouse off. A hand already open can still be finished from anywhere.

**Owner-built spots** (stand there first):

- `/hcm games clubhouse secret`: the secret room's door (it faces the way you face).
- `secret room`: where visitors arrive (the door out goes behind you, the trophies along a row three ahead).
- `parlor lever` (or `parlor star` / `parlor door`, as before): the Parlor's secret way in (0.52.1: a crouched tap; nothing
  is drawn): stand right against
  the wall you want it on, facing it; a crouched tap in the block you stand in opens it.
- `parlor room`: where its visitors arrive.
- `parlor <game>`: a machine (one of the games of chance).
- `parlor ticket`: the Scratch Ticket's booth (0.46.1).

Add `clear` to any of them to give it back. These work in the generated room, an owner-built room, and an
edited or saved room alike.

**Your saved room.** If you saved a room with 0.42.0, the two new rooms are **added to it automatically**.
Your save names the parts it covers (main room, Arcade Room, Trophy Room), and anything it doesn't cover
comes from HCM's plan. Nothing you built changes. You'll also read the "The Clubhouse plan changed in this
update" notice once, because the generated room's plan changed.

**Models.** The Parlor's machines are on `/hcm games clubhouse models`: `machine_slots`, `machine_wheel`,
`machine_coin`, `machine_cards` (Twenty-One and Higher or Lower share it) and, since 0.46.1, `machine_ticket`
(the Scratch Ticket's booth, a cabinet's size). Until you drop your own in,
each one is a block-textured stand-in.

#### Edit the Clubhouse yourself (0.42.0)

The owner: "being able to edit the clubhouse will be really nice ... then when I am done, Save the Clubhouse
and it simply saves the blocks as is." HCM's room stays protected and self-repairing, just with your blocks.

1. `/hcm games clubhouse edit` turns **edit mode** on. Admins (`hcm.games.admin`) can place and break blocks
   anywhere in the Clubhouse, side rooms included; nothing is built, checked or put back while you work;
   everyone else is still refused; visitors still come in. It stays on across a restart.
2. Decorate.
3. `/hcm games clubhouse save` reads every block and tells you what it found: the block count, **any spot
   the room uses that your blocks covered or took away** (an arrival spot, a podium place, the jukebox, a
   trophy frame, a feast plate, a cabinet, a pedestal, a cushion's chair), each with its coordinates, and
   **any place a mob could stand in the dark** (the same light check the generated room is tested with).
   Nothing is kept yet.
4. `/hcm games clubhouse save confirm` keeps it: your blocks become the room (a save in
   `plugins/HomeCraftManagement/clubhouse-saves/`), edit mode goes off and the guard comes back. From then on
   the room is built, checked and put back after a crash **from your save**. The warnings don't stop a save:
   it's your call.

- **Move a spot** in an edited or saved room by standing where it goes: `/hcm games clubhouse spot
  arrival`, `spot podium <1|2|3>`, `spot board [fame|playing|stats]`, `spot trophies`, `spot jukebox`, `spot
  feast`, `spot cabinet <game>`, `spot trophyroom`, `spot door <arcade|trophy>`; add `clear` to put one back
  where HCM's room has it.
- `/hcm games clubhouse discard`: edit mode off, and every block you changed goes back to your last save (or
  HCM's room).
- `/hcm games clubhouse saves`: the last five saves, newest first, the one in use marked. `restore <n>`
  makes one the room again (a bad save can be undone).
- `/hcm games clubhouse generated` asks first when a save is in use (`generated confirm` puts HCM's room
  back; your saves are kept for `restore`).
- **Updates.** Once you've saved, a release that changes HCM's room doesn't change yours: the console and
  every admin who joins read "The Clubhouse plan changed in this update - your saved room is kept.
  /hcm games clubhouse generated to see the new one." A **new room** HCM adds later (a region your save
  doesn't know) is built into your saved room automatically; everything you made stays.
- Blocks only: the cabinets, cups, heads, signs and decoration (the Feast Pot, bottles, records, the flag)
  are drawn by HCM as before, where HCM's room has them.

#### The Club, polished (0.42.0)

- **The podium moved to the Trophy Room** (the owner: it "feels very out of place" in the Great Hall). A
  hedge of flowering azalea stands under the results board instead. Every "Photo time!" is on the Trophy
  Room's podium: Race Night, the family week's ceremony, and now **every party race and every Golf
  together round of two or more** (the top three who finished). The podium's cups and heads step down for
  the photo and come back after it. With no Trophy Room, the photo is on the hall's green.
- **The jukebox** sits in a lit alcove with a record shelf either side and a big record over it, and
  music notes rise in front of it while a song plays.
- **The Feast Pot** is a small pot on the west table's cloth with bread and a pie beside it, steaming while
  anyone is in. While the Feast is open, a tap on it takes you to the real Feast Pot at home (0.44.0; see
  [The Family Feast](#the-family-feast)).
- **The bar** has bottles on its back shelves, glasses on the counter and a brewing stand at its end.
- **The putting green**: a thin lit pole standing in the open cup with a small red flag, a golf ball by the
  hole and a putter at the edge.
- **The Trophy Room**: dark-oak beams across its ceiling, the club's green banners, and a little glass
  case on every empty record pedestal ("the next trophy goes here").
- **The Arcade Room** (the owner: "this thing needs to look much more like an arcade"): dim under a tinted
  roof, a neon strip of coloured froglights round its walls, a confetti arcade carpet, six cabinets in two
  facing rows (the kid set taken round again to fill them), a prize counter of glass cases with prizes on
  show and a claw machine in each back corner (decoration only), and a soft arcade chime now and then.
- `/hcm games clubhouse models` lists every model id, its size, and whether it's yours or the placeholder.

#### The Arcade Room and the Trophy Room (0.41.0)

Two rooms off the Foyer for someone who can't read yet (the owner: Lilah is four, plays with a
controller, and should be able to use them on her own). **Everything she needs is a picture, a sound or
sparkles; text is only ever an extra for the grown-ups.** The golf-club room is unchanged but for the two
archways.

- **Getting there.** Two open archways in the Foyer's south wall (3 wide, 3 high, no door), a big picture
  over each, and a carpet runner three wide (like the hall's red one) from the Foyer's first row to each
  archway, ending there: **navy** to the Arcade Room (a joystick over its door, south-west), **gold** to the
  Trophy Room (a trophy over its door, south-east). The two sconces that hung over the archways moved to
  either side of them.
- **The Arcade Room.** A row of cabinets, one per game of `arcade_room.games` (shipped: Whack-a-Zombie,
  Simon Says, Mini Match, Tic-Tac-Toe), each on a magenta mat, facing the door. **Tap a cabinet, either
  click** (left or right, a controller's too: each cabinet is an Interaction entity, so both register):
  a chime and sparkles, then the game opens straight away in **Classic** - no first screen, no mode to
  pick, never today's scored try, so it can't be used up by accident. It goes through `/hcm play`'s own
  entry point and gate (the same refusals: a game switched off, Take a break, a world without games, a
  missing permission). Rewards and caps are exactly Classic's: this room adds no way to earn. Adults keep
  the daily board through the Games screen. A **game of chance never opens here**, even if someone lists
  one (the room leaves it out with one WARN, and `/hcm games check` says so); any arcade cabinet game may
  be listed (Snake, Connect Four, Creeper Sweeper and Ore Merge are left out by default: quick turns, a
  second player, reading and strategy).
  - **When the round ends** the screen's whole play area (Whack-a-Zombie, Simon Says) or its whole bottom
    row (Mini Match, Tic-Tac-Toe, so the finished board stays in sight) is **one big green Play again
    picture**. Closing the screen (the controller's B, or Esc) leaves; Back on the kid screen just closes
    it. Tic-Tac-Toe from a cabinet is always against the easy Arcade.
  - **A win or a new best** (a board cleared, three in a row, a new personal best) plays a fanfare and a
    burst of fireworks and totem sparkles at that cabinet, as well as the chat line the game already
    sends.
- **The Trophy Room.** The all-time records (the same list as the trophy case and the All-time records
  board, from the same read) stand as **gold cups** on quartz pedestals along the side walls, and last
  week's family top three on a podium at the back as **gold, silver and bronze**. **Beside each cup
  stands its holder's head** - the way a four-year-old knows whose it is - and over it a small label for
  the grown-ups (what, the score, who). **When you walk in, your own cups shimmer** for a few seconds
  (for your eyes only, with a soft chime), so Lilah can find hers. A cup that changes hands (a new record,
  a new week) bursts with a fanfare. No new scoring: every cup is a row the boards already show. (The
  Trophy Room reads with the boards, so it needs `boards: true`, as shipped.) The east wing's trophy case
  stays as it was.
- **Models.** Every cabinet, cup and door picture is a model (`item_model hcm:<name>`) in CraftBridge's
  resource pack, with a simple placeholder shipped in HCM's own pack source (`hcm`) until the owner's
  Blockbench models arrive. **A player without the pack** (no CraftBridge, or they declined it) sees
  vanilla stand-ins instead, never the purple-black cube: a jukebox-and-note-block cabinet with the game's
  Games-screen icon floating over it, an ingot for a cup, a lever (a joystick) and a totem (a trophy) over
  the doors. Who sees which is set per player, once a second. See
  [Models for the side rooms](#models-for-the-side-rooms-041).
- **Fixed in 0.41.1** (from the owner's walk on 0.41.0): the Whack-a-Zombie, Mini Match and Tic-Tac-Toe
  cabinets showed the purple-black missing texture (their placeholder screens used `item/` textures, which
  26.x can't draw on a model's boxes; every placeholder now uses vanilla `block/` textures only, and the
  magenta mat under each cabinet, which read the same way, is dark blackstone); the doors, cups and cabinets
  flashed once a second (each was made again every second: its stored signature never matched); the heads
  sat half inside their pedestals (they rest on top now); the cushions hung over the front of their seats
  (centred now); two floor squares showed bare floor and a hidden light beside the east wing's armchairs (a
  whole block of the rug's colour under every armchair arm now); and every wall board is one fixed size:
  in the generated room the text has no background of its own, so the framed panel is the screen, and an
  owner-built room's boards get a dark screen of their full size. On boot (and once a minute) HCM checks your
  drop-in models: one whose model, texture or `item/` texture can't be drawn gets a WARN, and HCM keeps its
  placeholder for that name until it's fixed.
- **Their box.** The side rooms are the last 16 rows of the Clubhouse box, claimed on their own: a server
  that already has its room keeps its claim, and only the new rows are scanned (empty: claimed and built
  with the room). Anything in them, or another games area too close, **leaves the side rooms out** and
  the main room opens as before (archways stay wall); `/hcm games clubhouse status` and `/hcm games
  check` say why, and `rebuild confirm` claims them anyway. Switch a room off and it isn't built (its half
  is cleared, its archway stays wall). The room is rebuilt once at the first start of 0.41.0 (the plan's
  ALGO goes 4 -> 5): closed for a minute or two while it builds and verifies, every spot lit (a test
  floods the light), no way out but back through the Foyer.
- **Your own room.** With `/hcm games clubhouse here` nothing is generated; place things by standing where
  they go, facing out: `cabinet <game>` (one per game, on the block you stand on; `cabinet <game> clear`,
  `cabinet all clear`), `trophyroom` (on your shelf, your back to the wall: the podium's three pairs then
  eight records run to your right, a cup then its head, 22 blocks; `trophyroom clear`), and `door arcade`
  / `door trophy` (the picture hangs 3.5 blocks over your feet; `door ... clear`). A cabinet must be an
  arcade cabinet game: a game of chance is refused. Your cups shimmer within 22 blocks of the shelf's
  start. Status lists them.

##### Models for the side rooms (0.41)

| Model id | What | Size and facing |
|---|---|---|
| `hcm:cabinet_whack` | Whack-a-Zombie's cabinet | 1 wide, 2 tall, 1 deep (16 x 32 x 16 units, y -8 to 24), screen on the north side |
| `hcm:cabinet_simon` | Simon Says' cabinet | as above |
| `hcm:cabinet_match` | Mini Match's cabinet | as above |
| `hcm:cabinet_tictactoe` | Tic-Tac-Toe's cabinet | as above |
| `hcm:cabinet_snake` | Snake's cabinet (only if Snake is listed) | as above |
| `hcm:cabinet` | any other cabinet game someone lists | as above |
| `hcm:trophy_gold`, `hcm:trophy_silver`, `hcm:trophy_bronze` | the cups | 1 x 1 x 1 (16 units, y 0 to 16), front on the north side |
| `hcm:door_arcade`, `hcm:door_party`, `hcm:door_bar`, `hcm:door_dress`, `hcm:door_trophy` | the pictures that show the way (a joystick, a toadstool, a pink bottle, a dress, a trophy) | 1 x 1 x 1, drawn 1.5 times as big, front on the north side |

Each is an item display with transform `NONE`: the model is drawn exactly as built, 16 units to a block,
its point (8, 8, 8) on the display, and its **north side** (Blockbench's "North", -Z) facing into the room.
A cabinet's display stands one block over the floor (so y -8 to 24 is floor to two blocks up), a cup's half
a block over its pedestal.

**Dropping in your own models.** Make a folder (or a zip) in `plugins/CraftBridge/pack/sources/` named for
your source, e.g. `hcm-models/` (any name but `hcm` or `craftbridge`), laid out like a resource pack:

```
plugins/CraftBridge/pack/sources/hcm-models/
  assets/hcm/items/cabinet_whack.json        {"model":{"type":"minecraft:model","model":"hcm:item/cabinet_whack"}}
  assets/hcm/models/item/cabinet_whack.json  (Blockbench: File > Export > Java Block/Item Model)
  assets/hcm/textures/item/cabinet_whack.png (its textures; the model names them "hcm:item/cabinet_whack")
```

For every name your folder has an `assets/hcm/items/<name>.json` for, HCM takes its own placeholder out
of its source (within a minute, or at once with `/hcm reload`) and asks CraftBridge to rebuild the pack,
so yours is the only file at that path: nothing depends on `resource-pack.priority`. Names you haven't
made yet keep HCM's placeholder. `/craftbridge pack rebuild` also works; if you rebuild before HCM has
looked, the placeholder wins once (HCM's source is listed above unlisted drop-ins) until the next minute.
Belt and braces: add your folder's name above `hcm` in CraftBridge's `resource-pack.priority`.

| Key | Default | Meaning |
|---|---|---|
| `clubhouse.enabled` | `true` | The Clubhouse's switch (and Watch, Watch live, cheers and Take a rider). Nothing happens while `games.enabled` is false |
| `clubhouse.origin` | `[6080, 160, 8544]` | The box's lowest corner; x and z are multiples of 16 |
| `clubhouse.max_minutes` | `0` | Minutes with no race or party going before a visitor is sent home; 0: never (30, shipped until 0.85.0, counts as 0) |
| `clubhouse.party_after` | `true` | Party racers come back here after the race |
| `clubhouse.race_night_after` | `true` | Everyone comes here at the end of Race Night, the top three on the podium; on a track with no viewing stand, racers (and their riders) also wait here between races |
| `clubhouse.golf_after` | `true` | A golf-together group comes here when its round ends |
| `clubhouse.solo_first` | `true` | A Start on a course or a mini golf course comes through the Clubhouse first ("Off to ...", a countdown, Go now / Stay here). `false`: straight to the start (the finish can still come back) |
| `clubhouse.solo_after` | `true` | A solo run's finish or a round alone's end comes back here with your own results and Play again. `false`: home, as before |
| `clubhouse.first_seconds` | `5` | Seconds in the Clubhouse before you're taken on to your course or round (1-30) |
| `clubhouse.boards` | `true` | This week's best, Now playing and My stats (the board and the item); `false` = just the results board |
| `clubhouse.arcade_room.enabled` | `true` | 0.41.0: the Arcade Room off the Foyer: a cabinet per game, tap to play Classic. `false`: not built |
| `clubhouse.arcade_room.games` | `[whack_a_zombie, simon_says, mini_match, tic_tac_toe]` | Its cabinets, in order, at most 6; arcade cabinet games only (a game of chance is always left out) |
| `clubhouse.trophy_room.enabled` | `true` | 0.41.0: the Trophy Room off the Foyer: the records and last week's top three as cups with their holders' heads. `false`: not built |
| `trials.rider_runs_count` | `true` | `false`: a run with a rider is just for fun, and Race Night takes no riders |

A bad value logs a WARN and uses its shipped value. `/hcm games check` has Clubhouse rows: on or off,
the box and its problems, the claim, built and checked, and an owner-built room's spots. No config
revision bump: the backfill adds the four 0.38.3 keys with their comments (`CONFIG_REVISION` stays 24).

**Verify in game** (on Java and on Bedrock)

1. `/hcm reload`. Within a few seconds `/hcm games clubhouse status` shows "ready, built and checked"
   and `/hcm games check` says "The Clubhouse: box fits (...), claimed, built and checked".
2. `/hcm play clubhouse`: you're in the room holding Results and Leave game. Walk into a wall and jump
   on a table: no way out. Leave game: home, your things back.
3. Two players in a group: the leader taps a boat course on **Play together** and then Go: both on the grid. Finish: both
   back in the Clubhouse, the board shows the order and gaps. **Play again** puts both on the grid again.
4. A third player taps **Watch** on the party screen, then **Watch live**: they fly round the course
   in spectator mode, the racers can't see them, they can't leave the course's area, and the race's
   end brings them back to the Clubhouse in adventure mode. `/hcm play cheer` shows on the racers'
   action bar.
5. On a boat course's screen tap **Take a rider (back seat)** and choose a friend; they accept (the
   Play? screen, or `/hcm play accept`). Start: they're in the back seat. Fall off at a checkpoint: they come
   back with you. Their Leave game: you carry on. Your finish: they go home with their things.
6. Start a Race Night with `/hcm games event start`, wait in the Clubhouse, race it out: everyone ends
   in the Clubhouse, the top three on the podium with "Photo time!".
7. `/hcm games clubhouse off`: everyone in it goes home, and a party race ends at home as before.
   `/hcm games clubhouse generated` opens it again.
8. **Owner live checks:** a **Bedrock** player can Watch live (Geyser supports spectator mode) and
   comes back in their own mode; with **Multiverse**, the Games world's game mode isn't forced back
   while someone is watching (they stay in spectator mode until they come back).
9. Start a course from its screen (Java and Bedrock): you arrive in the Clubhouse, "Off to
   <course>!", the action bar counts 5-4-3-2-1, then you're at the start and the 3-2-1 runs. Finish:
   "Back in the Clubhouse! <course> <time>" and your results screen opens there. **Play again**:
   straight to the start, no trip home. Try **Go now** (no wait) and **Stay here** (you stay; the kit
   drops Go now).
10. Start a mini golf course: the same, through the Clubhouse to hole 1, and back with the scorecard
    and its Play again.
11. Partway through a course started from the Clubhouse tap **Leave game** twice: back in the
    Clubhouse. Leave game there: home with your things. `/hcm leave` mid-run: home.
12. **Games** in the Clubhouse: Snake opens and plays there; a game of luck or a crate says "That one
    isn't played in the Clubhouse - tap Leave game first."; the Together tab shows "The Clubhouse - N
    here".
13. Live checks: a boat course and a Dropper course started from the Clubhouse (the boat is seated
    at the start; the Dropper's practice drop is offered as from home); a course in another world
    goes straight there as before.
14. `games.clubhouse.solo_first: false` and `/hcm reload`: Start goes straight to the course, the
    finish still comes back. `solo_after: false`: the finish goes home. `games.clubhouse.enabled:
    false`: every start and end is exactly 0.38.2's.
15. In the Clubhouse, look at each wall from a corner and from the middle. All four boards face into
    the room and don't turn as you walk: results north, This week's best east, Now playing south, My
    stats west. This week's best turns its page every 8 seconds. **Live check:** if the north board
    shows its back to the room, report it: one constant, `WallBoards.FRONT` (0 to 180), turns them all.
16. Two players in the Clubhouse each see their own My stats on the west wall, never the other's.
    Tap the My stats item: the same numbers as a screen. Finish a run and come back: within a few
    seconds your runs this week and that course's best (and This week's best) show it.
17. While someone is on a course, Now playing shows them with their checkpoint and clock, and
    someone at Snake shows as "- Snake".
18. `boards: false` + `/hcm reload`: only the results board is left, and there is no My stats item.
19. Owner-built room: `/hcm games clubhouse board fame` with your back to a wall: the board hangs
    there, facing you.
20. On **Bedrock** the boards show as name tags that face you, with the same words.
21. On the tablet, send the daughter a party invite: the Play? screen opens (Not now / the asker /
    Yes); Esc leaves the invite in chat and the screen never comes back; Yes joins. A Java player
    gets the screen too, with the chat buttons under it. A `/trade` on Java opens the Trade? screen.
22. From the kit's **Play together**, Ask a friend: the people picker with grey reasons, the other player's Join, a tap on a
    race, Go seats both, both come back and are still a group.
23. Set a record on a short course from the Clubhouse: NEW RECORD! for everyone in the room, the
    burst over the podium, the chat line. With `solo_after` off: a burst where you finish.
24. Run the same course twice: the second run shows +/- at each checkpoint and the sentence at the
    line. Never in a party race.
25. The trophy frames under My stats: one per record, the right item, and a label of three short lines
    (course, time or score, who holds it), every other label a block higher, none touching; a new
    record shows up within half a minute of landing back in the room. On Bedrock the labels are name
    tags, and they don't touch either.
26. Tap the jukebox: pick a record, hear it; pick another, "Next: ..."; Quiet, and the block is empty
    again. Pick a record and let it run out (or restart the server while it plays): the block is empty
    afterwards; `/hcm games clubhouse status` after a restart shows the room built and checked.
27. Finish a run, a personal best, a party race win and a cheer: the Fame board's Family week page and
    My stats count them, never more than 10 a day. After the week turns, with two of last week's top
    three in the room: the podium, "Photo time!", the firework over 1st and the "Last week:" line,
    once.
28. Owner-built room: `/hcm games clubhouse trophies` and `jukebox`; status lists both. The trophy row
    puts a frame every other block (15 blocks for eight): every frame and label on the wall, none past
    a corner, in a side wall or across a doorway.
<!-- ---- end the Clubhouse ---- -->

### Commands

Admin actions on the Games are logged with who did them, mini golf course edits included. A
bug in a course or golf command answers "That didn't work - see the console." and never
switches the game off. `[confirm]` on a course command is needed when a layout edit would
clear times or high scores, and when a layout edit or `disable` would call off a Weekly Cup that has
entrants. A player in a world game can use only `/hcm play`, `/hcm leave`,
`/hcm games` and `/hcm help`; anything else says "Finish or leave your game first — /hcm leave".

| Command | Who | What |
|---|---|---|
| `/hcm play` | `hcm.games.play` | The Games screen |
| `/hcm play <game\|course>` | `hcm.games.play` | Open a game (rules and odds first). A time trial first asks "Warm up (3:00) - then the timed run" or "Go straight to the timed run" (it starts straight away only with `games.trials.warmup_seconds: 0`, or on a Dropper); a golf course opens its course screen |
| `/hcm play <game\|course> <player>` | `hcm.games.admin` or the console | The same for someone else: NPCs, command blocks, a hub. When nothing opens it says what the player was told, word for word (a refusal on the way in comes a moment later: "see the console"). Every refusal a player is told is also logged, `Games: <player> was told: <line>`, once a player and line a minute |
| `/hcm play break` | `hcm.games.play` | The Take a break screen |
| `/hcm play accept\|deny` | `hcm.games.play` | Answer your latest invite (the Play? screen's Yes / Not now do the same) |
| `/hcm play invites [on\|off]` | `hcm.games.play` | Your invite settings: Connect Four, Tic-Tac-Toe, party races, Ride along and golf together (an older `off` covers any added since; Connect Four's or Tic-Tac-Toe's own screen switch is just for that game). `off` also turns Coin Flip invites off; only the Take a break screen turns them on |
| `/hcm play news [on\|off]` | `hcm.games.play` | The one chat line that says new Fresh Courses are up ("New courses this week! ..."). On unless you turn it off |
| `/hcm leave` | `hcm.games.play` | Leave the world game you're in; your things come back. Also finishes a trip home that didn't complete |
| `/hcm games status` | `hcm.games.admin` | Every game, open or closed and why, with the odds of the open games of chance; players in world games, saved things waiting to go back, unfinished rounds, today's pick, and the next scheduled restart and when its hold starts |
| `/hcm games check` | `hcm.games.admin` or the console | Is the server set up for the games? One line per check, OK, WARN or FAIL with the fix, then "All good." or "N things to fix." It only looks, and works with the games on, off or failed to start (see "Turning it on, and the Games world") |
| `/hcm games feature <game\|course\|auto>` | `hcm.games.admin` | Pin today's pick (writes `games.featured`), or let the day pick again. `trials` or `golf` makes every course of that game the pick. Never a game of chance |
| `/hcm games break <player> show\|pause <days>\|limit <tokens\|none>\|clear\|clear-own confirm` | `hcm.games.admin` | A player's Take a break, online or not. `pause` (1-365 days) and `limit` set an admin pause or limit the player can't lift; `clear` removes only those; `clear-own confirm` lifts the player's OWN settings and logs a WARNING |
| `/hcm games scores reset <game> [board\|all] [player] [confirm]` | `hcm.games.admin` | Clear high scores. Without `confirm` it only counts what it would clear |
| `/hcm games saved <player> show\|restore\|return\|discard confirm` | `hcm.games.admin` | A player's things saved by a world game. `show` works offline; `restore` and `return` need them online; `discard confirm` deletes the row (logged) |
| `/hcm games boat flights` | `hcm.games.admin` or the console | How far Ice Boats really jump off the Mountain Run's drops: the last 10 runs' lines and the longest 1- and 2-block jump per edition (Java, Bedrock) next to what the safety rule allows (38 and 49). It only reads (see "The flight recorder" in [Ice Boat: the Mountain Run](#ice-boat-the-mountain-run)) |
| `/hcm games movement [player]` | `hcm.games.admin` or the console | What the courses' fair-play watch reads on an online player (yourself with no name): game mode, flight and sprinting, walk speed, effects, every watched attribute's base, value and modifiers (with VOIDS on what would void a run), any other attribute with a modifier, and what the watch would say now. It only looks, works with the games off, and is logged |
| `/hcm games course list` | `hcm.games.admin` | Every time-trial course: open or closed, checkpoints, layout number, the course of the week |
| `/hcm games course create <id> <parkour\|elytra\|boat> [tier]` | `hcm.games.admin` | A new, closed course (tier `easy` unless given: `easy`, `medium`, `hard` or `extreme`) |
| `/hcm games course <id> [info]` | `hcm.games.admin` | Its world, start, checkpoints, finish, fall height, shortest time and record, and what stops it opening |
| `/hcm games course <id> start [confirm]` | `hcm.games.admin` | The start: where you stand, facing the way you look |
| `/hcm games course <id> checkpoint add [radius] [confirm]` | `hcm.games.admin` | A checkpoint here, after the others (radius 0.5-16; default parkour 1.5, elytra 4, boat 3) |
| `/hcm games course <id> checkpoint remove <n> [confirm]` | `hcm.games.admin` | Remove one; the ones after it move up |
| `/hcm games course <id> checkpoint list` | `hcm.games.admin` | The checkpoints, in order, with their radii |
| `/hcm games course <id> finish [radius] [confirm]` | `hcm.games.admin` | The finish, here |
| `/hcm games course <id> fall <y\|off> [confirm]` | `hcm.games.admin` | Below this height a run goes back to its last checkpoint, on any kind of course; `off` goes back to the parkour default (none for elytra and boat). It must be under the course's lowest point and not under the world's floor |
| `/hcm games course <id> tier <tier>` | `hcm.games.admin` | Its tier (a first clear already paid isn't paid again) |
| `/hcm games course <id> name <words…>` | `hcm.games.admin` | Its player-facing name |
| `/hcm games course <id> minseconds <n\|default>` | `hcm.games.admin` | Its own shortest believable time, 0-3600 seconds, or back to `trials.min_seconds` |
| `/hcm games course <id> enable\|disable [confirm]` | `hcm.games.admin` | Open it (it needs a start, a finish and a world in `games.worlds`) or close it (runs already going finish as normal) |
| `/hcm games course <id> tp` | `hcm.games.admin` | To its start |
| `/hcm games course <id> test` | `hcm.games.admin` | Run it, open or not: nothing is recorded, and the finish says whether it would have counted |
| `/hcm games course <id> feature [off]` | `hcm.games.admin` | Pin it as the course of the week, or unpin it |
| `/hcm games course <id> delete confirm` | `hcm.games.admin` | Delete it and all its times |
| `/hcm games golf list` | `hcm.games.admin` | Every golf course: open, closed or not ready |
| `/hcm games golf create <id> [name…]` | `hcm.games.admin` | A new, closed course in the Games world you stand in (named from its id unless given) |
| `/hcm games golf <id> [info\|list]` | `hcm.games.admin` | Its holes (par, tee, cup, bounds), what's missing, and how many are playing it now |
| `/hcm games golf <id> tp [hole]` | `hcm.games.admin` | To a tee (hole 1 unless given) |
| `/hcm games golf <id> hole add <par> [confirm]` | `hcm.games.admin` | A new last hole, par 2-6, its tee where you stand, facing the way you face (at most 18 holes) |
| `/hcm games golf <id> hole <n> cup [confirm]` | `hcm.games.admin` | The block you look at, within 6 blocks, is the cup: the block the ball rests on. Refuses air, anything under 0.2 high (carpet) and hollow blocks (a cauldron) |
| `/hcm games golf <id> hole <n> tee [confirm]` | `hcm.games.admin` | Move the tee to where you stand |
| `/hcm games golf <id> hole <n> par <2-6>` | `hcm.games.admin` | Change par (not a layout edit) |
| `/hcm games golf <id> hole <n> bounds <1\|2> [confirm]` | `hcm.games.admin` | One corner of the hole's bounds, at your feet |
| `/hcm games golf <id> hole <n> remove [confirm]` | `hcm.games.admin` | Remove the hole; the holes after it move up |
| `/hcm games golf <id> name <name…>` | `hcm.games.admin` | Rename it |
| `/hcm games golf <id> enable\|disable` | `hcm.games.admin` | Open it (only when nothing is missing) or close it (anyone playing it, or on the way in, is sent home) |
| `/hcm games golf <id> delete confirm` | `hcm.games.admin` | Delete it and its high scores (anyone playing it is sent home) |
| `/hcm play race` | `hcm.games.play` | The Race Night screen: when, the track, the prizes, Join/Leave, Watch, the season, race news |
| `/hcm play golf <course>` | `hcm.games.play` | A golf course's screen; in a group, golf together |
| `/hcm play race <course>` | `hcm.games.play` | Set up a race (or a drop) on that course for your group |
| `/hcm play cup [on\|off]` | `hcm.games.play` | Your Weekly Cups this week (pool and your Cup time each) and when they are paid; `off` hides the Cup on your course screens, `on` shows it again |
| `/hcm play falling_floors` (or `tnt_run`) | `hcm.games.play` | Straight into the Falling Floors gallery |
| `/hcm games cup status [course]` | `hcm.games.admin` | The Weekly Cup: entries open or closed (and why), the entry and top-up, when it pays, and every course that runs one with its pool; or one course's Cup |
| `/hcm games cup on\|off\|default <course> [confirm]` | `hcm.games.admin` | A course's Cup switch (kept per course id; `default` forgets it). `off` on a Cup with entrants asks for `confirm`, then calls this week's off and refunds everyone first. A Fresh course can't be switched on while Fresh Courses change more often than weekly |
| `/hcm games cup settle <course> [confirm]` | `hcm.games.admin` | Without `confirm`, what paying the course's running Cup now would pay; with it, pay it out now by the Cup times so far. It then takes no more entries or times that week |
| `/hcm games cup void <course> [confirm]` | `hcm.games.admin` | Call this week's Cup on the course off: every entry back, with the reason |
| `/hcm games event status\|list [days]` | `hcm.games.admin` | Race Night now (state, times, racers, prize nights, the next restart, the tick time); the scheduled nights, each fits or skipped with why |
| `/hcm games event start [course] [races N] [laps N] [in M] [fun]` | `hcm.games.admin` | Open a Race Night (joining now or in M minutes; `fun` pays no tokens) |
| `/hcm games event go\|cancel [confirm]` | `hcm.games.admin` | Start now (needs `min_racers`); call it off (`confirm` once racers are at the track) |
| `/hcm games event skip <id\|next>\|unskip <id>\|pause\|resume` | `hcm.games.admin` | The schedule, without editing config |
| `/hcm games event results [id]` | `hcm.games.admin` | A night's results, prizes and who is still owed |
| `/hcm games event grid <course> show\|auto\|add\|remove <n>\|clear` | `hcm.games.admin` | A hand-built track's starting grid |
| `/hcm games event stand <course> set\|clear` | `hcm.games.admin` | A hand-built track's viewing stand |
| `/hcm games floors [status]` | `hcm.games.admin` | Falling Floors: this week's floors, the round, the floor writer, the resets, and why it is closed |
| `/hcm games floors reset` | `hcm.games.admin` | Put the floors back and check them now (a round going finishes first); opens a closed arena again |
| `/hcm games floors claim [confirm]` | `hcm.games.admin` | Whether its box is claimed; `confirm` claims it even with blocks in it (the next reset clears them) and opens it again |
| `/hcm games floors tp` | `hcm.games.admin` | Into the gallery to watch (a plain teleport: not a game, nothing is taken); refused until the floors are built and checked, when there may be nothing to stand on |
| `/hcm play clubhouse` | `hcm.games.play` | Visit the Clubhouse; while watching live, come back to it |
| `/hcm play watch [<player>]` | `hcm.games.play` | Watch live, from the Clubhouse: the race going on (or that player's race or golf group) in spectator mode. While watching, with no name: back to the Clubhouse. From outside, only where `/hcm play clubhouse` works (a world games are played in) |
| `/hcm play cheer` | `hcm.games.play` | Cheer the racers on (once every 10 seconds) |
| `/hcm play cheers [on\|off]` | `hcm.games.play` | Whether cheers reach you |
| `/hcm play rider <player>` | `hcm.games.play` | Take a friend in the back seat of your boat (an invite) |
| `/hcm games clubhouse [status]` | `hcm.games.admin` | The Clubhouse: generated or owner-built, built and checked, why it is closed, how many are in it |
| `/hcm games clubhouse tp` | `hcm.games.admin` | Into the Clubhouse to look (a plain teleport); refused until it is built and checked |
| `/hcm games clubhouse here\|podium <1\|2\|3>\|board [fame\|playing\|stats]` | `hcm.games.admin` | Use a room you built: its arrival spot (facing your way), podium places, the results board and (optional) the walls' boards: this week's best, now playing, my stats. A board hangs where you stand, facing the way you face |
| `/hcm games clubhouse generated` | `hcm.games.admin` | Back to the generated room (built and checked first) |
| `/hcm games clubhouse rebuild [confirm]` | `hcm.games.admin` | Build the generated room again and check it; claims the box even with blocks in it |
| `/hcm games clubhouse off` | `hcm.games.admin` | Close it (kept across restarts): everyone in it goes home, every race works as before |
| `/hcm arcade odds` | `hcm.arcade.use` | Players: one line per open game of chance. Admins: the per-stake detail, the Scratch Ticket and the crates |
| `/hcm guide games` | `hcm.guide.use` | The Games page of How It Works |

### Leaderboards on the hub (`@board`)

The hub's displays can show the games' best, like `@news` shows the market's headlines. Look at a
sign, a block or a wall and run `/hcm display sign|hologram|tv @board:<id>` (`hcm.admin`; tab
completion lists the ids):

- `<id>` is an arcade cabinet (`@board:snake`: the board it publishes, Classic for most; another of
  its boards by name, `@board:creeper_sweeper:hard`), a hand-built course or golf course (its
  all-time board), or a Fresh course (`@board:fresh_parkour_hard`: **its current set's board**, which
  moves on to the new set by itself) or a Classics slot (the course it holds, with its old records).
  `@board:falling_floors` shows this week's longest solo Falling Floors times.
  A game of chance has no leaderboard, and an id nothing has is refused with a message, as is a
  board the cabinet doesn't have (`@board:creeper_sweeper:hardd` names easy, normal and hard).
- A hologram or TV shows a title ("Hard Parkour - this week"), the top 5 as "1. Sam 0:42.1" (ties
  share a rank; golf in strokes, cabinets in their own unit) and "/hcm play <id>"; a sign, the title
  in whole words that fit its 15 characters ("Hard Parkour") and the top 3. An empty board reads
  "No times yet - be the first!" (a golf board, or a cabinet board that isn't timed: "No scores
  yet - be the first!").
- Names are shown: these are players on the server. `web.dashboard.arcade_show_names` is only the
  website's rule.
- They are drawn on the display timer (`displays.refresh_seconds`), and again within a second of a
  new score on their board (a burst of finishes is one redraw). `/hcm display remove` unbinds one.

<!-- ---- race_night (WP-R2) ---- -->
### Race Night

Boat races for everyone at once (EVENTS-DROPPER-SPEC §A). **Three short races on one track**, points
in every race, and small token prizes from the server. **Entry is free: nobody can lose tokens.** It
runs at set times (Fridays at 7:00 PM as shipped) or whenever an admin starts one. **Ships off.**

- **Turning it on.** Race Night needs Time Trials and a boat track. The default track is Fresh
  Courses' **Ice Boat** (`games.fresh.slots.fresh_boat`, which ships off): a new walled Mountain Run
  every week, with the viewing stand built in at the bottom (see [Ice Boat: the Mountain
  Run](#ice-boat-the-mountain-run), and its checklist before switching it on). Race Night races only
  the **Winding Road**: a Slalom week holds no night (`start` refuses it, a scheduled night is skipped
  with the reason, and under `course: auto` the Race Night screen, `/hcm games status` and the
  website never name a Slalom as the next track). Switch Race Night on
  first (`games.race_night.enabled: true` and `/hcm reload`), then Ice Boat (`/hcm games gen on
  fresh_boat`), so the week Ice Boat builds is the Winding Road (with `style: random`, every week is
  while Race Night is on). If Ice Boat is already on and this week's is the Slalom, the night refuses
  it and the course is never rerolled by itself: `/hcm games gen status fresh_boat`, `/hcm games
  status` and `/hcm games check` say so with the exact command (`/hcm games gen reroll fresh_boat
  confirm`; `unpin` first if it is pinned; under `style: slalom`, change the style first). `/hcm games
  check` says whether the schedule fits the restarts and whether the track can be raced.
- **On the Mountain Run** a race is one run from the summit to the finish beside the stand at the
  bottom, so a night is "3 downhill races on the Winding Road" (the Race Night screen and tile, and
  `/hcm games status` while a night is on; `/hcm games event status` says "a downhill sprint"), with
  no laps anywhere: not in the grid title ("Race 1 of 3" / "Ice Boat · you start 3rd") or the bar, and
  the feed's `laps` is 1. The warm-up is "Warm-up runs" (on the hub sign, the Race Night screen and
  tile, the watchers' bar and in chat). The heads-up and join-now lines end "This week: the Winding
  Road - 27 drops, 48 blocks down the mountain!" while `hype` is on, and racers see the big "Final
  drop!" title before the Final Drop and "Halfway!" at the same checkpoint, wherever they started.
  **The windows grow with the track:** a v2 race is 2-3 minutes, so a race ends max(`finish_window_seconds`,
  ⌈1.25 × T_m⌉) after the first finisher and lasts at most max(`max_race_minutes`, 3 × T_m rounded up to whole minutes),
  never over 15 minutes (on a 2-minute run, 150 s and 6 minutes), so a young racer at about half the
  leader's pace still gets down. The config is never made shorter, and a night resumed after a restart
  takes the windows of the track it resumes on (one INFO line when they grew). The shipped 3 races make
  a night of about 20-25 minutes. Keep `laps: 0`: a downhill run can't be given laps (`event start ...
  laps 2` there says "Ice Boat isn't a loop, so it can't have laps").
- **Joining.** Race Night's lines and bar never reach a player without `hcm.games.play` (a [Join]
  they couldn't use). 30 minutes before, one chat line (news on, not in a world game); 10 minutes before
  (`join_minutes`), joining opens: a chat line, a draining bossbar for everyone with news on who could
  join (in a world games are played in, or joined already), the
  Together tab glints and the hub's `@event` TV reads JOIN NOW!. Players join from the Race Night
  screen (`/hcm play race`, the Race Night tile on the **Together** tab, or an `[Arcade] race_night`
  sign): one tap on **Join**. Joining moves nobody; keep playing. Leaving the list before the racing
  is free. At most `max_racers` (8), fewer if the track's grid has fewer spots.
- **The track.** 2 minutes before the start it is reserved (new solo runs and party races on it are
  refused, and a party race still on it is called off), and 1
  minute before, solo runs still on it end. On a Mountain Run v2 it is reserved earlier, 1 minute plus
  ⌈2.25 × its model time⌉ before (5:30 on a 2-minute run, at most 15 minutes), so a solo run started
  just before is down by then even at a young rider's 0.45 of model speed; the last call says the real
  minutes ("starts in 6 minutes!") and riders on the track are told how long they have. 15 seconds
  before, every joined racer who is free goes to the track in their own oak boat, two a tick (their
  things are kept safe, as in every world game), from whatever world they are in, as long as they
  still have `hcm.games.play`. Anyone busy is tried
  again every second and asked, at most every 5 seconds, to stand still or use Leave game ("Race
  Night is starting! Stand still, or use Leave game, to join."), until just before Go, and is then
  out of race 1 ("you'll be in the next one"). A racer whose `hcm.games.play` was taken away after
  joining is told "Games aren't open to you." once and is out of every race until it is back.
- **The warm-up** (owner decision D3). With `warmup_seconds` above 0 (180 as shipped), racers first
  get free warm-up laps (warm-up runs from the top on the Mountain Run), never timed; each can tap
  **Ready**. The grid waits for the window to run
  out, or for everyone who joined (and is online) to be at the track and ready; race 1 never starts
  before its advertised time. A restart due soon ends the warm-up at once.
- **A race.** Everyone on the grid, held still, "Race 1 of 3", 3-2-1-Go on one tick. The bossbar
  shows your place ("2nd of 5 · Lap 1/2" on a loop, "2nd of 5" on a one-way track like the Mountain
  Run; on a loop's last lap, in yellow, "LAST LAP! 2nd of 5"). At the
  line: "You came 2nd! 0:41.2", then onto the stand to watch. A race ends when everyone is in, 60 s
  after the first finisher, or after 4 minutes (longer on a Mountain Run v2: above). Points `[10, 8, 6, 5, 4, 3, 2]` by place, 2 for a
  finisher beyond that list, **1 for anyone still racing at the end** ("Race over - you still get a
  point. Great racing!"), 0 for leaving or a voided run (flying, an effect, a changed game mode or
  speed). A 20 s break shows the standings; the next grid puts the **fewest points tonight in
  front** (race 1: the fewest season points).
- **Leaving.** Leave game (or `/hcm leave`) during the night is leaving for good: your points so far
  stand, your things come back. A disconnect scores 0 in that race; back online and free before the
  next grid, you are pulled back in.
- **Prizes** (EVENTS-RECONCILED 1). After the last race the night is ranked by points, then
  countback (more 1st places, then more 2nd places...); racers still level share the place. **1st 20,
  2nd 12, 3rd 8 tokens, and 5 to everyone else who finished a race** (the 0.37 token balance, for
  three races of 2-3 minutes). 2nd needs 3 or more racers at race 1 and 3rd needs 4 or more, so
  nobody wins a podium prize for coming last (2 racers get 20 and 5; 3 get 20, 12 and 5). A podium prize (and "Win a Race Night") needs at least one finished race
  that night and someone ranked below you: racers tied for last came last, and a night where nobody
  finished pays nothing. A racer who only warmed up (never in a race) gets no place. At most **30
  tokens a player a night**, and at most **3 prize nights a week**
  server-wide (`prize_events_per_week`, the week the weekly boards use, counted in the week race 1
  starts in, even for a night announced the evening before). A 4th night that week says
  "Just for fun tonight - points only" and pays nothing; so does an admin's `fun` night. Prizes are a
  new reward kind (`EVENT_PRIZE`) **outside the daily skill cap**, paid once per player per night
  (ledger source "Race Night"). A racer offline or somewhere tokens can't be earned (watching live,
  creative) is owed, and reads a line that says so (at once, or at their next join): it is paid at
  their next join and every minute while they're online, even after Race Night is switched off.
- **The season.** Every race's points also go on the month's season board (`rnseason:2026-10`,
  "Race Night · October" on the high-score screen); each night's result on its own board
  (`rnnight:<id>`, "Race Night · Fri 2 Oct"). `season: off` turns the season board off.
- **Hub displays.** Bind a TV (`/hcm display tv @event`) for Race Night's own board: `RACE NIGHT /
  Fri 7:00 PM / in 2h 14m / Ice Boat`, `JOIN NOW! / /hcm play race / 3 of 8 in / starts 7:00`, `RACE
  2 OF 3 / 1. Sam 18 / 2. Ava 16 / 3. Lee 10`, then `WINNER / Sam / 2. Ava / 3. Lee` for 30 minutes
  (`RACE NIGHT / No race set / Ask an admin!` when nothing is set). It redraws within a second of a
  change, never per tick. `@board:race_night` is the season table and `@board:race_night:last` the
  last night. (`/hcm display sign @event` and `/hcm display hologram @event` don't bind it: those
  two commands pass only `@board:` targets through, and open the commodity picker instead.)
- **Watch.** The Race Night screen's **Watch** gives a bossbar with the leader and the finishes in
  chat, from anywhere, until 30 s after the results (or a second tap).
- **Crash safety** (§A.9). Each race is stored in one transaction (its rows, the night's points, the
  season points, `races_done`). A stop, a reload that closes Race Night, or switching it (or Time
  Trials) off while racers are at the track calls the night off at once: the races done stand, and
  prizes are paid (or owed) if it held a prize slot. A crash does the same at the next boot. A night
  still in its join window resumes after a restart if its start is at least 2 minutes away. If its
  track isn't ready yet (the Games world still loading, or a Fresh track before its boot check), it
  waits (`/hcm games status` shows "resuming · ...") and is called off only once its start is 2
  minutes away. Prizes
  can never be paid twice (the payment's ref is the night's id). A night called off before any race
  was stored gives its prize night back to the week. An admin's `start ... in M` is saved at once, so
  a restart before its window keeps it. `/hcm reload` while racers are at the track says first that a
  reload switching Race Night or Time Trials off calls it off.
- **The restart hold.** A scheduled night runs only if its whole window, from joining to its worst
  case (`races × (max_race_minutes + break) + 2 min`, plus the warm-up: 18 minutes as shipped, more on a
  Mountain Run v2, whose longest race grows with it; under `auto` the longest track it could race
  counts), ends 2 minutes before a restart's hold; otherwise it is skipped, with the reason in `event list` and
  `/hcm games check`. On a Fresh course it also keeps 15 minutes from `games.fresh.rebuild_at`.
- **Boats bump.** Vanilla boats are solid to each other and that can't be switched off: race only on
  tracks with walls on both sides. Java and Bedrock boats can feel slightly different on ice.
- **Achievements:** "Race at Race Night" (10) and "Win a Race Night" (30), counters, so they unlock
  back home (config revision 18 adds them to a shipped list). Every racer who started a race of the
  night is counted when it ends, wherever they are then (offline, or watching the others live), and so
  is a night settled at the next boot after a crash.

| Key | Default | Meaning |
|---|---|---|
| `race_night.enabled` | `false` | Race Night's switch (it also needs Time Trials) |
| `race_night.schedule` | `["FRI 19:00"]` | `"<days> <HH:mm>"` in `clock.time_zone`: `FRI 19:00`, `SAT,SUN 15:00`, `DAILY 18:30`, `WEEKDAYS 17:00`, `WEEKENDS 10:30`. `[]` = admin-started only. A bad entry is dropped with one WARN |
| `race_night.course` | `auto` | `auto` takes turns among the boat tracks it can race on (by the night's id, never at random), or a course id |
| `race_night.races` | `3` | Races a night, 1-5 (a track without a stand holds 1) |
| `race_night.laps` | `0` | 0 = the course's own laps; 1-5 on a loop track |
| `race_night.announce_minutes` | `30` | The chat heads-up before the start (0 = none) |
| `race_night.join_minutes` | `10` | Joining opens this long before a scheduled start |
| `race_night.admin_join_minutes` | `5` | ... and before one an admin starts |
| `race_night.min_racers` / `max_racers` | `2` / `8` | Fewer at the start calls it off; the most (2-12, and the grid's spots) |
| `race_night.finish_window_seconds` | `60` | A race ends this long after its first finisher (on a Mountain Run v2 at least ⌈1.25 × its model time⌉) |
| `race_night.max_race_minutes` | `4` | ... or after this long (on a Mountain Run v2 at least 3 times its model time, rounded up to whole minutes, at most 15) |
| `race_night.break_seconds` | `20` | The break between races |
| `race_night.warmup_seconds` | `180` | Free warm-up laps before the grid ("Warm-up runs" on the Mountain Run; 0 = none); "Ready" skips |
| `race_night.points` | `[10, 8, 6, 5, 4, 3, 2]` | Points by place in each race |
| `race_night.finish_points` / `still_racing_points` | `2` / `1` | A finisher beyond the list; anyone still racing at the end |
| `race_night.prizes` | `[20, 12, 8]` | Tokens for the night's 1st, 2nd, 3rd (each 0-30; never more than 30 a player a night) |
| `race_night.finisher_prize` | `5` | Tokens for everyone else who finished a race (0-10) |
| `race_night.prize_events_per_week` | `3` | Nights a week that pay tokens, server-wide (0-7) |
| `race_night.season` | `month` | `month` (a monthly season board) or `off` |
| `race_night.stand_radius` | `4` | How far a racer may wander from the stand (race mode puts them back) |
| `race_night.hype` | `true` | On the Ice Boat Mountain Run, the heads-up and join-now chat lines end with what this week's run is: "This week: the Winding Road - 27 drops, 48 blocks down the mountain!" (0.36's spiral: "This week: 5 drops down the mountain!"; "Today: ..." on a daily set). Words only: it never changes a track |

**Admin** (`/hcm games event ...`, `hcm.games.admin`):

| Command | What it does |
|---|---|
| `status` | The night: state, times, racers with points, prize nights this week, the next restart, the night's tick time |
| `list [days]` | The scheduled nights (7 days), each "fits" or "skipped: why" |
| `start [course] [races N] [laps N] [in M] [fun]` | Open a join window now (or in M minutes); the start is `admin_join_minutes` later. `fun` = season points only. Refused while another night is on, near a restart, too close to a scheduled night, with Race Night or Time Trials closed, or on a track (or with a lap count) that can't be raced |
| `go` | Close the window and start in 15 s (needs `min_racers`) |
| `cancel [confirm]` | Call it off (`confirm` once racers are at the track; points so far count) |
| `skip <id\|next>` / `unskip <id>` | Skip one scheduled night |
| `pause` / `resume` | Stop or restart the schedule without editing config |
| `results [id]` | A night's results (the last one) |
| `grid <course> show\|auto\|add\|remove <n>\|clear` | A hand-built track's starting grid (add: where you stand, behind the start, 2.5 apart, at most 8). `auto` says how many the automatic grid seats. A layout change drops it with a WARN |
| `stand <course> set\|clear` | A hand-built track's viewing stand (set: where you stand, 10+ blocks from the racing line, solid below and 2 air above). Without one a night there is 1 race |

`/hcm games status` has a Race Night line ("waiting · next Fri 7:00 PM on Ice Boat (3 races) ·
fits before the 4:00 AM restart · prize nights 1/3 this week").

**Race mode (WP-R1).** The races are Time Trials runs in race mode (`TimeTrials.race`, `regrid`,
`park`, `endRace`, `reserve`), the same race mode party races use: one automatic grid (rows of two
behind the start, else single file) and, on Fresh Ice Boat from boat planner algo 2 on, the one
built-in stand (used only while it really stands; otherwise finishers go at the line to the
Clubhouse, when it is open in the track's world, `race_night_after` / `party_after` is on and it
isn't closing for a restart, or else home). A heat
never goes on the course's boards or records and never counts for the Weekly Cup (its start is a
grid spot), but each finished race counts once toward "finish a course" quests.
<!-- ---- end race_night ---- -->

### Turning it on, and the Games world

1. **Check the economy worlds.** The games open in `worlds.economy_enabled`, the Games worlds and
   `games.play_worlds`. In the live config.yml, `worlds.economy_enabled` should list your main
   world and your hub world by their real names.
2. **Switch it on:** `games.enabled: true`, then `/hcm reload`. Vault isn't needed: tokens are
   HomeCraft's own.
3. **`games.play_worlds` stays `[]`** unless a world that is NOT an economy world should still
   have the games.

Cabinets and games of chance need nothing more. **Courses and mini golf need a Games world:**

1. Make the world with Multiverse, and put its name in `games.worlds` (shipped `[games]`).
2. **Keep it out of `worlds.economy_enabled`.** The market, PCs and Pallets stay out of it. World
   games still pay tokens there: the session is what proves the play was real.
3. **Set its Multiverse game mode to adventure:** `/mv modify <world> set gamemode adventure`
   (Multiverse-Core 5; on 4.x it was `/mv modify set mode adventure <world>`). Players
   in a game are held in adventure mode anyway; with the world set the same, Multiverse has
   nothing to switch on the way in.
4. **Give it its own Multiverse-Inventories group** with only that world in it (like the creative
   group in [Economy safety](#economy-safety-021)), and keep per-game-mode profiles **off**
   (`share-handling.enable-gamemode-share-handling: false` in Multiverse-Inventories 5's
   `config.yml`, the shipped value; `use_game_mode_profiles: false` on 4.x). A
   player's things are saved after Multiverse-Inventories has swapped them for the Games world's,
   and the game switches them to adventure mode, which a per-game-mode profile would treat as one
   more swap.
5. **Build as an admin.** While the games are on, nobody without `hcm.games.admin` can change a
   Games world ("The Games world can't be changed."), so a friend can't bridge a shortcut across
   a course.
6. **Check it: `/hcm games check`.** It only looks (nothing is changed, and it works with the games
   on, off or failed to start), and prints one line per check, each OK, WARN or FAIL with the fix:
   `games.enabled`; every `worlds.economy_enabled` world exists; every Games world is loaded, not
   an economy world, and set to adventure in Multiverse (asked through Multiverse-Core 5's or 4's own
   API, then read from Multiverse-Core 5's `worlds.yml`; when Multiverse can't say, it tells you to
   check `/mv info <world>`); Multiverse-Inventories gives the Games worlds a group of their own and
   keeps no per-game-mode profiles (read from its `groups.yml` and `config.yml`; when they can't be
   read, what to check by hand); Bedrock players (0.38.7: OK when Floodgate is found or isn't
   installed; a WARN when its API isn't ready or can't be reached, with "look for Floodgate's error in
   the console", or when a player with a Floodgate UUID was unknown to Floodgate here, fixed on the
   proxy: set Floodgate's `send-floodgate-data: true`, use the same `key.pem` on the proxy and here,
   and restart); `games.restart_times` reads, with the next restart and hold; Fresh
   Courses (on and how often, every area inside the world border and height and clear of hand-built
   courses and the other areas, each claimed, empty, or with foreign blocks and how many, the next
   change, each course live or why not, the keep area and the Classics); Falling Floors (its box fits
   and is claimed, or what is wrong and the fix); the Clubhouse (off, or its world loaded, its box
   allowed and claimed, built and checked; or an owner-built room's arrival, podium and board set);
   every hand-built course is ready and its world loaded, and a parkour one's checkpoints and finish
   are on a block (a WARN naming any set in the air); Race Night (off, or Time Trials open, the
   schedule reads, each coming night fits or why it is skipped, the track can be raced with its grid
   spots, and its viewing stand); what players can see (each Games world void or not, the view
   distance used, and every pair of the games' places close enough to see each other, as WARNs:
   see "What players can see"); the website feed (the dashboard, a feed token, and `/api/arcade`
   built in memory, never over the network); and the LuckPerms line that takes games of chance away
   from one player (`/lp user <player> permission set hcm.games.chance false`). It ends "All good."
   or "N things to fix." (every WARN and FAIL).

Players take nothing in and lose nothing. Entering saves everything (inventory, XP, health,
food, effects, game mode, where they stood) and hands them the game's kit.
Leaving puts it all back exactly, however they leave: the kit's Leave item (click twice),
`/hcm leave`, finishing, quitting, a restart or a teleport away. Anything that reached them
during the game (an auction delivery, say) is handed over once they're home. They can't be hurt,
get hungry, drop things or open other screens while they play, and the kit never leaves the game.
Other players can't reach them either: effects from anything but a plugin or `/effect`, all
knockback and fishing-rod pulls are cancelled.

**Nobody pushes anybody where players crowd.** `setCollidable(false)` stops mobs pushing a
player but not another player, so the places players share (Falling Floors' rounds, the Dropper's
shafts, the Clubhouse, and parkour and elytra races on Easy and Medium courses; Hard keeps vanilla
bumping and boats bump, as the owner chose) put their players on one main-scoreboard team,
**`hcm_nopush`**, whose collision rule is never. A player is on at most one main-scoreboard team,
so someone on another plugin's team (nametag colours, a tab-list prefix) comes off it for the round
or race and goes back on it as soon as that ends, if the team still exists. That earlier team is remembered in memory only: stopping the games puts everyone back,
but after a crash the next start empties `hcm_nopush` and WARNs how many were still on it, and their
earlier teams can't be restored.

Things come back **exactly once**, even when something goes wrong. If what arrived during the
game doesn't all fit at home, the rest waits in their saved row: "Some of your things didn't fit.
Make room, then type /hcm leave to get the rest." If the database refuses a write partway, they
wait with their things, on the game's floor if they were playing ("Type /hcm leave in a moment to go
home"), and nothing is applied twice. Something delivered in the middle of a game (an auction win, a Mini) is never
written over by a game's items: it moves to a free slot and comes home with them. Nobody lands
home with a fall from a game: leaving, being sent home or disconnecting halfway down a drop ends
with no fall damage. Nobody is let go in mid-air either: a game that has to stop where the player is
(a trip home that failed, a write refused) first puts them on its start (the course's start platform,
or the Clubhouse's arrival spot), never back up on a ring or a watcher's view point, and in a Games
world a fall costs nothing until their things are home, with the games on or off. After a crash, a
Clubhouse watcher is never left in spectator mode, and never dropped from where they were flying:
they are brought down to the Games world's spawn first, and only there get their own mode back. A game refuses to start while they hold something on the cursor ("Put down what
you're holding first."). `/hcm leave` and `/hcm games saved` work even while the games are off,
and an admin's `restore` or `return` says what really happened.

### Quests and achievements from the games

The skill games count toward quests and achievements; **games of chance never do** (they never
report a finish, and only a catalog cabinet is taken as a cabinet finish).

- **Three quest types**, pushed by the games: `FINISH_CABINET` (a finished cabinet run, practice
  included; a run closed early or a friend game someone quit is not a finish), `FINISH_COURSE` (a
  counted time-trial run or a finished round of golf, hand-built or Fresh) and `EARN_STARS` (Fresh
  Courses stars, one step a star). They count where the games pay tokens (an economy world, a Games
  world or a play world, never in creative or spectator). A quest finished in the Games world, where
  no tokens are paid, is paid as soon as the player is back in an economy world (at once on the world
  change, or within 30 seconds). A game quest is dealt only while a game that can push it is open, so
  nobody draws "Play 3 arcade cabinets" with the games off.
- **The pool rows** (appended after the rows you had):

  | Pool | id | type | target | reward | Says |
  |---|---|---|---|---|---|
  | daily | `cabinet_daily` | `FINISH_CABINET` | 3 | 4 | Play 3 arcade cabinets |
  | daily | `course_daily` | `FINISH_COURSE` | 1 | 5 | Finish a course or a round of golf |
  | weekly | `cabinet_weekly` | `FINISH_CABINET` | 15 | 20 | Play 15 arcade cabinets |
  | weekly | `course_weekly` | `FINISH_COURSE` | 5 | 20 | Finish 5 courses or golf rounds |
  | weekly | `stars_weekly` | `EARN_STARS` | 6 | 20 | Earn 6 Fresh Courses stars |

- **The "Games" achievements**, all `COUNTER`s so one earned in the Games world unlocks once the
  player is home (on the world change, at join, or at the five-minute check):

  | id | counter | target | tokens | Says |
  |---|---|---|---|---|
  | `game_first_cabinet` | `cabinet_finishes` | 1 | 10 | Finish an arcade cabinet game |
  | `game_gold` | `cabinet_golds` (scored runs, not practice) | 1 | 20 | Earn a gold medal in a cabinet |
  | `game_all_cabinets` | `cabinets` (different cabinet games) | 8 | 30 | Finish every arcade cabinet game |
  | `game_first_course` | `course_finishes` (a golf round counts) | 1 | 15 | Finish a course |
  | `game_hole_in_one` | `holes_in_one` | 1 | 25 | Get a hole-in-one |
  | `game_under_par` | `golf_under_par` | 1 | 25 | Finish a golf course under par |
  | `game_fresh_all` | `fresh_sets` | 1 | 40 | Finish every Fresh Course in one set |
  | `game_star_chart` | `star_chart_tops` | 1 | 30 | Reach the top Star Chart goal in a week |
  | `game_record` | `course_records` | 1 | 30 | Set a course record |

- **Upgrading (config revision 17).** A pool or achievements list still exactly as shipped gains
  these rows at its end. One you have changed is yours and is left alone: the console WARNs once,
  naming it, followed by the lines to paste at its end. A row already there by id is never added
  twice.

### For the owner: the older games of chance

The Scratch Ticket and Crates now follow the house rules' copy (no teasing lines, a part refund
reads "Tokens back", no "Open another" button), and Take a break covers them. **The ticket is in the
85-95 band since 0.37** (the token balance): its middle prizes rose from 8, 20 and 50 to 10, 25 and
60, so it gives back about 89 of every 100 tokens (89.5%, with the pot at its usual 150), up from
77.6%; it still costs 10, and its odds are unchanged. Config revision 20 moves a table you haven't
changed, and only while the ticket's price and jackpot are as shipped too (10, and a pot of 50, +1 a
ticket, up to 1000): its return is all of them together. A table you changed, or a ticket you retuned
through its price or jackpot, keeps its prizes, with a WARN that gives your ticket's return and what the
new prizes would give. **At every load** the ticket's return is checked: outside 85-95 one WARN says
which way to move it ("arcade.lotto: the Scratch Ticket gives back N% (its ticket_tokens, payouts and
jackpot together), below the house's 85-95 band: raise its prizes or jackpot, or lower ticket_tokens."),
and at 100% or more, where every ticket would gain tokens on average, ticket sales are refused until it
gives back less (players read "The Scratch Ticket is closed right now."). The crates' tables are
unchanged. Decisions left for you:

- ~~retune the ticket into 85-95~~ (done in 0.37);
- drop its 3-tokens-back row;
- decide whether its jackpot still gets a server-wide shout;
- the `first_crate` and `jackpot` achievements and the OPEN_CRATE and SCRATCH quest types still
  reward a game of chance (changing shipped quests and achievements needs a `config_revision`).
  The website feed already leaves `jackpot` out; `first_crate` is still published. Nothing new is
  tied to a game of chance, and **you may remove the `jackpot` and `first_crate` rows** from
  `arcade.achievements` if you prefer no chance-linked achievements at all (unlocks already earned
  stay in the database; the rows just stop showing and paying).

### Data

Schema **v34** adds seven tables: `game_rounds` (every round of a game of chance, and each
cabinet's scored daily try), `game_breaks` (Take a break), `game_scores`, `game_rewards`,
`game_saved_state` (a player's things during a world game), `game_courses` and `game_prefs`
(invites, the golf ball, lines waiting for the next join). No `config_revision` bump: every
`games` key is new and back-filled with its comments. A bare `games: false` (or
`games.<id>: false`, or a Fresh course's `games.fresh.slots.<id>: false`) is first rewritten as its
`enabled` key, so a game or course you switched off stays off (and one you switched on stays on);
the backfill never replaces a single value you wrote where a section belongs, it warns instead. Every token a game moves is in the ledger under that game's own source, so
`/hcm tokens audit` shows each game's real flow.

### Verify in game

**The screens and Take a break**

1. With `games.enabled: false`: `/hcm play` says "The games are closed right now.", the hub has no
   Play row (row 1 is border), its Luck row has the crates, the Scratch Ticket, Card Packs and Take a
   break, and the Wallet has a blue bed (Take a break) at slot 51.
2. Set `games.enabled: true` and `/hcm reload`: no games WARN in the console. `/hcm games status`
   lists every game, open or closed with the reason, and today's pick.
3. `/hcm arcade`: row 1 is the Play row, right under the Wallet; row 3 reads "Luck". `/hcm play`
   opens the Games screen; the Luck tab shows the Scratch Ticket ("gives back about 89 of every 100
   tokens") and the crates. With the Clubhouse open, "The Clubhouse - 0 here" at slot 16 takes you
   in; with Time Trials off (and Fresh Courses off) but the Clubhouse on, Courses reads "Courses -
   closed" (it used to open an empty tab). Together shows only while Race Night or Falling Floors is
   on. My Looks (39) opens My Looks; High scores (17) the boards. The Prize Counter: Boosts has the
   eight boosts (with the Quest Reroll) on the first row and Make it Day! and Sunny Day on the
   second; **Fireworks & Trails** has the shows, the Launcher, the Remote and Party Time! on the
   first row and the trails on the second (in October Autumn Leaves first, nine each); Looks has
   the hats and caps, then the golf balls from a new row.
4. `/hcm play blackjack` opens Twenty-One. `/hcm play nope` says there's no game called "nope".
5. Take a break: pick 25 (it starts now), then 100 (it waits; the clock tile at 17 cancels it).
6. The pause tiles and the pause confirm say "can't be undone" in their names. Pause for 1 day
   and confirm: the hub's Luck row (slot 28) and the Luck tab read "Taking a break until … 12 AM",
   the Scratch Ticket, a crate and a token pack are refused, and cabinets still open.
   `/hcm games break <you> clear-own confirm` lifts it, with a WARNING in the console.
7. `/hcm games break <you> limit 5`, then spin Ore Slots at 5: the next spin says "That's your
   limit for today (5 tokens). It resets at midnight." `show` lists every limit and today's total;
   `clear` removes it.
8. `lp user <you> permission set hcm.games.chance false`, with the games on: `/hcm arcade` shows no
   crate or Scratch Ticket tiles, `/hcm play` has no Luck tab and no games of chance, and
   `/hcm arcade odds` says "Games of chance aren't open to you." (as a non-op; with `hcm.admin` you
   still get the full odds). Unset it after.
9. As a non-op, `/hcm arcade odds` gives one line per open game of chance; as op, the per-stake
   detail and the crate values too.
10. A Scratch Ticket that pays 3 back shows three "Tokens back: 3" squares and "No win this time.
    You got 3 of your 10 tokens back." A crate result has one button at 22, "Back to the crate",
    and a miss says "No prize this time."
11. As admin, write a sign `[Arcade]` / `snake`: it becomes "[Arcade] / Snake / Click to play",
    waxed, and a click opens Snake. A non-admin's `[Arcade]` line is blanked.
12. `/hcm games feature ore_slots` is refused ("Games of chance are never featured…");
    `/hcm games feature snake` pins it; `auto` lets the day pick again.
13. `/hcm games scores reset snake` gives the count it would clear; add `confirm` to clear it.

**Games of chance**

14. `/hcm play ore_slots`: before the first spin the screen lists every line's pay with "1 in N",
    "Gives back about 89 of every 100 tokens", 50 plays left and "Today: 0 of 100 tokens". A spin
    stops left to right in about a second (Bedrock: 3 steps). Close it mid-spin: the result prints
    once. `/hcm tokens history <you>` shows "Ore Slots: 5 in" and, on a win, "Ore Slots: won 10".
15. After 50 spins the Spin button is grey: "No plays left today".
16. `/hcm play twenty_one`: at 5 in the button says a win pays 9, Twenty-One! 11 and a doubled win
    18; the screen says "With the best play it gives back about 89 of every 100 tokens". Close
    mid-hand and reopen: the same hand. A tie reads "Same total. Your 5 back". Double-click Hit:
    exactly one card is dealt.
17. Log out mid-hand and back in: about 2 seconds later, "Your Twenty-One game from before was
    finished for you: …".
18. Higher or Lower: each button says what you'd have if right, a guess that can't grow the pot
    isn't offered, and Cash out lights up after a right guess.
19. The Wheel at 10: the spaces show 44, 35, 17, "Your 10 back" and nothing; the screen says about
    89 back (87 at 5). "Your 10 back" plays no win sound and doesn't glint.
20. Coin Flip: set `games.coin_flip.enabled: true` and reload. B turns Coin Flip invites on (Take
    a break, slot 31); A invites B; B's screen says "10 tokens each - winner gets 18". After the
    flip, one INFO line in the console. After two flips, the same pair can't flip again that day.
21. `games.ore_slots.rtp: 85` and reload: an INFO line per stake, and the screen shows the new
    number. `games.max_payout: 1`: a WARN for every stake that can no longer give back 85 to 95 of
    every 100 tokens (Ore Slots' 5, and the top stakes of Twenty-One, the Wheel, Higher or Lower and
    Coin Flip too), and Ore Slots' 5-token stake is gone.

**Cabinets**

22. `/hcm play creeper_sweeper`: pick Normal; the first dig is safe; clearing says "✔ Cleared in
    m:ss.t!" and "★ New best - and the server record!" (just "★ New best!" when someone else holds
    the record). Today's board: the first try is scored, later ones are practice.
    Double-click "Today's board": the board appears and no square is dug.
23. Snake: Start, turn with the side buttons, Back pauses. 10 apples pays +5 tokens once, ever.
    Bedrock players move every 10 ticks.
24. Ore Merge (arrows at 47, 48, 50, 51; End game at 46, tap twice), Mini Match ("All pairs found
    in N flips!"), Simon Says and Whack-a-Zombie (3 seconds to get ready, then a 30-second clock)
    each play and record a score.
25. Connect Four on hard: the day's first win pays "+5 tokens (Connect Four: today's win)", once.
    Tic-Tac-Toe on hard: a draw pays.
26. Play a friend: pick them, they accept, you take turns; one leaving says "<name> left the
    game."; nobody is paid.
27. Past 60 tokens from skill games in a day: "You've won all the game tokens you can today —
    scores still count!"

**Time trials**

28. As admin in the Games world: `/hcm games course create cliffs parkour easy` ("Made cliffs
    (Parkour · Easy)"), then `cliffs start`, `cliffs checkpoint add` at two spots, `cliffs finish`
    and `cliffs enable` ("Cliffs is open: /hcm play cliffs"). `cliffs info` says layout 5.
29. `/hcm play cliffs` in chat first opens a small screen: "Warm up (3:00) - then the timed run" or
    "Go straight to the timed run". Go straight takes you to the start with only Back to checkpoint
    and Leave game; a 3-2-1 holds you there, then "Go!". Its tile on the Courses tab opens the
    course screen, with Start, instead.
30. Each checkpoint shows "Checkpoint 1 of 2 - 0:04.1" with a ping. Fall well below the
    checkpoints: "Back to checkpoint 1", and the clock keeps going. On today's Fresh Easy parkour
    (`/hcm games course fresh_parkour_easy test` is enough), jump short of a checkpoint so you fall
    past its side: no "Checkpoint" line, and the fall sends you back to the last pad you really
    landed on, not onto the one you missed (0.37.3). Landing on its very edge or a corner still
    counts, on Java and on Bedrock.
31. Finish: your time, "★ Your first finish on Cliffs!", "★ New course record!", "+10 tokens (Cliffs:
    first finish)" and the best-this-week reward (up to the daily cap). You're sent home with your
    things, and the result screen offers Play again. Finish faster: "★ New best! (was …)", and no
    tokens for the best itself.
32. `/effect give @s minecraft:speed` mid-run: "This run won't count - a potion effect…" (`/fly`
    says "- flying" instead). The finish says "That run didn't count. (a potion effect)", and the
    board doesn't change.
33. `/hcm games course cliffs test`: "test run: nothing is recorded"; the finish says "Test run -
    nothing was recorded. It would have counted."
34. `cliffs finish confirm` with times on the board: the layout number goes up and the times are
    cleared. A run going at the time finishes with "the course changed during your run". Your
    next finish reads "★ New best!", not "Your first finish", and the course screen's tokens item
    says the first finish is done.
35. Sky Rings hands out 8 rockets and none at the rings; a reset gives back only what the course still
    needs; a hand-built elytra course: 3, back to 3 at each ring. Landing outside a ring
    sends you back to the last one, even a landing within half a second of a Back to checkpoint.
    A boat course: getting out sends you back to the last checkpoint, and after `/hcm leave` the
    boat is gone.
36. With a second player, mid-run: their splash potion, wind charge and fishing rod do nothing to
    you (no effect, no push, no pull), and the run still counts.
37. `/speed walk 2` mid-run: "This run won't count - your walk speed changed" (`/speed walk 1`
    after). `/attribute @s minecraft:jump_strength base set 0.6` mid-run: "…your movement changed"
    (set it back to 0.42). Sprinting the whole way, or `/save-all flush` mid-run, doesn't stop a
    run counting. From 0.37.3: `/attribute @s minecraft:movement_speed modifier add test:slow -0.02
    add_value` mid-run still counts, sprinting too, and the console notes `test:slow` once (remove
    it with `... modifier remove test:slow`). On a new run, `/attribute @s minecraft:movement_speed
    modifier add test:fast 0.2 add_multiplied_total` still counts while you walk; sprint, and "…your
    movement changed (minecraft:movement_speed 0.156, over 0.13; …)" (remove it after). The
    daughter's tablet run on Easy and a Java sprint race against the daughter both count.
38. `/hcm games course create auto parkour` is refused ("'auto' is a word /hcm games feature keeps
    for itself."). `cliffs fall 200` is refused (a fall height must be under the course's lowest
    point), and so is a y under the world's floor.
39. `/hcm games feature trials`: Cliffs' course screen says "★ Today's pick", and finishing it pays
    "+5 tokens (Cliffs: today's pick)" if no pick has paid you yet today. `auto` after.

**Mini golf**

40. As admin in the Games world: `/hcm games golf create meadow Meadow Links`; on the tee,
    `meadow hole add 3`; looking at the cup, `meadow hole 1 cup`; at two opposite corners,
    `meadow hole 1 bounds 1` and `bounds 2` ("It's ready. Open it with /hcm games golf meadow
    enable"); then `meadow enable`. The console has an INFO line for each edit ("Games: <you>
    created golf course meadow - …").
41. Looking at a carpet, `meadow hole 1 cup` says "The white_carpet is too thin to hold a ball."
    and "Look at the floor of the hole instead…"; a cauldron is refused as hollow. The cup
    doesn't change.
42. `/hcm play meadow` opens the course screen, never a teleport. Pick your ball lists your Minis
    (Bedrock: "Your ball: a white block"). Start: hole 1's tee, holding Tap to Drive, Go to my
    ball, Reset ball, Scorecard and Leave game.
43. Click a club within 4 blocks: the ball rolls the way you look. Further off: "Get within 4
    blocks of your ball…". Into water: "Splash! Back to your last spot, +1 stroke." A slow putt
    drops in, with the hole's title and "In the cup - …"; a hole-in-one says "Hole in one!", with
    a firework. On a sunken 1×1 hole, an off-centre putt that drops in counts too, and on the
    first stroke it's a hole-in-one.
44. Keep missing on a par 3: at 6 strokes the hole is "Picked up" and scores 6.
45. The ball is only a picture: you can't pick it up, push it or hit it, the Mini you picked is
    still in your collection, and after the round (or a restart mid-round) no ball is left in the
    world.
46. Finish: the total against par and "New best", then +15 for the first finish and +5 at par or
    better. A second round at par the same day pays no par reward. `meadow disable` while someone
    plays sends them home: "Meadow Links was closed by an admin." It does the same just after a
    player clicks Start, with no scorecard and no tokens.
47. `meadow enable` again. Standing on hole 1's tee, `meadow hole 1 tee` (add `confirm` if asked)
    while someone plays: they go home at once with their things, told "Meadow Links was changed
    by an admin, so this round can't count. Your things are back."
48. `/hcm games feature golf`, then finish Meadow Links on a day no pick has paid you yet:
    "+5 tokens (Mini Golf: Meadow Links is today's pick)". `auto` after.
49. Pick a Mini as your ball, then trade it away: the course screen shows the plain white ball.

**World sessions (any course)**

50. With a full inventory, an effect and some XP, `/hcm play cliffs`: you're in adventure mode
    with only the kit, and `/hcm games saved <you> show` says ACTIVE. The Leave item (click twice)
    brings everything back.
51. `/give` yourself diamonds mid-game: they're in your bag once you're home, once.
52. Disconnect and rejoin mid-game: you're home with everything and no kit anywhere. `/kill`: no
    death screen, you're home ("You're out of the game. Your things are back."). A teleport far
    away or to another world ends the game; a 2-block one doesn't. `/gamemode survival` doesn't
    stick.
53. `/stop` mid-game, then start and join: you're home, "Your things are back — the server
    restarted during your game."
54. In a game, `/hcm auction` says "Finish or leave your game first — /hcm leave"; the binder,
    chests, the ender chest and dropping do nothing. Setting `games.enabled: false` and
    `/hcm reload` mid-game sends you home.
55. Fill your inventory but one slot, start a course, `/give` yourself a diamond and an emerald,
    then leave: you're home with one, told "Some of your things didn't fit…", and
    `/hcm games saved <you> show` says RETURN. Free a slot, `/hcm leave`: the second arrives and
    the row goes DONE.
56. With `games.trials.warmup_seconds: 0` (otherwise the command opens the warm-up choice first),
    open your inventory holding an item on the cursor, then from the console
    `/hcm play cliffs <you>`: "Put down what you're holding first." and nothing drops.
57. With a RETURN row waiting, set `games.enabled: false`, `/hcm reload`, then `/hcm leave`: it
    finishes.
58. During a session, `/data get entity <you> BukkitValues` shows
    `homecraftmanagement:games_session_mark` (the mark that keeps a crash from applying the same
    things twice); once you are home with your things it is gone again. If Multiverse-Inventories
    swaps it per world group, tell us.

**The website feed**

59. With the games off, `/api/arcade` has only the `scratch_ticket` entry (plus the pot, prizes,
    packs and achievements), no `featured` and no `jackpot` achievement. Its `rtp` (89.5) matches
    `/hcm arcade odds`.
60. With the games on, each open game appears, its `rtpByStake` matching the admin odds; `cliffs`
    appears as `"kind":"parkour","tier":"easy"` with its `record`, and `meadow` as `"kind":"golf"`
    with `holes` and `par`. `web.dashboard.arcade_show_names: true` adds `holder` to records;
    `false` takes it away.

**The restart hold**

61. At about 3:02 PM, set `games.restart_times: ["15:10"]` (any time 8 minutes ahead) and
    `/hcm reload`: `/hcm games status` says "Next restart: 3:10 PM (new runs held from 3:05 PM)".
    Deal a Twenty-One hand and leave it open. From 3:05, `/hcm play cliffs` still opens the warm-up
    choice, and either button says "The server restarts at 3:10 PM. New runs open again after it.";
    the open hand plays to the end, but the next Deal is refused the same way, and so is a cabinet's
    daily board if you haven't had today's try (Classic still deals), right through the 3:10 minute.
    From 3:11 all of them work again. Put `["04:00", "16:00"]` back and reload.

**The setup check, the new-courses line, and the games' quests and achievements**

62. `/hcm games check` (in game and from the console): one line per check and "All good." on a
    server set up as above. Put your Games world into `worlds.economy_enabled` and `/hcm reload`:
    it says "[FAIL] Games world 'games' is also an economy world - take it out of
    worlds.economy_enabled ..." and "1 thing to fix."; put it back. With `games.enabled: false` it
    still runs, and says so as a WARN.
63. Switch Fresh Courses on (or wait for Monday's new set): once every course is up, everyone in a
    world the games are played in reads "New courses this week! Easy, Parkour, Hard, Sky Rings, Golf
    and Dropper - /hcm play" once; a player mid-course reads it after leaving the course, one on a
    screen after closing it, one who logs in later a few seconds after joining. A relog doesn't
    repeat it, and neither does `/hcm games gen reroll`: a reroll is the same set.
64. `/hcm play news off`: "No more new-course lines in chat."; the next set says nothing to you.
    `/hcm play news` shows the setting; `on` turns it back on. Tab completion offers `news`, then
    `on`/`off`.
65. With the games on, `/hcm quests` can deal "Play 3 arcade cabinets" or "Finish a course or a
    round of golf" (with the games off it never does). Play three cabinet games (practice counts;
    closing one early doesn't; losing a Connect Four or Tic-Tac-Toe game against the Arcade, or
    digging up a creeper, does): "Quest complete" and the tokens. Finish a course in the Games
    world: the quest's tokens come the moment you are back home. Finish one from a Games-world
    lobby, log off there, and log in the next day in your home world: the quest is paid then.
66. `/hcm achievements`: the Games group. Finish a cabinet game: "Achievement! Finish an arcade
    cabinet game" (+10). Finish a course: that one unlocks when you get home. Set a golf course's
    record: "Set a course record" counts it. Games of chance never move any of them.

**The events batch: warm-ups, party races, golf together, the Weekly Cup and Race Night** (the
Dropper and Falling Floors have their own lists in their sections)

67. Start `cliffs`: a small screen offers "Warm up (3:00)" and "Go straight to the timed run". Warm
    up: the action bar reads "Warm-up 2:14 left - not counted", crossing the finish says "Warm-up
    lap: 0:48.2 (not counted)" with nothing on the board and no tokens. Tap **Start timed run**:
    back to the start, 3-2-1, and that run counts as usual.
68. With a restart a few minutes ahead (as in 61), warm up during the hold: "The server restarts at
    3:10 PM - so the warm-up is over and your timed run starts now." Choose Warm up, then log out
    before arriving: the next start asks again.
69. In a group of two, the leader taps `cliffs` on **Play together**, then Go: one shared 3-2-1 for everyone. Walk off your
    spot
    before Go: you're put back ("Stay on your grid spot until it says Go!"). On parkour and elytra
    nobody can push anybody, and a player on another plugin's nametag team is back on it after the
    race; boats bump. Back in the Clubhouse, the board ranks everyone, and so does the screen behind
    the kit's **Results** item (with the Clubhouse off, the results screen opens at home). Each finish
    is also a normal run on the course (its board, its rewards, the Cup).
70. `/hcm play race fresh_dropper` in a group: everyone drops at once. A party race on the Race Night track when it is held (2 minutes before a night; on a
    2-minute Mountain Run v2, 5:30 before): "Your party race is
    called off - Race Night needs this track now." and everyone goes home with their things.
71. Golf together: in a group, the leader taps a golf course on **Play together**, then Go. When the first
    ball of a hole drops: "Hole clock: 2:00 to finish this hole - then any ball still out is picked
    up." (on Golf of the Week, 2:30 on a par 4 and 3:00 on a par 5); the others' action bar counts down and the card reads "Still playing: Ava - picked up in
    1:45"; at 0:00 "Time's up on this hole - your ball is picked up." (par + 3). Finish your last
    hole: your round is recorded and paid at once, even if you leave before the others. A friend
    whose trip never arrives: "Ava didn't make it to the course - the rest of you carry on."
72. The Weekly Cup: on a Fresh parkour course (or after `/hcm games cup on cliffs`), slot 24's name
    reads "Enter this week's Cup: 10 tokens. Best time wins the pool. Cup pool: 0 tokens · 0 in".
    Click it: the Cup screen's book says "How it's paid: 70/30 for 2 Cup times, 50/30/20 for 3 or
    more". Enter (10 tokens), finish a counted run: "New Cup time on ...". A warm-up lap sets none.
    `/hcm play cup` lists your Cups and when they are paid; `/hcm play cup off` hides the Cup on
    your course screens (`on` brings it back).
73. `/hcm games cup settle cliffs`: what it would pay; with `confirm`, prizes by Cup time and a line
    to each entrant. With two entrants and only one Cup time, both get their entry back and no
    top-up is added. `/hcm tokens audit` shows the entries, prizes and refunds netting exactly the
    top-ups paid. The course screen still shows the Cup item, now "Weekly Cup - already paid out
    this week" (its tile shows no Cup until next week).
74. `/hcm games cup off cliffs` with entrants asks for `confirm`, then "This week's was called off:
    N tokens back to M player(s)."; `disable` or `delete` on a course with entrants asks too.
    Put junk in `games.cup` and `/hcm reload`: `/hcm games cup status` says "entries closed
    (games.cup can't be read - see the console)", and running Cups still pay. `games.cup.enabled:
    false` takes the Cup off the screens; Cups already paid into still pay at the rollover.
75. Race Night: switch on `games.race_night.enabled` and reload first, then Ice Boat (after its
    checklist in "Ice Boat: the Mountain Run"), so this week's run is the Winding Road,
    `/hcm games event start in 1`, and join from `/hcm play race` with two friends. One player
    tapping Ready doesn't end the warm-up while a joined racer isn't at the track; it never ends
    before the advertised time. Three races, the stand between them, then 20, 12 and 5 tokens with 3
    racers (a 4th racer adds 8 for 3rd), and everyone goes to the Clubhouse: "Race Night is over -
    great racing! Everyone to the Clubhouse!" (with `games.clubhouse.race_night_after: false` or no
    Clubhouse: "Race Night is over - great racing! Your things are back.") `/hcm reload` while
    racers are at the track warns first. `event cancel confirm` during race 1 gives the prize night
    back (`/hcm games event status` shows x/3). `event start in 30`, then a restart: the night is
    still set.
76. `/api/arcade`: a course running a Cup has `"cup":{"entry":10,"pool":...,"entrants":...,
    "endsAt":...}`; with Race Night on there is an `events` object; with Falling Floors on,
    `falling_floors` is in `games` with `"kind":"arena"`. With `arcade_show_names: false`, no
    `holder` appears anywhere.

**Where the places stand: out of sight, and a void world** (see "Where they are")

77. At the first start of this version the console says once "Games layout: a new install, so the
    Games places use the new spots, far apart, and from any course you can't see another." (on a
    server that built in 0.35: the WARN of "Coming from 0.35"). `/hcm games check`, under what
    players can see: "View distance used: 10 (...)" and "Nothing else built by the games can be seen
    from any course, the Clubhouse or the arena (view distance 10; the closest two places are 36
    chunks apart, clear up to view distance 34)".
78. `/hcm games gen tp fresh_parkour`, press F5 and look all round at your largest render distance:
    sky and that course only, not another course and not its spare half (576 blocks east). The same
    from `fresh_golf`, the Clubhouse and the Falling Floors gallery.
79. `/mv create sky normal -g HomeCraftManagement`, then `/mv tp sky`: you stand on a 5 x 5
    smooth-stone platform with a light, and there is nothing else, not even below. With `sky` in
    `games.worlds` and `/hcm reload`, `/hcm games check` says "Games world 'sky' is void (nothing
    below the courses)" (finish the steps in "A void world", or take it out again).
80. Restart the server with `sky` made. The start-up log enables HomeCraftManagement before
    Multiverse-Core and has no "Could not set generator for world 'sky'" line; `/hcm games check`
    still says "Games world 'sky' is void", and flying to chunks nobody has visited shows only sky.
    Start a course in `sky`, then stop the server while you are on it: after the next start you are
    sent home with your own things, and entering `sky` again shows no kit items left over.

---

## Courier — Deliveries (v16)

A **Site on the PC** (also `/hcm courier`) that pays you to move things around the
map. It is money *earned by travelling*, not by selling — the market is a
finite-stock exchange, so it cannot be the only way to earn without the price
collapsing.

- **Take a run** from one of three distance bands — **local** 200–600 blocks
  (2/day), **regional** 600–1800 (2/day), **long haul** 1800–4000 (1/day). A
  waypoint is rolled when you accept: random bearing, resolved to solid ground,
  re-rolled off water, ocean biomes and land you can't build on. One run at a
  time, per player.
- **Get paid** `(base + per_block × distance) × travel_multiplier`. The distance
  is the straight line, clamped to the band and **locked at acceptance**, so the
  scenic route earns nothing extra. Five runs at their midpoints on foot come to
  **about $93** a day.
- **How you travel is most of the fee.** Vanilla movement statistics are
  snapshotted when you accept and blended by the **fraction of distance** in each
  group at turn-in — so walking the route once and walking it four times both
  score **1.00**, and riding half of it lands you between the two rates.
  Shipped: `foot` 1.00, `mount` 0.85 (horse/strider/pig/nautilus), `boat` 0.80,
  `ghast` 0.70, `rail` 0.65, `elytra` 0.45, **`creative` 0.00**.
- **Anti-teleport:** arrive with less than 70% of the distance actually tracked
  and the travel fee pays 20%. Logged at `FINE`, never announced — a portal
  shortcut isn't cheating, it just isn't walking.
- **Trade runs:** right-click a band holding something the market buys and the
  run carries it. At the drop-off it is **sold into the market for real** — stock
  moves, daily limits and commission apply — at the **live** rate, not the quote
  shown when you accepted. Only the travel fee is new money.
- **Dropping a run doesn't spend the slot.** Runs expire after 60 minutes and the
  band comes back either way. All of it is off in an economy-disabled world.

**The destination.** As you get near the drop-off, a small house appears with
somebody waiting beside its door (a person dressed for the country; a villager before 0.77.0) — right-click them to hand the crate over. The houses are
vanilla village buildings picked to match the biome, so there's nothing extra to
install, and every structure key is checked once at startup (Mojang renames them
between versions; anything missing is dropped with a warning naming it).

Forests are fine — whole trees in the way are cleared and put back afterwards
(whole ones, so nothing is left hanging in the sky). The house stays until you've
actually walked away, and never disappears while you're standing in it. Only real relief (or a lake) makes it pick a different field, and it
works that out while choosing the waypoint, so a bad spot costs a reroll instead
of a walk. If it does refuse, it says so in the console and tells you at the
drop-off rather than leaving you to find an empty field.

When the run ends — delivered, expired, abandoned, or the server stopping — **the
field goes back exactly as it was**, from a snapshot taken before the first block
moved. That snapshot lives in the plugin's own database, so this needs no
WorldEdit, survives restarts, and tidies up after a crash on the next start. You
can't mine the house, and the chests in it are emptied — a village-loot faucet is
exactly what §3.1 refuses.

A site also refuses to be built over anything the snapshot couldn't put back:
a chest or other container, a **placed entity** (item frame, armour stand, chest
minecart, boat, display — none of which are in a block snapshot at all), anything
HomeCraft already tracks there (a placed PC, Pallet, or worst of all a placed
**Mini**, which is a numbered collectible that can't be re-minted), and any block
in `avoid_blocks` — player heads by default, so a GravesX death-storage grave
doesn't end up behind a wall. Wandering mobs don't count; a cow walking through
shouldn't cost you a field. The cheap half of that check runs while the waypoint
is being picked, so a bad spot gets rerolled instead of becoming a delivery that
arrives at nothing.

**You carry a crate.** A courier run hands you one — a head textured for the band
(`skins.courier_package.<local|regional|long_haul>`) — and the recipient wants it
**in your hand**, not just in your bag. Trade runs don't get one; their cargo is your
own goods. A band you leave blank borrows another band's texture rather than showing
a plain head, because a plain player head is Steve's and you carry this thing for the
whole delivery. A config.yml that still has these three skins blank (they shipped
empty for three releases) has them filled in from the defaults on first start; a
texture you chose yourself is left alone.

The crate is worth nothing and stays that way: you can't place it, wear it, stack
it, list it on a Pallet or run it as cargo for another job, and it's destroyed the
moment the delivery ends however it ends. One belonging to a finished job is
removed on sight. It drops on death by default — the grave is how you get it back
— and `package.keep_on_death` makes it kinder for the younger players.

**Losing it costs money.** The fee is what the run would have paid on foot, times
`package.loss_multiplier` (1.0 out of the box), so a lost crate cancels the run
out — you walked it for nothing. It's charged when a run ends *without the crate
coming back*, never just for failing the run: come back with it in your bag and
you've only lost the payout. Log out to dodge it and it settles on your next join
instead, which is the point.

Can't pay it all? The rest becomes **debt**, and debt closes the courier board and
nothing else — the market, the shops, your Pallets and every other way of earning
stay open, so you can work it off. Pay it down at the PC, in part or in full.

**You can buy a replacement** at any PC for exactly the same amount, which is what
keeps the fee fair: a creeper four thousand blocks out costs you money, not the
whole delivery. Same price either way, so there's no clever choice to make.

**It won't build on your stuff.** The waypoint refuses claimed land, but claims only
cover what someone bothered to claim — so the footprint is also checked for
*evidence* of building: planks, a crafting table, a bed, glass. None of those
generate on their own, so finding one means the field is already somebody's,
claimed or not. It also steers clear of villages, shipwrecks and ruins, which use
the same materials. `reject_built_blocks: false` turns it off.

**The house comes down when *you* walk away** — the player who took the run, not
whoever happens to be online. It never comes down while *anyone* is standing in the
footprint, though, because that rule is about not burying someone in spruce logs and
it doesn't matter whose delivery it was. Log off and it restores right away.

**Handing in at the PC still works** if the house doesn't appear for any reason, so
nobody ends up stranded 1,800 blocks out because a structure failed to place.

Everything is tunable under `courier:` in `config.yml` — including turning it off
(`courier.enabled: false`, which also hides the Site from the PC) and turning just
the buildings off (`courier.building.enabled: false`, which leaves deliveries
working and hands in at the PC).

Commissioned house builds drop into `courier.buildings` as `.nbt` files in
`plugins/HomeCraftManagement/buildings/` — a config edit, not a code change. A
non-empty list replaces the vanilla set rather than adding to it.

**Verify:** `/hcm courier` → take a local run → walk to the coordinates it gives
you → the house should already be there when it comes into view → right-click whoever
waits there → **Hand over the crate**. Walk away and come back after the linger and
the field should be bare again. Try the same run in a creative world and it should
refuse; fly it with elytra and the fee should be visibly smaller. To check the
cleanup path properly: take a run, walk out to it, then abandon it from the job
board and watch the house go.

---

## Website feeds (0.32)

The dashboard's port also serves the JSON the **LilahCraft website** reads (the WordPress
theme, `Dierks27/Lilah-Craft-Theme`). WordPress fetches the feeds **from its own server**,
caches them (60 s by default), keeps the last good copy and serves its own pages to
visitors, so browsers never talk to the game server, and a feed that is missing or down
only puts that part of the site back on its labelled sample data. The field meanings below
are the ones in the website team's handoff (`HCM-SITE-FEEDS.md`); the site ignores anything
else in the JSON.

| Endpoint | What it is | Needs the token |
|---|---|---|
| `GET /api/market` | Every commodity: prices, stock, 24 h change and three price histories | when one is set |
| `GET /api/minis` | Every Mini in the catalog, with how many have been printed | when one is set |
| `GET /api/news` | **New in 0.33.** Market News: headlines, what is HOT or on sale, the season. See [Live market (0.33)](#live-market-033) | when one is set |
| `GET /api/arcade` | **New in 0.35.** The Arcade: open games with their odds or records, the featured game, the Scratch Ticket's pot, prizes, token packs, achievements. See [`/api/arcade`](#apiarcade) | when one is set |
| `GET /` | The dashboard page. It holds no data; its script fetches `/api/market` from the browser, and `/api/news` too while the live market runs | never |

The feeds are rebuilt by a main-thread task every `web.dashboard.refresh_seconds`; the HTTP
handlers only serve the last build and never touch the game or the database. The real
feeds have no whitespace; the examples are spread out to read.

### `/api/market`

```json
{ "title": "Crate Market", "generatedAt": 1790000000000, "refreshSeconds": 30,
  "items": [ { "id": "iron_ingot", "name": "Iron Ingot", "material": "IRON_INGOT",
    "price": 2.40, "buy": 2.52, "sell": 2.28, "stock": 4200, "maxStock": 10000,
    "change24h": 0.90,
    "history":    [ { "t": 1790000000000, "p": 2.38,   "s": 4150 } ],
    "history7d":  [ { "t": 1790000000000, "p": 2.3125, "s": 4020 } ],
    "history30d": [ { "t": 1790000000000, "p": 2.1,    "s": 3900 } ],
    "department": "Materials" } ],
  "departments": [ "Blocks", "Materials", "Food", "Tools", "Combat", "Redstone", "Collectibles", "Misc" ] }
```

| Field | Meaning |
|---|---|
| `price` | The market price. `buy` / `sell` are what a player pays / is paid. Two decimals. |
| `stock` / `maxStock` | On the shelf now (`0` = sold out) / a full shelf (the item's `full_stock`). |
| `change24h` | A **percent** (`0.9` = +0.9 %) against the oldest snapshot inside the last 24 hours. |
| `history` | The newest 96 snapshots, **oldest first**: 48 hours at the shipped `market.price_history.interval_minutes: 30`. `t` epoch ms, `p` price then (two decimals), `s` stock then. |
| `history7d` | **New.** One point per hour, up to 168 (7 days), oldest first. Same point shape. |
| `history30d` | **New.** One point per six hours, up to 120 (30 days), oldest first. Same point shape. |
| `department` | **New in 0.38.8.** The Store / Market tab the item sits under in game: a name from `marketplace.departments`, colour codes stripped, from the same classifier the tabs use (so a `marketplace.category_overrides` entry moves it on the site too). After the history arrays and before the live market's fields (`usual`…). |
| `departments` | **New in 0.38.8.** Top level, after `items` (before `live`): the `marketplace.departments` names in tab order, colour codes stripped, blanks and repeats dropped. Every item's `department` is one of them. All configured names are listed, also one that holds no item right now (in game an empty tab is hidden) and a ninth or later one (in game it gets no tab). |

Everything that was in the feed before 0.32 is still there, in the same order and written
byte for byte the same (a test pins it against the old builder). About the two long arrays:

- **Buckets are epoch-aligned:** whole UTC hours for `history7d`, and 00:00 / 06:00 / 12:00 /
  18:00 UTC for `history30d`; the newest bucket is the one holding "now". Each point is the
  **latest snapshot in its bucket**, a real row with its own `t`, not an average. A bucket
  with no snapshot in it (the server was off) has no point.
- **`p` is rounded to 4 decimals** (trailing zeros dropped) to keep the JSON small.
- **An array with no points is left out** (the key is absent), so the site keeps that range
  switched off until there is data.
- **Built from the table that was already there.** The half-hourly snapshots have gone into
  `market_price_history` since Phase 2.5, so the arrays survive restarts as they are, and on
  a server that has been running they fill on the first refresh. No new table, no schema
  change. They are re-read after a new snapshot, at most every ten minutes, not on every refresh.
- **Pruning:** `market.price_history.keep_days` (30 shipped; `0` keeps everything) deletes
  snapshots older than that many days after each snapshot, at most **50,000 rows per
  snapshot tick**, so the first prune of a table that has grown for months finishes over a
  few ticks instead of stalling one. Below 30 the 30-day chart comes up short.
- **Upgrading trims old history.** Before 0.32 nothing was ever deleted. To keep everything,
  add `keep_days: 0` under `market.price_history` before the first start on 0.32; a missing
  key is filled in with 30.

### `/api/minis`

```json
{ "generatedAt": 1790000000000,
  "minis": [ { "id": "blue_amethyst", "name": "Blue Amethyst", "rarity": "COMMON",
    "category": "MISC", "series": "…", "cap": 50, "printed": 12, "soldOut": false,
    "skin": "https://textures.minecraft.net/texture/<hex>" },
             { "id": "turkey_mini_2026", "name": "Turkey Mini 2026", "rarity": "EPIC",
    "category": "HOLIDAY", "series": "Holiday Collection", "cap": 20, "printed": 3, "soldOut": false,
    "skin": "https://textures.minecraft.net/texture/<hex>",
    "eventOnly": true, "earnFrom": 1795327200000, "earnTo": 1796018399999 } ] }
```

| Field | Meaning |
|---|---|
| `id` | The Mini's id. One entry per Mini, in `minis:` config order. |
| `name`, `series` | With legacy colour codes stripped. |
| `rarity` | `COMMON`, `UNCOMMON`, `RARE`, `EPIC` or `LEGENDARY`. |
| `category` | Upper-case; `MISC` when blank. Categories beyond the shipped list are fine (the site adds them to its filter). |
| `cap` / `printed` | `cap` is `-1` for uncapped. `printed` is how many have been minted so far (`mini_counts.minted`). |
| `soldOut` | Capped and `printed >= cap`. |
| `skin` | The Mini's Base64 `texture` decoded to its `textures.SKIN.url`, forced to `https://`. Sent only when it is exactly `https://textures.minecraft.net/texture/<hex>` (the one shape the site accepts); missing or undecodable, the field is left out. |
| `eventOnly` | **New in 0.38.8.** Only on a holiday Mini (`event_only: true` in the catalog), and then always `true`: it is earned at its own event and never comes from a Card Pack, a Card, the Mini Printer, a crate or a wild drop. An ordinary Mini has no such key and is written byte for byte as before. |
| `earnFrom` / `earnTo` | **New in 0.38.8.** With `eventOnly`: the first and the last millisecond it can be earned, epoch ms. They are the first millisecond of its `earn_from` day and the last of its `earn_to` day **in `clock.time_zone`** (the example is 22 Nov 00:00 to 29 Nov 23:59:59.999 in America/Chicago), so format them in the server's zone (it is in `/api/arcade`'s `rules.freshSet.zone` while Fresh Courses is on), not the visitor's. Both are left out when a date is missing or they are back to front (such a Mini can't be earned at all). |

**No player data of any kind:** no owners, holders, provenance, UUIDs or balances. Counts only.

### `/api/arcade`

**New in 0.35.** What the site's Arcade page shows: every open game with the odds it publishes
(games of chance) or its record (skill games), today's pick, the Scratch Ticket's pot, the Prize
Counter, the Card Packs sold for tokens and the achievements. Each game writes its own entries
from the same engine it plays with, so the site's numbers are the game's numbers. The example
is the test's (`ArcadeFeedTest`), shortened where it says `…`; a server publishes its own.

```json
{ "generatedAt": 1790000000000,
  "games": [
    { "id": "scratch_ticket", "name": "Scratch Ticket", "kind": "chance", "stakes": [10],
      "rtp": 89.5, "rtpByStake": { "10": 89.5 },
      "paytable": [ { "stake": 10, "combo": "3 tokens", "pays": 3, "chance": 0.4, "oneIn": 3 },
                    "…",
                    { "stake": 10, "combo": "the jackpot", "pays": 137, "chance": 0.01, "oneIn": 100 } ] },
    { "id": "ore_slots", "name": "Ore Slots", "kind": "chance", "stakes": [1, 2, 5], "rtp": 89.7,
      "rtpByStake": { "1": 89.7, "2": 89.7, "5": 90.0 }, "dailyLimit": 50,
      "paytable": [ { "combo": "3 diamond", "pays": 40, "chance": 0.002421, "oneIn": 413 },
                    { "combo": "two the same", "pays": 2, "chance": 0.25, "oneIn": 4 } ] },
    { "id": "wheel", "name": "The Wheel", "kind": "chance", "stakes": [5, 10], "rtp": 89.5,
      "rtpByStake": { "5": 90.0, "10": 89.5 }, "dailyLimit": 30,
      "paytable": [ { "stake": 5, "combo": "17 tokens", "pays": 17, "spaces": 3, "of": 24 },
                    { "stake": 10, "combo": "your 10 back", "pays": 10, "spaces": 21, "of": 24 } ] },
    { "id": "twenty_one", "name": "Twenty-One", "kind": "chance", "stakes": [5], "rtp": 90.1,
      "rtpByStake": { "5": 90.1 }, "dailyLimit": 30,
      "rules": "Beat the Arcade's hand without going over 21.",
      "payouts": { "5": { "win": 9, "twentyOne": 11, "doubleWin": 19 } } },
    { "id": "higher_lower", "name": "Higher or Lower", "kind": "chance", "stakes": [10], "rtp": 90.5,
      "rtpByStake": { "10": 90.5 }, "dailyLimit": 30,
      "rules": "Guess higher or lower. Cash out any time.", "maxMultiplier": 8, "maxGuesses": 6 },
    { "id": "coin_flip", "name": "Coin Flip", "kind": "chance", "stakes": [5], "rtp": 90.0,
      "rtpByStake": { "5": 90.0 }, "dailyLimit": 5,
      "paytable": [ { "stake": 5, "combo": "win the flip", "pays": 9, "chance": 0.5, "oneIn": 2 } ] },
    { "id": "creeper_sweeper", "name": "Creeper Sweeper", "kind": "cabinet", "board": "normal",
      "unit": "ms", "lowerIsBetter": true, "best": 18400 },
    { "id": "river_run", "name": "River Run", "kind": "boat", "tier": "medium",
      "record": { "ms": 61234, "at": 1789990000000 } },
    { "id": "golf_meadow", "name": "Meadow Links", "kind": "golf", "holes": 9, "par": 27,
      "record": { "strokes": 24, "at": 1789980000000 } } ],
  "featured": { "game": "river_run", "until": 1790035200000 },
  "jackpots": [ { "game": "scratch_ticket", "tokens": 137 } ],
  "prizes": [ { "id": "night_vision", "name": "Night Vision", "category": "boosts", "cost": 6,
                "description": "See in the dark for 20 minutes." }, "…" ],
  "packs": [ { "id": "starter", "name": "Starter Pack", "cost": 50,
               "odds": { "COMMON": 62, "UNCOMMON": 28, "RARE": 9, "EPIC": 1 } } ],
  "achievements": [ { "id": "first_sale", "name": "Sell something to Crate",
                      "description": "Sell something to Crate", "tokens": 10 } ] }
```

| Field | Meaning |
|---|---|
| `games` | Every open game in catalog order, after the Scratch Ticket; the time trials and mini golf publish one entry per course. `kind` is `chance`, `cabinet`, `parkour`, `elytra`, `boat`, `dropper`, `golf` or `arena` (Falling Floors). An id is published once, so the site can key on `id` |
| `stakes` / `rtp` / `rtpByStake` | A game of chance's stakes, and what each gives back in percent: the engine's exact value **floored** to one decimal, the same number `/hcm arcade odds` gives admins. `rtp` is the lowest of them. A stake is published only with its RTP, and a game with no stake left is left out |
| `dailyLimit` | Plays per player per day (the Scratch Ticket has none) |
| `paytable` | What each result pays. `chance` has 4 significant digits and never reads `0`; `oneIn` is the number the game's screen shows. With `stake`, `pays` is tokens at that stake; without it (Ore Slots), `pays` is a multiple of the tokens put in. The Wheel counts `spaces` of `of` (24) instead of `chance`, one row per stake per prize, "your N back" and nothing included. A row without its odds is never published |
| `rules` | One plain line, where the game gives one |
| `payouts` | Twenty-One: per stake, what a `win` and a `twentyOne` pay back, plus a `doubleWin` when that stake offers a Double (no paytable) |
| `maxMultiplier` / `maxGuesses` | Higher or Lower: where a run cashes out by itself |
| `board` / `unit` / `lowerIsBetter` / `best` | A cabinet's published board, its unit (`ms`, `points`, `flips`, `apples` or `wins`) and the server record, `best` (absent until there is one) |
| `tier` / `record` | A course's tier (`easy`…) and record `{ms, at}`. Golf has `holes`, `par` and `record` `{strokes, at}`. `at` is epoch ms |
| `featured` | Today's pick (a game or course id) and `until`, the next local midnight. Only when that id is in `games`, or `trials` / `golf` when the owner pinned a whole world game: then every course of that kind (`parkour`/`elytra`/`boat`/`dropper`, or `golf`) is the pick, and it is published while at least one of them is in `games` |
| `jackpots` | The Scratch Ticket's pot now. Whenever it is there, `games` has the `scratch_ticket` entry too, so the site never shows a pot without its odds. Its `rtp` is the steady-state figure `/hcm arcade odds` prints for admins, floored to one decimal like every other RTP (the command rounds it, so the two can differ by 0.1) |
| `prizes` | The visible Prize Counter rows, without Trade In, Quest Reroll and the Rare Card. `category` is the counter's tab in lower case (`boosts`, `hunt`, `cosmetics`, `looks`, `perks`, `trophies`, `minis`, `keepers`; `looks` and `keepers` from 0.38); the +1 Home and the Arcade Trophy give their first price. Golf balls and Party Time are rows like the rest (0.38; there is no type field), and the Keepers are listed with their price while `arcade.keepers.on_sale` is true. A rented look's row is its first-buy price; how long it lasts is in its `description` ("Yours for 90 days.") |
| `packs` | Packs sold for tokens, with the rarity odds they roll with, as percents |
| `achievements` | Enabled achievements. `name` and `description` are both the one line the screen shows. One won by a game of chance (`jackpot`) is left out |

`generatedAt` always comes first. A section with nothing in it is left out rather than sent empty:
with the games off there are no game entries and no `featured`, and with `arcade.enabled: false`
the Scratch Ticket, `jackpots`, `prizes`, `packs` and `achievements` go too. A game whose feed
fails is switched off like any failing game, and whatever it wrote is dropped, never the feed.
Colour codes are stripped.

**No player data:** no UUIDs, balances, per-player limits, winners or names. A record is a score
or a time and a date. The one exception is **`web.dashboard.arcade_show_names`**, shipped
`false`: only while it is `true` does a record carry its `holder`, the name of whoever set it. It
is read on every refresh, so `/hcm reload` applies it. A game's extra keys that would name a
person or a balance, and any UUID-shaped text, are dropped at any depth.

**Leaderboards and Fresh Courses (0.35, final round).** Added fields, all optional, so a site that
ignores them is unaffected; every existing field is unchanged:

```json
{ "id": "snake", "name": "Snake", "kind": "cabinet", "board": "classic", "unit": "apples",
  "lowerIsBetter": false, "best": 31, "holder": "Sam",
  "top": [ { "rank": 1, "value": 31, "unit": "apples", "at": 1790100000000, "holder": "Sam" },
           { "rank": 1, "value": 31, "unit": "apples", "at": 1790200000000 },
           { "rank": 3, "value": 24, "unit": "apples", "at": 1790300000000 } ] }
{ "id": "fresh_parkour_hard", "name": "Hard Parkour", "kind": "parkour", "tier": "hard",
  "record": { "ms": 62300, "at": 1790100000000 },
  "daily": { "day": "2026-09-28", "nextAt": 1790604800000, "goldMs": 45000, "silverMs": 70000,
             "cadence": 7, "lastDay": "2026-10-04" },
  "fresh": { "code": "HARD-40", "seed": "3f2a9c01b7de", "from": 1790000000000, "to": 1790604800000,
             "cadenceDays": 7 },
  "top": [ { "rank": 1, "value": 62300, "unit": "ms", "at": 1790100000000 } ] }
{ "id": "fresh_classic_parkour", "…": "…", "classic": { "code": "HARD-40", "from": 1795000000000 } }
```

| Field | Meaning |
|---|---|
| `top` | On every entry with a board (a cabinet, a course, a golf course, a Fresh course, a Classic): its best `games.feed_top` (5) rows `{rank, value, unit, at, holder?}`, best first. Ties share a rank (1, 1, 3). `value` is in `unit` (`ms`, `strokes`, `points`, `flips`, `apples`, `wins`); `holder` only with `arcade_show_names: true`, and never a UUID. Absent for an empty board. `record` / `best` are unchanged |
| `daily.cadence` / `daily.lastDay` | A Fresh course's set: its length in days and its last day (`day` is its first). `nextAt` is absent on a Classic |
| `fresh` | A Fresh course's live set: its course code, short seed (12 hex), when it went up, when it changes (`to`, absent while pinned for good) and its cadence |
| `classic` | A Classics slot's entry: the recalled course's code and the recall's window (`to` absent for "forever") |
| `freshHistory` | Top-level, after `starChart`: every past (and the current) Fresh set, newest first, at most `games.fresh.feed_history` (26) per course: `{code, slot, name, kind, tier?, from, to?, seed, plays, record?: {ms or strokes, at, holder?}, kept?, classic?, top?}`. `to` is absent for a set up for good; `top` is its board's best 3 (fewer if `games.feed_top` is lower, none at 0; rows as above). Never a set that isn't up yet |
| `cup` | On a time-trial course's entry (never golf) while that course runs this week's **Weekly Cup** and it isn't paid out yet: `{entry, pool, entrants, endsAt}`, all whole numbers. `entry` is the tokens to enter (`games.cup.entry`), `pool` the pool now (every entry, plus `games.cup.server_topup` once 2 or more are in; the top-up is paid only if 2 or more set a Cup time), `entrants` a head count, `endsAt` when it is paid out (epoch ms: the quests' week start at 04:00). Never a player, a Cup time or a prize. Absent on a course without a Cup and with Time Trials closed; with `games.cup.enabled: false` (or a `games.cup` that can't be read) only a Cup that already has entrants is published, until it is paid out |
| `arena` entries | Falling Floors (`kind: "arena"`, id `falling_floors`, only while it is open): `{id, name, kind, shape?, top?}`. `shape` is this week's top floor (`disc`, `square`, `ring`, `plus` or `diamond`); `top` is this week's longest solo times (`unit: "ms"`, higher is better) |
| `events` | Top-level, after `freshHistory` and before `jackpots` (Race Night, EVENTS-DROPPER-SPEC §A.7): `next {id, name, joinAt, startsAt, course?: {id, name}, races, laps, entry: "free", prizes, finisherPrize, prizeNight, racers, maxRacers}` (`course` absent until `course: auto` has picked a track), `upcoming` (the start times after `next`, at most 4, 14 days ahead), `live {id, state: open\|racing\|break\|results, race, of, racers, standings?: [{rank, points, lap, laps, holder?}]}` (at most 8 rows; a finished night stays as `results` for 30 minutes), `recent` (the last 5 nights, newest first: `{id, at, course?, racers, state: done\|called_off, top?: [{rank, value, unit: "points", holder?}]}`, at most 8 rows each) and `season? {key, name, until, top?}` (this month's table; absent with `season: off`). `racers` is a count; no prize, UUID or balance is ever published. Absent while Race Night is off (it ships off), and empty parts are left out |

`holder` anywhere (a record, a cabinet's best, a `top` row, `freshHistory`) follows the one rule
above: only while `arcade_show_names` is `true`, and no name is even looked up while it is `false`.

**Rules, the Clubhouse and holidays (0.38.8).** Three more top-level keys, after `achievements`, and
one more field on the Ice Boat's `fresh`. All optional; every older field is where it was and is
written the same (the website's second handoff, `HCM-SITE-FEEDS-2.md`). The example is the shipped
config's:

```json
"rules": { "skillDailyCap": 60, "chanceDailyLimit": 100, "featuredBonus": 5,
           "cabinets": { "creeper_sweeper": { "milestone": 5, "daily": 5, "dailyCap": 15 },
                         "connect_four":    { "daily": 5, "dailyCap": 5 }, "…": "…" },
           "trials": { "firstFinish": { "easy": 10, "medium": 15, "hard": 25, "extreme": 50 }, "dailyCap": 40 },
           "golf": { "firstFinish": 15, "parOrBetter": 5, "holeInOne": 3, "dailyCap": 50 },
           "cup": { "entry": 10 },
           "freshSet": { "everyDays": 7, "at": "Mon 04:00", "zone": "America/Chicago" },
           "restarts": [ "04:00", "16:00" ] },
"clubhouse": { "open": true },
"holidays": [ { "id": "thanksgiving_2026", "name": "Thanksgiving",
                "from": 1795327200000, "to": 1796104799999 } ]
```

| Field | Meaning |
|---|---|
| `rules` | The reward amounts and caps the site prints, each written from the settings the games pay by, so a change in `config.yml` reaches the site at the next refresh after `/hcm reload`. Whole numbers of tokens. **What is switched off is left out:** a number that is 0, the part of a game that is closed, and the whole object while the games are off. Always in the order shown |
| `rules.skillDailyCap` / `chanceDailyLimit` / `featuredBonus` | `games.skill_daily_cap` (all skill games together, a player a day), `games.chance_daily_tokens` (the most a player can put into all games of chance a day; absent at 0 = no limit) and `games.featured_bonus` (Today's pick) |
| `rules.cabinets` | One object per open cabinet, by its `games[]` id: `milestone` (tokens for each medal, once ever), `daily` (the daily challenge) and `dailyCap` (the most that game pays a player a day). **Per cabinet, not one object, because they don't pay alike:** the six solo cabinets ship 5 / 5 / 15, Connect Four and Tic-Tac-Toe have no medals and ship `daily` 5, `dailyCap` 5 |
| `rules.trials` | `firstFinish` by tier (`games.trials.first_clear`: a hand-built course's first finish, once ever, not counted toward a cap) and `dailyCap` (`games.trials.daily_cap`). A Fresh course's first-finish tokens are `games.fresh.rewards` and are not in the feed |
| `rules.golf` | `firstFinish` (`first_clear`), `parOrBetter` (`par_reward`, once per course per day), `holeInOne` (`hole_in_one_reward`, once per hole per day) and `dailyCap` |
| `rules.cup` | `entry`: `games.cup.entry`, the tokens to enter one course's Weekly Cup. Absent while `games.cup.enabled` is false or Time Trials is closed (a Cup already running still shows its own `cup.entry` on its course) |
| `rules.freshSet` | When a new set of Fresh Courses goes up: `everyDays` (`games.fresh.cadence` in days), `at` (`"Mon 04:00"`: the weekday and `rebuild_at` when the cadence is whole weeks, else the time alone, `"04:00"`) and `zone` (`clock.time_zone`). Only while Fresh Courses is running. The exact next change is still each course's `daily.nextAt` |
| `rules.restarts` | `games.restart_times`, sorted, `"HH:mm"` in `clock.time_zone`; absent when the list is empty |
| `clubhouse` | `{"open": true}` only while the Clubhouse's room is there and takes visitors (the games on, `games.clubhouse.enabled`, the room built and checked). Absent otherwise. Never a head count |
| `fresh.track` | On the Ice Boat's entry (`fresh_boat`) while it is a Mountain Run v2: `"Winding Road"` or `"Slalom"`, this set's track, after `cadenceDays`. Absent on every other course |
| `holidays` | The holiday windows (`arcade.holiday_shows`) running today or starting within 14 days, soonest first: `{id, name, from, to}`. `id` is the window's id and the year this one starts in (`new_year_2026` runs over 1 Jan 2027); `from` / `to` are the first millisecond of its first day and the last of its last, in `clock.time_zone`. Names and dates only. Absent with `arcade.holiday_shows.enabled: false`, with `arcade.enabled: false`, and when none is near. These are the calendar's holidays (the ones the firework shows dress up for); a dated event such as the Harvest Basket can start earlier and is not listed |

### The feed token

- **`web.dashboard.feed_token`**, blank by default. Blank is how it always worked: anyone
  who can reach the port can read the feeds. Set it (long, random, in quotes, **plain ASCII**:
  letters, digits and punctuation, e.g. `openssl rand -hex 32`) and put the same value in
  WordPress: Settings → LilahCraft → **Feed token**. `/hcm reload` applies it. A token with
  accented letters or symbols like € logs a warning at start: the dashboard page can't send it.
- **When it's set,** every `/api/*` feed goes through one gate that wants
  `Authorization: Bearer <token>`. Anything else gets **`401`** with `WWW-Authenticate: Bearer`,
  `Cache-Control: no-store` and the body `{"error":"unauthorized"}`.
- **Constant-time:** the gate (`FeedAuth`) keeps only the token's SHA-256 and compares digests with
  `MessageDigest.isEqual`, so the check takes the same time for every wrong guess and doesn't
  leak the length. The token is never logged or echoed; the startup line only says whether a
  token is on.

**Keeping the dashboard page working.** The page fetches `/api/market` (and, while the live
market runs, `/api/news`) from the browser, which has no token. Of the handoff's two options
this takes **"the page gets its data another way"**: the page asks for the token itself.
The LAN option is there too, but **off by default**:

- **The page asks for the token.** When a feed answers 401, the page forgets any token
  it had, stops refreshing and shows a password box with one line: "This dashboard needs the
  feed token (web.dashboard.feed_token in config.yml)." **Unlock** keeps the token in that
  browser (`localStorage`, key `hcmFeedToken`; when storage is blocked, only until the page
  is reloaded), sends it as `Authorization: Bearer …` from then on, and never shows it. So
  with a token set, each browser asks once.
- **`web.dashboard.lan_skips_token: false`** (the default). Set it `true` and a request from
  this PC or the home network skips the token: loopback, the private ranges (10.x,
  172.16–31.x, 192.168.x), link-local (169.254.x, `fe80::`) and IPv6 unique-local (`fc00::/7`); an IPv4
  address wrapped in IPv6 (`::ffff:192.168.1.5`) counts as that IPv4 address. Everything else
  needs the token, including CGNAT/Tailscale addresses (100.64.x to 100.127.x).
- **A proxied request never counts as local,** whatever address it arrives from. If any of
  `Forwarded`, `X-Forwarded-For`, `X-Forwarded-Host`, `X-Forwarded-Proto`, `X-Real-IP`,
  `CF-Connecting-IP`, `True-Client-IP`, `X-Client-IP`, `Fastly-Client-IP` or
  `X-Cluster-Client-IP` is present (any capitalisation), the token is required. A reverse
  proxy on this PC that adds one of them can't turn internet traffic into LAN traffic.

> **Why the LAN switch ships off: tunnels.** config.yml's own advice for reaching the port from
> outside is a Playit tunnel, and a Playit agent on this PC, like `ssh -R`, WireGuard, frp or
> cloudflared, delivers internet traffic from `127.0.0.1` or a LAN address without a forwarding
> header. With `lan_skips_token: true` behind one of those, the internet gets in **without the
> token**. Turn it on only when every outside request reaches the port from a public address
> (say, a VPS proxying to your router's forwarded port) or through a proxy that adds
> `X-Forwarded-For`.

### gzip

Every `/api/*` feed is gzipped (`Content-Encoding: gzip`) when the request's
`Accept-Encoding` allows `gzip` (or `x-gzip`, or `*`) with a q above 0. The compressed copy is
made the first time a client asks for it after each rebuild, then reused until the next one.
Every 200 from a feed sends `Vary: Accept-Encoding`,
`Content-Type: application/json; charset=utf-8` and `Cache-Control: no-store` (the 401 above
carries the last two). A `HEAD` request gets the same headers with no body. It matters
here: each item can carry up to 96 + 168 + 120 history points.

### Exposing the feeds (on the VPS)

Only the WordPress server needs the feeds. Put the port behind https on the VPS (a reverse
proxy or a tunnel to this PC's dashboard port, ideally allowing only the web host) and set
the token. Then in WordPress, Settings → LilahCraft: Market feed URL `https://…/api/market`,
Minis feed URL `https://…/api/minis`, and the same Feed token. Read the warning above before
choosing a tunnel.

Not built yet: part 4 of the handoff (a volume `v` on each history point with `volume24h`,
and `GET /api/trades`). Its exact shape gets agreed with the theme first.

**Verify** on the server PC (port 8080 as shipped; replace `<token>` with yours. On Windows,
type `curl.exe` so PowerShell doesn't substitute its own `curl`):

```bash
# 1. No token configured: every Mini in the shape above, and nothing in it names a player.
curl http://127.0.0.1:8080/api/minis

# 2. Token configured (web.dashboard.feed_token, then /hcm reload).
curl -i http://127.0.0.1:8080/api/minis
#    -> HTTP/1.1 401, WWW-Authenticate: Bearer, {"error":"unauthorized"}
curl -i -H "Authorization: Bearer <token>" http://127.0.0.1:8080/api/minis
curl -i -H "Authorization: Bearer <token>" http://127.0.0.1:8080/api/market
#    -> both HTTP/1.1 200
#    The dashboard page, http://127.0.0.1:8080/, asks for the token once, then shows its data.
#    (With lan_skips_token: true, the first request answers 200 from this PC; add
#    -H "X-Forwarded-For: 203.0.113.7" to make it look proxied and get the 401.)

# 3. history7d / history30d are there, and still there after a restart.
curl http://127.0.0.1:8080/api/market

# gzip: the response headers include Content-Encoding: gzip and Vary: Accept-Encoding.
#    (On Windows, write -o NUL in place of -o /dev/null. With a token set, add the
#    Authorization header to this and to step 3.)
curl -s -D - -o /dev/null -H "Accept-Encoding: gzip" http://127.0.0.1:8080/api/market
```

On lilahcraft.com, with the URLs and token in Settings → LilahCraft: Market and Minis show
live data (no "Sample data" label), the settings page says the last fetch worked, and the
Market page's 7D and 30D ranges turn on once `history7d` / `history30d` have points, with no
theme change.

---

## Live market (0.33)

Crate's prices now **move a little on their own**, so there is something to watch and a
reason to check back. Stock never moves by itself. The live market takes the price the stock
curve gives, the **usual price**, and multiplies it by a small **mood** for each item:

```
price = usual price × mood        (then kept inside the item's floor..ceiling)
```

- **The mood is locked in code to 0.75×–1.25×**, so no price is ever more than 25% from its
  usual price, whatever config.yml says. config.yml can make the market calmer, never wilder:
  a value past a code limit is clamped with a warning naming the key. Narrowing
  `max_up_percent` or `max_down_percent` narrows both sides, and `drift.half_life_hours` is at
  least 24.
- **The live market never changes stock and never changes the usual price.** Only players'
  trades (and `/hcm market setstock` / `resetstock`) move those, exactly as before.
- **An item with no stock is never moved by the mood.** It sits at its usual price: exactly
  its ceiling for gold and diamond on day one or after `setstock`, a hair under it after
  players buy it out (iron: $39.99 of $40.00). Buying the last unit on the shelf never gets
  the mood's discount, so selling one into an empty item and buying it straight back never
  pays.
- **`market.sim.enabled: false` puts every price back exactly as it was in 0.32**, down to the
  last cent of every order total and feed. Screens, displays, placeholders and the dashboard
  page go back to 0.32's too (a `@news` board bound earlier just reads "The Crate Market is
  calm today.").
- The maths is in DESIGN §3.1 "The live market (0.33)", and the bounds are in DESIGN §11 #11.

### How big the swings are: Tight

The owner chose the **Tight** swing size. These are the shipped numbers, with the hard limit
the code puts on each:

| Layer | What it does (shipped) | Hard limit in code |
|---|---|---|
| Drift | A quiet wander: about **1% a day** on cheap staples, **2% a day** on dearer items (√(floor × ceiling) ≥ $10). Half of any wander fades in 66 hours | ±8%, and never faster than about 3% a day (half-life at least 24 hours) |
| HOT / DEAL | +8–15% (HOT) or −8–15% (DEAL) for 30–54 hours, about one of each a week. The item then rests for 7 days | 15% |
| NEWS FLASH | A sudden 15–25% jump UP or DOWN, half gone in 6 hours and gone after 30. About 5 a week, at most 2 a day | 25% |
| Seasons + real world | Small calendar nudges (Harvest Time: wheat −4% until Oct 31) and real commodity prices (off by default) | 4.5% together, and never more than 45% of the spread |
| The whole mood | Everything above added up | **0.75×–1.25×**, always the same both ways |

On a model of these exact rules (3 seeds × 90 days, the shipped catalog, someone online most
evenings), there were 0.71–0.78 news flashes a day, all landing while someone was online. HOT
and DEAL each started 1.17–1.24 times a week. The mood ranged from 0.766 to 1.231 and averaged
0.996–1.001. From drift alone, staples stayed within ±3% of usual on 94–97% of days. With a
large catalog, most items are quiet most days.

### What players see

- **Badges** on the Store and Sell to Crate tiles, on signs, holograms and TVs:
  - **★ HOT**: Crate pays more, sell now. The tile gets an enchant glint.
  - **✦ DEAL**: cheaper in the store, "Limit N a day". The tile gets an enchant glint.
  - **▲** / **▼**: shown after a news flash.
  - **» WANTED**: on the Sell screen, for an item Crate has none of.

  A tile also says "Usually $X" when its price is 3% or more away from usual.
- **NEWS FLASH:**
  - three chat lines: a happy headline, then what Crate pays or charges, before → after;
  - a title across the screen, the action bar, a bell, and sparkles at that item's signs,
    holograms and TVs.

  The price moves the moment it is announced, never before.
- **HOT and DEAL** are announced once they are at full strength. A "Last call!" line comes
  about 3 hours before they start cooling, and one quiet line when they end. The % a HOT or
  DEAL announces is its price against the usual price at that moment, the same % its tile
  shows. Seasons and real-world moves get a line of their own: a season only if one of its
  nudges still applies, a real-world move only if it moved Crate's price by a whole percent or
  more. The very first time, everyone gets "The Crate Market is LIVE!".
- **Never spammy:** at most one market announcement at a time, 20 minutes apart, 6 a day, and
  only 07:00–21:00 local time. A news flash that comes due while nobody is on waits until
  someone has been online a few minutes. If nobody comes on before 21:00, it moves to the next
  morning. Time the server is off doesn't count as waiting: a flash that came due then is due
  again once it is back up.
- **"While you were away"** a few seconds after joining: the newest 3 things from the last 48
  hours that are newer than the last news you heard (a HOT or DEAL counts from when it reached
  full strength, even if it started quietly before), and a "Right now" line with what is HOT
  or on sale and how long it has left. It comes at most once per 10 minutes: not within 10
  minutes of your last catch-up or of the last announcement you heard (a "Last call!" or
  ending line doesn't count). On the first join after the upgrade, only the "Right now" line
  shows, so nobody is flooded with old news.
- **Market News:** the bell in the Sell to Crate screen (slot 50) opens a screen with:
  - what is going on right now;
  - the 9 newest stories (click an UP or HOT one to sell some, a DOWN or DEAL one to order
    some). Each shows what Crate pays (UP, HOT) or charges (DOWN, DEAL), before → after, as
    the chat flash did; WANTED and season stories show no prices;
  - a switch that turns news in your chat off.

  `/hcm market news` prints the same in chat, and `/hcm market news off|on` mutes it. Muted
  players get no chat, title, sound or catch-up.
- **Sort by "Hot & Deals"** in the Store and on the Sell screen, only while the live market
  runs. A saved or default HOT sort (`menus.store.default_sort: HOT`) shows as Name A–Z while
  it is off.
- **The Market News board:** bind a hologram or TV to `@news` (`/hcm display tv @news`, or the
  bell in slot 0 of the picker) to show the newest headline and what is HOT or on sale. It is
  offered only while the live market runs (the picker, `/hcm display tv @news` and tab
  completion). With it off, `@news` is refused as an unknown commodity, as in 0.32, and boards
  bound earlier stay and read "The Crate Market is calm today." Catalog ids starting with `@`
  are reserved and are skipped at load with a warning, even with the live market off; the
  admin GUI never makes one.
- **PlaceholderAPI:**
  - `%hcm_news%`, `%hcm_news_age%`, `%hcm_hot_list%`, `%hcm_deal_list%` and `%hcm_season%`;
  - per item: `%hcm_status_<item>%`, `%hcm_badge_<item>%`, `%hcm_usual_<item>%`,
    `%hcm_mood_<item>%` and `%hcm_endsin_<item>%`.

  These are answered only while the live market runs; with it off or paused PlaceholderAPI
  leaves them as typed, as in 0.32. `%hcm_price_<item>%` and `%hcm_trend_<item>%` include the
  mood.
- **"Prices just moved! Take another look."** If a price jumps while a Sell quantity or
  checkout screen is open, confirming is refused once and the new price is shown. Nobody pays
  a price they did not see.
- **Headlines** are short, happy and about people *wanting* things ("The villagers are having
  a party and need Wheat!"). They never claim Crate's shelf changed, because it didn't.
  Headlines you write under `market.sim.headlines` are checked at load and skipped with a
  warning if one:
  - is too long,
  - uses a banned word or one of its forms (war, fire, crash, crashed, fighting, stolen, …), or
  - talks about the shelf (stock, restock, sold out, sold-out, …).

  A list left empty falls back to the shipped one.

### Event limits apply to everyone, ops included

- While an item is **HOT** or **UP**, each player can sell at most its daily sell cap
  (`max_daily_sell`, or 2% of `full_stock` when unset). For an item with a `max_daily_sell`,
  normal players already had that cap and it now also binds anyone with
  `hcm.market.limit.bypass`; for an item without one, 2% of `full_stock` applies to everyone
  while it is HOT or UP. (`hot.sell_limit: false` turns this off, for HOT and UP alike.)
- While an item is on a **DEAL** or **DOWN**, each player can order at most half its daily buy
  cap (`buy_limit_share: 0.5`). That is 40 Iron Ingots or 160 Oak Logs a day, bypass or not.
  Once the DEAL or DOWN is showing its badge, the refusal says "Sale limit: you can buy … a
  day while it's on sale." (and a HOT or UP's says "Crate buys up to … a day while the price
  is up.").
- The limit shows on the tiles ("Limit N a day", "Up to N a day") only while the event's badge
  shows. During a HOT or DEAL's silent ramp, and in an UP or DOWN's tail after its badge has
  gone, the limit still applies but nothing names it: the refusal is the ordinary daily-limit
  message, so it never gives away an event that has not been announced.
- The usual daily money limits and per-item caps still apply, at the moved price. A Courier
  trade run sells at the moved price and under the same caps.

### Playing as op: the must-do

Every op gets `hcm.market.limit.bypass` through `hcm.admin`, and that skips **every** normal
daily cap. The event limits above still bind you. The quiet drift and the seasons, though
(at most 12.5% together), would apply to as much as you care to sell. To trade under every cap
like everyone else, switch the bypass off on your own account:

```
lp user <name> permission set hcm.market.limit.bypass false
```

You keep every other admin command. While anyone online holds the bypass,
`/hcm market sim status` says so. To give it back:
`lp user <name> permission unset hcm.market.limit.bypass`.

### How to un-stick a price

Two different things can look stuck.

- **The usual price.** It moves only when somebody trades. Inertia glides it toward the stock
  curve one traded unit at a time, and the live market never touches it. Moving it on a timer
  would change prices without stock changing, which is exactly what the live market must not
  do. To snap one item's usual price onto its curve without changing its stock, set its stock
  to what it already is:
  1. `/hcm market price <item>` shows the stock.
  2. `/hcm market setstock <item> <that same number>` snaps the price.

  The reply shows the new mid price, with the usual price beside it when the mood has moved it.
- **The mood.**
  - `/hcm market sim stop <item>` fades that item's HOT, DEAL or news out over an hour.
  - `/hcm market sim reset <item>` puts its drift back to 0 and ends its events at once.
    `reset all` asks you to confirm.
  - `/hcm market sim pause` turns the whole live market off, with every price back to usual,
    until `/hcm market sim resume`. It stays paused across restarts.
  - To keep an item still for good, set `sim: false` on its catalog row. To turn the whole
    thing off, set `market.sim.enabled: false`.

### Owner knobs

Everything is under `market.sim` in config.yml and reloads with `/hcm reload`. The code limits
above clamp anything written here.

| You want | Change |
|---|---|
| The live market off | `enabled: false` under `market.sim`, or `/hcm market sim pause` without touching config. A bare `market.sim: false` (or `off`/`no`) also works: the next start or `/hcm reload` rewrites it as `market.sim.enabled: false` and fills in the rest of the section, still off. The switch fails safe: a value that is not true or false (`enabled: 0`, `enabled: disabled`, a typo) turns the live market off, with a warning naming the key |
| HOT and DEAL more or less often | `hot.gap_hours` / `deal.gap_hours` (`[48, 120]`) |
| News more or less often | `news.gap_hours` (10) plus `news.extra_hours` (14), and `news.max_per_day` (2) |
| Calmer prices | Lower `drift.calm_percent` / `drift.lively_percent`, `hot.percent` / `deal.percent`, `news.percent`, or `max_up_percent` / `max_down_percent` (the narrower of the two is used both ways, with a warning when they differ). A longer `drift.half_life_hours` makes the drift slower; it is at least 24. A `calm_percent` or `lively_percent` that would move prices faster than the shipped liveliest at that half-life is held back, with a warning giving the size it is held to |
| Different announcement hours | `news.hours: "07:00-21:00"` (local, `clock.time_zone`) |
| Fewer effects | `announce.title`, `action_bar`, `particles`, `chat`, `endings`, `intro`, `catch_up` |
| Flashes that don't wait for players | `news.wait_for_players: false` |
| One item left alone, or tuned | On its `market.catalog` row: `sim: false` (never moves), `volatility` (0 = no drift, at most 1.5), `sim_weight` (0 = never picked for HOT, DEAL or news), `news_name: "Diamonds"` (the name headlines use, at most 24 characters) |
| Your own headlines | `headlines.up/down/hot/deal/wanted`, `real_up`, `real_down`. `{item}` is the plural name, `{Name}` the singular, `{real}` the real-world thing |
| Your own seasons | `seasons.list`: id, name, `from`/`to` as local `MM-DD` (inclusive, may wrap the year), percent per item id or `"*"`, and a headline. With no usable name, players see the id as words (`harvest_time` → Harvest Time). `seasons.enabled` turns them off |
| Different sounds | `announce.sound_*`. Keep them namespaced (`minecraft:block.note_block.bell`). A plain `BLOCK_NOTE_BLOCK_BELL` would turn into the XP-orb sound, so the plugin swaps it for the shipped sound with a warning |

The pace is two numbers: `gap_hours` for HOT and DEAL, and `gap_hours` plus `extra_hours` for
news.

### Commands

| Command | Who | What |
|---|---|---|
| `/hcm market news` | everyone | Right now (HOT and DEAL with time left, and the season), then the last 8 headlines from 7 days, with ages |
| `/hcm market news on\|off` | everyone | Market news in your own chat |
| `/hcm market price <item>` | everyone | Now also the usual price, the mood and any badge |
| `/hcm market news <item> <up\|down\|wanted> [percent] [quiet]` | `hcm.market.sim` | A news flash now, sized 10–25% (default: a roll in `news.percent`). Skips the schedule, cooldowns, hours, waiting and daily caps, but still respects the limits and the item's headroom, and is refused if that leaves under 5%. `wanted` is only for an item with no stock. `quiet` leaves out chat, title, action bar, sound and particles |
| `/hcm market sim status [item]` | `hcm.market.sim` | What the live market is doing. With an item: its drift, event, season, multiplier and headroom |
| `/hcm market sim hot\|deal <item> [percent] [hours]` | `hcm.market.sim` | A HOT or DEAL at full strength now, announced (at most 15%; `12` or `12%` is the size, `24h` the hours). Refused if the item already has an event |
| `/hcm market sim stop <item\|all>` | `hcm.market.sim` | End events with a 1-hour fade |
| `/hcm market sim reset <item\|all>` | `hcm.market.sim` | Drift back to 0 and events ended now. `all` asks you to confirm within 10 s |
| `/hcm market sim pause\|resume` | `hcm.market.sim` | Pause = the same as `enabled: false`, kept across restarts. Resume = the same as turning it back on (drift from 0, fresh schedule) |
| `/hcm market sim preview <item> [days]` | `hcm.market.sim` | One possible future (7 days by default) as a sparkline with its low and high. Changes nothing |
| `/hcm market sim audit [days]` | `hcm.market.sim` | What the live market paid out or saved players, per item, from the ledger. Only trades made at a moved price count |
| `/hcm market sim real status\|test <symbol>\|fetch` | `hcm.market.sim` | Real-world prices; see the checklist below |

Forced events are logged with who forced them and show `source: "admin"` in `/api/news`.

### Feeds

The feed token, gzip and refresh all work as in [Website feeds (0.32)](#website-feeds-032).
**Nothing new is written while the live market is off or paused:** `/api/market` is then
byte for byte what 0.32 wrote. A HOT or DEAL that is still quietly rising is never in either
feed until it has been announced in game.

`/api/market`: each sim-enabled item gains these fields after its history arrays:

| Field | Meaning |
|---|---|
| `usual` | The usual price, before the mood. `price`, `buy` and `sell` include the mood |
| `moodPct` | How far `price` is from `usual`, in percent (`11.70` = +11.7%) |
| `status` / `statusEndsAt` | `hot`, `deal`, `up`, `down` or `wanted` while a badge shows / when it ends, in epoch ms (none for `wanted`) |
| `events` | Up to 20 marks from the last 30 days, oldest first, for chart markers: `t`, `kind` (`hot`, `deal`, `up`, `down` or `real`), `pct` |

At the top level, after `items`, it gains:
- `"live": true`;
- `hot` and `deals`, as item ids;
- `season` (`id`, `name`, `endsAt`), left out when there is none;
- `news`, the 5 newest rows, shaped like `/api/news`.

```json
{ "id": "iron_ingot", "name": "Iron Ingot", "…": "…", "history30d": [ … ],
  "usual": 22.49, "moodPct": 11.70, "status": "hot", "statusEndsAt": 1790190000000,
  "events": [ { "t": 1789500000000, "kind": "down", "pct": -18.00 },
              { "t": 1789950000000, "kind": "hot",  "pct": 11.70 } ] }
```

`GET /api/news` (new):

```json
{ "generatedAt": 1790000000000, "live": true,
  "season": { "id": "harvest_time", "name": "Harvest Time", "endsAt": 1793509200000 },
  "active": [ { "item": "iron_ingot", "name": "Iron Ingot", "kind": "hot", "pct": 11.70,
                "startedAt": 1789950000000, "endsAt": 1790190000000 } ],
  "news": [ { "id": 57, "t": 1789999000000, "kind": "up", "item": "wheat", "name": "Wheat",
              "dir": 1, "pct": 22.00, "before": 3.46, "after": 4.22,
              "headline": "The villagers are having a party and need Wheat!",
              "line": "Wheat is going UP! Crate pays $3.29 → $4.01 (+22%) Sell now!",
              "source": "sim", "active": true } ] }
```

| Field | Meaning |
|---|---|
| `news` | Up to 50 rows from the last 7 days, newest first |
| `t` | When it became news. For a HOT or DEAL, that is when it reached full strength and was announced |
| `kind` | `up`, `down`, `hot`, `deal`, `wanted`, `season` or `real` |
| `dir` / `pct` | `1`, `-1` or `0` / the signed percent. For a `real` row it is how far Crate's price moved: `0` (and `dir` `0`) when the real-world move did not move it, for a sold-out item or one already at its limit |
| `before` / `after` | The price before and after, when both are known |
| `headline` / `line` | Plain text, colour codes stripped |
| `source` | `sim`, `admin`, `calendar` or `real` |
| `active` | Still running |
| `season.endsAt` | Local midnight after the season's last day |

`active` at the top level lists every running HOT, DEAL, UP and DOWN. With the live market off
or paused, the whole reply is `{"generatedAt":…,"live":false,"active":[],"news":[]}`. The
dashboard page shows a news ticker, badge pills with "ends in", "Usually $X" when the mood is
3% or more, chart event markers and a 48H/7D/30D toggle, all only while the live market runs.
With it off or paused the page is 0.32's: 48-hour charts, no toggle and no `/api/news`
requests. The LilahCraft site ignores all of this until a theme release shows it.

### Real-world prices: checklist

They ship **off**. A real commodity's daily close nudges the matching item a little, once a
trading day. Only the number comes from outside; the headline is always one of ours.

1. **The game server needs outbound HTTPS.**
2. **Test first; this writes nothing.** `/hcm market sim real test gc.f` fetches from Stooq,
   prints the closes and shows what would apply. If Stooq refuses or has no data, set
   `real_world.provider: yahoo`, `/hcm reload`, and try `/hcm market sim real test GC=F`.
3. **Check the symbol rows** under `real_world.symbols`:
   - gold: `gc.f` / `GC=F`;
   - wheat: `zw.f` / `ZW=F`;
   - iron ingot: copper, `hg.f` / `HG=F`, since there is no free daily iron-ore quote;
   - lumber for oak_log is not a row: Yahoo's `LBR=F` is unverified (there is no Stooq
     symbol), so set `provider: yahoo`, test it with `/hcm market sim real test LBR=F`, then
     add the row yourself (the comment above `symbols:` shows it).

   A symbol set to `""` is off.
4. **Turn it on:** `real_world.enabled: true`, then `/hcm reload`.
5. **Fetch now:** `/hcm market sim real fetch` fetches at once, and the move is applied at the
   next tick. Each trading day is applied only once per symbol, so repeating it is safe. A
   day counts as applied only once its move is in the market: one fetched but not applied yet
   (a restart, a pause, `real_world` switched off) is applied when the market next runs.
6. **Check it:** `/hcm market sim real status` shows the last fetch time and the last error.
7. **What to expect:**
   - It fetches on weekdays at `fetch_time` (17:30 local), after the US commodity markets close.
   - A real +1% day is +2% here (`gain`), never more than `max_percent` (4%). The code allows
     4.5% at most, and seasons and real prices together also stay within 4.5%.
   - A "move" over 8% is treated as bad data and skipped.
   - A move of 2% or more gets a news line, at most one per fetch: the biggest one that moved
     Crate's price by a whole percent or more. A sold-out item, or one whose seasons and real
     moves are already at the limit, is never the headline.
   - The nudge halves every 24 hours and is gone after 96.
   - If the source is down, it retries every 60 minutes, up to 3 times a day, with one warning
     per symbol per day. The market carries on without it.
8. **The rules:**
   - The URL must be `https://`, and a custom `url` must contain `{symbol}`.
   - An unknown `provider` or a non-https `url` turns `real_world` off with a warning.

### Verify in game

1. `/hcm market sim status` shows the ticks advancing ("last just now", or "last 2m ago" to
   "last 4m ago") and, from Sep 15 to Oct 31, `Harvest Time (wheat -4%)`.
2. `/hcm market news wheat up`:
   - a title, a bell and sparkles at any Wheat TV;
   - the price moves at once, and the Store and Sell tiles show ▲;
   - a Sell quantity screen left open from before refuses once with "Prices just moved!".
3. `/hcm market sim hot oak_log 20h` (20 hours):
   - the badge and glint appear, and the Sell tile says "Up to 160 a day";
   - as an op, selling past 160 Oak Logs that day is refused.

   If oak already has an event, `/hcm market sim reset oak_log` first.
4. `/hcm market sim deal iron_ingot`: the order limit is 40 a day, for an op too.
5. Wait 10 minutes after your last join and after the last announcement you heard (step 4's),
   then log out and back in: the "Right now" line lists the oak HOT and the iron DEAL with
   their time left. News from while you were out is listed above it under "While you were
   away"; what you already heard live is not repeated.
6. `curl -H "Authorization: Bearer <token>" http://127.0.0.1:8080/api/news` returns the events
   (leave out the header if no feed token is set).
7. `/hcm market sim audit` shows the sell bonus and the buy discount.
8. Set `market.sim.enabled: false` and run `/hcm reload`:
   - every price equals its usual price and the badges go;
   - `/api/market` drops the new fields, and `/api/news` says `"live":false`;
   - the Hot & Deals sort, the Market News button and `@news` in the display picker are gone,
     the new placeholders stay as typed, and the dashboard page shows 48-hour charts with no
     toggle.

## Sound Mufflers

A **Sound Muffler** is a block that hushes the sounds you choose near it. It is the answer to
the chicken farm under the bedroom, the villager trading hall and the dispenser clock that
never stops clicking.

- **Craft:** eight wool (any colour) around a note block. Admins: `/hcm give muffler [player]`.
- **Place it and its menu opens.** Right-click it any time after to change things.
- **It hushes sounds MADE inside its box:** every block within its range, in each direction
  (range 8 = a 17×17×17 box around the muffler). They are hushed for everyone who would hear
  them, wherever they stand, so a muffler by the farm quiets the farm from the house too.
- **Break it and the item remembers its settings**, so moving a muffler is pick up, put
  down, done. A muffler that was never changed drops a plain one that stacks.
- **Anyone can look** at a muffler's menu. **Only its owner** (or an admin) can change it.
- It works in **every world**. It is not part of the economy, so it skips the economy-world
  check the other HomeCraft blocks have.

### The menu

| Tile | What it does |
|---|---|
| **Muffler: ON / OFF** | Switch it off without losing your choices |
| **Range** | Left-click bigger, right-click smaller: 1, 2, 3, 4, 6, 8, 10, 12, 16… up to `max_radius` |
| **Quieter = 25% volume** | How loud "Quieter" still plays: 50%, 25% or 10% |
| **Show the area** | Outlines the box in the air for 10 seconds |
| **Heard nearby** | Every sound made in the box in the last 10 minutes, newest first. The quick way to find the noise: stand by the farm, open this, click the culprit |
| **Find a sound** | Type part of a name (`chicken`, `piston`, `zombie door`) and pick from every sound in the game |
| **Single sounds** | The sounds picked one at a time |
| **The 33 group buttons** | Normal → Quieter → Silent (right-click steps back): farm animals, pets, villagers, golems, every kind of monster, other players, footsteps, fishing, pistons, dispensers, doors and gates, buttons and levers, note blocks, bells, chests, workstations, beacons. **Minecarts** is Normal ↔ Silent only (see below) |
| **Clear every choice** | Back to hushing nothing (asks first) |

A single sound steps **Quieter → Silent → Always play → not picked** (a minecart's or bee's
own loops skip Quieter: see below). A single pick beats its
group, so you can make Villagers Silent and set their trading sound to **Always play**. Where
two mufflers overlap, the stronger choice wins: Silent beats Quieter, two Quieters give the
quieter volume, and a neighbour's "Always play" can't undo your Silent.

### Minecarts rolling and bees buzzing

The rumble of a rolling minecart (hopper carts under a chicken farm, say) and the buzz of a
flying bee are started by each player's own game, so no sound packet carries them. What every
player's game does respect is an entity's **silent** flag, which the server sets. So when a
muffler has **Minecarts** (or **Bees**) on **Silent**, it marks every minecart (or bee) inside
its box silent, checking every half second, and clears the mark when the cart rolls out, the
choice changes or the muffler is broken.

- **Silent only.** Silent is all or nothing for an entity, so there is no Quieter for the
  rumble: Minecarts steps Normal ↔ Silent. Bees on Quieter turns their other sounds down but
  can't touch the buzz; Bees on Silent stops it.
- **It quiets the whole entity:** a silent cart also makes no splash and a rider hears nothing
  either; a silent bee makes no sting, hurt or death sound. **TNT minecarts are never
  silenced**, because a silent TNT cart would prime without its fuse hiss, and that hiss is
  the warning that it's about to explode.
- **Quiet straight away, back later.** A cart that is already rumbling goes quiet within a
  moment of being silenced. When a cart gets its voice back (it rolled out of the box, or you
  set Minecarts back to Normal), the rumble returns once the player's game loads that cart
  again: walk out of view and back, or rejoin. That is how Minecraft's own sound engine works.
- **Only its own carts.** A cart someone silenced by other means (`/data`, another plugin) is
  never touched. Carts the muffler silenced carry a tag, which survives restarts and unloaded
  chunks, so they are always given back. On shutdown every loaded one is given its voice back
  (one left in an unloaded chunk is sorted out the moment it loads again). A bee gets its
  voice back as it flies into a hive, so it comes back out buzzing. A bee that comes out (or
  is bred or spawned) inside a box that silences bees is silenced before anyone can hear it.
- Silencing the minecarts and bees themselves works **without ProtocolLib**: the silent flag
  is plain Bukkit. Hive sounds and everything else still need ProtocolLib.

This was checked against Mojang's own 26.3 client: the rolling and riding sounds, and the bee
loops, refuse to play for a silent entity and are stopped the tick it becomes silent.

### What no muffler can hush

Some sounds are made by each player's own game, and the server never sends them, so no
plugin can reach them: rain and thunder, music and jukeboxes, furnaces and campfires
crackling, portals humming, lava popping, and a player's **own** footsteps, clicks and
pickups (other players hear yours, and those can be hushed). The menu says this too. The rule
of thumb: **anything that shows up in "Heard nearby" can be hushed**, plus minecarts and bees
through Silent.

### How it works

Bukkit has no event for a sound being played, so the muffler catches sounds on their way to
each player through **ProtocolLib**, which is already on the server. It watches three packets:

- a sound at a position (almost everything);
- a sound attached to an entity (goat horns and a few others; hushed only when sent from the
  main thread);
- a "level event". The **dispenser/dropper click** travels this way, and so do anvils,
  brewing stands, grindstones, smithing tables, crafters, zombies banging on doors, and ghast
  and blaze shots. Level events that also draw particles (a block breaking, a composter) are
  left alone.

**Silent** drops the packet. **Quieter** drops it and plays a quieter copy to the same player
on the next tick. It never edits a packet in place, because the game sends one packet object
to every player in earshot, so turning it down in place would turn it down again for each
of them. The copy's seed carries a mark so it isn't hushed a second time.

It fails safe. A packet the muffler can't read (a future Minecraft change, a sound ProtocolLib
can't convert) goes through untouched and is logged once. **Without ProtocolLib**, mufflers
still place, save and show their menu, with a tile saying that only minecarts and the bees
themselves can be silenced until ProtocolLib is there.

A piston, fire, a wither or flowing water can't move or destroy a muffler, and explosions skip
it like every HomeCraft block. If one vanishes without being broken (WorldEdit, `/setblock`),
a 30-second sweep forgets it, so nobody is left with an invisible muffler hushing a farm.

### Owner knobs (`sound_muffler`)

| Key | Default | Meaning |
|---|---|---|
| `enabled` | `true` | `false`: mufflers stay placed and keep their settings but hush nothing |
| `block.material` / `block.name` | `WHITE_WOOL` / `&fSound Muffler` | The item and block. A texture in `skins.sound_muffler` makes it a textured head instead |
| `default_radius` | `8` | The range a new muffler starts at |
| `max_radius` | `16` | The biggest range a player can pick (hard limit 32, clamped with a warning) |
| `default_quiet_percent` | `25` | The volume "Quieter" starts at |

The recipe is `recipes.sound_muffler`. All of it back-fills into an existing `config.yml` on
the first start and reloads with `/hcm reload`.

### Data

Schema **v33** adds `sound_mufflers`: one row per muffler with its owner, on/off, range,
Quieter volume and choices. The block itself is still a `placed_blocks` row like every other
HomeCraft block, and the two are squared on start: settings without a block are dropped, and a
block without settings gets fresh ones.

### Verify in game

1. With ProtocolLib installed, the log says `Sound Muffler: hooked into ProtocolLib.`
2. `/hcm give muffler`, then place it next to some chickens: the menu opens.
3. Click **Chickens** twice (Silent): the clucking stops for you and for a friend standing
   further off. Click once more (Normal) and it's back. Set it to Quieter at 10%: it's faint.
4. Stand by a dispenser clock inside the box, open **Heard nearby**: `Dispenser — dispense`
   is listed. Click it to Silent: the clicking stops.
5. **Show the area** draws the box. Right-click **Range** and show it again: it's smaller.
6. Break the muffler: the dropped item says "Remembers its settings". Place it elsewhere: the
   same choices are there.
7. A second player right-clicks it: they can look, but a click says only the owner can change it.
8. Push it with a piston: the piston doesn't fire. Set it on fire: it doesn't burn.
9. Put the muffler by a hopper minecart on rails and set **Minecarts** to Silent: the rumble
   stops within a second. Set it back to Normal, walk out of view and back: the rumble returns.
   Push a cart out of the box: it stays quiet until it reloads, then rumbles again.

---

## The Copper Golem Brush

<!-- ---- the Copper Golem Brush (0.38.4, golem/) ---- -->
A **Copper Golem Brush** (0.38.4) tells a Copper Golem which chests are its. Vanilla golems take
from a copper chest and put things into whichever chest is nearest; with the brush you pick the
chests, so one golem feeds the ore room and another the farm chests. The owner asked for "a special
tool - take something like the brush and make it a different colour and name it something different
... lots of copper plus feathers and maybe a slime ball".

- **Craft:** three feathers across the top, a slime ball in the middle, any copper block below
  (plain, exposed, weathered or oxidized, waxed or not) - one brush. Admins:
  `/hcm give golem_brush [player]`. It is a vanilla brush wearing a gold name, lore, the enchanted
  glint and the UNCOMMON rarity colour: the brush texture itself cannot be tinted without a resource
  pack (a copper texture through CraftBridge's pack is a later option, not built). It never wears out
  and never brushes suspicious sand or gravel. It is never a token prize and never money: it is
  crafted or given.
- **Pick the chests:** hold it in your main hand and tap a Copper Golem (a plain tap or a shift-tap:
  both open). Chat says "Rusty - pick its chests (60 s). Tap a chest to link it, tap again to
  unlink." and the golem's name tag reads "Rusty -> no chests yet". Now tap each chest, trapped chest
  or barrel it may use: the chest does not open, chat says "Chest #1 linked.", a "#1" floats over it
  while you hold the brush, and the tag counts up. Both halves of a double chest link together
  ("Chests #3 and #4 linked (both halves)."). Tap a linked chest again to unlink it. Tap the golem
  again (no shift), put the brush away, swap hands, change world, log off or let the 60 s pass and
  the session ends: "Rusty keeps 3 chests." A golem keeps at most 32 chest blocks.
- **Clear:** shift-tap the golem twice within 2 seconds ("Shift-tap Rusty again (within 2 s) to
  clear its chests.", then "Rusty has no chests of its own now - it uses any chest again."). A single
  tap never clears anything.
- **Outside a session the brush is just a brush:** chests open as usual, so a child holding it still
  gets into chests. A plain brush, and CraftBridge's Golem Chest Marker, do nothing on a golem.
- **What the golem does then:** it still takes from any copper chest (that is where it gets things)
  and puts them only into its own chests, into a slot that already holds the same thing first, as
  vanilla does. With none of its chests in reach, or all full, it keeps holding the item (vanilla's
  own behaviour when no chest takes it) and its tag reads "Rusty - holding Cobblestone". Take the
  item out of its hand with an empty hand, or give it a chest it can reach.
- **Reach:** a golem only looks for chests within about **32 blocks** of where it walks, and uses one
  no more than **one block above or two below** where it stands. The brush links a farther chest
  anyway (the golem wanders) but says "That's a long way for Rusty". Put its chests near its copper
  chest.
- **Its name:** a golem with chests gets the name "Rusty" if it has none; a name you gave it with a
  name tag is kept ("Bolt -> 2 chests"). Clearing its chests gives the name back as it was.
- **It remembers:** the chests live in the golem's own data, so they survive restarts and chunk
  unloads, move with the golem through a portal (and do nothing there: its chests are in the other
  world) and die with the golem. A chest that is broken is forgotten the next time the golem is
  loaded near it.
- **CraftBridge:** linking a chest also marks it as a CraftBridge golem chest
  (`craftbridge:golem_chest`), so CraftBridge's workbenches and the Combo Chest leave one of every
  stack in it and the golem's sorting holds. Unlinking does **not** remove that mark (you may want to
  keep it); CraftBridge's own marker toggles it. Nothing here needs CraftBridge installed.
- **Bedrock:** every fact is in the golem's name tag, the "#N" labels over the chests (drawn as name
  tags) and plain chat lines; no hover, no clickable text, no command to type, and the plain tap
  opens the session so the sneak button is never needed.
- **Nothing in a world game:** the brush does nothing while you are in a course, a party race, golf
  or the Clubhouse.

### How it works

The filter is Paper's `ItemTransportingEntityValidateTargetEvent`: each time a golem considers a
container, the plugin answers whether that block is one it may use. For a golem with chests of its
own the answer is yes for every copper chest (where it takes from) and every chest it was given, and
no for anything else; a "no" means the golem simply doesn't see that container in that search (it is
asked again next time), so the filter can only remove targets, never add one. The handler is one map
lookup, one tag test and one set lookup, never a log line. The chests are kept in the golem's own
data (packed positions and the world's key), read into memory when the golem's chunk loads, and a
position whose block is no longer a container is forgotten lazily. A golem with no chests of its own
is never asked anything: vanilla behaviour, untouched.

### Config: `golem`

| Key | Default | What |
|---|---|---|
| `enabled` | `true` | `false`: the brush does nothing, there is no recipe and `/hcm give golem_brush` refuses; golems use any chest as before. Chests already picked stay in the golems' data, unread, until it is on again |
| `recipe.enabled` | `true` | `false`: `/hcm give golem_brush` only |
| `recipe.shape` | `["FFF", " S ", " C "]` | One to three rows of one to three characters, all the same width; a space is an empty slot |
| `recipe.ingredients.<symbol>` | `F: FEATHER`, `S: SLIME_BALL`, `C: <the eight copper blocks>` | One material name, several separated by commas (any of them), or a list. An unknown name is skipped with a WARN; a symbol left with nothing takes its shipped list; a shape that can't be a recipe falls back to the shipped recipe whole |

The section is new in 0.38.4 and is backfilled into an existing config.yml with its comments; the
config revision stays 24.

### Verify in game (and what to report)

1. Craft the brush (three feathers, a slime ball, a copper block of any kind), or `/hcm give
   golem_brush`. It glints and reads "Copper Golem Brush".
2. Tap a Copper Golem with it, tap two chests: "#1" and "#2" float over them, the tag reads "Rusty ->
   2 chests". Tap the golem again: "Rusty keeps 2 chests." Fill its copper chest: it fills only those
   two. Break one: the tag counts down the next time the golem is loaded near it. Shift-tap it twice:
   cleared, and it uses any chest again.
3. On the tablet the same with a plain tap, and the "#N" labels show as name tags.
4. **Report** what a golem looks like while none of its chests takes its item: its tag reads
   "holding ..."; does it stand still, or wander and keep checking? (Vanilla says it keeps searching.)
5. **Report** whether a shift-tap on a golem from the daughter's tablet arrives as a sneak. It does
   not matter for picking chests (a plain tap opens the session too); it matters only for the
   two-shift-tap clear, which the owner can always do from Java.
6. **Report** how busy the server is near a copper chest with several golems: the filter never logs,
   so nothing should show; say if TPS dips.
<!-- ---- end the Copper Golem Brush ---- -->

## Graves (0.39.0)

HCM's own death storage, in place of **GravesX**. When you die, everything that would fall on the
ground, and your experience, waits for you in a grave where you fell.

### What happens when you die
- A **grave** appears at the spot: your own head on the ground, with "*your name*'s grave" and how
  long ago over it. Chat tells you where: `Your things are in a grave at lilahs_world 120, 64, -38.`
  `/hcm graves` lists all of yours.
- **Everything** that would have dropped goes in it, plus your experience (`graves.xp_percent`,
  100 by default). Nothing lies on the ground as well: a stack is in the grave or on the ground,
  never both. With nothing to drop and no experience, there is no grave and no message.
- **Where:** at the spot when a grave can go there (air, grass, flowers, a snow layer, water).
  Otherwise the nearest good spot close by, looking up first: inside a block it goes on top; in mid-air
  it goes down to the ground; in lava it goes on the nearest dry ground beside it; at the build limit it
  comes down. A death in the **void** puts it where you last stood safely (else the world's spawn). It
  never replaces a chest or any container, a sign, a bed, a portal, a block HCM placed, another grave, or
  anything inside a Courier delivery building. It is placed **even in a claim or region where you can't
  build**: losing your things at a claim edge is worse than a grave in someone's yard, and an admin can
  move it.
- **A compass** to the grave is in your bag after you respawn ("Compass to Lilah's grave"). It points
  at the grave (in another world it spins; its text says which world) and crumbles once you have your
  things back. Lost it? `/hcm graves compass`. It's only a pointer: a death deletes it, nothing can be
  crafted from it, and a stale one crumbles in any bag or chest it's seen in. `graves.compass: false`
  turns it off.
- **Keep-inventory deaths still make a grave.** When the death would keep your inventory (the
  `keep_inventory` gamerule, as in **fairyhub**, or Essentials' `keepinv`), the grave is made from your
  inventory instead, with your levels, so everyone walks back for their things.
  `graves.keep_inventory_makes_grave: false` lets those deaths keep everything again; listing a world in
  `graves.disabled_worlds` does the same for that world only. **fairyhub** is listed there by default, so
  its gamerule keeps everything there as before.
- **Keep everything: `hcm.graves.keep`.** A player with this permission (a young player who should
  simply keep their things) keeps everything when they die, items and levels, anywhere, and never gets
  a grave: `lp user <name> permission set hcm.graves.keep true`. It isn't given to ops by default.
- **No grave** inside a game session (the Games revive you there), in a world listed in
  `graves.disabled_worlds`, or with `graves.enabled: false`. Those deaths go as they did before graves.
- **Never in a grave:** Arcade prizes (kept when you die, as since 0.37.1), game kit items (a game
  takes them back) and courier packages (they drop, or come back with `courier.package.keep_on_death`).
  Their own rules decide, as before graves.

### Getting your things back
- **Right-click the grave.** Everything goes back into the slots it came from: armor back on, the off
  hand and the hotbar where they were. If you've filled a slot since, that stack goes anywhere in your
  bag; what doesn't fit drops at your feet. Your experience comes back too, and the grave is gone.
- **Sneak + right-click** opens the grave screen instead, to take stacks one at a time (or the
  experience, or everything). `graves.sneak_opens_menu: false` turns that off.
- **Only you and admins** can open your grave. `graves.unlock_after_minutes` (0 = never, the default)
  lets anyone loot it after that long.
- **Nothing can come out twice.** Each way out of a grave empties it in the database *before*
  anything is handed over, and only while it still holds what is being taken: a double-click, two
  players at once, a screen left open while the grave was emptied, a quit or a server stop mid-loot
  give each stack once. One player at a time can have a grave's screen open.

### A grave can't be lost
- It **can't be broken** (by anyone: admins use `/hcm graves remove`), blown up (creepers, TNT, beds,
  withers; and Towny's explosion regen never sees it), pushed or pulled by a piston, washed out by
  water or lava, taken by an enderman or a wither, landed on by a falling block, or grown over by a tree.
  A head has no inventory, so hoppers have nothing to take.
- What a grave holds lives in the **database** (`graves`, schema v40), never only in the world. The
  head and the name tags are markers, put back whenever the chunk loads, so a restart, an unloaded chunk
  or a head lost to WorldEdit loses nothing (`/hcm graves restore` reaches it from anywhere).
- **Expiry** is off by default (`graves.expire_after_hours: 0`). When it's on, an expired grave's
  things drop on the ground where it stood (never deleted), and its owner is told at their next login.

### Commands
| Command | Permission | What it does |
|---|---|---|
| `/hcm graves` | `hcm.graves.use` | Your graves: id, world, place, age, stacks |
| `/hcm graves compass [id]` | `hcm.graves.use` | A new compass to your newest grave (or that one), in place of one you lost |
| `/hcm graves list [player]` | `hcm.graves.admin` | Every open grave, or one player's |
| `/hcm graves tp <id>` | `hcm.graves.admin` | Go to a grave |
| `/hcm graves open <id>` | `hcm.graves.admin` | The grave screen from anywhere: see it, take what's needed |
| `/hcm graves restore <id> [player]` | `hcm.graves.admin` | Everything in it straight to its owner (into the original slots) or another player, wherever they are, if they're online: the "it glitched" fix |
| `/hcm graves remove <id> [--delete]` | `hcm.graves.admin` | Take a grave away; asks for `confirm` within 15 seconds. Its things drop on the ground there, or with `--delete` are deleted |

An admin right-clicking someone else's grave gets the grave screen, never a whole grave in their
own bag. Every grave made, emptied, restored, expired or removed is a line in the console.

### Permissions
`hcm.graves.use` (default **true**): get a grave, loot your own, `/hcm graves`. Without it a death
drops everything on the ground, as without graves. `hcm.graves.keep` (default **false**, not given to
ops): keep everything when you die and never get a grave. `hcm.graves.admin` (default **op**, a child
of `hcm.admin`): every admin subcommand, and opening anyone's grave.

### Owner knobs (`graves`)
| Key | Default | What it does |
|---|---|---|
| `enabled` | `true` | `false`: deaths drop their things on the ground, as without graves |
| `xp_percent` | `100` | How much of a player's experience goes in the grave (0-100); the rest is lost |
| `unlock_after_minutes` | `0` | After this long anyone may open a grave; 0 = never (owner and admins only) |
| `expire_after_hours` | `0` | After this long a grave's things drop on the ground where it stands; 0 = never |
| `sneak_opens_menu` | `true` | Sneak + right-click opens the grave screen |
| `keep_inventory_makes_grave` | `true` | A keep-inventory death (the gamerule, Essentials) still makes a grave, from the inventory; `false`: those deaths keep everything |
| `compass` | `true` | A compass to the grave after the respawn |
| `disabled_worlds` | `[fairyhub]` | Worlds where a death makes no grave (fairyhub's `keep_inventory` gamerule then keeps everything there) |

Who keeps everything is HCM's `hcm.graves.keep`, never Essentials' permissions: with
`keep_inventory_makes_grave` on, an Essentials keep-inventory death makes a grave anyway, but take
`essentials.keepinv` and `essentials.keepxp` off the groups all the same (below), so the two plugins
never disagree.

### Switching over from GravesX
1. **Before installing:** have everyone loot any open GravesX graves (HCM doesn't import them).
2. Install the new jar and restart. The log says `Graves: on, 0 open grave(s).`
3. Remove GravesX: stop the server, move `GravesX.jar` out of `plugins/`, start.
4. LuckPerms, so deaths are grave deaths and not keep-inventory deaths:
   `lp group default permission unset essentials.keepinv`,
   `lp group default permission unset essentials.keepxp`,
   `lp group default permission unset graves.keepinventory.bypass`.
5. Give whoever should simply keep everything the keep permission:
   `lp user <name> permission set hcm.graves.keep true`.
6. Test: die with a stack of something cheap in the main world, read the chat line, follow the compass,
   right-click and count the stack (the compass crumbles). Die in fairyhub (in `graves.disabled_worlds` by
   default): no grave, things kept by its gamerule. Then, as the player with `hcm.graves.keep`: no grave,
   everything kept.

---

## Permissions

| Node | Default | Grants |
|---|---|---|
| `hcm.admin` | op | All admin commands (`/hcm …`) + all child nodes |
| `hcm.use` | op | Parent node granting both market view nodes below (back-compat) |
| `hcm.market.list` | op | `/hcm market list` — dump the FULL catalog (players use the PC GUI) |
| `hcm.market.price` | all | `/hcm market price\|history <item>` + `/hcm balance` + `/hcm market news [on\|off]` |
| `hcm.market.order` | all | **Sell** to the dynamic market (`/hcm market sell`). Selling needs no shipping — you deliver the goods — so everyone has it |
| `hcm.market.buy` | op | **Buy** by command (`/hcm market buy`), with no shipping and no wait. Op-only, and it has to stay that way: a free instant buy makes every shipping tier pointless. Players order at the store |
| `hcm.market.limit.bypass` | op | Exempt from daily buy/sell limits AND per-item caps. **Not** from the live market's event limits (HOT/UP sell limit, DEAL/DOWN buy limit). Switch it off on your own account to trade under every cap: see [Playing as op](#playing-as-op-the-must-do) |
| `hcm.market.sim` | op | Run and test the live market: `/hcm market news <item> <up\|down\|wanted>` and `/hcm market sim …` (a child of `hcm.admin`) |
| `hcm.pc.use` | all | Open the Amazon GUI on a placed PC |
| `hcm.pc.craft` | all | Craft the PC at a Workbench |
| `hcm.workbench.place` | all | Place a Mini Workbench |
| `hcm.workbench.use` | all | Open a placed Workbench's GUI |
| `hcm.courier.use` | all | `/hcm courier` and the Courier Site on the PC |
| `hcm.arcade.use` | all | `/hcm arcade` — the Arcade hub, and `/hcm arcade odds` |
| `hcm.games.play` | all | Play the Games: `/hcm play`, the Games screen, the cabinets, courses and mini golf, invites and Take a break, and `/hcm leave`. The games only open once `games.enabled: true`; Take a break (`/hcm play break`) and `/hcm leave` work even while they're off. Race Night's chat lines and join bar only reach players who have it |
| `hcm.games.chance` | all | The games of chance. Revoke it for a group to keep them out of every game of chance, Crates, Scratch Tickets and token Card Packs included. While the games are on, the Games screen and the Arcade don't show them the games of chance, the crates or the Scratch Ticket, and Tab after `/hcm play` doesn't offer the games of chance. Token Card Packs still show in the pack shop, and so do the crates and Scratch Ticket in the Arcade while the games are off; trying one says "Games of chance aren't open to you." Skill games are not affected |
| `hcm.games.admin` | op | Run the Games (`/hcm games …`), open a game for another player (`/hcm play <game> <player>`), write `[Arcade]` join signs and build in the Games worlds (a child of `hcm.admin`) |
| `hcm.quests.use` | all | `/hcm quests` |
| `hcm.achievements.use` | all | `/hcm achievements` |
| `hcm.guide.use` | all | `/hcm guide` — How It Works |
| `hcm.trade.use` | all | The trade window (0.38): `/trade`, `/hcm trade`, the crouch gesture and the PC's Trade site. Without it a player can't trade and can't be asked |
| `hcm.muffler.use` | all | Place a Sound Muffler and change what your own mufflers hush (anyone may look; admins may change any) |
| `hcm.graves.use` | all | Graves (0.39.0): get a grave when you die, loot your own, `/hcm graves`. Without it a death drops everything on the ground |
| `hcm.graves.keep` | nobody | Keep everything when you die, items and levels, and never get a grave (grant it per player; not given to ops) |
| `hcm.graves.admin` | op | Run the graves: open anyone's grave, `/hcm graves list\|tp\|open\|restore\|remove` (a child of `hcm.admin`) |
| `hcm.protection.bypass` | op | Bypass Towny/WorldGuard checks for our blocks |

---

## Project layout

```
src/main/java/com/dierks/homecraft/
  HomeCraftManagement.java     main class / wiring
  block/                       custom-block type, service, listeners
  command/                     /hcm
  config/                      typed config.yml view
  courier/                     delivery jobs, waypoints, travel-statistic blending,
                               building placement + snapshot/restore
  crafting/                    data-driven vanilla recipes + recipe-book unlock + craft-grid matching
  gui/                         Amazon placeholder GUI (Phase 3 stub)
  integration/                 Towny + WorldGuard protection, Vault economy
  item/                        tagged custom items
  market/                      dynamic market engine (catalog, pricing, service, OrderMath)
  market/sim/                  the live market: mood, events, seasons, headlines, news,
                               real-world prices (pure, unit-tested) and its service
  muffler/                     Sound Mufflers: groups, picks, the box maths (pure, unit-tested),
                               the service, and the one ProtocolLib class
  gui/muffler/                 the muffler's menu and its sound lists
  graves/                      graves: placement, the rules, the slots and restore plan (pure,
                               unit-tested), the service and its listener
  gui/graves/                  the grave screen
  games/                       the Games framework: the catalog, the play gate, Take a break,
                               crash-safe rounds, skill rewards, scores, invites, today's pick,
                               join signs, the RTP band
  games/chance/                games of chance: Ore Slots, Twenty-One, the Wheel, Higher or
                               Lower, Coin Flip (pure engines with exact give-back maths)
  games/cabinet/               the arcade cabinets (pure engines, boards and AIs)
  games/world/                 world sessions: saved state, the kit and its guard, the Games-world
                               guard, recovery
  games/trial/                 time trials: parkour, elytra and boat courses
  games/golf/                  mini golf
  games/clubhouse/             the Clubhouse: the room, its boards, the trophy case, the jukebox
                               corner and the family week
  golem/                       the Copper Golem Brush: the rules (pure), the brush and its recipe,
                               the chest markers and the service (the Paper validate-target hook)
  gui/games/                   the Games screen, Take a break, high scores, the invite picker,
                               and each game's screens
  storage/                     SQLite datastore + DAOs
  util/                        NamespacedKeys, text helpers
  web/                         dashboard web server, the website's JSON feeds (market,
                               Minis, news, arcade), the feed token check, gzip
src/main/resources/
  plugin.yml
  config.yml
  web/index.html               the dashboard page (asks for the feed token on a 401)
```

## Credits

The sounds of the Parlor's big screen:

- The stadium: recordings from [BigSoundBank](https://bigsoundbank.com/licenses.html), CC0 1.0 (public domain), by Joseph Sardin
  and, numbers 0236 and 0237, by DenisChardonnet, cut, layered and faded anew. Crowds and applause: numbers 0019, 0020, 0021, 0236,
  0237, 0825, 2481, 2482, 2483, 3515, 3516, 3518, 3520 and 3524; the officials' whistles: 1017 and 1142; the ball being kicked:
  1044. The rest, the pads, the catches and Hank's low whistle, is made by us, and in the crowd's "ohh" and groan there are some artificial voices too.
- The announcer Hank "Whistle" Dugan: an artificial voice, made with [Kokoro-82M](https://huggingface.co/hexgrad/Kokoro-82M)
  (Apache License 2.0) and [Chatterbox](https://github.com/resemble-ai/chatterbox) by Resemble AI (MIT License). He is nobody
  real, and nobody's voice was copied; his lines are our own. An old radio recording was measured for the colour of its
  microphone; nothing of it is in any file.

## License

Proprietary - all rights reserved. See [LICENSE](LICENSE). The bundled SQLite JDBC driver keeps its own Apache 2.0 license.
