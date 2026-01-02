package mocha.treasurebags;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

public class TreasureBagRegistry {
    public static final ItemGroup TREASURE_BAGS_GROUP = ItemGroup.create(ItemGroup.Row.TOP, 0)
            .displayName(net.minecraft.text.Text.literal("Treasure Bags"))
            .icon(() -> new ItemStack(Items.CHEST))
            .build();

    // Placeholder item used when building ItemStacks pre-registration; will be replaced as we register.
    //public static Item ITEM_PLACEHOLDER = Items.AIR;

    private static final Map<String, Item> REGISTERED = new HashMap<>();

    public static final Item TREASURE_BAG = Registry.register(
            Registries.ITEM,
            new Identifier(TreasureBags.MOD_ID, "treasure_bag"),
            new TreasureBagItem(new Item.Settings()
                    .fireproof()
                    .rarity(Rarity.EPIC)
            )
    );

    public static void initialize() {
        // Ensure config is loaded
        Config.load();

        for (Map.Entry<String, JsonObject> e : Config.getEntries().entrySet()) {

            String key = e.getKey(); // entity name
            ItemStack stack = new ItemStack(TREASURE_BAG);
            NbtCompound nbt = new NbtCompound();
            nbt.putString(TreasureBagItem.NBT_ENTITY, key);
            stack.setNbt(nbt);

            ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT)
                    .register((itemGroup) -> itemGroup.add(stack));
        }
    }

    private static @NotNull ItemStack getItemStack(Map.Entry<String, JsonObject> e, String key, Item item) {
        JsonObject obj = e.getValue(); // object

        String namespaceID = key.substring(0, key.indexOf(":")); // gets namespace
        String entityID = key.substring(key.indexOf(":") + 1); // gets entity id

        String color1 = obj.has("color1") ? obj.get("color1").getAsString() : "#FFFFFF";
        String color2 = obj.has("color2") ? obj.get("color2").getAsString() : "#FFFFFF";

        // create item stack to add NBT
        ItemStack stack = new ItemStack(item);
        NbtCompound nbt = new NbtCompound();
        nbt.putString(TreasureBagItem.NBT_ENTITY, key);
        nbt.putString(TreasureBagItem.NBT_COLOR1, color1 == null ? "#FFFFFF" : color1);
        nbt.putString(TreasureBagItem.NBT_COLOR2, color2 == null ? "#FFFFFF" : color2);
        stack.setNbt(nbt);
        return stack;
    }

    public static ItemStack createForEntity(String entityId) {
        Item item = new TreasureBagItem(new Item.Settings()
                .fireproof()
                .rarity(Rarity.EPIC)
        );
        ItemStack stack = new ItemStack(item);
        NbtCompound tag = new NbtCompound();
        tag.putString(TreasureBagItem.NBT_ENTITY, entityId);
        stack.setNbt(tag);
        return stack;
    }
}
