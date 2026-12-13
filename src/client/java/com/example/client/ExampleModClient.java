package com.example.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import org.lwjgl.glfw.GLFW;

public class ExampleModClient implements ClientModInitializer {

    public static boolean fullbrightEnabled = false;
    public static boolean mobAuraEnabled = false;
    public static boolean zoomToggleEnabled = false;

    private static int savedFov = 70;
    private static boolean wasZooming = false;

    private static KeyMapping openMenuKey;
    private static KeyMapping zoomHoldKey;

    @Override
    public void onInitializeClient() {
        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "Открыть меню помощника",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyMapping.Category.MISC
        ));

        zoomHoldKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "Быстрый Zoom (удерживать)",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_C,
                KeyMapping.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;

            while (openMenuKey.consumeClick()) {
                client.setScreen(new HelperMenuScreen());
            }

            if (fullbrightEnabled) {
                client.player.addEffect(
                        new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false, false)
                );
            }

            boolean zoomingNow = zoomHoldKey.isDown() || zoomToggleEnabled;
            if (zoomingNow && !wasZooming) {
                savedFov = client.options.fov().get();
                client.options.fov().set(30);
                wasZooming = true;
            } else if (!zoomingNow && wasZooming) {
                client.options.fov().set(savedFov);
                wasZooming = false;
            }

            if (mobAuraEnabled && client.gameMode != null) {
                if (client.player.getAttackStrengthScale(0.5f) >= 1.0f) {
                    Monster closestMob = null;
                    double closestDistance = 3.8;

                    for (Entity entity : client.level.entitiesForRendering()) {
                        if (entity instanceof Monster mob && mob.isAlive()) {
                            double dist = client.player.distanceTo(mob);
                            if (dist <= closestDistance) {
                                closestDistance = dist;
                                closestMob = mob;
                            }
                        }
                    }

                    if (closestMob != null) {
                        client.gameMode.attack(client.player, closestMob);
                        client.player.swing(InteractionHand.MAIN_HAND);
                    }
                }
            }
        });
    }

    public static class HelperMenuScreen extends Screen {
        public HelperMenuScreen() {
            super(Component.literal("§a§lМеню помощника"));
        }

        @Override
        protected void init() {
            int centerX = this.width / 2 - 100;
            int startY = this.height / 2 - 45;

            this.addRenderableWidget(Button.builder(getFullbrightText(), button -> {
                fullbrightEnabled = !fullbrightEnabled;
                if (!fullbrightEnabled && Minecraft.getInstance().player != null) {
                    Minecraft.getInstance().player.removeEffect(MobEffects.NIGHT_VISION);
                }
                button.setMessage(getFullbrightText());
            }).bounds(centerX, startY, 200, 20).build());

            this.addRenderableWidget(Button.builder(getZoomText(), button -> {
                zoomToggleEnabled = !zoomToggleEnabled;
                button.setMessage(getZoomText());
            }).bounds(centerX, startY + 26, 200, 20).build());

            this.addRenderableWidget(Button.builder(getMobAuraText(), button -> {
                mobAuraEnabled = !mobAuraEnabled;
                button.setMessage(getMobAuraText());
            }).bounds(centerX, startY + 52, 200, 20).build());

            this.addRenderableWidget(Button.builder(Component.literal("Закрыть меню"), button -> {
                this.onClose();
            }).bounds(centerX, startY + 86, 200, 20).build());
        }

        private Component getFullbrightText() {
            return Component.literal("Fullbright (Свет): " + (fullbrightEnabled ? "§aВКЛ" : "§cВЫКЛ"));
        }

        private Component getZoomText() {
            return Component.literal("Постоянный Zoom: " + (zoomToggleEnabled ? "§aВКЛ" : "§cВЫКЛ"));
        }

        private Component getMobAuraText() {
            return Component.literal("Mob Aura (Только мобы): " + (mobAuraEnabled ? "§aВКЛ" : "§cВЫКЛ"));
        }

        @Override
        public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
            super.render(context, mouseX, mouseY, delta);
            context.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 70, 0xFFFFFF);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
