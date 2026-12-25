package com.troll.megatrollmod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Giant;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class TrollEventsHandler {
    private static final Random RAND = new Random();
    private static final List RUNNING_LOGS = new ArrayList();

    @SubscribeEvent
    public void onMobDeath(LivingDeathEvent event) {
        if (!MegaTrollMod.TROLL_ENABLED) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        ServerLevel level = player.serverLevel();

        if (event.getEntity() instanceof Sheep) {
            for (int i = 0; i < 5; i++) {
                Sheep bigBro = new Sheep(EntityType.SHEEP, level);
                bigBro.setColor(DyeColor.BLACK);
                bigBro.setCustomName(Component.literal("§cбиг брат"));
                bigBro.setCustomNameVisible(true);
                bigBro.setPos(event.getEntity().getX() + RAND.nextInt(5) - 2,
                              event.getEntity().getY(),
                              event.getEntity().getZ() + RAND.nextInt(5) - 2);

                bigBro.goalSelector.addGoal(1, new FloatGoal(bigBro));
                bigBro.goalSelector.addGoal(2, new MeleeAttackGoal(bigBro, 1.35D, true) {
                    @Override
                    protected void checkAndPerformAttack(LivingEntity enemy, double distToEnemySqr) {
                        if (distToEnemySqr <= 2.5D && this.getTicksUntilNextAttack() <= 0) {
                            this.resetAttackCooldown();
                            enemy.hurt(enemy.damageSources().mobAttack(bigBro), 3.0F);
                        }
                    }
                });
                bigBro.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(bigBro, Player.class, true));
                level.addFreshEntity(bigBro);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.WOLF_GROWL, SoundSource.HOSTILE, 1.5f, 0.5f);
        } else if (event.getEntity() instanceof Chicken && RAND.nextInt(3) == 0) {
            for (int i = 0; i < 8; i++) {
                Chicken c = new Chicken(EntityType.CHICKEN, level);
                c.setPos(event.getEntity().getX(), event.getEntity().getY(), event.getEntity().getZ());
                level.addFreshEntity(c);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerSleep(PlayerSleepInBedEvent event) {
        if (!MegaTrollMod.TROLL_ENABLED) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        event.setResult(Player.BedSleepingProblem.OTHER_PROBLEM);
        ServerLevel level = player.serverLevel();

        TrollRouletteEngine.sendTitle(player, "§c§lспокойной пупс", "§7Сладких снов...", 60);
        level.playSound(null, player.blockPosition(), SoundEvents.ZOMBIE_AMBIENT, SoundSource.HOSTILE, 2.0f, 0.4f);

        Giant giant = new Giant(EntityType.GIANT, level);
        BlockPos spawnPos = event.getPos().offset(3, 0, 3);
        giant.setPos(spawnPos.getX(), spawnPos.getY(), spawnPos.getZ());
        giant.goalSelector.addGoal(1, new FloatGoal(giant));
        giant.goalSelector.addGoal(2, new MeleeAttackGoal(giant, 1.1D, true) {
            @Override
            protected void checkAndPerformAttack(LivingEntity enemy, double distToEnemySqr) {
                if (distToEnemySqr <= 12.0D && this.getTicksUntilNextAttack() <= 0) {
                    this.resetAttackCooldown();
                    enemy.hurt(enemy.damageSources().mobAttack(giant), 6.0F);
                }
            }
        });
        giant.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(giant, Player.class, true));
        level.addFreshEntity(giant);
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!MegaTrollMod.TROLL_ENABLED) return;
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        ServerLevel level = player.serverLevel();
        BlockPos pos = event.getPos();
        BlockState state = event.getState();

        if (state.is(BlockTags.LOGS)) {
            for (int y = 1; y <= 8; y++) {
                for (int x = -1; x <= 1; x++) {
                    for (int z = -1; z <= 1; z++) {
                        BlockPos check = pos.offset(x, y, z);
                        BlockState logState = level.getBlockState(check);
                        if (logState.is(BlockTags.LOGS)) {
                            level.removeBlock(check, false);
                            FallingBlockEntity display = TrollRouletteEngine.spawnFloatingBlock(level, check.getX() + 0.5, check.getY(), check.getZ() + 0.5, logState);
                            Vec3 away = new Vec3(check.getX() - player.getX(), 0.1, check.getZ() - player.getZ()).normalize().scale(0.28);
                            RUNNING_LOGS.add(new RunningLog(display, away, logState.getBlock(), 70));
                        }
                    }
                }
            }
            level.playSound(null, pos, SoundEvents.BAT_AMBIENT, SoundSource.BLOCKS, 1.5f, 1.4f);
        }

        if ((state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.DEEPSLATE_DIAMOND_ORE)) && RAND.nextInt(3) == 0) {
            for (int i = 0; i < 3; i++) {
                Silverfish sf = new Silverfish(EntityType.SILVERFISH, level);
                sf.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                level.addFreshEntity(sf);
            }
            level.playSound(null, pos, SoundEvents.WITCH_CELEBRATE, SoundSource.HOSTILE, 1.0f, 1.0f);
        }

        if (RAND.nextInt(10) == 0) {
            int prank = RAND.nextInt(4);
            if (prank == 0) {
                level.playSound(null, pos, SoundEvents.GHAST_SCREAM, SoundSource.BLOCKS, 1.0f, 1.2f);
            } else if (prank == 1) {
                int slot = player.getInventory().selected;
                int targetSlot = (slot + 4) % 9;
                ItemStack held = player.getInventory().getItem(slot);
                ItemStack swap = player.getInventory().getItem(targetSlot);
                player.getInventory().setItem(slot, swap);
                player.getInventory().setItem(targetSlot, held);
            } else if (prank == 2 && state.is(Blocks.GRAVEL)) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
            } else if (prank == 3 && state.is(Blocks.DEEPSLATE)) {
                player.sendSystemMessage(Component.literal("§8§oНе копай глубже..."));
            }
        }
    }

    @SubscribeEvent
    public void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!MegaTrollMod.TROLL_ENABLED) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel level = player.serverLevel();
        BlockPos pos = event.getPos();

        boolean isPillar = true;
        for (int i = 1; i <= 3; i++) {
            BlockPos below = pos.below(i);
            if (level.getBlockState(below).isAir() ||
                !level.getBlockState(below.north()).isAir() ||
                !level.getBlockState(below.south()).isAir() ||
                !level.getBlockState(below.east()).isAir() ||
                !level.getBlockState(below.west()).isAir()) {
                isPillar = false;
                break;
            }
        }

        if (isPillar) {
            TrollRouletteEngine.sendTitle(player, "§c§lслишком тяжёлый", "§7Столб не выдержал вес!", 40);
            level.playSound(null, pos, SoundEvents.ANVIL_BREAK, SoundSource.BLOCKS, 1.5f, 0.7f);
            for (int i = 0; i <= 3; i++) {
                level.destroyBlock(pos.below(i), true);
            }
            return;
        }

        if (level.getBlockState(pos.below()).isAir()) {
            int[] dxArr = new int[]{1, -1, 0, 0};
            int[] dzArr = new int[]{0, 0, 1, -1};
            for (int idx = 0; idx < 4; idx++) {
                int dx = dxArr[idx];
                int dz = dzArr[idx];
                int airBridgeLen = 0;
                for (int step = 1; step <= 3; step++) {
Используйте код с осторожностью.
BlockPos check = pos.offset(dx * step, 0, dz * step);
if (!level.getBlockState(check).isAir() && level.getBlockState(check.below()).isAir()) {
airBridgeLen++;
} else {
break;
}
}
if (airBridgeLen >= 3) {
TrollRouletteEngine.sendTitle(player, "§c§lслишком тяжёлый", "§7Мост обрушился!", 40);
level.playSound(null, pos, SoundEvents.ANVIL_BREAK, SoundSource.BLOCKS, 1.5f, 0.7f);
for (int step = 0; step <= 3; step++) {
level.destroyBlock(pos.offset(dx * step, 0, dz * step), true);
}
break;
}
}
}
}
@SubscribeEvent
public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
if (!MegaTrollMod.TROLL_ENABLED) return;
if (!(event.getEntity() instanceof ServerPlayer player)) return;
BlockState state = event.getLevel().getBlockState(event.getPos());
if (state.getBlock() instanceof ChestBlock && RAND.nextInt(4) == 0) {
event.setCanceled(true);
player.hurt(player.damageSources().generic(), 2.0f);
TrollRouletteEngine.sendTitle(player, "§cне трогай чужое", "", 30);
event.getLevel().playSound(null, event.getPos(), SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.BLOCKS, 1.0f, 1.0f);
} else if (state.getBlock() instanceof FurnaceBlock && RAND.nextInt(4) == 0) {
player.setSecondsOnFire(2);
}
}
@SubscribeEvent
public void onPlayerTick(TickEvent.PlayerTickEvent event) {
if (event.phase != TickEvent.Phase.END || !MegaTrollMod.TROLL_ENABLED) return;
if (!(event.player instanceof ServerPlayer player)) return;
ServerLevel level = player.serverLevel();
if (player.tickCount % 12 == 0) {
BlockPos center = player.blockPosition();
Vec3 look = player.getLookAngle().normalize();
for (int x = -6; x <= 6; x++) {
for (int y = -2; y <= 2; y++) {
for (int z = -6; z <= 6; z++) {
BlockPos bp = center.offset(x, y, z);
BlockState bs = level.getBlockState(bp);
if (bs.getBlock() instanceof CraftingTableBlock || bs.getBlock() instanceof FurnaceBlock) {
Vec3 toBlock = Vec3.atCenterOf(bp).subtract(player.getEyePosition()).normalize();
if (look.dot(toBlock) < 0.35 && RAND.nextInt(3) == 0) {
int dx = Integer.compare(bp.getX(), center.getX());
int dz = Integer.compare(bp.getZ(), center.getZ());
BlockPos nextPos = bp.offset(dx, 0, dz);
if (level.getBlockState(nextPos).isAir() && !level.getBlockState(nextPos.below()).isAir()) {
level.setBlock(nextPos, bs, 3);
level.removeBlock(bp, false);
level.playSound(null, nextPos, SoundEvents.WOOD_STEP, SoundSource.BLOCKS, 0.8f, 1.4f);
return;
}
}
}
}
}
}
}
BlockState under = level.getBlockState(player.blockPosition().below());
if ((under.is(Blocks.ICE) || under.is(Blocks.PACKED_ICE) || under.is(Blocks.GLASS)) && player.isSprinting() && RAND.nextInt(40) == 0) {
player.setYRot(player.getYRot() + 180f);
player.teleportTo(level, player.getX(), player.getY() + 0.3, player.getZ(), player.getYRot(), player.getXRot());
}
if (player.tickCount % 300 == 0 && RAND.nextInt(3) == 0) {
int soundPrank = RAND.nextInt(3);
if (soundPrank == 0) {
level.playSound(null, player.blockPosition(), SoundEvents.CREEPER_PRIMED, SoundSource.HOSTILE, 1.0f, 1.0f);
} else if (soundPrank == 1) {
level.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 1.0f, 1.0f);
} else {
level.sendParticles(ParticleTypes.FIREWORK, player.getX(), player.getY() + 2, player.getZ(), 20, 0.3, 0.3, 0.3, 0.1);
}
}
}
@SubscribeEvent
public void onServerTick(TickEvent.ServerTickEvent event) {
if (event.phase != TickEvent.Phase.END) return;
Iterator it = RUNNING_LOGS.iterator();
while (it.hasNext()) {
RunningLog rl = (RunningLog) it.next();
if (!rl.display.isAlive() || rl.ticks-- <= 0) {
if (rl.display.isAlive()) {
rl.display.spawnAtLocation(rl.logBlock);
rl.display.discard();
}
it.remove();
} else {
rl.display.time = 1;
rl.display.setPos(rl.display.getX() + rl.vel.x, rl.display.getY(), rl.display.getZ() + rl.vel.z);
}
}
}
@SubscribeEvent
public void onLivingHurt(LivingHurtEvent event) {
if (!MegaTrollMod.TROLL_ENABLED) return;
if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
if (event.getEntity().getType() == EntityType.SLIME || event.getEntity().getType() == EntityType.COW) {
if (RAND.nextInt(3) == 0) {
Vec3 back = player.getLookAngle().scale(-1.5).add(0, 0.8, 0);
player.setDeltaMovement(back);
player.hurtMarked = true;
}
}
}
private static class RunningLog {
FallingBlockEntity display;
Vec3 vel;
Block logBlock;
int ticks;
RunningLog(FallingBlockEntity display, Vec3 vel, Block logBlock, int ticks) {
this.display = display;
this.vel = vel;
this.logBlock = logBlock;
this.ticks = ticks;
}
}
}
