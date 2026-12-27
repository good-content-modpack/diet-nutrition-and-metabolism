package com.goodcontent.nutritionandmetabolism.network;

import com.goodcontent.nutritionandmetabolism.client.ClientMetabolicState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** Read-only presentation of five native tracker values, not a second authoritative balance. */
public record MetabolicSyncPacket(
        float proteins, float fruits, float grains, float vegetables, float dairy,
        float sugar, float spice, float alcohol,
        float ordinary, float prepared, float feast, int flags, int workSequence,
        int proteinSeconds, int fruitSeconds, int grainSeconds, int vegetableSeconds, int dairySeconds
) {
    public static final MetabolicSyncPacket EMPTY = new MetabolicSyncPacket(
            0, 0, 0, 0, 0, 0, 0, 0, .2f, .4f, .8f, 0, 0, -1, -1, -1, -1, -1);

    public static void encode(MetabolicSyncPacket packet, FriendlyByteBuf buffer) {
        buffer.writeFloat(packet.proteins); buffer.writeFloat(packet.fruits); buffer.writeFloat(packet.grains);
        buffer.writeFloat(packet.vegetables); buffer.writeFloat(packet.dairy);
        buffer.writeFloat(packet.sugar); buffer.writeFloat(packet.spice); buffer.writeFloat(packet.alcohol);
        buffer.writeFloat(packet.ordinary); buffer.writeFloat(packet.prepared); buffer.writeFloat(packet.feast);
        buffer.writeVarInt(packet.flags); buffer.writeVarInt(packet.workSequence);
        buffer.writeVarInt(packet.proteinSeconds); buffer.writeVarInt(packet.fruitSeconds);
        buffer.writeVarInt(packet.grainSeconds); buffer.writeVarInt(packet.vegetableSeconds);
        buffer.writeVarInt(packet.dairySeconds);
    }

    public static MetabolicSyncPacket decode(FriendlyByteBuf buffer) {
        return new MetabolicSyncPacket(buffer.readFloat(), buffer.readFloat(), buffer.readFloat(),
                buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat(),
                buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat(),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(MetabolicSyncPacket packet, Supplier<NetworkEvent.Context> contexts) {
        NetworkEvent.Context context = contexts.get();
        context.setPacketHandled(true);
        if (context.getDirection() != NetworkDirection.PLAY_TO_CLIENT) return;
        context.enqueueWork(() -> ClientMetabolicState.accept(packet));
    }

    public float nutrient(int index) { return new float[]{proteins, fruits, grains, vegetables, dairy}[index]; }
    public int nutrientSeconds(int index) { return new int[]{proteinSeconds, fruitSeconds, grainSeconds, vegetableSeconds, dairySeconds}[index]; }
}
