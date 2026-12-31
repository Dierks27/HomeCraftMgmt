package com.dierks.homecraft.pack;

import com.dierks.homecraft.football.sound.Clip;
import com.dierks.homecraft.football.sound.Clips;
import com.dierks.homecraft.football.sound.Noise;
import com.dierks.homecraft.football.sound.Speaker;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The sounds of the Parlor's big screen: the stadium and its announcer ({@link Speaker} plays them). The recordings are in the
 * jar as they go into the pack; only the list of them, {@code sounds.json}, is written here. An OGG of the owner's at the same
 * path stands in for ours.
 */
public final class FootballSound {

    public static final String LIST = "assets/" + ClubModels.NS + "/sounds.json";
    /** How far one could hear it, blocks: about 0.9 of it on the bar's stools, half of it at the other end of the room. */
    static final int FAR = 64;
    static final int WHISTLES = 2;

    private static final String DIR = "assets/" + ClubModels.NS + "/sounds/football/";
    private static final Pattern SOUND = Pattern.compile("(?:^|.*/)(" + DIR + "[a-z0-9_/]+\\.ogg)$");

    private static volatile Map<String, byte[]> read;

    private FootballSound() {
    }

    /** Each sound's name after {@code football.}, and its recordings: the game picks one of them. */
    static Map<String, List<String>> events() {
        Map<String, List<String>> out = new LinkedHashMap<>();
        for (Noise.What w : Noise.What.values()) {
            out.put(w.name, takes(w.name, w.takes));
        }
        out.put(Speaker.WHISTLE, takes(Speaker.WHISTLE, WHISTLES));
        for (Clip c : Clips.all()) {
            out.put(Speaker.HANK + c.id(), List.of("hank/" + c.id()));
        }
        return out;
    }

    private static List<String> takes(String name, int n) {
        List<String> out = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            out.add(name + "_" + i);
        }
        return out;
    }

    static String path(String recording) {
        return DIR + recording + ".ogg";
    }

    static Map<String, byte[]> files(Set<String> repainted) {
        Map<String, byte[]> all = read;
        if (all == null) {
            all = readAll();
            read = all;
        }
        Map<String, byte[]> out = new LinkedHashMap<>(all);
        out.keySet().removeAll(repainted);
        return out;
    }

    static Set<String> repaintedBy(Collection<String> paths) {
        Set<String> out = new TreeSet<>();
        for (String p : paths) {
            Matcher m = SOUND.matcher(p.replace('\\', '/'));
            if (m.matches()) {
                out.add(m.group(1));
            }
        }
        return out;
    }

    /** The files of ours that the owner's drop-in stands in for. */
    static Set<String> leftOut(Set<String> repainted) {
        Set<String> out = new TreeSet<>(repainted);
        out.removeIf(p -> !SOUND.matcher(p).matches());
        return out;
    }

    private static Map<String, byte[]> readAll() {
        Map<String, byte[]> out = new LinkedHashMap<>();
        StringBuilder list = new StringBuilder("{");
        for (Map.Entry<String, List<String>> e : events().entrySet()) {
            StringBuilder takes = new StringBuilder();
            for (String recording : e.getValue()) {
                byte[] ogg = ogg(recording);
                if (ogg != null) {
                    out.put(path(recording), ogg);
                    takes.append(takes.isEmpty() ? "" : ",").append("{\"name\":\"").append(ClubModels.NS).append(":football/").append(recording)
                            .append("\",\"stream\":false,\"attenuation_distance\":").append(FAR).append('}');
                }
            }
            if (!takes.isEmpty()) {
                list.append(list.length() == 1 ? "\n" : ",\n").append("\"football.").append(e.getKey()).append("\":{\"sounds\":[").append(takes).append("]}");
            }
        }
        out.put(LIST, list.append("\n}\n").toString().getBytes(StandardCharsets.UTF_8));
        return out;
    }

    private static byte[] ogg(String recording) {
        try (InputStream in = FootballSound.class.getResourceAsStream(Clips.FOLDER + recording + ".ogg")) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
