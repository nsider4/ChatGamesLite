package org.nsider.chatgames.reward;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LiteRewardsTest {

    private static YamlConfiguration yaml(String text) throws InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(text);
        return config;
    }

    private static List<String> rewards(YamlConfiguration file, String game, int online) {
        List<String> invalid = new ArrayList<>();
        List<String> result = RewardManager.winnerRewards(file, game, online, p -> false, new Random(1), invalid::add);
        assertTrue(invalid.isEmpty());
        return result;
    }

    @Test
    void readsWinnerSpotOne() throws Exception {
        YamlConfiguration file = yaml("unscramble:\n  rewards:\n    1:\n      reward_1:\n"
                + "        data: ['[consolecmd] give %player% iron_block 5']\n"
                + "    2:\n      reward_1:\n        data: ['[consolecmd] say second']\n");
        assertEquals(Collections.singletonList("[consolecmd] give %player% iron_block 5"), rewards(file, "unscramble", 1));
    }

    @Test
    void missingSectionGivesNothing() throws Exception {
        YamlConfiguration file = yaml("unscramble:\n  rewards:\n    1:\n      reward_1:\n        data: ['x']\n");
        assertTrue(rewards(file, "math", 1).isEmpty());
        assertTrue(rewards(new YamlConfiguration(), "unscramble", 1).isEmpty());
    }

    @Test
    void minimumPlayersAndPermissionApply() throws Exception {
        YamlConfiguration file = yaml("g:\n  rewards:\n    1:\n      a:\n        minimum-players: 2\n        data: ['A']\n"
                + "      b:\n        data: ['B has:vip']\n");
        assertTrue(rewards(file, "g", 1).isEmpty(), "B needs a permission this player lacks, A needs two players online");
        List<String> invalid = new ArrayList<>();
        assertEquals(Arrays.asList("A", "B"),
                RewardManager.winnerRewards(file, "g", 2, "vip"::equals, new Random(1), invalid::add));
    }

    @Test
    void broadcastReachesOnlyReceiversInEnabledWorlds() {
        Player enabled = player();
        Player disabled = player();
        List<Player> receivers = RewardManager.broadcastReceivers(Arrays.asList(enabled, disabled), p -> p == enabled);
        assertEquals(Collections.singletonList(enabled), receivers);
    }

    private static Player player() {
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
                    if (method.getName().equals("equals")) return proxy == args[0];
                    throw new UnsupportedOperationException(method.getName());
                });
    }
}
