package com.goodcontent.nutritionandmetabolism.network;

import com.goodcontent.nutritionandmetabolism.SystemicSalienceMod;
import com.goodcontent.nutritionandmetabolism.metabolism.MetabolicState;
import com.goodcontent.nutritionandmetabolism.nutrition.NutritionSnapshot;
import com.goodcontent.nutritionandmetabolism.presentation.PresentationSnapshot;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.Optional;

public final class SalienceNetwork {
    private static final String PROTOCOL = "9";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SystemicSalienceMod.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    private SalienceNetwork() {}

    public static void init() {
        CHANNEL.registerMessage(0, MetabolicSyncPacket.class,
                MetabolicSyncPacket::encode, MetabolicSyncPacket::decode, MetabolicSyncPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sync(ServerPlayer player, NutritionSnapshot nutrition, MetabolicState state) {
        PresentationSnapshot presentation = PresentationSnapshot.create(player, nutrition, state);
        int[] seconds = presentation.nutrientSeconds();
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new MetabolicSyncPacket(
                nutrition.proteins(), nutrition.fruits(), nutrition.grains(), nutrition.vegetables(), nutrition.dairy(),
                nutrition.sugar(), nutrition.spice(), nutrition.alcohol(),
                presentation.ordinary(), presentation.prepared(), presentation.feast(), presentation.flags(), presentation.workSequence(),
                seconds[0], seconds[1], seconds[2], seconds[3], seconds[4]
        ));
    }

}
