package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.gen.api.BlockOp;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.engine.Person;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The castle's building life and its door, tick by tick on a fake world: an empty box is claimed and built block for block
 * to its plan; a box with one block in it is left untouched and the castle stays closed; nobody comes in before a passed
 * check; damage is healed at the next start; a check waits until the castle is empty; and the admin's lines say what is so.
 */
class CastleServiceTest {

    private static final UUID LILAH = FakeCastleHost.id("Lilah");
    private static final UUID DAD = FakeCastleHost.id("Dad");
    private static final UUID GRAN = FakeCastleHost.id("Gran");
    private static final Box BOX = CastleSettings.defaults().box();

    private final FakeWorldPort world = new FakeWorldPort(FakeCastleHost.WORLD);
    private final FakeCastleHost host = new FakeCastleHost(world);
    private CastleService service;
    private long ticks;

    private CastleService begin() {
        service = new CastleService(host);
        host.onBack = service::left;
        service.start();
        return service;
    }

    private void run(int n) {
        for (int i = 0; i < n; i++) {
            if (ticks++ % 20 == 0) {
                service.check();
            }
            host.now += 50;
            service.tick();
        }
    }

    private void built() {
        for (int i = 0; i < 3000 && !service.open() && service.closedWhy() == null; i++) {
            run(1);
        }
        assertTrue(service.open(), "built and checked: " + service.statusLines() + host.logs);
    }

    /** How many blocks of the box aren't the plan's. */
    private long differences() {
        long n = world.count(BOX) - service.site().plan().ops().size();
        for (BlockOp op : service.site().plan().ops()) {
            n += world.at(op.x(), op.y(), op.z()).equals(service.site().plan().blockOf(op)) ? 0 : 1;
        }
        return Math.abs(n);
    }

    @Test
    void anEmptyBoxIsClaimedAndBuiltToItsPlanAndOnlyThenOpens() {
        begin();
        assertEquals(CastleText.FIXING, service.joinRefusal(LILAH), "nobody comes in before a passed check");
        assertNotNull(service.joined(LILAH), "nor by arriving anyway");
        assertEquals(List.of(), service.visitors());
        built();
        assertEquals("games,7936,144,8544,80,64,96", host.claim, "claimed once it was counted empty");
        assertEquals(0, differences(), "block for block");
        assertNull(service.joinRefusal(LILAH));
        assertTrue(world.tickets.isEmpty(), "no chunk is kept loaded afterwards");
        long writes = world.writes;
        run(100);
        assertEquals(writes, world.writes, "and nothing is written once it stands");
        assertTrue(String.join("\n", host.logs).contains("built and checked"), host.logs.toString());
    }

    @Test
    void aBoxWithOneBlockInItIsLeftUntouchedAndStaysClosedUntilAnAdminSaysSo() {
        world.put(BOX.minX() + 3, BOX.minY() + 5, BOX.minZ() + 90, "minecraft:oak_planks");
        begin();
        run(200);
        assertFalse(service.open());
        assertNotNull(service.closedWhy());
        assertTrue(service.closedWhy().contains("1 block that aren't"), service.closedWhy());
        assertTrue(service.closedWhy().contains("7939,149,8634"), "and where: " + service.closedWhy());
        assertEquals(0, world.writes, "nothing was touched");
        assertNull(host.claim, "nothing was claimed");
        assertEquals(CastleText.CLOSED, service.joinRefusal(LILAH));
        assertTrue(CastleAdmin.lines(service, "claim", new String[]{"claim"}, "").get(1).contains("claim confirm"));
        List<String> said = CastleAdmin.lines(service, "claim", new String[]{"claim", "confirm"}, "");
        assertTrue(said.get(0).contains("Claimed"), said.toString());
        built();
        assertEquals(0, differences(), "the stray block is gone with the build the admin asked for");
    }

    @Test
    void damageIsHealedAtTheNextStartBeforeAnyoneIsLetIn() {
        begin();
        built();
        CastleSite.Cell bell = service.site().cell("bell");
        world.put(bell.x(), bell.y(), bell.z(), "minecraft:air");
        world.put(BOX.minX() + 40, BOX.minY() + 17, BOX.minZ() + 80, "minecraft:tnt");
        service.stop();
        begin();
        assertNotNull(service.joinRefusal(LILAH), "closed until this start's own check");
        built();
        assertEquals(0, differences(), "healed");
        assertTrue(world.log.size() > 2 && world.log.subList(world.log.size() - 2, world.log.size()).stream()
                .anyMatch(s -> s.contains("bell")), "only what differed was written");
    }

