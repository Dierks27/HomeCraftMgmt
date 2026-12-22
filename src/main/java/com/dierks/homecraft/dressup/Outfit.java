package com.dierks.homecraft.dressup;

import com.dierks.homecraft.dressup.Piece.Kind;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * What a player has on from the Wardrobe: at most one piece of each {@link Kind}. Never changes: putting a piece on or
 * taking one off gives another outfit. Pure.
 */
public final class Outfit {

    /** Nothing on. */
    public static final Outfit NONE = new Outfit(new EnumMap<>(Kind.class));

    private final EnumMap<Kind, Piece> worn;

    private Outfit(EnumMap<Kind, Piece> worn) {
        this.worn = worn;
    }

    /**
     * The outfit of these piece ids. An id nobody knows any more is left out; of two pieces of one kind the later in the
     * catalog stays (there is never more than one written, so this only settles a damaged record the same way each time).
     */
    public static Outfit of(Collection<String> ids) {
        EnumMap<Kind, Piece> worn = new EnumMap<>(Kind.class);
        if (ids != null) {
            for (Piece p : DressCatalog.ALL) {
                if (ids.contains(p.id())) {
                    worn.put(p.kind(), p);
                }
            }
        }
        return worn.isEmpty() ? NONE : new Outfit(worn);
    }

    /** The piece of this kind that is on, or {@code null}. */
    public Piece get(Kind kind) {
        return worn.get(kind);
    }

    /** Whether {@code piece} is on. */
    public boolean has(Piece piece) {
        return piece != null && piece.equals(worn.get(piece.kind()));
    }

    /** Whether nothing is on. */
    public boolean empty() {
        return worn.isEmpty();
    }

    /** This outfit with {@code piece} on (in place of whatever of its kind was). */
    public Outfit with(Piece piece) {
        EnumMap<Kind, Piece> next = new EnumMap<>(worn);
        next.put(piece.kind(), piece);
        return new Outfit(next);
    }

    /** This outfit with nothing of {@code kind} on. */
    public Outfit without(Kind kind) {
        if (!worn.containsKey(kind)) {
            return this;
        }
        EnumMap<Kind, Piece> next = new EnumMap<>(worn);
        next.remove(kind);
        return next.isEmpty() ? NONE : new Outfit(next);
    }

    /** The ids of what is on, in order. */
    public Set<String> ids() {
        Set<String> out = new TreeSet<>();
        for (Piece p : worn.values()) {
            out.add(p.id());
        }
        return out;
    }

    /** What is on, by kind. */
    public Map<Kind, Piece> pieces() {
        return java.util.Collections.unmodifiableMap(worn);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Outfit other && worn.equals(other.worn);
    }

    @Override
    public int hashCode() {
        return worn.hashCode();
    }

    @Override
    public String toString() {
        return "Outfit" + ids();
    }
}
