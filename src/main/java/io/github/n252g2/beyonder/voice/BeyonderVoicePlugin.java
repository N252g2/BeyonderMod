package io.github.n252g2.beyonder.voice;

import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.ClientReceiveSoundEvent;
import de.maxhenkel.voicechat.api.events.ClientSoundEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;

/**
 * Simple Voice Chat finds this by its annotation when it's installed (the pack ships it) and tells it
 * about the voices it plays and the microphone it sends, so characters' mouths move as people talk.
 * Never loaded without Simple Voice Chat; touches nothing but {@link VoiceLevels}.
 */
@ForgeVoicechatPlugin
public final class BeyonderVoicePlugin implements VoicechatPlugin {
    @Override
    public String getPluginId() {
        return "beyonder";
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(ClientReceiveSoundEvent.EntitySound.class, e -> VoiceLevels.heard(e.getId(), e.getRawAudio()));
        registration.registerEvent(ClientReceiveSoundEvent.LocationalSound.class, e -> VoiceLevels.heard(e.getId(), e.getRawAudio()));
        registration.registerEvent(ClientReceiveSoundEvent.StaticSound.class, e -> VoiceLevels.heard(e.getId(), e.getRawAudio()));
        registration.registerEvent(ClientSoundEvent.class, e -> VoiceLevels.heard(VoiceLevels.SELF, e.getRawAudio()));
    }
}
