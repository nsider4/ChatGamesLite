package org.nsider.chatgames.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.nsider.chatgames.reward.RewardSelector;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.Function;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Upgrading a 1.2.1 folder: the real 1.2.1 files with an owner's changes (src/test/resources/migration/1.2.1-changed). */
class LiteLegacyMigrationTest {

    private static final String[] OLD_FILES = {"config.yml", "messages.yml", "words.yml", "rewards.yml", "pointsdata.yml"};
    private static final String[] GAMES = {"unscramble", "unreverse", "reaction", "fillout", "random", "math", "variable",
            "trivia", "clickable", "hoverable"};
    private static final Function<String, InputStream> RESOURCES =
            name -> LiteLegacyMigrationTest.class.getClassLoader().getResourceAsStream(name);
    private static final UUID STEVE = UUID.fromString("8667ba71-b85a-4004-af54-457a9734eed7");
    private static final Function<String, UUID> KNOWN = name -> name.equals("Steve") ? STEVE : null;

    @TempDir
    File folder;

    @BeforeEach
    void install121() throws IOException {
        for (String name : OLD_FILES) {
            try (InputStream in = RESOURCES.apply("migration/1.2.1-changed/" + name)) {
                Files.copy(in, new File(folder, name).toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    @Test
    void isNeededForOldFolderOnly(@TempDir File empty, @TempDir File upgraded) throws IOException {
        assertTrue(LiteLegacyMigration.isNeeded(folder));
        assertFalse(LiteLegacyMigration.isNeeded(empty));
        Files.write(new File(upgraded, "games.yml").toPath(), resource("games.yml"));
        Files.write(new File(upgraded, "config.yml").toPath(), resource("config.yml"));
        assertFalse(LiteLegacyMigration.isNeeded(upgraded));

        // Only a 1.2.1 config.yml (pointsdata.yml was never created), even one that no longer parses
        Files.delete(new File(folder, "pointsdata.yml").toPath());
        assertTrue(LiteLegacyMigration.isNeeded(folder));
        Files.write(new File(folder, "config.yml").toPath(), brokenConfig());
        assertTrue(LiteLegacyMigration.isNeeded(folder));
    }

    @Test
    void backsUpEveryOldFile() throws IOException {
        LiteLegacyMigration.Result result = migrate();

        assertTrue(result.backup.getName().startsWith("1.2.1-"));
        assertEquals(new File(folder, "backups"), result.backup.getParentFile());
        for (String name : OLD_FILES) {
            assertArrayEquals(resource("migration/1.2.1-changed/" + name), Files.readAllBytes(new File(result.backup, name).toPath()), name);
        }
        assertEquals(OLD_FILES.length, result.backup.list().length);
    }

    @Test
    void carriesChangedValues() throws IOException {
        LiteLegacyMigration.Result result = migrate();

        YamlConfiguration config = yaml("config.yml");
        assertEquals(10, config.getInt("time_minutes"));
        assertFalse(config.contains("timeToGuess_seconds"), "moved to every game");
        assertFalse(config.contains("playSound"));
        assertFalse(config.contains("unscramble"), "games left config.yml");

        YamlConfiguration games = yaml("games.yml");
        for (String game : GAMES) assertEquals(30, games.getInt(game + ".timeToGuess_seconds"), game);
        assertEquals("8-8", games.getString("random.lengthRange"));
        assertFalse(games.contains("random.length"));
        assertEquals(Arrays.asList("+", "x"), games.getStringList("math.operators"));
        assertEquals("", config.getString("GameSounds.game-start"));
        assertEquals("minecraft:entity.experience_orb.pickup", config.getString("GameSounds.win"), "the other sounds are new");

        assertEquals(Arrays.asList("Cobblestone", "Spawner"), yaml("words.yml").getStringList("unscramble.Words"));
        assertEquals(2, (int) result.carried.get("config.yml"), "time_minutes and the start sound");
        assertEquals(GAMES.length + 2, (int) result.carried.get("games.yml"));
    }

    @Test
    void oldSoundNamesGoThroughXSeries() throws IOException {
        setConfig("playSound: false", "playSound: true");
        setConfig("sound: 'ENTITY_PLAYER_LEVELUP'", "sound: 'LEVEL_UP'");
        migrate();
        assertEquals(shipped("config.yml").getString("GameSounds.game-start"), yaml("config.yml").getString("GameSounds.game-start"),
                "1.2.1 wrote LEVEL_UP itself on 1.8: still the default sound");
    }

    @Test
    void aChangedSoundIsKept() throws IOException {
        setConfig("playSound: false", "playSound: true");
        setConfig("sound: 'ENTITY_PLAYER_LEVELUP'", "sound: 'NOTE_PLING'");
        migrate();
        assertEquals("minecraft:block.note_block.pling", yaml("config.yml").getString("GameSounds.game-start"));
    }

    private void setConfig(String from, String to) throws IOException {
        File file = new File(folder, "config.yml");
        String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        assertTrue(text.contains(from), from);
        Files.write(file.toPath(), text.replace(from, to).getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void untouchedValuesUseNewDefaults() throws IOException {
        migrate();

        YamlConfiguration shippedMessages = shipped("messages.yml");
        YamlConfiguration messages = yaml("messages.yml");
        assertEquals(shippedMessages.getString("unknown_command"), messages.getString("unknown_command"), "1.2.1's default was left alone");
        assertEquals(shippedMessages.getStringList("unreverse.correct_message"), messages.getStringList("unreverse.correct_message"));
        assertEquals(shipped("words.yml").getStringList("reaction.Words"), yaml("words.yml").getStringList("reaction.Words"));
        assertEquals(shipped("games.yml").getString("unscramble.titleMessage"), yaml("games.yml").getString("unscramble.titleMessage"));
        assertEquals(shipped("config.yml").getString("prefix"), yaml("config.yml").getString("prefix"));
        // Files with only a few changes keep their comments
        assertTrue(new String(Files.readAllBytes(new File(folder, "config.yml").toPath()), StandardCharsets.UTF_8)
                .contains("#ChatGames Premium adds more games"));
    }

    @Test
    void renamesPlaceholdersOnlyWhereTheyMoved() throws IOException {
        migrate();

        YamlConfiguration messages = yaml("messages.yml");
        String correct = String.join("\n", messages.getStringList("unscramble.correct_message"));
        for (String now : new String[]{"%winner_1%", "%winner_displayname_1%", "%time_1%", "%selection%"}) {
            assertTrue(correct.contains(now), now + " in " + correct);
        }
        for (String old : new String[]{"%player%", "%display_name%", "%time%", "%word%"}) {
            assertFalse(correct.contains(old), old + " in " + correct);
        }
        assertEquals("&6#%spot% &f%player% &7- &e%points%", messages.getString("top.format"));
    }

    @Test
    void movesTriviaToWords() throws IOException {
        migrate();

        YamlConfiguration words = yaml("words.yml");
        assertEquals("What is the name of our server?", words.getString("trivia.data.2.question"));
        assertEquals(Collections.singletonList("Blockville"), words.getStringList("trivia.data.2.answers"));
        assertEquals("How many sides does a dice have? (number)", words.getString("trivia.data.1.question"));
        assertEquals(Collections.singletonList("6"), words.getStringList("trivia.data.1.answers"));
        assertEquals(2, words.getConfigurationSection("trivia.data").getKeys(false).size(), "the old set replaces the default one");
        assertFalse(yaml("games.yml").contains("trivia.data"));
    }

    @Test
    void keepsChangedRewardsWithSpotOne() throws IOException {
        migrate();

        YamlConfiguration old = parse(resource("migration/1.2.1-changed/rewards.yml"));
        YamlConfiguration rewards = yaml("rewards.yml");
        assertEquals(old.getStringList("unscramble.rewards.reward_1.data"), rewards.getStringList("unscramble.rewards.1.reward_1.data"));
        assertEquals(50, rewards.getInt("unscramble.rewards.1.reward_2.chance"));
        assertEquals(old.getStringList("trivia.rewards.reward_1.data"), rewards.getStringList("trivia.rewards.1.reward_1.data"));
        assertFalse(rewards.contains("unscramble.rewards.reward_1"));
    }

    @Test
    void numberedRewardsAreStillOneWinnersRewards() throws IOException {
        // 1.2.1 read <game>.rewards.<name> with no spot level; its header invited names like 1:, 2:
        String text = new String(resource("migration/1.2.1-changed/rewards.yml"), StandardCharsets.UTF_8);
        int start = text.indexOf("unscramble:");
        int end = text.indexOf("unreverse:");
        String numbered = "unscramble:\n    rewards:\n        1:\n          data:\n            - '[consolecmd] give %player% emerald 1'\n"
                + "            - '[playermsg] &aFirst reward'\n        2:\n          chance: 50\n          data:\n"
                + "            - '[consolecmd] give %player% gold_ingot 2'\n\n";
        Files.write(new File(folder, "rewards.yml").toPath(),
                (text.substring(0, start) + numbered + text.substring(end)).getBytes(StandardCharsets.UTF_8));
        YamlConfiguration old = parse(Files.readAllBytes(new File(folder, "rewards.yml").toPath()));

        migrate();

        YamlConfiguration rewards = yaml("rewards.yml");
        assertEquals(old.getStringList("unscramble.rewards.1.data"), rewards.getStringList("unscramble.rewards.1.1.data"));
        assertEquals(old.getStringList("unscramble.rewards.2.data"), rewards.getStringList("unscramble.rewards.1.2.data"));
        assertEquals(50, rewards.getInt("unscramble.rewards.1.2.chance"));
        List<String> given = RewardSelector.select(rewards.getConfigurationSection("unscramble.rewards.1"), null, 1, p -> true,
                new Random(1), line -> { throw new AssertionError(line); });
        assertTrue(given.containsAll(old.getStringList("unscramble.rewards.1.data")), given.toString());
    }

    @Test
    void anUnreadablePointsFileSaysWhereThePointsAre() throws IOException {
        Files.write(new File(folder, "pointsdata.yml").toPath(), "Points:\n\tSteve:\n    amount: 5\n".getBytes(StandardCharsets.UTF_8));
        LiteLegacyMigration.Result result = migrate();

        assertEquals(1, result.problems.size(), result.problems.toString());
        String problem = result.problems.get(0);
        assertTrue(problem.contains("no points were moved"), problem);
        assertTrue(problem.contains(new File(result.backup, "pointsdata.yml").getPath()), problem);
        assertEquals(0, result.playersMoved);
    }

    @Test
    void unchangedFilesAreWrittenAsShipped() throws IOException {
        for (String name : new String[]{"config.yml", "messages.yml", "words.yml", "rewards.yml"}) {
            Files.write(new File(folder, name).toPath(), resource("legacy/1.2.1/" + name));
        }
        LiteLegacyMigration.Result result = migrate();

        for (String name : new String[]{"config.yml", "games.yml", "messages.yml", "words.yml", "rewards.yml"}) {
            assertArrayEquals(resource(name), Files.readAllBytes(new File(folder, name).toPath()), name);
            assertEquals(0, (int) result.carried.get(name), name);
        }
    }

    @Test
    void movesKnownPlayersAndParksUnknown() throws IOException {
        LiteLegacyMigration.Result result = migrate();

        assertEquals(1, result.playersMoved);
        assertEquals(1, result.playersPending);
        YamlConfiguration moved = yaml(LiteLegacyMigration.MIGRATED_POINTS);
        assertEquals(5, moved.getInt(STEVE + ".points"));
        assertFalse(moved.getBoolean(STEVE + ".toggled", true));
        assertEquals(1, moved.getKeys(false).size());
        assertEquals(3, yaml(LiteLegacyMigration.PENDING_POINTS).getInt("Ghost"));
        assertFalse(new File(folder, "pointsdata.yml").exists());
        assertTrue(new File(result.backup, "pointsdata.yml").exists());
    }

    @Test
    void namesOfOneAccountAddUp() throws IOException {
        Files.write(new File(folder, "pointsdata.yml").toPath(),
                "Points:\n  Steve:\n    amount: 5\n  steve:\n    amount: 2\n  Nobody:\n    amount: 0\n".getBytes(StandardCharsets.UTF_8));
        LiteLegacyMigration.Result result = migrate(name -> name.equalsIgnoreCase("steve") ? STEVE : null);

        assertEquals(1, result.playersMoved);
        assertEquals(0, result.playersPending, "nothing to keep for a player with no points");
        assertEquals(7, yaml(LiteLegacyMigration.MIGRATED_POINTS).getInt(STEVE + ".points"));
        assertFalse(new File(folder, LiteLegacyMigration.PENDING_POINTS).exists());
    }

    @Test
    void knownPlayersMatchIgnoringCaseButNeverGuess() {
        UUID exact = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        UUID alex = UUID.randomUUID();
        Map<UUID, String> offline = new HashMap<>();
        offline.put(exact, "Steve");
        offline.put(other, "STEVE");
        offline.put(alex, "Alex");
        offline.put(UUID.randomUUID(), null);
        Function<String, UUID> known = LiteLegacyMigration.knownPlayers(offline);

        assertEquals(alex, known.apply("alex"));
        assertEquals(exact, known.apply("Steve"), "two accounts share the name: the exact one wins");
        assertNull(known.apply("steve"), "two accounts and neither is exact: parked");
        assertNull(known.apply("Ghost"));
    }

    @Test
    void bedrockPlayersMatchWithoutTheirFloodgatePrefix() {
        UUID bedrock = UUID.randomUUID();
        UUID star = UUID.randomUUID();
        UUID javaNotch = UUID.randomUUID();
        UUID bedrockNotch = UUID.randomUUID();
        Map<UUID, String> offline = new HashMap<>();
        offline.put(bedrock, ".BedrockSteve");
        offline.put(star, "*Alex");
        offline.put(javaNotch, "Notch");
        offline.put(bedrockNotch, ".Notch");
        offline.put(UUID.randomUUID(), ".Twin");
        offline.put(UUID.randomUUID(), "*Twin");
        offline.put(UUID.randomUUID(), "..Double");
        Function<String, UUID> known = LiteLegacyMigration.knownPlayers(offline);

        // 1.2.1 saved ".BedrockSteve" as "BedrockSteve": Bukkit drops the empty path segment
        assertEquals(bedrock, known.apply("BedrockSteve"));
        assertEquals(bedrock, known.apply("bedrocksteve"));
        assertEquals(star, known.apply("Alex"));
        assertEquals(star, known.apply("*Alex"));
        assertEquals(javaNotch, known.apply("Notch"), "the exact name wins over a prefixed one");
        assertNull(known.apply("Twin"), "two prefixed players: parked");
        assertNull(known.apply("Double"), "one prefix character at most");
    }

    @Test
    void movesTheBedrockPlayerWhosePrefixWasDropped() throws IOException {
        UUID bedrock = UUID.randomUUID();
        Files.write(new File(folder, "pointsdata.yml").toPath(),
                "Points:\n  BedrockSteve:\n    amount: 4\n".getBytes(StandardCharsets.UTF_8));
        LiteLegacyMigration.Result result = migrate(LiteLegacyMigration.knownPlayers(Collections.singletonMap(bedrock, ".BedrockSteve")));

        assertEquals(1, result.playersMoved);
        assertEquals(0, result.playersPending);
        assertEquals(4, yaml(LiteLegacyMigration.MIGRATED_POINTS).getInt(bedrock + ".points"));
    }

    @Test
    void warnsThatThePlayPermissionNowGoesToEveryone() throws IOException {
        setConfig("use-permission-toplay: false", "use-permission-toplay: true");
        List<LogRecord> records = new ArrayList<>();

        migrate().log(captured(records));

        assertTrue(yaml("config.yml").getBoolean("use-permission-toplay"), "still carried");
        LogRecord warning = records.stream().filter(r -> r.getMessage().contains("chatgames.play")).findFirst().orElse(null);
        assertNotNull(warning, records.toString());
        assertEquals(Level.WARNING, warning.getLevel());
        assertTrue(warning.getMessage().contains("lp group default permission set chatgames.play false"), warning.getMessage());
    }

    @Test
    void noPermissionWarningWhenPlayingNeededNone() throws IOException {
        List<LogRecord> records = new ArrayList<>();

        migrate().log(captured(records));

        assertTrue(records.stream().noneMatch(r -> r.getMessage().contains("chatgames.play")), records.toString());
        assertTrue(records.stream().anyMatch(r -> r.getLevel() == Level.INFO && r.getMessage().startsWith("Upgraded from 1.2.1.")));
    }

    private static Logger captured(List<LogRecord> records) {
        Logger logger = Logger.getLogger("LiteLegacyMigrationTest.log");
        logger.setUseParentHandlers(false); // keeps the build output clean
        for (Handler handler : logger.getHandlers()) logger.removeHandler(handler);
        logger.addHandler(new Handler() {
            @Override public void publish(LogRecord record) { records.add(record); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return logger;
    }

    @Test
    void runningTwiceChangesNothing() throws IOException {
        migrate();
        assertFalse(LiteLegacyMigration.isNeeded(folder));
        assertFalse(new File(folder, LiteLegacyMigration.MARKER).exists(), "the in-progress marker is gone");
    }

    @Test
    void aCrashPartWayIsFinishedFromTheBackup() throws IOException {
        LiteLegacyMigration.Result first = migrate();
        Map<String, byte[]> after = new HashMap<>();
        for (String name : new String[]{"config.yml", "games.yml", "messages.yml", "words.yml", "rewards.yml",
                LiteLegacyMigration.MIGRATED_POINTS, LiteLegacyMigration.PENDING_POINTS}) {
            after.put(name, Files.readAllBytes(new File(folder, name).toPath()));
        }
        // As if the server stopped after config.yml and pointsdata.yml were done, before games.yml
        Files.delete(new File(folder, "games.yml").toPath());
        Files.write(new File(folder, LiteLegacyMigration.MARKER).toPath(), first.backup.getName().getBytes(StandardCharsets.UTF_8));
        assertTrue(LiteLegacyMigration.isNeeded(folder));

        LiteLegacyMigration.Result second = migrate();

        assertEquals(first.backup, second.backup, "the original backup is reused, not one of half-converted files");
        assertEquals(1, new File(folder, "backups").list().length);
        for (Map.Entry<String, byte[]> file : after.entrySet()) {
            assertArrayEquals(file.getValue(), Files.readAllBytes(new File(folder, file.getKey()).toPath()), file.getKey());
        }
        assertFalse(LiteLegacyMigration.isNeeded(folder));
    }

    @Test
    void brokenConfigStillMigratesOtherFiles() throws IOException {
        Files.write(new File(folder, "config.yml").toPath(), brokenConfig());

        LiteLegacyMigration.Result result = migrate();

        assertArrayEquals(brokenConfig(), Files.readAllBytes(new File(result.backup, "config.yml").toPath()));
        assertFalse(result.problems.isEmpty());
        assertTrue(result.problems.get(0).contains("config.yml"), result.problems.get(0));
        assertTrue(result.problems.get(0).contains("line"), result.problems.get(0));
        assertArrayEquals(resource("games.yml"), Files.readAllBytes(new File(folder, "games.yml").toPath()));
        assertArrayEquals(resource("config.yml"), Files.readAllBytes(new File(folder, "config.yml").toPath()));
        assertTrue(yaml("messages.yml").getStringList("unscramble.correct_message").toString().contains("%winner_1%"));
        assertEquals(Arrays.asList("Cobblestone", "Spawner"), yaml("words.yml").getStringList("unscramble.Words"));
        assertTrue(yaml("rewards.yml").contains("unscramble.rewards.1.reward_1"));
        assertEquals(1, result.playersMoved);
        assertFalse(LiteLegacyMigration.isNeeded(folder));
    }

    private LiteLegacyMigration.Result migrate() throws IOException {
        return migrate(KNOWN);
    }

    private LiteLegacyMigration.Result migrate(Function<String, UUID> known) throws IOException {
        assertTrue(LiteLegacyMigration.isNeeded(folder));
        LiteLegacyMigration.Result result = LiteLegacyMigration.run(folder, RESOURCES, known);
        assertNotNull(result.backup);
        return result;
    }

    private byte[] brokenConfig() throws IOException {
        String text = new String(resource("migration/1.2.1-changed/config.yml"), StandardCharsets.UTF_8);
        return text.replace("    case-sensitive: true\n    #__Leave", "\tcase-sensitive: true\n    #__Leave").getBytes(StandardCharsets.UTF_8);
    }

    private YamlConfiguration yaml(String file) throws IOException {
        return parse(Files.readAllBytes(new File(folder, file).toPath()));
    }

    private static YamlConfiguration shipped(String name) throws IOException {
        return parse(resource(name));
    }

    private static YamlConfiguration parse(byte[] text) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(new String(text, StandardCharsets.UTF_8));
        } catch (InvalidConfigurationException e) {
            throw new IOException(e);
        }
        return yaml;
    }

    private static byte[] resource(String name) throws IOException {
        try (InputStream in = RESOURCES.apply(name)) {
            assertNotNull(in, name);
            return YamlText.readAll(in);
        }
    }
}
