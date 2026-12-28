package fr.arkadium.musicscreen;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Jukebox;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.*;

public final class ArkadiumMusicScreen extends JavaPlugin implements Listener {
    private final Map<String, Screen> screens = new HashMap<>();
    private BukkitTask ticker;

    @Override public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
        ticker = Bukkit.getScheduler().runTaskTimer(this, this::tickScreens, 20L,
                Math.max(10L, getConfig().getLong("update-period-ticks", 20L)));
        getLogger().info("ArkadiumMusicScreen active. Place 6 black concrete blocks in a 3x2 wall.");
    }

    @Override public void onDisable() {
        if (ticker != null) ticker.cancel();
        for (Screen screen : screens.values()) removeDisplay(screen);
        screens.clear();
    }

    @EventHandler public void onPlace(BlockPlaceEvent event) {
        if (event.getBlockPlaced().getType() != Material.BLACK_CONCRETE) return;
        Bukkit.getScheduler().runTask(this, () -> detectAround(event.getBlockPlaced()));
    }

    @EventHandler public void onBreak(BlockBreakEvent event) {
        Block broken = event.getBlock();
        for (Screen screen : new ArrayList<>(screens.values())) {
            if (screen.contains(broken.getLocation())) {
                removeDisplay(screen);
                screens.remove(screen.key);
            }
        }
        if (broken.getType() == Material.BLACK_CONCRETE) {
            Bukkit.getScheduler().runTask(this, () -> {
                // A structure can no longer be valid after a block is removed.
                for (Screen screen : new ArrayList<>(screens.values())) {
                    if (!screen.isValid()) {
                        removeDisplay(screen);
                        screens.remove(screen.key);
                    }
                }
            });
        }
    }

    private void detectAround(Block placed) {
        for (int facing = 0; facing < 4; facing++) {
            for (int dx = -2; dx <= 0; dx++) {
                for (int dz = -2; dz <= 0; dz++) {
                    for (int dy = -1; dy <= 0; dy++) {
                    int x = placed.getX() + dx;
                    int y = placed.getY() + dy;
                    int z = placed.getZ() + dz;
                    Screen candidate = makeCandidate(placed.getWorld(), x, y, z, facing);
                    if (candidate != null && candidate.isValid()) {
                        if (screens.containsKey(candidate.key)) return;
                        screens.put(candidate.key, candidate);
                        spawnDisplay(candidate);
                        getLogger().info("Ecran 3x2 detecte en " + x + "," + y + "," + z);
                        return;
                    }
                    }
                }
            }
        }
    }

    // facing 0/1: screen plane spans X; facing 2/3: screen plan spans Z.

    private Screen makeCandidate(World world, int x, int y, int z, int facing) {
        boolean alongX = facing < 2;
        int baseX = x, baseZ = z;
        if (alongX) {
            // The six blocks must share the same Z coordinate.
        } else {
            // The six blocks must share the same X coordinate.
            baseX = x;
            baseZ = z;
        }
        Location[] blocks = new Location[6];
        int i = 0;
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) {
                int bx = baseX + (alongX ? col : 0);
                int bz = baseZ + (alongX ? 0 : col);
                blocks[i++] = new Location(world, bx, y + row, bz);
            }
        }
        String key = world.getUID() + ":" + baseX + ":" + y + ":" + baseZ + ":" + facing;
        float yaw = switch (facing) {
            case 0 -> 180f; // front toward -Z
            case 1 -> 0f;   // front toward +Z
            case 2 -> 90f;  // front toward -X
            default -> -90f;// front toward +X
        };
        return new Screen(key, world, blocks, alongX, yaw);
    }

    private void spawnDisplay(Screen screen) {
        Location center = screen.centerFront();
        TextDisplay display = screen.world.spawn(center, TextDisplay.class, entity -> {
            entity.setBillboard(Display.Billboard.FIXED);
            entity.setRotation(screen.yaw, 0f);
            entity.setAlignment(TextDisplay.TextAlignment.CENTER);
            entity.setSeeThrough(false);
            entity.setShadowed(true);
            entity.setDefaultBackground(false);
            entity.setBackgroundColor(org.bukkit.Color.fromARGB(170, 5, 12, 28));
            entity.setLineWidth(330);
            entity.setPersistent(true);
            entity.text(Component.text("ARKADIUM MUSIC", NamedTextColor.AQUA, TextDecoration.BOLD));
            entity.setTransformation(new Transformation(new Vector3f(0, 0, 0),
                    new AxisAngle4f(0, 0, 0, 1), new Vector3f(1.0f, 1.0f, 1.0f),
                    new AxisAngle4f(0, 0, 0, 1)));
        });
        screen.display = display;
        screen.startedAt = 0L;
        screen.lastRecord = "";
    }

    private void tickScreens() {
        for (Screen screen : new ArrayList<>(screens.values())) {
            if (!screen.isValid()) {
                removeDisplay(screen);
                screens.remove(screen.key);
                continue;
            }
            if (screen.display == null || !screen.display.isValid()) {
                spawnDisplay(screen);
            }
            updateDisplay(screen);
        }
    }

    private void updateDisplay(Screen screen) {
        int radius = getConfig().getInt("jukebox-search-radius", 5);
        Jukebox found = null;
        Location jukeboxLocation = null;
        for (int x = -radius; x <= radius && found == null; x++) {
            for (int y = -radius; y <= radius && found == null; y++) {
                for (int z = -radius; z <= radius && found == null; z++) {
                    Block block = screen.world.getBlockAt(screen.anchorX() + x, screen.anchorY() + y, screen.anchorZ() + z);
                    if (block.getType() == Material.JUKEBOX && block.getState() instanceof Jukebox jukebox && jukebox.isPlaying()) {
                        found = jukebox;
                        jukeboxLocation = block.getLocation();
                    }
                }
            }
        }

        Component text;
        if (found == null) {
            screen.startedAt = 0L;
            screen.lastRecord = "";
            text = Component.text("ARKADIUM MUSIC\n", NamedTextColor.AQUA, TextDecoration.BOLD)
                    .append(Component.text("Insere un disque dans un jukebox proche", NamedTextColor.GRAY));
        } else {
            ItemStack record = found.getRecord();
            String title = displayName(record);
            if (!title.equals(screen.lastRecord)) {
                screen.lastRecord = title;
                screen.startedAt = System.currentTimeMillis();
            }
            // Read the track from its section so titles containing dots are handled safely.
            int duration = getConfig().getConfigurationSection("tracks") == null
                    ? 0 : getConfig().getConfigurationSection("tracks").getInt(title, 0);
            if (duration <= 0) {
                text = Component.text("♪ " + title + "\n", NamedTextColor.AQUA, TextDecoration.BOLD)
                        .append(Component.text("Duree non configuree", NamedTextColor.YELLOW));
            } else {
                long elapsed = Math.max(0, (System.currentTimeMillis() - screen.startedAt) / 1000L);
                long remaining = Math.max(0, duration - elapsed);
                int length = Math.max(5, getConfig().getInt("display.progress-length", 20));
                int filled = (int) Math.min(length, Math.round((double) Math.min(duration, elapsed) / duration * length));
                String bar = "█".repeat(filled) + "░".repeat(Math.max(0, length - filled));
                String clock = String.format("%d:%02d / -%d:%02d", elapsed / 60, elapsed % 60, remaining / 60, remaining % 60);
                text = Component.text("♪ " + title + "\n", NamedTextColor.AQUA, TextDecoration.BOLD)
                        .append(Component.text(bar + "\n", NamedTextColor.GREEN))
                        .append(Component.text(clock, NamedTextColor.WHITE));
            }
        }
        screen.display.text(text);
    }

    private String displayName(ItemStack item) {
        if (item == null || item.getType().isAir()) return "Aucun disque";
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            var plain = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText();
            // Modern custom discs may use the item_name component instead of custom_name.
            if (meta.hasItemName()) {
                String name = plain.serialize(meta.itemName()).trim();
                if (!name.isEmpty()) return name;
            }
            if (meta.hasDisplayName()) {
                String name = plain.serialize(meta.displayName()).trim();
                if (!name.isEmpty()) return name;
            }
            // Some custom-disc plugins expose their track title as the first lore line.
            if (meta.hasLore() && meta.lore() != null) {
                for (Component line : meta.lore()) {
                    String name = plain.serialize(line).trim();
                    if (!name.isEmpty()) return name;
                }
            }
        }
        return item.getType().name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    private void removeDisplay(Screen screen) {
        if (screen.display != null && screen.display.isValid()) screen.display.remove();
        screen.display = null;
    }

    private final class Screen {
        final String key;
        final World world;
        final Location[] blocks;
        final boolean alongX;
        final float yaw;
        TextDisplay display;
        long startedAt;
        String lastRecord = "";

        Screen(String key, World world, Location[] blocks, boolean alongX, float yaw) {
            this.key = key; this.world = world; this.blocks = blocks; this.alongX = alongX; this.yaw = yaw;
        }
        boolean isValid() {
            for (Location loc : blocks) if (loc.getBlock().getType() != Material.BLACK_CONCRETE) return false;
            return true;
        }
        boolean contains(Location loc) {
            for (Location b : blocks) if (b.getBlockX() == loc.getBlockX() && b.getBlockY() == loc.getBlockY()
                    && b.getBlockZ() == loc.getBlockZ() && b.getWorld().equals(loc.getWorld())) return true;
            return false;
        }
        int anchorX() { return blocks[0].getBlockX(); }
        int anchorY() { return blocks[0].getBlockY(); }
        int anchorZ() { return blocks[0].getBlockZ(); }
        Location centerFront() {
            double x = anchorX() + (alongX ? 1.5 : 0.5);
            double y = anchorY() + 1.0;
            double z = anchorZ() + (alongX ? (yaw == 180f ? -0.035 : 1.035) : 0.5);
            if (!alongX) x = anchorX() + (yaw == 90f ? -0.035 : 1.035);
            return new Location(world, x, y, z);
        }
    }
}
