package com.resourceful_refinement.client.gui.radial.demo;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.client.gui.radial.RadialEntry;
import com.resourceful_refinement.client.gui.radial.RadialIcon;
import com.resourceful_refinement.client.gui.radial.RadialLayout;
import com.resourceful_refinement.client.gui.radial.RadialMenuDefinition;
import com.resourceful_refinement.client.gui.radial.RadialMenuWidget;
import com.resourceful_refinement.client.gui.radial.RadialMenus;
import com.resourceful_refinement.client.gui.radial.RadialSize;
import com.resourceful_refinement.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Development-only {@code /rr_radial} command for checking menus by eye:
 * <ul>
 *   <li>{@code open <two|four|eight> <small|medium|large>}: a fixed menu;</li>
 *   <li>{@code hold <two|four|eight> <small|medium|large>}: from now on, holding the use button opens this menu;</li>
 *   <li>{@code entries <count>}: the same, with a large menu of that many entries, to see layouts and pages;</li>
 *   <li>{@code hold off}: gives the use button back;</li>
 *   <li>{@code gallery <small|medium|large>}: every layout side by side, inside another screen.</li>
 * </ul>
 */
@EventBusSubscriber(modid = ResourcefulRefinementMain.MOD_ID, value = Dist.CLIENT)
public final class RadialDemoCommand {
    private static final SimpleCommandExceptionType UNKNOWN = new SimpleCommandExceptionType(Component.literal("Unknown layout or size"));
    private static @Nullable RadialMenuDefinition<String> heldMenu;

    private RadialDemoCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("rr_radial")
                .then(Commands.literal("open").then(Commands.argument("layout", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(names(RadialLayout.values()), builder))
                        .then(Commands.argument("size", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(names(RadialSize.values()), builder))
                                .executes(context -> {
                                    RadialMenuDefinition<String> menu = menu(layout(context), size(context)).build();
                                    return afterChatCloses(() -> RadialMenus.openFixed(menu));
                                }))))
                .then(Commands.literal("hold")
                        .then(Commands.literal("off").executes(context -> {
                            heldMenu = null;
                            return 1;
                        }))
                        .then(Commands.argument("layout", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(names(RadialLayout.values()), builder))
                                .then(Commands.argument("size", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(names(RadialSize.values()), builder))
                                        .executes(context -> {
                                            heldMenu = menu(layout(context), size(context)).build();
                                            return 1;
                                        }))))
                .then(Commands.literal("entries").then(Commands.argument("count", IntegerArgumentType.integer(1, 100)).executes(context -> {
                    heldMenu = numbered(IntegerArgumentType.getInteger(context, "count"));
                    return 1;
                })))
                .then(Commands.literal("gallery").then(Commands.argument("size", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(names(RadialSize.values()), builder))
                        .executes(context -> {
                            RadialSize size = size(context);
                            return afterChatCloses(() -> Minecraft.getInstance().setScreen(new Gallery(size)));
                        }))));
    }

    private static int afterChatCloses(Runnable action) {
        Minecraft.getInstance().tell(action);
        return 1;
    }

    private static <E extends Enum<E>> List<String> names(E[] values) {
        return Arrays.stream(values).map(value -> value.name().toLowerCase(Locale.ROOT)).toList();
    }

    private static RadialLayout layout(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return parse(RadialLayout.values(), StringArgumentType.getString(context, "layout"));
    }

    private static RadialSize size(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return parse(RadialSize.values(), StringArgumentType.getString(context, "size"));
    }

    private static <E extends Enum<E>> E parse(E[] values, String name) throws CommandSyntaxException {
        for (E value : values) if (value.name().equalsIgnoreCase(name)) return value;
        throw UNKNOWN.create();
    }

    @SubscribeEvent
    static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        if (heldMenu == null || !event.isUseItem()) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        // Fires once for each hand
        if (Minecraft.getInstance().screen == null) RadialMenus.openHeld(heldMenu, event.getKeyMapping());
    }

    // -------------------------------------------------------------------------
    // Contents
    // -------------------------------------------------------------------------
    /** Shows one of everything: details, a disabled entry, a submenu, a long label and, in the larger layouts, a gap. */
    public static RadialMenuDefinition.Builder<String> menu(RadialLayout layout, RadialSize size) {
        RadialMenuDefinition.Builder<String> menu = RadialMenuDefinition.<String>builder(RadialDemoCommand::chosen)
                .title(Component.literal("Build")).layout(layout).size(size);
        List<RadialEntry<String>> entries = List.of(
                entry("Drill Pylon", new ItemStack(ModBlocks.DRILL_PYLON_HEAD.get()))
                        .withDetail((graphics, font, ink) -> ink.drawCentred(graphics, font, Component.literal("48 items"), 0, ink.detail())),
                entry("Cyclotron", new ItemStack(ModBlocks.CYCLOTRON_CONTROLLER.get())).enabledWhen(() -> false),
                entry("Tools", AllItems.WRENCH.asStack()).opening(() -> menu(RadialLayout.TWO, size).build()),
                entry("Brass Casing", AllBlocks.BRASS_CASING.asStack()),
                entry("Precision Mechanism Workshop", AllItems.PRECISION_MECHANISM.asStack()),
                entry("Diamond", new ItemStack(Items.DIAMOND)),
                entry("Submenu", new ItemStack(Items.CHEST)).opening(() -> menu(RadialLayout.FOUR, size).build()));
        // Four segments with four entries, eight with seven
        entries.subList(0, Math.min(layout.count(), entries.size())).forEach(menu::entry);
        return menu;
    }

    private static RadialMenuDefinition<String> numbered(int count) {
        RadialMenuDefinition.Builder<String> menu = RadialMenuDefinition.<String>builder(RadialDemoCommand::chosen).title(Component.literal("Build")).size(RadialSize.LARGE);
        for (int i = 1; i <= count; i++) menu.entry(entry("Entry " + i, new ItemStack(Items.IRON_INGOT, Math.min(i, 64))));
        return menu.build();
    }

    private static RadialEntry<String> entry(String name, ItemStack icon) {
        return RadialEntry.of(name, Component.literal(name), RadialIcon.item(icon));
    }

    private static void chosen(String name) {
        Minecraft.getInstance().gui.setOverlayMessage(Component.literal("Chose " + name), false);
    }

    private static final class Gallery extends Screen {
        private final RadialSize size;

        private Gallery(RadialSize size) {
            super(Component.literal("Radial menus"));
            this.size = size;
        }

        @Override
        protected void init() {
            for (RadialLayout layout : RadialLayout.values()) {
                RadialMenuWidget widget = new RadialMenuWidget(menu(layout, size).build(), width / 2, height / 2);
                widget.setX(widget.getX() + (layout.ordinal() - 1) * widget.getWidth());
                addRenderableWidget(widget);
            }
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
