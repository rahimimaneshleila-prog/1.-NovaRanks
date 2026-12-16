package com.nova.ranks;

import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.TooltipFlag;
import java.util.List;

/** Server-authoritative 6-row inventory menu. Menu clicks are interpreted on the server. */
public class NovaMenu extends AbstractContainerMenu {
    private final SimpleContainer panel = new SimpleContainer(54);
    private final Inventory playerInventory;

    public NovaMenu(int id, Inventory inventory) {
        super(NovaMenus.NOVA.get(), id);
        this.playerInventory = inventory;
        buildPanel();
        for (int row = 0; row < 6; row++) for (int col = 0; col < 9; col++)
            this.addSlot(new Slot(panel, col + row * 9, 8 + col * 18, 18 + row * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
                @Override public boolean mayPickup(Player player) { return false; }
            });
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 198));
    }

    private void buildPanel() {
        icon(10, Items.NAME_TAG, "Rank editor", "Create, rename and recolor ranks");
        icon(12, Items.PLAYER_HEAD, "Players", "Assign or remove a player's rank");
        icon(14, Items.FIREWORK_STAR, "Cosmetic effects", "Configure rank particles and trails");
        icon(16, Items.FEATHER, "Flight", "Permanent or timed flight permissions");
        icon(28, Items.POTION, "Potion abilities", "Speed, Jump Boost and other limited effects");
        icon(30, Items.WRITABLE_BOOK, "Chat formatting", "Rank prefix and chat color");
        icon(32, Items.COMPARATOR, "Settings", "Limits, durations and configuration");
        icon(49, Items.BARRIER, "Close", "Close this menu");
        icon(4, Items.NETHER_STAR, "NOVA Ranks", "Admin-only rank management");
    }
    private void icon(int slot, net.minecraft.world.item.Item item, String name, String description) {
        ItemStack stack = new ItemStack(item);
        stack.setHoverName(Component.literal(name).withStyle(ChatFormatting.GOLD));
        stack.getOrCreateTag().putBoolean("NovaPanelButton", true);
        stack.getOrCreateTag().putString("NovaAction", name);
        panel.setItem(slot, stack);
    }

    @Override public void clicked(int slotId, int button, net.minecraft.world.inventory.ClickType clickType, Player player) {
        if (slotId >= 0 && slotId < 54 && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            ItemStack clicked = panel.getItem(slotId);
            String action = clicked.getOrCreateTag().getString("NovaAction");
            if ("Close".equals(action)) { serverPlayer.closeContainer(); return; }
            if (!action.isBlank()) serverPlayer.sendSystemMessage(Component.literal("NOVA: " + action + " — بخش مدیریت در نسخه توسعه بعدی تکمیل می‌شود.").withStyle(ChatFormatting.YELLOW));
            return;
        }
        // The panel is read-only; normal player inventory interaction is left disabled for safety.
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
    @Override public boolean stillValid(Player player) { return player.hasPermissions(2); }
}
