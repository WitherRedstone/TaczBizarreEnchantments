package com.chinaex123.tbz.common.init;

import com.chinaex123.tbz.TBZMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class TBZCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TAB = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TBZMod.MOD_ID);

    public static final Supplier<CreativeModeTab> TBZ_TAB =
            CREATIVE_MODE_TAB.register("tbz_tab", () -> CreativeModeTab.builder()
                    .icon(() -> createEnchantedBookStack(TBZEnchantments.BORPAL_WEAPON.get(), 1))
                    .title(Component.translatable("itemGroup.tbz"))
                    .displayItems((parameters, output) -> {

                        // ==================== 物品 ====================
                        output.accept(TBZItems.ENHANCEMENT_PRISM.get());
                        output.accept(TBZItems.ASCENDANT_SHARD.get());
                        output.accept(TBZItems.ASCENDANT_ALLOY.get());

                        // ==================== 方块 ====================
                        output.accept(TBZBlocks.MARS_SMITHING_TABLE.get());

                        // ==================== 异域类 ====================
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.PROTECTIVE_WEAVE.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.REIGN_HAVOC.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.SUROS_LEGACY.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.PRIMEVALS_TORMENT.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.FULL_STOP.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.CREEPING_ATTRITION.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.TOUCH_OF_MALICE.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.THE_RIGHT_CHOICE.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.VEXADECIMAL.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.PERSONAL_ASSISTANT.get());

                        // ==================== 增伤类 ====================
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.BORPAL_WEAPON.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.PRECISION_INSTRUMENT.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.TARGET_LOCK.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.GUTSHOT_STRAIGHT.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.THERMAL_ATOMIZATION.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.SWASHBUCKLER.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.ONE_FOR_ALL.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.MASTER_OF_ARMS.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.AGGREGATE_CHARGE.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.FIRING_LINE_CHARGE.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.BOX_BREATHING.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.EXPLOSIVE_LIGHT.get());

                        // ==================== 子弹类 ====================
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.SUBSISTENCE.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.AMBITIOUS_ASSASSIN.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.RECONSTRUCTION.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.TRIPLE_TAP.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.FOURTH_TIME_THE_CHARM.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.REWIND_ROUNDS.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.MULLIGAN.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.TRICKLE_CHARGE.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.SUPERCHARGED_MAGAZINE.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.REVERSAL_OF_FORTUNE.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.CLOWN_CARTRIDGE.get());

                        // ==================== 效果类 ====================
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.HEAL_CLIP.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.ROLLING_STORM.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.DESTABILIZING_ROUNDS.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.INCANDESCENT.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.CHILL_CLIP.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.RIMESTEALER.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.SLICE.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.WITHERING_GAZE.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.BURNING_AMBITION.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.DEMORALIZE.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.REPULSOR_BRACE.get());

                        // ==================== 爆炸类 ====================
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.BUTTERFLY.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.EXPLOSIVE_PAYLOAD.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.FIREFLY.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.DRAGONFLY.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.MEGANEURA.get());

                        // ==================== 配件类 ====================
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.OUTLAW.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.SNAPSHOT_SIGHTS.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.FIRMLY_PLANTED.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.ADAGIO.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.ONSLAUGHT.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.EYE_OF_STORM_EYE.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.RANGEFINDER.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.KEEP_AWAY.get());

                        // ==================== 其他类 ====================
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.ATTRITION_ORBS.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.WELLSPRING.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.COOLING_BAUBLES.get());
                        addAllLevelEnchantmentBooks(output, TBZEnchantments.SHOOT_TP_LOOT.get());
                    })
                    .build());

    /**
     * 创建指定等级的附魔书物品栈
     */
    private static ItemStack createEnchantedBookStack(Enchantment enchantment, int level) {
        return EnchantedBookItem.createForEnchantment(
                new EnchantmentInstance(enchantment, level)
        );
    }

    /** 向创造模式物品栏添加所有等级的附魔书 **/
    private static void addAllLevelEnchantmentBooks(CreativeModeTab.Output output, Enchantment enchantment) {
        for (int level = 1; level <= enchantment.getMaxLevel(); level++) {
            output.accept(createEnchantedBookStack(enchantment, level));
        }
    }
}