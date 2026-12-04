package com.natamus.collective.functions;

import com.example.crystalpvp.mixin.OptionInstanceAccessor;
import net.minecraft.client.Options;

/**
 * Minimal in-mod replacement for the one Collective class Full Brightness Toggle needs, so the
 * mod behaves the same without shipping the whole Collective library.
 *
 * <p>The reference mod writes {@code options.gamma.value} directly instead of calling
 * {@code OptionInstance.set()}: gamma's value set rejects anything outside 0..1, so the vanilla
 * setter silently keeps the brightness at 1.0 and fullbright never happens. The direct write is
 * what makes the reference mod work, so this helper does exactly that through a mixin accessor.
 */
public final class GameSettingsFunctions {
    private GameSettingsFunctions() {}

    public static void setGamma(Options options, double gamma) {
        ((OptionInstanceAccessor) (Object) options.gamma()).crystalpvp$setValue(gamma);
    }

    public static double getGamma(Options options) {
        return options.gamma().get();
    }
}
