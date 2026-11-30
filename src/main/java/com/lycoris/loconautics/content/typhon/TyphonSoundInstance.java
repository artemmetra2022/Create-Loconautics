package com.lycoris.loconautics.content.typhon;

import com.lycoris.loconautics.registry.LoconauticsSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.lang.ref.WeakReference;

@OnlyIn(Dist.CLIENT)
public class TyphonSoundInstance extends AbstractTickableSoundInstance {

    private final WeakReference<TyphonBlockEntity> typhon;

    public TyphonSoundInstance(TyphonBlockEntity typhon) {
        super(LoconauticsSounds.TYPHON.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.typhon = new WeakReference<>(typhon);
        this.looping = true;
        this.delay = 0;
        this.volume = 1.0f;
        this.pitch = 1.0f;
        place(typhon);
    }

    @Override
    public void tick() {
        TyphonBlockEntity current = typhon.get();
        if (current == null || current.isRemoved() || !current.isSounding()) {
            stop();
            return;
        }
        place(current);
    }

    private void place(TyphonBlockEntity current) {
        Vec3 at = current.soundPosition();
        this.x = at.x;
        this.y = at.y;
        this.z = at.z;
    }
}
