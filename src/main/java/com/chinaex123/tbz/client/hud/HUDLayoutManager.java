package com.chinaex123.tbz.client.hud;

import com.chinaex123.tbz.TBZMod;
import com.chinaex123.tbz.common.config.TBZClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * HUD布局管理器
 * <p>
 * 统一管理附魔状态HUD：固定显示在屏幕左下偏上区域，最多同时显示配置数量（默认4条），
 * 按“剩余时间短的限时状态优先、触发型/叠层型其次”的规则智能排序，超出上限的自动隐藏。
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = TBZMod.MOD_ID)
public class HUDLayoutManager {

    /** HUD元素接口 **/
    public interface HUDElement {
        /** 获取显示文本 **/
        String getText();

        /** 获取文本宽度 **/
        int getTextWidth(Font font);

        /** 获取行高 **/
        int getLineHeight(Font font);

        /** 获取缩放比例 **/
        double getScale();

        /** 获取内边距 **/
        int getPadding();

        /** 获取文本颜色 **/
        int getTextColor();

        /** 获取背景颜色 **/
        int getBackgroundColor();

        /** 是否应该显示 **/
        boolean shouldDisplay();

        /** 获取布局侧边（保留接口兼容，新布局统一显示在左下） **/
        default LayoutSide getLayoutSide() {
            return LayoutSide.LEFT;
        }

        /** 智能显示优先级（数值越大越优先保留） **/
        default int getPriority() {
            return 0;
        }

        /** 剩余持续时间（tick），用于同优先级排序；无倒计时返回 Long.MAX_VALUE **/
        default long getRemainingTicks() {
            return Long.MAX_VALUE;
        }

        /** 绘制内容 **/
        void drawContent(GuiGraphics guiGraphics, Font font, int x, int y);
    }

    /** 布局侧边枚举（保留用于兼容旧调用） **/
    public enum LayoutSide {
        LEFT, RIGHT
    }

    /** HUD元素数据记录类（timestamp 记录最近一次注册时间，用于超时清理） **/
    private record HUDElementData(HUDElement element, String id, UUID playerUuid, long timestamp) { }

    /** 单个元素的布局结果 **/
    private record RowLayout(HUDElementData data, double scale, int textWidth, int padH, int padV,
                             int accentWidth, int width, int height) { }

    /** 统一的状态元素缓存 **/
    private static final Map<String, HUDElementData> ELEMENT_CACHE = new ConcurrentHashMap<>();

    /** 智能排序：优先级高在前；同优先级剩余时间短的在前；最后按ID稳定排序 **/
    private static final Comparator<HUDElementData> SMART_ORDER = Comparator
            .comparingInt((HUDElementData d) -> d.element.getPriority()).reversed()
            .thenComparingLong(d -> d.element.getRemainingTicks())
            .thenComparing(HUDElementData::id);

