package com.chinaex123.tbz.common.event.enchantments;

import com.chinaex123.tbz.common.config.TBZServerConfig;
import com.chinaex123.tbz.common.init.TBZEnchantments;
import com.chinaex123.tbz.common.utils.AmmoUtils;
import com.chinaex123.tbz.common.utils.GunEnchantmentHelper;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.item.IGun;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * 命运的逆转附魔的事件处理类
 * <p>
 * 功能：射偏2发子弹会在3秒内返还1发子弹到弹匣
 * <p>
 * 机制：
 * <ol>
 *   <li>开枪没有击中任何实体时开始计时3秒（从第一次射偏开始）</li>
 *   <li>在这3秒内如果有第二发子弹没有击中目标，直接返还一发子弹到弹匣</li>
 *   <li>返还后清除计时，进入1.5秒冷却期</li>
 *   <li>若3秒内没有第二发射偏，则计数重置，等待下一次射偏重新计时</li>
 *   <li>冷却期间不触发任何判定（射偏不计数、不计时）</li>
 *   <li>仅当弹匣未满时才返还弹药（防止溢出）</li>
 *   <li>每次射击独立检测，命中事件会重置计时器（非冷却期间）</li>
 * </ol>
 */
public class ReversalOfFortuneEvent {

    /** NBT存储键：累计射偏次数 */
    private static final String MISS_COUNT_TAG = "ReversalOfFortuneMissCount";
    /** NBT存储键：第一次射偏的时间戳（毫秒） */
    private static final String FIRST_MISS_TIME_TAG = "ReversalOfFortuneFirstMissTime";
    /** NBT存储键：上次触发返还的时间戳（毫秒） */
    private static final String LAST_REFUND_TIME_TAG = "ReversalOfFortuneLastRefundTime";
    /** NBT存储键：冷却结束的时间戳（毫秒） */
    private static final String COOLDOWN_UNTIL_TAG = "ReversalOfFortuneCooldownUntil";
    /** NBT存储键：待检测的开火时间戳（毫秒） */
    private static final String PENDING_SHOT_TIME_TAG = "ReversalOfFortunePendingShotTime";
    /** NBT存储键：待检测的开火次数 */
    private static final String PENDING_SHOT_COUNT_TAG = "ReversalOfFortunePendingShotCount";

    /**
     * 枪械伤害事件：命运的逆转
     * 如果该玩家有待检测的开火记录，说明这发子弹命中了目标，不是射偏。
     * 因此清除待检测状态，避免被误判为射偏。
     *
     * @param event 枪械命中事件
     */
    public static void onEntityHurtByGun(EntityHurtByGunEvent.Pre event) {
        // 只处理玩家开枪命中
        LivingEntity attacker = event.getAttacker();
        if (!(attacker instanceof Player player)) return;

        // 获取玩家手中的枪械
        ItemStack gun = player.getMainHandItem();
        if (gun.isEmpty()) return;

        // 检查是否持有命运的逆转附魔
        int enchantLevel = gun.getEnchantmentLevel(TBZEnchantments.REVERSAL_OF_FORTUNE.get());
        if (enchantLevel <= 0) return;

        // 有命中的子弹，消耗一个待检测的开火计数
        CompoundTag tag = gun.getOrCreateTag();
        int pendingCount = tag.getInt(PENDING_SHOT_COUNT_TAG);
        if (pendingCount > 0) {
            pendingCount--;
            tag.putInt(PENDING_SHOT_COUNT_TAG, pendingCount);
            if (pendingCount <= 0) {
                tag.remove(PENDING_SHOT_TIME_TAG);
            }
        }
    }

