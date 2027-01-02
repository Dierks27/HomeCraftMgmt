package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.feed.GameReader;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.show.Choreographer;
import com.dierks.homecraft.football.show.Show;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The scoreboard tells what the television tells, and no more; its words keep to their field. */
class BoardTest {

    @Test
    void itIsTheTelevisionsStripWithOneFieldForWordsOverIt() throws Exception {
        Tape t;
        try (InputStream in = new GZIPInputStream(BoardTest.class.getResourceAsStream("/football/eagles_cardinals.json.gz"))) {
            t = GameReader.game(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        Picture picture = new Picture(t.home(), t.away());
        Board board = new Board();
        int home = 0;
        int away = 0;
        int told = 0;
        for (Play p : t.plays()) {
            Show show = Choreographer.show(p, null);
            picture.play(Picture.ready(p, show, home, away));
            picture.timeouts(new int[]{3, 2});
            picture.card(p.kind() == Play.Kind.TIMEOUT ? new Picture.Card("Timeout", List.of("7 to 3", "We will be right back")) : null);
            picture.caption(p.kind() == Play.Kind.PUNT ? "Well, folks, they give it back again, and nobody in here is happy about that." : "");
            for (double at = 0; at < show.length() + 1; at += 0.5) {
                picture.at(at);
                List<Slot> all = board.of(picture);
                assertEquals(Board.STRIP.size() + 2, all.size());
                for (Slot b : all.subList(0, Board.STRIP.size())) {
                    Slot s = picture.slots().stream().filter(o -> o.name().equals(b.name())).findFirst().orElseThrow();
                    assertEquals(s.on(), b.on(), b.name());
                    assertEquals(s.look(), b.look(), b.name());
                    assertEquals(s.x(), b.x());
                    assertEquals(s.y(), b.y());
                    assertEquals(s.w(), b.w());
                }
                for (Slot b : all.subList(Board.STRIP.size(), all.size())) {
                    if (b.on()) {
                        Look.Words w = (Look.Words) b.look();
                        double half = w.text().lines().mapToDouble(Fonts::wide).max().orElse(0) * b.w() / 80;
                        double high = w.text().lines().count() * Fonts.ROW / 40 * b.h();
                        assertTrue(half <= Lens.WIDE / 2 - 0.2, w.text());
                        assertTrue(b.y() >= Picture.STRIP && b.y() + high <= Board.HIGH, w.text() + " " + b.y() + " " + high);
                        assertTrue(b.w() > 0.75, "too small to read: " + w.text());
                        told++;
                        boolean over = at >= show.overAt() || !p.kind().acted();
                        assertTrue(over || !w.text().replace('\n', ' ').equals(p.text()), p.text());
                    }
                }
            }
            home = p.homeScore();
            away = p.awayScore();
        }
        assertTrue(told > 200);
    }
}
