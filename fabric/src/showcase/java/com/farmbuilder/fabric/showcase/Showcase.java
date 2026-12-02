package com.farmbuilder.fabric.showcase;

import com.farmbuilder.showcase.ShowcaseDriver;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Escaparate en Fabric: solo engancha el {@link ShowcaseDriver} común al final de cada tick del cliente. */
public class Showcase implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ShowcaseDriver driver = new ShowcaseDriver();
        ClientTickEvents.END_CLIENT_TICK.register(driver::tick);
    }
}
