package data.scripts.campaign;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BattleAPI;
import com.fs.starfarer.api.campaign.CampaignEventListener.FleetDespawnReason;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.LocationAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.listeners.FleetEventListener;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.fleet.FleetMemberType;
import com.fs.starfarer.api.impl.campaign.DerelictShipEntityPlugin.DerelictShipData;
import com.fs.starfarer.api.impl.campaign.ids.Entities;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.impl.campaign.procgen.themes.BaseThemeGenerator;
import com.fs.starfarer.api.impl.campaign.rulecmd.EISHellOfOurOwnMaking;
import com.fs.starfarer.api.impl.campaign.rulecmd.salvage.special.ShipRecoverySpecial.PerShipData;
import com.fs.starfarer.api.impl.campaign.rulecmd.salvage.special.ShipRecoverySpecial.ShipCondition;
import com.fs.starfarer.api.impl.campaign.rulecmd.salvage.special.ShipRecoverySpecial.ShipRecoverySpecialData;
import com.fs.starfarer.api.loading.VariantSource;
import com.fs.starfarer.api.util.Misc;

import data.scripts.campaign.intel.EISHellOfOurOwnMakingIntel;

/**
 * The EIS Acheron as the flagship of Hartley's combat patrol (IronShellHQ, Chitagupta).
 *
 * The patrol flies the Acheron while it is "with Hartley": not handed to the player, and not destroyed. Otherwise it
 * flies the Tyrant (XIV) as before.
 * - Handed to the player (EISHellOfOurOwnMaking giveAcheron): $global.eis_hoom_acheronWithPlayer is set and the
 *   Acheron is taken off any patrol in space at once (removeFromPatrols).
 * - Hartley leaves the player's fleet and takes it back (EISHellOfOurOwnMaking leave): the flag is unset, so the next
 *   patrol flies it again.
 * - Destroyed by the player: the patrol's Acheron is unboardable, so it can't be recovered after the battle. Instead a
 *   derelict EIS Acheron is left at the battle site, always recoverable with a story point.
 *   $global.eis_hoom_acheronDestroyed is set (no more patrol Acherons), $global.eis_hoom_supportWithdrawn hides
 *   Hartley's recruitment options in rules.csv, and a running Hell of Our Own Making quest fails.
 */
public class EISAcheronPatrol {

    public static final String ACHERON_WITH_PLAYER_KEY = "$eis_hoom_acheronWithPlayer";
    public static final String ACHERON_DESTROYED_KEY = "$eis_hoom_acheronDestroyed";
    public static final String SUPPORT_WITHDRAWN_KEY = "$eis_hoom_supportWithdrawn";

    public static final String ACHERON_HULL_ID = "eis_acheron";
    public static final String TYRANT_VARIANT = "eis_tyrant_standard";

    public static MemoryAPI mem() {
        return Global.getSector().getMemoryWithoutUpdate();
    }

    /** Neither handed to the player nor destroyed: Hartley's patrol flies it. */
    public static boolean isAcheronWithHartley() {
        return !mem().getBoolean(ACHERON_WITH_PLAYER_KEY) && !mem().getBoolean(ACHERON_DESTROYED_KEY);
    }

    public static boolean isQuestAcheron(FleetMemberAPI member) {
        return member != null && member.getHullSpec() != null
                && ACHERON_HULL_ID.equals(member.getHullSpec().getBaseHullId())
                && EISHellOfOurOwnMaking.ACHERON_SHIP_NAME.equals(member.getShipName());
    }

    /** The patrol flagship: the Acheron while it is with Hartley, otherwise the Tyrant (XIV). */
    public static FleetMemberAPI createPatrolFlagship() {
        if (!isAcheronWithHartley()) {
            FleetMemberAPI tyrant = Global.getFactory().createFleetMember(FleetMemberType.SHIP, Global.getSettings().getVariant(TYRANT_VARIANT).clone());
            tyrant.getVariant().setSource(VariantSource.REFIT);
            return tyrant;
        }
        ShipVariantAPI variant = Global.getSettings().getVariant(EISHellOfOurOwnMaking.ACHERON_VARIANT).clone();
        variant.setSource(VariantSource.REFIT);
        variant.addTag(Tags.VARIANT_UNBOARDABLE); // no recovery after the battle; the derelict replaces it
        variant.addTag("no_autofit"); // keeps its loadout, as on Kim's Legion (XIV)
        FleetMemberAPI acheron = Global.getFactory().createFleetMember(FleetMemberType.SHIP, variant);
        acheron.setShipName(EISHellOfOurOwnMaking.ACHERON_SHIP_NAME);
        return acheron;
    }

