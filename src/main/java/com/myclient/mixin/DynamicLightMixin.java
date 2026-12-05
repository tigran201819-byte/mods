package com.myclient.mixin;

import com.myclient.DynamicLightHelper;
import com.myclient.ModConfig;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockRenderView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldRenderer.class)
public class DynamicLightMixin {
    @Inject(
        method = "getLightmapCoordinates(Lnet/minecraft/world/BlockRenderView;Lnet/minecraft/block/BlockState;Lnet/minecraft/util/math/BlockPos;)I",
        at = @At("RETURN"),
        cancellable = true
    )
    private static void onGetLightmap(BlockRenderView world, BlockState state, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        try {
            if (ModConfig.INSTANCE.fullbright) {
                cir.setReturnValue(LightmapTextureManager.pack(15, 15));
                return;
            }
            if (!ModConfig.INSTANCE.dynamicLights) return;

            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc == null) return;
            ClientPlayerEntity player = mc.player;
            if (player == null) return;

            int heldLight = DynamicLightHelper.getHeldLightLevel(player);
            if (heldLight <= 0) return;

            double dist = Math.sqrt(pos.getSquaredDistance(player.getX(), player.getEyeY(), player.getZ()));
            int dynLight = heldLight - (int) dist;
            if (dynLight <= 0) return;

            int vanilla = cir.getReturnValue();
            int blockLight = Math.max(LightmapTextureManager.getBlockLightCoordinates(vanilla), dynLight);
            int skyLight = LightmapTextureManager.getSkyLightCoordinates(vanilla);
            cir.setReturnValue(LightmapTextureManager.pack(blockLight, skyLight));
        } catch (Exception ignored) {
        }
    }
}
