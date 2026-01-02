package mocha.treasurebags;

import com.google.gson.JsonElement;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;
import net.minecraft.registry.Registries;

import java.util.Map;
import java.util.Optional;

public class TreasureBagsClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ColorProviderRegistry.ITEM.register(
                TreasureBagsClient::getTreasureBagColor,
                TreasureBagRegistry.TREASURE_BAG
        );
    }

    public static int getTreasureBagColor(ItemStack stack, int tintIndex) {
        // tintIndex 0 = base layer
        // tintIndex 1 = accent layer
        if (tintIndex > 1) {
            return 0xFFFFFF;
        }

        NbtCompound nbt = stack.getNbt();
        if (nbt == null || !nbt.contains(TreasureBagItem.NBT_ENTITY)) {
            return 0xFFFFFF;
        }

        String entityId = nbt.getString(TreasureBagItem.NBT_ENTITY);

        // Pull from config
        return Config.getColor(entityId, tintIndex)
                .orElse(0xFFFFFF);
    }

}