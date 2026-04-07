package de.dami22.dHome;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.EventPriority;
import org.bukkit.event.EventHandler;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import java.util.Arrays;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.function.Function;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.ItemStack;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import java.util.Collection;
import java.util.ArrayList;
import org.bukkit.configuration.ConfigurationSection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.IOException;
import java.util.HashMap;
import java.util.UUID;
import java.util.Map;
import java.io.File;
import org.bukkit.World;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import java.util.List;
import org.bukkit.Material;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.Plugin;
import org.bukkit.event.Listener;
import org.bukkit.command.TabCompleter;
import org.bukkit.command.CommandExecutor;
import org.bukkit.plugin.java.JavaPlugin;

public class DHome extends JavaPlugin
{
    private static DHome instance;
    private Cfg cfg;
    private Homes homes;
    private Teleport teleport;
    private GUI gui;
    private Sounds sounds;
    
    public void onEnable() {
        (DHome.instance = this).saveDefaultConfig();
        this.cfg = new Cfg(this);
        this.sounds = new Sounds(this);
        this.homes = new Homes(this);
        this.teleport = new Teleport(this);
        this.gui = new GUI(this);
        final Cmd cmd = new Cmd(this);
        final PluginCommand c = this.getCommand("home");
        if (c != null) {
            c.setExecutor((CommandExecutor)cmd);
            c.setTabCompleter((TabCompleter)cmd);
        }
        this.getServer().getPluginManager().registerEvents((Listener)new ClickListener(this), (Plugin)this);
        this.getLogger().info("D-Homes v" + this.getDescription().getVersion() + " aktiviert.");
    }
    
    public void onDisable() {
        if (this.homes != null) {
            this.homes.save();
        }
        this.getLogger().info("D-Homes deaktiviert.");
    }
    
    public static DHome get() {
        return DHome.instance;
    }
    
    public Cfg getCfg() {
        return this.cfg;
    }
    
    public Homes getHomes() {
        return this.homes;
    }
    
    public Teleport getTeleport() {
        return this.teleport;
    }
    
    public GUI getGui() {
        return this.gui;
    }
    
    public Sounds getSounds() {
        return this.sounds;
    }
    
    static class Cfg
    {
        private final DHome p;
        private FileConfiguration c;
        
        Cfg(final DHome p) {
            this.p = p;
            this.reload();
        }
        
        void reload() {
            this.p.reloadConfig();
            this.c = this.p.getConfig();
        }
        
        int maxHomes() {
            return Math.min(this.c.getInt("settings.max-homes", 7), 7);
        }
        
        int delay() {
            return this.c.getInt("settings.teleport-delay", 3);
        }
        
        boolean cancelOnMove() {
            return this.c.getBoolean("settings.cancel-on-move", true);
        }
        
        String namePrefix() {
            return this.c.getString("settings.home-name-prefix", "home");
        }
        
        boolean useNodes() {
            return this.c.getBoolean("permissions.use-nodes", true);
        }
        
        String permPrefix() {
            return this.c.getString("permissions.prefix", "dhome.home");
        }
        
        int defaultHomes() {
            return this.c.getInt("permissions.default-homes", 0);
        }
        
        int maxForPlayer(final Player player) {
            if (!this.useNodes()) {
                return this.maxHomes();
            }
            final String pre = this.permPrefix();
            int max = this.defaultHomes();
            for (int i = 1; i <= 7; ++i) {
                if (player.hasPermission(pre + "." + i)) {
                    max = i;
                }
            }
            return Math.min(max, this.maxHomes());
        }
        
        private String raw(final String path) {
            return this.c.getString("messages." + path, "<red>?" + path);
        }
        
        private String prefixed(final String raw) {
            return raw.replace("<prefix>", this.c.getString("messages.prefix", ""));
        }
        
        Component msg(final String path, final String... repl) {
            return Colors.parse(this.prefixed(this.raw(path)), repl);
        }
        
        String rawCountdown() {
            return this.c.getString("messages.actionbar-countdown", "&#00FFF5Teleport in &f<delay>s");
        }
        
