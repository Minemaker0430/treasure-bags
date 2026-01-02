package mocha.treasurebags;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootDataKey;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Style;
import net.minecraft.util.*;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.text.Text;
import net.minecraft.registry.Registries;

import java.util.List;
import java.util.UUID;

/**
 * Treasure bag item. When used, it spawns the stored items and gives stored XP to the player.
 */
public class TreasureBagItem extends Item {
    public static final String NBT_ENTITY = "TreasureBagEntity";
    public static final String NBT_OWNER = "TreasureBagOwner";
    public static final String NBT_COLOR1 = "Color1";
    public static final String NBT_COLOR2 = "Color2";

    public TreasureBagItem(Settings settings) {
        super(settings);
    }

    /*public static ItemStack create(String entityId, String color1, String color2) {
        ItemStack stack = new ItemStack(new TreasureBagItem(new Settings()));
        NbtCompound tag = new NbtCompound();
        tag.putString(NBT_ENTITY, entityId);
        tag.putString(NBT_COLOR1, color1 == null ? "#FFFFFF" : color1);
        tag.putString(NBT_COLOR2, color2 == null ? "#FFFFFF" : color2);
        stack.setNbt(tag);
        return stack;
    }*/

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient) return TypedActionResult.success(stack);

        NbtCompound tag = stack.getNbt();
        if (tag == null) return TypedActionResult.fail(stack);

        // Make sure UUID matches
        if (!tag.getString(NBT_OWNER).equals(user.getUuidAsString()) && tag.contains(NBT_OWNER)) {
            // you somehow have the wrong treasure bag!

            String s = "someone else";

            UUID playerUUID = UUID.fromString(tag.getString(NBT_OWNER));
            PlayerEntity player = world.getPlayerByUuid(playerUUID);
            if (player != null) s = player.getDisplayName().getString();

            user.sendMessage(Text.translatable("item.treasure_bags.treasure_bag.deny", s).formatted(Formatting.DARK_RED), true);
            return TypedActionResult.success(stack);
        }

        // Set up entity loot table
        Identifier entityId = new Identifier(tag.getString(NBT_ENTITY));
        EntityType<?> entityType = Registries.ENTITY_TYPE.get(entityId);
        Identifier lootTableId = entityType.getLootTableId();
        if (lootTableId == null) return TypedActionResult.fail(stack);
        ServerWorld serverWorld = (ServerWorld) world;

        //create dummy entity
        Entity dummyEntity = entityType.create(serverWorld);
        if (!(dummyEntity instanceof LivingEntity living)) return TypedActionResult.fail(stack);

        LootTable lootTable = serverWorld
                .getServer()
                .getLootManager()
                .getLootTable(lootTableId);

        LootContextParameterSet.Builder builder =
                new LootContextParameterSet.Builder(serverWorld)
                        .add(LootContextParameters.ORIGIN, Vec3d.ZERO)
                        .add(LootContextParameters.THIS_ENTITY, dummyEntity)
                        .add(LootContextParameters.DAMAGE_SOURCE, serverWorld.getDamageSources().playerAttack(user));

        LootContextParameterSet context =
                builder.build(LootContextTypes.ENTITY);

        List<ItemStack> drops = lootTable.generateLoot(context);

        // spawn loot table items
        for (ItemStack i : drops) {
            if (i.isEmpty()) continue;
            boolean inserted = user.getInventory().insertStack(i);
            if (!inserted) {
                ItemEntity ent = new ItemEntity((ServerWorld) world, user.getX(), user.getY(), user.getZ(), i);
                ent.setOwner(user.getUuid());
                world.spawnEntity(ent);
            }
        }

        // Grant XP
        int xp = living.getXpToDrop();
        if (xp > 0) {
            // Split into orbs of reasonable size
            int remaining = xp;
            while (remaining > 0) {
                int toDrop = Math.min(remaining, 100);
                ExperienceOrbEntity orb = new ExperienceOrbEntity(world, user.getX(), user.getY(), user.getZ(), toDrop);
                ((ServerWorld) world).spawnEntity(orb);
                remaining -= toDrop;
            }
        }

        living.setRemoved(Entity.RemovalReason.DISCARDED);

        // Consume one bag
        stack.decrement(1);
        return TypedActionResult.success(stack);
    }

    @Override
    public Text getName(ItemStack stack) {
        NbtCompound tag = stack.getNbt();
        String entityDisplay = null;
        if (tag != null && tag.contains(NBT_ENTITY)) {
            String id = tag.getString(NBT_ENTITY);
            try {
                Identifier ident = Identifier.tryParse(id);
                if (ident != null) {
                    EntityType<?> type = Registries.ENTITY_TYPE.get(ident);
                    if (type != null && type.getName() != null) {
                        entityDisplay = type.getName().getString();
                    }
                }
            } catch (Exception ignored) {}
            if (entityDisplay == null) entityDisplay = id;
        } else {
            entityDisplay = "Unknown";
        }
        return Text.translatable("item.treasure_bags.treasure_bag.name", entityDisplay);
    }
}
