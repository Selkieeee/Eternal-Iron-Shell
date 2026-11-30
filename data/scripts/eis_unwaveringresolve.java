package data.scripts;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.FleetDataAPI;
import com.fs.starfarer.api.characters.AfterShipCreationSkillEffect;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.characters.ShipSkillEffect;
import com.fs.starfarer.api.characters.SkillSpecAPI;
import com.fs.starfarer.api.combat.ArmorGridAPI;
import com.fs.starfarer.api.combat.BaseEveryFrameCombatPlugin;
import com.fs.starfarer.api.combat.BeamAPI;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.CombatFleetManagerAPI;
import com.fs.starfarer.api.combat.DamageAPI;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.DeployedFleetMemberAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.listeners.AdvanceableListener;
import com.fs.starfarer.api.combat.listeners.DamageDealtModifier;
import com.fs.starfarer.api.combat.listeners.DamageTakenModifier;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import com.fs.starfarer.api.impl.campaign.ids.Stats;
import com.fs.starfarer.api.impl.campaign.skills.BaseSkillEffectDescription;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import org.lazywizard.lazylib.MathUtils;
import org.lwjgl.util.vector.Vector2f;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Unwavering Resolve (Iron Shell officer skill, piloted ship).
 *
 * Level 1:
 * - -2/4/6/8% hull and armor damage taken for each enemy frigate/destroyer/cruiser/capital within 1000 su (edge to
 *   edge: collision radii taken off, like eis_audaciousrelay), at most -20%. Fighters, hulks and station modules don't
 *   count.
 * - -50% EMP damage taken for allied XIV ships (eis_xiv.isXIVShip) within 1500 su (edge to edge), the piloted ship included if it is
 *   one. Several holders don't stack: the aura uses one shared modifier key, refreshed by every holder each frame and
 *   removed by AuraCleanup once no holder has refreshed it for AURA_TIMEOUT seconds.
 * - +250% command point recovery rate with the Operations Center hullmod installed, on the same condition vanilla's
 *   OperationsCenter uses (the player's ship, or captained by the fleet commander), on top of its own +250%.
 * - +20% damage taken from and dealt to ships of the Sindrian Diktat (sindrian_diktat, lions_guard, diktat_achilles,
 *   read from each ship's fleet; fighters count as their carrier's).
 * Elite: piloting an XIV ship with Rugged Construction, armor below 50% (of the whole grid) is repaired at 1% of max
 * armor per second, every damaged cell alike, like Tahlan Shipworks' Hel Plating (DaemonPlating.advanceInCombat).
 */
public class eis_unwaveringresolve {

	public static final float RANGE_DR = 1000f;
	public static final float DR_FRIGATE = 2f;
	public static final float DR_DESTROYER = 4f;
	public static final float DR_CRUISER = 6f;
	public static final float DR_CAPITAL = 8f;
	public static final float DR_MAX = 20f;

	public static final float RANGE_EMP = 1500f;
	public static final float EMP_TAKEN_MULT = 0.5f;
	public static final String AURA_KEY = "eis_unwavering_resolve_emp";
	public static final String AURA_UNTIL_KEY = "eis_unwavering_resolve_emp_until";
	public static final float AURA_TIMEOUT = 0.25f;
	public static final String CLEANUP_KEY = "eis_unwavering_resolve_cleanup";

	public static final String OPERATIONS_CENTER = "operations_center";
	public static final float CP_RECOVERY_BONUS = 250f;

	public static final float DIKTAT_DAMAGE_PERCENT = 20f;
	// vanilla Diktat, Lion's Guard and Achilles' Diktat, plus Emergent Threats' bounty factions "Diktat Navy" and
	// "Lion's Guard 1st Division" (unused ids when that mod isn't installed). PAGSM and Diktat Enhancement add no
	// Diktat fleet factions of their own.
	public static final Set<String> DIKTAT_FACTIONS = new HashSet<>(Arrays.asList(Factions.DIKTAT, Factions.LIONS_GUARD,
			Factions.DIKTAT_ACHILLES, "vice_diktat_navy", "vice_lions_guard"));

	public static final String RUGGED = "rugged";
	public static final float REGEN_BELOW = 0.5f;
	public static final float REGEN_PERCENT_PER_SEC = 1f;
	public static final float REGEN_HIT_DELAY = 2f; // seconds after a hit, Hel Plating's DISRUPTION_TIME

	public static final Object DR_STATUS_KEY = new Object();

	public static String level1Text = Global.getSettings().getString("eis_ironshell", "eis_unwaveringresolve1");
	public static String level1TextEmp = Global.getSettings().getString("eis_ironshell", "eis_unwaveringresolve2");
	public static String level1TextCp = Global.getSettings().getString("eis_ironshell", "eis_unwaveringresolve3");
	public static String level1TextDiktat = Global.getSettings().getString("eis_ironshell", "eis_unwaveringresolve4");
	public static String level2Text = Global.getSettings().getString("eis_ironshell", "eis_unwaveringresolve5");
	public static String level2TextRegen = Global.getSettings().getString("eis_ironshell", "eis_unwaveringresolve6");
	public static String drStatusTitle = Global.getSettings().getString("eis_ironshell", "eis_unwaveringresolveStatus");
	public static String drStatusText = Global.getSettings().getString("eis_ironshell", "eis_unwaveringresolveStatusText");

	protected static float getDrPercent(HullSize size) {
		if (size == HullSize.FRIGATE) return DR_FRIGATE;
		if (size == HullSize.DESTROYER) return DR_DESTROYER;
		if (size == HullSize.CRUISER) return DR_CRUISER;
		if (size == HullSize.CAPITAL_SHIP) return DR_CAPITAL;
		return 0f;
	}

	/** Fighters count as their carrier, station modules as their station. */
	protected static ShipAPI resolve(ShipAPI ship) {
		if (ship == null) return null;
		if (ship.isFighter() && ship.getWing() != null && ship.getWing().getSourceShip() != null) return ship.getWing().getSourceShip();
		if (ship.isStationModule() && ship.getParentStation() != null) return ship.getParentStation();
		return ship;
	}

	public static boolean isDiktatShip(ShipAPI ship) {
		ship = resolve(ship);
		if (ship == null) return false;
		FleetMemberAPI member = ship.getFleetMember();
		if (member == null) return false;
		FleetDataAPI data = member.getFleetData();
		if (data == null) return false;
		CampaignFleetAPI fleet = data.getFleet();
		if (fleet == null || fleet.getFaction() == null) return false;
		return DIKTAT_FACTIONS.contains(fleet.getFaction().getId());
	}

	protected static ShipAPI getDamageSource(Object param) {
		if (param instanceof DamagingProjectileAPI) return ((DamagingProjectileAPI) param).getSource();
		if (param instanceof BeamAPI) return ((BeamAPI) param).getSource();
		if (param instanceof ShipAPI) return (ShipAPI) param;
		return null;
	}

	/** Same condition as vanilla OperationsCenter.advanceInCombat. */
	protected static boolean isOperationsCenterActive(ShipAPI ship, CombatEngineAPI engine) {
		if (ship.getVariant() == null || !ship.getVariant().hasHullMod(OPERATIONS_CENTER)) return false;
		CombatFleetManagerAPI manager = engine.getFleetManager(ship.getOriginalOwner());
		if (manager == null) return false;
		DeployedFleetMemberAPI member = manager.getDeployedFleetMember(ship);
		if (member == null) return false;
		boolean apply = ship == engine.getPlayerShip();
		PersonAPI commander = null;
		if (member.getMember() != null) {
			commander = member.getMember().getFleetCommander();
			if (member.getMember().getFleetCommanderForStats() != null) {
				commander = member.getMember().getFleetCommanderForStats();
			}
		}
		apply |= commander != null && ship.getCaptain() == commander;
		return apply;
	}

	public static class ResolveListener implements AdvanceableListener, DamageTakenModifier, DamageDealtModifier {
		protected ShipAPI ship;
		protected String id;

		public ResolveListener(ShipAPI ship, String id) {
			this.ship = ship;
			this.id = id;
		}

		public void advance(float amount) {
			CombatEngineAPI engine = Global.getCombatEngine();
			if (engine == null) return;
			MutableShipStatsAPI stats = ship.getMutableStats();
			if (ship.isHulk() || !engine.isEntityInPlay(ship)) {
				stats.getHullDamageTakenMult().unmodify(id);
				stats.getArmorDamageTakenMult().unmodify(id);
				stats.getDynamic().getMod(Stats.COMMAND_POINT_RATE_FLAT).unmodify(id);
				return;
			}
			if (!engine.getCustomData().containsKey(CLEANUP_KEY)) {
				engine.getCustomData().put(CLEANUP_KEY, true);
				engine.addPlugin(new AuraCleanup());
			}

			float now = engine.getTotalElapsedTime(false);
			float dr = 0f;
			List<ShipAPI> ships = engine.getShips();
			for (ShipAPI other : ships) {
				if (other.isHulk() || other.isFighter() || other.isShuttlePod() || other.isStationModule()) continue;
				// ranges are edge to edge (collision radii taken off), like eis_audaciousrelay's MathUtils.isWithinRange
				if (other.getOwner() != ship.getOwner()) {
					if (other.getOwner() == 100) continue; // neutral
					if (MathUtils.isWithinRange(ship, other, RANGE_DR)) dr += getDrPercent(other.getHullSize());
				} else if (MathUtils.isWithinRange(ship, other, RANGE_EMP) && eis_xiv.isXIVShip(other)) {
					other.getMutableStats().getEmpDamageTakenMult().modifyMult(AURA_KEY, EMP_TAKEN_MULT);
					other.setCustomData(AURA_UNTIL_KEY, now + AURA_TIMEOUT);
				}
			}

			dr = Math.min(dr, DR_MAX);
			if (dr > 0f) {
				stats.getHullDamageTakenMult().modifyMult(id, 1f - dr * 0.01f);
				stats.getArmorDamageTakenMult().modifyMult(id, 1f - dr * 0.01f);
				if (ship == engine.getPlayerShip()) {
					engine.maintainStatusForPlayerShip(DR_STATUS_KEY, "graphics/icons/hullsys/damper_field.png",
							drStatusTitle, String.format(drStatusText, "-" + Math.round(dr) + "%"), false);
				}
			} else {
				stats.getHullDamageTakenMult().unmodify(id);
				stats.getArmorDamageTakenMult().unmodify(id);
			}

			if (isOperationsCenterActive(ship, engine)) {
				stats.getDynamic().getMod(Stats.COMMAND_POINT_RATE_FLAT).modifyFlat(id, CP_RECOVERY_BONUS * 0.01f);
			} else {
				stats.getDynamic().getMod(Stats.COMMAND_POINT_RATE_FLAT).unmodify(id);
			}
		}

		public String modifyDamageTaken(Object param, CombatEntityAPI target, DamageAPI damage, Vector2f point, boolean shieldHit) {
			if (!isDiktatShip(getDamageSource(param))) return null;
			damage.getModifier().modifyPercent(id + "_diktat_taken", DIKTAT_DAMAGE_PERCENT);
			return id + "_diktat_taken";
		}

		public String modifyDamageDealt(Object param, CombatEntityAPI target, DamageAPI damage, Vector2f point, boolean shieldHit) {
			if (!(target instanceof ShipAPI) || !isDiktatShip((ShipAPI) target)) return null;
			damage.getModifier().modifyPercent(id + "_diktat_dealt", DIKTAT_DAMAGE_PERCENT);
			return id + "_diktat_dealt";
		}
	}

	/** Removes the EMP aura from ships no holder has refreshed for AURA_TIMEOUT seconds. One per battle. */
	public static class AuraCleanup extends BaseEveryFrameCombatPlugin {
		@Override
		public void advance(float amount, List<InputEventAPI> events) {
			CombatEngineAPI engine = Global.getCombatEngine();
			if (engine == null || engine.isPaused()) return;
			float now = engine.getTotalElapsedTime(false);
			for (ShipAPI ship : engine.getShips()) {
				Object until = ship.getCustomData().get(AURA_UNTIL_KEY);
				if (until instanceof Float && now > (Float) until) {
					ship.getMutableStats().getEmpDamageTakenMult().unmodify(AURA_KEY);
					ship.removeCustomData(AURA_UNTIL_KEY);
				}
			}
		}
	}

	/**
	 * Elite: armor regeneration below 50%, after Tahlan Shipworks' DaemonPlating. Like Hel Plating it is paused for
	 * REGEN_HIT_DELAY seconds after the ship takes a hit that isn't stopped by its shield (the timer restarts on every
	 * such hit, DaemonArmorListener). Unlike Hel Plating, venting, overloads and phasing don't pause or slow it
	 * (requested).
	 */
	public static class RegenListener implements AdvanceableListener, DamageTakenModifier {
		protected ShipAPI ship;
		protected float sinceHit = REGEN_HIT_DELAY;

		public RegenListener(ShipAPI ship) {
			this.ship = ship;
		}

		public String modifyDamageTaken(Object param, CombatEntityAPI target, DamageAPI damage, Vector2f point, boolean shieldHit) {
			if (!shieldHit && damage.getDamage() > 0f) sinceHit = 0f;
			return null;
		}

		public void advance(float amount) {
			if (amount <= 0f || ship.isHulk()) return;
			sinceHit += amount;
			if (sinceHit < REGEN_HIT_DELAY) return;
			ArmorGridAPI armorGrid = ship.getArmorGrid();
			float[][] grid = armorGrid.getGrid();
			float max = armorGrid.getMaxArmorInCell();
			if (max <= 0f) return;

			float total = 0f;
			int cells = 0;
			for (float[] column : grid) {
				for (float cell : column) {
					total += cell;
					cells++;
				}
			}
			if (cells == 0 || total / (max * cells) >= REGEN_BELOW) return;

			float repairAmount = max * (REGEN_PERCENT_PER_SEC / 100f) * amount;
			for (int x = 0; x < grid.length; x++) {
				for (int y = 0; y < grid[0].length; y++) {
					if (grid[x][y] < max) {
						armorGrid.setArmorValue(x, y, Math.min(grid[x][y] + repairAmount, max));
					}
				}
			}
			ship.syncWithArmorGridState();
		}
	}

	public static class Level1 extends BaseSkillEffectDescription implements ShipSkillEffect, AfterShipCreationSkillEffect {

		public void applyEffectsAfterShipCreation(ShipAPI ship, String id) {
			ship.addListener(new ResolveListener(ship, id));
		}

		public void unapplyEffectsAfterShipCreation(ShipAPI ship, String id) {
			ship.removeListenerOfClass(ResolveListener.class);
			MutableShipStatsAPI stats = ship.getMutableStats();
			stats.getHullDamageTakenMult().unmodify(id);
			stats.getArmorDamageTakenMult().unmodify(id);
			stats.getDynamic().getMod(Stats.COMMAND_POINT_RATE_FLAT).unmodify(id);
		}

		public void apply(MutableShipStatsAPI stats, HullSize hullSize, String id, float level) {
		}

		public void unapply(MutableShipStatsAPI stats, HullSize hullSize, String id) {
		}

		public String getEffectDescription(float level) {
			return null;
		}

		public void createCustomDescription(MutableCharacterStatsAPI stats, SkillSpecAPI skill, TooltipMakerAPI info, float width) {
			init(stats, skill);
			info.addPara(level1Text, 0f, hc, hc,
					"-" + (int) DR_FRIGATE + "/" + (int) DR_DESTROYER + "/" + (int) DR_CRUISER + "/" + (int) DR_CAPITAL + "%",
					"" + (int) RANGE_DR, "-" + (int) DR_MAX + "%");
			info.addPara(level1TextEmp, 0f, hc, hc, "-" + Math.round((1f - EMP_TAKEN_MULT) * 100f) + "%", "" + (int) RANGE_EMP);
			info.addPara(level1TextCp, 0f, hc, hc, (int) CP_RECOVERY_BONUS + "%");
			info.addPara(level1TextDiktat, 0f, hc, hc, "+" + (int) DIKTAT_DAMAGE_PERCENT + "%");
		}

		public ScopeDescription getScopeDescription() {
			return ScopeDescription.PILOTED_SHIP;
		}
	}

	public static class Level2 extends BaseSkillEffectDescription implements ShipSkillEffect, AfterShipCreationSkillEffect {

		public void applyEffectsAfterShipCreation(ShipAPI ship, String id) {
			if (ship.getVariant() == null || !ship.getVariant().hasHullMod(RUGGED) || !eis_xiv.isXIVShip(ship)) return;
			ship.addListener(new RegenListener(ship));
		}

		public void unapplyEffectsAfterShipCreation(ShipAPI ship, String id) {
			ship.removeListenerOfClass(RegenListener.class);
		}

		public void apply(MutableShipStatsAPI stats, HullSize hullSize, String id, float level) {
		}

		public void unapply(MutableShipStatsAPI stats, HullSize hullSize, String id) {
		}

		public String getEffectDescription(float level) {
			return null;
		}

		public void createCustomDescription(MutableCharacterStatsAPI stats, SkillSpecAPI skill, TooltipMakerAPI info, float width) {
			initElite(stats, skill);
			info.addPara(level2Text, 0f, hc, hc);
			// whole line in the highlight color like the other effect lines (was tc with only the numbers highlighted)
			info.addPara(indent + level2TextRegen, 0f, hc, hc, Math.round(REGEN_BELOW * 100f) + "%", (int) REGEN_PERCENT_PER_SEC + "%");
		}

		public String getEffectPerLevelDescription() {
			return null;
		}

		public ScopeDescription getScopeDescription() {
			return ScopeDescription.PILOTED_SHIP;
		}
	}
}
