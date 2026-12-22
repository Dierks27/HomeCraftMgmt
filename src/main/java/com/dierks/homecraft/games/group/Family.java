package com.dierks.homecraft.games.group;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who follows whom (0.67.0): "Lilah follows Dad", set up once by an admin and kept. Pure; {@link PlayTogether} keeps
 * its {@link #encode text} in {@code hcm_meta} ({@code gen.group.family}), so it survives a restart and a reload.
 *
 * <p>A player follows at most one other; anyone may be followed by several. Following never runs in a circle
 * ({@link #follow} refuses one), so "the one they follow" always leads somewhere.
 */
public final class Family {

    /** Why a link can't be made. */
    public enum No {
        SELF("A player can't follow themselves."),
        CIRCLE("That would go round in a circle: they already follow that player.");

        private final String message;

        No(String message) {
            this.message = message;
        }

        public String message() {
            return message;
        }
    }

    private final Map<UUID, UUID> follows = new LinkedHashMap<>();

    /** {@code follower} follows {@code followed} from now on (instead of anyone they followed before). */
    public No follow(UUID follower, UUID followed) {
        if (follower == null || followed == null || follower.equals(followed)) {
            return No.SELF;
        }
        UUID up = followed;
        for (int i = 0; up != null && i <= follows.size(); i++) {
            if (up.equals(follower)) {
                return No.CIRCLE;
            }
            up = follows.get(up);
        }
        follows.put(follower, followed);
        return null;
    }

    /** {@code follower} follows nobody. Returns whether they did. */
    public boolean unfollow(UUID follower) {
        return follower != null && follows.remove(follower) != null;
    }

    /** The one {@code follower} follows, or {@code null}. */
    public UUID followed(UUID follower) {
        return follower == null ? null : follows.get(follower);
    }

    /** Everyone who follows {@code followed}, in the order the links were made. */
    public List<UUID> followers(UUID followed) {
        List<UUID> out = new ArrayList<>();
        if (followed != null) {
            for (Map.Entry<UUID, UUID> e : follows.entrySet()) {
                if (e.getValue().equals(followed)) {
                    out.add(e.getKey());
                }
            }
        }
        return out;
    }

    /** Every link, follower to followed. */
    public Map<UUID, UUID> all() {
        return new LinkedHashMap<>(follows);
    }

    /** "follower>followed;follower>followed". */
    public String encode() {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<UUID, UUID> e : follows.entrySet()) {
            if (b.length() > 0) {
                b.append(';');
            }
            b.append(e.getKey()).append('>').append(e.getValue());
        }
        return b.toString();
    }

    /** Read {@link #encode}'s text over what is here; anything unreadable is skipped. */
    public void decode(String text) {
        follows.clear();
        if (text == null || text.isBlank()) {
            return;
        }
        for (String part : text.split(";")) {
            String[] two = part.trim().split(">");
            if (two.length != 2) {
                continue;
            }
            try {
                follow(UUID.fromString(two[0].trim()), UUID.fromString(two[1].trim()));
            } catch (IllegalArgumentException ignored) {
                // a bad id: that link is skipped
            }
        }
    }
}
