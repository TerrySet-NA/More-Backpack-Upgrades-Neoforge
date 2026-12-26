/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.client.gui;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeSettingsTab;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.Button;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.ButtonDefinition;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.ToggleButton;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.WidgetBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Dimension;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.GuiHelper;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.TranslationHelper;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.UV;
import net.p3pp3rf1y.sophisticatedcore.upgrades.xppump.AutomationDirection;
import net.p3pp3rf1y.sophisticatedcore.upgrades.xppump.XpPumpUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.xppump.XpPumpUpgradeTab;

import static net.p3pp3rf1y.sophisticatedcore.client.gui.controls.ButtonDefinitions.createToggleButtonDefinition;

public class DimensionalXpPumpUpgradeTab extends UpgradeSettingsTab<XpPumpUpgradeContainer> {

    private static final ButtonDefinition.Toggle<AutomationDirection> DIRECTION = createToggleButtonDefinition(Map.of(
            AutomationDirection.INPUT,
            GuiHelper.getButtonStateData(new UV(144, 0), TranslationHelper.INSTANCE.translUpgradeButton("xp_pump_input"), Dimension.SQUARE_16, new Position(1, 1)),
            AutomationDirection.OUTPUT,
            GuiHelper.getButtonStateData(new UV(128, 16), TranslationHelper.INSTANCE.translUpgradeButton("xp_pump_output"), Dimension.SQUARE_16, new Position(1, 1)),
            AutomationDirection.KEEP,
            GuiHelper.getButtonStateData(new UV(96, 96), TranslationHelper.INSTANCE.translUpgradeButton("xp_pump_keep"), Dimension.SQUARE_16, new Position(1, 1)),
            AutomationDirection.OFF,
            GuiHelper.getButtonStateData(new UV(240, 0), TranslationHelper.INSTANCE.translUpgradeButton("xp_pump_off"), Dimension.SQUARE_16, new Position(1, 1))
    ));

    private static final ButtonDefinition.Toggle<Boolean> MEND_ITEMS = createToggleButtonDefinition(Map.of(
            true,
            GuiHelper.getButtonStateData(new UV(144, 32), TranslationHelper.INSTANCE.translUpgradeButton("mend_items"), Dimension.SQUARE_16, new Position(1, 1)),
            false,
            GuiHelper.getButtonStateData(new UV(160, 32), TranslationHelper.INSTANCE.translUpgradeButton("do_not_mend_items"), Dimension.SQUARE_16, new Position(1, 1))
    ));

    private final Button takeButton;
    private final Button storeButton;

    public DimensionalXpPumpUpgradeTab(XpPumpUpgradeContainer upgradeContainer, Position position, StorageScreenBase<?> screen) {
        super(upgradeContainer, position, screen,
                Component.translatable("gui.mobackup.upgrade.network_xp_pump"),
                Component.translatable("gui.mobackup.upgrade.network_xp_pump.tooltip"));

        boolean isMendingTurnedOn = Boolean.TRUE.equals(Config.SERVER.xpPumpUpgrade.mendingOn.get());
        int currentYOffset = 24;

        // 第一排：自動化方向 (x + 3) | 目標等級選擇器 (x + 21, 寬 54)
        addHideableChild(new ToggleButton<>(new Position(x + 3, y + currentYOffset), DIRECTION,
                button -> getContainer().setDirection(getContainer().getDirection().next()), () -> getContainer().getDirection()));
        addHideableChild(new LevelSelector(new Position(x + 21, y + currentYOffset), () -> String.valueOf(upgradeContainer.getLevel()),
                delta -> upgradeContainer.setLevel(upgradeContainer.getLevel() + (delta > 0 ? 1 : -1))));
        currentYOffset += 20;

        // 第二排：經驗修補（若開啟）| 優先級 | 一鍵儲罐→RS | 一鍵RS→儲罐
        if (isMendingTurnedOn) {
            addHideableChild(new ToggleButton<>(new Position(x + 3, y + currentYOffset), MEND_ITEMS,
                    button -> upgradeContainer.setMendItems(!upgradeContainer.shouldMendItems()), upgradeContainer::shouldMendItems));
            addHideableChild(ModGuiControls.createPriorityButton(new Position(x + 21, y + currentYOffset), getContainer()));
            addHideableChild(ModGuiControls.createQuickXpDepositButton(new Position(x + 39, y + currentYOffset), getContainer()));
            addHideableChild(ModGuiControls.createQuickXpRestockButton(new Position(x + 57, y + currentYOffset), getContainer()));
        } else {
            addHideableChild(ModGuiControls.createPriorityButton(new Position(x + 3, y + currentYOffset), getContainer()));
            addHideableChild(ModGuiControls.createQuickXpDepositButton(new Position(x + 21, y + currentYOffset), getContainer()));
            addHideableChild(ModGuiControls.createQuickXpRestockButton(new Position(x + 39, y + currentYOffset), getContainer()));
        }
        currentYOffset += 20;

        // 第三排：手動 取出全部 | 取出等級 | 存入等級 | 存入全部
        addHideableChild(new Button(new Position(x + 3, y + currentYOffset), XpPumpUpgradeTab.TAKE_ALL, button -> upgradeContainer.takeAllExperience()));
        takeButton = new Button(new Position(x + 21, y + currentYOffset), XpPumpUpgradeTab.TAKE, button -> upgradeContainer.takeLevels()) {
            @Override
            public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
                upgradeContainer.setLevelsToTake(upgradeContainer.getLevelsToTake() + (scrollY > 0 ? 1 : -1));
                setTakeTooltip();
                return true;
            }
        };
        setTakeTooltip();
        addHideableChild(takeButton);

