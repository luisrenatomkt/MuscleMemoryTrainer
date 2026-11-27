package com.musclememory.input;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCraftResult;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Observa (somente leitura) as mudanças no inventário/crafting comparando snapshots a cada frame.
 * Não clica, não move itens e não interfere no inventário.
 */
final class InventoryObserver {
    private final InputManager im;
    private boolean open, havePrev, prevResult, prevCursor;
    private int prevGrid, prevInvalid, prevHot;

    InventoryObserver(InputManager im) { this.im = im; }

    private static boolean validIngredient(Item it) {
        return it == Items.bowl || it == Item.getItemFromBlock(Blocks.red_mushroom)
                || it == Item.getItemFromBlock(Blocks.brown_mushroom);
    }

    void frame(long ns) {
        Minecraft mc = Minecraft.getMinecraft();
        boolean now = mc.thePlayer != null && mc.currentScreen instanceof GuiContainer;
        if (now != open) {
            open = now;
            im.emit(new Signal(ns, Signals.INV_STATE, open, -1));
            havePrev = false;
        }
        if (!open) return;

        Container c = mc.thePlayer.openContainer;
        if (c == null) return;
        int grid = 0, invalid = 0;
        boolean result = false;
        for (Slot s : c.inventorySlots) {
            ItemStack st = s.getStack();
            if (st == null) continue;
            if (s.inventory instanceof InventoryCrafting) {
                grid += st.stackSize;
                if (!validIngredient(st.getItem())) invalid += st.stackSize;
            } else if (s.inventory instanceof InventoryCraftResult) {
                if (st.getItem() == Items.mushroom_stew) result = true;
            }
        }
        ItemStack cur = mc.thePlayer.inventory.getItemStack();
        boolean hasCursor = cur != null;
        int hot = 0;
        for (int i = 0; i < 9; i++) {
            ItemStack h = mc.thePlayer.inventory.mainInventory[i];
            if (h != null && h.getItem() == Items.mushroom_stew) hot++;
        }

        if (!havePrev) {
            havePrev = true;
        } else {
            if (prevResult && grid < prevGrid) {
                im.emit(new Signal(ns, Signals.CRAFT_DONE, true, -1));
            } else if (hasCursor && !prevCursor) {
                im.emit(new Signal(ns, Signals.CURSOR_PICK, true, validIngredient(cur.getItem()) ? 1 : 0));
            }
            if (grid > prevGrid) im.emit(new Signal(ns, Signals.GRID_PLACE, true, grid));
            if (invalid > prevInvalid) im.emit(new Signal(ns, Signals.GRID_WRONG, true, -1));
            if (hot > prevHot) im.emit(new Signal(ns, Signals.HOTBAR_SOUP, true, hot));
        }
        prevGrid = grid;
        prevInvalid = invalid;
        prevResult = result;
        prevCursor = hasCursor;
        prevHot = hot;
    }
}