    /**
     * 0.70.0's castle (plan 1) had four wild plants where golden bushes come, no lights where the animals watch the fireworks,
     * stairs for seats; and up to 0.75.2 there was a high shelf of slabs for the menu. Only those
     * blocks change in one that stands already.
     */
    @Test
    void aCastleThatStandsAlreadyIsBroughtUpToDateBlockByBlock() {
        begin();
        built();
        world.put(BOX.minX() + 37, BOX.minY() + 16, BOX.minZ() + 77, "minecraft:wildflowers[facing=north,flower_amount=2]");
        world.put(BOX.minX() + 43, BOX.minY() + 16, BOX.minZ() + 69, "minecraft:short_grass");
        world.put(BOX.minX() + 43, BOX.minY() + 16, BOX.minZ() + 71, "minecraft:lily_of_the_valley");
        world.put(BOX.minX() + 43, BOX.minY() + 16, BOX.minZ() + 75, "minecraft:oxeye_daisy");
        CastleSite site = service.site();
        int old = 4;
        for (CastleSite.Spot s : site.friends()) {
            world.put((int) Math.floor(s.x()), (int) Math.floor(s.y()) + 1, (int) Math.floor(s.z()), "minecraft:air");
            old++;
        }
        List<CastleSite.Seat> seats = new java.util.ArrayList<>(site.stools());
        seats.addAll(site.benches());
        for (CastleSite.Seat s : seats) {
            world.put(s.at().x(), s.at().y(), s.at().z(), "minecraft:cherry_stairs[facing=west,half=bottom,shape=straight,waterlogged=false]");
            old++;
        }
        for (CastleSite.Cell c : site.foods()) {
            world.put(c.x(), c.y() + 1, c.z(), "minecraft:cherry_slab[type=top,waterlogged=false]");
            old++;
        }
        assertEquals(4 + 6 + 48 + 8, old);
        service.stop();
        long before = world.writes;
        begin();
        built();
        assertEquals(0, differences());
        assertEquals(old, world.writes - before, "those blocks, and no other is touched");
        assertEquals("games,7936,144,8544,80,64,96", host.claim, "it is the castle's box as before");
    }

    @Test
    void visitorsAreCountedAndACheckWaitsUntilTheyAreGone() {
        begin();
        built();
        CastleSite.Spot first = service.arrival();
        assertEquals(service.site().arrival(0), first, "the first to come has the best view");
        assertNull(service.joined(LILAH));
        assertEquals(service.site().arrival(1), service.arrival(), "the next stands beside her");
        assertEquals(CastleText.ALREADY_IN, service.joinRefusal(LILAH));
        assertNull(service.joined(DAD));
        assertEquals(CastleText.full(2), service.joinRefusal(GRAN), "full");
        assertEquals(List.of(LILAH, DAD), service.visitors());
        world.put(BOX.minX() + 40, BOX.minY() + 20, BOX.minZ() + 80, "minecraft:tnt");
        assertTrue(service.requestRebuild().contains("when it is empty"));
        run(200);
        assertEquals(1, differences(), "never round a visitor");
        assertTrue(service.open(), "and they may still come and go");
        service.left(LILAH);
        run(40);
        assertEquals(1, differences());
        service.left(DAD);
        run(400);
        assertEquals(0, differences(), "once it is empty");
        assertEquals(service.site().arrival(0), service.arrival(), "and the best view is free again");
    }

    @Test
    void someoneComingInAsACheckBeginsPutsItOff() {
        begin();
        built();
        service.requestRebuild();
        run(21);
        assertNotNull(service.job(), "a check is on");
        assertNull(service.joined(LILAH), "she still comes in: it has passed one in this run");
        assertNull(service.job(), "and the check makes way");
        run(100);
        assertNull(service.job());
        service.left(LILAH);
        run(21);
        assertNotNull(service.job(), "and is done when she has gone");
    }

