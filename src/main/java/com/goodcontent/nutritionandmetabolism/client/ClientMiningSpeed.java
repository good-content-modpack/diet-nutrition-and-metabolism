package com.goodcontent.nutritionandmetabolism.client;

import com.goodcontent.nutritionandmetabolism.SystemicSalienceMod;
import com.goodcontent.nutritionandmetabolism.presentation.PresentationFlags;
import com.goodcontent.nutritionandmetabolism.runtime.MiningSpeed;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SystemicSalienceMod.MOD_ID, value = Dist.CLIENT)
public final class ClientMiningSpeed {
    private ClientMiningSpeed() {}

    @SubscribeEvent public static void predict(PlayerEvent.BreakSpeed event) {
        var player = Minecraft.getInstance().player;
        if (player == null || event.getEntity() != player || !ClientMetabolicState.isReady()) return;
        var stats = ClientMetabolicState.snapshot();
        event.setNewSpeed(MiningSpeed.apply(event.getNewSpeed(), player.hasCorrectToolForDrops(event.getState()),
                stats.proteins(), stats.sugar(), stats.spice(), stats.alcohol(),
                PresentationFlags.has(stats.flags(), PresentationFlags.CONTROL_BLACKOUT)));
    }
}
