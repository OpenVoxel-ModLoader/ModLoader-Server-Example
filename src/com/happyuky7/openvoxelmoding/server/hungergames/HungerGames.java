package com.happyuky7.openvoxelmoding.server.hungergames;

import com.happyuky7.openvoxelmoding.server.api.Completions;
import com.happyuky7.openvoxelmoding.server.api.Configs;
import com.happyuky7.openvoxelmoding.server.api.ModItems;
import com.happyuky7.openvoxelmoding.server.api.ModLoader;
import com.happyuky7.openvoxelmoding.server.api.ModdedClientJoinEvent;
import com.happyuky7.openvoxelmoding.server.api.PlayerMeleeEvent;
import com.happyuky7.openvoxelmoding.server.api.Task;
import com.happyuky7.openvoxelmoding.server.api.Tasks;
import net.openvoxel.engine.item.Material;
import net.openvoxel.server.plugin.*;
import net.openvoxel.server.plugin.event.EventHandler;
import net.openvoxel.server.plugin.event.Listener;
import net.openvoxel.server.plugin.event.player.PlayerDeathEvent;
import net.openvoxel.server.plugin.event.player.PlayerJoinEvent;
import net.openvoxel.server.plugin.event.player.PlayerQuitEvent;

import java.util.*;

/**
 * Minimal Hunger Games built on the ModLoader server API:
 * <ul>
 *   <li>{@code /hg} via {@link ModLoader#command} (permission, usage, Tab completion);</li>
 *   <li>a native item ({@link ModItems}): the "tribute ration", food with its own texture;</li>
 *   <li>{@link Tasks#countdown} for the countdown and the grace period;</li>
 *   <li>titles and a sidebar for ModLoader clients (vanilla clients get chat);</li>
 *   <li>{@link PlayerMeleeEvent} to block PvP during the grace period;</li>
 *   <li>{@link Configs} for {@code plugins/HungerGames/config.yml}.</li>
 * </ul>
 */
public final class HungerGames extends Plugin implements Listener {
    private enum State { IDLE, COUNTDOWN, GRACE, RUNNING }

    private State state = State.IDLE;
    private final Set<String> alive = new LinkedHashSet<>();
    private final List<Task> tasks = new ArrayList<>();
    private Location center;
    private int radius, grace, countdown, rations;
    private Material ration;

    @Override public void onEnable() {
        YamlConfig config = Configs.load(this, "config.yml");
        radius = config.getInt("radius", 30);
        grace = config.getInt("grace-seconds", 30);
        countdown = config.getInt("countdown-seconds", 10);
        rations = config.getInt("rations", 3);

        // Native item: synced to every client with its texture (works in singleplayer and on servers).
        ration = ModItems.of(this).item("tribute_ration").texture("textures/tribute_ration.png").food(4).maxStack(16).register();

        VoxelServer.getPluginManager().registerEvents(this, this);
        ModLoader.command(this, "hg").description("Hunger Games").usage("<start [radius] | stop | status>")
                .permission("hungergames.command.hg").grantByDefault()
                .arg(0, Completions.of("start", "stop", "status"))
                .arg(1, (player, args) -> "start".equalsIgnoreCase(args[0]) ? Arrays.asList("20", "30", "50") : Collections.emptyList())
                .executor((player, args) -> {
                    String sub = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "status";
                    switch (sub) {
                        case "start": start(player, args.length > 1 ? parse(args[1], radius) : radius); break;
                        case "stop": stop("&eThe game was stopped by " + player.getName()); break;
                        default: player.sendMessage("&6[HG] &fState: &e" + state + " &f| alive: &a" + alive.size() + " &f| radius " + radius + ", grace " + grace + "s");
                    }
                }).register();
        getLogger().info("Hunger Games ready: /hg start (ModLoader " + ModLoader.version() + ")");
    }

    @Override public void onDisable() { cancelTasks(); }

    private static int parse(String s, int def) { try { return Math.max(5, Integer.parseInt(s)); } catch (NumberFormatException e) { return def; } }

