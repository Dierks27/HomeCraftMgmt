package com.dierks.homecraft.angel;

import com.dierks.homecraft.angel.SkinTints.Picture;
import com.dierks.homecraft.angel.SkinTints.Skin;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.net.URLConnection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * The skins of whoever is here, as pictures: read once from the game's own skin server, off the main thread, and kept by
 * their address. A skin that can't be had (no network, no skin, something that is no skin) is simply not there, and the
 * figure in the snow is a plainer one then ({@link AngelFigure}); it is asked for again the next time, not at once.
 */
final class SkinStore {

    /** The only place a skin is ever read from. */
    static final String HOST = "textures.minecraft.net";
    static final int TIMEOUT_MS = 6_000;
    static final int BIGGEST = 256 * 1024;
    static final int KEPT = 100;
    /** A skin that couldn't be had is asked for again after this long. */
    static final long AGAIN_MS = 60_000;

    /** Reads what is at an address. */
    interface Reader {
        byte[] read(URL from) throws IOException;
    }

    private final Executor elsewhere;
    private final Reader reader;
    private final Consumer<String> log;
    private final Map<String, Skin> kept = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Skin> eldest) {
            return size() > KEPT;
        }
    };
    private final Set<String> asked = new HashSet<>();
    private final Map<String, Long> failed = new LinkedHashMap<>();

    /** @param elsewhere runs a task off the main thread */
    SkinStore(Executor elsewhere, Reader reader, Consumer<String> log) {
        this.elsewhere = elsewhere;
        this.reader = reader;
        this.log = log;
    }

    private static String key(URL skin, boolean slim) {
        return skin.getPath() + (slim ? "|slim" : "");
    }

    /** The skin at {@code from}, or null: it isn't here (yet; it is fetched now). */
    synchronized Skin get(URL from, boolean slim, long now) {
        if (from == null || !HOST.equalsIgnoreCase(from.getHost())) {
            return null;
        }
        String key = key(from, slim);
        Skin s = kept.get(key);
        Long no = failed.get(key);
        if (s != null || asked.contains(key) || no != null && now - no < AGAIN_MS) {
            return s;
        }
        asked.add(key);
        try {
            elsewhere.execute(() -> fetch(key, from, slim, now));
        } catch (RuntimeException e) {
            asked.remove(key); // the plugin is stopping
        }
        return null;
    }

    private void fetch(String key, URL from, boolean slim, long now) {
        Skin s = null;
        String why = "it is no skin";
        try {
            Picture p = picture(reader.read(URI.create("https://" + HOST + from.getPath()).toURL()));
            s = Skin.fits(p) ? new Skin(p, slim) : null;
        } catch (IOException | RuntimeException e) {
            why = e.toString();
        }
        synchronized (this) {
            asked.remove(key);
            failed.remove(key);
            if (s != null) {
                kept.put(key, s);
                return;
            }
            failed.put(key, now);
        }
        log.accept("Snow angels: a skin couldn't be read (" + why + "); a plainer figure lies down for it");
    }

    static Picture picture(byte[] png) throws IOException {
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
        if (img == null) {
            throw new IOException("no picture");
        }
        int w = img.getWidth();
        int h = img.getHeight();
        if (w > 256 || h > 256) {
            throw new IOException("too big for a skin");
        }
        return new Picture(img.getRGB(0, 0, w, h, null, 0, w), w, h);
    }

    /** From the network, with a limit on how long it takes and how much there is. */
    static byte[] download(URL from) throws IOException {
        URLConnection c = from.openConnection();
        c.setConnectTimeout(TIMEOUT_MS);
        c.setReadTimeout(TIMEOUT_MS);
        try (InputStream in = c.getInputStream()) {
            byte[] all = in.readNBytes(BIGGEST + 1);
            if (all.length > BIGGEST) {
                throw new IOException("too much for a skin");
            }
            return all;
        }
    }
}
