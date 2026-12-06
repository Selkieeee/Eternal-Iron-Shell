package data.scripts;

import com.fs.starfarer.api.BaseModPlugin;
import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BaseCampaignEventListener;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.TextPanelAPI;
import com.fs.starfarer.api.impl.campaign.CoreReputationPlugin.CustomRepImpact;
import com.fs.starfarer.api.impl.campaign.CoreReputationPlugin.RepActionEnvelope;
import com.fs.starfarer.api.impl.campaign.CoreReputationPlugin.RepActions;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.LocationAPI;
import com.fs.starfarer.api.campaign.NascentGravityWellAPI;
import com.fs.starfarer.api.campaign.PlanetAPI;
import com.fs.starfarer.api.campaign.PlanetSpecAPI;
import com.fs.starfarer.api.campaign.PlayerMarketTransaction;
import com.fs.starfarer.api.campaign.RepLevel;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.campaign.comm.IntelInfoPlugin;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.EngagementResultForFleetAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.characters.AdminData;
import com.fs.starfarer.api.combat.EngagementResultAPI;
import com.fs.starfarer.api.characters.FullName;
import com.fs.starfarer.api.characters.OfficerDataAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.FleetInteractionDialogPluginImpl.OptionId;
import com.fs.starfarer.api.impl.campaign.econ.impl.eis_SpecialItemEffectsRepo;
import com.fs.starfarer.api.impl.campaign.ids.Conditions;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import com.fs.starfarer.api.impl.campaign.ids.HullMods;
import org.magiclib.util.MagicIncompatibleHullmods;
import com.fs.starfarer.api.impl.campaign.ids.Submarkets;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.impl.campaign.intel.BaseMissionIntel.MissionResult;
import com.fs.starfarer.api.impl.campaign.intel.BaseMissionIntel.MissionState;
import com.fs.starfarer.api.impl.campaign.intel.FactionCommissionIntel;
import com.fs.starfarer.api.impl.campaign.shared.SharedData;
import com.fs.starfarer.api.loading.Description;
import com.fs.starfarer.api.loading.PersonMissionSpec;
import com.fs.starfarer.api.loading.VariantSource;
import com.fs.starfarer.api.util.Misc;
import java.awt.Color;
import data.scripts.world.Seriouslywhatisthewholepointofthisisweartoluddiwillmakethispersoneattheirshoe;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
//import kentington.capturecrew.CaptiveInteractionDialogPlugin;
//import kentington.capturecrew.LootAddScript;
import org.dark.shaders.light.LightData;
import org.dark.shaders.util.ShaderLib;
import org.dark.shaders.util.TextureData;
import org.json.JSONException;
import org.lazywizard.lazylib.MathUtils;


public class eis_modPlugin extends BaseModPlugin {
    // Nexerelin is optional. Never call it directly: everything goes through eis_nex.
    public static boolean haveNex = eis_nex.HAVE_NEX;
    public static boolean haveSWP = Global.getSettings().getModManager().isModEnabled("swp");
    public static boolean haveNia = Global.getSettings().getModManager().isModEnabled("tahlan");
    public static boolean hasTart = Global.getSettings().getModManager().isModEnabled("TORCHSHIPS");
    public static boolean haveLuna = Global.getSettings().getModManager().isModEnabled("lunalib");
    public static boolean haveArma = Global.getSettings().getModManager().isModEnabled("armaa");

    public static final String IRONSTANDSETERNAL = "ironshell";
    // set once Hanan Pacha has had its one-time Irradiated condition (onGameLoad)
    public static final String HANAN_PACHA_IRRADIATED_KEY = "$eis_hananPachaIrradiated";
    // set once Chitagupta has had its one-time Substance Abuse brewery (onGameLoad)
    public static final String CHITAGUPTA_BREWERY_KEY = "$eis_chitaguptaBrewery";
    // The Hegemony and Iron Shell never drop below this with each other (75 = Cooperative). See enforceHegemonyMinRel.
    public static final float HEGEMONY_MIN_REL = 0.75f;
    private static final String MOD_ID = "selkie_eis";
    // TEMPORARILY DISABLED: Leviathan system generation on game load. Set back to true to re-enable it.
    // While off, the system can still be generated for testing with the eis_generatelevi console command.
    private static final boolean GENERATE_LEVIATHAN = false;

    // Reads a LunaLib-configurable boolean if LunaLib is present, otherwise falls back to the hardcoded default.
    public static boolean getEISBooleanSetting(String fieldId, boolean fallback) {
        if (haveLuna) {
            Boolean value = lunalib.lunaSettings.LunaSettings.getBoolean(MOD_ID, fieldId);
            if (value != null) return value;
        }
        return fallback;
    }
    
    // Forces the Hegemony - Iron Shell relationship back up to HEGEMONY_MIN_REL whenever something has pushed it lower.
    // Runs on game load and every economy tick. Left alone under Nexerelin's random starting relationships, like the
    // rest of the Greater Hegemony handling. (With Nexerelin the same minimum is also in its faction config.)
    public static void enforceHegemonyMinRel() {
        if (eis_nex.isRandomRelationships()) return;
        com.fs.starfarer.api.campaign.FactionAPI iron = Global.getSector().getFaction(IRONSTANDSETERNAL);
        if (iron == null) return;
        if (iron.getRelationship(Factions.HEGEMONY) < HEGEMONY_MIN_REL - 0.001f) {
            iron.setRelationship(Factions.HEGEMONY, HEGEMONY_MIN_REL);
        }
    }

    @Override
    public void onNewGame() {
        if (eis_nex.isCorvusMode()) {
            StarSystemAPI system = Global.getSector().getStarSystem("Naraka");
            for (SectorEntityToken stable_location_finder : system.getEntitiesWithTag(Tags.STABLE_LOCATION)) {
                if (stable_location_finder.getOrbitFocus().equals(system.getEntityById("naraka")) && !stable_location_finder.getId().equals("naraka_relay")) {
                    system.removeEntity(stable_location_finder);
                    SectorEntityToken relay = system.addCustomEntity(null, Global.getSettings().getString("eis_ironshell", "eis_modPlugin1"), "nav_buoy", "hegemony");
                    relay.setCircularOrbitPointingDown(system.getEntityById("naraka"), 0, 2750, 160);
                }
            }
            SectorEntityToken sensorArray = system.addCustomEntity(null, Global.getSettings().getString("eis_ironshell", "eis_modPlugin2"), "sensor_array", "hegemony");
            sensorArray.setCircularOrbitPointingDown(system.getEntityById("naraka"), 90 + 60, 3000, 100);
            SectorEntityToken narakaGate = system.addCustomEntity("eis_naraka_gate", Global.getSettings().getString("eis_ironshell", "eis_modPlugin3"), "inactive_gate", null);
            narakaGate.setCircularOrbitPointingDown(system.getEntityById("naraka"), 240 - 160, 8800, 300); // 240 = base game Naraka Relay's orbit angle (60+180), 160 degrees clockwise from it
            LocationAPI hyper = Global.getSector().getHyperspace();
            String amazing = "mamamia";
            for (SectorEntityToken e : hyper.getAllEntities()) {if (e.getLocation().x > 10800 && e.getLocation().x < 11200 && e.getLocation().y > -7200 && e.getLocation().y < -6800) {amazing = e.getId();}}Global.getSector().getHyperspace().removeEntity(Global.getSector().getEntityById(amazing));
            system.removeEntity(Global.getSector().getEntityById("yami"));
            system.removeEntity(Global.getSector().getEntityById("chitagupta"));
            PlanetAPI naraka_b = system.addPlanet("eis_yami", Global.getSector().getEntityById("yama"), "Yami", "cryovolcanic", 0, 60, 600, 40); //formerly 450 and 650
            naraka_b.setCustomDescriptionId("planet_yami_ironshell");
            PlanetAPI naraka_c = system.addPlanet("eis_chitagupta", Global.getSector().getEntityById("naraka"), "Chitagupta", "water", 90, 100, 5750, 380);
            NascentGravityWellAPI well = Global.getSector().createNascentGravityWell(naraka_c,50f);
            well.autoUpdateHyperLocationBasedOnInSystemEntityAtRadius(naraka_c, 470f);
            hyper.addEntity(well);
            naraka_c.setCustomDescriptionId("planet_chitagupta_ironshell");
            PlanetSpecAPI planetSpec = naraka_c.getSpec();
            planetSpec.setTexture(Global.getSettings().getSpriteName("planets", "eis_pinkplanet1"));
            planetSpec.setAtmosphereColor(new Color(30, 90, 140, 130));
            planetSpec.setAtmosphereThickness(0.4f);
            planetSpec.setAtmosphereThicknessMin(62f);
            planetSpec.setCloudTexture("graphics/planets/clouds_white.png");
            planetSpec.setCloudColor(new Color (255,255,255,200));
            planetSpec.setCloudRotation(-3f);
            planetSpec.setIconColor(new Color (45,98,174,255));
            planetSpec.setPlanetColor(new Color (255,255,255,255));
            naraka_c.applySpecChanges();
            SharedData.getData().getPersonBountyEventData().addParticipatingFaction(IRONSTANDSETERNAL);
        }
        new Seriouslywhatisthewholepointofthisisweartoluddiwillmakethispersoneattheirshoe().generate(Global.getSector());
    }
    