    private void start(Player starter, int r) {
        if (state != State.IDLE) { starter.sendMessage("&c[HG] A game is already running. /hg stop first."); return; }
        List<Player> players = new ArrayList<>(VoxelServer.getOnlinePlayers());
        players.removeIf(p -> p.getEntity() == null);
        if (players.isEmpty()) { starter.sendMessage("&c[HG] No players online."); return; }
        if (players.size() < 2) starter.sendMessage("&e[HG] Only one player: starting a practice round.");
        radius = r;
        center = starter.getEntity() != null ? starter.getLocation() : players.get(0).getLocation();
        alive.clear();
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            double angle = 2 * Math.PI * i / players.size();
            double x = center.getX() + Math.cos(angle) * radius, z = center.getZ() + Math.sin(angle) * radius;
            double y = groundAt((int) Math.floor(x), (int) Math.floor(center.getY()) + 24, (int) Math.floor(z));
            p.getEntity().health = p.getEntity().maxHealth;
            p.getEntity().dead = false;
            p.setLocation(new Location(x, y, z, (float) Math.toDegrees(angle) + 180f, 0f));
            ModItems.give(p, ration, rations);
            alive.add(p.getName());
        }
        state = State.COUNTDOWN;
        VoxelServer.broadcast("&6&l[HG] &eHunger Games starting! &f" + alive.size() + " tributes, radius " + radius + ".");
        updateSidebars();
        tasks.add(Tasks.countdown(this, countdown, s -> announce("&6Starting in &e" + s, s), () -> {
            state = State.GRACE;
            titleAll("&a&lGO!", "&7Grace period: " + grace + " s");
            VoxelServer.broadcast("&a&l[HG] GO! &fGrace period: " + grace + " s (no fighting).");
            tasks.add(Tasks.countdown(this, grace, s -> announce("&6Grace ends in &e" + s, s), () -> {
                state = State.RUNNING;
                titleAll("&c&lFIGHT", "&7May the odds be ever in your favor");
                VoxelServer.broadcast("&c&l[HG] &fGrace over. May the odds be ever in your favor!");
                updateSidebars();
                checkWinner();
            }));
        }));
    }

    /** Action bar every second for ModLoader clients; chat at 10/5/3/2/1 for everyone. */
    private void announce(String text, int secondsLeft) {
        for (Player p : VoxelServer.getOnlinePlayers()) ModLoader.sendActionBar(p, text);
        if (secondsLeft <= 5 || secondsLeft == 10 || secondsLeft % 30 == 0) VoxelServer.broadcast("&6[HG] " + text);
    }

    private static void titleAll(String title, String subtitle) {
        for (Player p : VoxelServer.getOnlinePlayers()) ModLoader.sendTitle(p, title, subtitle);
    }

    private void updateSidebars() {
        for (Player p : VoxelServer.getOnlinePlayers()) {
            if (state == State.IDLE) { ModLoader.clearSidebar(p); continue; }
            ModLoader.setSidebar(p, "&6&lHunger Games", "&fState: &e" + state, "&fAlive: &a" + alive.size(),
                    alive.contains(p.getName()) ? "&aYou are a tribute" : "&7Spectating");
        }
    }

    private void cancelTasks() { for (Task t : tasks) t.cancel(); tasks.clear(); }

    private void stop(String reason) {
        cancelTasks();
        state = State.IDLE;
        alive.clear();
        VoxelServer.broadcast(reason);
        updateSidebars();
    }

    private void checkWinner() {
        if (state == State.IDLE) return;
        if (alive.size() == 1) {
            String winner = alive.iterator().next();
            titleAll("&6&l" + winner, "&ewins the Hunger Games!");
            stop("&6&l[HG] &e" + winner + " &fwins the Hunger Games!");
        } else if (alive.isEmpty()) stop("&6[HG] &fNobody survived.");
    }

    private void eliminate(String name, String how) {
        if (state == State.IDLE || !alive.remove(name)) return;
        VoxelServer.broadcast("&c[HG] &f" + name + " " + how + ". &7" + alive.size() + " left.");
        updateSidebars();
        if (state == State.RUNNING || state == State.GRACE) checkWinner();
    }

    /** No PvP before the grace period ends, and none against spectators. */
    @EventHandler public void onMelee(PlayerMeleeEvent event) {
        if (state == State.IDLE) return;
        if (state != State.RUNNING || !alive.contains(event.getVictim().getName())) {
            event.setCancelled(true);
            ModLoader.sendActionBar(event.getPlayer(), "&cNo fighting yet!");
        }
    }

    @EventHandler public void onDeath(PlayerDeathEvent event) { eliminate(event.getPlayer().getName(), "has fallen"); }
    @EventHandler public void onQuit(PlayerQuitEvent event) { eliminate(event.getPlayer().getName(), "left the arena"); }
    @EventHandler public void onJoin(PlayerJoinEvent event) { if (state != State.IDLE) event.getPlayer().sendMessage("&6[HG] &fA game is in progress; wait for the next one."); }

    /** ModLoader clients get a welcome title (and the sidebar if a game is running). */
    @EventHandler public void onModdedJoin(ModdedClientJoinEvent event) {
        ModLoader.sendTitle(event.getPlayer(), "&6Hunger Games", "&7/hg start to play");
        if (state != State.IDLE) updateSidebars();
    }

    /** Highest non-air block top around y (scanning down), so tributes do not spawn inside terrain. */
    private double groundAt(int x, int top, int z) {
        for (int y = Math.min(top, 500); y > 1; y--) {
            String name = VoxelServer.blockName(VoxelServer.getBlock(x, y, z));
            if (name != null && !name.equalsIgnoreCase("air") && !name.toLowerCase().contains("water") && !name.toLowerCase().contains("lava")) return y + 1;
        }
        return top;
    }
}
