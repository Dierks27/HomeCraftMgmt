package com.dierks.homecraft.people;

import java.util.List;
import java.util.stream.Stream;

/**
 * Everybody of HCM's own ({@link Person}). Their art is {@code pack.PeopleArt}'s, a class each; {@link PeopleLooks} puts it on
 * a figure.
 *
 * <p><b>Pip is still Pip:</b> the owner's daughter says hi to him every time she sees him, so he may be drawn finer but never
 * made a stranger. His built-in skin, his name and his settings stay as they always were; {@code PeopleTest} pins it.
 */
public final class People {

    /** Santa ({@code ClubSanta}). */
    public static final Person SANTA = new Person("santa", false, true, true, true, "person_santa", null, "person_santa");
    /**
     * Lady Thimble, the castle's princess and hostess. Her gown's name begins with {@code dress_}: CraftBridge Client gives it a
     * skirt, and with its waistband her long hair. Her sleeves and hands are in her hands, and her slippers on her skin.
     */
    public static final Person THIMBLE = new Person("thimble", true, true, false, true, true, "dress_thimble", "dress_thimble",
            null);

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
