package com.minepets;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
public record ReleaseParrotPayload() implements CustomPacketPayload {
    public static final Type<ReleaseParrotPayload> TYPE=new Type<>(Identifier.fromNamespaceAndPath(Main.ID,"release_parrot"));
    public static final ReleaseParrotPayload INSTANCE=new ReleaseParrotPayload();
    public static final StreamCodec<RegistryFriendlyByteBuf,ReleaseParrotPayload> CODEC=StreamCodec.unit(INSTANCE);
    @Override public Type<ReleaseParrotPayload> type(){return TYPE;}
}
