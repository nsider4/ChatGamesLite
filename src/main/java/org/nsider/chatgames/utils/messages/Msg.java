package org.nsider.chatgames.utils.messages;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.nsider.chatgames.ChatGames;
import org.nsider.chatgames.utils.annotations.Nonnull;
import org.nsider.chatgames.utils.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A message from messages.yml, ready to send: placeholders, PlaceholderAPI,
 * colours and {@code <center>} are handled in one place.
 *
 * <pre>
 *   Msg.of(lines).with("%winner_1%", name).with("%time_1%", "2.31").send(player);
 * </pre>
 *
 * Placeholders are replaced literally (no regex), so values containing "$" or
 * "\" are safe. A Msg is built once and can be sent to many players.
 */
public final class Msg {

    private final List<String> lines;
    private final Map<String, String> replacements = new LinkedHashMap<>();

    private Msg(List<String> lines) {
        this.lines = lines;
    }

    @Nonnull
    public static Msg of(@Nullable List<String> lines) {
        return new Msg(lines == null ? Collections.<String>emptyList() : new ArrayList<>(lines));
    }

    @Nonnull
    public static Msg of(@Nullable String line) {
        return new Msg(line == null || line.isEmpty() ? Collections.<String>emptyList() : Collections.singletonList(line));
    }

    @Nonnull
    public Msg with(@Nonnull String placeholder, @Nullable Object value) {
        replacements.put(placeholder, value == null ? "" : String.valueOf(value));
        return this;
    }

    @Nonnull
    public Msg with(@Nonnull Map<String, String> values) {
        replacements.putAll(values);
        return this;
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    /**
     * @return the lines with placeholders and colours applied, for the console or logs
     */
    @Nonnull
    public List<String> render(@Nullable CommandSender viewer) {
        List<String> rendered = new ArrayList<>();
        for (String line : lines) {
            rendered.add(MessageUtils.color(papi(prepare(line), viewer)));
        }
        return rendered;
    }

    public void send(@Nonnull CommandSender viewer) {
        for (String line : lines) {
            String text = prepare(line);
            // Applies PlaceholderAPI, colours and <center> itself
            MessageUtils.sendMessage(viewer, text);
        }
    }

    private String prepare(String line) {
        String text = line;
        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            text = text.replace(entry.getKey(), entry.getValue());
        }
        return text;
    }

    private static String papi(String text, CommandSender viewer) {
        if (viewer instanceof Player && ChatGames.getPlugin(ChatGames.class).isPlaceHolderAPIEnabled()) {
            return PlaceholderAPI.setPlaceholders((Player) viewer, text);
        }
        return text;
    }
}
