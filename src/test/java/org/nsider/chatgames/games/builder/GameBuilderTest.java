package org.nsider.chatgames.games.builder;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.nsider.chatgames.api.GameType;
import org.nsider.chatgames.games.round.GameSettings;
import org.nsider.chatgames.games.round.Round;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GameBuilderTest {

    private static Round roundWithHints(String... hints) {
        return Round.builder(GameType.UNSCRAMBLE, "creeper").hints(Arrays.asList(hints)).build();
    }

    private static GameSettings settings(boolean hints, int max) {
        YamlConfiguration section = new YamlConfiguration();
        section.set("hints.enable", hints);
        section.set("hints.max", max);
        section.set("hints.after-percent", 50);
        section.set("timeToGuess_seconds", 20);
        return new GameSettings(GameType.UNSCRAMBLE, section);
    }

    @Test
    void noHintWhenHintsAreOff() {
        assertEquals(-1, GameBuilder.hintDelayTicks(roundWithHints("c_____", "cr____", "cre___"), settings(false, 3)));
    }

    @Test
    void onlyTheFirstHintIsScheduledEvenWithThreePrepared() {
        // 50% of 20 seconds
        assertEquals(200, GameBuilder.hintDelayTicks(roundWithHints("c_____", "cr____", "cre___"), settings(true, 3)));
    }

    @Test
    void noHintWhenTheRoundHasNone() {
        assertEquals(-1, GameBuilder.hintDelayTicks(roundWithHints(), settings(true, 3)));
    }
}
