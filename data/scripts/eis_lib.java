package data.scripts;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.WeaponAPI.WeaponType;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import org.lwjgl.util.vector.Vector2f;

public class eis_lib {

    /**
     * The velocity of a point on the ship: the ship's own velocity plus the turning component at that point
     * (angular velocity x offset from the ship's center). Particles spawned with it stay with that point of the hull
     * while the ship moves or turns.
     */
    public static Vector2f getPointVelocity(ShipAPI ship, Vector2f point) {
        Vector2f vel = new Vector2f(ship.getVelocity());
        float w = (float) Math.toRadians(ship.getAngularVelocity());
        float rx = point.x - ship.getLocation().x;
        float ry = point.y - ship.getLocation().y;
        vel.x -= w * ry;
        vel.y += w * rx;
        return vel;
    }

    public static float getDamageTypeMult(ShipAPI source, CombatEntityAPI target) {
        if (source == null || target == null) return 1f;
        float damageTypeMult = 1f;
        if (target instanceof ShipAPI) {
            switch (((ShipAPI) target).getHullSize()) {
                case CAPITAL_SHIP:
                    damageTypeMult *= source.getMutableStats().getDamageToCapital().getModifiedValue();
                    break;
                case CRUISER:
                    damageTypeMult *= source.getMutableStats().getDamageToCruisers().getModifiedValue();
                    break;
                case DESTROYER:
                    damageTypeMult *= source.getMutableStats().getDamageToDestroyers().getModifiedValue();
                    break;
                case FRIGATE:
                    damageTypeMult *= source.getMutableStats().getDamageToFrigates().getModifiedValue();
                    break;
                case FIGHTER:
                    damageTypeMult *= source.getMutableStats().getDamageToFighters().getModifiedValue();
                    break;
            }
        }

        return damageTypeMult;
    }
    
    public static float getDamageTypeMult(ShipAPI source, CombatEntityAPI target, WeaponType weaponType, Boolean isBeam) {
        if (source == null || target == null) return 1f;
        float damageTypeMult = 1f;
        if (target instanceof ShipAPI) {
            switch (((ShipAPI) target).getHullSize()) {
                case CAPITAL_SHIP:
                    damageTypeMult *= source.getMutableStats().getDamageToCapital().getModifiedValue();
                    break;
                case CRUISER:
                    damageTypeMult *= source.getMutableStats().getDamageToCruisers().getModifiedValue();
                    break;
                case DESTROYER:
                    damageTypeMult *= source.getMutableStats().getDamageToDestroyers().getModifiedValue();
                    break;
                case FRIGATE:
                    damageTypeMult *= source.getMutableStats().getDamageToFrigates().getModifiedValue();
                    break;
                case FIGHTER:
                    damageTypeMult *= source.getMutableStats().getDamageToFighters().getModifiedValue();
                    break;
            }
        }
        switch(weaponType) {
            case ENERGY:
                damageTypeMult *= source.getMutableStats().getEnergyWeaponDamageMult().getModifiedValue();
                break;
            case BALLISTIC:
                damageTypeMult *= source.getMutableStats().getBallisticWeaponDamageMult().getModifiedValue();
                break;
            case MISSILE:
                damageTypeMult *= source.getMutableStats().getMissileDamageTakenMult().getModifiedValue();
                break;
        }
        if (isBeam) {damageTypeMult *= source.getMutableStats().getBeamWeaponDamageMult().getModifiedValue();}

        return damageTypeMult;
    }
    
    public static Integer PlayerHasHowManySmods(int maxSmods) {
        int howmanysmods = 0;
        if (Global.getSector().getPlayerFleet() != null) {
            for (FleetMemberAPI member : Global.getSector().getPlayerFleet().getMembersWithFightersCopy()) {
                if (member.getVariant().getSMods().size() > howmanysmods) {
                    howmanysmods = member.getVariant().getSMods().size();
                    if (howmanysmods > maxSmods) {howmanysmods=maxSmods;break;}
                }
            }
        }
        if (howmanysmods == 0) return null;
        return howmanysmods;
    }
}