    // getHullSpec throws instead of returning null when a hull is missing (e.g. an older version of the mod that adds it),
    // so cross-mod hulls have to be checked through this.
    private static boolean hasHull(String hullId) {
        try {
            return Global.getSettings().getHullSpec(hullId) != null;
        } catch (RuntimeException e) {
            return false;
        }
    }

    // Same as hasHull: getWeaponSpec also throws when the weapon is missing.
    private static boolean hasWeapon(String weaponId) {
        try {
            return Global.getSettings().getWeaponSpec(weaponId) != null;
        } catch (RuntimeException e) {
            return false;
        }
    }

    // getFighterWingSpec currently returns null for a missing wing; this also covers it if that ever throws like the others.
    private static boolean hasWing(String wingId) {
        try {
            return Global.getSettings().getFighterWingSpec(wingId) != null;
        } catch (RuntimeException e) {
            return false;
        }
    }

    // Two-way hullmod blocks through MagicLib. Only the vanilla hullmods and Avaritia get MagicLib blockers: eis_aquila, eis_aquila_1time and
    // eis_damperhull already refuse their conflicts in their own isApplicableToShip, and wrapping them would show "null"
    // as the reason wherever they are blocked for another cause, since they have no unapplicable reason of their own.
    private static void addHullmodIncompatibilities() {
        MagicIncompatibleHullmods.addIncompatibility(HullMods.SAFETYOVERRIDES, "eis_aquila");
        MagicIncompatibleHullmods.addIncompatibility(HullMods.SAFETYOVERRIDES, "eis_aquila_1time");
        MagicIncompatibleHullmods.addIncompatibility(HullMods.SAFETYOVERRIDES, "eis_avaritia");
        MagicIncompatibleHullmods.addIncompatibility("eis_avaritia", HullMods.SAFETYOVERRIDES);
        MagicIncompatibleHullmods.addIncompatibility(HullMods.HEAVYARMOR, "eis_damperhull");
    }

    public static final String OLD_IRON_SHELL_MOD_ID = "timid_xiv";

