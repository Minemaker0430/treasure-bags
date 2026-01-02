package mocha.treasurebags.mixin;

import mocha.treasurebags.TreasureBagItem;
import mocha.treasurebags.TreasureBagRegistry;
import mocha.treasurebags.Config;
import mocha.treasurebags.TreasureBags;
import mocha.treasurebags.DamageTracker;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.registry.Registries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.*;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Inject(method = "damage", at = @At("HEAD"))
    private void onDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (source == null) return;
        if (!(source.getAttacker() instanceof ServerPlayerEntity player)) return;
        LivingEntity self = (LivingEntity) (Object) this;
        if (!Config.getEntries().containsKey(Registries.ENTITY_TYPE.getId(self.getType()).toString())) return; // return if treasure bag for this entity doesn't exist
        DamageTracker.add(self.getUuid(), player.getUuid());
    }

    @Inject(method = "dropLoot", at = @At("HEAD"), cancellable = true)
    private void onDropLoot(DamageSource source, boolean causedByPlayer, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self.getEntityWorld() instanceof ServerWorld serverWorld)) return;
        if (!causedByPlayer) return;
        if (source.getAttacker() == null) return;
        if (!Config.getEntries().containsKey(Registries.ENTITY_TYPE.getId(self.getType()).toString())) return; // return if treasure bag for this entity shouldn't exist

        Set<UUID> players = DamageTracker.get(self.getUuid());
        // If no tracked players, fall back to the attacker from the damage source
        if (players.isEmpty() && source != null && source.getAttacker() instanceof ServerPlayerEntity) {
            TreasureBags.LOGGER.warn("DamageTracker has no tracked players for entity " + self.getUuid().toString());
            players.add(((ServerPlayerEntity) source.getAttacker()).getUuid());
        }

        if (players.isEmpty()) return; // leave default behavior if nobody relevant
        ci.cancel(); // cancel normal loot drops
        self.disableExperienceDropping(); // cancel normal xp drops

        for (UUID p : players) {
            ItemStack bag = new ItemStack(TreasureBagRegistry.TREASURE_BAG);
            NbtCompound tag = new NbtCompound();
            tag.putString(TreasureBagItem.NBT_ENTITY, Registries.ENTITY_TYPE.getId(self.getType()).toString());
            tag.putString(TreasureBagItem.NBT_OWNER, p.toString());
            bag.setNbt(tag);

            ItemEntity itemEntity = new ItemEntity(serverWorld, self.getX(), self.getY(), self.getZ(), bag);
            itemEntity.setOwner(p); // set owner to player uuid, that way no one else should be able to pick it up (in theory)
            itemEntity.setPickupDelay(10);
            itemEntity.setInvulnerable(true);
            itemEntity.setGlowing(true);
            serverWorld.spawnEntity(itemEntity);
        }

        DamageTracker.remove(self.getUuid());
    }
}