        storeButton = new Button(new Position(x + 39, y + currentYOffset), XpPumpUpgradeTab.STORE, button -> upgradeContainer.storeLevels()) {
            @Override
            public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
                upgradeContainer.setLevelsToStore(upgradeContainer.getLevelsToStore() + (scrollY > 0 ? 1 : -1));
                setStoreTooltip();
                return true;
            }
        };
        setStoreTooltip();
        addHideableChild(storeButton);
        addHideableChild(new Button(new Position(x + 57, y + currentYOffset), XpPumpUpgradeTab.STORE_ALL, button -> upgradeContainer.storeAllExperience()));
    }

    private void setStoreTooltip() {
        storeButton.setTooltip(List.of(
                Component.translatable(TranslationHelper.INSTANCE.translUpgradeButton("store_levels"),
                        Component.literal(String.valueOf(getContainer().getLevelsToStore())).withStyle(ChatFormatting.RED)),
                Component.translatable(TranslationHelper.INSTANCE.translUpgradeButton("store_levels.controls")).withStyle(ChatFormatting.ITALIC,
                        ChatFormatting.DARK_GRAY)));
    }

    private void setTakeTooltip() {
        takeButton.setTooltip(List.of(
                Component.translatable(TranslationHelper.INSTANCE.translUpgradeButton("take_levels"),
                        Component.literal(String.valueOf(getContainer().getLevelsToTake())).withStyle(ChatFormatting.GREEN)),
                Component.translatable(TranslationHelper.INSTANCE.translUpgradeButton("take_levels.controls")).withStyle(ChatFormatting.ITALIC,
                        ChatFormatting.DARK_GRAY)));
    }

    @Override
    protected void moveSlotsToTab() {
        // noop
    }

    private static class LevelSelector extends WidgetBase {
        private final Supplier<String> getText;
        private final DoubleConsumer onScroll;

        private static final List<Component> TOOLTIP = List.of(
                Component.translatable(TranslationHelper.INSTANCE.translUpgradeControl("xp_level_select.tooltip")),
                Component.translatable(TranslationHelper.INSTANCE.translUpgradeControl("xp_level_select.tooltip.controls")).withStyle(ChatFormatting.ITALIC,
                        ChatFormatting.DARK_GRAY));

        protected LevelSelector(Position position, Supplier<String> getText, DoubleConsumer onScroll) {
            super(position, new Dimension(54, 18));
            this.getText = getText;
            this.onScroll = onScroll;
        }

        @Override
        protected void renderBg(GuiGraphics guiGraphics, Minecraft minecraft, int mouseX, int mouseY) {
            GuiHelper.renderControlBackground(guiGraphics, x, y, 54, 18);
        }

        @Override
        protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
            String text = getText.get();
            Component fullText = Component
                    .translatable(TranslationHelper.INSTANCE.translUpgradeControl("xp_level_select"), Component.literal(text).withStyle(ChatFormatting.WHITE))
                    .withStyle(ChatFormatting.GRAY);
            int xOffset = (getWidth() - minecraft.font.width(fullText)) / 2;
            int yOffset = (int) Math.ceil((getHeight() - minecraft.font.lineHeight) / 2d);
            guiGraphics.drawString(minecraft.font, fullText, x + xOffset, y + yOffset, DyeColor.BLACK.getTextColor(), false);
        }

        @Override
        public void renderTooltip(Screen screen, GuiGraphics guiGraphics, int mouseX, int mouseY) {
            super.renderTooltip(screen, guiGraphics, mouseX, mouseY);
            if (isMouseOver(mouseX, mouseY)) {
                guiGraphics.renderTooltip(minecraft.font, TOOLTIP, Optional.empty(), mouseX, mouseY);
            }
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
            onScroll.accept(scrollY);
            return true;
        }

        @Override
        public void updateNarration(NarrationElementOutput narrationElementOutput) {
            // noop
        }
    }
}