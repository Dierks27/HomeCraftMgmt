package com.dierks.homecraft.games.hideout;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.arcade.TokenService;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.GameContext;
import com.dierks.homecraft.games.GameKind;
import com.dierks.homecraft.games.GameSpec;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.NoPush;
import com.dierks.homecraft.games.Refusal;
import com.dierks.homecraft.games.clubhouse.HideRound;
import com.dierks.homecraft.games.clubhouse.HideRules;
import com.dierks.homecraft.games.clubhouse.HideShow;
import com.dierks.homecraft.games.clubhouse.HideText;
import com.dierks.homecraft.games.clubhouse.Veil;
import com.dierks.homecraft.games.cpu.CpuPlayers;
import com.dierks.homecraft.games.cpu.NpcCrowd;
import com.dierks.homecraft.games.cpu.WorldNpcs;
import com.dierks.homecraft.games.group.GroupCatalog;
import com.dierks.homecraft.games.group.Groups;
import com.dierks.homecraft.games.group.PlayTogether;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.games.GameMenu;
import com.dierks.homecraft.gui.games.ScoresMenu;
import com.dierks.homecraft.gui.games.hideout.HideOutLayout;
import com.dierks.homecraft.gui.games.hideout.HideOutMenu;
import com.dierks.homecraft.util.Sounds;
import com.dierks.homecraft.util.Text;
import com.dierks.homecraft.util.Whereabouts;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Hide and Seek anywhere outside (the owner: "having an outdoor hide and seek that we could play anywhere would be
 * absolutely amazing"): a grown-up and a small child in their own world, two taps and a Go.
 *
 * <p>It starts from the eye on the wand's wheel, the Play together screen or {@code /hcm hide}, always through
 * {@link PlayTogether}; then the leader has one screen of pictures with everything chosen already ({@link HideOutMenu}).
 * Who plays is the group, whoever stands near enough to the leader; nobody is fetched. The playground is a square round
 * the leader ({@link OutField}) whose edge is each player's own world border, seen and felt by them alone.
 *
 * <p>The round is the Clubhouse's ({@link HideRound}, {@link HideRules}) and looks and sounds like it ({@link HideShow}).
 * Nothing on screen or in sound ever leads to somebody who hides.
 *
 * <p><b>It is their home.</b> No block is ever written, nothing is given, taken or moved out of a bag, nobody is hurt,
 * and nobody is put anywhere but where they stood themselves ({@link OutGuard}, {@link OutRules}). What a round does to a
 * player is in one list ({@link OutBack}) and is given back in every way out of it; what a crash could leave is a
 * few seconds of blindness or night sight.
 */
public final class HideOutside implements Game, WorldNpcs.Host {

    public static final GameSpec<OutSettings> SPEC = new GameSpec<>(OutSettings.ID, GameKind.TRIAL, OutSettings.KEYS,
            OutSettings.defaults(), OutSettings::parse, HideOutside::new, null);

    /** The word for it in the books of who is hidden. */
    private static final String WHY = "outside";
    /** Two taps on the same body closer than this are one (a click sends two packets). */
    private static final long TAP_MS = 700;
    /** How often (ticks) the edge and the near-enough check are looked at. */
    private static final int KEEP_EVERY = 5;
    private static final int SEE_EVERY = 4;
    /** How long the sparkle round those who won lasts after the end (ticks). */
    private static final int GLOW_MORE = 20;

    /** How often (s) whoever waits while the leader chooses sees the picture, and how many times. */
    private static final int WAIT_PICTURE = 9;
    private static final int WAIT_PICTURES = 7;
    /** How long a leader's screen is tried again after a round while their hands aren't free (ms). */
    private static final long SCREEN_TRY_MS = 45_000;
    /** A call to somebody far away no oftener than this (ms). */
    private static final long CALL_MS = 3_000;

    /**
     * What a leader has chosen on the screen: who looks (nobody: whose turn it is), how big, how many helpers, and who isn't
     * waited for while they are far away.
     */
    private static final class Choice {
        UUID looker;
        final Set<UUID> without = new HashSet<>();
        long called;
        OutSettings.Size size = OutSettings.Size.MIDDLE;
        int helpers;
    }

    private final GameContext ctx;
    private final HideShow show;
    private final Veil veil = Veil.live(Veil.OUTSIDE, WHY);
    private final OutHelpers helpers;
    private final OutPets pets;
    private final OutTurns turns = new OutTurns();
    private final OutBack back;
    private final Map<UUID, Choice> choices = new HashMap<>();
    private final Map<UUID, Location> lastGood = new HashMap<>();
    private final Map<UUID, Long> trouble = new HashMap<>();
    private final Map<UUID, Long> tapAt = new HashMap<>();
    /** Until when (ms) somebody whose round is over still can't be hurt. */
    private final Map<UUID, Long> grace = new HashMap<>();
    /** Each group's (or a lone player's) who sit this game out, all its rounds. */
    private final Map<Object, Set<UUID>> sitting = new HashMap<>();
    /** Each leader who chooses, and for how many seconds: their friends see that it is about to begin. */
    private final Map<UUID, Integer> choosing = new HashMap<>();
    /** Where each player stood when the round began, and when they last jumped back there. */
    private final Map<UUID, Location> began = new HashMap<>();
    private final Map<UUID, Long> jumped = new HashMap<>();
    /** Where each looker stood when they began to look. */
    private final Map<UUID, Location> setOut = new HashMap<>();
    /** Who was in the last round, while its leader chooses: still not hurt, still seeing in the dark. */
    private final Set<UUID> resting = new HashSet<>();
    private long restUntil;
    private UUID restLeader;
    /** Whose screen comes back as soon as their hands are free, and until when that is tried. */
    private UUID next;
    private long nextUntil;
    private long endedAt;
    /** Who has night sight from us, who has stood since the count began, who was shown the horn. */
    private final Set<UUID> sighted = new HashSet<>();
    private final Set<UUID> landed = new HashSet<>();
    private final Set<UUID> shown = new HashSet<>();
    private HideRound round;
    private OutField field;
    private World world;
    private UUID leader;
    private OutSettings.Size size = OutSettings.Size.MIDDLE;
    private long ticks;

    public HideOutside(GameContext ctx) {
        this.ctx = ctx;
        this.show = new HideShow(this, ctx.games());
        this.helpers = new OutHelpers(this, veil);
        this.pets = new OutPets(ctx.plugin());
        this.back = new OutBack(e -> games().logger().log(java.util.logging.Level.WARNING,
                "Hide and Seek Outside: something could not be given back", e));
    }

    public GamesService games() {
        return ctx.games();
    }

    private HomeCraftManagement plugin() {
        return ctx.plugin();
    }

    long now() {
        return games().clock().nowMillis();
    }

    public OutSettings settings() {
        return games().settings(SPEC);
    }

    /** The game while its switch is on, else {@code null}. */
    static HideOutside running(GamesService games) {
        return games != null && games.game(SPEC.id()) instanceof HideOutside h && games.enabled(h) ? h : null;
    }

    /** Whether {@code id} is in a round outside, from the count to the end. */
    public static boolean plays(GamesService games, UUID id) {
        return games != null && games.game(SPEC.id()) instanceof HideOutside h && h.in(id);
    }

    /** What shows {@code id} the round outside they are in, or {@code null}. */
    public static HideShow showOf(GamesService games, UUID id) {
        return plays(games, id) && games.game(SPEC.id()) instanceof HideOutside h ? h.show : null;
    }

    // ---- the Game -------------------------------------------------------------------------------------------------

    @Override
    public String id() {
        return SPEC.id();
    }

    @Override
    public GameKind kind() {
        return SPEC.kind();
    }

    @Override
    public String name() {
        return OutText.NAME;
    }

    /** Never used: a round moves no tokens. */
    @Override
    public TokenService.Source source() {
        return TokenService.Source.GAMES_KID_RACES;
    }

    @Override
    public boolean configEnabled() {
        return settings().enabled();
    }

    @Override
    public boolean featurable() {
        return false;
    }

    @Override
    public List<String> aliases() {
        return List.of("outside", "hideout");
    }

    @Override
    public List<String> rules() {
        return OutText.RULES;
    }

    @Override
    public ItemStack tile(Player viewer) {
        List<String> lore = new ArrayList<>();
        for (String line : rules()) {
            lore.add("&7" + line);
        }
        return Menus.icon(Material.SPYGLASS, MenuStyle.named("&d", OutText.NAME, "free"), lore.toArray(new String[0]));
    }

    /** No tile of its own on the Games screen: it is on the wand's wheel and the Play together screen. */
    @Override
    public List<GameTile> tiles(Player viewer) {
        return List.of();
    }

    /**
     * The wheel's eye, {@code /hcm hide}, {@code /hcm play hide_outside}: in a round its screen; else the leader's tap on
     * its picture on the Play together screen, so that a follower's asks the leader and a group comes along.
     */
    @Override
    public void open(Player player, Runnable then) {
        if (plugin() == null) {
            return; // the framework's own tests: no screens
        }
        UUID id = player.getUniqueId();
        PlayTogether t = PlayTogether.of(games());
        if (in(id) || t == null) {
            screen(player, then);
            return;
        }
        Groups.Pick on = t.busy(id) ? t.pick(id) : null;
        if (on != null && id().equals(on.gameId()) && t.leads(id) && !playing()) {
            screen(player, then); // they closed it a moment ago
            return;
        }
        GroupCatalog.Entry e = GroupCatalog.find(t.catalog(), new Groups.Pick("", id(), "", ""));
        if (e == null) {
            games().tell(player, Refusal.CLOSED);
            return;
        }
        t.tap(player, e, then);
    }

    /** The screen itself. */
    void screen(Player player, Runnable then) {
        if (plugin() == null) {
            return;
        }
        if (!playing()) {
            prepare(player);
        }
        new HideOutMenu(plugin(), this, player, then).open(player);
        if (!playing() && leads(player)) {
            choosing.put(player.getUniqueId(), 0);
        }
    }

    @Override
    public void start() {
        everythingBack();
        if (plugin() == null) {
            return;
        }
        veil.start();
        new OutGuard(this).listen();
        games().every(this, 1, 1, this::tick);
        games().every(this, 20, 20, this::second);
    }

    @Override
    public void stop() {
        endNow(true);
        everythingBack();
        choices.clear();
        sitting.clear();
        turns.clear();
        grace.clear();
        tapAt.clear();
    }

    private void everythingBack() {
        if (Bukkit.getServer() == null) {
            return;
        }
        round = null;
        next = null;
        resting.clear();
        choosing.clear();
        back.all(Bukkit::getPlayer);
        helpers.clear();
        show.stop();
        veil.stop();
    }

    @Override
    public void onQuit(Player player) {
        UUID id = player.getUniqueId();
        out(id, player, false);
        unrest(id);
        if (id.equals(next)) {
            next = null;
        }
        tapAt.remove(id);
        grace.remove(id);
        choosing.remove(id);
        helpers.forget(id);
    }

    @Override
    public WorldNpcs npcs() {
        return helpers;
    }

    @Override
    public List<String> statusLines() {
        HideRound r = round;
        return List.of(r == null ? "Hide and Seek Outside: no round" : "Hide and Seek Outside: "
                + r.phase().name().toLowerCase(Locale.ROOT) + ", " + size.name().toLowerCase(Locale.ROOT) + " at "
                + (int) Math.floor(field.midX()) + " " + (int) Math.floor(field.midZ()) + " in " + world.getName() + ", "
                + r.hidden().size() + " hidden", helpers.statusLine());
    }

    // ---- who and where -------------------------------------------------------------------------------------------

    /** The round, or {@code null}. */
    public HideRound round() {
        return round;
    }

    /** Whether a round is on, from the count to the end of the cheering. */
    public boolean playing() {
        return round != null && round.phase() != HideRound.Phase.DONE;
    }

    boolean in(UUID id) {
        return playing() && round.in(id);
    }

    /** Whether {@code id} can't be hurt now: in a round, or only just out of one. */
    boolean spared(UUID id) {
        if (in(id)) {
            return true;
        }
        Long until = grace.get(id);
        if (until == null) {
            return false;
        }
        if (now() < until) {
            return true;
        }
        grace.remove(id);
        return false;
    }

    /** Whether {@code at} is in the playground of a round that is on. */
    boolean ours(Location at) {
        return playing() && at.getWorld() == world && field.at(at.getX(), at.getZ()) == OutField.At.IN;
    }

    private boolean free(Player p) {
        return p.isOnline() && !p.isDead() && p.getGameMode() != GameMode.SPECTATOR
                && games().sessions().session(p) == null;
    }

    private Object groupKey(Player p) {
        PlayTogether t = PlayTogether.of(games());
        Groups.Group g = t == null ? null : t.group(p.getUniqueId());
        return g == null ? p.getUniqueId() : (Object) g.id();
    }

    /** Who of {@code leader}'s group sits this game out (they tapped "Not this one"): in none of its rounds. */
    void sitOut(Player leader, List<UUID> who) {
        sitting.put(groupKey(leader), Set.copyOf(who));
    }

    /** Everybody who plays what {@code p} leads: their group, but for who sits it out. */
    List<UUID> group(Player p) {
        PlayTogether t = PlayTogether.of(games());
        List<UUID> out = new ArrayList<>(t == null ? List.of(p.getUniqueId()) : t.members(p.getUniqueId()));
        out.removeAll(sitting.getOrDefault(groupKey(p), Set.of()));
        return out;
    }

    /** Whether {@code p} chooses on the screen: the group's leader, or whoever is alone. */
    public boolean leads(Player p) {
        PlayTogether t = PlayTogether.of(games());
        return t == null || t.leads(p.getUniqueId());
    }

    /** Everybody of {@code p}'s group who plays this and is online, the leader first. */
    public List<Player> everybody(Player p) {
        List<Player> out = new ArrayList<>(List.of(p));
        for (UUID id : group(p)) {
            Player m = Bukkit.getPlayer(id);
            if (m != null && !m.equals(p)) {
                out.add(m);
            }
        }
        return out;
    }

    /** Whether {@code m} stands near enough to the leader to be in the round: in the playground they have chosen. */
    public boolean near(Player p, Player m) {
        Location a = p.getLocation();
        Location b = m.getLocation();
        return free(m) && a.getWorld() == b.getWorld() && OutField.round(a.getX(), a.getZ(), reach(p)).at(b.getX(), b.getZ()) == OutField.At.IN;
    }

    /** Whether {@code p} has said that the round may begin without {@code m}. */
    public boolean without(Player p, Player m) {
        return choice(p).without.contains(m.getUniqueId());
    }

    /** The round waits for {@code m}, who is far away, or it doesn't any more. */
    public void waitFor(Player p, Player m) {
        Set<UUID> without = choice(p).without;
        if (!without.remove(m.getUniqueId())) {
            without.add(m.getUniqueId());
        }
        chime(p, without.contains(m.getUniqueId()) ? 0.8f : 1.2f);
    }

    /** Who of the group isn't near and is waited for: nobody is left behind without the leader having said so. */
    public List<Player> awaited(Player p) {
        List<Player> out = new ArrayList<>();
        for (Player m : everybody(p)) {
            if (near(p, m)) {
                choice(p).without.remove(m.getUniqueId()); // they are here: the next time they are waited for again
            } else if (!m.equals(p) && !without(p, m)) {
                out.add(m);
            }
        }
        return out;
    }

    /** Everybody who is waited for sees the leader's face and hears a bell. */
    public void call(Player p) {
        if (now() - choice(p).called < CALL_MS) {
            return;
        }
        choice(p).called = now();
        ItemStack face = ScoresMenu.playerHead(p, p.getName());
        for (Player m : awaited(p)) {
            m.sendMessage(Text.of(OutText.FAR + p.getName()));
            if (free(m)) {
                show.title(m, OutText.COME, "&7" + p.getName(), 5, 50, 10);
                show.picture(m, face, Sound.BLOCK_BELL_USE, 1.2f, true);
            }
        }
        chime(p, 1.6f);
    }

    private List<UUID> players(Player p) {
        List<UUID> out = new ArrayList<>();
        for (Player m : everybody(p)) {
            if (near(p, m)) {
                out.add(m.getUniqueId());
            }
        }
        return out;
    }

    /** Why {@code p} can't play here, in a few words, or {@code null}. */
    public String why(Player p) {
        World w = p.getWorld();
        List<String> worlds = settings().worlds();
        if (w.getEnvironment() != World.Environment.NORMAL || Whereabouts.gamesWorld(plugin(), w)
                || !worlds.isEmpty() && !worlds.contains(w.getName().toLowerCase(Locale.ROOT))) {
            return OutText.WRONG_WORLD;
        }
        if (plugin().config().respectTownPerms() && !plugin().protection().canBuild(p, p.getLocation())) {
            return OutText.NOT_YOURS;
        }
        return null;
    }

    // ---- the screen's choices -------------------------------------------------------------------------------------

    private Choice choice(Player p) {
        return choices.computeIfAbsent(p.getUniqueId(), k -> new Choice());
    }

    private void prepare(Player p) {
        if (settings().maxHelpers() > 0 && why(p) == null && leads(p) && welcome(players(p))) {
            helpers.prepare(p, reach(p));
        }
    }

    private boolean welcome(List<UUID> players) {
        CpuPlayers c = CpuPlayers.of(games());
        return c != null && !players.isEmpty() && NpcCrowd.welcome(players, c::wants);
    }

    public OutSettings.Size size(Player p) {
        return choice(p).size;
    }

    public int reach(Player p) {
        return settings().reach(size(p));
    }

    /** Who looks when {@code p} taps Go: whom they tapped, or whose turn it is. */
    public UUID looker(Player p) {
        List<UUID> players = players(p);
        UUID tapped = choice(p).looker;
        return tapped != null && players.contains(tapped) ? tapped : turns.next(players);
    }

    /** How many helpers there is a good place for (0 while it still looks, or while somebody wants none). */
    public int fit(Player p) {
        return welcome(players(p)) ? Math.min(settings().maxHelpers(), helpers.ready(p.getUniqueId(), reach(p))) : 0;
    }

    /** How many helpers hide when {@code p} taps Go. */
    public int helpers(Player p) {
        return HideOutLayout.helpers(choice(p).helpers, fit(p), players(p).size());
    }

    public void looker(Player p, UUID who) {
        choice(p).looker = who;
        chime(p, 1.2f);
    }

    public void size(Player p, OutSettings.Size s) {
        choice(p).size = s;
        chime(p, 1.6f - 0.3f * s.ordinal());
        prepare(p);
    }

    public void helpers(Player p, int n) {
        choice(p).helpers = Math.max(0, Math.min(n, settings().maxHelpers()));
        chime(p, 1.5f);
    }

    /** Why Go can't start a round now, for the big button, or {@code null}. */
    public String notYet(Player p) {
        String why = playing() ? OutText.ONE_AT_A_TIME : why(p);
        return why != null ? "&7" + why : players(p).size() + helpers(p) < 2 ? OutText.ALONE : null;
    }

    private static void chime(Player p, float pitch) {
        try {
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.9f, pitch);
        } catch (RuntimeException | LinkageError ignored) {
            // a sound is decoration
        }
    }

    private static void refuse(Player p, String why) {
        Sounds.refused(p);
        p.sendActionBar(Text.of(why));
    }

    // ---- Go ------------------------------------------------------------------------------------------------------

    /** {@code p} taps Go: the round starts here and now. False when it can't (they hear it and read why). */
    public boolean go(Player p) {
        String no = !free(p) ? OutText.ONE_AT_A_TIME : notYet(p);
        List<Player> far = no == null ? awaited(p) : List.of();
        if (!far.isEmpty()) {
            no = OutText.waiting(far.get(0).getName());
            call(p);
        }
        if (no == null && players(p).stream().anyMatch(id -> games().sessions().justHurt(Bukkit.getPlayer(id)))) {
            no = OutText.STILL; // never a way out of a fight
        }
        if (no != null) {
            refuse(p, no);
            return false;
        }
        OutSettings s = settings();
        Choice c = choice(p);
        List<UUID> players = players(p);
        UUID looks = looker(p);
        int reach = reach(p);
        List<HideRound.Cast> hiders = new ArrayList<>();
        for (UUID id : players) {
            if (!id.equals(looks)) {
                hiders.add(cast(id));
            }
        }
        int n = helpers(p);
        if (n > 0) {
            hiders.addAll(helpers.cast(n, p, reach, players));
        }
        if (hiders.isEmpty()) {
            refuse(p, OutText.ALONE);
            return false;
        }
        endRest();
        next = null;
        choosing.clear();
        Location at = p.getLocation();
        round = new HideRound(null, cast(looks), hiders, now(), s.countMs(), s.seekMs(c.size),
                Math.max(s.endMs(), OutRules.MEET_MS) + 1_000, true); // it is over when the end was seen: cheering
        field = OutField.round(at.getX(), at.getZ(), reach);
        world = at.getWorld();
        leader = p.getUniqueId();
        size = c.size;
        c.looker = null; // a tapped head looks for one round; then it is turn and turn about again
        turns.looks(looks);
        lastGood.clear();
        trouble.clear();
        landed.clear();
        shown.clear();
        began.clear();
        jumped.clear();
        setOut.clear();
        helpers.begin(round);
        String name = round.member(looks).name();
        for (HideRound.Member m : round.members()) {
            Player mp = player(m);
            if (mp != null) {
                begin(mp, name);
            }
        }
        letGo();
        for (Player m : everybody(p)) {
            if (!players.contains(m.getUniqueId())) {
                m.sendMessage(Text.of(OutText.FAR + p.getName()));
                Sounds.refused(m);
            }
        }
        return true;
    }

    private static HideRound.Cast cast(UUID id) {
        Player p = Bukkit.getPlayer(id);
        return new HideRound.Cast(id, p == null ? "?" : p.getName(), false);
    }

    /** One player into the round. Everything done to them here is in {@link #back}. */
    private void begin(Player p, String looker) {
        UUID id = p.getUniqueId();
        close(p);
        if (plugin().emotes() != null) {
            plugin().emotes().end(id);
        }
        if (plugin().angels() != null) {
            plugin().angels().up(p);
        }
        if (p.isInsideVehicle()) {
            p.leaveVehicle();
        }
        if (p.isSleeping()) {
            p.wakeup(false);
        }
        if (p.isGliding()) {
            p.setGliding(false);
        }
        if (p.isFlying()) {
            p.setFlying(false); // may they fly is never touched
        }
        if (plugin().unicorns() != null) {
            plugin().unicorns().dismiss(id);
            plugin().unicorns().hush(p); // the line over the hot bar is the round's
        }
        back.owe(id, OutBack.What.EYES, x -> show.release(id, x));
        back.owe(id, OutBack.What.SIGHT, x -> unsight(id, x));
        WorldBorder before = p.getWorldBorder();
        back.owe(id, OutBack.What.BORDER, x -> {
            if (x != null) {
                x.setWorldBorder(before);
            }
        });
        back.owe(id, OutBack.What.PETS, x -> pets.release(id, x));
        back.owe(id, OutBack.What.NAME, x -> {
            NoPush np = games().noPush();
            veil.show(id, x, team -> !NoPush.TEAM.equals(team) || np != null && np.isOn(id));
        });
        back.owe(id, OutBack.What.MAPS, x -> veil.mapsBack(id));
        veil.hide(p);
        if (settings().mapsOff()) {
            veil.maps(p, Veil.Maps.OFF);
        }
        p.setWorldBorder(edge());
        if (standsWell(p)) {
            lastGood.put(id, p.getLocation());
            began.put(id, p.getLocation());
        }
        p.sendMessage(Text.of(HideText.looks(looker)));
        if (id.equals(round.seeker())) {
            show.blind(p);
            show.title(p, HideText.COVER, HideText.COUNTING, 0, 40, 10);
        } else {
            show.noGlow(p);
            show.title(p, HideText.HIDE, HideText.HIDE_SMALL, 0, 40, 10);
            show.picture(p, Material.FLOWERING_AZALEA, Sound.BLOCK_AZALEA_LEAVES_PLACE, 1.0f, true);
        }
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 1.0f, 1.2f);
        sight(p);
    }

    /** Whatever they look at closes, but never with something on the cursor: it could fall out of their hands. */
    private static void close(Player p) {
        if (p.getItemOnCursor().isEmpty()) {
            p.closeInventory();
        }
    }

    /** The edge, for one client: seen, solid, and never red at the rim of the screen. */
    private WorldBorder edge() {
        WorldBorder b = Bukkit.createWorldBorder();
        b.setCenter(field.midX(), field.midZ());
        b.setSize(field.size());
        b.setWarningDistance(0);
        b.setDamageAmount(0);
        return b;
    }

    private BoundingBox box() {
        double half = field.size() / 2;
        return new BoundingBox(field.midX() - half, world.getMinHeight(), field.midZ() - half,
                field.midX() + half, world.getMaxHeight(), field.midZ() + half);
    }

    /** Whatever was after one of them already lets go. */
    private void letGo() {
        for (Entity e : world.getNearbyEntities(box().expand(32, 0, 32), x -> x instanceof Mob)) {
            Mob m = (Mob) e;
            if (m.getTarget() instanceof Player t && in(t.getUniqueId())) {
                m.setTarget(null);
            }
        }
    }

    // ---- every tick ----------------------------------------------------------------------------------------------

    private static Player player(HideRound.Member m) {
        return m.npc() || m.role() == HideRound.Role.OUT ? null : Bukkit.getPlayer(m.id());
    }

    private void tick() {
        ticks++;
        show.tick();
        HideRound r = round;
        if (r == null) {
            screenAgain();
            return;
        }
        handle(r.tick(now()));
        if (!playing()) {
            return;
        }
        if (ticks % KEEP_EVERY == 0) {
            for (HideRound.Member m : r.members()) {
                if (playing() && !m.npc() && m.role() != HideRound.Role.OUT) {
                    keep(m.id());
                }
            }
        }
        if (playing() && r.phase() == HideRound.Phase.SEEK && ticks % SEE_EVERY == 0) {
            look(r);
        }
    }

    /** One player stays in the playground and out of trouble, or is out of the round. */
    private void keep(UUID id) {
        Player p = Bukkit.getPlayer(id);
        Location at = p == null ? null : p.getLocation();
        OutField.At where = p == null || !free(p) || at.getWorld() != world ? OutField.At.GONE
                : field.at(at.getX(), at.getZ());
        if (where == OutField.At.GONE) {
            out(id, p, true);
            return;
        }
        if (where == OutField.At.OVER || at.getY() < world.getMinHeight() - 4) {
            putBack(p, OutText.PUT_BACK);
            return;
        }
        if (standsWell(p)) {
            lastGood.put(id, at);
        }
        if (!inTrouble(p)) {
            trouble.remove(id);
        } else if (now() - trouble.computeIfAbsent(id, k -> now()) > OutRules.TROUBLE_MS) {
            trouble.remove(id);
            putBack(p, OutText.SAFE);
        }
    }

    /** Back to where they last stood well themselves: never anywhere else, and never to a cliff. */
    private void putBack(Player p, String line) {
        Location to = lastGood.get(p.getUniqueId());
        if (to == null) { // not once since Go: the middle, where the leader stood
            Player l = leader == null ? null : Bukkit.getPlayer(leader);
            to = lastGood.get(leader);
            if (to == null) {
                to = l != null && ours(l.getLocation()) ? l.getLocation() : null;
            }
        }
        if (to == null) {
            out(p.getUniqueId(), p, true);
            return;
        }
        Location there = to.clone();
        there.setYaw(p.getLocation().getYaw());
        there.setPitch(p.getLocation().getPitch());
        p.leaveVehicle();
        p.setFireTicks(0);
        p.setFallDistance(0);
        p.setRemainingAir(p.getMaximumAir());
        p.teleport(there);
        p.playSound(there, Sound.ENTITY_CHICKEN_EGG, 0.8f, 1.2f);
        p.sendActionBar(Text.of(line));
    }

    @SuppressWarnings("deprecation") // what the client says is good enough to stand on
    private static boolean standsWell(Player p) {
        Location at = p.getLocation();
        Block feet = at.getBlock();
        Block under = at.clone().subtract(0, 0.1, 0).getBlock();
        return OutRules.standsWell(p.isOnGround() && !p.isInsideVehicle(), p.isInWater() || p.isInLava(),
                p.getFireTicks() > 0, feet.getType().name(), under.getType().name(), under.getType().isOccluding());
    }

    private static boolean inTrouble(Player p) {
        String feet = p.getLocation().getBlock().getType().name();
        return p.isInLava() || p.getRemainingAir() <= 0 || feet.endsWith("FIRE") || p.getEyeLocation().getBlock().getType().isOccluding();
    }

    /** Every real finder near a hider they can see finds them. */
    private void look(HideRound r) {
        double reach = settings().findReach();
        for (HideRound.Member f : r.finders()) {
            Player p = player(f);
            if (p == null || !OutRules.setOff(gone(p), r.seeking(now()))) {
                continue;
            }
            for (HideRound.Member h : r.hidden()) {
                double[] feet = feet(h);
                BoundingBox body = body(h);
                if (feet != null && body != null && HideRules.near(p.getX(), p.getY(), p.getZ(), feet[0], feet[1], feet[2],
                        reach, HideRules.UP) && HideShow.sees(p, body)) {
                    handle(r.find(h.id(), f.id(), now()));
                    return; // one at a time: a cheer each
                }
            }
        }
    }

    /** How far {@code p} has gone since they began to look. */
    private double gone(Player p) {
        Location from = setOut.computeIfAbsent(p.getUniqueId(), k -> p.getLocation());
        return from.getWorld() == p.getWorld() ? from.distance(p.getLocation()) : 0;
    }

    private double[] feet(HideRound.Member m) {
        if (m.npc()) {
            return helpers.feet(m.id());
        }
        Player p = Bukkit.getPlayer(m.id());
        return p == null ? null : new double[]{p.getX(), p.getY(), p.getZ()};
    }

    private BoundingBox body(HideRound.Member m) {
        if (m.npc()) {
            return helpers.box(m.id());
        }
        Player p = Bukkit.getPlayer(m.id());
        return p == null ? null : p.getBoundingBox();
    }

    // ---- a tap, the count's hold, the key ---------------------------------------------------------------------------

    /** Whether {@code e} is a body in this game: somebody who plays, or a helper. */
    boolean body(Entity e) {
        return e instanceof Player p ? in(p.getUniqueId()) : e != null && helpers.npcOf(e) != null;
    }

    /** {@code p} tapped {@code e} (either click): whoever looks finds them. */
    void tapped(Player p, Entity e) {
        Long last = tapAt.get(p.getUniqueId());
        if (!playing() || last != null && now() - last < TAP_MS) {
            return;
        }
        tapAt.put(p.getUniqueId(), now());
        UUID who = e instanceof Player t ? t.getUniqueId() : helpers.npcOf(e);
        if (who != null && round.canFind(p.getUniqueId())) {
            handle(round.find(who, p.getUniqueId(), now()));
        }
    }

    /** {@code p} clicked into the air or on a block: towards a hider they see, not too far off, it finds them. */
    void pointed(Player p) {
        HideRound r = round;
        if (r == null || !r.canFind(p.getUniqueId())) {
            return;
        }
        Location eye = p.getEyeLocation();
        UUID best = null;
        double nearest = Double.MAX_VALUE;
        for (HideRound.Member h : r.hidden()) {
            BoundingBox body = body(h);
            RayTraceResult hit = body == null ? null : body.clone().expand(OutRules.POINT_MISS)
                    .rayTrace(eye.toVector(), eye.getDirection(), OutRules.POINT);
            double away = hit == null ? 0 : hit.getHitPosition().distance(eye.toVector());
            if (hit != null && away < nearest && HideShow.sees(p, body)) {
                nearest = away;
                best = h.id();
            }
        }
        if (best != null) {
            handle(r.find(best, p.getUniqueId(), now()));
        }
    }

    /** Whether the one who counts is held where they are: as soon as they have ground (or water) under them. */
    @SuppressWarnings("deprecation")
    boolean holds(Player p) {
        UUID id = p.getUniqueId();
        if (!playing() || !round.counting(id)) {
            return false;
        }
        if (p.isOnGround() || p.isInWater() || p.isClimbing()) {
            landed.add(id);
        }
        return landed.contains(id);
    }

    /** The swap-hands key in a round: always its screen (who is found, the way back, the way out; the horn in time). */
    void key(Player p) {
        if (playing() && round.playing() && p.getItemOnCursor().isEmpty()) {
            screen(p, null);
        }
    }

    /** Whether {@code p} looks, or will when the count is over: they have the horn, grey until it may be blown. */
    public boolean looks(Player p) {
        HideRound.Member m = round == null ? null : round.member(p.getUniqueId());
        return m != null && round.playing() && (m.role() == HideRound.Role.SEEKER || m.role() == HideRound.Role.FOUND);
    }

    /** Seconds until the horn may be blown, at least one. */
    public int hornIn() {
        long ms = round.phase() == HideRound.Phase.COUNT ? round.left(now()) + HideRules.CALL_AFTER_MS
                : HideRules.CALL_AFTER_MS - round.seeking(now());
        return HideRules.shown(ms);
    }

    /** The grey horn tapped. */
    public void tooSoon(Player p) {
        refuse(p, OutText.SOON);
    }

    /** Whether {@code p} may jump back to where they began: out of a hole nobody climbs out of. */
    public boolean mayGoBack(Player p) {
        return in(p.getUniqueId()) && round.playing() && !round.counting(p.getUniqueId()) && start(p) != null;
    }

    /** Where {@code p} stood when the round began; if they stood badly, where the leader did. {@code null}: neither. */
    private Location start(Player p) {
        Location at = began.getOrDefault(p.getUniqueId(), leader == null ? null : began.get(leader));
        return at != null && at.getBlock().isPassable() && at.clone().add(0, 1, 0).getBlock().isPassable()
                && at.clone().subtract(0, 0.1, 0).getBlock().getType().isOccluding() ? at : null;
    }

    public void goBack(Player p) {
        Location to = mayGoBack(p) ? start(p) : null;
        if (to == null || now() - jumped.getOrDefault(p.getUniqueId(), 0L) < OutRules.BACK_MS) {
            Sounds.refused(p);
            return;
        }
        jumped.put(p.getUniqueId(), now());
        close(p);
        lastGood.put(p.getUniqueId(), to);
        putBack(p, OutText.BACK);
    }

    /** The door on the round's screen, {@code /hcm leave}: {@code id} is out of this round. */
    public void leave(UUID id) {
        Player p = Bukkit.getPlayer(id);
        if (p != null && in(id)) {
            close(p);
        }
        out(id, p, true);
    }

    /** Whether {@code p} may stop the round for everybody: whoever began it, and whoever leads its group now. */
    public boolean mayStop(Player p) {
        UUID id = p.getUniqueId();
        PlayTogether t = PlayTogether.of(games());
        return in(id) && round.playing()
                && (id.equals(leader) || t != null && t.leads(id) && leader != null && t.members(id).contains(leader));
    }

    public void stopRound(Player p) {
        if (mayStop(p)) {
            close(p);
            endNow(true);
        }
    }

    public boolean mayCallOut(Player p) {
        return playing() && round.mayCallOut(p.getUniqueId(), now());
    }

    /** "Come out, come out!": nobody is looked for any more, and whoever still hides has won. */
    public void callOut(Player p) {
        if (!mayCallOut(p)) {
            return;
        }
        for (HideRound.Member m : round.members()) {
            Player to = player(m);
            if (to != null) {
                close(to);
                to.sendMessage(Text.of(HideText.CALLED));
                to.playSound(to.getLocation(), Sound.ITEM_GOAT_HORN_SOUND_0, 0.7f, 1.4f);
            }
        }
        handle(round.callOut(p.getUniqueId(), now()));
    }

    // ---- what happened -------------------------------------------------------------------------------------------

    private void handle(List<HideRound.Event> events) {
        for (HideRound.Event ev : events) {
            if (round == null) {
                return;
            }
            switch (ev.kind()) {
                case SEEKING -> seeking();
                case FOUND -> found(ev.who(), ev.by());
                case NEW_SEEKER -> {
                    Player p = Bukkit.getPlayer(ev.who());
                    if (p != null) {
                        show.title(p, HideText.NEW_SEEKER, "", 0, 40, 10);
                        show.looksNow(p);
                    }
                }
                case ENDED -> ended();
                case DONE -> finish(true);
            }
        }
    }

    private void seeking() {
        for (HideRound.Member m : round.members()) {
            Player p = player(m);
            if (p == null) {
                continue;
            }
            show.unblind(p);
            setOut.put(m.id(), p.getLocation());
            show.title(p, HideText.READY, m.id().equals(round.seeker()) ? HideText.GO_FIND : HideText.READY_SMALL, 0, 30, 10);
            p.playSound(p.getLocation(), Sound.ITEM_GOAT_HORN_SOUND_0, 0.7f, 1.2f);
        }
    }

    private void found(UUID who, UUID by) {
        HideRound.Member h = round.member(who);
        HideRound.Member f = round.member(by);
        double[] at = feet(h);
        if (at != null) {
            show.found(world, at[0], at[1], at[2]);
        }
        if (h.npc()) {
            helpers.found(who);
        }
        Player hp = player(h);
        if (hp != null) {
            show.title(hp, HideText.FOUND_YOU, HideText.HELP_NOW, 0, 40, 10);
            if (round.phase() == HideRound.Phase.SEEK) {
                show.looksNow(hp);
            }
        }
        Player fp = f == null ? null : player(f);
        if (fp != null) {
            show.title(fp, HideText.youFound(h.name()), "", 0, 30, 10);
        }
        tell(HideText.found(f == null ? "?" : f.name(), h.name()));
    }

    private void tell(String line) {
        for (HideRound.Member m : round.members()) {
            Player p = player(m);
            if (p != null) {
                p.sendMessage(Text.of(line));
            }
        }
    }

    /** Everybody found, or the hiders won: they glow and sparkle where they are. */
    private void ended() {
        HideRound r = round;
        endedAt = now();
        show.noPictures();
        boolean all = r.outcome() == HideRound.Outcome.ALL_FOUND;
        if (!all && r.outcome() != HideRound.Outcome.TIME_UP) {
            r.abandon(now()); // too few left to play
            stopped();
            finish(true);
            return;
        }
        HideRound.Member seeker = r.member(r.seeker());
        for (HideRound.Member m : r.members()) {
            Player p = player(m);
            if (p == null) {
                continue;
            }
            show.unblind(p);
            boolean won = m.role() == HideRound.Role.HIDER;
            show.title(p, all ? HideText.ALL_FOUND : won ? HideText.HIDERS_WIN : OutText.LOOK_THERE,
                    all ? HideText.wellDone(seeker.name()) : won ? HideText.HIDERS_WIN_SMALL : OutText.FOLLOW, 0, 50, 15);
            p.playSound(p.getLocation(), all ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.ENTITY_FIREWORK_ROCKET_TWINKLE,
                    all ? 0.7f : 0.9f, all ? 1.2f : 1.0f);
        }
        if (all) {
            double[] at = feet(seeker);
            if (at != null) {
                show.everybodyFound(world, at[0], at[1], at[2]);
            }
            return;
        }
        int glow = (int) (r.left(now()) / 50) + GLOW_MORE;
        for (HideRound.Member h : r.hidden()) {
            Player p = player(h);
            if (p != null) {
                show.glow(p, glow);
            }
        }
        helpers.reveal(glow);
    }

    private void stopped() {
        for (HideRound.Member m : round.members()) {
            Player p = player(m);
            if (p != null) {
                p.sendActionBar(Text.of(HideText.STOPPED));
            }
        }
    }

    /** The round is over: everything back to everybody, the helpers home, and the screen again for the leader. */
    private void finish(boolean again) {
        HideRound r = round;
        if (r == null) {
            return;
        }
        round = null;
        List<UUID> were = new ArrayList<>();
        for (HideRound.Member m : r.members()) {
            if (!m.npc() && m.role() != HideRound.Role.OUT) { // who left earlier has everything back long since
                release(m.id(), Bukkit.getPlayer(m.id()));
                were.add(m.id());
            }
        }
        back.all(Bukkit::getPlayer);
        helpers.clear();
        lastGood.clear();
        trouble.clear();
        began.clear();
        if (again && leader != null && r.in(leader)) {
            next = leader;
            nextUntil = now() + SCREEN_TRY_MS;
            rest(were);
            screenAgain();
        }
    }

    /** The leader's screen after a round, as soon as it can open: never over a stack on the cursor or a chest. */
    private void screenAgain() {
        Player p = next == null ? null : Bukkit.getPlayer(next);
        if (next == null) {
            return;
        }
        if (p == null || !free(p) || !leads(p) || now() > nextUntil) {
            next = null;
            return;
        }
        PlayTogether t = PlayTogether.of(games());
        if (t == null ? p.getItemOnCursor().isEmpty() : t.handsFree(p, true)) {
            next = null;
            screen(p, null);
        }
    }

    boolean comesBack(UUID leader) {
        return leader.equals(next);
    }

    // ---- between two rounds ---------------------------------------------------------------------------------------

    /** {@code were} played, and the leader chooses the next round: in a cave it stays bright, and nobody is hurt yet. */
    private void rest(List<UUID> were) {
        restUntil = now() + OutRules.REST_MS;
        restLeader = leader;
        for (UUID id : were) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && free(p)) {
                resting.add(id);
                back.owe(id, OutBack.What.SIGHT, x -> unsight(id, x));
                sight(p);
            }
        }
    }

    /** While the leader has the screen, and no longer than a minute. */
    private void resting() {
        if (resting.isEmpty()) {
            return;
        }
        Player l = restLeader == null ? null : Bukkit.getPlayer(restLeader);
        if (now() > restUntil || l == null || !comesBack(restLeader) && GameMenu.gameOnScreen(l) != this) {
            endRest();
            return;
        }
        for (UUID id : List.copyOf(resting)) {
            Player p = Bukkit.getPlayer(id);
            if (p == null || !free(p)) {
                unrest(id);
            } else {
                grace.put(id, now() + OutRules.GRACE_MS);
                sight(p);
            }
        }
    }

    private void unrest(UUID id) {
        if (resting.remove(id)) {
            back.release(id, Bukkit.getPlayer(id));
        }
    }

    private void endRest() {
        List.copyOf(resting).forEach(this::unrest);
    }

    /** {@code id} hits somebody or something after a round: then they can be hit again too. */
    void hits(UUID id) {
        if (!in(id) && grace.remove(id) != null) {
            unrest(id);
        }
    }

    /** Whoever can't see the leader's screen sees a picture of what is coming. */
    private void choosing() {
        for (Map.Entry<UUID, Integer> e : List.copyOf(choosing.entrySet())) {
            Player l = Bukkit.getPlayer(e.getKey());
            int s = e.getValue();
            if (l == null || playing() || GameMenu.gameOnScreen(l) != this || s >= WAIT_PICTURE * WAIT_PICTURES) {
                choosing.remove(e.getKey());
                continue;
            }
            choosing.put(e.getKey(), s + 1);
            for (Player m : everybody(l)) {
                if (!m.equals(l) && near(l, m) && GameMenu.gameOnScreen(m) == null) {
                    m.sendActionBar(Text.of(OutText.CHOOSING));
                    if (s % WAIT_PICTURE == 0) {
                        show.picture(m, Material.SPYGLASS, Sound.BLOCK_NOTE_BLOCK_CHIME, 1.4f, true);
                    }
                }
            }
        }
    }

    /** The round (if any) ends now, with nothing to cheer about. */
    void endNow(boolean tell) {
        if (round == null) {
            return;
        }
        round.abandon(now());
        if (tell) {
            stopped();
        }
        finish(false);
    }

    /** {@code id} is out of the round, however it came; the others play on if they can. */
    void out(UUID id, Player p, boolean tell) {
        HideRound r = round;
        if (r == null || !r.in(id)) {
            return;
        }
        List<HideRound.Event> ev = r.leave(id, now());
        release(id, p);
        if (tell && p != null) {
            p.sendActionBar(Text.of(OutText.OUT));
        }
        handle(ev);
    }

    /** Everything a round did to {@code id} undone. Twice is once. */
    private void release(UUID id, Player p) {
        back.release(id, p);
        if (p != null && p.getRemainingAir() < p.getMaximumAir()) {
            p.setRemainingAir(p.getMaximumAir()); // in a round one dives longer than one could
        }
        lastGood.remove(id);
        trouble.remove(id);
        landed.remove(id);
        shown.remove(id);
        grace.put(id, now() + OutRules.GRACE_MS);
    }

    // ---- once a second -------------------------------------------------------------------------------------------

    private void second() {
        veil.second();
        choosing();
        HideRound r = round;
        if (r == null) {
            resting();
            return;
        }
        for (HideRound.Member m : r.members()) {
            if (m.npc() && m.role() != HideRound.Role.OUT && !helpers.present(m.id())) {
                handle(r.leave(m.id(), now()));
                if (round != r) {
                    return;
                }
            }
        }
        switch (r.phase()) {
            case COUNT -> counting(r);
            case SEEK -> seekingBar(r);
            case END -> {
                if (r.outcome() == HideRound.Outcome.TIME_UP) {
                    for (HideRound.Member h : r.hidden()) {
                        double[] at = feet(h);
                        if (at != null) {
                            show.sparkles(world, at[0], at[1], at[2]);
                        }
                    }
                }
                if (OutRules.seenTheEnd(r.outcome() == HideRound.Outcome.ALL_FOUND, now() - endedAt, settings().endMs(),
                        leadThere(r))) {
                    r.abandon(now());
                    finish(true);
                    return;
                }
            }
            default -> {
            }
        }
        List<UUID> hidden = new ArrayList<>();
        List<Player> lookers = new ArrayList<>();
        for (HideRound.Member m : r.members()) {
            Player p = player(m);
            if (p == null) {
                continue;
            }
            sight(p);
            if (r.playing() && m.role() == HideRound.Role.HIDER) {
                hidden.add(m.id());
                show.noGlow(p);
            } else {
                lookers.add(p);
            }
        }
        pets.look(world, box(), hidden, lookers);
    }

    /** Sparkles from everybody who looked to everybody they haven't found. True: one of them has been to each already. */
    private boolean leadThere(HideRound r) {
        boolean all = true;
        for (HideRound.Member h : r.hidden()) {
            double[] to = feet(h);
            boolean met = to == null;
            for (HideRound.Member m : r.members()) {
                Player p = m.role() == HideRound.Role.HIDER ? null : player(m);
                if (p == null || to == null) {
                    continue;
                }
                Location at = p.getLocation();
                double away = Math.sqrt(Math.pow(at.getX() - to[0], 2) + Math.pow(at.getY() - to[1], 2) + Math.pow(at.getZ() - to[2], 2));
                met |= away < OutRules.MET;
                show.path(p, at, to, away);
            }
            all &= met;
        }
        return all;
    }

    private void counting(HideRound r) {
        int n = HideRules.shown(r.left(now()));
        Player looks = Bukkit.getPlayer(r.seeker());
        for (HideRound.Member m : r.members()) {
            Player p = player(m);
            if (p == null) {
                continue;
            }
            if (m.id().equals(r.seeker())) {
                show.blind(p);
                show.title(p, "&e&l" + n, HideText.COUNTING, 0, 25, 0);
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1.0f, n <= 3 ? 1.6f : 1.0f);
            } else {
                show.bar(p, HideText.hideBar(n));
                if (looks != null && looks.getWorld() == p.getWorld()
                        && OutRules.run(settings().countSeconds() - n, n, looks.getLocation().distance(p.getLocation()))) {
                    show.title(p, OutText.RUN, "", 0, 30, 10); // still here? Nobody but them sees or hears it
                    show.picture(p, Material.LEATHER_BOOTS, Sound.ENTITY_HORSE_GALLOP, 1.6f, true);
                }
                if (n <= 3) {
                    p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.7f, 1.6f);
                }
            }
        }
    }

    /** The bar of faces and the clock; and, once a round, the horn before whoever may end the looking. */
    private void seekingBar(HideRound r) {
        int[] faces = r.faces();
        String line = HideText.seekBar(faces[0], faces[1], HideRules.clock(r.left(now())));
        for (HideRound.Member m : r.members()) {
            Player p = player(m);
            if (p == null) {
                continue;
            }
            boolean may = r.mayCallOut(m.id(), now());
            show.bar(p, may ? line + OutText.KEY : line);
            if (may && shown.add(m.id())) {
                show.picture(p, Material.GOAT_HORN, Sound.ITEM_GOAT_HORN_SOUND_0, 1.5f, true);
            }
        }
    }

    // ---- to see in the dark ----------------------------------------------------------------------------------------

    private void sight(Player p) {
        UUID id = p.getUniqueId();
        switch (OutRules.sight(settings().nightSight(), sighted.contains(id), sightLeft(p),
                p.getEyeLocation().getBlock().getLightLevel())) {
            case GIVE -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, OutRules.SIGHT_TICKS, 0, false, false, false));
                sighted.add(id);
            }
            case TAKE -> unsight(id, p);
            case LEAVE -> {
            }
        }
    }

    private void unsight(UUID id, Player p) {
        if (sighted.remove(id) && p != null && OutRules.takesSight(true, sightLeft(p))) {
            p.removePotionEffect(PotionEffectType.NIGHT_VISION);
        }
    }

    private static int sightLeft(Player p) {
        PotionEffect e = p.getPotionEffect(PotionEffectType.NIGHT_VISION);
        return e == null ? 0 : e.isInfinite() ? -1 : e.getDuration();
    }

    // ---- what the guard tells -------------------------------------------------------------------------------------

    /** Somebody was taken to {@code to} by a command or a plugin: outside the playground they are out of the round. */
    void taken(Player p, Location to) {
        if (in(p.getUniqueId()) && !ours(to)) {
            out(p.getUniqueId(), p, true);
        }
    }

    void worldChanged(Player p) {
        unrest(p.getUniqueId());
        veil.worldChanged(p.getUniqueId());
        out(p.getUniqueId(), p, true);
    }
}
