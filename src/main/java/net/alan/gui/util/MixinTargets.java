package net.alan.gui.util;

/**
 * Method descriptors used in mixin injection points that changed between versions.
 * Annotation values must be constants, so these are switched by Stonecutter.
 */
public final class MixinTargets {
    private MixinTargets() {}

    //? if >=26.4 {
    /*private static final String PIPELINE = "Lnet/minecraft/client/gui/GuiPipeline;";
    *///?} else if >=26.3 {
    /*private static final String PIPELINE = "Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;";
    *///?} else {
    private static final String PIPELINE = "Lcom/mojang/blaze3d/pipeline/RenderPipeline;";
    //?}

    /** Arguments of Screen#extractRenderState / #extractBackground (mouse and tick moved into the graphics in 26.4). */
    //? if >=26.4 {
    /*public static final String EXTRACT_ARGS = "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V";
    public static final String DEFERRED_ARGS = "()V";
    *///?} else {
    public static final String EXTRACT_ARGS = "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V";
    public static final String DEFERRED_ARGS = "(IIF)V";
    //?}

    /** DebugScreenEntryList#isCurrentlyEnabled (entries are keyed by ResourceKey since 26.4). */
    //? if >=26.4 {
    /*public static final String DEBUG_ENTRY_ENABLED = "Lnet/minecraft/client/gui/components/debug/DebugScreenEntryList;isCurrentlyEnabled(Lnet/minecraft/resources/ResourceKey;)Z";
    *///?} else {
    public static final String DEBUG_ENTRY_ENABLED = "Lnet/minecraft/client/gui/components/debug/DebugScreenEntryList;isCurrentlyEnabled(Lnet/minecraft/resources/Identifier;)Z";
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