        String guiTitle() {
            return this.c.getString("gui.title", "&#00FFF5&lHOME");
        }
        
        String delTitle() {
            return this.c.getString("gui.delete-title", "<#ff4466>\u26a0 Home wirklich l\u00f6schen?");
        }
        
        Material fillerMat() {
            return this.mat("gui.filler-material", Material.BLACK_STAINED_GLASS_PANE);
        }
        
        String fillerName() {
            return this.c.getString("gui.filler-name", " ");
        }
        
        Material lockedMat() {
            return this.mat("gui.locked-material", Material.RED_STAINED_GLASS_PANE);
        }
        
        String lockedName() {
            return this.c.getString("gui.locked-name", "<#ff4466>\u2717 Gesperrt");
        }
        
        List<String> lockedLore() {
            return this.c.getStringList("gui.locked-lore");
        }
        
        Material bedSetMat() {
            return this.mat("gui.bed-item.set-material", Material.RED_BED);
        }
        
        Material bedEmptyMat() {
            return this.mat("gui.bed-item.empty-material", Material.GRAY_BED);
        }
        
        String bedSetName() {
            return this.c.getString("gui.bed-item.set-name", "&#00FFF5\u2708 <n>");
        }
        
        String bedEmptyName() {
            return this.c.getString("gui.bed-item.empty-name", "<dark_gray>\u2717 Kein Home");
        }
        
        List<String> bedSetLore() {
            return this.c.getStringList("gui.bed-item.set-lore");
        }
        
        List<String> bedEmptyLore() {
            return this.c.getStringList("gui.bed-item.empty-lore");
        }
        
        Material colorEmptyMat() {
            return this.mat("gui.color-item.empty-material", Material.GRAY_STAINED_GLASS_PANE);
        }
        
        String colorEmptyName() {
            return this.c.getString("gui.color-item.empty-name", "<gray>\u2b24 Frei");
        }
        
        List<String> colorEmptyLore() {
            return this.c.getStringList("gui.color-item.empty-lore");
        }
        
        Material colorSetMat() {
            return this.mat("gui.color-item.set-material", Material.CYAN_STAINED_GLASS_PANE);
        }
        
        String colorSetName() {
            return this.c.getString("gui.color-item.set-name", "&#00FFF5\u2b24 Gesetzt");
        }
        
        List<String> colorSetLore() {
            return this.c.getStringList("gui.color-item.set-lore");
        }
        
        int confirmSlot() {
            return this.c.getInt("gui.confirm.confirm-slot", 11);
        }
        
        Material confirmMat() {
            return this.mat("gui.confirm.confirm-material", Material.LIME_STAINED_GLASS_PANE);
        }
        
        String confirmName() {
            return this.c.getString("gui.confirm.confirm-name", "<green>\u2714 Ja, l\u00f6schen!");
        }
        
        List<String> confirmLore() {
            return this.c.getStringList("gui.confirm.confirm-lore");
        }
        
        int cancelSlot() {
            return this.c.getInt("gui.confirm.cancel-slot", 15);
        }
        
        Material cancelMat() {
            return this.mat("gui.confirm.cancel-material", Material.RED_STAINED_GLASS_PANE);
        }
        
        String cancelName() {
            return this.c.getString("gui.confirm.cancel-name", "<red>\u2717 Abbrechen");
        }
        
        List<String> cancelLore() {
            return this.c.getStringList("gui.confirm.cancel-lore");
        }
        
        int infoSlot() {
            return this.c.getInt("gui.confirm.info-slot", 13);
        }
        
        Material infoMat() {
            return this.mat("gui.confirm.info-material", Material.ENDER_EYE);
        }
        
        String infoName() {
            return this.c.getString("gui.confirm.info-name", "&#00FFF5&l<n>");
        }
        
        List<String> infoLore() {
            return this.c.getStringList("gui.confirm.info-lore");
        }
        
