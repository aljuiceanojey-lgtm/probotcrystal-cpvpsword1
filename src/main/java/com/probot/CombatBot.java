package com.probot;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

public class CombatBot {
    private static int crystalPlaceCooldown = 0;
    private static int crystalAttackCooldown = 0;
    private static int anchorCooldown = 0;
    private static int pearlCooldown = 0;
    private static int webCooldown = 0;
    private static int windChargeCooldown = 0;
    private static int fireworkCooldown = 0;
    private static int spearLungeCooldown = 0;
    private static int armorSwapCooldown = 0;
    private static int strafeTimer = 0;
    private static boolean strafeLeft = true;
    private static boolean wasRunning = false;
    private static boolean wasUsingGap = false;
    private static boolean didHitBeforeCrystal = false;

    private static int maceState = 0;
    private static int maceAirTicks = 0;
    private static int maceRocketsUsed = 0;
    private static int elytraJumpTapTicks = 0;

    private static int totemMissingTicks = 0;

    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || client.level == null || client.gameMode == null) {
            return;
        }

        tickCooldowns();
        tickAutoTotem(client, player);

        if (CombatMode.CURRENT == CombatMode.Mode.OFF) {
            maceState = 0;
            maceAirTicks = 0;
            maceRocketsUsed = 0;
            elytraJumpTapTicks = 0;
            releaseBotKeys(client);
            return;
        }

        if (CombatMode.CURRENT == CombatMode.Mode.SWORD) {
            tickSword(client, player);
        } else if (CombatMode.CURRENT == CombatMode.Mode.CRYSTAL) {
            tickCrystal(client, player);
        } else if (CombatMode.CURRENT == CombatMode.Mode.MACE) {
            tickMace(client, player);
        }
    }

    private static void tickCooldowns() {
        if (crystalPlaceCooldown > 0) crystalPlaceCooldown--;
        if (crystalAttackCooldown > 0) crystalAttackCooldown--;
        if (anchorCooldown > 0) anchorCooldown--;
        if (pearlCooldown > 0) pearlCooldown--;
        if (webCooldown > 0) webCooldown--;
        if (windChargeCooldown > 0) windChargeCooldown--;
        if (fireworkCooldown > 0) fireworkCooldown--;
        if (spearLungeCooldown > 0) spearLungeCooldown--;
        if (armorSwapCooldown > 0) armorSwapCooldown--;
        if (strafeTimer > 0) strafeTimer--;
        if (elytraJumpTapTicks > 0) elytraJumpTapTicks--;
    }

    private static void tickAutoTotem(Minecraft client, LocalPlayer player) {
        if (!TargetSettings.autoTotem) {
            totemMissingTicks = 0;
            return;
        }
        ItemStack offhand = player.getOffhandItem();
        if (offhand.is(Items.TOTEM_OF_UNDYING)) {
            totemMissingTicks = 0;
            return;
        }
        totemMissingTicks++;
        if (totemMissingTicks < TargetSettings.totemDelay.ticks) {
            return;
        }
        int totemSlot = findInventorySlot(player, Items.TOTEM_OF_UNDYING);
        if (totemSlot != -1) {
            swapSlotToOffhand(client, player, totemSlot);
            totemMissingTicks = 0;
        }
    }

    private static void tickSword(Minecraft client, LocalPlayer player) {
        LivingEntity target = findTarget(
                client,
                player,
                TargetSettings.swordPlayers,
                TargetSettings.swordMobs,
                TargetSettings.swordNearestOnly,
                28.0
        );
        if (target == null) {
            releaseBotKeys(client);
            return;
        }

        double dist = player.distanceTo(target);
        float totalHp = player.getHealth() + player.getAbsorptionAmount();

        if (TargetSettings.swordEscapeGap && totalHp <= 9.0F) {
            if (TargetSettings.autoWeb && dist <= 4.5 && webCooldown == 0 && !isTargetInWeb(client, target)) {
                if (placeWebOnTarget(client, player, target)) {
                    webCooldown = 70;
                }
            }
            moveAwayFrom(client, player, target.position());
            eatGoldenAppleIfNeeded(client, player);
            return;
        }

        stopEatingIfDone(client);

        if (TargetSettings.autoWeb && dist <= 3.8 && webCooldown == 0 && !isTargetInWeb(client, target)) {
            if (placeWebOnTarget(client, player, target)) {
                webCooldown = 70;
            }
        }

        dodgeAndJumpMove(client, player, target, dist);
        equipBestSword(player);

        if (dist <= 3.35) {
            boolean fallingCritReady = !player.onGround() && player.getDeltaMovement().y < -0.07;
            if (player.getAttackStrengthScale(0.0F) >= 0.92F && (fallingCritReady || player.onGround())) {
                faceTargetCharacterOnly(player, target.getEyePosition());
                client.gameMode.attack(player, target);
                player.swing(InteractionHand.MAIN_HAND);
            }
        }
    }

    private static void tickMace(Minecraft client, LocalPlayer player) {
        LivingEntity target = findTarget(
                client,
                player,
                TargetSettings.macePlayers,
                TargetSettings.maceMobs,
                true,
                48.0
        );
        if (target == null) {
            maceState = 0;
            maceAirTicks = 0;
            maceRocketsUsed = 0;
            elytraJumpTapTicks = 0;
            releaseBotKeys(client);
            return;
        }

        float totalHp = player.getHealth() + player.getAbsorptionAmount();
        if (totalHp <= 7.0F) {
            eatGoldenAppleIfNeeded(client, player);
        } else {
            stopEatingIfDone(client);
        }

        double dist = player.distanceTo(target);
        double horizDist = horizontalDistance(player.position(), target.position());
        double heightAboveTarget = player.getY() - target.getY();
        boolean wearingElytra = isWearingElytra(player);
        boolean isGlidingNow = wearingElytra && !player.onGround() && player.getFallFlyingTicks() > 0;

        faceTargetCharacterOnly(player, target.getEyePosition());

        if (player.onGround()) {
            maceAirTicks = 0;
            maceRocketsUsed = 0;
            elytraJumpTapTicks = 0;
            maceState = 0;

            moveAggressiveToward(client, player, target.position(), horizDist);

            if (horizDist <= 14.0 && windChargeCooldown == 0) {
                int windSlot = findHotbarItem(player, Items.WIND_CHARGE);
                if (windSlot != -1) {
                    selectHotbarSlot(player, windSlot);
                    client.options.keyJump.setDown(true);
                    useItemWithCustomRotationSilent(client, player, player.getYRot(), 90.0F);
                    windChargeCooldown = 12;
                    maceState = 1;
                    return;
                }
            }

            if (horizDist <= 6.0) {
                client.options.keyJump.setDown(true);
                maceState = 1;
            }
            return;
        }

        maceAirTicks++;

        if (maceState == 0) {
            maceState = 1;
        }

        if (maceState == 1) {
            moveAggressiveToward(client, player, target.position(), horizDist);

            if (!wearingElytra && hasItemInInventory(player, Items.ELYTRA) && armorSwapCooldown == 0) {
                equipElytraToChest(client, player);
                armorSwapCooldown = 3;
                elytraJumpTapTicks = 3;
            }

            if (elytraJumpTapTicks > 0 && !isGlidingNow) {
                client.options.keyJump.setDown(maceAirTicks % 2 == 0);
            } else {
                client.options.keyJump.setDown(false);
            }

            int rocketSlot = findHotbarItem(player, Items.FIREWORK_ROCKET);
            if ((isGlidingNow || wearingElytra) && rocketSlot != -1 && fireworkCooldown == 0 && maceRocketsUsed < 2 && heightAboveTarget < 16.0) {
                selectHotbarSlot(player, rocketSlot);
                float yawToTarget = getAnglesTo(player, target.position())[0];
                float climbPitch = heightAboveTarget < 9.0 ? -76.0F : -58.0F;
                useItemWithCustomRotationSilent(client, player, yawToTarget, climbPitch);
                fireworkCooldown = 9;
                maceRocketsUsed++;
                return;
            }

            if (spearLungeCooldown == 0 && heightAboveTarget < 11.0 && dist <= 14.0) {
                int spearSlot = findSpearOrTridentHotbarSlot(player);
                if (spearSlot != -1) {
                    selectHotbarSlot(player, spearSlot);
                    float yawToTarget = getAnglesTo(player, target.getEyePosition())[0];
                    useItemWithCustomRotationSilent(client, player, yawToTarget, -55.0F);
                    spearLungeCooldown = 18;
                }
            }

            boolean reachedHighPeak = heightAboveTarget >= 15.0;
            boolean finishedRocketClimb = maceRocketsUsed >= 2 && heightAboveTarget >= 8.0;
            boolean noRocketsOrElytra = rocketSlot == -1 && player.getDeltaMovement().y <= 0.0;
            boolean climbTimedOut = maceAirTicks >= 22;

            if (reachedHighPeak || finishedRocketClimb || noRocketsOrElytra || climbTimedOut) {
                maceState = 2;
            }
        }

        if (maceState == 2) {
            client.options.keyJump.setDown(false);
            moveAggressiveToward(client, player, target.position(), horizDist);

            if (wearingElytra && (horizDist <= 5.5 || heightAboveTarget >= 11.0 || maceAirTicks >= 16)) {
                forceCancelElytraAndEquipChestplate(client, player);
            }

            int maceSlot = findHotbarItem(player, Items.MACE);
            if (maceSlot != -1) {
                selectHotbarSlot(player, maceSlot);
            } else {
                equipBestSword(player);
            }

            if (dist <= 3.85 && player.getDeltaMovement().y < -0.12) {
                if (wearingElytra) {
                    forceCancelElytraAndEquipChestplate(client, player);
                }
                if (maceSlot != -1) {
                    selectHotbarSlot(player, maceSlot);
                }
                faceTargetCharacterOnly(player, target.getEyePosition());
                client.gameMode.attack(player, target);
                player.swing(InteractionHand.MAIN_HAND);
            }
        }
    }

    private static void tickCrystal(Minecraft client, LocalPlayer player) {
        LivingEntity target = findTarget(
                client,
                player,
                TargetSettings.crystalPlayers,
                TargetSettings.crystalMobs,
                true,
                36.0
        );
        if (target == null) {
            releaseBotKeys(client);
            return;
        }

        float totalHp = player.getHealth() + player.getAbsorptionAmount();
        if (totalHp <= 7.0F) {
            eatGoldenAppleIfNeeded(client, player);
        } else {
            stopEatingIfDone(client);
        }

        double dist = player.distanceTo(target);
        boolean targetInHole = isEntityInHole(client, target);
        boolean sameLevel = Math.abs(player.getY() - target.getY()) <= 1.35;

        if (TargetSettings.autoPearl && pearlCooldown == 0) {
            boolean needPearlToChase = dist > 8.5;
            boolean needPearlIntoHole = targetInHole && dist > 3.6;
            if (needPearlToChase || needPearlIntoHole) {
                Vec3 goalPos = targetInHole
                        ? new Vec3(target.getX(), target.getY() + 1.0, target.getZ())
                        : target.position();
                float[] safePearlAngles = findSafePearlRotation(client, player, goalPos);
                if (safePearlAngles != null) {
                    if (throwPearlSilentWithAngles(client, player, safePearlAngles[0], safePearlAngles[1])) {
                        pearlCooldown = 30;
                        return;
                    }
                } else {
                    moveAroundObstacleToward(client, player, target.position());
                }
            }
        }

        moveAggressiveToward(client, player, target.position(), dist);

        EndCrystal EndCrystalNearby = findBestDetonatableCrystal(client, player, target);
        if (EndCrystalNearby != null && crystalAttackCooldown == 0) {
            faceTargetCharacterOnly(player, EndCrystalNearby.position());
            client.gameMode.attack(player, EndCrystalNearby);
            player.swing(InteractionHand.MAIN_HAND);
            crystalAttackCooldown = 2;
            didHitBeforeCrystal = false;
            return;
        }

        if (sameLevel && dist <= 3.4 && !didHitBeforeCrystal) {
            equipBestSword(player);
            if (player.getAttackStrengthScale(0.0F) >= 0.85F) {
                faceTargetCharacterOnly(player, target.getEyePosition());
                client.gameMode.attack(player, target);
                player.swing(InteractionHand.MAIN_HAND);
                didHitBeforeCrystal = true;
            }
        }

        boolean placedOrUsedCrystal = handleSmartCrystalPlacement(client, player, target);

        if (!placedOrUsedCrystal && TargetSettings.autoAnchor && dist <= 5.2 && anchorCooldown == 0) {
            if (handleSafeHoleAnchor(client, player, target)) {
                anchorCooldown = 8;
                return;
            }
        }

        if (dist <= 3.35) {
            attackWithSwordAggressively(client, player, target);
        }
    }

    private static boolean handleSmartCrystalPlacement(Minecraft client, LocalPlayer player, LivingEntity target) {
        int crystalSlot = findHotbarItem(player, Items.END_CRYSTAL);
        if (crystalSlot == -1) {
            return false;
        }

        BlockPos readyBase = findExistingCrystalBase(client, player, target);
        if (readyBase != null && crystalPlaceCooldown == 0) {
            selectHotbarSlot(player, crystalSlot);
            Vec3 hitVec = new Vec3(readyBase.getX() + 0.5, readyBase.getY() + 1.0, readyBase.getZ() + 0.5);
            faceTargetCharacterOnly(player, hitVec);
            BlockHitResult hit = new BlockHitResult(hitVec, Direction.UP, readyBase, false);
            client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
            player.swing(InteractionHand.MAIN_HAND);
            crystalPlaceCooldown = 2;
            return true;
        }

        if (TargetSettings.autoObsidian && crystalPlaceCooldown == 0) {
            int obiSlot = findHotbarItem(player, Items.OBSIDIAN);
            if (obiSlot != -1) {
                BlockPos smartObiPos = findSmartObsidianBaseToPlace(client, player, target);
                if (smartObiPos != null && placeBlockAt(client, player, obiSlot, smartObiPos)) {
                    crystalPlaceCooldown = 3;
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean handleSafeHoleAnchor(Minecraft client, LocalPlayer player, LivingEntity target) {
        int anchorSlot = findHotbarItem(player, Items.RESPAWN_ANCHOR);
        int glowstoneSlot = findHotbarItem(player, Items.GLOWSTONE);
        if (anchorSlot == -1 || glowstoneSlot == -1) {
            return false;
        }

        if (TargetSettings.autoObsidian) {
            int obiSlot = findHotbarItem(player, Items.OBSIDIAN);
            if (obiSlot != -1 && !isEntityInHole(client, player)) {
                BlockPos shieldPos = findSafetyObsidianSpot(client, player, target);
                if (shieldPos != null) {
                    placeBlockAt(client, player, obiSlot, shieldPos);
                }
            }
        }

        BlockPos existingAnchor = findNearbyAnchor(client, target.blockPosition());
        if (existingAnchor != null) {
            BlockState state = client.level.getBlockState(existingAnchor);
            int charges = state.getValue(RespawnAnchorBlock.CHARGE);
            Vec3 hitVec = Vec3.atCenterOf(existingAnchor);
            faceTargetCharacterOnly(player, hitVec);
            BlockHitResult hit = new BlockHitResult(hitVec, Direction.UP, existingAnchor, false);

            if (charges == 0) {
                selectHotbarSlot(player, glowstoneSlot);
                client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
                player.swing(InteractionHand.MAIN_HAND);
                return true;
            } else {
                int safeSlot = findNonGlowstoneSlot(player);
                if (safeSlot != -1) {
                    selectHotbarSlot(player, safeSlot);
                }
                client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
                player.swing(InteractionHand.MAIN_HAND);
                return true;
            }
        }

        BlockPos placePos = findAnchorPlacePos(client, player, target);
        if (placePos != null) {
            return placeBlockAt(client, player, anchorSlot, placePos);
        }
        return false;
    }

    private static float[] findSafePearlRotation(Minecraft client, LocalPlayer player, Vec3 targetPos) {
        float baseYaw = getAnglesTo(player, targetPos)[0];
        float[] yawOffsets = new float[]{0.0F, -10.0F, 10.0F, -22.0F, 22.0F, -35.0F, 35.0F};
        float[] pitches = new float[]{-22.0F, -32.0F, -14.0F, -42.0F, -52.0F, -8.0F, -60.0F};

        float[] bestAngles = null;
        double bestLandingDistSq = Double.MAX_VALUE;

        for (float yawOff : yawOffsets) {
            float testYaw = baseYaw + yawOff;
            for (float testPitch : pitches) {
                double score = simulatePearlPathScore(client, player, testYaw, testPitch, targetPos);
                if (score < bestLandingDistSq) {
                    bestLandingDistSq = score;
                    bestAngles = new float[]{testYaw, testPitch};
                }
            }
        }
        return bestAngles;
    }

    private static double simulatePearlPathScore(Minecraft client, LocalPlayer player, float yaw, float pitch, Vec3 targetPos) {
        Vec3 pos = player.getEyePosition();
        Vec3 dir = directionFromRotation(yaw, pitch);
        Vec3 vel = dir.scale(1.5);

        for (int step = 0; step < 48; step++) {
            Vec3 nextPos = pos.add(vel);
            BlockHitResult hit = client.level.clip(new ClipContext(
                    pos,
                    nextPos,
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    player
            ));

            if (hit.getType() != HitResult.Type.MISS) {
                if (step < 5) {
                    return Double.MAX_VALUE;
                }
                Vec3 hitLoc = hit.getLocation();
                if (hitLoc.distanceToSqr(player.position()) < 16.0) {
                    return Double.MAX_VALUE;
                }
                double distToGoalSq = hitLoc.distanceToSqr(targetPos);
                if (distToGoalSq <= 20.25) {
                    return distToGoalSq;
                }
                return Double.MAX_VALUE;
            }

            pos = nextPos;
            if (pos.distanceToSqr(targetPos) <= 4.5 && step >= 4) {
                return pos.distanceToSqr(targetPos);
            }

            vel = vel.scale(0.99).subtract(0.0, 0.03, 0.0);
        }
        return Double.MAX_VALUE;
    }

    private static Vec3 directionFromRotation(float yaw, float pitch) {
        float radPitch = pitch * ((float) Math.PI / 180.0F);
        float radYaw = -yaw * ((float) Math.PI / 180.0F);
        float cosYaw = Mth.cos(radYaw);
        float sinYaw = Mth.sin(radYaw);
        float cosPitch = Mth.cos(radPitch);
        float sinPitch = Mth.sin(radPitch);
        return new Vec3(sinYaw * cosPitch, -sinPitch, cosYaw * cosPitch);
    }

    private static boolean throwPearlSilentWithAngles(Minecraft client, LocalPlayer player, float yaw, float pitch) {
        int pearlSlot = findHotbarItem(player, Items.ENDER_PEARL);
        if (pearlSlot == -1) {
            return false;
        }
        selectHotbarSlot(player, pearlSlot);
        useItemWithCustomRotationSilent(client, player, yaw, pitch);
        return true;
    }

    private static void useItemWithCustomRotationSilent(Minecraft client, LocalPlayer player, float targetYaw, float targetPitch) {
        float origYaw = player.getYRot();
        float origPitch = player.getXRot();
        player.setYRot(targetYaw);
        player.setXRot(targetPitch);
        player.yBodyRot = targetYaw;
        player.yHeadRot = targetYaw;
        client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
        player.swing(InteractionHand.MAIN_HAND);
        player.setYRot(origYaw);
        player.setXRot(origPitch);
    }

    private static void faceTargetCharacterOnly(LocalPlayer player, Vec3 targetPos) {
        float[] angles = getAnglesTo(player, targetPos);
        player.yBodyRot = angles[0];
        player.yHeadRot = angles[0];
    }

    private static float[] getAnglesTo(LocalPlayer player, Vec3 targetPos) {
        Vec3 eye = player.getEyePosition();
        double dx = targetPos.x - eye.x;
        double dy = targetPos.y - eye.y;
        double dz = targetPos.z - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horiz)));
        return new float[]{yaw, Mth.clamp(pitch, -90.0F, 90.0F)};
    }

    private static void dodgeAndJumpMove(Minecraft client, LocalPlayer player, LivingEntity target, double dist) {
        if (strafeTimer == 0) {
            strafeLeft = !strafeLeft;
            strafeTimer = 10 + (int) (Math.random() * 10);
        }

        float targetYaw = getAnglesTo(player, target.position())[0];
        float strafeOffset = (dist <= 4.2) ? (strafeLeft ? -38.0F : 38.0F) : (strafeLeft ? -16.0F : 16.0F);
        setMovementTowardYaw(client, player, targetYaw + strafeOffset);

        player.setSprinting(true);
        client.options.keySprint.setDown(true);
        client.options.keyJump.setDown(dist <= 5.5 && player.onGround());
        wasRunning = true;
    }

    private static void moveAggressiveToward(Minecraft client, LocalPlayer player, Vec3 targetPos, double dist) {
        float targetYaw = getAnglesTo(player, targetPos)[0];
        if (strafeTimer == 0) {
            strafeLeft = !strafeLeft;
            strafeTimer = 14;
        }
        float offset = (dist <= 3.0) ? (strafeLeft ? -22.0F : 22.0F) : 0.0F;
        setMovementTowardYaw(client, player, targetYaw + offset);
        player.setSprinting(true);
        client.options.keySprint.setDown(true);
        client.options.keyJump.setDown(player.horizontalCollision || (dist > 3.8 && player.onGround()));
        wasRunning = true;
    }

    private static void moveAroundObstacleToward(Minecraft client, LocalPlayer player, Vec3 targetPos) {
        float targetYaw = getAnglesTo(player, targetPos)[0];
        if (strafeTimer == 0) {
            strafeLeft = !strafeLeft;
            strafeTimer = 18;
        }
        float dodgeYaw = targetYaw + (strafeLeft ? -55.0F : 55.0F);
        setMovementTowardYaw(client, player, dodgeYaw);
        player.setSprinting(true);
        client.options.keySprint.setDown(true);
        client.options.keyJump.setDown(player.onGround());
        wasRunning = true;
    }

    private static void moveAwayFrom(Minecraft client, LocalPlayer player, Vec3 dangerPos) {
        float awayYaw = getAnglesTo(player, dangerPos)[0] + 180.0F;
        setMovementTowardYaw(client, player, awayYaw);
        player.setSprinting(true);
        client.options.keySprint.setDown(true);
        client.options.keyJump.setDown(player.onGround());
        wasRunning = true;
    }

    private static void setMovementTowardYaw(Minecraft client, LocalPlayer player, float desiredWorldYaw) {
        float diff = wrapDegrees(desiredWorldYaw - player.getYRot());
        double rad = Math.toRadians(diff);
        double forward = Math.cos(rad);
        double left = -Math.sin(rad);

        client.options.keyUp.setDown(forward > 0.25);
        client.options.keyDown.setDown(forward < -0.25);
        client.options.keyLeft.setDown(left > 0.25);
        client.options.keyRight.setDown(left < -0.25);
    }

    private static float wrapDegrees(float value) {
        float wrapped = value % 360.0F;
        if (wrapped >= 180.0F) wrapped -= 360.0F;
        if (wrapped < -180.0F) wrapped += 360.0F;
        return wrapped;
    }

    private static void eatGoldenAppleIfNeeded(Minecraft client, LocalPlayer player) {
        float totalHp = player.getHealth() + player.getAbsorptionAmount();
        if (totalHp >= 16.0F) {
            stopEatingIfDone(client);
            return;
        }
        int gapSlot = findHotbarItem(player, Items.ENCHANTED_GOLDEN_APPLE);
        if (gapSlot == -1) {
            gapSlot = findHotbarItem(player, Items.GOLDEN_APPLE);
        }
        if (gapSlot != -1) {
            selectHotbarSlot(player, gapSlot);
            client.options.keyUse.setDown(true);
            wasUsingGap = true;
        }
    }

    private static void stopEatingIfDone(Minecraft client) {
        if (wasUsingGap) {
            client.options.keyUse.setDown(false);
            wasUsingGap = false;
        }
    }

    private static void releaseBotKeys(Minecraft client) {
        if (wasRunning) {
            client.options.keyUp.setDown(false);
            client.options.keyDown.setDown(false);
            client.options.keyLeft.setDown(false);
            client.options.keyRight.setDown(false);
            client.options.keyJump.setDown(false);
            client.options.keySprint.setDown(false);
            wasRunning = false;
        }
        stopEatingIfDone(client);
    }

    private static boolean isTargetInWeb(Minecraft client, LivingEntity target) {
        BlockPos feet = target.blockPosition();
        return client.level.getBlockState(feet).is(Blocks.COBWEB)
                || client.level.getBlockState(feet.above()).is(Blocks.COBWEB);
    }

    private static boolean placeWebOnTarget(Minecraft client, LocalPlayer player, LivingEntity target) {
        int webSlot = findHotbarItem(player, Items.COBWEB);
        if (webSlot == -1) {
            return false;
        }
        BlockPos targetFeet = target.blockPosition();
        if (!client.level.getBlockState(targetFeet).canBeReplaced()) {
            return false;
        }
        return placeBlockAt(client, player, webSlot, targetFeet);
    }

    private static boolean isWearingElytra(LocalPlayer player) {
        return player.containerMenu.getSlot(6).getItem().is(Items.ELYTRA);
    }

    private static void equipElytraToChest(Minecraft client, LocalPlayer player) {
        if (isWearingElytra(player)) {
            return;
        }
        int slot = findInventorySlot(player, Items.ELYTRA);
        if (slot != -1) {
            swapInventorySlotWithChestArmor(client, player, slot);
        }
    }

    private static void forceCancelElytraAndEquipChestplate(Minecraft client, LocalPlayer player) {
        Item[] chests = new Item[]{
                Items.NETHERITE_CHESTPLATE,
                Items.DIAMOND_CHESTPLATE,
                Items.IRON_CHESTPLATE,
                Items.GOLDEN_CHESTPLATE,
                Items.CHAINMAIL_CHESTPLATE,
                Items.LEATHER_CHESTPLATE
        };
        for (Item item : chests) {
            int slot = findInventorySlot(player, item);
            if (slot != -1) {
                swapInventorySlotWithChestArmor(client, player, slot);
                return;
            }
        }
        if (isWearingElytra(player)) {
            client.gameMode.handleInventoryMouseClick(player.containerMenu.containerId, 6, 0, ClickType.QUICK_MOVE, player);
        }
    }

    private static void swapInventorySlotWithChestArmor(Minecraft client, LocalPlayer player, int invSlot) {
        int containerId = player.containerMenu.containerId;
        if (invSlot >= 0 && invSlot <= 8) {
            client.gameMode.handleInventoryMouseClick(containerId, 6, invSlot, ClickType.SWAP, player);
        } else {
            client.gameMode.handleInventoryMouseClick(containerId, invSlot, 0, ClickType.PICKUP, player);
            client.gameMode.handleInventoryMouseClick(containerId, 6, 0, ClickType.PICKUP, player);
            client.gameMode.handleInventoryMouseClick(containerId, invSlot, 0, ClickType.PICKUP, player);
        }
    }

    private static void swapSlotToOffhand(Minecraft client, LocalPlayer player, int invSlot) {
        int containerId = player.containerMenu.containerId;
        if (invSlot >= 0 && invSlot <= 8) {
            client.gameMode.handleInventoryMouseClick(containerId, 45, invSlot, ClickType.SWAP, player);
        } else {
            client.gameMode.handleInventoryMouseClick(containerId, invSlot, 40, ClickType.SWAP, player);
        }
    }

    private static int findInventorySlot(LocalPlayer player, Item item) {
        for (int i = 0; i < 36; i++) {
            if (player.getInventory().getItem(i).is(item)) {
                return i;
            }
        }
        return -1;
    }

    private static boolean hasItemInInventory(LocalPlayer player, Item item) {
        return findInventorySlot(player, item) != -1;
    }

    private static int findHotbarItem(LocalPlayer player, Item item) {
        for (int i = 0; i < 9; i++) {
            if (player.getInventory().getItem(i).is(item)) {
                return i;
            }
        }
        return -1;
    }

    private static int findSpearOrTridentHotbarSlot(LocalPlayer player) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty()) {
                String id = stack.getItem().toString().toLowerCase();
                if (id.contains("spear") || stack.is(Items.TRIDENT)) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static int findNonGlowstoneSlot(LocalPlayer player) {
        for (int i = 0; i < 9; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (!s.is(Items.GLOWSTONE)) {
                return i;
            }
        }
        return -1;
    }

    private static void equipBestSword(LocalPlayer player) {
        Item[] swords = new Item[]{
                Items.NETHERITE_SWORD,
                Items.DIAMOND_SWORD,
                Items.IRON_SWORD,
                Items.STONE_SWORD,
                Items.WOODEN_SWORD
        };
        for (Item sword : swords) {
            int slot = findHotbarItem(player, sword);
            if (slot != -1) {
                selectHotbarSlot(player, slot);
                return;
            }
        }
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.has(DataComponents.WEAPON)) {
                selectHotbarSlot(player, i);
                return;
            }
        }
    }

    private static void selectHotbarSlot(LocalPlayer player, int slot) {
        if (slot >= 0 && slot < 9) {
            player.getInventory().setSelectedSlot(slot);
        }
    }

    private static void attackWithSwordAggressively(Minecraft client, LocalPlayer player, LivingEntity target) {
        equipBestSword(player);
        if (player.getAttackStrengthScale(0.0F) >= 0.9F) {
            faceTargetCharacterOnly(player, target.getEyePosition());
            client.gameMode.attack(player, target);
            player.swing(InteractionHand.MAIN_HAND);
        }
    }

    private static EndCrystal findBestDetonatableCrystal(Minecraft client, LocalPlayer player, LivingEntity target) {
        AABB box = player.getBoundingBox().inflate(4.6);
        List<EndCrystal> crystals = client.level.getEntitiesOfClass(EndCrystal.class, box);
        return crystals.stream()
                .filter(c -> c.distanceTo(target) <= 6.2)
                .filter(c -> isCrystalSafeForSelf(player, c.position()))
                .min(Comparator.comparingDouble(c -> c.distanceToSqr(target)))
                .orElse(null);
    }

    private static boolean isCrystalSafeForSelf(LocalPlayer player, Vec3 crystalPos) {
        float totalHp = player.getHealth() + player.getAbsorptionAmount();
        boolean hasTotem = player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)
                || player.getMainHandItem().is(Items.TOTEM_OF_UNDYING);
        if (totalHp <= 8.0F && !hasTotem && player.position().distanceTo(crystalPos) < 2.5) {
            return false;
        }
        return true;
    }

    private static BlockPos findExistingCrystalBase(Minecraft client, LocalPlayer player, LivingEntity target) {
        BlockPos tPos = target.blockPosition();
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;

        for (int x = -3; x <= 3; x++) {
            for (int y = -2; y <= 1; y++) {
                for (int z = -3; z <= 3; z++) {
                    BlockPos pos = tPos.offset(x, y, z);
                    if (!isCrystalBaseBlock(client, pos)) continue;
                    if (!canSpawnCrystalAt(client, pos)) continue;
                    Vec3 crystalCenter = new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
                    if (player.getEyePosition().distanceTo(crystalCenter) > 4.5) continue;
                    if (!isCrystalSafeForSelf(player, crystalCenter)) continue;
                    double d = target.position().distanceToSqr(crystalCenter);
                    if (d < bestScore && d >= 1.2) {
                        bestScore = d;
                        best = pos;
                    }
                }
            }
        }
        return best;
    }

    private static BlockPos findSmartObsidianBaseToPlace(Minecraft client, LocalPlayer player, LivingEntity target) {
        BlockPos tPos = target.blockPosition();
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;

        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (x == 0 && z == 0) continue;
                BlockPos pos = tPos.offset(x, -1, z);
                if (!client.level.getBlockState(pos).canBeReplaced()) continue;
                if (!canSpawnCrystalAt(client, pos)) continue;
                Vec3 center = Vec3.atCenterOf(pos);
                if (player.getEyePosition().distanceTo(center) > 4.4) continue;
                if (!client.level.getEntities( null, blockBox(pos)).isEmpty()) continue;
                double d = target.position().distanceToSqr(center);
                if (d < bestScore && d >= 1.5) {
                    bestScore = d;
                    best = pos;
                }
            }
        }
        return best;
    }

    private static boolean isCrystalBaseBlock(Minecraft client, BlockPos pos) {
        BlockState state = client.level.getBlockState(pos);
        return state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK);
    }

    private static boolean canSpawnCrystalAt(Minecraft client, BlockPos basePos) {
        BlockPos up = basePos.above();
        if (!client.level.getBlockState(up).isAir()) {
            return false;
        }
        AABB crystalBox = new AABB(
                up.getX(), up.getY(), up.getZ(),
                up.getX() + 1.0, up.getY() + 2.0, up.getZ() + 1.0
        );
        return client.level.getEntities(null, crystalBox).isEmpty();
    }

    private static BlockPos findSafetyObsidianSpot(Minecraft client, LocalPlayer player, LivingEntity target) {
        Vec3 toTarget = target.position().subtract(player.position());
        Direction dir = Math.abs(toTarget.x) > Math.abs(toTarget.z)
                ? (toTarget.x > 0 ? Direction.EAST : Direction.WEST)
                : (toTarget.z > 0 ? Direction.SOUTH : Direction.NORTH);
        BlockPos frontFeet = player.blockPosition().relative(dir);
        if (client.level.getBlockState(frontFeet).canBeReplaced()
                && client.level.getEntities(null, blockBox(frontFeet)).isEmpty()) {
            return frontFeet;
        }
        return null;
    }

    private static BlockPos findNearbyAnchor(Minecraft client, BlockPos center) {
        for (int x = -2; x <= 2; x++) {
            for (int y = -1; y <= 2; y++) {
                for (int z = -2; z <= 2; z++) {
                    BlockPos pos = center.offset(x, y, z);
                    if (client.level.getBlockState(pos).is(Blocks.RESPAWN_ANCHOR)) {
                        return pos;
                    }
                }
            }
        }
        return null;
    }

    private static BlockPos findAnchorPlacePos(Minecraft client, LocalPlayer player, LivingEntity target) {
        BlockPos tPos = target.blockPosition();
        BlockPos[] candidates = new BlockPos[]{
                tPos.above(2),
                tPos.north(),
                tPos.south(),
                tPos.east(),
                tPos.west()
        };
        for (BlockPos pos : candidates) {
            if (!client.level.getBlockState(pos).canBeReplaced()) continue;
            if (player.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) > 4.4) continue;
            if (!client.level.getEntities(null, blockBox(pos)).isEmpty()) continue;
            return pos;
        }
        return null;
    }

    private static boolean placeBlockAt(Minecraft client, LocalPlayer player, int hotbarSlot, BlockPos targetPos) {
        for (Direction side : Direction.values()) {
            BlockPos neighbor = targetPos.relative(side);
            BlockState neighborState = client.level.getBlockState(neighbor);
            if (!neighborState.canBeReplaced() && !neighborState.isAir()) {
                Direction hitFace = side.getOpposite();
                Vec3 hitVec = Vec3.atCenterOf(neighbor).add(
                        hitFace.getStepX() * 0.5,
                        hitFace.getStepY() * 0.5,
                        hitFace.getStepZ() * 0.5
                );
                selectHotbarSlot(player, hotbarSlot);
                faceTargetCharacterOnly(player, hitVec);
                BlockHitResult hit = new BlockHitResult(hitVec, hitFace, neighbor, false);
                client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
                player.swing(InteractionHand.MAIN_HAND);
                return true;
            }
        }
        return false;
    }

    private static boolean isEntityInHole(Minecraft client, LivingEntity entity) {
        BlockPos pos = entity.blockPosition();
        int solidSides = 0;
        Direction[] dirs = new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        for (Direction d : dirs) {
            BlockState state = client.level.getBlockState(pos.relative(d));
            if (!state.canBeReplaced() && !state.isAir()) {
                solidSides++;
            }
        }
        return solidSides >= 3;
    }

    private static AABB blockBox(BlockPos pos) {
        return new AABB(
                pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1.0, pos.getY() + 1.0, pos.getZ() + 1.0
        );
    }

    private static double horizontalDistance(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static LivingEntity findTarget(
            Minecraft client,
            LocalPlayer self,
            boolean players,
            boolean mobs,
            boolean nearestOnly,
            double range
    ) {
        AABB searchBox = self.getBoundingBox().inflate(range);
        List<Entity> entities = client.level.getEntities(self, searchBox, e -> isValidTarget(self, e, players, mobs));
        if (entities.isEmpty()) {
            return null;
        }
        if (nearestOnly) {
            return entities.stream()
                    .map(e -> (LivingEntity) e)
                    .min(Comparator.comparingDouble(self::distanceToSqr))
                    .orElse(null);
        }
        return (LivingEntity) entities.get(0);
    }

    private static boolean isValidTarget(LocalPlayer self, Entity entity, boolean allowPlayers, boolean allowMobs) {
        if (!(entity instanceof LivingEntity living)) return false;
        if (!living.isAlive() || living.isSpectator()) return false;
        if (living == self) return false;
        if (living instanceof Player) {
            return allowPlayers;
        }
        if (living instanceof Monster || living.getType().getCategory().isFriendly() == false) {
            return allowMobs;
        }
        return false;
    }
}
