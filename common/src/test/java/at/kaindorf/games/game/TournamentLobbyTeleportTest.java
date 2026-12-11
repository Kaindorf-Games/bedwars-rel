package at.kaindorf.games.game;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.function.Predicate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TournamentLobbyTeleportTest {
    private final World world = (World) Proxy.newProxyInstance(World.class.getClassLoader(),
            new Class<?>[]{World.class}, (proxy, method, args) -> {
                if (method.getName().equals("equals")) {
                    return proxy == args[0];
                }
                throw new AssertionError(method);
            });
    private final Location lobby = new Location(world, 10.5, 65, 20.5);

    @Test
    public void allowsAnotherAttemptAfterARejectedTeleport() {
        PlayerPosition position = new PlayerPosition(lobby.clone().add(40, 0, 0));
        Player player = position.player(destination -> {
            if (position.attempts == 1) {
                return false;
            }
            position.current = destination;
            return true;
        });

        assertFalse(Game.teleportToTournamentLobby(player, lobby));
        assertTrue(Game.teleportToTournamentLobby(player, lobby));
        assertEquals(2, position.attempts);
    }

    @Test
    public void rejectsATeleportRedirectedAwayFromTheLobby() {
        PlayerPosition position = new PlayerPosition(lobby.clone().add(40, 0, 0));
        Player player = position.player(destination -> {
            position.current = destination.add(20, 0, 0);
            return true;
        });

        assertFalse(Game.teleportToTournamentLobby(player, lobby));
        assertEquals(10, lobby.getBlockX());
    }

    @Test
    public void acceptsAPlayerAlreadyAtTheLobbyWithoutTeleporting() {
        PlayerPosition position = new PlayerPosition(lobby.clone());
        position.current.setYaw(90);
        Player player = position.player(destination -> false);

        assertTrue(Game.teleportToTournamentLobby(player, lobby));
        assertEquals(0, position.attempts);
    }

    private static class PlayerPosition {
        private Location current;
        private int attempts;

        PlayerPosition(Location current) {
            this.current = current;
        }

        Player player(Predicate<Location> teleport) {
            return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(),
                    new Class<?>[]{Player.class}, (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "getLocation":
                                return this.current;
                            case "teleport":
                                this.attempts++;
                                return teleport.test((Location) args[0]);
                            default:
                                throw new AssertionError(method);
                        }
                    });
        }
    }
}
