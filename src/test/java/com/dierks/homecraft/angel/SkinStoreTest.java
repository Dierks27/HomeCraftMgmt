package com.dierks.homecraft.angel;

import com.dierks.homecraft.pack.DressArt;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkinStoreTest {

    private final List<Runnable> elsewhere = new ArrayList<>();
    private final List<String> read = new ArrayList<>();
    private final List<String> log = new ArrayList<>();

    private static URL url(String s) throws IOException {
        return URI.create(s).toURL();
    }

    private void run() {
        List<Runnable> all = List.copyOf(elsewhere);
        elsewhere.clear();
        all.forEach(Runnable::run);
    }

    private SkinStore store(SkinStore.Reader r) {
        return new SkinStore(elsewhere::add, u -> {
            read.add(u.toString());
            return r.read(u);
        }, log::add);
    }

    private static byte[] skin(int w, int h) {
        int[] px = new int[w * h];
        Arrays.fill(px, 0xFFAA7755);
        return DressArt.png(px, w, h);
    }

    @Test
    void aSkinIsReadOnceAndNotOnTheMainThread() throws IOException {
        SkinStore s = store(u -> skin(64, 64));
        URL at = url("http://textures.minecraft.net/texture/abc");
        assertNull(s.get(at, false, 0));
        assertNull(s.get(at, false, 1), "asked for already");
        assertEquals(1, elsewhere.size());
        run();
        assertNotNull(s.get(at, false, 2));
        assertTrue(s.get(at, false, 2).picture().at(3, 3) == 0xFFAA7755);
        assertEquals(List.of("https://textures.minecraft.net/texture/abc"), read);
        assertEquals(List.of(), log);
    }

    @Test
    void noSkinIsNoTrouble() throws IOException {
        SkinStore wrong = store(u -> skin(16, 16));
        URL at = url("https://textures.minecraft.net/texture/abc");
        wrong.get(at, true, 0);
        run();
        assertNull(wrong.get(at, true, 5_000));
        assertEquals(0, elsewhere.size(), "not again at once");
        assertNull(wrong.get(at, true, SkinStore.AGAIN_MS + 1));
        assertEquals(1, elsewhere.size(), "but later");
        elsewhere.clear();
        for (SkinStore.Reader r : List.<SkinStore.Reader>of(u -> {
            throw new IOException("no network");
        }, u -> new byte[]{1, 2, 3})) {
            SkinStore s = store(r);
            s.get(at, false, 0);
            run();
            assertNull(s.get(at, false, 1));
        }
        assertEquals(3, log.size(), log.toString());
        SkinStore s = store(u -> skin(64, 64));
        assertNull(s.get(null, false, 0));
        assertNull(s.get(url("https://example.com/texture/abc"), false, 0), "and from nowhere else");
        assertEquals(0, elsewhere.size());
    }
}
