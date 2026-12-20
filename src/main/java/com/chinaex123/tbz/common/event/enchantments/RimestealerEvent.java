package com.chinaex123.tbz.common.event.enchantments;

import com.chinaex123.funky_effect_lib.init.FELEffects;
import com.chinaex123.tbz.common.config.TBZServerConfig;
import com.chinaex123.tbz.common.init.TBZEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 霜华窃取者附魔的事件处理类
 * <p>
 * 功能：使用此武器击败拥有霜寒效果的目标可获得冰霜护甲
 * <p>
 * 机制：
 * <ol>
 *   <li>玩家击杀目标时检测目标是否拥有霜寒效果</li>
 *   <li>目标无霜寒效果 → 不触发任何效果</li>
 *   <li>目标有霜寒效果 → 判断玩家当前是否已有冰霜护甲效果：
 *     <ol type="a">
 *       <li>已有冰霜护甲 → 延长效果持续时间（不超过最大持续时间上限）</li>
 *       <li>无冰霜护甲 → 检查冷却时间是否结束</li>
 *     </ol>
 *   </li>
 *   <li>冷却时间内击杀不会施加新效果（防止频繁触发）</li>
 *   <li>施加新效果时持续时间和等级从配置读取</li>
 *   <li>延长效果时保持原有效果等级不变，仅增加持续时间</li>
 *   <li>触发后更新最后击杀时间（用于冷却判断）</li>
 * </ol>
 */
public class RimestealerEvent {

    /** NBT存储键：记录上次触发效果的击杀时间 */
    private static final String LAST_KILL_TIME_TAG = "RimestealerLastKillTime";

    /**
     * 实体死亡事件：霜华窃取者
     * 如果目标拥有霜寒效果，则给予玩家冰霜护甲效果
     *
     * @param player 击杀者
     * @param gun    使用的枪械（用于检查附魔等级和存储NBT数据）
     * @param target 被击杀的目标（需要检查是否拥有霜寒效果）
     */
    public static void onKill(Player player, ItemStack gun, LivingEntity target) {
        // 检查附魔等级
        int enchantLevel = gun.getEnchantmentLevel(TBZEnchantments.RIMESTEALER.get());
        if (enchantLevel <= 0) return;

        // 目标必须拥有"霜寒"效果
        if (!target.hasEffect(FELEffects.FROSTBITE.get())) return;

        long currentTime = player.level().getGameTime();
        CompoundTag tag = gun.getOrCreateTag();
        long lastKillTime = tag.getLong(LAST_KILL_TIME_TAG);

        // 检查玩家是否已有"冰霜护甲"效果
        MobEffectInstance currentEffect = player.getEffect(FELEffects.FROST_ARMOR.get());

        if (currentEffect != null) {
            // 情况1：已有冰霜护甲效果 -> 延长持续时间
            int extendDuration = TBZServerConfig.RIMESTEALER_EXTEND_DURATION.get();
            int maxDuration = TBZServerConfig.RIMESTEALER_MAX_DURATION.get();
            int newDuration = Math.min(currentEffect.getDuration() + extendDuration, maxDuration);

            // 获取效果等级
            int frostArmorAmplifier = TBZServerConfig.RIMESTEALER_FROST_ARMOR_AMPLIFIER.get();

            // 施加新的冰霜护甲效果
            player.addEffect(new MobEffectInstance(
                    FELEffects.FROST_ARMOR.get(), newDuration, frostArmorAmplifier, false, true
            ));

            // 更新最后击杀时间
            tag.putLong(LAST_KILL_TIME_TAG, currentTime);
        } else {
            // 情况2：没有冰霜护甲效果 -> 检查冷却，尝试施加新效果
            int cooldownTicks = TBZServerConfig.RIMESTEALER_COOLDOWN_TICKS.get();

            // 如果在冷却时间内，不触发效果
            if (currentTime - lastKillTime < cooldownTicks) {
                return;
            }

            // 获取冰霜护甲效果的持续时间和等级
            int frostArmorDuration = TBZServerConfig.RIMESTEALER_FROST_ARMOR_DURATION.get();
            int frostArmorAmplifier = TBZServerConfig.RIMESTEALER_FROST_ARMOR_AMPLIFIER.get();

            // 创建新的冰霜护甲效果
            MobEffectInstance frostArmor = new MobEffectInstance(
                    FELEffects.FROST_ARMOR.get(), frostArmorDuration, frostArmorAmplifier, false, true
            );

            // 施加效果
            player.addEffect(frostArmor);

            // 记录本次击杀时间
            tag.putLong(LAST_KILL_TIME_TAG, currentTime);
        }
    }
}