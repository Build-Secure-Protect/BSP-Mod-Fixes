package com.mrgregles.bsp_mod_fixes.gametest;

import com.mrgregles.bsp_mod_fixes.BSPModFixes;
import com.mrgregles.bsp_mod_fixes.MixinFixPlugin;
import com.mrgregles.bsp_mod_fixes.fix.Fixes;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ArmorStandView;
import lehjr.numina.common.container.ArmorStandMenu;
import lehjr.numina.common.entity.NuminaArmorStand;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;

/**
 * F-65 against the packets of two other mods the servers run, which act on the slots of whatever menu the sender has open
 * without asking the menu whether it is still valid: Inventory Sorter's three actions (sort, one item in, one item out) and
 * EMI's recipe fill. Each test loads the other mod's real server code by reflection (neither is compiled against here), so
 * it runs only when that mod is loaded: {@code -PwithPacketMods} loads both. Whatever such a packet does, an item must
 * exist exactly once afterwards. What they show: Inventory Sorter does nothing at the stand's slots, fix or no fix (it
 * leaves out a container whose slots are of different classes); EMI's packet does reach them, and against Numina's snapshot
 * (the fix's mixins switched off) it hands a second viewer a second copy.
 */
@GameTestHolder(BSPModFixes.MODID)
@PrefixGameTestTemplate(false)
public class ArmorStandPacketGameTests {
    private static final String TAG = "BSP-Mod Fixes test:";
    private static final int CHEST = 1; // the menu's slots: head, chest, legs, feet, off hand, main hand
    private static final int MAIN_HAND = 5;

    private static boolean fixOn(GameTestHelper h) {
        boolean on = !Fixes.skipped().containsKey(ArmorStandView.ID);
        h.assertTrue(on || Fixes.skipped().get(ArmorStandView.ID).equals(MixinFixPlugin.SKIP_REASON), ArmorStandView.ID + " is applied or switched off for this run: " + Fixes.skipped());
        return on;
    }

    private static int inv(AbstractContainerMenu menu, ServerPlayer p, int inventorySlot) {
        for (int i = 0; i < menu.slots.size(); i++) {
            if (menu.slots.get(i).container == p.getInventory() && menu.slots.get(i).getContainerSlot() == inventorySlot) {
                return i;
            }
        }
        throw new AssertionError("the menu has no slot for inventory slot " + inventorySlot);
    }

