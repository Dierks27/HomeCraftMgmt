package com.dierks.homecraft.people;

import java.util.List;
import java.util.stream.Stream;

/**
 * Everybody of HCM's own ({@link Person}). Their art is {@code pack.PeopleArt}'s, a class each; {@link PeopleLooks} puts it on
 * a figure.
 *
 * <p><b>Pip is not here, and never will be:</b> he keeps the skin he has always had (the owner: "Please don't change Pip, she
 * has really grown to like him"). {@code PeopleTest} pins it.
 */
public final class People {

    /** Santa ({@code ClubSanta}). */
    public static final Person SANTA = new Person("santa", false, true, true, true, "person_santa", null, "person_santa");
    /** Lady Thimble, the castle's hostess. Her gown's name begins with {@code dress_}: CraftBridge Client gives it a skirt. */
    public static final Person THIMBLE = new Person("thimble", true, true, false, false, "dress_thimble", "dress_thimble",
            "shoes_glass");

    public static final List<Person> ALL = Stream.of(List.of(SANTA, THIMBLE), Regulars.ALL, CastlePeople.ALL)
            .flatMap(List::stream).toList();

    private People() {
    }

    /** The person of this id, or null. */
    public static Person get(String id) {
        for (Person p : ALL) {
            if (p.id().equals(id)) {
                return p;
            }
        }
        return null;
    }
}