    @Override
    public void onApplicationLoad() throws JSONException, IOException {
        // The original Iron Shell (mod id timid_xiv, also this mod's id before the rename to selkie_eis) shares this mod's content and ids,
        // so running both breaks the game. Stop at startup with a clear message instead.
        if (Global.getSettings().getModManager().isModEnabled(OLD_IRON_SHELL_MOD_ID)) {
            throw new RuntimeException("Eternal Iron Shell is not compatible with Iron Shell. Please disable one or the other.");
        }
        // The codex links every "colony_item" item to its effect while the title screen loads, before any onGameLoad,
        // so Iron Shell's item effects have to be registered here too (onGameLoad registers them again; putAll is harmless)
        eis_SpecialItemEffectsRepo.addItemEffectsToVanillaRepo();
        addHullmodIncompatibilities();
        if (haveLuna) {
            lunalib.lunaSettings.LunaSettings.SettingsCreator.addBoolean(MOD_ID, "GreaterHegemony", "Greater Hegemony Alliance (Nexerelin)",
                    "Creates the Greater Hegemony Alliance at the start of the game. (Default: True)", true);
            lunalib.lunaSettings.LunaSettings.SettingsCreator.addBoolean(MOD_ID, "NoEISPlayer", "Disable Iron Shell Portraits For Player Faction",
                    "Prevents the player faction from generating new Iron Shell portraits when the player did not start as Iron Shell or Hegemony. True = NO PORTRAITS. (Default: False)", false);
            lunalib.lunaSettings.LunaSettings.SettingsCreator.addBoolean(MOD_ID, "AudaciousAutoEscort", "Audacious auto-escorts vengeance core ships",
                    "Re-enables custom AI code to auto-issue escort orders from Audacious to Vengeance-core ships. May cause issues overriding player orders in some edge cases. (Default: False)", false);
            // Without this, the settings values file for this mod may never get written/loaded if LunaLib's
            // lazy first-load pass fires (from some other mod) before this point, crashing the settings UI.
            lunalib.lunaSettings.LunaSettings.SettingsCreator.refresh(MOD_ID);
        }
        if (Global.getSettings().getModManager().isModEnabled("shaderLib") && Global.getSettings().loadJSON("GRAPHICS_OPTIONS.ini").getBoolean("enableShaders")) {
            ShaderLib.init();
            TextureData.readTextureDataCSV("data/lights/eis_texture_data.csv");
            LightData.readLightDataCSV("data/lights/eis_lights_data.csv");
        }
            if (Global.getSettings().getFighterWingSpec("eis_piranha") != null) {Global.getSettings().getFighterWingSpec("eis_piranha").addTag("leader_no_swarm");Global.getSettings().getFighterWingSpec("eis_piranha").addTag("attack_at_an_angle");}
            // Cross-mod XIV hulls/wings get eis_crossmod (not eis_bp) so they are known/used by the Iron Shell factions (see knownShips/knownFighters/hullFrequency tags in the .faction files) without being eis_bp blueprint hulls.
            if (hasTart) {
                if (hasHull("TADA_tinnitus_xiv")) {Global.getSettings().getHullSpec("TADA_tinnitus_xiv").addTag("eis_crossmod");}
                if (hasHull("TADA_gunwall_XIV")) {Global.getSettings().getHullSpec("TADA_gunwall_XIV").addTag("eis_crossmod");}
            }
            if (haveNia) {
                if (hasHull("tahlan_nelson_xiv")) {Global.getSettings().getHullSpec("tahlan_nelson_xiv").addTag("eis_crossmod");}
		if (hasHull("tahlan_tower_xiv")) {Global.getSettings().getHullSpec("tahlan_tower_xiv").addTag("eis_crossmod");}
                if (hasHull("tahlan_Castigator")) {Global.getSettings().getHullSpec("tahlan_Castigator").addTag("eis_crossmod");}
            }
            if (haveSWP) {
                if (hasHull("swp_alastor_xiv")) {Global.getSettings().getHullSpec("swp_alastor_xiv").addTag("eis_crossmod");}
                if (hasHull("swp_conquest_xiv")) {Global.getSettings().getHullSpec("swp_conquest_xiv").addTag("eis_crossmod");}
                if (hasHull("swp_gryphon_xiv")) {Global.getSettings().getHullSpec("swp_gryphon_xiv").addTag("eis_crossmod");}
                if (hasHull("swp_hammerhead_xiv")) {Global.getSettings().getHullSpec("swp_hammerhead_xiv").addTag("eis_crossmod");}
                if (hasHull("swp_lasher_xiv")) {Global.getSettings().getHullSpec("swp_lasher_xiv").addTag("eis_crossmod");}
                if (hasHull("swp_sunder_xiv")) {Global.getSettings().getHullSpec("swp_sunder_xiv").addTag("eis_crossmod");}
            }
            if (haveArma) {
                if (hasHull("armaa_garegga_xiv_carrier")) {Global.getSettings().getHullSpec("armaa_garegga_xiv_carrier").addTag("eis_crossmod");}
                if (hasHull("armaa_corsair_xiv")) {Global.getSettings().getHullSpec("armaa_corsair_xiv").addTag("eis_crossmod");}
                if (hasHull("armaa_monitor_xiv")) {Global.getSettings().getHullSpec("armaa_monitor_xiv").addTag("eis_crossmod");}
                if (hasHull("armaa_panther_frig_xiv")) {Global.getSettings().getHullSpec("armaa_panther_frig_xiv").addTag("eis_crossmod");}
                if (hasHull("armaa_musha_frig_sniper")) {Global.getSettings().getHullSpec("armaa_musha_frig_sniper").addTag("eis_crossmod");}
                if (hasWing("armaa_musha_bomber_wing")) {Global.getSettings().getFighterWingSpec("armaa_musha_bomber_wing").addTag("eis_crossmod");}
                if (hasWing("armaa_musha_wing")) {Global.getSettings().getFighterWingSpec("armaa_musha_wing").addTag("eis_crossmod");}
            }
            Global.getSettings().resetCached();
            // Cross-mod weapon swaps on Iron Shell variants (SWP / Tahlan / Tart) are disabled. Uncomment this whole block to restore them.
            //if (Global.getSettings().getVariant("eis_eradicator_elite") != null) {
                //ShipVariantAPI EliteEVariant = Global.getSettings().getVariant("eis_eradicator_elite");
                //if (haveSWP) {
                    //if (Global.getSettings().getWeaponSpec("swp_iontorpedo") != null) {
                        //EliteEVariant.setNumFluxCapacitors(EliteEVariant.getNumFluxCapacitors()-6); //27 to 21
                        //EliteEVariant.clearSlot("WS 000");
                        //EliteEVariant.addWeapon("WS 000", "swp_iontorpedo"); //from atropos
                        //EliteEVariant.clearSlot("WS 001");
                        //EliteEVariant.addWeapon("WS 001","swp_iontorpedo"); //from atropos
                    //}
                //}
            //}
            //if (Global.getSettings().getVariant("eis_vengeance_standard") != null) {
                //ShipVariantAPI StandardVVariant = Global.getSettings().getVariant("eis_vengeance_standard");
                //if (haveNia) {
                    //if (Global.getSettings().getWeaponSpec("tahlan_armiger") != null) {
                        //StandardVVariant.setNumFluxCapacitors(StandardVVariant.getNumFluxCapacitors()-10);
                        //StandardVVariant.clearSlot("WS0012");
                        //StandardVVariant.addWeapon("WS0012", "tahlan_armiger"); //from tac laser
                    //}
                //} 
            //}
            //if (Global.getSettings().getVariant("eis_tyrant_standard") != null) {
                //ShipVariantAPI StandardTVariant = Global.getSettings().getVariant("eis_tyrant_standard");
                //if (haveSWP) {
                    //if (Global.getSettings().getWeaponSpec("swp_contender") != null) {
                        //StandardTVariant.setNumFluxCapacitors(StandardTVariant.getNumFluxCapacitors()+1);
                        //StandardTVariant.clearSlot("WS0001");
                        //StandardTVariant.addWeapon("WS0001", "swp_contender"); //from vulcan
                    //}
                //}
                //if (haveNia) {
                    //if (Global.getSettings().getWeaponSpec("tahlan_efreet") != null) {
                        ////StandardTVariant.setNumFluxCapacitors(StandardTVariant.getNumFluxCapacitors()-1);
                        //StandardTVariant.clearSlot("WS0020");
                        //StandardTVariant.addWeapon("WS0020", "tahlan_efreet"); //from gauss
                    //}
                    //if (Global.getSettings().getWeaponSpec("tahlan_armiger") != null) {
                        ////StandardTVariant.setNumFluxCapacitors(StandardTVariant.getNumFluxCapacitors()-1);
                        //StandardTVariant.clearSlot("WS0021");
                        //StandardTVariant.addWeapon("WS0021", "tahlan_armiger"); //from gauss
                    //}
                //} 
            //}
            //if (Global.getSettings().getVariant("eis_skyrend_standard") != null) {
                //ShipVariantAPI StandardSVariant = Global.getSettings().getVariant("eis_skyrend_standard");
                //if (haveSWP) {
                    //if (Global.getSettings().getWeaponSpec("swp_lightphaselance") != null) {
                        //StandardSVariant.clearSlot("WS0009");
                        //StandardSVariant.addWeapon("WS0009", "swp_lightphaselance"); //from burst pd laser
                        //StandardSVariant.clearSlot("WS0010");
                        //StandardSVariant.addWeapon("WS0010", "swp_lightphaselance"); //from burst pd laser
                        //StandardSVariant.clearSlot("WS0011");
                        //StandardSVariant.addWeapon("WS0011", "swp_lightphaselance"); //from burst pd laser
                        //StandardSVariant.clearSlot("WS0012");
                        //StandardSVariant.addWeapon("WS0012", "swp_lightphaselance"); //from burst pd laser
                    //}
                //} 
            //}
            //if (Global.getSettings().getVariant("eis_endeavor_attack") != null) {
                //ShipVariantAPI AttackEVariant = Global.getSettings().getVariant("eis_endeavor_attack");
                //if (haveSWP) {
                    //if (Global.getSettings().getWeaponSpec("swp_iontorpedo") != null) {
                        //AttackEVariant.setNumFluxCapacitors(AttackEVariant.getNumFluxCapacitors()-6); //from 22 to 18
                        //AttackEVariant.clearSlot("WS0028");
                        //AttackEVariant.addWeapon("WS0028", "swp_iontorpedo"); //from harpoon
                        //AttackEVariant.clearSlot("WS0029");
                        //AttackEVariant.addWeapon("WS0029", "swp_iontorpedo"); //from harpoon
                    //}
                //} 
            //}
            //if (Global.getSettings().getVariant("eis_endeavor_standard") != null) {
                //ShipVariantAPI StandardEVariant = Global.getSettings().getVariant("eis_endeavor_standard");
                //if (haveNia) {
                    //if (Global.getSettings().getWeaponSpec("tahlan_armiger") != null) {
                        //StandardEVariant.setNumFluxCapacitors(StandardEVariant.getNumFluxCapacitors()-10); //from 39 to 29
                        //StandardEVariant.clearSlot("WS0011");
                        //StandardEVariant.addWeapon("WS0011", "tahlan_armiger"); //from mjonir
                    //}
                //} 
            //}
            //if (Global.getSettings().getVariant("eis_endeavor_support") != null) {
                //ShipVariantAPI SupportEVariant = Global.getSettings().getVariant("eis_endeavor_support");
                //if (haveSWP) {
                    //if (Global.getSettings().getWeaponSpec("swp_iontorpedo") != null) {
                        //SupportEVariant.setNumFluxCapacitors(SupportEVariant.getNumFluxCapacitors()-4); //from 21 to 17
                        //SupportEVariant.clearSlot("WS0028");
                        //SupportEVariant.addWeapon("WS0028", "swp_iontorpedo"); //from harpoon
                        //SupportEVariant.clearSlot("WS0029");
                        //SupportEVariant.addWeapon("WS0029", "swp_iontorpedo"); //from harpoon
                    //}
                //} 
            //}
            //if (Global.getSettings().getVariant("eis_indomitable_assault") != null) {
                //ShipVariantAPI AssaultIVariant = Global.getSettings().getVariant("eis_indomitable_assault");
                //if (haveNia) {
                    //if (Global.getSettings().getWeaponSpec("tahlan_efreet") != null) {
                        //AssaultIVariant.setNumFluxCapacitors(AssaultIVariant.getNumFluxCapacitors()-8); //from 24 to 16
                        //AssaultIVariant.clearSlot("WS0003");
                        //AssaultIVariant.addWeapon("WS0003", "tahlan_efreet"); //from mjolnir
                    //}
                //} 
            //}
            //if (Global.getSettings().getVariant("eis_indomitable_missile") != null) {
                //ShipVariantAPI MissileIVariant = Global.getSettings().getVariant("eis_indomitable_missile");
                //if (haveSWP) {
                    //if (Global.getSettings().getWeaponSpec("swp_iontorpedo") != null) {
                        //MissileIVariant.setNumFluxCapacitors(MissileIVariant.getNumFluxCapacitors()-4); //from 24 to 20
                        //MissileIVariant.clearSlot("WS0005");
                        //MissileIVariant.addWeapon("WS0005", "swp_iontorpedo"); //from annihilator
                        //MissileIVariant.clearSlot("WS0006");
                        //MissileIVariant.addWeapon("WS0006", "swp_iontorpedo"); //from annihilator
                    //}
                //} 
            //}
            //if (Global.getSettings().getVariant("eis_champion_standard") != null) {
                //ShipVariantAPI StandardCVariant = Global.getSettings().getVariant("eis_champion_standard");
                //if (haveNia) {
                    //if (Global.getSettings().getWeaponSpec("tahlan_armiger") != null) {
                        //StandardCVariant.setNumFluxCapacitors(StandardCVariant.getNumFluxCapacitors()-10); //from 26 to 16
                        //StandardCVariant.clearSlot("WS 008");
                        //StandardCVariant.addWeapon("WS 008", "tahlan_armiger"); //from mjollnir
                    //}
                //} 
            //}
            //if (Global.getSettings().getVariant("eis_champion_elite") != null) {
                //ShipVariantAPI EliteCVariant = Global.getSettings().getVariant("eis_champion_elite");
                //if (hasTart) {
                    //if (Global.getSettings().getWeaponSpec("TADA_dioscuri") != null) {
                        //EliteCVariant.setNumFluxCapacitors(EliteCVariant.getNumFluxCapacitors()+2); //from 22 to 24
                        //EliteCVariant.clearSlot("WS 008");
                        //EliteCVariant.addWeapon("WS 008", "TADA_dioscuri"); //from hephag
                    //}
                //} 
            //}
            Global.getSettings().resetCached();
            // Finishing these missions unlocks extra Iron Shell super ship starts in Nexerelin (nothing to unlock without it).
            // 'Hot Coffee': the Valorous with an S-modded Aquila Reactor, next to the default handicapped one
            // (eis_valorous_standard_start). Both are plain variants; nothing is changed on the ship at game start.
            if (Global.getSettings().getMissionScore("eis_queens") > 0) {
                eis_nex.unlockSuperStartFleet("eis_valorous_bond_start");
            }
            if (Global.getSettings().getMissionScore("eis_traitors") > 0) {
                eis_nex.unlockSuperStartFleet("eis_indomitable_missile", "eis_flagellator_standard", "eis_vanguard_xiv_elite2");
            }
            if (Global.getSettings().getMissionScore("eis_blanks") > 0) {
                eis_nex.unlockSuperStartFleet("eis_wolf_avaritia", "eis_wolf_avaritia", "eis_wolf_avaritia", "eis_wolf_avaritia");
            }
    }

    
    @Override
    public void onGameLoad(boolean newGame) {
        // Save-compat migration: contacts tagged "VNSector" (from before the eis_VNSector rename) get
        // re-tagged so other mods sharing that old generic tag convention (e.g. UAF) stop picking up
        // Iron Shell's own contacts now that renaming the mod id to selkie_eis means timid_xiv-based
        // compatibility checks in other mods no longer mask them. Runs every load; no-ops once migrated.
        // Same loop back-fills the eis_mission tag (all contacts) and each contact's own name tag onto older saves,
        // since person tags are stored in the save and MyLoveForIron only runs for new campaigns. Add-if-missing, so safe every load.
        String[][] eisContactTags = {
            {"eiskimquy", "eis_kim"},
            {"eisdarren", "eis_hartley"},
            {"eisceleste", "eis_celeste"},
            {"eissneed", "eis_charlotte"},
            {"eisava", "eis_ava"}
        };
        for (String[] eisContactEntry : eisContactTags) {
            PersonAPI eisContact = Global.getSector().getImportantPeople().getPerson(eisContactEntry[0]);
            if (eisContact == null) continue;
            if (eisContact.hasTag("VNSector")) {
                eisContact.removeTag("VNSector");
                eisContact.addTag("eis_VNSector");
            }
            if (!eisContact.hasTag("eis_mission")) eisContact.addTag("eis_mission");
            if (!eisContact.hasTag(eisContactEntry[1])) eisContact.addTag(eisContactEntry[1]);
        }
        /*Whatever they should know should be from the Hegemony Auxiliary and XIV Blueprint respectively.
        for (String ship : Global.getSector().getFaction(Factions.HEGEMONY).getKnownShips()) {
            if (!Global.getSector().getFaction(IRONSTANDSETERNAL).knowsShip(ship)) {
                Global.getSector().getFaction(IRONSTANDSETERNAL).addKnownShip(ship, true);
            }
        } 
        for (String baseShip : Global.getSector().getFaction(Factions.HEGEMONY).getAlwaysKnownShips()) {
            if (!Global.getSector().getFaction(IRONSTANDSETERNAL).useWhenImportingShip(baseShip)) {
                Global.getSector().getFaction(IRONSTANDSETERNAL).addUseWhenImportingShip(baseShip);
            }
        }
        for (String fighter : Global.getSector().getFaction(Factions.HEGEMONY).getKnownFighters()) {
            if (!Global.getSector().getFaction(IRONSTANDSETERNAL).knowsFighter(fighter)) {
                Global.getSector().getFaction(IRONSTANDSETERNAL).addKnownFighter(fighter, true);
            }
        }
        for (String weapon : Global.getSector().getFaction(Factions.HEGEMONY).getKnownWeapons()) {
            if (!Global.getSector().getFaction(IRONSTANDSETERNAL).knowsWeapon(weapon)) {
               Global.getSector().getFaction(IRONSTANDSETERNAL).addKnownWeapon(weapon, true);
            }
        }*/
        // Older saves: the consumable Aquila used to count unspent uses in $EIS_aquila. Each one becomes an
        // Advanced Aquila Reactor Core LPC chip in the player's cargo (the item eis_aquila_1time now requires).
        if (Global.getSector().getMemoryWithoutUpdate().contains("$EIS_aquila") && Global.getSector().getPlayerFleet() != null) {
            int aquilaUses = Global.getSector().getMemoryWithoutUpdate().getInt("$EIS_aquila");
            if (aquilaUses > 0) {
                Global.getSector().getPlayerFleet().getCargo().addSpecial(new SpecialItemData("eis_aquila_core", null), aquilaUses);
            }
            Global.getSector().getMemoryWithoutUpdate().unset("$EIS_aquila");
        }
        // Leviathan system: generated on the first load of any save that doesn't have it yet (new or existing).
        // Temporarily disabled through GENERATE_LEVIATHAN above.
        if (GENERATE_LEVIATHAN && !data.scripts.world.eis_LeviathanGen.exists()) {
            new data.scripts.world.eis_LeviathanGen().generate(Global.getSector());
        }
        eis_SpecialItemEffectsRepo.addItemEffectsToVanillaRepo();
        // Lets a nanoforge in a Hegemony colony raise Iron Shell production quality when it beats the best one in Iron Shell markets.
        Global.getSector().addTransientScript(new data.scripts.campaign.econ.eis_NanoforgeQualityShare());
        // While commissioned with Iron Shell or the Hegemony, the other one sends no punitive expeditions (vanilla already skips the commission faction).
        Global.getSector().addTransientScript(new data.scripts.campaign.eis_PartnerPunitiveExpeditionBlock());
        // Hartley's skills for where he is (in-fleet build or NPC build); also updates saves made before his new build.
        com.fs.starfarer.api.impl.campaign.rulecmd.EISHellOfOurOwnMaking.syncHartleySkills();
        // Hartley back to Iron Shell if he left the player's fleet (recruiting him made him player faction).
        com.fs.starfarer.api.impl.campaign.rulecmd.EISHellOfOurOwnMaking.restoreHartleyFaction();
        // Askonian civil war: +8 devastation a month while Hartley serves in the player's fleet (its own factor row).
        Global.getSector().addTransientScript(new data.scripts.campaign.intel.EISHartleyDevastationFactorAdder());
        if (newGame) {
            if (IRONSTANDSETERNAL.equals(eis_nex.getPlayerFactionIdNGC())) {
                for (int i = 0; i < Global.getSector().getPlayerFleet().getFleetData().getOfficersCopy().size(); i++) {
                    for (int u = 0; u < Global.getSector().getPlayerFleet().getFleetData().getOfficersCopy().get(i).getPerson().getStats().getSkillsCopy().size(); u++) {
                        if (u==0) {Global.getSector().getPlayerFleet().getFleetData().getOfficersCopy().get(i).getPerson().getStats().setSkillLevel(Global.getSector().getPlayerFleet().getFleetData().getOfficersCopy().get(i).getPerson().getStats().getSkillsCopy().get(u).getSkill().getId(), 1);}
                        Global.getSector().getPlayerFleet().getFleetData().getOfficersCopy().get(i).getPerson().getStats().setSkillLevel(Global.getSector().getPlayerFleet().getFleetData().getOfficersCopy().get(i).getPerson().getStats().getSkillsCopy().get(u).getSkill().getId(), 0);
                    }
                    Global.getSector().getPlayerFleet().getFleetData().getOfficersCopy().get(i).getPerson().getStats().addXP(-Global.getSector().getPlayerFleet().getFleetData().getOfficersCopy().get(i).getPerson().getStats().getXP());
                    //Global.getSector().getPlayerFleet().getFleetData().getOfficersCopy().get(i).getPerson().getStats().setLevel(2);
                    Global.getSector().getPlayerFleet().getFleetData().getOfficersCopy().get(i).getPerson().getStats().setSkillLevel("eis_xiv", 1);
                }
                // The Valorous super starts need nothing here any more: eis_valorous_standard_start has the handicap
                // (3 d-mods, two slots empty) and eis_valorous_bond_start ('Hot Coffee') the S-modded Aquila in the variant.
                // The old block swapped any Valorous flagship, which also caught the derelict solo start.
                if ("wolf_hegemony_Assault".equals(Global.getSector().getPlayerFleet().getFlagship().getVariant().getHullVariantId())) {
                    Global.getSector().getPlayerFleet().getFlagship().getVariant().addPermaMod("eis_aquila", true);
                    Global.getSector().getPlayerFleet().getFlagship().getVariant().addPermaMod("eis_avaritia", true);
                    Global.getSector().getPlayerFleet().getFlagship().getVariant().setSource(VariantSource.REFIT);
                }
                if (Global.getSettings().getMissionScore("eis_traitors") > 0
                        && "eis_indomitable".equals(Global.getSector().getPlayerFleet().getFlagship().getHullSpec().getBaseHullId())
                        && eis_nex.isSuperStart()) {
                    for (FleetMemberAPI membersWithFightersCopy : Global.getSector().getPlayerFleet().getMembersWithFightersCopy()) {
                        if ("eis_flagellator".equals(membersWithFightersCopy.getHullId())) {membersWithFightersCopy.getVariant().addPermaMod("eis_damperhull", true);membersWithFightersCopy.getVariant().setSource(VariantSource.REFIT);}
                    }
                    Global.getSector().getPlayerFleet().getFlagship().getVariant().addPermaMod("eis_damperhull", true);
                    Global.getSector().getPlayerFleet().getFlagship().getVariant().setSource(VariantSource.REFIT);
                }
            }
            if (haveSWP) {
                //{Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("swp_nautilus");} We really have no use for this.
                //{Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("swp_caliber");} Flagellator fills this role.
                //{Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("swp_vindicator");} Champion and Nelson fills this role.
                //{Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("swp_punisher");} Indomitable fills this role.
                //{Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("swp_albatross");} Courageous fills this role.
                //{Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("swp_vulture");} We really have no use for this.
		//{Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("swp_liberator");} We really have no use for this.
                if (hasHull("swp_alastor_xiv")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("swp_alastor_xiv");}
                if (hasHull("swp_conquest_xiv")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("swp_conquest_xiv");}
                if (hasHull("swp_gryphon_xiv")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("swp_gryphon_xiv");}
                if (hasHull("swp_hammerhead_xiv")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("swp_hammerhead_xiv");}
                if (hasHull("swp_lasher_xiv")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("swp_lasher_xiv");}
                if (hasHull("swp_sunder_xiv")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("swp_sunder_xiv");}
                if (hasWeapon("swp_contender")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownWeapons().add("swp_contender");}
                if (hasWeapon("swp_plasmaflame")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownWeapons().add("swp_plasmaflame");}
                if (hasWeapon("swp_hornet")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownWeapons().add("swp_hornet");}
                if (hasWeapon("swp_tornado")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownWeapons().add("swp_tornado");}
                if (hasWeapon("swp_iontorpedo")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownWeapons().add("swp_iontorpedo");}
                if (hasWeapon("swp_lightphaselance")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownWeapons().add("swp_lightphaselance");}
                //{Global.getSector().getFaction("ironsentinel").getKnownShips().add("swp_nautilus");} We really have no use for this.
                //{Global.getSector().getFaction("ironsentinel").getKnownShips().add("swp_caliber");} Flagellator fills this role.
                //{Global.getSector().getFaction("ironsentinel").getKnownShips().add("swp_vindicator");} Champion and Nelson fills this role.
                //{Global.getSector().getFaction("ironsentinel").getKnownShips().add("swp_punisher");} Indomitable fills this role.
                //{Global.getSector().getFaction("ironsentinel").getKnownShips().add("swp_albatross");} Courageous fills this role.
                //{Global.getSector().getFaction("ironsentinel").getKnownShips().add("swp_vulture");} We really have no use for this.
		//{Global.getSector().getFaction("ironsentinel").getKnownShips().add("swp_liberator");} We really have no use for this.
                if (hasHull("swp_alastor_xiv")) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("swp_alastor_xiv");}
                if (hasHull("swp_conquest_xiv")) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("swp_conquest_xiv");}
                if (hasHull("swp_gryphon_xiv")) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("swp_gryphon_xiv");}
                if (hasHull("swp_hammerhead_xiv")) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("swp_hammerhead_xiv");}
                if (hasHull("swp_lasher_xiv")) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("swp_lasher_xiv");}
                if (hasHull("swp_sunder_xiv")) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("swp_sunder_xiv");}
                if (hasWeapon("swp_contender")) {Global.getSector().getFaction("ironsentinel").getKnownWeapons().add("swp_contender");}
                if (hasWeapon("swp_plasmaflame")) {Global.getSector().getFaction("ironsentinel").getKnownWeapons().add("swp_plasmaflame");}
                if (hasWeapon("swp_hornet")) {Global.getSector().getFaction("ironsentinel").getKnownWeapons().add("swp_hornet");}
                if (hasWeapon("swp_tornado")) {Global.getSector().getFaction("ironsentinel").getKnownWeapons().add("swp_tornado");}
                if (hasWeapon("swp_iontorpedo")) {Global.getSector().getFaction("ironsentinel").getKnownWeapons().add("swp_iontorpedo");}
                if (hasWeapon("swp_lightphaselance")) {Global.getSector().getFaction("ironsentinel").getKnownWeapons().add("swp_lightphaselance");}
            }
            if (haveNia) {
                //{Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("tahlan_Bungalow");} Mora fills this role.
                //if (Global.getSettings().getHullSpec("tahlan_Flagellator") != null) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("tahlan_Flagellator");}
                //{Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("tahlan_Bronco");} Flagellator fills this role.
                //{Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("tahlan_Phoca");} Champion or Eagle fills this role.
		 if (hasHull("tahlan_Castigator")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("tahlan_Castigator");}
                if (hasHull("tahlan_nelson_xiv")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("tahlan_nelson_xiv");}
		if (hasHull("tahlan_tower_xiv")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("tahlan_tower_xiv");}
                //{Global.getSector().getFaction(IRONSTANDSETERNAL).getHullFrequency().replace("tahlan_nelson_xiv", 1.1f);}
                //{Global.getSector().getFaction("ironsentinel").getKnownShips().add("tahlan_Bungalow");} Mora fills this role.
                //if (Global.getSettings().getHullSpec("tahlan_Flagellator") != null) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("tahlan_Flagellator");}
                //{Global.getSector().getFaction("ironsentinel").getKnownShips().add("tahlan_Bronco");} Flagellator fills this role.
                //{Global.getSector().getFaction("ironsentinel").getKnownShips().add("tahlan_Phoca");} Champion or Eagle fills this role.
		if (hasHull("tahlan_Castigator")) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("tahlan_Castigator");}
                if (hasHull("tahlan_nelson_xiv")) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("tahlan_nelson_xiv");}
		if (hasHull("tahlan_tower_xiv")) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("tahlan_tower_xiv");}
            }
            if (hasTart) {
                //{Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("TADA_bully");} This ship is not a bully.
                //{Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("TADA_scalper");} Role feels weird.
                if (hasHull("TADA_tinnitus_xiv")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("TADA_tinnitus_xiv");}
                if (hasHull("TADA_gunwall_XIV")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("TADA_gunwall_XIV");}
                //{Global.getSector().getFaction("ironsentinel").getKnownShips().add("TADA_bully");} This ship is not a bully.
                //{Global.getSector().getFaction("ironsentinel").getKnownShips().add("TADA_scalper");} Role feels weird.
                if (hasHull("TADA_tinnitus_xiv")) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("TADA_tinnitus_xiv");}
                if (hasHull("TADA_gunwall_XIV")) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("TADA_gunwall_XIV");}
            }
            if (haveArma) {
                if (hasHull("armaa_garegga_xiv_carrier")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("armaa_garegga_xiv_carrier");}
                if (hasHull("armaa_corsair_xiv")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("armaa_corsair_xiv");}
                if (hasHull("armaa_monitor_xiv")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("armaa_monitor_xiv");}
                if (hasHull("armaa_panther_frig_xiv")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("armaa_panther_frig_xiv");}
                if (hasHull("armaa_musha_frig_sniper")) {Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("armaa_musha_frig_sniper");}
                if (hasHull("armaa_garegga_xiv_carrier")) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("armaa_garegga_xiv_carrier");}
                if (hasHull("armaa_corsair_xiv")) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("armaa_corsair_xiv");}
                if (hasHull("armaa_monitor_xiv")) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("armaa_monitor_xiv");}
                if (hasHull("armaa_panther_frig_xiv")) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("armaa_panther_frig_xiv");}
                if (hasHull("armaa_musha_frig_sniper")) {Global.getSector().getFaction("ironsentinel").getKnownShips().add("armaa_musha_frig_sniper");}
            }
            Global.getSector().getFaction(IRONSTANDSETERNAL).clearShipRoleCache();
            Global.getSector().getFaction("ironsentinel").clearShipRoleCache();
        }
        /*Nexual Connection Code*/
        if (Global.getSector().getPlayerFaction().getMusicMap().get("market_friendly") == null && Global.getSector().getMemoryWithoutUpdate().get("$Nexual_Market") != null) {Global.getSector().getPlayerFaction().getMusicMap().put("market_friendly", Global.getSector().getMemoryWithoutUpdate().getString("$Nexual_Market"));}
        if (Global.getSector().getPlayerFaction().getMusicMap().get("encounter_friendly") == null && Global.getSector().getMemoryWithoutUpdate().get("$Nexual_Encounter") != null) {Global.getSector().getPlayerFaction().getMusicMap().put("encounter_friendly", Global.getSector().getMemoryWithoutUpdate().getString("$Nexual_Encounter"));}
        
        //For Random Sector stuff
        if (!eis_nex.isCorvusMode()) {
            Global.getSector().getFaction(IRONSTANDSETERNAL).addKnownHullMod("eis_avaritia");
            Global.getSector().getFaction(IRONSTANDSETERNAL).addKnownHullMod("eis_damperhull");
            Global.getSector().getFaction(IRONSTANDSETERNAL).addKnownHullMod("eis_justatip");
            Global.getSettings().getHullModSpec("eis_avaritia").setTier(3);
            Global.getSettings().getHullModSpec("eis_avaritia").setRarity(1f);
            Global.getSettings().getHullModSpec("eis_damperhull").setTier(3);
            Global.getSettings().getHullModSpec("eis_damperhull").setRarity(1f);
            Global.getSettings().getHullModSpec("eis_justatip").setTier(3);
            Global.getSettings().getHullModSpec("eis_justatip").setRarity(1f);
        }
        
        if (eis_nex.isCorvusMode()) {
            // Hanan Pacha is made Irradiated once, when a new game starts, so a condition removed later (terraforming
            // mods) stays removed. Saves from before this change had it re-added on every load, so they only get the
            // flag: if the condition is missing there, the player removed it.
            if (!Global.getSector().getMemoryWithoutUpdate().getBoolean(HANAN_PACHA_IRRADIATED_KEY)) {
                if (newGame && Global.getSector().getEntityById("hanan_pacha") != null && Global.getSector().getEntityById("hanan_pacha").getMarket() != null && !Global.getSector().getEntityById("hanan_pacha").getMarket().hasCondition(Conditions.IRRADIATED)) {Global.getSector().getEntityById("hanan_pacha").getMarket().addCondition(Conditions.IRRADIATED);}
                Global.getSector().getMemoryWithoutUpdate().set(HANAN_PACHA_IRRADIATED_KEY, true);
            }
            Global.getSector().getFaction(IRONSTANDSETERNAL).removeKnownHullMod("eis_avaritia");
            Global.getSector().getFaction(IRONSTANDSETERNAL).removeKnownHullMod("eis_damperhull");
            Global.getSector().getFaction(IRONSTANDSETERNAL).removeKnownHullMod("eis_justatip");
            Global.getSettings().getHullModSpec("eis_avaritia").setTier(6);
            Global.getSettings().getHullModSpec("eis_avaritia").setRarity(0f);
            Global.getSettings().getHullModSpec("eis_damperhull").setTier(6);
            Global.getSettings().getHullModSpec("eis_damperhull").setRarity(0f);
            Global.getSettings().getHullModSpec("eis_justatip").setTier(6);
            Global.getSettings().getHullModSpec("eis_justatip").setRarity(0f);
        }
        
        /*remove in 1.2*/if (eis_nex.isCorvusMode() && Global.getSector().getEntityById("eis_yami") != null && Global.getSector().getEntityById("eis_yami").getOrbitFocus() != Global.getSector().getEntityById("yama")) {
            Global.getSector().getEntityById("eis_yami").setCircularOrbit(Global.getSector().getEntityById("yama"), 0, 600f, 40f);
            if (getEISBooleanSetting("GreaterHegemony", true)) {eis_nex.addGreaterHegemonyPermaMembers();}
            if (Global.getSector().getEconomy().getMarket("eis_chitagupta") != null && IRONSTANDSETERNAL.equals(Global.getSector().getEconomy().getMarket("eis_chitagupta"))) {Global.getSector().getEconomy().getMarket("eis_chitagupta").getMemoryWithoutUpdate().set("$nex_colony_growth_limit", 6);
            Global.getSector().getEconomy().getMarket("eis_chitagupta").setImmigrationIncentivesOn(true);}
            if (Global.getSector().getEconomy().getMarket("eis_yami") != null && IRONSTANDSETERNAL.equals(Global.getSector().getEconomy().getMarket("eis_yami").getFactionId())) {Global.getSector().getEconomy().getMarket("eis_yami").getMemoryWithoutUpdate().set("$nex_colony_growth_limit", 5);
            Global.getSector().getEconomy().getMarket("eis_yami").setImmigrationIncentivesOn(true);}
        }
        if (eis_nex.isCorvusMode() && Global.getSector().getImportantPeople().getPerson("eiskimquy") != null && !Global.getSector().getImportantPeople().getPerson("eiskimquy").getMemoryWithoutUpdate().getBoolean("$EISDoneQuest1Success") && ((Global.getSector().getEntityById("hanan_pacha") != null && Global.getSector().getEntityById("hanan_pacha").getMarket().getFactionId().equals(IRONSTANDSETERNAL)) || (Global.getSector().getEntityById("udana_stations") != null && Global.getSector().getEntityById("udana_stations").getMarket().getFactionId().equals(IRONSTANDSETERNAL)))) {
            Global.getSector().getImportantPeople().getPerson("eiskimquy").getMemoryWithoutUpdate().set("$EISDoneQuest1Success", true);
        }
        EISHegemonyInspectionGuard inspectionGuard = new EISHegemonyInspectionGuard();
        Global.getSector().addTransientListener(inspectionGuard);
        Global.getSector().getListenerManager().addListener(inspectionGuard, true);
        inspectionGuard.ensureInstalled();
        //Substance Abuse compatibility
        if (Global.getSettings().getModManager().isModEnabled("alcoholism")) {
            Global.getSector().getFaction(IRONSTANDSETERNAL).getMemoryWithoutUpdate().set("$alcoholism_faction_alcohol_types", new String[]{"alcoholism_stout"});
            // Chitagupta's brewery is given once, while Iron Shell owns the planet. The flag is set when it is added or found
            // already there, so a brewery the player removes after taking Chitagupta stays removed (it used to come back
            // on every load, whoever owned the planet).
            MarketAPI chitagupta = Global.getSector().getEntityById("eis_chitagupta") != null ? Global.getSector().getEntityById("eis_chitagupta").getMarket() : null;
            if (!Global.getSector().getMemoryWithoutUpdate().getBoolean(CHITAGUPTA_BREWERY_KEY) && Global.getSettings().getIndustrySpec("alcohol_brewery") != null
                    && chitagupta != null && IRONSTANDSETERNAL.equals(chitagupta.getFactionId())) {
                if (!chitagupta.hasIndustry("alcohol_brewery")) {
                    chitagupta.addIndustry("alcohol_brewery");
                    chitagupta.getIndustry("alcohol_brewery").setSpecialItem(new SpecialItemData("alcoholism_stout_item", null));
                }
                Global.getSector().getMemoryWithoutUpdate().set(CHITAGUPTA_BREWERY_KEY, true);
            }
        }
        
        
        if (Global.getSector().getImportantPeople().getPerson("eiskimquy") != null) {
            if (Global.getSector().getImportantPeople().getPerson("eiskimquy").getMemoryWithoutUpdate().getBoolean("$eis_xiv_legion")) {
                // Save-compat: Ava's second-training rows check $global.eis_xiv_legion (the turn-in rule now sets both), so back-fill it for saves that shared the blueprint before that.
                Global.getSector().getMemoryWithoutUpdate().set("$eis_xiv_legion", true);
                // Legion (XIV): known to all three factions, but only a priority ship for the Hegemony. Priority ships make ship picking use only priority hulls for their role,
                // so ironshell/ironsentinel never get it (removePriorityShip also cleans older saves). Their hull frequency (2) is set in the .faction files.
                Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("legion_xiv");Global.getSector().getFaction(IRONSTANDSETERNAL).removePriorityShip("legion_xiv");
                Global.getSector().getFaction("ironsentinel").getKnownShips().add("legion_xiv");Global.getSector().getFaction("ironsentinel").removePriorityShip("legion_xiv");
                if (getEISBooleanSetting("GreaterHegemony", true)) {Global.getSector().getFaction("hegemony").getKnownShips().add("legion_xiv");Global.getSector().getFaction("hegemony").getPriorityShips().add("legion_xiv");Global.getSector().getFaction("hegemony").getHullFrequency().put("legion_xiv", 0.25f);}
            }
            if (haveNia && hasHull("tahlan_Castigator_xiv") && Global.getSector().getImportantPeople().getPerson("eiskimquy").getMemoryWithoutUpdate().getBoolean("$eis_xiv_castigator")) {
                Global.getSector().getFaction(IRONSTANDSETERNAL).getKnownShips().add("tahlan_Castigator_xiv");Global.getSector().getFaction("ironshell").removePriorityShip("tahlan_Castigator_xiv");
                Global.getSector().getFaction("ironsentinel").getKnownShips().add("tahlan_Castigator_xiv");Global.getSector().getFaction("ironsentinel").removePriorityShip("tahlan_Castigator_xiv");
                if (getEISBooleanSetting("GreaterHegemony", true)) {Global.getSector().getFaction("hegemony").getKnownShips().add("tahlan_Castigator_xiv");Global.getSector().getFaction("hegemony").getPriorityShips().add("tahlan_Castigator_xiv");Global.getSector().getFaction("hegemony").getHullFrequency().put("tahlan_Castigator_xiv", 0.25f);}
                if (Global.getSettings().getDescription("tahlan_Castigator_xiv", Description.Type.SHIP) != null) {Global.getSettings().getDescription("tahlan_Castigator_xiv", Description.Type.SHIP).setText1(Global.getSettings().getString("eis_ironshell", "tahlan_Castigator_xiv_update"));}
            }
            Global.getSector().getFaction(IRONSTANDSETERNAL).clearShipRoleCache();
            Global.getSector().getFaction("ironsentinel").clearShipRoleCache();
            Global.getSector().getFaction("hegemony").clearShipRoleCache();
        }
        
        // Ship sale unlocks (EISUnlockShipSale, fired from the Hartley/Ava ship rows): hull specs reset from ship_data.csv every launch,
        // so strip no_sell again from this save's unlocked hulls (and restore it on hulls another loaded save had unlocked).
        com.fs.starfarer.api.impl.campaign.rulecmd.EISUnlockShipSale.applyAll();

            for (PersonMissionSpec mission: Global.getSettings().getAllMissionSpecs()) {
                // Iron Shell rows are recognised by their eis_* tags; every other (vanilla) row is blocked for Iron Shell contacts.
                // "ironshell" only blocks while a contact's faction is still ironshell (the faction id is an implicit tag), so the
                // eis_mission person tag is blocked too - it survives a recruited contact (Charlotte) switching to the player faction.
                boolean isIronShellMission = mission.getTagsAll().contains("eis_mission") || mission.getTagsAny().contains("eis_mission")
                        || mission.getTagsAny().contains("eis_celeste") || mission.getTagsAny().contains("eis_military");
                if (!isIronShellMission
                        && !(mission.getTagsAny().isEmpty() && mission.getTagsAll().isEmpty() && mission.getTagsNotAny().isEmpty())
                        && mission.getPersonId() == null) {
                    if (!mission.getTagsNotAny().contains("ironshell")) mission.getTagsNotAny().add("ironshell");
                    if (!mission.getTagsNotAny().contains("eis_mission")) mission.getTagsNotAny().add("eis_mission");
                }
            }
            for (String illegal: Global.getSector().getFaction(Factions.HEGEMONY).getIllegalCommodities()) {
                if (!"hand_weapons".equals(illegal)) { //https://constitution.congress.gov/constitution/amendment-2/
                    Global.getSector().getFaction(IRONSTANDSETERNAL).makeCommodityIllegal(illegal);
                }
            }
            for (String hullMods : Global.getSector().getFaction(Factions.HEGEMONY).getKnownHullMods()) {
                if (!Global.getSector().getFaction(IRONSTANDSETERNAL).knowsHullMod(hullMods)) {
                    Global.getSector().getFaction(IRONSTANDSETERNAL).addKnownHullMod(hullMods);
                }
            }
            
            Global.getSector().addTransientListener(new MarketCheckTariffs());
            enforceHegemonyMinRel();
            if (getEISBooleanSetting("GreaterHegemony", true) && !eis_nex.isRandomRelationships()) {
                eis_nex.registerMarketTransferListener();
            }
            
            Global.getSector().addTransientListener(new MarketCheckTariffs3());
            if (Global.getSector().getMemoryWithoutUpdate().get("$EIS_taxburden") == null) {
                Global.getSector().getMemoryWithoutUpdate().set("$EIS_taxburden", 0f);
                Global.getSector().getMemoryWithoutUpdate().set("$EIS_BMTax", 0f);
                Global.getSector().getMemoryWithoutUpdate().set("$EIS_OMTax", 0f);
                Global.getSector().getMemoryWithoutUpdate().set("$EIS_BMHISTax", 0f);
                Global.getSector().getMemoryWithoutUpdate().set("$EIS_PayrollTax", 0f);
                Global.getSector().getMemoryWithoutUpdate().set("$EIS_WealthTax", 0f);
                Global.getSector().getMemoryWithoutUpdate().set("$EIS_MiscTax", 0f);
                Global.getSector().getMemoryWithoutUpdate().set("$EIS_taxespaid", true, 45f); //What's this about April 15th?
            }
            //if (Global.getSettings().getModManager().isModEnabled("capturecrew")) {Global.getSector().addTransientListener(new MarketCheckTariffs2());}
            if (eis_nex.isCorvusMode()) {
                //Global.getSector().addTransientListener(new MarketCheckTariffs4());
                Global.getSector().getListenerManager().addListener(new Amongus(), true);
            }
            if (getEISBooleanSetting("NoEISPlayer", false) && !(IRONSTANDSETERNAL.equals(eis_nex.getPlayerFactionId()) || "hegemony".equals(eis_nex.getPlayerFactionId()))) {
                /*Global.getSector().getFaction(Factions.HEGEMONY).getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_elsa.png");
                Global.getSector().getFaction(Factions.HEGEMONY).getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_judy.png");
                Global.getSector().getFaction(Factions.HEGEMONY).getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_trinh.png");
                Global.getSector().getFaction(Factions.HEGEMONY).getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_velma.png");*/
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.MALE).remove("graphics/portraits/eis_hegelin.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.MALE).remove("graphics/portraits/eis_richard.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.MALE).remove("graphics/portraits/eis_dong.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_audrey.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_elsa.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_hang.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_hegelina.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_hoa.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_hue.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_judy.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_ngoc.png");
		Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_phuong.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_rebecca.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_ritah.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_thu.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_tina.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_trinh.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_vang.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_velma.png");
                Global.getSector().getPlayerFaction().getPortraits(FullName.Gender.FEMALE).remove("graphics/portraits/eis_xuan.png");
            }
    }
    //Phased out for Better Colonies's SP improvement system.
    /*public static class MarketCheckTariffs4 extends BaseCampaignEventListener {
        MarketCheckTariffs4() {
            super(false);
        }
        
        @Override
        public void reportEconomyMonthEnd() {
            if (Global.getSector().getEconomy().getMarket("eis_chitagupta") != null && IRONSTANDSETERNAL.equals(Global.getSector().getEconomy().getMarket("eis_chitagupta").getFactionId())) {
                if (MathUtils.getRandomNumberInRange(1, 12) <= 2) {
                    for (Industry industry : Global.getSector().getEconomy().getMarket("eis_chitagupta").getIndustries()) {
                        if (industry.isImproved()) continue;
                        if (industry.canImprove() && industry.isFunctional() && !industry.isUpgrading() && !industry.isHidden()) {industry.setImproved(true);break;}
                    }
                }
            }
        }
    }*/
    
    public static class MarketCheckTariffs3 extends BaseCampaignEventListener {
        MarketCheckTariffs3() {
            super(false);
        }
        
        @Override
        public void reportShownInteractionDialog (InteractionDialogAPI dialog) {
            if (dialog != null && dialog.getInteractionTarget() != null && dialog.getInteractionTarget().getMemoryWithoutUpdate() != null) {
                if (dialog.getInteractionTarget().getMemoryWithoutUpdate().getBoolean("$EIS_YKWYD")) {
                    dialog.getOptionPanel().setEnabled(OptionId.CLEAN_DISENGAGE, false);
                    dialog.getOptionPanel().setTooltip(OptionId.CLEAN_DISENGAGE, Global.getSettings().getString("eis_ironshell", "EISStoryPointForceEngage"));
                    dialog.getOptionPanel().setTooltipHighlightColors(OptionId.CLEAN_DISENGAGE, Misc.getStoryOptionColor());
                    dialog.getOptionPanel().setTooltipHighlights(OptionId.CLEAN_DISENGAGE, Global.getSettings().getString("eis_ironshell", "EISStoryPointForceEngageHighlight"));
                }
            }
        }
    }

    /*private static class MarketCheckTariffs2 extends BaseCampaignEventListener {
        private MarketCheckTariffs2() {
            super(false);
        }

        @Override
        public void reportShownInteractionDialog (InteractionDialogAPI dialog) {
            if (dialog.getPlugin() instanceof CaptiveInteractionDialogPlugin) {
                for (EveryFrameScript script : Global.getSector().getScripts()) {
                    if (script instanceof LootAddScript) {
                        List<PersonAPI> Coolscript = ((LootAddScript) script).captiveOfficers;
                        for (int i=0;i<Coolscript.size();i++) {
                            if (Coolscript.contains(Global.getSector().getImportantPeople().getPerson("eiskimquy"))) {Coolscript.remove(Global.getSector().getImportantPeople().getPerson("eiskimquy"));}
                            if (Coolscript.contains(Global.getSector().getImportantPeople().getPerson("eisdarren"))) {Coolscript.remove(Global.getSector().getImportantPeople().getPerson("eisdarren"));}
                            if (Coolscript.contains(Global.getSector().getImportantPeople().getPerson("eisceleste"))) {Coolscript.remove(Global.getSector().getImportantPeople().getPerson("eisceleste"));}
                            if (Coolscript.contains(Global.getSector().getImportantPeople().getPerson("eissneed"))) {Coolscript.remove(Global.getSector().getImportantPeople().getPerson("eissneed"));}
                            if (Coolscript.contains(Global.getSector().getImportantPeople().getPerson("eisava"))) {Coolscript.remove(Global.getSector().getImportantPeople().getPerson("eisava"));}
                        }
                    }
                }
            }
        }
    }*/

    private static class MarketCheckTariffs extends BaseCampaignEventListener {
        private MarketCheckTariffs() {
            super(false);
        }

        @Override
        public void reportPlayerMarketTransaction(PlayerMarketTransaction transaction) {
           if (Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_taxburden") <= 40000000 && transaction.getSubmarket().getPlugin().isParticipatesInEconomy()) {
               if (transaction.getSubmarket().getSpecId().equals(Submarkets.GENERIC_MILITARY)|| transaction.getSubmarket().getSpecId().equals(Submarkets.SUBMARKET_OPEN)) {
                   Global.getSector().getMemoryWithoutUpdate().set("$EIS_taxburden", Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_taxburden")-(Math.abs(transaction.getCreditValue()*0.04f*transaction.getSubmarket().getTariff())));
                   Global.getSector().getMemoryWithoutUpdate().set("$EIS_OMTax", Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_OMTax")-(Math.abs(transaction.getCreditValue()*0.04f*transaction.getSubmarket().getTariff())));
               }
               if (transaction.getSubmarket().getPlugin().isBlackMarket() || transaction.getSubmarket().getSpecId().equals(Submarkets.SUBMARKET_BLACK)) {
                   if (eis_nex.isLoyalistRebellion(transaction.getMarket())) {
                            Global.getSector().getMemoryWithoutUpdate().set("$EIS_taxburden", Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_taxburden")-(Math.abs(transaction.getCreditValue()*0.08f)));
                            Global.getSector().getMemoryWithoutUpdate().set("$EIS_BMHISTax", Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_BMHISTax")-(Math.abs(transaction.getCreditValue()*0.08f)));
                    } else {
                        Global.getSector().getMemoryWithoutUpdate().set("$EIS_taxburden", Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_taxburden")+(Math.abs(transaction.getCreditValue()*0.1f)));
                        Global.getSector().getMemoryWithoutUpdate().set("$EIS_BMTax", Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_BMTax")+(Math.abs(transaction.getCreditValue()*0.1f)));
                   }
               }
           }
        }
        
        @Override
	public void reportEconomyTick(int iterIndex) { //Calculate all the taxation
            enforceHegemonyMinRel();
            if (Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_taxburden") <= 40000000) {
                float f = 1f / Global.getSettings().getFloat("economyIterPerMonth");
                CampaignFleetAPI playerFleet = Global.getSector().getPlayerFleet();
                // same per-head pay as vanilla CoreScript's monthly upkeep, including extended mode's multipliers
                int crewSalary = Global.getSettings().getInt("crewSalary");
                int marineSalary = Global.getSettings().getInt("marineSalary");
                if (Misc.isExtended()) {
                    crewSalary = (int) (crewSalary * Global.getSettings().getFloat("ext_crewSalaryMult"));
                    marineSalary = (int) (marineSalary * Global.getSettings().getFloat("ext_marineSalaryMult"));
                }
                float crewCost = playerFleet.getCargo().getCrew() * crewSalary * 0.1f * f;
                float marineCost = playerFleet.getCargo().getMarines() * marineSalary * f;
                float officersalary = 0;
                float adminsalary = 0;
                for (OfficerDataAPI od : playerFleet.getFleetData().getOfficersCopy()) {
                    float salary = Misc.getOfficerSalary(od.getPerson(), true); // 0.98.5: matches vanilla CoreScript's officer upkeep
                    if (salary <= 0) continue;
                    officersalary += salary * 0.05f * f;
                }
                for (AdminData data : Global.getSector().getCharacterData().getAdmins()) {
                    float salary2 = Misc.getAdminSalary(data.getPerson());
                    if (salary2 <= 0) continue;
                    adminsalary += salary2 * 0.1f * f;
                }
                float taxrefund = crewCost+marineCost+officersalary+adminsalary;
                if (Global.getSector().getPlayerFleet().getCargo().getCredits().get() >= 2500000f && MathUtils.getRandomNumberInRange(1, 5) <= 3) {
                    float wealthcredit = 0.000154f*Math.round(Global.getSector().getPlayerFleet().getCargo().getCredits().get())*f;
                    Global.getSector().getMemoryWithoutUpdate().set("$EIS_taxburden", Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_taxburden")+wealthcredit);
                    Global.getSector().getMemoryWithoutUpdate().set("$EIS_WealthTax", Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_WealthTax")+wealthcredit);
                    if ("hegemony".equals(Misc.getCommissionFactionId()) || "ironshell".equals(Misc.getCommissionFactionId()) || eis_nex.playerIsAlly()) {
                        if (Math.abs(Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_PayrollTax")) <= Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_WealthTax")+50000f) {
                            Global.getSector().getMemoryWithoutUpdate().set("$EIS_taxburden", Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_taxburden")-taxrefund);
                            Global.getSector().getMemoryWithoutUpdate().set("$EIS_PayrollTax", Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_PayrollTax")-taxrefund);
                        }
                    }
                } else {
                    if ("hegemony".equals(Misc.getCommissionFactionId()) || "ironshell".equals(Misc.getCommissionFactionId()) || eis_nex.playerIsAlly()) {
                        if (Math.abs(Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_PayrollTax")) <= Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_WealthTax")+50000f) {
                            Global.getSector().getMemoryWithoutUpdate().set("$EIS_taxburden", Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_taxburden")-taxrefund);
                            Global.getSector().getMemoryWithoutUpdate().set("$EIS_PayrollTax", Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_PayrollTax")-taxrefund);
                        }
                    }
                }
            }
            /*So we detect tax evasion?
            No...
                Oh...
            Maybe?*/
        }

        // Extended mode's officer combat pay (0.98.5) is charged straight after each engagement by
        // FleetEncounterContext, not through the monthly upkeep reportEconomyTick reads above. Same 5% refund as the
        // monthly officer salary, under the same commission check and cap. Vanilla accrues it for deployed and
        // retreated ships; Misc.getCombatPay is 0 outside extended mode and for anyone who isn't a player officer,
        // so both sides of the engagement can be summed as they are.
        @Override
        public void reportPlayerEngagement(EngagementResultAPI result) {
            if (result == null || !Misc.isExtended()) return;
            if (Global.getSector().getMemoryWithoutUpdate().getFloat("$EIS_taxburden") > 40000000) return;
            if (!("hegemony".equals(Misc.getCommissionFactionId()) || "ironshell".equals(Misc.getCommissionFactionId()) || eis_nex.playerIsAlly())) return;

            float combatPay = 0f;
            for (EngagementResultForFleetAPI side : new EngagementResultForFleetAPI[] {result.getWinnerResult(), result.getLoserResult()}) {
                if (side == null) continue;
                List<FleetMemberAPI> paid = new ArrayList<>(side.getDeployed());
                paid.addAll(side.getRetreated());
                for (FleetMemberAPI member : paid) {
                    combatPay += Misc.getCombatPay(member.getCaptain(), member);
                }
            }
            float refund = combatPay * 0.05f;
            if (refund <= 0f) return;

            MemoryAPI mem = Global.getSector().getMemoryWithoutUpdate();
            if (Math.abs(mem.getFloat("$EIS_PayrollTax")) <= mem.getFloat("$EIS_WealthTax") + 50000f) {
                mem.set("$EIS_taxburden", mem.getFloat("$EIS_taxburden") - refund);
                mem.set("$EIS_PayrollTax", mem.getFloat("$EIS_PayrollTax") - refund);
            }
        }
        
        // true while the annul block applies its drop to the other faction (see below), so that change is not handled again
        private static boolean applyingOtherFactionDrop = false;

        @Override
        public void reportPlayerReputationChange(String factionId, float delta) {
            if (applyingOtherFactionDrop) return;
            if (("hegemony".equals(factionId) || IRONSTANDSETERNAL.equals(factionId)) && (Misc.getCommissionFactionId() != null && (Misc.getCommissionFactionId().equals(IRONSTANDSETERNAL) || Misc.getCommissionFactionId().equals("hegemony"))) && !eis_nex.isRandomRelationships()) {
                if ((Global.getSector().getFaction("hegemony").getRelToPlayer().getRel() <= 0.251f || Global.getSector().getFaction("ironshell").getRelToPlayer().getRel() <= 0.251f) && delta <= -0.36f) {
                    List<IntelInfoPlugin> intels =  Global.getSector().getIntelManager().getIntel(FactionCommissionIntel.class);
                    for (IntelInfoPlugin intel : intels) {
                        FactionCommissionIntel commissionIntel = (FactionCommissionIntel) intel;
                        if (!commissionIntel.isEnding()) {
                            /*commissionIntel.setMissionResult(new MissionResult(-1, null));
                            commissionIntel.setMissionState(MissionState.COMPLETED);
                            commissionIntel.endMission();
                            commissionIntel.sendUpdateIfPlayerHasIntel(null, false);*/
                            if (Global.getSector().getCampaignUI().getCurrentInteractionDialog() != null || Global.getSector().getCampaignUI().isShowingDialog()) {
                                Global.getSector().getCampaignUI().getCurrentInteractionDialog().getTextPanel().addPara(Global.getSettings().getString("eis_ironshell", "eis_greaterhegemony_annul"), Misc.getNegativeHighlightColor());
                                Global.getSector().getIntelManager().addIntelToTextPanel(commissionIntel, Global.getSector().getCampaignUI().getCurrentInteractionDialog().getTextPanel());
                            }
                            // The same drop for the OTHER of the two only (the faction that caused it already took it), as a
                            // normal reputation change so the player sees it: the "relationship reduced" line in the open
                            // dialog, or a campaign message. adjustPlayerReputation reports back to this listener, so the
                            // guard keeps it from bouncing between the two factions.
                            String otherFactionId = "hegemony".equals(factionId) ? IRONSTANDSETERNAL : "hegemony";
                            CustomRepImpact otherImpact = new CustomRepImpact();
                            otherImpact.delta = delta;
                            otherImpact.limit = RepLevel.VENGEFUL;
                            InteractionDialogAPI openDialog = Global.getSector().getCampaignUI().getCurrentInteractionDialog();
                            TextPanelAPI otherText = openDialog != null ? openDialog.getTextPanel() : null;
                            applyingOtherFactionDrop = true;
                            try {
                                Global.getSector().adjustPlayerReputation(new RepActionEnvelope(RepActions.CUSTOM, otherImpact, otherText, true), otherFactionId);
                            } finally {
                                applyingOtherFactionDrop = false;
                            }
                            if (delta < 0f) {
                                Global.getSector().getFaction(IRONSTANDSETERNAL).adjustRelationship("hegemony", -delta);
                                Global.getSector().getFaction("hegemony").adjustRelationship(IRONSTANDSETERNAL, -delta);
                            }
                            
                            if (getEISBooleanSetting("GreaterHegemony", true)) {
                                eis_nex.createGreaterHegemonyIfNone();
                            }
                        }                          
                    }
                }
            }
            if (("hegemony".equals(factionId) || IRONSTANDSETERNAL.equals(factionId)) && !(Misc.getCommissionFactionId() != null && (Misc.getCommissionFactionId().equals(IRONSTANDSETERNAL) || Misc.getCommissionFactionId().equals("hegemony"))) && !eis_nex.isRandomRelationships()) {
                if (eis_nex.hegemonyAndIronShellAllied() && delta < 0) {
                    if (Global.getSector().getFaction("hegemony").getRelToPlayer().getRel() <= -0.5f) {
                        //Global.getSector().getFaction(IRONSTANDSETERNAL).setRelationship("player", Global.getSector().getFaction("hegemony").getRelToPlayer().getRel());
                        Global.getSector().getFaction(IRONSTANDSETERNAL).adjustRelationship("player", delta, RepLevel.HOSTILE);
                    } else if (Global.getSector().getFaction(IRONSTANDSETERNAL).getRelToPlayer().getRel() <= -0.5f) {
                        //Global.getSector().getFaction("hegemony").setRelationship("player", Global.getSector().getFaction(IRONSTANDSETERNAL).getRelToPlayer().getRel());
                        Global.getSector().getFaction(Factions.HEGEMONY).adjustRelationship("player", delta, RepLevel.HOSTILE);
                    }
                }
            }
        }
    }
    

    @Override
    public void onNewGameAfterEconomyLoad() {
        if (Global.getSector().getStarSystem("Naraka") != null) {
            Global.getSector().getStarSystem("Naraka").setBackgroundTextureFilename("graphics/backgrounds/eis_selkieperfectionCUnetnoiseLevel3tta.png");
        }
    }
    
    @Override
    public void onNewGameAfterTimePass() {
        if (!eis_nex.isRandomRelationships() && Global.getSector().getPlayerFaction().getRelationship(IRONSTANDSETERNAL) >= -0.05f && Global.getSector().getPlayerFaction().getRelationship(IRONSTANDSETERNAL) <= 0.05f) {
            Global.getSector().getFaction(IRONSTANDSETERNAL).setRelationship(Factions.PLAYER, Global.getSector().getPlayerFaction().getRelationship(Factions.HEGEMONY));
            // (Removed: a second line set Iron Shell's relationship with the player's commission faction to the player's
            // standing with the Hegemony, e.g. a Persean League commission made Iron Shell friendly with the League.)
        }
    }
}