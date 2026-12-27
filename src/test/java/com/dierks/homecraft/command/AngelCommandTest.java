package com.dierks.homecraft.command;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class AngelCommandTest {

    @Test
    void theWordsAreChecked() {
        for (String ok : new String[]{"angel", "angel status", "angel clear", "angel clear 20", "angel CLEAR 200"}) {
            assertNull(AngelCommand.argsError(ok.split(" ")), ok);
        }
        for (String no : new String[]{"angel devil", "angel clear all", "angel clear 201", "angel clear -1", "angel status 1"}) {
            assertNotNull(AngelCommand.argsError(no.split(" ")), no);
        }
    }
}
