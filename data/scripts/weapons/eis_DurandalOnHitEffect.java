package data.scripts.weapons;

import com.fs.starfarer.api.campaign.AsteroidAPI;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.MissileAPI;
import com.fs.starfarer.api.combat.OnHitEffectPlugin;
import com.fs.starfarer.api.combat.listeners.ApplyDamageResultAPI;
import org.dark.shaders.distortion.DistortionShader;
import org.dark.shaders.distortion.RippleDistortion;
import org.lwjgl.util.vector.Vector2f;

// Distortion ripple where a DURANDAL shot hits, with the values of Diable Avionics' Uhlan Siege Laser muzzle ripple
// except a smaller size (35, the Uhlan's is 50)
// (turret, non-hidden slot): Diableavionics_uhlanFire -> Diableavionics_graphicLibEffects.CustomRippleDistortion(
// muzzle, shipVel, 50, 2, false, 0, 360, 0, 0.1f, 0.15f, 0.25f, 0.5f, 0f). Stays at the hit point. Like the Uhlan's own
// hit effect, missiles and asteroids get none (the shot passes through missiles).
public class eis_DurandalOnHitEffect implements OnHitEffectPlugin {

    private static final float RIPPLE_SIZE = 60f; // the Uhlan uses 50
    private static final float RIPPLE_INTENSITY = 3f;
    private static final float RIPPLE_FADE_IN = 0.05f;
    private static final float RIPPLE_LAST = 0.25f;
    private static final float RIPPLE_FADE_OUT = 0.15f;
    private static final float RIPPLE_GROWTH = 0.5f;

    @Override
    public void onHit(DamagingProjectileAPI projectile, CombatEntityAPI target, Vector2f point, boolean shieldHit,
                      ApplyDamageResultAPI damageResult, CombatEngineAPI engine) {
        if (point == null || target instanceof MissileAPI || target instanceof AsteroidAPI) return;

        RippleDistortion ripple = new RippleDistortion(new Vector2f(point), new Vector2f());
        ripple.setIntensity(RIPPLE_INTENSITY);
        ripple.setSize(RIPPLE_SIZE);
        ripple.setArc(-180f, 180f); // full circle (angle 0, arc 360)
        ripple.flip(false);
        ripple.fadeInIntensity(RIPPLE_FADE_IN);
        ripple.setLifetime(RIPPLE_LAST);
        ripple.setAutoFadeIntensityTime(RIPPLE_FADE_OUT);
        ripple.fadeInSize(RIPPLE_GROWTH);
        ripple.setFrameRate(1f / (RIPPLE_FADE_IN + RIPPLE_LAST + RIPPLE_FADE_OUT) * 60f);
        DistortionShader.addDistortion(ripple);
    }
}