    /** How many of the item exist: on the stands, in the players' whole inventories, on the menus' cursors and on the ground. */
    private static int total(ServerLevel level, BlockPos around, Item item, List<NuminaArmorStand> stands, List<ServerPlayer> players, List<AbstractContainerMenu> menus) {
        int n = 0;
        for (NuminaArmorStand stand : stands) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack worn = stand.getItemBySlot(slot);
                n += worn.is(item) ? worn.getCount() : 0;
            }
        }
        for (ServerPlayer p : players) {
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack held = p.getInventory().getItem(i);
                n += held.is(item) ? held.getCount() : 0;
            }
        }
        for (AbstractContainerMenu menu : menus) {
            n += menu.getCarried().is(item) ? menu.getCarried().getCount() : 0;
        }
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(around).inflate(6))) {
            n += e.getItem().is(item) ? e.getItem().getCount() : 0;
        }
        return n;
    }

    private static void clearGround(ServerLevel level, BlockPos around) {
        level.getEntitiesOfClass(ItemEntity.class, new AABB(around).inflate(6)).forEach(ItemEntity::discard);
    }

    // ---------------------------------------------------------------- Inventory Sorter

    /** Inventory Sorter's server work for one action message, as its packet handler queues it. */
    private static final class Sorter {
        final Class<?> actionClass;
        final Method message;
        final Method work;

        Sorter() throws ReflectiveOperationException {
            actionClass = Class.forName("cpw.mods.inventorysorter.Action");
            message = actionClass.getMethod("message", Slot.class);
            work = Class.forName("cpw.mods.inventorysorter.ServerHandler")
                    .getDeclaredMethod("lambda$onMessage$0", Class.forName("cpw.mods.inventorysorter.Network$ActionMessage"), ServerPlayer.class);
            work.setAccessible(true);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        void send(String action, ServerPlayer sender, AbstractContainerMenu menu, int slot) throws ReflectiveOperationException {
            sender.containerMenu = menu;
            work.invoke(null, message.invoke(Enum.valueOf((Class) actionClass, action), menu.getSlot(slot)), sender);
        }
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void inventory_sorters_actions_leave_each_stand_item_existing_once(GameTestHelper h) throws ReflectiveOperationException {
        if (!ModList.get().isLoaded("inventorysorter")) {
            Fixes.LOGGER.info("{} Inventory Sorter is not loaded, its actions are not sent at the armor stand screen (add -PwithPacketMods)", TAG);
            h.succeed();
            return;
        }
        boolean fixOn = fixOn(h);
        Sorter sorter = new Sorter();
        ServerLevel level = h.getLevel();
        Vec3 at = h.absoluteVec(new Vec3(6.5, 2, 16.5));
        BlockPos atPos = BlockPos.containing(at);
        ServerPlayer a = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
        a.moveTo(at.add(1, 0, 0));
        ServerPlayer b = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
        b.moveTo(at.add(-1, 0, 0));
        List<ServerPlayer> players = List.of(a, b);
        String[] actions = {"ONEITEMOUT", "ONEITEMIN", "SORT"};
        clearGround(level, atPos);

        // sanity: the actions are live. At a chest, one item out moves a stick to the sender and a sort merges the stacks
        SimpleContainer box = new SimpleContainer(27);
        box.setItem(20, new ItemStack(Items.STICK, 5));
        box.setItem(11, new ItemStack(Items.STICK, 2));
        ChestMenu chest = ChestMenu.threeRows(9, a.getInventory(), box);
        sorter.send("ONEITEMOUT", a, chest, 20);
        sorter.send("SORT", a, chest, 20);
        h.assertTrue(a.getInventory().countItem(Items.STICK) == 1 && box.getItem(0).is(Items.STICK) && box.getItem(0).getCount() == 6,
                "Inventory Sorter's actions work at a chest: the sender has " + a.getInventory().countItem(Items.STICK) + " stick(s), the chest's first slot " + box.getItem(0));
        a.getInventory().clearContent();

        // every action at every stand slot, by both viewers in turn. Inventory Sorter leaves out a container whose slots are
        // of different classes, and the stand's six are of three: it does nothing there, with the fix or without
        NuminaArmorStand first = new NuminaArmorStand(level, at.x, at.y, at.z);
        level.addFreshEntity(first);
        first.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK, 5));
        first.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        a.getInventory().setItem(9, new ItemStack(Items.STICK, 3));
        ArmorStandMenu ma = new ArmorStandMenu(1, a.getInventory(), first);
        ArmorStandMenu mb = new ArmorStandMenu(2, b.getInventory(), first);
        List<NuminaArmorStand> stands = List.of(first);
        List<AbstractContainerMenu> menus = List.of(ma, mb);
        StringBuilder wrong = new StringBuilder();
        for (int round = 0; round < 3; round++) {
            for (String action : actions) {
                for (int slot = 0; slot < 6; slot++) {
                    for (ServerPlayer sender : players) {
                        sorter.send(action, sender, sender == a ? ma : mb, slot);
                        int sticks = total(level, atPos, Items.STICK, stands, players, menus);
                        int chestplates = total(level, atPos, Items.DIAMOND_CHESTPLATE, stands, players, menus);
                        if (sticks != 8 || chestplates != 1) {
                            wrong.append(action).append(" at slot ").append(slot).append(": ").append(sticks).append(" sticks, ").append(chestplates).append(" chestplates; ");
                        }
                    }
                }
            }
        }
        h.assertTrue(wrong.length() == 0, "no action by either viewer made or lost an item: " + wrong);
        h.assertTrue(first.getItemBySlot(EquipmentSlot.MAINHAND).getCount() == 5 && first.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE)
                && a.getInventory().countItem(Items.STICK) == 3, "and the stand wears what it wore: Inventory Sorter does not reach its slots");
        ma.removed(a);
        mb.removed(b);
        first.discard();
        a.getInventory().clearContent();
        b.getInventory().clearContent();
        clearGround(level, atPos);

        // the stale screen: A puts a chestplate on, B opens, A takes it back, B's actions reach for it
        NuminaArmorStand second = new NuminaArmorStand(level, at.x, at.y, at.z);
        level.addFreshEntity(second);
        a.getInventory().setItem(0, new ItemStack(Items.DIAMOND_CHESTPLATE));
        ma = new ArmorStandMenu(3, a.getInventory(), second);
        ma.clicked(inv(ma, a, 0), 0, ClickType.PICKUP, a);
        ma.clicked(CHEST, 0, ClickType.PICKUP, a);
        mb = new ArmorStandMenu(4, b.getInventory(), second);
        ma.clicked(CHEST, 0, ClickType.PICKUP, a);
        ma.clicked(inv(ma, a, 0), 0, ClickType.PICKUP, a);
        stands = List.of(second);
        menus = List.of(ma, mb);
        for (String action : actions) {
            sorter.send(action, b, mb, CHEST);
        }
        int afterStale = total(level, atPos, Items.DIAMOND_CHESTPLATE, stands, players, menus);
        h.assertTrue(afterStale == 1 && b.getInventory().countItem(Items.DIAMOND_CHESTPLATE) == 0,
                "the second viewer's actions take nothing from a screen opened before the item was taken back, " + (fixOn ? "with the fix" : "as shipped") + ": " + afterStale);
        ma.removed(a);
        mb.removed(b);
        second.discard();
        a.getInventory().clearContent();
        b.getInventory().clearContent();
        clearGround(level, atPos);

        // the destroyed stand: its screen is still the sender's open menu when the actions arrive
        NuminaArmorStand third = new NuminaArmorStand(level, at.x, at.y, at.z);
        level.addFreshEntity(third);
        a.getInventory().setItem(0, new ItemStack(Items.DIAMOND_CHESTPLATE));
        a.getInventory().setItem(1, new ItemStack(Items.IRON_CHESTPLATE));
        ma = new ArmorStandMenu(5, a.getInventory(), third);
        ma.clicked(inv(ma, a, 0), 0, ClickType.PICKUP, a);
        ma.clicked(CHEST, 0, ClickType.PICKUP, a);
        third.hurt(level.damageSources().explosion(null, null), 10f);
        stands = List.of(third);
        menus = List.of(ma);
        for (int round = 0; round < 2; round++) {
            for (String action : actions) {
                for (int slot = 0; slot < 6; slot++) {
                    sorter.send(action, a, ma, slot);
                }
                sorter.send(action, a, ma, inv(ma, a, 1));
            }
        }
        int diamond = total(level, atPos, Items.DIAMOND_CHESTPLATE, List.of(), players, menus);
        int iron = total(level, atPos, Items.IRON_CHESTPLATE, List.of(), players, menus);
        h.assertTrue(diamond == 1 && iron == 1, "at a destroyed stand's screen the dropped chestplate exists once and the sender's own is not lost, "
                + (fixOn ? "with the fix" : "as shipped") + ": " + diamond + ", " + iron);
        Fixes.LOGGER.info("{} Inventory Sorter's three actions at the armor stand screen ({}): nothing moved, made or lost", TAG, fixOn ? "fix on" : "as shipped");
        ma.removed(a);
        a.containerMenu = a.inventoryMenu;
        b.containerMenu = b.inventoryMenu;
        a.getInventory().clearContent();
        clearGround(level, atPos);
        h.succeed();
    }

    // ---------------------------------------------------------------- EMI

    /** EMI's recipe-fill packet, built as its client builds it and applied as its server handler applies it. */
    private static void fill(ServerPlayer sender, AbstractContainerMenu menu, List<Slot> from, List<Slot> into, List<ItemStack> stacks) throws ReflectiveOperationException {
        Class<?> packet = Class.forName("dev.emi.emi.network.FillRecipeC2SPacket");
        Constructor<?> make = packet.getConstructor(AbstractContainerMenu.class, int.class, List.class, List.class, Slot.class, List.class);
        sender.containerMenu = menu;
        packet.getMethod("apply", Player.class).invoke(make.newInstance(menu, 0, from, into, null, stacks), sender);
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void emis_recipe_fill_leaves_each_stand_item_existing_once(GameTestHelper h) throws ReflectiveOperationException {
        if (!ModList.get().isLoaded("emi")) {
            Fixes.LOGGER.info("{} EMI is not loaded, its recipe-fill packet is not sent at the armor stand screen (add -PwithPacketMods)", TAG);
            h.succeed();
            return;
        }
        boolean fixOn = fixOn(h);
        ServerLevel level = h.getLevel();
        Vec3 at = h.absoluteVec(new Vec3(16.5, 2, 16.5));
        BlockPos atPos = BlockPos.containing(at);
        ServerPlayer a = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
        a.moveTo(at.add(1, 0, 0));
        ServerPlayer b = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
        b.moveTo(at.add(-1, 0, 0));
        List<ServerPlayer> players = List.of(a, b);
        clearGround(level, atPos);

        // two screens open on a stand that wears a chestplate; each viewer's packet names the chest slot as a slot to clear
        NuminaArmorStand first = new NuminaArmorStand(level, at.x, at.y, at.z);
        level.addFreshEntity(first);
        first.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        ArmorStandMenu ma = new ArmorStandMenu(1, a.getInventory(), first);
        ArmorStandMenu mb = new ArmorStandMenu(2, b.getInventory(), first);
        List<NuminaArmorStand> stands = List.of(first);
        List<AbstractContainerMenu> menus = List.of(ma, mb);
        fill(a, ma, List.of(), List.of(ma.getSlot(CHEST)), List.of());
        h.assertTrue(a.getInventory().countItem(Items.DIAMOND_CHESTPLATE) == 1 && first.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "EMI's packet took the chestplate off the stand for the first viewer");
        fill(b, mb, List.of(), List.of(mb.getSlot(CHEST)), List.of());
        fill(b, mb, List.of(mb.getSlot(CHEST)), List.of(mb.getSlot(inv(mb, b, 0))), List.of(new ItemStack(Items.DIAMOND_CHESTPLATE)));
        int afterTwo = total(level, atPos, Items.DIAMOND_CHESTPLATE, stands, players, menus);
        Fixes.LOGGER.info("{} EMI's recipe fill by two viewers at one chest slot ({}): {} chestplate(s)", TAG, fixOn ? "fix on" : "as shipped", afterTwo);
        if (fixOn) {
            h.assertTrue(afterTwo == 1 && b.getInventory().countItem(Items.DIAMOND_CHESTPLATE) == 0, "the second viewer's packets find a bare stand: " + afterTwo);
        } else {
            h.assertTrue(afterTwo == 2, "as shipped the second viewer's stale screen hands out a second chestplate: " + afterTwo);
        }
        a.getInventory().clearContent();
        b.getInventory().clearContent();
        clearGround(level, atPos);

        // a fill that puts an item on the stand: the sender's iron chestplate replaces the worn diamond one
        first.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        a.getInventory().setItem(0, new ItemStack(Items.IRON_CHESTPLATE));
        ArmorStandMenu mc = new ArmorStandMenu(3, a.getInventory(), first);
        ArmorStandMenu md = new ArmorStandMenu(4, b.getInventory(), first);
        menus = List.of(mc, md);
        fill(a, mc, List.of(mc.getSlot(inv(mc, a, 0))), List.of(mc.getSlot(CHEST)), List.of(new ItemStack(Items.IRON_CHESTPLATE)));
        fill(b, md, List.of(), List.of(md.getSlot(CHEST)), List.of());
        fill(a, mc, List.of(), List.of(mc.getSlot(CHEST)), List.of());
        int diamond = total(level, atPos, Items.DIAMOND_CHESTPLATE, stands, players, menus);
        int iron = total(level, atPos, Items.IRON_CHESTPLATE, stands, players, menus);
        Fixes.LOGGER.info("{} EMI's recipe fill placing and clearing by two viewers ({}): {} diamond, {} iron chestplate(s)", TAG, fixOn ? "fix on" : "as shipped", diamond, iron);
        if (fixOn) {
            h.assertTrue(diamond == 1 && iron == 1, "after a placing fill and two clearing fills each chestplate exists once: " + diamond + ", " + iron);
        }
        a.getInventory().clearContent();
        b.getInventory().clearContent();
        clearGround(level, atPos);

        // the destroyed stand
        NuminaArmorStand gone = new NuminaArmorStand(level, at.x, at.y, at.z);
        level.addFreshEntity(gone);
        gone.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        a.getInventory().setItem(0, new ItemStack(Items.IRON_CHESTPLATE));
        ArmorStandMenu me = new ArmorStandMenu(5, a.getInventory(), gone);
        gone.hurt(level.damageSources().explosion(null, null), 10f);
        fill(a, me, List.of(), List.of(me.getSlot(CHEST)), List.of());
        fill(a, me, List.of(me.getSlot(inv(me, a, 0))), List.of(me.getSlot(CHEST)), List.of(new ItemStack(Items.IRON_CHESTPLATE)));
        diamond = total(level, atPos, Items.DIAMOND_CHESTPLATE, List.of(), players, List.of(me));
        iron = total(level, atPos, Items.IRON_CHESTPLATE, List.of(), players, List.of(me));
        Fixes.LOGGER.info("{} EMI's recipe fill at the screen of a destroyed stand ({}): {} diamond and {} iron chestplate(s) outside the dead stand", TAG, fixOn ? "fix on" : "as shipped", diamond, iron);
        if (fixOn) {
            h.assertTrue(diamond == 1 && iron == 1, "the dropped chestplate exists once and the sender's own is dropped, not lost: " + diamond + ", " + iron);
        }
        a.containerMenu = a.inventoryMenu;
        b.containerMenu = b.inventoryMenu;
        a.getInventory().clearContent();
        gone.discard();
        first.discard();
        clearGround(level, atPos);
        h.succeed();
    }
}
