package org.nsider.chatgames.commands;

import org.junit.jupiter.api.Test;
import org.nsider.chatgames.commands.sub.TopCommand;
import org.nsider.chatgames.config.MessageKey;
import org.nsider.chatgames.placeholders.LeaderboardSnapshot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TopCommandTest {

    private static String text(MessageKey key) {
        return key.getDefaultValue();
    }

    private static LeaderboardSnapshot board(int players) {
        List<LeaderboardSnapshot.Row> rows = new ArrayList<>();
        for (int i = 1; i <= players; i++) rows.add(new LeaderboardSnapshot.Row(UUID.randomUUID(), i));
        return LeaderboardSnapshot.build(rows, id -> "p");
    }

    @Test
    void showsTheTopTenWithAHeaderFooterAndYourPoints() {
        List<String> lines = TopCommand.lines(board(15), 4, TopCommandTest::text);

        assertEquals(MessageKey.TOP_HEADER.getDefaultValue(), lines.get(0));
        assertEquals("&c1. &f? &8| &e&l15 &7points".replace("?", "p"), lines.get(1));
        assertEquals("&c10. &f? &8| &e&l6 &7points".replace("?", "p"), lines.get(10));
        assertEquals("&7You`ve got &e&l4 &7wins", lines.get(11));
        assertEquals(MessageKey.TOP_FOOTER.getDefaultValue(), lines.get(12));
        assertEquals(13, lines.size());
    }

    @Test
    void anEmptyBoardOnlySaysThereIsNoData() {
        assertEquals(Collections.singletonList(MessageKey.TOP_NO_DATA.getDefaultValue()),
                TopCommand.lines(LeaderboardSnapshot.EMPTY, 0, TopCommandTest::text));
    }

    @Test
    void blankMessagesAreSkippedAndNoPersonalLineWithoutPoints() {
        List<String> lines = TopCommand.lines(board(1), 0, key ->
                key == MessageKey.TOP_SEPARATORS || key == MessageKey.TOP_HEADER ? "" : key.getDefaultValue());
        assertEquals(Arrays.asList("&c1. &fp &8| &e&l1 &7points", MessageKey.TOP_FOOTER.getDefaultValue()), lines);
    }
}
