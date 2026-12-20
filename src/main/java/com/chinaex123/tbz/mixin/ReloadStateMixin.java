package com.chinaex123.tbz.mixin;

import com.chinaex123.tbz.common.config.TBZServerConfig;
import com.chinaex123.tbz.common.event.enchantments.OutlawEvent;
import com.chinaex123.tbz.common.init.TBZEnchantments;
import com.chinaex123.tbz.common.network.GunReloadSpeedPacket;
import com.chinaex123.tbz.common.network.PacketHandler;
import com.chinaex123.tbz.common.utils.ReloadContextHolder;
import com.tacz.guns.api.entity.ReloadState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 换弹状态混入类
 * <p>
 * 功能：同步显示加速后的换弹倒计时，并在换弹结束时清理加速标记和上下文。
 * 真正的换弹进度加速由 ModernKineticGunScriptAPIMixin 缩放 getReloadTime 完成。
 */
@Mixin(value = ReloadState.class, remap = false)
public class ReloadStateMixin {

    @Shadow
    protected ReloadState.StateType stateType;

    @Shadow
    protected long countDown;

    /**
     * 获取当前正在换弹的玩家
     */
    @Unique
    private Player tbz$getCurrentPlayer() {
        return ReloadContextHolder.getPlayer();
    }

    /**
     * 修正换弹倒计时显示
     * getReloadTime() 已被按加速系数放大，这里把剩余时间换算回真实剩余时间
     *
     * @param countDown 原始倒计时（按加速后进度计算）
     * @return 换算后的真实倒计时
     */
    @ModifyVariable(
            method = "setCountDown",
            at = @At("HEAD"),
            remap = false,
            argsOnly = true
    )
    private long modifyReloadCountDown(long countDown) {
        try {
            if (!stateType.isReloading()) {
                return countDown;
            }

            Player player = tbz$getCurrentPlayer();
            if (player == null) {
                return countDown;
            }

            ItemStack weapon = player.getMainHandItem();
            if (weapon.isEmpty()) return countDown;

            int level = weapon.getEnchantmentLevel(TBZEnchantments.OUTLAW.get());
            if (level <= 0) return countDown;

            CompoundTag tag = weapon.getOrCreateTag();
            if (!tag.getBoolean(OutlawEvent.RELOAD_SPEED_TAG)) return countDown;

            float speedMultiplier = TBZServerConfig.OUTLAW_RELOAD_SPEED_MULTIPLIER.get().floatValue();
            float clamped = Math.min(Math.max(speedMultiplier, 0.0f), 0.95f);
            long realRemaining = (long) (countDown * (1.0f - clamped));
            return Math.max(realRemaining, 1);
        } catch (Exception e) {
            return countDown;
        }
    }

    /**
     * 换弹状态改变事件
     * 当换弹完成或取消时，清理服务端与客户端的加速标记，并清除换弹上下文
     *
     * @param stateType 新的换弹状态
     * @param ci 回调信息
     */
    @Inject(method = "setStateType", at = @At("TAIL"), remap = false)
    private void onStateTypeChange(ReloadState.StateType stateType, CallbackInfo ci) {
        if (stateType != ReloadState.StateType.NOT_RELOADING) {
            return;
        }

        try {
            Player player = tbz$getCurrentPlayer();
            if (player != null) {
                ItemStack gun = player.getMainHandItem();
                if (!gun.isEmpty()) {
                    CompoundTag tag = gun.getOrCreateTag();
                    if (tag.getBoolean(OutlawEvent.RELOAD_SPEED_TAG)) {
                        tag.putBoolean(OutlawEvent.RELOAD_SPEED_TAG, false);

                        // 通知客户端清除加速标记，避免后续普通换弹动画仍被加速
                        if (player instanceof ServerPlayer serverPlayer) {
                            PacketHandler.INSTANCE.send(
                                    PacketDistributor.PLAYER.with(() -> serverPlayer),
                                    new GunReloadSpeedPacket(false, gun.copy(), OutlawEvent.RELOAD_SPEED_TAG)
                            );
                        }
                    }
                }
            }
        } catch (Exception e) {
            // 忽略异常，保证游戏正常运行
        } finally {
            ReloadContextHolder.clear();
        }
    }
}
