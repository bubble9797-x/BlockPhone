package dev.blockphone;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class Wire {
    public record Request(Data.Action action) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Phones.id("request_v1"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC = StreamCodec.of(
            (buf,p) -> {
                buf.writeUtf(p.action.op(),20);
                buf.writeUtf(p.action.target(),36);
                buf.writeUtf(p.action.body(),640);
            },
            buf -> new Request(new Data.Action(buf.readUtf(20),buf.readUtf(36),buf.readUtf(640))));
        public Type<Request> type() { return TYPE; }
    }
    public record Reply(String json) implements CustomPacketPayload {
        public static final Type<Reply> TYPE = new Type<>(Phones.id("reply_v1"));
        public static final int LIMIT = 220000;
        public static final StreamCodec<RegistryFriendlyByteBuf,Reply> CODEC = StreamCodec.of(
            (buf,p) -> buf.writeUtf(p.json,LIMIT), buf -> new Reply(buf.readUtf(LIMIT)));
        public Type<Reply> type() { return TYPE; }
    }
}