    /**
     * 玩家Tick事件：命运的逆转
     * 开火时如果子弹在3秒内射偏两发，则立马回复一发子弹
     *
     * @param player 玩家对象
     */
    public static void onPlayerTick(Player player) {
        // 获取玩家手中的枪械
        ItemStack gun = player.getMainHandItem();
        if (gun.isEmpty()) return;

        // 检查是否持有命运的逆转附魔
        int enchantLevel = gun.getEnchantmentLevel(TBZEnchantments.REVERSAL_OF_FORTUNE.get());
        if (enchantLevel <= 0) return;

        // 获取枪械接口
        IGun iGun = IGun.getIGunOrNull(gun);
        if (iGun == null) return;

        // 数据准备
        CompoundTag tag = gun.getOrCreateTag();
        long currentTime = System.currentTimeMillis();

        // 获取配置参数（配置单位为 tick，1 tick = 50ms）
        long missTimeout = TBZServerConfig.REVERSAL_OF_FORTUNE_MISS_TIMEOUT.get() * 50L;
        long cooldown = TBZServerConfig.REVERSAL_OF_FORTUNE_COOLDOWN.get() * 50L;
        int requiredMisses = TBZServerConfig.REVERSAL_OF_FORTUNE_REQUIRED_MISSES.get();

        // 获取当前弹匣弹药数，并与上一 tick 对比检测是否开火
        int currentAmmo = iGun.getCurrentAmmoCount(gun);
        int prevAmmo = tag.getInt("ReversalOfFortunePrevAmmo");
        tag.putInt("ReversalOfFortunePrevAmmo", currentAmmo);

        // 冷却期间直接清除所有待检测状态，不进行任何处理
        long cooldownUntil = tag.getLong(COOLDOWN_UNTIL_TAG);
        if (currentTime < cooldownUntil) {
            tag.putInt(PENDING_SHOT_COUNT_TAG, 0);
            tag.remove(PENDING_SHOT_TIME_TAG);
            return;
        }

        // 当弹匣弹药减少时，说明玩家开火了，记录待检测状态
        if (prevAmmo > currentAmmo && prevAmmo > 0) {
            int shotsFired = prevAmmo - currentAmmo;
            int pendingCount = tag.getInt(PENDING_SHOT_COUNT_TAG);
            if (pendingCount <= 0) {
                tag.putLong(PENDING_SHOT_TIME_TAG, currentTime);
            }
            tag.putInt(PENDING_SHOT_COUNT_TAG, pendingCount + shotsFired);
        }

        // 如果有待检测的开火记录，且超过0.5秒仍未命中，判定为射偏
        if (tag.contains(PENDING_SHOT_TIME_TAG)) {
            long shotTime = tag.getLong(PENDING_SHOT_TIME_TAG);
            long checkTimeout = 500; // 0.5秒判定阈值

            if (currentTime - shotTime >= checkTimeout) {
                int pendingCount = Math.max(1, tag.getInt(PENDING_SHOT_COUNT_TAG));
                // 清除待检测状态
                tag.remove(PENDING_SHOT_TIME_TAG);
                tag.putInt(PENDING_SHOT_COUNT_TAG, 0);

                int missCount = tag.getInt(MISS_COUNT_TAG) + pendingCount;
                tag.putInt(MISS_COUNT_TAG, missCount);

                // 如果是第一次射偏，记录时间开始计时窗口
                if (missCount == 1) {
                    tag.putLong(FIRST_MISS_TIME_TAG, currentTime);
                }

                // 检查是否达到返还条件（射偏次数 >= 所需次数）
                if (missCount >= requiredMisses) {
                    long firstMissTime = tag.getLong(FIRST_MISS_TIME_TAG);
                    long lastRefundTime = tag.contains(LAST_REFUND_TIME_TAG) ? tag.getLong(LAST_REFUND_TIME_TAG) : 0;

                    // 条件1：第二次射偏必须在第一次射偏后的3秒窗口内
                    boolean withinWindow = (currentTime - firstMissTime <= missTimeout);

                    // 条件2：必须不在冷却中（已在上层检查过，但这里再次确认）
                    boolean notInCooldown = (currentTime - lastRefundTime >= cooldown);

                    if (withinWindow && notInCooldown) {
                        // 触发子弹返还
                        int refundAmount = refundAmmo(player, gun, iGun);

                        // 重置射偏计数（无论返还成功与否都重置）
                        tag.putInt(MISS_COUNT_TAG, 0);
                        tag.remove(FIRST_MISS_TIME_TAG);

                        // 返还成功则记录返还时间和冷却
                        if (refundAmount > 0) {
                            tag.putLong(LAST_REFUND_TIME_TAG, currentTime);
                            tag.putLong(COOLDOWN_UNTIL_TAG, currentTime + cooldown);
                        }
                    } else {
                        // 不满足条件：重置计数，重新开始检测
                        tag.putInt(MISS_COUNT_TAG, 0);
                        tag.remove(FIRST_MISS_TIME_TAG);
                    }
                }
            }
        }

        // 如果第一次射偏后超过3秒没有第二次射偏，重置计数
        if (tag.contains(FIRST_MISS_TIME_TAG)) {
            long firstMissTime = tag.getLong(FIRST_MISS_TIME_TAG);
            if (currentTime - firstMissTime >= missTimeout) {
                tag.putInt(MISS_COUNT_TAG, 0);
                tag.remove(FIRST_MISS_TIME_TAG);
            }
        }
    }

    /**
     * 返还弹药到弹匣
     * <p>
     * 从玩家背包中扣除对应弹药，并填充到枪械弹匣中。
     *
     * @param player 玩家
     * @param gun    枪械物品
     * @param iGun   枪械接口
     * @return 实际返还的子弹数量（0 表示返还失败）
     */
    private static int refundAmmo(Player player, ItemStack gun, IGun iGun) {
        // 获取枪械数据
        int magazineSize = GunEnchantmentHelper.getMagazineSize(gun);
        int currentAmmo = GunEnchantmentHelper.getCurrentAmmo(gun);
        Optional<ResourceLocation> ammoId = GunEnchantmentHelper.getAmmoId(gun);
        if (magazineSize <= 0 || currentAmmo < 0 || ammoId.isEmpty()) return 0;

        // 弹匣已满，无需返还
        if (currentAmmo >= magazineSize) return 0;

        // 获取背包可用弹药数
        ResourceLocation ammoIdValue = ammoId.get();
        int availableAmmo = AmmoUtils.countAmmoInInventory(player, ammoIdValue);
        if (availableAmmo <= 0) return 0;

        // 计算实际返还数量（取 配置返还量 / 弹匣空位 / 背包可用 的最小值）
        int ammoToRefund = TBZServerConfig.REVERSAL_OF_FORTUNE_REFUND_AMOUNT.get();
        int ammoNeeded = magazineSize - currentAmmo;
        int actualRefund = Math.min(ammoToRefund, ammoNeeded);
        int ammoToTransfer = Math.min(actualRefund, availableAmmo);

        // 从背包扣除弹药，填充到弹匣
        AmmoUtils.consumeAmmoFromInventory(player, ammoIdValue, ammoToTransfer);
        int newAmmo = currentAmmo + ammoToTransfer;
        iGun.setCurrentAmmoCount(gun, newAmmo);

        return ammoToTransfer;
    }
}