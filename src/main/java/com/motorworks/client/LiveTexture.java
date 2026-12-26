package com.motorworks.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/** A picture the mod keeps drawing into: the map, the backup camera. */
final class LiveTexture {
    private final NativeImage pixels;
    private final TextureResources texture;

    LiveTexture(Identifier id, int w, int h) {
        pixels = new NativeImage(w, h, true);
        texture = TextureResources.from2dImage(id::toString, pixels);
        Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(texture));
    }

    NativeImage getPixels() {
        return pixels;
    }

    void upload() {
        pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture.texture());
    }
}
