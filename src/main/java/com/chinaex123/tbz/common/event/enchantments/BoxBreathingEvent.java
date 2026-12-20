package com.chinaex123.tbz.common.event.enchantments;

import com.chinaex123.tbz.common.config.TBZServerConfig;
import com.chinaex123.tbz.common.init.TBZEnchantments;
import com.chinaex123.tbz.common.network.AimingState;
import com.chinaex123.tbz.common.utils.SoundUtils;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.api.item.IGun;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 盒式呼吸法附魔的事件处理类
 * <p>
 * 功能：瞄准一段时间且不射击后，提高精准（爆头）伤害
 * <p>
 * 机制：
 * <ol>
 *   <li>玩家瞄准时开始计时，瞄准期间未开火达到配置时间（默认 28 tick = 1.4 秒）后进入就绪状态</li>
 *   <li>计时期间开火会重新计时</li>
 *   <li>就绪后播放提示音效</li>
 *   <li>就绪状态下仅爆头（精准）命中造成额外伤害</li>
 *   <li>主动换弹、正在换弹、停止瞄准或切换武器时重置状态</li>
 * </ol>
 */
public class BoxBreathingEvent {

    /** NBT存储键：瞄准开始时间 **/
    private static final String AIMING_START_TIME_TAG = "BoxBreathingAimingStartTime";
    /** NBT存储键：是否就绪 **/
    private static final String READY_TAG = "BoxBreathingReady";

    /** NBT存储键：是否已播放音效 **/
    private static final String SOUND_PLAYED_TAG = "BoxBreathingSoundPlayed";

    /**
     * 枪械伤害事件：盒式呼吸法
     * 如果处于就绪状态且未触发，则增加伤害并消耗状态
     *
     * @param event 枪械伤害事件
     */
    public static void onEntityHurtByGun(EntityHurtByGunEvent.Pre event) {
        LivingEntity attacker = event.getAttacker();
        if (!(attacker instanceof Player player)) return;

        Entity hurtEntity = event.getHurtEntity();
        if (!(hurtEntity instanceof LivingEntity target)) return;

        ItemStack gun = player.getMainHandItem();
        if (gun.isEmpty()) return;

        // 检查是否有盒式呼吸法附魔
        int enchantLevel = gun.getEnchantmentLevel(TBZEnchantments.BOX_BREATHING.get());
        if (enchantLevel <= 0) return;

        IGun iGun = IGun.getIGunOrNull(gun);
        if (iGun == null) return;

        // 仅精准命中（爆头）享受伤害加成
        if (!event.isHeadShot()) return;

        CompoundTag tag = gun.getOrCreateTag();
        boolean isReady = tag.getBoolean(READY_TAG);

        // 如果处于就绪状态，应用精准伤害加成
        if (isReady) {
            // 从配置获取伤害加成比例
            float damageBonus = TBZServerConfig.BOX_BREATHING_DAMAGE_BONUS.get().floatValue();
            float newDamage = event.getBaseAmount() * (1.0f + damageBonus);
            event.setBaseAmount(newDamage);
        }
    }

    /**
     * 玩家Tick事件：盒式呼吸法
     * 管理瞄准计时和就绪状态
     *
     * @param player 玩家对象
     */
    public static void onPlayerTick(Player player) {
        ItemStack gun = player.getMainHandItem();
        if (gun.isEmpty()) return;

        // 检查是否有盒式呼吸法附魔
        int enchantLevel = gun.getEnchantmentLevel(TBZEnchantments.BOX_BREATHING.get());
        if (enchantLevel <= 0) return;

        IGun iGun = IGun.getIGunOrNull(gun);
        if (iGun == null) return;

        CompoundTag tag = gun.getOrCreateTag();
        boolean isAiming = AimingState.isAiming(player);

        // 未瞄准或正在换弹时重置全部计时与就绪状态
        if (!isAiming || isReloading(player)) {
            resetState(tag);
            return;
        }

        // 已就绪则保持到换弹或停止瞄准
        if (tag.getBoolean(READY_TAG)) {
            return;
        }

        // 正在瞄准且未开火，进行计时
        if (!tag.contains(AIMING_START_TIME_TAG)) {
            // 首次进入瞄准状态，记录开始时间
            tag.putLong(AIMING_START_TIME_TAG, player.level().getGameTime());
        } else {
            long startTime = tag.getLong(AIMING_START_TIME_TAG);
            long currentTime = player.level().getGameTime();

            // 检查是否达到瞄准所需时间
            if (currentTime - startTime >= TBZServerConfig.BOX_BREATHING_AIMING_REQUIRED_TICKS.get()) {
                // 设置就绪状态
                tag.putBoolean(READY_TAG, true);

                // 播放就绪音效（仅一次）
                if (!tag.getBoolean(SOUND_PLAYED_TAG)) {
                    tag.putBoolean(SOUND_PLAYED_TAG, true);
                    SoundUtils.playSoundForPlayer(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, 1.5f);
                }
            }
        }
    }

    /**
     * 射击事件：盒式呼吸法
     * 未就绪时开火会打断“不开火”计时，重新开始计时
     *
     * @param event 枪械射击事件
     */
    public static void onGunShoot(GunShootEvent event) {
        LivingEntity shooter = event.getShooter();
        if (!(shooter instanceof Player player)) return;

        ItemStack gun = player.getMainHandItem();
        if (gun.isEmpty()) return;

        // 检查是否有盒式呼吸法附魔
        int enchantLevel = gun.getEnchantmentLevel(TBZEnchantments.BOX_BREATHING.get());
        if (enchantLevel <= 0) return;

        IGun iGun = IGun.getIGunOrNull(gun);
        if (iGun == null) return;

        CompoundTag tag = gun.getOrCreateTag();
        // 已就绪时保持状态，直到换弹或停止瞄准
        if (tag.getBoolean(READY_TAG)) return;

        // 未就绪时开火：重新开始计时
        if (AimingState.isAiming(player)) {
            tag.putLong(AIMING_START_TIME_TAG, player.level().getGameTime());
        }
    }

    /**
     * 判断玩家当前是否处于换弹状态
     */
    private static boolean isReloading(Player player) {
        try {
            IGunOperator operator = IGunOperator.fromLivingEntity(player);
            if (operator == null) return false;
            ReloadState reloadState = operator.getSynReloadState();
            return reloadState != null
                    && reloadState.getStateType() != null
                    && reloadState.getStateType().isReloading();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 重置盒式呼吸法的计时与就绪状态
     */
    private static void resetState(CompoundTag tag) {
        tag.remove(AIMING_START_TIME_TAG);
        tag.putBoolean(READY_TAG, false);
        tag.putBoolean(SOUND_PLAYED_TAG, false);
    }

    /**
     * 换弹事件处理 - 盒式呼吸法
     * 主动换弹时重置附魔状态
     *
     * @param event 换弹事件
     */
    public static void onGunReload(GunReloadEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof Player player)) return;

        ItemStack gun = player.getMainHandItem();
        if (gun.isEmpty()) return;

        // 检查是否有盒式呼吸法附魔
        int enchantLevel = gun.getEnchantmentLevel(TBZEnchantments.BOX_BREATHING.get());
        if (enchantLevel <= 0) return;

        CompoundTag tag = gun.getOrCreateTag();
        // 重置所有状态
        resetState(tag);
    }
}