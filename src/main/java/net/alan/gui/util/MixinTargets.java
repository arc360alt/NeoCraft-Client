package net.alan.gui.util;

/**
 * Method descriptors used in mixin injection points that changed between versions.
 * Annotation values must be constants, so these are switched by Stonecutter.
 */
public final class MixinTargets {
    private MixinTargets() {}

    //? if >=26.3 {
    /*private static final String PIPELINE = "Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;";
    *///?} else {
    private static final String PIPELINE = "Lcom/mojang/blaze3d/pipeline/RenderPipeline;";
    //?}

    /** Draws the outline around the targeted block (renamed and re-parameterised in 26.2). */
    //? if >=26.2 {
    /*public static final String HIT_OUTLINE = "submitHitOutline";
    *///?} else {
    public static final String HIT_OUTLINE = "renderHitOutline";
    //?}

    public static final String BLIT_TEXTURE = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit("
            + PIPELINE + "Lnet/minecraft/resources/Identifier;IIFFIIII)V";
    /** GuiGraphicsExtractor#blitSprite(pipeline, sprite, x, y, w, h) and the coloured overload it calls. */
    public static final String BLIT_SPRITE_METHOD = "blitSprite(" + PIPELINE + "Lnet/minecraft/resources/Identifier;IIII)V";
    public static final String BLIT_SPRITE_TINTED = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite("
            + PIPELINE + "Lnet/minecraft/resources/Identifier;IIIII)V";
    public static final String BLIT_SPRITE_REGION = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite("
            + PIPELINE + "Lnet/minecraft/resources/Identifier;IIIIIIII)V";
}
