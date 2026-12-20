package com.chinaex123.tbz.mixin.client;

import com.chinaex123.tbz.common.config.TBZServerConfig;
import com.chinaex123.tbz.common.init.TBZEnchantments;
import com.tacz.guns.api.client.animation.ObjectAnimation;
import com.tacz.guns.api.client.animation.ObjectAnimationRunner;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 对象动画运行器混入类
 * <p>
 * 功能：加速换弹动画的播放进度。
 * TaCZ 的动画结束时机由 ObjectAnimationRunner.progressNs 与 maxEndTimeS 比较决定，
 * 只放大传给 ObjectAnimation.update 的采样时间会让画面播完但运行器仍停留在末尾，
 * 因此这里直接放大每帧推进的进度增量，让动画真正提前结束。
 */
@Mixin(value = ObjectAnimationRunner.class, remap = false)
public class ObjectAnimationRunnerMixin {

    @Final
    @Shadow
    private ObjectAnimation animation;

    /**
     * 放大换弹动画每帧进度增量
     *
     * @param alphaProgress 原始进度增量（纳秒）
     * @return 加速后的进度增量
     */
    @ModifyVariable(
            method = "updateProgress",
            at = @At("HEAD"),
            argsOnly = true,
            remap = false
    )
    private long tbz$scaleProgress(long alphaProgress) {
        try {
            if (alphaProgress <= 0) return alphaProgress;
            if (animation == null || animation.name == null
                    || !animation.name.toLowerCase().contains("reload")) {
                return alphaProgress;
            }

            Player player = Minecraft.getInstance().player;
            if (player == null) return alphaProgress;

            ItemStack weapon = player.getMainHandItem();
            if (weapon.isEmpty()) return alphaProgress;

            int level = weapon.getEnchantmentLevel(TBZEnchantments.OUTLAW.get());
            if (level <= 0) return alphaProgress;

            if (!weapon.getOrCreateTag().getBoolean("OutlawReloadSpeed")) return alphaProgress;

            float multiplier = TBZServerConfig.OUTLAW_RELOAD_SPEED_MULTIPLIER.get().floatValue();
            float clamped = Math.min(Math.max(multiplier, 0.0f), 0.95f);
            float speedFactor = 1.0f / (1.0f - clamped);
            return (long) (alphaProgress * speedFactor);
        } catch (Exception e) {
            return alphaProgress;
        }
    }
}