    /**
     * 注册HUD元素
     *
     * @param id 元素ID
     * @param element HUD元素
     * @param playerUuid 玩家UUID
     * @param timestamp 时间戳（保留参数兼容，清理计时以最近一次注册时间为准）
     */
    public static void registerElement(String id, HUDElement element, UUID playerUuid, long timestamp) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !minecraft.player.getUUID().equals(playerUuid)) return;

        long now = minecraft.player.level().getGameTime();
        ELEMENT_CACHE.put(id, new HUDElementData(element, id, playerUuid, now));
    }

    /**
     * 注销HUD元素
     *
     * @param id 元素ID
     */
    public static void unregisterElement(String id) {
        ELEMENT_CACHE.remove(id);
    }

    /**
     * 清除所有HUD元素
     */
    public static void clearAllElements() {
        ELEMENT_CACHE.clear();
    }

    /**
     * 在游戏界面上渲染所有HUD元素
     *
     * @param event 渲染GUI事件
     */
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;

        cleanupExpiredElements(minecraft);
        renderStatusElements(event, minecraft);
    }

    /**
     * 渲染左下角状态列表：最多显示配置数量，列表整体贴齐锚点底边并向上堆叠
     */
    private static void renderStatusElements(RenderGuiEvent.Post event, Minecraft minecraft) {
        if (ELEMENT_CACHE.isEmpty()) return;

        List<HUDElementData> displayElements = new ArrayList<>();
        for (HUDElementData data : ELEMENT_CACHE.values()) {
            if (data.element.shouldDisplay()) {
                displayElements.add(data);
            }
        }
        if (displayElements.isEmpty()) return;

        displayElements.sort(SMART_ORDER);
        int maxCount = Math.max(1, TBZClientConfig.HUD_STATUS_MAX_COUNT.get());
        if (displayElements.size() > maxCount) {
            displayElements = displayElements.subList(0, maxCount);
        }

        Font font = minecraft.font;
        GuiGraphics guiGraphics = event.getGuiGraphics();

        // 计算每一行的尺寸
        List<RowLayout> rows = new ArrayList<>();
        int spacing = TBZClientConfig.HUD_STATUS_ROW_SPACING.get();
        int totalHeight = 0;
        for (HUDElementData data : displayElements) {
            HUDElement element = data.element;
            double scale = element.getScale();
            int textWidth = (int) (element.getTextWidth(font) * scale);
            int lineHeight = (int) (element.getLineHeight(font) * scale);
            int padH = Math.max(3, (int) (element.getPadding() * scale));
            int padV = Math.max(1, (int) (Math.max(2, element.getPadding() / 2.0) * scale));
            int accentWidth = Math.max(2, (int) (2.0 * scale));
            int width = accentWidth + padH * 2 + textWidth;
            int height = lineHeight + padV * 2;

            rows.add(new RowLayout(data, scale, textWidth, padH, padV, accentWidth, width, height));
            totalHeight += height;
        }
        totalHeight += spacing * Math.max(0, rows.size() - 1);

        int screenWidth = minecraft.getWindow().getGuiScaledWidth();
        int screenHeight = minecraft.getWindow().getGuiScaledHeight();
        int anchorX = (int) (screenWidth * TBZClientConfig.HUD_STATUS_ANCHOR_X.get());
        int anchorBottomY = (int) (screenHeight * TBZClientConfig.HUD_STATUS_ANCHOR_Y.get());

        // 底边对齐锚点，向上增长
        int currentY = anchorBottomY - totalHeight;

        for (RowLayout row : rows) {
            drawRow(guiGraphics, font, row, anchorX, currentY);
            currentY += row.height + spacing;
        }
    }

    /**
     * 绘制单条状态：左侧彩色竖条 + 半透明深色底板 + 带阴影文字
     */
    private static void drawRow(GuiGraphics guiGraphics, Font font, RowLayout row, int x, int y) {
        HUDElement element = row.data.element;
        int bgColor = element.getBackgroundColor();
        if ((bgColor >>> 24) == 0) {
            bgColor |= 0xFF000000;
        }
        int accentColor = element.getTextColor() | 0xFF000000;

        // 底板
        guiGraphics.fill(x, y, x + row.width, y + row.height, bgColor);
        // 左侧强调条
        guiGraphics.fill(x, y, x + row.accentWidth, y + row.height, accentColor);

        // 文本
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x + row.accentWidth + row.padH, y + row.padV, 0);
        guiGraphics.pose().scale((float) row.scale, (float) row.scale, 1.0f);
        element.drawContent(guiGraphics, font, 0, 0);
        guiGraphics.pose().popPose();
    }

    /**
     * 清理过期或不再显示的HUD元素
     */
    private static void cleanupExpiredElements(Minecraft minecraft) {
        long currentTime = minecraft.player != null ? minecraft.player.level().getGameTime() : 0;
        long timeoutTicks = TBZClientConfig.HUD_LAYOUT_TIMEOUT_SECONDS.get();

        ELEMENT_CACHE.entrySet().removeIf(entry -> {
            HUDElementData data = entry.getValue();
            return currentTime - data.timestamp > timeoutTicks || !data.element.shouldDisplay();
        });
    }
}
