package com.example.crystalpvp;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Applies the active preset's inventory layout with normal container clicks (the same packets the vanilla
 * inventory screen sends). Clicks are queued and sent a few per tick.
 * Layout index: 0..8 hotbar, 9..35 main inventory, 36 offhand.
 */
public final class InventoryManager {
    private InventoryManager() {}

    private record Op(ClickType type, int slot, int button) {}

    private static final ArrayDeque<Op> QUEUE = new ArrayDeque<>();
    private static Map<Item, Integer> prevCounts = null;
    private static int tickCounter = 0;
    private static int lastDrops = 0;

    public static int queued() { return QUEUE.size(); }
    /** Whole stacks thrown away by the last Arrange Now (Drop Extras). */
    public static int lastDrops() { return lastDrops; }

    // ------------------------------------------------------------ tick
    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.gameMode == null) { prevCounts = null; QUEUE.clear(); return; }

        int budget = Math.max(1, PvpConfig.I.invOpsPerTick);
        while (budget-- > 0 && !QUEUE.isEmpty()) {
            Op op = QUEUE.poll();
            mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, op.slot, op.button, op.type, mc.player);
        }

        if (!PvpConfig.I.autoSort || mc.screen != null || !QUEUE.isEmpty()) return;
        if (++tickCounter % 10 != 0) return;

        Map<Item, Integer> counts = counts(mc);
        if (prevCounts != null) {
            Set<Item> grown = new HashSet<>();
            for (Map.Entry<Item, Integer> e : counts.entrySet())
                if (e.getValue() > prevCounts.getOrDefault(e.getKey(), 0)) grown.add(e.getKey());
            if (!grown.isEmpty()) {
                String[] layout = PvpConfig.active().layout;
                if (PvpConfig.I.dropExtras) QUEUE.addAll(dropPlan(mc, layout, grown));
                QUEUE.addAll(plan(mc, layout, grown));
            }
        }
        prevCounts = counts;
    }

    /** One-click re-arrange. @return number of clicks queued */
    public static int arrangeNow(Minecraft mc) {
        if (mc.player == null || mc.gameMode == null) return 0;
        String[] layout = PvpConfig.active().layout;
        List<Op> drops = PvpConfig.I.dropExtras ? dropPlan(mc, layout, null) : List.of();
        List<Op> ops = plan(mc, layout, null);
        QUEUE.addAll(drops);
        QUEUE.addAll(ops);
        lastDrops = drops.size();
        prevCounts = null; // the sorting itself must not look like "new items"
        String msg;
        if (ops.isEmpty() && drops.isEmpty()) msg = "[Crystal Optimizer] Inventory already matches the layout";
        else if (drops.isEmpty()) msg = "[Crystal Optimizer] Arranging inventory (" + ops.size() + " clicks)";
        else msg = "[Crystal Optimizer] Dropping " + drops.size() + " unused stack(s), arranging (" + ops.size() + " clicks)";
        mc.player.displayClientMessage(Component.literal(msg), true);
        return ops.size();
    }

    // ------------------------------------------------------------ planning
    private static Item itemAt(Inventory inv, int idx) {
        ItemStack st = inv.getItem(idx == 36 ? 40 : idx);
        return st.isEmpty() ? null : st.getItem();
    }

    private static Map<Item, Integer> counts(Minecraft mc) {
        Map<Item, Integer> m = new HashMap<>();
        Inventory inv = mc.player.getInventory();
        for (int i = 0; i <= 36; i++) {
            ItemStack st = inv.getItem(i == 36 ? 40 : i);
            if (!st.isEmpty()) m.merge(st.getItem(), st.getCount(), Integer::sum);
        }
        return m;
    }

    private static int[] order() {
        int[] o = new int[37];
        int n = 0;
        for (int i = 0; i <= 8; i++) o[n++] = i;
        o[n++] = 36;
        for (int i = 9; i <= 35; i++) o[n++] = i;
        return o;
    }

    /** Items in the inventory that the layout does not use at all; button 1 throws the whole stack. */
    private static List<Op> dropPlan(Minecraft mc, String[] layout, Set<Item> only) {
        List<Op> ops = new ArrayList<>();
        if (layout == null) return ops;
        Set<Item> keep = new HashSet<>();
        for (String key : layout) {
            Item it = ItemPalette.get(key);
            if (it != null) keep.add(it);
        }
        if (keep.isEmpty()) return ops; // an empty preset must never throw the inventory away
        Inventory inv = mc.player.getInventory();
        for (int idx = 0; idx <= 36; idx++) {
            Item cur = itemAt(inv, idx);
            if (cur != null && !keep.contains(cur) && (only == null || only.contains(cur)))
                ops.add(new Op(ClickType.THROW, menuSlot(idx), 1));
        }
        return ops;
    }

    private static List<Op> plan(Minecraft mc, String[] layout, Set<Item> only) {
        List<Op> ops = new ArrayList<>();
        if (layout == null) return ops;
        Inventory inv = mc.player.getInventory();
        Item[] cur = new Item[37], want = new Item[37];
        for (int i = 0; i < 37; i++) {
            cur[i] = itemAt(inv, i);
            want[i] = i < layout.length ? ItemPalette.get(layout[i]) : null;
        }
        int[] order = order();
        for (int t : order) {
            Item w = want[t];
            if (w == null || (only != null && !only.contains(w)) || cur[t] == w) continue;
            int src = -1;
            for (int j : order) {
                if (j != t && cur[j] == w && want[j] != w) { src = j; break; }
            }
            if (src < 0) continue;
            swapOps(ops, t, src);
            Item tmp = cur[t]; cur[t] = cur[src]; cur[src] = tmp;
        }
        return ops;
    }

    private static int menuSlot(int idx) { return idx <= 8 ? 36 + idx : (idx == 36 ? 45 : idx); }

    private static void swapOps(List<Op> ops, int a, int b) {
        int ma = menuSlot(a), mb = menuSlot(b);
        if (a <= 8) ops.add(new Op(ClickType.SWAP, mb, a));
        else if (b <= 8) ops.add(new Op(ClickType.SWAP, ma, b));
        else if (a == 36) ops.add(new Op(ClickType.SWAP, mb, 40));
        else if (b == 36) ops.add(new Op(ClickType.SWAP, ma, 40));
        else {
            ops.add(new Op(ClickType.PICKUP, ma, 0));
            ops.add(new Op(ClickType.PICKUP, mb, 0));
            ops.add(new Op(ClickType.PICKUP, ma, 0));
        }
    }
}