    /** Called by IronShellHQ after it set up Hartley's patrol. Watches the Acheron if the patrol flies it. */
    public static void watchPatrol(CampaignFleetAPI fleet) {
        if (isQuestAcheron(fleet.getFlagship())) fleet.addEventListener(new AcheronListener());
    }

    /** The player now has the Acheron: every patrol in space that flies it switches to the Tyrant (XIV). */
    public static void removeFromPatrols() {
        CampaignFleetAPI playerFleet = Global.getSector().getPlayerFleet();
        for (LocationAPI loc : Global.getSector().getAllLocations()) {
            for (CampaignFleetAPI fleet : loc.getFleets()) {
                if (fleet == playerFleet || fleet.getFleetData() == null) continue;
                for (FleetMemberAPI member : fleet.getFleetData().getMembersListCopy()) {
                    if (isQuestAcheron(member)) replaceWithTyrant(fleet, member);
                }
            }
        }
    }

    protected static void replaceWithTyrant(CampaignFleetAPI fleet, FleetMemberAPI acheron) {
        boolean wasFlagship = acheron.isFlagship();
        PersonAPI captain = acheron.getCaptain();
        FleetMemberAPI tyrant = Global.getFactory().createFleetMember(FleetMemberType.SHIP, Global.getSettings().getVariant(TYRANT_VARIANT).clone());
        tyrant.getVariant().setSource(VariantSource.REFIT);
        fleet.getFleetData().addFleetMember(tyrant);
        acheron.setCaptain(null);
        acheron.setFlagship(false);
        fleet.getFleetData().removeFleetMember(acheron);
        if (captain != null && !captain.isDefault()) tyrant.setCaptain(captain);
        if (wasFlagship) {
            fleet.getFleetData().setFlagship(tyrant);
            tyrant.setFlagship(true);
        }
        tyrant.getRepairTracker().setCR(tyrant.getRepairTracker().getMaxCR());
        fleet.getFleetData().sort();
        fleet.forceSync();
    }

    /** The player destroyed the patrol's Acheron. */
    public static void onDestroyed(CampaignFleetAPI fleet) {
        if (mem().getBoolean(ACHERON_DESTROYED_KEY)) return;
        mem().set(ACHERON_DESTROYED_KEY, true);
        mem().set(SUPPORT_WITHDRAWN_KEY, true);
        spawnDerelict(fleet);
        EISHellOfOurOwnMakingIntel.withdrawSupport();
    }

    /** A derelict EIS Acheron at the battle site that can always be recovered with a story point. */
    protected static void spawnDerelict(CampaignFleetAPI fleet) {
        SectorEntityToken anchor = fleet;
        if (fleet.getContainingLocation() == null) anchor = Global.getSector().getPlayerFleet();
        if (anchor == null || anchor.getContainingLocation() == null) return;
        LocationAPI loc = anchor.getContainingLocation();

        PerShipData ship = new PerShipData(EISHellOfOurOwnMaking.ACHERON_VARIANT, ShipCondition.WRECKED, 0f);
        ship.shipName = EISHellOfOurOwnMaking.ACHERON_SHIP_NAME;
        ship.nameAlwaysKnown = true;
        ship.pruneWeapons = false;
        SectorEntityToken derelict = BaseThemeGenerator.addSalvageEntity(loc, Entities.WRECK, Factions.NEUTRAL, new DerelictShipData(ship, false));
        derelict.setDiscoverable(false);
        derelict.setLocation(anchor.getLocation().x, anchor.getLocation().y);

        ShipRecoverySpecialData data = new ShipRecoverySpecialData(null);
        data.notNowOptionExits = true;
        data.noDescriptionText = true;
        data.storyPointRecovery = true;
        PerShipData copy = (PerShipData) ship.clone();
        copy.variant = Global.getSettings().getVariant(EISHellOfOurOwnMaking.ACHERON_VARIANT).clone();
        copy.variant.setSource(VariantSource.REFIT);
        copy.variant.setHullVariantId(Misc.genUID());
        copy.variantId = null;
        data.addShip(copy);
        Misc.setSalvageSpecial(derelict, data);
    }

    /** Attached to a patrol that flies the Acheron. */
    public static class AcheronListener implements FleetEventListener {
        @Override
        public void reportFleetDespawnedToListener(CampaignFleetAPI fleet, FleetDespawnReason reason, Object param) {
        }

        @Override
        public void reportBattleOccurred(CampaignFleetAPI fleet, CampaignFleetAPI primaryWinner, BattleAPI battle) {
            if (!battle.isPlayerInvolved() || !battle.isInvolved(fleet) || battle.onPlayerSide(fleet)) return;
            for (FleetMemberAPI lost : Misc.getSnapshotMembersLost(fleet)) {
                if (isQuestAcheron(lost)) {
                    onDestroyed(fleet);
                    fleet.removeEventListener(this);
                    return;
                }
            }
        }
    }
}
