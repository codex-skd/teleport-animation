package com.skd.teleport_animation;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.event.TickEvent;

public final class ClientModEvents {
    private ClientModEvents() {
    }

    public static void onClientSetup() {
        Minecraft client = Minecraft.getInstance();
        if (client.options != null) {
            client.options.setCameraType(CameraType.FIRST_PERSON);
        }
        if (client.gui != null && client.gui.hud.isHidden()) {
            client.gui.hud.toggle();
        }
        TeleportClient.initializeClient();
        TickEvent.ClientTickEvent.Post.BUS.addListener(ClientModEvents::onClientTick);
        RegisterClientCommandsEvent.BUS.addListener(ClientModEvents::onRegisterClientCommands);
    }

    private static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        TeleportClient.tick(Minecraft.getInstance());
    }

    private static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        TeleportClient.registerClientCommands((CommandDispatcher<CommandSourceStack>) event.getDispatcher());
    }
}
