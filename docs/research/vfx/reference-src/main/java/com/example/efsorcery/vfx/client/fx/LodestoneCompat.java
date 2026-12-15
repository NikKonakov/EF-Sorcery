package com.example.efsorcery.vfx.client.fx;

/** Only touched when the Lodestone mod is loaded; keeps Lodestone classes out of Vfx itself. */
final class LodestoneCompat {
    private LodestoneCompat() {}

    static VfxBackend create() {
        return new LodestoneVfxBackend();
    }
}
