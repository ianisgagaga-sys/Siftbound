package dev.siftbound.paper;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.ChatColor;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class SiftboundPlugin extends JavaPlugin implements Listener {
    private NamespacedKey itemKey;
    private NamespacedKey bookKey;
    private final Map<UUID, List<ItemStack>> pending = new HashMap<>();
    private File pendingFile;

    @Override public void onEnable() {
        itemKey = new NamespacedKey(this, "siftbound");
        bookKey = new NamespacedKey(this, "siftbound_book");
        pendingFile = new File(getDataFolder(), "pending.yml");
        loadPending();
        Bukkit.getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("siftbound")).setExecutor(this::onCommand);
        getLogger().info("Siftbound enabled.");
    }

    @Override public void onDisable() { savePending(); }

    private boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sender.sendMessage(ChatColor.LIGHT_PURPLE + "Siftbound commands:");
            sender.sendMessage(ChatColor.GRAY + "/siftbound book - get a Siftbound Tome");
            sender.sendMessage(ChatColor.GRAY + "/siftbound apply - enchant the item in your main hand");
            return true;
        }
        if (!(sender instanceof Player player)) { sender.sendMessage("Players only."); return true; }
        if (args[0].equalsIgnoreCase("book")) {
            if (!player.hasPermission("siftbound.book")) { player.sendMessage(ChatColor.RED + "No permission."); return true; }
            ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
            ItemMeta meta = book.getItemMeta();
            meta.setDisplayName(ChatColor.LIGHT_PURPLE + "Siftbound Tome");
            meta.setLore(List.of(ChatColor.GRAY + "An ancient Sift Dimension enchantment", ChatColor.DARK_PURPLE + "Siftbound"));
            meta.getPersistentDataContainer().set(bookKey, PersistentDataType.BYTE, (byte) 1);
            book.setItemMeta(meta);
            Map<Integer, ItemStack> leftovers = player.getInventory().addItem(book);
            leftovers.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
            player.sendMessage(ChatColor.LIGHT_PURPLE + "You received a Siftbound Tome. Hold an item in your other hand and right-click with the Tome.");
            return true;
        }
        if (args[0].equalsIgnoreCase("apply")) {
            if (!player.hasPermission("siftbound.apply")) { player.sendMessage(ChatColor.RED + "No permission."); return true; }
            ItemStack held = player.getInventory().getItemInMainHand();
            if (held.getType().isAir()) { player.sendMessage(ChatColor.RED + "Hold an item first."); return true; }
            markSiftbound(held);
            player.getInventory().setItemInMainHand(held);
            player.sendMessage(ChatColor.LIGHT_PURPLE + "Siftbound applied. This item will return after death.");
            return true;
        }
        player.sendMessage(ChatColor.RED + "Unknown subcommand. Use /siftbound help.");
        return true;
    }

    private boolean isSiftbound(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(itemKey, PersistentDataType.BYTE);
    }

    private boolean isSiftboundBook(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(bookKey, PersistentDataType.BYTE);
    }

    private void markSiftbound(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.BYTE, (byte) 1);
        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        String label = ChatColor.DARK_PURPLE + "Siftbound";
        if (!lore.contains(label)) lore.add(label);
        meta.setLore(lore);
        item.setItemMeta(meta);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onTomeUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() == null) return;
        Player player = event.getPlayer();
        EquipmentSlot tomeHand = event.getHand();
        ItemStack tome = tomeHand == EquipmentSlot.HAND
            ? player.getInventory().getItemInMainHand()
            : player.getInventory().getItemInOffHand();
        if (!isSiftboundBook(tome)) return;

        ItemStack target = tomeHand == EquipmentSlot.HAND
            ? player.getInventory().getItemInOffHand()
            : player.getInventory().getItemInMainHand();
        if (target == null || target.getType().isAir() || isSiftbound(target)) {
            player.sendMessage(ChatColor.RED + "Hold the item you want to enchant in your other hand.");
            return;
        }

        markSiftbound(target);
        if (tomeHand == EquipmentSlot.HAND) {
            player.getInventory().setItemInOffHand(target);
        } else {
            player.getInventory().setItemInMainHand(target);
        }
        if (tome.getAmount() <= 1) tome = null;
        else tome.setAmount(tome.getAmount() - 1);
        if (tomeHand == EquipmentSlot.HAND) player.getInventory().setItemInMainHand(tome);
        else player.getInventory().setItemInOffHand(tome);
        event.setCancelled(true);
        player.sendMessage(ChatColor.LIGHT_PURPLE + "Siftbound applied. Your item's state will be preserved on death.");
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        if (event.getKeepInventory()) return;
        List<ItemStack> recovered = new ArrayList<>();
        Iterator<ItemStack> iterator = event.getDrops().iterator();
        while (iterator.hasNext()) {
            ItemStack drop = iterator.next();
            if (isSiftbound(drop)) {
                recovered.add(drop.clone());
                iterator.remove();
            }
        }
        if (!recovered.isEmpty()) {
            pending.computeIfAbsent(event.getEntity().getUniqueId(), ignored -> new ArrayList<>()).addAll(recovered);
            savePending();
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        restorePending(event.getPlayer());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        restorePending(event.getPlayer());
    }

    private void restorePending(Player player) {
        UUID id = player.getUniqueId();
        List<ItemStack> items = pending.get(id);
        if (items == null || items.isEmpty()) return;
        List<ItemStack> recoveryCopy = items.stream().map(ItemStack::clone).toList();
        Bukkit.getScheduler().runTask(this, () -> {
            for (ItemStack item : recoveryCopy) {
                Map<Integer, ItemStack> leftovers = player.getInventory().addItem(item);
                leftovers.values().forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
            }
            pending.remove(id);
            savePending();
        });
    }

    private void loadPending() {
        if (!pendingFile.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(pendingFile);
        for (String key : yaml.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                List<ItemStack> items = new ArrayList<>();
                for (Object value : yaml.getList(key, Collections.emptyList())) if (value instanceof ItemStack item) items.add(item);
                if (!items.isEmpty()) pending.put(uuid, items);
            } catch (IllegalArgumentException ex) { getLogger().warning("Skipping invalid pending player UUID: " + key); }
        }
    }

    private void savePending() {
        if (!getDataFolder().exists()) getDataFolder().mkdirs();
        YamlConfiguration yaml = new YamlConfiguration();
        pending.forEach((uuid, items) -> yaml.set(uuid.toString(), items));
        try { yaml.save(pendingFile); }
        catch (IOException ex) { getLogger().severe("Could not save pending Siftbound items: " + ex.getMessage()); }
    }
}
