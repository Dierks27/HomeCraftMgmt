package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.dressup.Goal;
import com.dierks.homecraft.games.SkillLevel;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The castle's book: how each game is played, for a father to read aloud to somebody small. It is one book with a chapter for
 * everything; the one that lies beside a game begins with that game's chapter, the one in the hall with the list of them all
 * ({@link CastleBooks} has them stand there, and {@code /hcm castle rules} opens it anywhere).
 *
 * <p><b>How it is written.</b> Short, warm sentences that sound well read out, one thing in each, and few on a page (at most
 * {@value #LINES} lines of {@value #LETTERS} letters, which is what a page of the game's own book holds). They say
 * where a game is and what to do when somebody is stuck: whoever reads has never played it either. Whatever can be
 * counted comes from the games' own rules, so it can't go stale: a number written here by hand is a mistake.
 *
 * <p><b>What it never says</b>: where a jewel is, or that a search is helped along; and what happens once the bell is rung is
 * for them to find out.
 */
final class CastleBook {

    /** What a page holds. */
    static final int LINES = 14;
    static final int LETTERS = 19;

    /** A chapter: its word in {@code /hcm castle rules}, and how the list calls it. */
    enum Chapter {
        DANCE("The Dance"), TEA("The Tea Party"), CROWN("The Crown Game"), ANIMALS("The Three Animals"),
        ROSES("The Three Roses"), DRESS("Dressing Up"), UNICORN("The Unicorn"), HOME("Going Home");

        private final String title;

        Chapter(String title) {
            this.title = title;
        }

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        String title() {
            return title;
        }

        /** The chapter of a game. */
        static Chapter of(CastleActivity a) {
            return switch (a) {
                case BALL -> DANCE;
                case TEA -> TEA;
                case TIARA -> CROWN;
            };
        }

        /** The chapter of this word, or {@code null}. */
        static Chapter of(String id) {
            for (Chapter c : values()) {
                if (c.id().equalsIgnoreCase(id)) {
                    return c;
                }
            }
            return null;
        }
    }

    /**
     * What the owner's settings have to say in it.
     *
     * @param clues  whether clouds over the cushion show what the jewels are in
     * @param tiaras after so many hunts the Rose Tiara is one's own
     */
    record Facts(boolean clues, int tiaras) {

        static Facts shipped() {
            return new Facts(CastleSettings.defaults().cluePictures(), Goal.TIARA.target());
        }
    }

    /** One page: a title and what is said under it, sentence by sentence or two together. */
    record Page(String title, List<String> says) {
    }

    private CastleBook() {
    }

    private static Page page(String title, String... says) {
        return new Page(title, List.of(says));
    }

    private static final String[] NUMBERS = {"no", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
            "eleven", "twelve"};

    /** A small number in words. */
    static String count(int n) {
        return n >= 0 && n < NUMBERS.length ? NUMBERS[n] : Integer.toString(n);
    }

    private static String times(int n) {
        return n == 1 ? "once" : count(n) + " times";
    }

    // ---- what it says ---------------------------------------------------------------------------------------------------------

    static List<Page> pages(Chapter c, Facts f) {
        return switch (c) {
            case DANCE -> dance();
            case TEA -> tea();
            case CROWN -> crown(f);
            case ANIMALS -> animals();
            case ROSES -> roses();
            case DRESS -> dress();
            case UNICORN -> unicorn();
            case HOME -> home();
        };
    }

    private static List<Page> dance() {
        int rabbit = BallRules.size(SkillLevel.NORMAL, 0);
        int fox = BallRules.size(SkillLevel.HARD, 0);
        int then = BallRules.size(SkillLevel.HARD, fox);
        return List.of(
                page("The Dance", "The dance is Simon Says with your feet.", "You look where to step. Then you step there!",
                        "Where? Go into the hall and turn right."),
                page("How It Starts", "Tap a frog on the stage. Each has a song of its own.", "Pink shoes hop to a tile on the floor."
                        + " Go and stand on it.", "Now the dance begins!"),
                page("What to Do", "Step on the tile you were shown. The music plays on, and the big lamp shines a bit more.",
                        "A wrong tile only goes boop. You can walk over it, just don't stop there."),
                page("The Pictures", "The shoes say: now you step!", "The eye says: only look, don't step yet.",
                        "The eye with an arrow says: forgot it? Tap that frog to see it again."),
                page("The Turtle", "The next tile is always lit up. Just follow the shoes!", "The dance has " + count(BallRules.STEPS)
                        + " steps. Your very first one has only " + count(BallRules.LITTLE) + "."),
                page("The Rabbit", "The rabbit shows you " + count(rabbit) + " tiles. Look!", "Then you dance them by heart. Then come "
                        + count(BallRules.size(SkillLevel.NORMAL, rabbit)) + " more.", "Forgot? Just stand still. You see it again, and soon the"
                        + " tiles light up."),
                page("The Fox", "The fox shows you " + count(fox) + " tiles, and then " + count(then) + ". Remember them all!",
                        "Over the frog hang " + count(BallRules.BELLS) + " bells. A wrong step takes a bell. Asking to see it again takes one"
                                + " too."),
                page("No More Bells?", "Then the next mistake turns it into the rabbit's dance. You still get to the end!",
                        "Not sure? Stand still for a while. The fox shows it once more, and takes no bell."),
                page("Two Dancers", "Go in together. One stands on the pink shoes, one on the blue.",
                        "When one goes left, the other goes right.",
                        "Wait for each other. It goes on with both of you."),
                page("Two and the Fox", "You each see only half the steps.", "For the other half, watch your partner's feet and go"
                        + " the other way!", "Did only one of you pick the fox? Then the other one's tile lights up."),
                page("The End", "After the last step the tile in the middle turns to gold. Step on it!", "With two, you both do.",
                        "Then all the dancers bow to you."),
                page("Dancing Animals", "See the little theatre by the windows? Tap the tiny pig!", "Then animals come in and dance for you.",
                        "Tap one and it dances alone. Jump, and they all jump!"));
    }

    private static List<Page> tea() {
        return List.of(
                page("The Tea Party", "The animals are hungry!", "They show you what they would like, and you bring it to them.",
                        "Where? Go into the hall and turn left."),
                page("How It Starts", "Tap the table " + times(TeaRules.LAYING) + ". Each tap puts more things on it.",
                        "Animals hop onto the stools.", "Now tap the silver lid."),
                page("What to Do", "Look at the clouds over the animals. That is what they want.", "Tap that food on the long table by"
                        + " the wall. Now it is in your hand.", "Tap the animal, and it eats!"),
                page("And Then?", "Did they all eat? Then there is a new lid. Tap it, and they want something new!",
                        "Some animals want two things. Bring one, and then the other."),
                page("The Wrong Food?", "The animal shakes its head and giggles. That's fine.", "Go back and tap the right food. Now you"
                        + " have that one."),
                page("The Pictures", "A cloud with food says: this, please!", "A cloud with silver lids says: do you remember?",
                        "With the fox, an eye with an arrow says: tap a bell to see it again."),
                page("The Turtle", "The clouds stay open. You can always look again.", "They eat "
                        + times(courses(SkillLevel.EASY)) + ". Then there is cake!", "At your very first party they eat only "
                        + times(TeaRules.LITTLE.size()) + "."),
                page("The Rabbit", "The clouds close again. Can you remember?", "Forgot? Tap the animal, and it shows you. As often as"
                        + " you like!", "They eat " + times(courses(SkillLevel.NORMAL)) + "."),
                page("The Fox", "Each animal shows you only once. Wait, and you see it one more time.",
                        "They eat " + times(courses(SkillLevel.HARD)) + "!",
                        "Near the end, two swap seats. Remember who wants what!"),
                page("The Fox's Bells", "Tap one of the " + count(TeaRules.BELLS) + " bells, and they all show you again. Then that bell is"
                        + " gone.", "A wrong food takes a bell too.", "No mistakes, no second look? One comes back."),
                page("No More Bells?", "At first the clouds just stay open then.", "When they have eaten " + times(TeaRules.SAFE) + ", one"
                        + " more mistake ends the meal.", "But there is always cake!"),
                page("Had Enough?", "When they have eaten " + times(TeaRules.FOX_DONE) + ", there is a small cake on the table.", "Tap it"
                        + " twice, not too fast, and you stop there. Well done!"),
                page("For Two", "One of you can be a guest, but not with the fox.", "Tap a free seat with empty hands and pick a"
                        + " food. The other one brings it.", "Take a step to get up."),
                page("The End", "Here comes the cake! Tap yours " + times(TeaRules.BITES) + ", and it is all gone.",
                        "Then tap your cup. Clink! Cheers!"));
    }

    private static int courses(SkillLevel level) {
        return TeaRules.courses(level).size();
    }

    private static List<Page> crown(Facts f) {
        List<Page> out = new ArrayList<>(List.of(
                page("The Crown Game", "A cheeky parrot takes the crown!", "Its " + count(HuntRules.JEWELS) + " jewels fly off and hide.",
                        "Find them all, and the crown comes back!"),
                page("How It Starts", "The crown lies on a cushion in the hall.", "Tap it. Whoosh! There goes the parrot."),
                page("What to Do", "Look inside things! Tap a bush, a bookcase, a vase, a hat box or a toy chest.",
                        "Is a jewel in it? It flies back to the cushion.", "No? Look into another one.")));
        if (f.clues()) {
            out.add(page("The Pictures", "Look at the clouds over the cushion. Each has a jewel, and the kind of thing it hides in.",
                    "But which one? Nobody tells you!", "A white hand says: tap things like this."));
            out.add(page("Forgot It?", "Go back to the cushion. The clouds are still there.", "The first time, Lady Thimble shows you how"
                    + " to look inside things."));
        }
        out.addAll(List.of(
                page("The Turtle", "The jewels are not far off. You don't have to go upstairs or outside.", "The very first time only one"
                        + " jewel is gone."),
                page("The Rabbit", "The jewels can be in the whole castle: upstairs too, and out in the garden."),
                page("The Fox", f.clues() ? "The clouds show only the jewels, and not what they are in." : "This is the hardest one.",
                        "So look in the whole castle, inside everything!"),
                page("For Two", "Look together! What one finds is for both.", "Or one of you hides them, and the other one looks."),
                page("Hide Them!", "Before the game begins, tap the little jewel box by the cushion.", "Then tap "
                        + count(HuntRules.JEWELS) + " things, and a jewel goes into each.", "The other one looks away!"),
                page("The End", "All the jewels are back? The parrot brings the crown home.", "Tap the crown, and Lady Thimble crowns you!",
                        "Bring it back " + times(f.tiaras()) + ", and the Rose Tiara is yours.")));
        return out;
    }

    private static List<Page> animals() {
        return List.of(
                page("The Animals", "By each game sit a turtle, a rabbit and a fox.", "The turtle is easy. The rabbit is medium. The fox is"
                        + " hard."),
                page("Pick One", "Tap the turtle, and you play its game.", "Tap the rabbit or the fox, and they hop. Wait a moment, then tap"
                        + " the green button on top.", "Pick before you start! The one with the crown plays."),
                page("Too Hard?", "Tap the turtle, even in the middle. Soon it gets easier.", "Whoever picked the hard one has to tap the"
                        + " turtle too.", "What you pick is for everybody."));
    }

    private static List<Page> roses() {
        return List.of(
                page("The Three Roses", "Look up at the round window in the hall. There are " + count(CastleActivity.values().length) + " roses.",
                        "Finish a game, and its rose lights up.", "It stays lit. You don't have to do it all today."),
                page("Lady Thimble", "Lady Thimble lives here. She walks ahead and shows you a game to play.", "Her cloud shows which one it"
                        + " is.", "You don't have to follow her. Play what you like!"),
                page("A Pink Bud?", "That is a game you began. It still waits for you.", "Does Lady Thimble hold up its picture and a hand?"
                        + " Tap her, and she takes you there."),
                page("Flowers", "For every game you finish you get a flower.", "Take it out to the garden and tap an empty flower bed."
                        + " There it grows!",
                        "Tap a flower, and it sings."),
                page("All Three Lit?", "Shh, listen! Something up in the tower calls you.", "Lady Thimble shows you the way."
                        + " We won't tell you what it is!"));
    }

    private static List<Page> dress() {
        return List.of(
                page("Dressing Up", "Tap a big mirror, and the Wardrobe opens.", "There is one upstairs. In your everyday clothes you find one"
                        + " by the path outside too."),
                page("Put It On", "Tap a crown, a dress or a hat, and you wear it. Tap it again, and it is off.",
                        "There are wings and capes too.", "Not yours yet? It costs tokens, or you earn it."),
                page("A Mirror at Home", "You can make a mirror for your own room.", "Grown-ups: type this at home, and you see how:",
                        "/hcm wardrobe mirror"));
    }

    private static List<Page> unicorn() {
        return List.of(
                page("The Unicorn", "In the Wardrobe there is a unicorn too. It costs tokens.", "When it is yours, you have a"
                        + " rainbow flute at home. You can't lose it."),
                page("Play the Flute", "Hold the flute and right-click. With a controller, pull the left trigger.", "Your unicorn comes"
                        + " running and bows its head.", "Do the same on your unicorn, and you ride!"),
                page("Where Is It?", "In the castle it can't come. It waits for you at home.", "Are you indoors at home? It waits outside."
                        + " Follow the glitter!"));
    }

    private static List<Page> home() {
        return List.of(
                page("Ran Off?", "Did you run off in the middle of a game? That's fine!", "It waits for you while you are in the castle.",
                        "Come back, and it goes on."),
                page("Going Home", "Tap a pink door. Or tap the bed in the tower, or the door in your last pocket.", "Stand still, count to "
                        + count(HomeDoor.TICKS / 20) + ", and you are home!"),
                page("Come Again!", "The castle is always there for you.", "Grown-ups: type this to go to it:", "/hcm play castle"));
    }

    // ---- the book itself --------------------------------------------------------------------------------------------------------

    static final String LIST = "How to Play";
    private static final List<String> READ = List.of("Read me out loud!", "To tap is to click,", "left or right.");

    /** Everything in the order it comes in the book that begins with {@code first}; {@code null} is the list of them all. */
    static List<Chapter> order(Chapter first) {
        List<Chapter> out = new ArrayList<>();
        out.add(first);
        if (first != null) {
            out.add(null);
        }
        for (Chapter c : Chapter.values()) {
            if (c != first) {
                out.add(c);
            }
        }
        return out;
    }

    /** On which page (from 1) of that book a chapter begins, or the list. */
    static int begins(Chapter first, Chapter c, Facts f) {
        int at = 1;
        for (Chapter each : order(first)) {
            if (each == c) {
                return at;
            }
            at += each == null ? 1 : pages(each, f).size();
        }
        throw new IllegalArgumentException(c + " is in every book");
    }

    /** The whole book, open on {@code first}'s chapter; {@code null}: on the list of them all. */
    static Book book(Chapter first, Facts f) {
        List<Component> pages = new ArrayList<>();
        for (Chapter c : order(first)) {
            if (c == null) {
                pages.add(list(first, f));
            } else {
                pages(c, f).forEach(p -> pages.add(draw(p)));
            }
        }
        return Book.book(Component.text(CastleText.NAME), Component.text("Lady Thimble"), pages);
    }

    private static Component title(String words) {
        return Component.text(words, NamedTextColor.DARK_PURPLE, TextDecoration.BOLD);
    }

    private static Component draw(Page p) {
        TextComponent.Builder b = Component.text().append(title(p.title()));
        for (String s : p.says()) {
            b.append(Component.text("\n\n" + s, NamedTextColor.BLACK));
        }
        return b.build();
    }

    private static Component list(Chapter first, Facts f) {
        TextComponent.Builder b = Component.text().append(title(LIST));
        for (String s : READ) {
            b.append(Component.text("\n" + s, NamedTextColor.BLACK));
        }
        b.append(Component.newline());
        for (Chapter c : Chapter.values()) {
            b.append(Component.newline()).append(Component.text(c.title(), NamedTextColor.DARK_BLUE, TextDecoration.UNDERLINED)
                    .clickEvent(ClickEvent.changePage(begins(first, c, f))));
        }
        return b.build();
    }
}