        private Material mat(final String path, final Material fallback) {
            final String v = this.c.getString(path, "");
            if (v == null || v.isBlank()) {
                return fallback;
            }
            try {
                return Material.valueOf(v.toUpperCase());
            }
            catch (final Exception e) {
                return fallback;
            }
        }
    }
    
    static class HomeData
    {
        private final String world;
        private final double x;
        private final double y;
        private final double z;
        private final float yaw;
        private final float pitch;
        
        HomeData(final Location loc) {
            this.world = loc.getWorld().getName();
            this.x = loc.getX();
            this.y = loc.getY();
            this.z = loc.getZ();
            this.yaw = loc.getYaw();
            this.pitch = loc.getPitch();
        }
        
        HomeData(final String world, final double x, final double y, final double z, final float yaw, final float pitch) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
        }
        
        Location toLoc() {
            final World w = Bukkit.getWorld(this.world);
            return (w == null) ? null : new Location(w, this.x, this.y, this.z, this.yaw, this.pitch);
        }
        
        String getWorld() {
            return this.world;
        }
        
        double getX() {
            return this.x;
        }
        
        double getY() {
            return this.y;
        }
        
        double getZ() {
            return this.z;
        }
        
        float getYaw() {
            return this.yaw;
        }
        
        float getPitch() {
            return this.pitch;
        }
    }
    
    static class Homes
    {
        private final DHome p;
        private File file;
        private FileConfiguration fc;
        private final Map<UUID, Map<String, HomeData>> cache;
        
        Homes(final DHome p) {
            this.cache = new HashMap<UUID, Map<String, HomeData>>();
            this.p = p;
            this.load();
        }
        
        void load() {
            this.file = new File(this.p.getDataFolder(), "homes.yml");
            if (!this.file.exists()) {
                this.p.getDataFolder().mkdirs();
                try {
                    this.file.createNewFile();
                }
                catch (final IOException e) {
                    this.p.getLogger().severe(e.getMessage());
                }
            }
            this.fc = (FileConfiguration)YamlConfiguration.loadConfiguration(this.file);
            this.cache.clear();
            if (!this.fc.isConfigurationSection("homes")) {
                return;
            }
            for (String u : this.fc.getConfigurationSection("homes").getKeys(false)) {
                UUID uuid;
                try {
                    uuid = UUID.fromString(u);
                }
                catch (final Exception ex) {
                    continue;
                }
                final Map<String, HomeData> map = new LinkedHashMap<String, HomeData>();
                final ConfigurationSection sec = this.fc.getConfigurationSection("homes." + u);
                if (sec == null) {
                    continue;
                }
                for (String n : sec.getKeys(false)) {
                    final String b = "homes." + u + "." + n;
                    map.put(n, new HomeData(this.fc.getString(b + "world", "world"), this.fc.getDouble(b), this.fc.getDouble(b), this.fc.getDouble(b), (float)this.fc.getDouble(b + "yaw"), (float)this.fc.getDouble(b + "pitch")));
                }
                this.cache.put(uuid, map);
            }
        }
        
        void save() {
            this.fc = (FileConfiguration)new YamlConfiguration();
            for (Map.Entry<UUID, Map<String, HomeData>> e : this.cache.entrySet()) {
                final String u = e.getKey().toString();
                for (Map.Entry<String, HomeData> h : e.getValue().entrySet()) {
                    final String b = "homes." + u + "." + (String)h.getKey();
                    final HomeData d = h.getValue();
                    this.fc.set(b + "world", (Object)d.getWorld());
                    this.fc.set(b, (Object)d.getX());
                    this.fc.set(b, (Object)d.getY());
                    this.fc.set(b, (Object)d.getZ());
                    this.fc.set(b + "yaw", (Object)d.getYaw());
                    this.fc.set(b + "pitch", (Object)d.getPitch());
                }
            }
            try {
                this.fc.save(this.file);
            }
            catch (final IOException e2) {
                this.p.getLogger().severe(e2.getMessage());
            }
        }
        
        Map<String, HomeData> all(final Player player) {
            return this.cache.computeIfAbsent(player.getUniqueId(), k -> new LinkedHashMap());
        }
        
        HomeData get(final Player player, final String name) {
            return this.all(player).get(name);
        }
        
        void set(final Player player, final String name, final HomeData d) {
            this.all(player).put(name, d);
            this.save();
        }
        
        boolean del(final Player player, final String name) {
            if (this.all(player).remove(name) != null) {
                this.save();
                return true;
            }
            return false;
        }
        
        List<String> names(final Player player) {
            return new ArrayList<String>(this.all(player).keySet());
        }
        
        String slotName(final int i) {
            return this.p.getCfg().namePrefix() + (i + 1);
        }
    }
    
    static class Teleport
    {
        private final DHome p;
        private final Map<UUID, BukkitTask> tasks;
        private final Map<UUID, Location> starts;
        
        Teleport(final DHome p) {
            this.tasks = new HashMap<UUID, BukkitTask>();
            this.starts = new HashMap<UUID, Location>();
            this.p = p;
        }
        
        void start(final Player player, final String homeName, final Location target) {
            this.cancel(player);
            final Cfg cfg = this.p.getCfg();
            final int delay = cfg.delay();
            if (delay <= 0 || player.hasPermission("dhome.bypass.delay")) {
                this.execute(player, homeName, target);
                return;
            }
            this.starts.put(player.getUniqueId(), player.getLocation().clone());
            this.p.getSounds().play(player, "teleport-start");
            this.p.getSounds().particles(player, "teleport-start");
            final BukkitTask task = new BukkitRunnable() {
                int rem = delay;
                
                public void run() {
                    if (!player.isOnline()) {
                        this.cleanup();
                        this.cancel();
                        return;
                    }
                    if (cfg.cancelOnMove()) {
                        final Location s = Teleport.this.starts.get(player.getUniqueId());
                        if (s != null && Teleport.this.moved(s, player.getLocation())) {
                            this.cleanup();
                            this.cancel();
                            player.sendMessage(cfg.msg("home-teleport-cancelled", new String[0]));
                            Teleport.this.p.getSounds().play(player, "teleport-cancelled");
                            return;
                        }
                    }
                    if (this.rem <= 0) {
                        this.cleanup();
                        this.cancel();
                        Teleport.this.execute(player, homeName, target);
                        return;
                    }
                    player.sendActionBar(Colors.parse(cfg.rawCountdown().replace("<delay>", String.valueOf(this.rem)).replace("<n>", homeName)));
                    Teleport.this.p.getSounds().play(player, "teleport-tick");
                    --this.rem;
                }
                
                void cleanup() {
                    Teleport.this.tasks.remove(player.getUniqueId());
                    Teleport.this.starts.remove(player.getUniqueId());
                }
            }.runTaskTimer((Plugin)this.p, 0L, 20L);
            this.tasks.put(player.getUniqueId(), task);
        }
        
        private void execute(final Player player, final String homeName, final Location target) {
            final Cfg cfg = this.p.getCfg();
            if (!player.isOnline() || target == null || target.getWorld() == null) {
                if (player.isOnline()) {
                    player.sendMessage(cfg.msg("world-not-found", new String[0]));
                }
                return;
            }
            player.teleport(target);
            player.sendMessage(cfg.msg("home-teleported", "<n>", homeName));
            this.p.getSounds().play(player, "teleport-arrive");
            this.p.getSounds().particles(player, "teleport-arrive", target);
        }
        
        void cancel(final Player player) {
            final BukkitTask t = this.tasks.remove(player.getUniqueId());
            if (t != null) {
                t.cancel();
            }
            this.starts.remove(player.getUniqueId());
        }
        
        private boolean moved(final Location a, final Location b) {
            return !a.getWorld().equals((Object)b.getWorld()) || a.getBlockX() != b.getBlockX() || a.getBlockY() != b.getBlockY() || a.getBlockZ() != b.getBlockZ();
        }
    }
    
    static class Sounds
    {
        private final DHome p;
        
        Sounds(final DHome p) {
            this.p = p;
        }
        
        void play(final Player player, final String key) {
            final String path = "sounds." + key;
            final String name = this.p.getConfig().getString(path + "sound");
            if (name == null) {
                return;
            }
            try {
                final Sound s = Sound.valueOf(name);
                final float vol = (float)this.p.getConfig().getDouble(path + "volume", 1.0);
                final float pit = (float)this.p.getConfig().getDouble(path + "pitch", 1.0);
                player.playSound(player.getLocation(), s, vol, pit);
            }
            catch (final Exception ex) {}
        }
        
        void particles(final Player player, final String key) {
            this.particles(player, key, player.getLocation());
        }
        
        void particles(final Player player, final String key, final Location loc) {
            final String path = "particles." + key;
            if (!this.p.getConfig().getBoolean(path + "enabled", false)) {
                return;
            }
            final String name = this.p.getConfig().getString(path + "type");
            if (name == null) {
                return;
            }
            try {
                final Particle part = Particle.valueOf(name);
                final int count = this.p.getConfig().getInt(path + "count", 20);
                final double spread = this.p.getConfig().getDouble(path + "spread", 0.5);
                player.getWorld().spawnParticle(part, loc.clone().add(0.0, 1.0, 0.0), count, spread, spread, spread, 0.05);
            }
            catch (final Exception ex) {}
        }
    }
    
    static class Colors
    {
        private static final MiniMessage MM;
        private static final Pattern HEX;
        
        static Component parse(final String text) {
            if (text == null || text.isEmpty()) {
                return (Component)Component.empty();
            }
            return Colors.MM.deserialize((Object)codes(hex(text)));
        }
        
        static Component parse(String text, final String... repl) {
            if (text == null) {
                return (Component)Component.empty();
            }
            for (int i = 0; i + 1 < repl.length; i += 2) {
                text = text.replace(repl[i], repl[i + 1]);
            }
            return parse(text);
        }
        
        static String strip(final String text) {
            if (text == null) {
                return "";
            }
            return Colors.MM.stripTags(codes(hex(text)));
        }
        
        private static String hex(final String t) {
            final Matcher m = Colors.HEX.matcher(t);
            final StringBuffer sb = new StringBuffer();
            while (m.find()) {
                m.appendReplacement(sb, "<#" + m.group(1));
            }
            m.appendTail(sb);
            return sb.toString();
        }
        
        private static String codes(final String t) {
            return t.replace("&0", "<black>").replace("&1", "<dark_blue>").replace("&2", "<dark_green>").replace("&3", "<dark_aqua>").replace("&4", "<dark_red>").replace("&5", "<dark_purple>").replace("&6", "<gold>").replace("&7", "<gray>").replace("&8", "<dark_gray>").replace("&9", "<blue>").replace("&a", "<green>").replace("&b", "<aqua>").replace("&c", "<red>").replace("&d", "<light_purple>").replace("&e", "<yellow>").replace("&f", "<white>").replace("&k", "<obfuscated>").replace("&l", "<bold>").replace("&m", "<strikethrough>").replace("&n", "<underlined>").replace("&o", "<italic>").replace("&r", "<reset>");
        }
        
        static {
            MM = MiniMessage.miniMessage();
            HEX = Pattern.compile("&#([0-9a-fA-F]{6})");
        }
    }
    
    static class IB
    {
        private final ItemStack item;
        private final ItemMeta meta;
        
        IB(final Material mat) {
            this.item = new ItemStack(mat);
            this.meta = this.item.getItemMeta();
        }
        
        IB name(final String n) {
            this.meta.displayName(Colors.parse(n));
            return this;
        }
        
        IB name(final Component c) {
            this.meta.displayName(c);
            return this;
        }
        
        IB lore(final List<String> lines) {
            this.meta.lore((List)lines.stream().map((Function<? super Object, ?>)Colors::parse).collect((Collector<? super Object, ?, List<? super Object>>)Collectors.toList()));
            return this;
        }
        
        IB lore(final String... lines) {
            return this.lore(Arrays.asList(lines));
        }
        
        ItemStack build() {
            this.item.setItemMeta(this.meta);
            return this.item;
        }
        
        static ItemStack filler(final Material mat, final String name) {
            return new IB(mat).name(name).build();
        }
    }
    
    static class GUI
    {
        static final int BED = 10;
        static final int COLOR = 19;
        private static final int[] FILLERS;
        private final DHome p;
        
        static int bed(final int i) {
            return 10 + i;
        }
        
        static int color(final int i) {
            return 19 + i;
        }
        
        GUI(final DHome p) {
            this.p = p;
        }
        
        void open(final Player player) {
            final Cfg cfg = this.p.getCfg();
            final Inventory inv = Bukkit.createInventory((InventoryHolder)null, 36, Colors.parse(cfg.guiTitle()));
            final ItemStack fill = IB.filler(cfg.fillerMat(), cfg.fillerName());
            for (final int s : GUI.FILLERS) {
                inv.setItem(s, fill);
            }
            final int max = cfg.maxForPlayer(player);
            final Homes hm = this.p.getHomes();
            for (int i = 0; i < 7; ++i) {
                final String name = hm.slotName(i);
                final HomeData data = hm.get(player, name);
                final boolean set = data != null;
                if (i >= max) {
                    final int finalI = i;
                    final List<String> ll = cfg.lockedLore().stream().map(l -> l.replace("<slot>", String.valueOf(finalI + 1))).collect((Collector<? super Object, ?, List<String>>)Collectors.toList());
                    final ItemStack locked = new IB(cfg.lockedMat()).name(cfg.lockedName().replace("<slot>", String.valueOf(i + 1))).lore(ll).build();
                    inv.setItem(bed(i), locked);
                    inv.setItem(color(i), locked);
                }
                else {
                    inv.setItem(bed(i), this.buildBed(cfg, player, name, data, set));
                    inv.setItem(color(i), this.buildColor(cfg, name, data, set));
                }
            }
            player.openInventory(inv);
            this.p.getSounds().play(player, "gui-open");
        }
        
        private ItemStack buildBed(final Cfg cfg, final Player player, final String name, final HomeData data, final boolean set) {
            if (!set) {
                return new IB(cfg.bedEmptyMat()).name(cfg.bedEmptyName()).lore(cfg.bedEmptyLore()).build();
            }
            if (cfg.bedSetMat() == Material.PLAYER_HEAD) {
                final ItemStack s = new ItemStack(Material.PLAYER_HEAD);
                final SkullMeta m = (SkullMeta)s.getItemMeta();
                m.setOwningPlayer((OfflinePlayer)player);
                m.displayName(Colors.parse(cfg.bedSetName().replace("<n>", name)));
                m.lore((List)lore(cfg.bedSetLore(), name, data).stream().map((Function<? super Object, ?>)Colors::parse).collect((Collector<? super Object, ?, List<? super Object>>)Collectors.toList()));
                s.setItemMeta((ItemMeta)m);
                return s;
            }
            return new IB(cfg.bedSetMat()).name(cfg.bedSetName().replace("<n>", name)).lore(lore(cfg.bedSetLore(), name, data)).build();
        }
        
        private ItemStack buildColor(final Cfg cfg, final String name, final HomeData data, final boolean set) {
            if (set) {
                return new IB(cfg.colorSetMat()).name(cfg.colorSetName()).lore(lore(cfg.colorSetLore(), name, data)).build();
            }
            return new IB(cfg.colorEmptyMat()).name(cfg.colorEmptyName()).lore(cfg.colorEmptyLore()).build();
        }
        
        static List<String> lore(final List<String> raw, final String name, final HomeData data) {
            return raw.stream().map(l -> {
                l = l.replace("<n>", name);
                if (data != null) {
                    l = l.replace("<world>", data.getWorld()).replace("<x>", String.valueOf((int)data.getX())).replace("<y>", String.valueOf((int)data.getY())).replace("<z>", String.valueOf((int)data.getZ()));
                }
                return l;
            }).collect((Collector<? super Object, ?, List<String>>)Collectors.toList());
        }
        
        static {
            FILLERS = new int[] { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 17, 18, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35 };
        }
    }
    
    static class DelGUI
    {
        private final DHome p;
        
        DelGUI(final DHome p) {
            this.p = p;
        }
        
        void open(final Player player, final String name, final HomeData data) {
            final Cfg cfg = this.p.getCfg();
            final Inventory inv = Bukkit.createInventory((InventoryHolder)null, 36, Colors.parse(cfg.delTitle()));
            final ItemStack fill = IB.filler(cfg.fillerMat(), cfg.fillerName());
            for (int i = 0; i < 36; ++i) {
                inv.setItem(i, fill);
            }
            inv.setItem(cfg.confirmSlot(), new IB(cfg.confirmMat()).name(cfg.confirmName().replace("<n>", name)).lore(GUI.lore(cfg.confirmLore(), name, data)).build());
            inv.setItem(cfg.cancelSlot(), new IB(cfg.cancelMat()).name(cfg.cancelName().replace("<n>", name)).lore(GUI.lore(cfg.cancelLore(), name, data)).build());
            inv.setItem(cfg.infoSlot(), new IB(cfg.infoMat()).name(cfg.infoName().replace("<n>", name)).lore(GUI.lore(cfg.infoLore(), name, data)).build());
            player.openInventory(inv);
            this.p.getSounds().play(player, "delete-confirm-open");
        }
    }
    
    static class ClickListener implements Listener
    {
        private final DHome p;
        
        ClickListener(final DHome p) {
            this.p = p;
        }
        
        @EventHandler(priority = EventPriority.HIGH)
        public void onDrag(final InventoryDragEvent e) {
            final HumanEntity whoClicked = e.getWhoClicked();
            if (whoClicked instanceof final Player player) {
                final String t = this.title(player);
                if (this.isMain(t) || this.isDel(t)) {
                    e.setCancelled(true);
                }
            }
        }
        
        @EventHandler(priority = EventPriority.HIGH)
        public void onClick(final InventoryClickEvent e) {
            final HumanEntity whoClicked = e.getWhoClicked();
            if (!(whoClicked instanceof Player)) {
                return;
            }
            final Player player = (Player)whoClicked;
            if (e.getClickedInventory() == null) {
                return;
            }
            final String t = this.title(player);
            if (this.isMain(t)) {
                e.setCancelled(true);
                this.handleMain(player, e.getSlot(), e.getClick());
                return;
            }
            if (this.isDel(t)) {
                e.setCancelled(true);
                this.handleDel(player, e.getSlot());
            }
        }
        
        private void handleMain(final Player player, final int slot, final ClickType click) {
            final Cfg cfg = this.p.getCfg();
            final Homes hm = this.p.getHomes();
            final int max = cfg.maxForPlayer(player);
            for (int i = 0; i < 7; ++i) {
                if (slot == GUI.bed(i) || slot == GUI.color(i)) {
                    if (i >= max) {
                        this.p.getSounds().play(player, "teleport-cancelled");
                        player.sendMessage(cfg.msg("no-slot-permission", "<slot>", String.valueOf(i + 1)));
                        return;
                    }
                    final String name = hm.slotName(i);
                    final HomeData data = hm.get(player, name);
                    final boolean set = data != null;
                    if (slot == GUI.bed(i)) {
                        if (!set) {
                            return;
                        }
                        final Location target = data.toLoc();
                        if (target == null) {
                            player.closeInventory();
                            player.sendMessage(cfg.msg("world-not-found", new String[0]));
                            return;
                        }
                        player.closeInventory();
                        this.p.getTeleport().start(player, name, target);
                        return;
                    }
                    else if (slot == GUI.color(i)) {
                        final boolean left = click == ClickType.LEFT || click == ClickType.SHIFT_LEFT;
                        final boolean right = click == ClickType.RIGHT || click == ClickType.SHIFT_RIGHT;
                        if (left && !set) {
                            hm.set(player, name, new HomeData(player.getLocation()));
                            player.sendMessage(cfg.msg("home-set", "<n>", name));
                            this.p.getSounds().play(player, "home-set");
                            this.p.getSounds().particles(player, "home-set");
                            this.p.getGui().open(player);
                        }
                        else if (right && set) {
                            this.p.getSounds().play(player, "gui-click");
                            player.closeInventory();
                            new DelGUI(this.p).open(player, name, data);
                        }
                        else {
                            this.p.getSounds().play(player, "gui-click");
                        }
                        return;
                    }
                }
            }
        }
        
        private void handleDel(final Player player, final int slot) {
            final Cfg cfg = this.p.getCfg();
            final Homes hm = this.p.getHomes();
            final String name = this.resolveFromDelGUI(player);
            if (name == null) {
                player.closeInventory();
                return;
            }
            if (slot == cfg.confirmSlot()) {
                final boolean ok = hm.del(player, name);
                player.closeInventory();
                player.sendMessage(ok ? cfg.msg("home-deleted", "<n>", name) : cfg.msg("home-not-found", "<n>", name));
                if (ok) {
                    this.p.getSounds().play(player, "confirm-delete");
                }
            }
            else if (slot == cfg.cancelSlot()) {
                this.p.getSounds().play(player, "gui-click");
                player.closeInventory();
                this.p.getGui().open(player);
            }
        }
        
        private String resolveFromDelGUI(final Player player) {
            final Cfg cfg = this.p.getCfg();
            final Homes hm = this.p.getHomes();
            final Inventory inv = player.getOpenInventory().getTopInventory();
            final ItemStack info = inv.getItem(cfg.infoSlot());
            if (info == null || !info.hasItemMeta()) {
                return null;
            }
            final Component actual = info.getItemMeta().displayName();
            for (int i = 0; i < 7; ++i) {
                final String n = hm.slotName(i);
                if (Colors.parse(cfg.infoName().replace("<n>", n)).equals((Object)actual)) {
                    return n;
                }
            }
            final Iterator<String> iterator = hm.names(player).iterator();
            while (iterator.hasNext()) {
                final String n = iterator.next();
                if (Colors.parse(cfg.infoName().replace("<n>", n)).equals((Object)actual)) {
                    return n;
                }
            }
            return null;
        }
        
        private String title(final Player player) {
            if (player.getOpenInventory() == null) {
                return "";
            }
            return PlainTextComponentSerializer.plainText().serialize(player.getOpenInventory().title());
        }
        
        private boolean isMain(final String t) {
            return t.equals(Colors.strip(this.p.getCfg().guiTitle()));
        }
        
        private boolean isDel(final String t) {
            return t.equals(Colors.strip(this.p.getCfg().delTitle()));
        }
    }
    
    static class Cmd implements CommandExecutor, TabCompleter
    {
        private final DHome p;
        
        Cmd(final DHome p) {
            this.p = p;
        }
        
        public boolean onCommand(final CommandSender sender, final Command command, final String label, final String[] args) {
            final Cfg cfg = this.p.getCfg();
            if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
                if (!sender.hasPermission("dhome.reload")) {
                    sender.sendMessage(cfg.msg("no-permission", new String[0]));
                    return true;
                }
                cfg.reload();
                sender.sendMessage(cfg.msg("config-reloaded", new String[0]));
                return true;
            }
            else {
                if (!(sender instanceof Player)) {
                    sender.sendMessage(cfg.msg("player-only", new String[0]));
                    return true;
                }
                final Player player = (Player)sender;
                if (!player.hasPermission("dhome.use")) {
                    player.sendMessage(cfg.msg("no-permission", new String[0]));
                    return true;
                }
                this.p.getGui().open(player);
                return true;
            }
        }
        
        public List<String> onTabComplete(final CommandSender sender, final Command command, final String alias, final String[] args) {
            final List<String> list = new ArrayList<String>();
            if (args.length == 1 && sender.hasPermission("dhome.reload") && "reload".startsWith(args[0].toLowerCase())) {
                list.add("reload");
            }
            return list;
        }
    }
}
