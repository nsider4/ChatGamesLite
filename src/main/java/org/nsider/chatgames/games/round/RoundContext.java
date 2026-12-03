package org.nsider.chatgames.games.round;

import lombok.Getter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;

import org.nsider.chatgames.utils.annotations.Nonnull;
import org.nsider.chatgames.utils.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Everything a generator may read: the game's settings, the word lists and its
 * messages section. Passing these in (rather than reading
 * the plugin's files) keeps generators testable without a server.
 */
@Getter
public final class RoundContext {

    /** The game's section of games.yml. */
    private final ConfigurationSection settings;
    /** The whole of words.yml. */
    private final ConfigurationSection words;
    /** The game's section of messages.yml. */
    private final ConfigurationSection messages;
    private final Random random;

    public RoundContext(@Nullable ConfigurationSection settings, @Nullable ConfigurationSection words,
                        @Nullable ConfigurationSection messages, @Nonnull Random random) {
        this.settings = orEmpty(settings);
        this.words = orEmpty(words);
        this.messages = orEmpty(messages);
        this.random = random;
    }

    /**
     * Picks a random entry from a words.yml list, skipping empty ones.
     *
     * @throws IllegalStateException if the list has no usable word
     */
    @Nonnull
    public String randomWord(@Nonnull String path) {
        List<String> usable = new ArrayList<>();
        for (String word : words.getStringList(path)) {
            if (word != null && !word.trim().isEmpty()) usable.add(word);
        }
        if (usable.isEmpty()) {
            throw new IllegalStateException("words.yml has no usable entries at '" + path + "'");
        }
        return usable.get(random.nextInt(usable.size()));
    }

    /** A random int in [min, max]; the bounds may come in either order. */
    public int between(int min, int max) {
        int low = Math.min(min, max);
        int high = Math.max(min, max);
        return low + random.nextInt(high - low + 1);
    }

    private static ConfigurationSection orEmpty(ConfigurationSection section) {
        return section != null ? section : new MemoryConfiguration();
    }
}
