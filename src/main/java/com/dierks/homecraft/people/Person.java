package com.dierks.homecraft.people;

/**
 * Somebody of HCM's own: a person with a painted skin, hair, a hat and clothes in the pack ({@code pack.PeopleArt}), for
 * whoever is drawn it. Everybody else sees the figure as it is dressed without the pack. Pure: names only.
 *
 * @param id    their name in the pack: {@code santa}. The skin is {@code hcm:entity/people/<id>}
 * @param slim  three-pixel arms, else four
 * @param head  whether something is worn on the head, {@code hcm:person_<id>_head}: hair, a beard, a hat, the eyelids
 * @param body  whether something rides on the body, {@code hcm:person_<id>_body}: a round belly, a sack
 * @param hand  whether something is in the right hand, {@code hcm:person_<id>_hand}, and nothing in the left (but for {@code both}); otherwise the
 *              figure keeps what it holds
 * @param both  whether the same is in the left hand too: sleeves
 * @param chest the equipment asset over the body and the arms ({@code hcm:<chest>}), or null
 * @param legs  the one over the hips and the legs, or null
 * @param feet  the one over the feet, or null
 */
public record Person(String id, boolean slim, boolean head, boolean body, boolean hand, boolean both, String chest, String legs,
                     String feet) {

    public Person(String id, boolean slim, boolean head, boolean body, boolean hand, String chest, String legs, String feet) {
        this(id, slim, head, body, hand, false, chest, legs, feet);
    }

    /** The skin as a texture's name: the game puts {@code textures/} and {@code .png} round it. */
    public String skin() {
        return "entity/people/" + id;
    }

    public String headModel() {
        return "person_" + id + "_head";
    }

    public String bodyModel() {
        return "person_" + id + "_body";
    }

    public String handModel() {
        return "person_" + id + "_hand";
    }
}
