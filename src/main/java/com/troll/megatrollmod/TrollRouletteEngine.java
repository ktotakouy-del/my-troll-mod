package com.troll.megatrollmod;

import com.mojang.math.Transformation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.UUID;

public class TrollRouletteEngine {
    private static final Random RAND = new Random();
    private static int autoTimer = 3600;

    public static final String[] EVENT_NAMES = new String[]{
        "§cКазахстан угрожает вам бомбардировкой",
        "§5Разлом очка",
        "§4Беспилотная опасность",
        "§4Ракетная опасность",
        "§eСюрприз сверху (ТНТ)",
        "§7Железный дождь",
        "§6Налоговая служба",
        "§bЗемля прощай",
        "§8Клетка с наковальней",
        "§cМетеоритный дождь",
        "§3Зов Ктулху",
        "§aКибер-атака",
        "§9Внезапный аквариум",
        "§cАрмия кроликов-убийц",
        "§6Тыквенное проклятие",
        "§2Призыв Деда",
        "§aПодарок от крипера",
        "§dОбратная тяга",
        "§fНевидимый пол",
        "§5Пьяный мастер",
        "§cЛожная смерть",
        "§7Ливень из стрел",
        "§eСмена гардероба",
        "§4Внезапный Незер",
        "§fСветошумовая граната"
    };

    private static final List<ActiveRoulette> ACTIVE_ROULETTES = new ArrayList<>();
    private static final List<CustomEntityTask> ENTITY_TASKS = new ArrayList<>();