    @Test
    void aBoxThatMayNotStandThereClosesAndSaysHowToMoveIt() {
        host.regionProblems = List.of("castle is only 8 blocks from floor_is_lava");
        begin();
        run(40);
        assertTrue(service.closedWhy().contains("only 8 blocks from floor_is_lava"), service.closedWhy());
        assertTrue(service.closedWhy().contains("games.castle.origin"));
        assertEquals(0, world.writes);
        host.regionProblems = List.of();
        assertTrue(service.requestRebuild().contains("opens again"));
        built();
    }

    @Test
    void aWorldOrDatabaseThatIsntThereIsWaitedFor() {
        host.worlds.clear();
        begin();
        run(60);
        assertNull(service.closedWhy(), "not an error: it waits");
        assertTrue(String.join("\n", service.statusLines()).contains("isn't loaded"), service.statusLines().toString());
        host.worlds.put(FakeCastleHost.WORLD, world);
        host.claimFails = true;
        run(60);
        assertTrue(String.join("\n", service.statusLines()).contains("claim can't be read"));
        assertEquals(0, world.writes);
        host.claimFails = false;
        built();
    }

    @Test
    void aBuildThatCanNeverPassClosesAfterThreeTriesAndNobodyIsInside() {
        CastleSite plan = CastlePlanner.plan(BOX);
        world.sticky.add(FakeWorldPort.pos(plan.cell("bell").x(), plan.cell("bell").y(), plan.cell("bell").z()));
        begin();
        for (int i = 0; i < 6000 && service.closedWhy() == null; i++) {
            run(1);
        }
        assertNotNull(service.closedWhy());
        assertTrue(service.closedWhy().contains("couldn't be built"), service.closedWhy());
        assertEquals(CastleText.CLOSED, service.joinRefusal(LILAH));
        assertTrue(world.tickets.isEmpty());
    }

    @Test
    void whoStandsWhereItIsBuiltIsMovedFirst() {
        host.people.put(DAD, new Person(DAD, "Dad", FakeCastleHost.WORLD, BOX.minX() + 5, BOX.minY() + 5,
                BOX.minZ() + 5, null, null));
        host.people.put(GRAN, new Person(GRAN, "Gran", "world", BOX.minX() + 5, BOX.minY() + 5, BOX.minZ() + 5, null,
                null));
        begin();
        built();
        assertEquals(List.of(DAD), host.toSafety, "only who stood in the box, in its world");
    }

    @Test
    void aMovedCastleIsAnotherCastle() {
        begin();
        built();
        assertTrue(service.builtWith(host.settings, "games"));
        CastleSettings moved = new CastleSettings(true, List.of(9104, 144, 8544), 2, 60, true, true, 2, 6);
        assertFalse(service.builtWith(moved, "games"), "another corner: visitors go back, then a new one starts");
        assertFalse(service.builtWith(host.settings, "other"), "another world too");
        assertTrue(service.builtWith(new CastleSettings(true, CastleSettings.ORIGIN, 9, 30, true, true, 2, 6), "games"),
                "how many may come and how long they may rest is read as it goes");
    }

    @Test
    void theAdminsLinesSayWhatIsSo() {
        assertTrue(CastleAdmin.lines(null, "status", new String[0], "it is switched off").get(1)
                .contains("Not running: it is switched off"));
        assertTrue(CastleAdmin.lines(null, "rebuild", new String[0], "x").get(0).contains("isn't running"));
        assertEquals(CastleAdmin.HELP, CastleAdmin.lines(null, "dance", new String[0], "x"));
        assertNotNull(CastleAdmin.tpRefusal(null, true, "x"));
        begin();
        assertEquals(CastleAdmin.TP_NOT_BUILT, CastleAdmin.tpRefusal(service, true, null));
        built();
        assertNull(CastleAdmin.tpRefusal(service, true, null));
        List<String> status = CastleAdmin.lines(service, "status", new String[0], null);
        assertTrue(status.get(1).contains("x 7936..8015, y 144..207, z 8544..8639"), status.toString());
        assertTrue(status.get(2).contains(service.site().plan().hash()), status.toString());
        assertTrue(status.get(3).contains("0/2 visiting"), status.toString());
        assertTrue(CastleAdmin.lines(service, "claim", new String[]{"claim"}, null).get(0).contains("is claimed"));
    }
}
