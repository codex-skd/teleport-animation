package com.skd.teleport_animation;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class ClientModEvents {
    private ClientModEvents() {
    }

    public static void initialize(BusGroup modBusGroup) {
        FMLClientSetupEvent.getBus(modBusGroup).addListener(ClientModEvents::onClientSetup);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (client.options != null) {
            client.options.setCameraType(CameraType.FIRST_PERSON);
        }
        if (client.gui != null && client.gui.hud.isHidden()) {
            client.gui.hud.toggle();
        }
        TeleportClient.initializeClient();
        TickEvent.ClientTickEvent.Post.BUS.addListener(post -> TeleportClient.tick(Minecraft.getInstance()));
        RegisterClientCommandsEvent.BUS.addListener(e -> TeleportClient.registerClientCommands(e.getDispatcher()));
    }
}