    public static void sendTitle(ServerPlayer player, String title, String subtitle, int stay) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, stay, 10));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title)));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(subtitle)));
    }

    public static void startRoulette(ServerPlayer player, int forcedIndex) {
        int chosen = forcedIndex >= 0 ? forcedIndex : RAND.nextInt(EVENT_NAMES.length);
        ACTIVE_ROULETTES.add(new ActiveRoulette(player.getUUID(), chosen, 60));
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !MegaTrollMod.TROLL_ENABLED) return;

        List<ServerPlayer> players = event.getServer().getPlayerList().getPlayers();
        if (!players.isEmpty()) {
            autoTimer--;
            if (autoTimer <= 0) {
                autoTimer = 2400 + RAND.nextInt(2400);
                ServerPlayer victim = players.get(RAND.nextInt(players.size()));
                startRoulette(victim, -1);
            }
        }

        Iterator<ActiveRoulette> rIt = ACTIVE_ROULETTES.iterator();
        while (rIt.hasNext()) {
            ActiveRoulette r = rIt.next();
            ServerPlayer p = event.getServer().getPlayerList().getPlayer(r.playerId);
            if (p == null) {
                rIt.remove();
                continue;
            }
            r.ticksLeft--;
            if (r.ticksLeft > 0 && r.ticksLeft % 4 == 0) {
                String randomName = EVENT_NAMES[RAND.nextInt(EVENT_NAMES.length)];
                sendTitle(p, "§6§l[ РУЛЕТКА ]", randomName, 10);
                p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.MASTER, 1.0f, 1.5f);
            } else if (r.ticksLeft <= 0) {
                sendTitle(p, EVENT_NAMES[r.finalIndex], "§7Удачи выжить...", 50);
                p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, 1.0f, 0.8f);
                executeEvent(p, r.finalIndex);
                rIt.remove();
            }
        }

        Iterator<CustomEntityTask> tIt = ENTITY_TASKS.iterator();
        while (tIt.hasNext()) {
            if (!tIt.next().tick(event.getServer())) {
                tIt.remove();
            }
        }
    }

    public static void executeEvent(ServerPlayer p, int id) {
        ServerLevel level = p.serverLevel();
        Vec3 pos = p.position();

        switch (id) {
            case 0 -> {
                sendTitle(p, "§c§lКАЗАХСТАН УГРОЖАЕТ ВАМ БОМБАРДИРОВКОЙ", "§eУкройтесь немедленно!", 60);
                level.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.MASTER, 2.0f, 0.7f);
                for (int i = -1; i <= 1; i++) {
                    Display.BlockDisplay plane = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);
                    plane.setBlockState(Blocks.IRON_BLOCK.defaultBlockState());
                    plane.setTransformation(new Transformation(new Vector3f(-1.5f, 0, -2f), new Quaternionf(), new Vector3f(3f, 0.6f, 4f), new Quaternionf()));
                    plane.setPos(pos.x + i * 6, pos.y + 22, pos.z - 25);
                    level.addFreshEntity(plane);
                    ENTITY_TASKS.add(new BomberPlaneTask(plane));
                }
            }
            case 1 -> {
                for (int i = 0; i < 3; i++) {
                    Display.BlockDisplay hammer = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);
                    hammer.setBlockState(Blocks.COBBLESTONE.defaultBlockState());
                    hammer.setTransformation(new Transformation(new Vector3f(-0.4f, 0, -0.4f), new Quaternionf().rotateZ((float) Math.PI), new Vector3f(0.8f, 1.8f, 0.8f), new Quaternionf()));
                    double angle = i * (Math.PI * 2 / 3);
                    hammer.setPos(pos.x + Math.cos(angle) * 4, pos.y + 1.5, pos.z + Math.sin(angle) * 4);
                    level.addFreshEntity(hammer);
                    ENTITY_TASKS.add(new HammerTask(hammer, p.getUUID()));
                }
            }
            case 2 -> {
                sendTitle(p, "§4§lБЕСПИЛОТНАЯ ОПАСНОСТЬ", "§cВоздушная тревога!", 50);
                for (int i = 0; i < 3; i++) {
                    Display.BlockDisplay drone = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);
                    drone.setBlockState(Blocks.ANVIL.defaultBlockState());
                    drone.setTransformation(new Transformation(new Vector3f(-0.4f, 0, -0.4f), new Quaternionf(), new Vector3f(0.8f, 0.3f, 0.8f), new Quaternionf()));
                    double angle = RAND.nextDouble() * Math.PI * 2;
                    drone.setPos(pos.x + Math.cos(angle) * 16, pos.y + 6 + RAND.nextInt(4), pos.z + Math.sin(angle) * 16);
                    level.addFreshEntity(drone);
                    ENTITY_TASKS.add(new DroneTask(drone, p.getUUID()));
                }
            }
            case 3 -> {
                sendTitle(p, "§4§lРАКЕТНАЯ ОПАСНОСТЬ", "§eПрилёт через 3 секунды!", 50);
                level.playSound(null, p.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.MASTER, 2.0f, 0.5f);
                Display.BlockDisplay rocket = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);
                rocket.setBlockState(Blocks.RED_CONCRETE.defaultBlockState());
                rocket.setTransformation(new Transformation(new Vector3f(-0.35f, 0, -0.35f), new Quaternionf(), new Vector3f(0.7f, 3.0f, 0.7f), new Quaternionf()));
                rocket.setPos(pos.x + 12, pos.y + 42, pos.z + 12);
                level.addFreshEntity(rocket);
                ENTITY_TASKS.add(new RocketTask(rocket, pos));
            }
            case 4 -> {
                PrimedTnt tnt = new PrimedTnt(level, pos.x, pos.y + 3, pos.z, null);
                tnt.setFuse(50);
                level.addFreshEntity(tnt);
            }
            case 5 -> {
                for (int i = 0; i < 8; i++) {
                    BlockPos bp = p.blockPosition().offset(RAND.nextInt(5) - 2, 10 + i * 2, RAND.nextInt(5) - 2);
                    FallingBlockEntity.fall(level, bp, Blocks.ANVIL.defaultBlockState());
                }
            }
            case 6 -> {
                for (int i = 0; i < 9; i++) {
                    ItemStack stack = p.getInventory().getItem(i);
                    if (!stack.isEmpty()) {
                        p.drop(stack.copy(), true, false);
                        p.getInventory().setItem(i, ItemStack.EMPTY);
                    }
                }
            }
            case 7 -> {
                p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 45, 8));
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 140, 0));
Используйте код с осторожностью.
}
case 8 -> {
BlockPos base = p.blockPosition();
for (int x = -1; x <= 1; x++) {
for (int z = -1; z <= 1; z++) {
if (x == 0 && z == 0) continue;
for (int y = 0; y <= 2; y++) {
BlockPos target = base.offset(x, y, z);
if (level.getBlockState(target).isAir()) {
level.setBlock(target, Blocks.IRON_BARS.defaultBlockState(), 3);
}
}
}
}
FallingBlockEntity.fall(level, base.above(8), Blocks.ANVIL.defaultBlockState());
}
case 9 -> {
for (int i = 0; i < 5; i++) {
LargeFireball fb = new LargeFireball(level, p, 0, -1.2, 0, 2);
fb.setPos(pos.x + RAND.nextInt(9) - 4, pos.y + 20 + i * 3, pos.z + RAND.nextInt(9) - 4);
level.addFreshEntity(fb);
}
}
case 10 -> {
for (int i = 0; i < 4; i++) {
Squid squid = new Squid(EntityType.SQUID, level);
squid.setPos(pos.x + RAND.nextInt(5) - 2, pos.y + 2, pos.z + RAND.nextInt(5) - 2);
level.addFreshEntity(squid);
}
}
case 11 -> {
for (int i = 0; i < 8; i++) {
p.sendSystemMessage(Component.literal("§a§k010101010101010101010101010101"));
}
}
case 12 -> {
BlockPos base = p.blockPosition();
for (int x = -1; x <= 1; x++) {
for (int y = 0; y <= 2; y++) {
for (int z = -1; z <= 1; z++) {
BlockPos bp = base.offset(x, y, z);
if (level.getBlockState(bp).isAir()) {
if (x == 0 && z == 0 && y < 2) {
level.setBlock(bp, Blocks.WATER.defaultBlockState(), 3);
} else {
level.setBlock(bp, Blocks.GLASS.defaultBlockState(), 3);
}
}
}
}
}
}
case 13 -> {
for (int i = 0; i < 5; i++) {
Rabbit r = new Rabbit(EntityType.RABBIT, level);
r.setVariant(Rabbit.Variant.EVIL);
r.setPos(pos.x + RAND.nextInt(5) - 2, pos.y, pos.z + RAND.nextInt(5) - 2);
level.addFreshEntity(r);
}
}
case 14 -> {
ItemStack pumpkin = new ItemStack(Items.CARVED_PUMPKIN);
pumpkin.enchant(Enchantments.BINDING_CURSE, 1);
ItemStack oldHelmet = p.getItemBySlot(EquipmentSlot.HEAD);
if (!oldHelmet.isEmpty()) p.drop(oldHelmet, true);
p.setItemSlot(EquipmentSlot.HEAD, pumpkin);
}
case 15 -> {
ZombieVillager ded = new ZombieVillager(EntityType.ZOMBIE_VILLAGER, level);
ded.setCustomName(Component.literal("§6Дед"));
ded.setCustomNameVisible(true);
ded.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
ded.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 3));
ded.setPos(pos.x + 3, pos.y, pos.z + 3);
level.addFreshEntity(ded);
}
case 16 -> {
Creeper c = new Creeper(EntityType.CREEPER, level);
Vec3 back = pos.subtract(p.getLookAngle().scale(1.5));
c.setPos(back.x, pos.y, back.z);
c.ignite();
level.addFreshEntity(c);
ENTITY_TASKS.add(new FakeCreeperTask(c));
}
case 17 -> {
Vec3 push = p.getLookAngle().scale(-2.8).add(0, 0.7, 0);
p.setDeltaMovement(push);
p.hurtMarked = true;
}
case 18 -> {
BlockPos below = p.blockPosition().below();
if (level.getBlockState(below).isAir()) {
level.setBlock(below, Blocks.BARRIER.defaultBlockState(), 3);
}
}
case 19 -> {
p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 1));
p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 2));
}
case 20 -> {
level.getServer().getPlayerList().broadcastSystemMessage(
Component.literal(p.getName().getString() + " умер от криворукости"), false);
level.playSound(null, p.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.MASTER, 1.0f, 1.0f);
}
case 21 -> {
for (int i = 0; i < 20; i++) {
Arrow arrow = new Arrow(level, pos.x + RAND.nextDouble() * 4 - 2, pos.y + 12 + i * 0.4, pos.z + RAND.nextDouble() * 4 - 2);
arrow.setDeltaMovement(0, -1.5, 0);
level.addFreshEntity(arrow);
}
}
case 22 -> {
EquipmentSlot[] slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
for (EquipmentSlot slot : slots) {
ItemStack armor = p.getItemBySlot(slot);
if (!armor.isEmpty()) {
p.drop(armor, true);
p.setItemSlot(slot, ItemStack.EMPTY);
}
}
}
case 23 -> {
for (int i = 0; i < 2; i++) {
PiglinBrute brute = new PiglinBrute(EntityType.PIGLIN_BRUTE, level);
brute.setPos(pos.x + RAND.nextInt(5) - 2, pos.y, pos.z + RAND.nextInt(5) - 2);
level.addFreshEntity(brute);
}
}
case 24 -> {
p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
level.sendParticles(ParticleTypes.FLASH, pos.x, pos.y + 1.5, pos.z, 3, 0, 0, 0, 0);
level.playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.MASTER, 2.0f, 2.0f);
}
}
}
private static class ActiveRoulette {
UUID playerId;
int finalIndex;
int ticksLeft;
ActiveRoulette(UUID playerId, int finalIndex, int ticksLeft) {
this.playerId = playerId;
this.finalIndex = finalIndex;
this.ticksLeft = ticksLeft;
}
}
private interface CustomEntityTask {
boolean tick(MinecraftServer server);
}
private static class BomberPlaneTask implements CustomEntityTask {
Display.BlockDisplay plane;
int ticks = 0;
BomberPlaneTask(Display.BlockDisplay plane) {
this.plane = plane;
}
@Override
public boolean tick(MinecraftServer server) {
if (!plane.isAlive() || ticks++ > 100) {
plane.discard();
return false;
}
plane.setPos(plane.getX(), plane.getY(), plane.getZ() + 0.55);
if (plane.level() instanceof ServerLevel sl) {
sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, plane.getX(), plane.getY(), plane.getZ() - 2, 2, 0.1, 0.1, 0.1, 0.01);
if (ticks % 12 == 0 && ticks > 20 && ticks < 80) {
PrimedTnt tnt = new PrimedTnt(sl, plane.getX(), plane.getY() - 1, plane.getZ(), null);
tnt.setFuse(55);
sl.addFreshEntity(tnt);
}
}
return true;
}
}
private static class HammerTask implements CustomEntityTask {
Display.BlockDisplay hammer;
UUID targetId;
int ticks = 0;
HammerTask(Display.BlockDisplay hammer, UUID targetId) {
this.hammer = hammer;
this.targetId = targetId;
}
@Override
public boolean tick(MinecraftServer server) {
ServerPlayer p = server.getPlayerList().getPlayer(targetId);
if (!hammer.isAlive() || p == null || ticks++ > 220) {
hammer.discard();
return false;
}
Vec3 dir = p.position().add(0, 1.0, 0).subtract(hammer.position());
double dist = dir.length();
if (dist > 0.2) {
Vec3 move = dir.normalize().scale(0.32);
hammer.setPos(hammer.getX() + move.x, hammer.getY() + move.y, hammer.getZ() + move.z);
}
if (dist < 1.6 && ticks % 20 == 0) {
p.hurt(p.damageSources().magic(), 2.0f);
p.setDeltaMovement(dir.normalize().scale(0.6).add(0, 0.35, 0));
p.hurtMarked = true;
p.level().playSound(null, p.blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 1.0f, 1.2f);
}
return true;
}
}
private static class DroneTask implements CustomEntityTask {
Display.BlockDisplay drone;
UUID targetId;
int ticks = 0;
DroneTask(Display.BlockDisplay drone, UUID targetId) {
this.drone = drone;
this.targetId = targetId;
}
@Override
public boolean tick(MinecraftServer server) {
ServerPlayer p = server.getPlayerList().getPlayer(targetId);
if (!drone.isAlive() || p == null || ticks++ > 120) {
if (drone.isAlive()) {
drone.level().explode(null, drone.getX(), drone.getY(), drone.getZ(), 2.0f, Level.ExplosionInteraction.TNT);
drone.discard();
}
return false;
}
Vec3 dir = p.position().add(0, 1.0, 0).subtract(drone.position());
if (ticks % 5 == 0) {
drone.level().playSound(null, drone.blockPosition(), SoundEvents.BEE_LOOP, SoundSource.HOSTILE, 1.5f, 1.8f);
}
if (dir.length() < 1.5) {
drone.level().explode(null, drone.getX(), drone.getY(), drone.getZ(), 2.2f, Level.ExplosionInteraction.TNT);
drone.discard();
return false;
}
Vec3 move = dir.normalize().scale(0.38);
drone.setPos(drone.getX() + move.x, drone.getY() + move.y, drone.getZ() + move.z);
return true;
}
}
private static class RocketTask implements CustomEntityTask {
Display.BlockDisplay rocket;
Vec3 target;
int ticks = 0;
RocketTask(Display.BlockDisplay rocket, Vec3 target) {
this.rocket = rocket;
this.target = target;
}
@Override
public boolean tick(MinecraftServer server) {
if (!rocket.isAlive() || ticks++ > 65) {
if (rocket.isAlive()) {
rocket.level().explode(null, target.x, target.y, target.z, 3.5f, Level.ExplosionInteraction.TNT);
rocket.discard();
}
return false;
}
Vec3 dir = target.subtract(rocket.position());
if (dir.length() < 1.5) {
rocket.level().explode(null, target.x, target.y, target.z, 3.5f, Level.ExplosionInteraction.TNT);
rocket.discard();
return false;
}
Vec3 move = dir.normalize().scale(0.85);
rocket.setPos(rocket.getX() + move.x, rocket.getY() + move.y, rocket.getZ() + move.z);
if (rocket.level() instanceof ServerLevel sl) {
sl.sendParticles(ParticleTypes.FLAME, rocket.getX(), rocket.getY() + 2.5, rocket.getZ(), 5, 0.1, 0.1, 0.1, 0.02);
}
return true;
}
}
private static class FakeCreeperTask implements CustomEntityTask {
Creeper creeper;
int ticks = 0;
FakeCreeperTask(Creeper creeper) {
this.creeper = creeper;
}
@Override
public boolean tick(MinecraftServer server) {
if (!creeper.isAlive()) return false;
if (ticks++ >= 24) {
if (creeper.level() instanceof ServerLevel sl) {
sl.sendParticles(ParticleTypes.POOF, creeper.getX(), creeper.getY() + 1, creeper.getZ(), 15, 0.3, 0.5, 0.3, 0.05);
}
creeper.discard();
return false;
}
return true;
}
}
}
