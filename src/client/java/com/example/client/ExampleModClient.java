package com.example.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

public class ExampleModClient implements ClientModInitializer {

    public static boolean fullbrightEnabled = false;
    public static boolean mobAuraEnabled = false;
    public static boolean zoomToggleEnabled = false;

    private static int savedFov = 70;
    private static boolean wasZooming = false;

    private static KeyBinding openMenuKey;
    private static KeyBinding zoomHoldKey;

    @Override
    public void onInitializeClient() {
        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Открыть меню помощника",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "Мой Мод-Помощник"
        ));

        zoomHoldKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Быстрый Zoom (удерживать)",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_C,
                "Мой Мод-Помощник"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) return;

            while (openMenuKey.wasPressed()) {
                client.setScreen(new HelperMenuScreen());
            }

            if (fullbrightEnabled) {
                client.player.addStatusEffect(
                        new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false)
                );
            }

            boolean zoomingNow = zoomHoldKey.isPressed() || zoomToggleEnabled;
            if (zoomingNow && !wasZooming) {
                savedFov = client.options.getFov().getValue();
                client.options.getFov().setValue(30);
                wasZooming = true;
            } else if (!zoomingNow && wasZooming) {
                client.options.getFov().setValue(savedFov);
                wasZooming = false;
            }

            if (mobAuraEnabled && client.interactionManager != null) {
                if (client.player.getAttackCooldownProgress(0.5f) >= 1.0f) {
                    HostileEntity closestMob = null;
                    double closestDistance = 3.8;

                    for (Entity entity : client.world.getEntities()) {
                        if (entity instanceof HostileEntity mob && mob.isAlive()) {
                            double dist = client.player.distanceTo(mob);
                            if (dist <= closestDistance) {
                                closestDistance = dist;
                                closestMob = mob;
                            }
                        }
                    }

                    if (closestMob != null) {
                        client.interactionManager.attackEntity(client.player, closestMob);
                        client.player.swingHand(Hand.MAIN_HAND);
                    }
                }
            }
        });
    }

    public static class HelperMenuScreen extends Screen {
        public HelperMenuScreen() {
            super(Text.literal("§a§lМеню помощника"));
        }

        @Override
        protected void init() {
            int centerX = this.width / 2 - 100;
            int startY = this.height / 2 - 45;

            this.addDrawableChild(ButtonWidget.builder(getFullbrightText(), button -> {
                fullbrightEnabled = !fullbrightEnabled;
                if (!fullbrightEnabled && MinecraftClient.getInstance().player != null) {
                    MinecraftClient.getInstance().player.removeStatusEffect(StatusEffects.NIGHT_VISION);
                }
                button.setMessage(getFullbrightText());
            }).dimensions(centerX, startY, 200, 20).build());

            this.addDrawableChild(ButtonWidget.builder(getZoomText(), button -> {
                zoomToggleEnabled = !zoomToggleEnabled;
                button.setMessage(getZoomText());
            }).dimensions(centerX, startY + 26, 200, 20).build());

            this.addDrawableChild(ButtonWidget.builder(getMobAuraText(), button -> {
                mobAuraEnabled = !mobAuraEnabled;
                button.setMessage(getMobAuraText());
            }).dimensions(centerX, startY + 52, 200, 20).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть меню"), button -> {
                this.close();
            }).dimensions(centerX, startY + 86, 200, 20).build());
        }

        private Text getFullbrightText() {
            return Text.literal("Fullbright (Свет): " + (fullbrightEnabled ? "§aВКЛ" : "§cВЫКЛ"));
        }

        private Text getZoomText() {
            return Text.literal("Постоянный Zoom: " + (zoomToggleEnabled ? "§aВКЛ" : "§cВЫКЛ"));
        }

        private Text getMobAuraText() {
            return Text.literal("Mob Aura (Только мобы): " + (mobAuraEnabled ? "§aВКЛ" : "§cВЫКЛ"));
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            super.render(context, mouseY, mouseY, delta);
            context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 2 - 70, 0xFFFFFF);
        }

        @Override
        public boolean shouldPause() {
            return false;
        }
    }
}
