package dev.donutstream.mixin;

import dev.donutstream.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.TextVisitFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(TextVisitFactory.class)
public class TextVisitFactoryMixin {
    @ModifyVariable(
        method = "visitFormatted(Ljava/lang/String;ILnet/minecraft/text/Style;Lnet/minecraft/text/Style;Lnet/minecraft/text/CharacterVisitor;)Z",
        at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static String donutstream$hideName(String text) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Config.on("name") || client == null || client.getSession() == null) return text;
        String me = client.getSession().getUsername();
        return text.contains(me) ? text.replace(me, Config.fakeName) : text;
    }
}
