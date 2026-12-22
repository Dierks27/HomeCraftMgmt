package com.dierks.homecraft.crafting;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Filter;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The start-up check that every recipe builds the same twice ({@link RecipeSelfTest}) has the owners build their
 * recipes a second time. What they said at the first build (a recipe in config.yml that can't be one, "Kitchen: off")
 * must not be in the log twice, and nothing else may be lost from it. The comparison itself is
 * {@link RecipeLedger#rehearse}'s, in {@link RecipeLedgerTest}.
 */
class RecipeSelfTestTest {

    private static Logger logger(List<String> written) {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                synchronized (written) {
                    written.add(record.getMessage());
                }
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
        return log;
    }

    @Test
    void theSecondBuildSaysNothingAndOtherThreadsStillDo() throws Exception {
        List<String> written = new ArrayList<>();
        Logger log = logger(written);
        log.warning("Recipe 'pc' has no matching block");
        String answer = RecipeSelfTest.quietly(log, () -> {
            log.warning("Recipe 'pc' has no matching block"); // the same line, at the second build
            log.info("Kitchen: off");
            Thread other = new Thread(() -> log.warning("the backup failed"));
            other.start();
            try {
                other.join();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
            return "done";
        });
        assertEquals("done", answer);
        assertEquals(List.of("Recipe 'pc' has no matching block", "the backup failed"), written,
                "the second build's lines are not written; another thread's line in that moment is");
        assertNull(log.getFilter(), "and the logger is as it was");
        log.info("after");
        assertEquals("after", written.getLast());
    }

    @Test
    void theLoggersOwnFilterIsKeptAndPutBack() {
        List<String> written = new ArrayList<>();
        Logger log = logger(written);
        Filter own = record -> !record.getMessage().startsWith("debug");
        log.setFilter(own);
        assertThrows(IllegalStateException.class, () -> RecipeSelfTest.quietly(log, () -> {
            log.info("said during");
            throw new IllegalStateException("an owner fell over");
        }));
        assertSame(own, log.getFilter(), "put back although the work threw");
        log.info("debug: hidden as before");
        log.info("shown as before");
        assertEquals(List.of("shown as before"), written);
    }
}
