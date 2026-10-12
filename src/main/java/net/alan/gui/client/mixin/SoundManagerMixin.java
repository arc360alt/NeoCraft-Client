package net.alan.gui.client.mixin;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.resources.sounds.SoundEventRegistration;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.Reader;
import java.util.Map;

@Mixin(SoundManager.class)
public abstract class SoundManagerMixin {

    @Shadow
    @Final
    private static Gson GSON;

    @Shadow
    @Final
    private static TypeToken<Map<String, SoundEventRegistration>> SOUND_EVENT_REGISTRATION_TYPE;

    @Unique
    private static final Identifier sirius$CUSTOM_SOUNDS_JSON =
            Identifier.fromNamespaceAndPath("minecraft", "alanht/sounds.json");

    @Unique
    private static final String sirius$SOUND_NAMESPACE = "sirius_ui";

    @Inject(method = "prepare(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)Lnet/minecraft/client/sounds/SoundManager$Preparations;", at = @At("TAIL"))
    private void sirius$injectCustomSounds(ResourceManager resourceManager, ProfilerFiller profiler,
                                            CallbackInfoReturnable<Object> cir) {
        Object preparations = cir.getReturnValue();
        SoundManagerPreparationsAccessor accessor = (SoundManagerPreparationsAccessor) preparations;

        try {
            for (Resource resource : resourceManager.getResourceStack(sirius$CUSTOM_SOUNDS_JSON)) {
                try (Reader reader = resource.openAsReader()) {
                    Map<String, SoundEventRegistration> map = GsonHelper.fromJson(GSON, reader, SOUND_EVENT_REGISTRATION_TYPE);
                    for (Map.Entry<String, SoundEventRegistration> entry : map.entrySet()) {
                        Identifier soundLocation =
                                Identifier.fromNamespaceAndPath(sirius$SOUND_NAMESPACE, entry.getKey());
                        accessor.sirius$invokeHandleRegistration(soundLocation, entry.getValue());
                    }
                }
            }
        } catch (Exception ignored) {
            // 忽略自定义音效加载错误
        }
    }
}