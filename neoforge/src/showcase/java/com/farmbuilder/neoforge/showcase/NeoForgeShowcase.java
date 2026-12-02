package com.farmbuilder.neoforge.showcase;

import com.farmbuilder.showcase.ShowcaseDriver;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Escaparate en NeoForge: solo engancha el {@link ShowcaseDriver} común al final de cada tick del cliente. */
@Mod(value = "farmbuilder_showcase", dist = Dist.CLIENT)
public class NeoForgeShowcase {
    public NeoForgeShowcase() {
        ShowcaseDriver driver = new ShowcaseDriver();
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> driver.tick(Minecraft.getInstance()));
    }
}
