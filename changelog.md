2.1.3
-Taxes now capture survival mode officer combat pay for its refund calculation (only while the player has a hegemony/IS commission/nex allied, as with officer/crew salary)
-Taxes now apply extended mode crew/marine salary multipliers for tax refund purposes
-Wealth tax threshold 5mil -> 2.5mil (was previously only 2.5mil in nex hard mode)
-(Nex) Valorous 7-dmod survival start migrated to the new survival option selector in nex 0.12.3d
-Various adjustments to ship logistics stats, generally mirroring midline fuel costs rather than low tech
-Indomitable burn 8->9, Dauntless burn 7->8

-Fixed a bug in the Iron Heritage elite skill which was causing drones to respawn too quickly
-Fixed an unintentional behavior in the Iron Heritage skill spawning drones for modules in some cross-mod situations
-Fixed a bug causing a crash in the vengeance deco weapon when another mod set system cooldown above the max
-Fixed a small bug with Hartley incorrectly re-offering the player a commission after recruited
-Fixed a small bug with Hartley's diktat mini-quest progression if the player completes the usurpers follow-up quest but has not yet begun the next section of the questline

2.1.2
Fixed the survival mode valorous start being overwritten by the main menu mission reward version
(main menu mission custom starts are still nex only)
(nex only) Main menu mission reward valorous now appears alongside the old base, dmodded version when unlocked rather than replacing it
Hanan Pacha now only gets irradiated once on game load (was being re-applied when removed via other mods)
Fixed a few other minor bugs

2.1.1
New ship! Get the Acheron and recruit Hartley through some new interactions with the Diktat questline. Start it after getting Hartley as a contact with 50 rep.

Misc:
Now has patchlib as a dependency
Nexerelin dependency removed - Kim Quy's two missions are (currently) locked without nexerelin
Minor pass on player option syntax (removed periods)
Minor pass on punctuation/wording
Iron Shell commission counts as a Hegemony commission for all vanilla hege comm checks (again, lots of updates needed for 0.98.5)
This includes for the diktat questline, where it functions identically to a Hegemony commission
Full pass on logistics stats/PPT of ships/weapons/wings, normalized some values to vanilla standards
Salary/DGP restoration cost pass for all hulls

Hartley:
[WIP] Now has a mini-questline, reactions to some vanilla events, and some unique rewards. Starts at 50 rep.
Moved his Illustrious (XIV) production unlock to 75 rep.

Charlotte:
New reward option, at high rep she may act like the new vanilla personnel officer, finding you officers to recruit.

Renown:
Increased shield radius slightly
DP 25 -> 28
Annihilation protocol no longer grants speed/maneuverability

Dauntless:
Removed Operation Center hullmod

Champion (XIV):
2x hybrid smalls -> energy
Ship system annihilation protocol -> high energy focus

Celestial Aster/Blossom:
Reverted 2.0.5 buffs to damage and ammo capacity
They keep the 2.0.5 buffs to missile speed and spread

Missions:
Pirate System Bounty inherits vanilla changes (180 days, increased bounty payout)
Spysat/Dead Drop inherit vanilla tuning values
Extract Operative - sp officer recruit now level 3, with no elite skills, now grants 100% bonus xp
Hartley recurring production contract now starts at 140% of base price (was 120%)

SURVIVAL MODE:
Custom survival starting ship (non-nex) with d-modded valorous.
This variant is available under "solo" options with nexerelin.
Balance changes:
Surplus ship mission no longer offers ships with built-in aquila reactor
Charlotte's recruit now costs SP
Hartley's flagship costs more SP
"Matching Vanilla" Survival Adjustments:
Surplus ship uses vanilla survival tuning for ship price multi (2x + hull size multi)
Hartley production contract credit limit up 5x in survival (to account for the 5-8x ship price multi)
Hartley xiv conversion prices use survival price multis

Bugfixes:
Now throws an error on startup if you have multiple versions of Iron Shell enabled
Fixed a bug during diktat questline where a raid listener was not nullchecking a market

2.1.0
Updated to 0.98.5

Bug/minor fixes
Now requires magiclib 1.6.1
Reworked portraits to new 0.98.5 formatting (player/faction split)
Fixed issue with 0.98.5 changing officer salary calls
Vanagloria Ionized Armor no longer can activate during another ship system
Changed Iron Heritage drone ai with the new magiclib fighterAIformation, so they now behave identically to built-in ones
Updated hullmods with new magiclib incompatible hullmods
Add some nullchecks on cross-mod hulls
(mostly just a hardening thing if those hulls get removed, Ceres was on armaa 3.2.5 lol)

2.0.6
Charlotte has a new flagship, the Retaliator, which is obtained when she is recruited.
If you update mid-save and have already recruited her, talk to her again to get it.

Vanguard (XIV) DP 6->5 (vanilla Vanguard is going from 6->4 in 0.98.5)
Ship prices adjusted down a bit.
Hartley is now able to become a contact without a comm by beating him in a duel.
Aquila Reactor no longer slottable on phase ships (previously had an unclear self-nerf).
One-time Aquila Reactor tweaked, now uses an item, no longer requires a dock or S-mod to work.
This item will automatically go in your inventory if you had the "1-use" available previously. If the hullmod is removed, you get it back.

New/updated descriptions for Vanguard, Relentless, Indomitable, Renown.
Fixed some grammar/description issues.
Fixed an issue when migrating a save from the forum version to Eternal due to a missing Nex faction plugin.
Fixed a crash with Avaritia not null-checking that its ship system exists.
Fixed some extra harmless files hanging out in the jar.
Fixed XIV Legion BP sharing not working for Ava's reward.
Dauntless/Illust no longer buyable by Nex agents.

2.0.5
-\[buff] Celestial blossom/aster spread reduced. Increased max ammo, top speed, and damage.
-\[nerf] Azalean lance refire delay 5s -> 6s (-17% less dps, from 276 to 230)
-Annihilation Protocol speed buff duration 6s -> 3s, speed 20 -> 40 (intended to be power neutral)
-Relentless sprite updated.

\-Added deco lights to Indomitable.

CONTACT MISSION BALANCING
-Lowered rep payout for the lowest level bounties from 8 to 6. Smoothed out rep to difficulty scaling
-Ava and charlotte bounties start at a lower difficulty closer to vanilla
-Lowered rep payout for dead drops from 8 to 6
-Extraction missions now stop timer once operative is extracted to match vanilla
-Pirate system bounties now 120 days to match vanilla
-Hartley production contract rep now scales by credits spent on the order
-Surplus ship mission weightings flattened a bit

BUGFIXES
-Fixed a bug with AOTD QOL where it's rebuilding of contact menus allowed for infinite tax-paying
-Fixed some duplicated rules line with vanilla hege comm integration
-Fixed some random variant issues
-Fixed some edge case bugs

2.0.4
MISC
-Iron Shell military markets now sell Iron Shell weapons and wings far more frequently.
-The "iron heritage" skill now deploys 2 Gunshield drones around XIV ships without drones.
-Iron Shell commission now prevent hegemony AI inspection crisis and crisis progress.
-Disabled bespoke Audacious auto-escort AI behavior. Can be re-enabled with a lunalib toggle.
-Added a few extra dialog options to Kim/Hartley to explain some otherwise-missable faction mechanics.
-Fixed/added a bunch of hullmod codex descriptions.
-Renown burn 8->9
-Bar event pointing to ava now shouldn't fire in the galatia system in case someone with nex installed selects the tutorial start for some reason

REWARD/MISSION CHANGES
-Adjusted rep thresholds and mission probabilities. You now see some missions at lower rep thresholds.
-Bounties reworked. Each contact now offers a different set of difficulties and factions. Generally these now start harder and scale less. Range of offered bounties soft-caps, no more 40LY bounties.
-Contact reputation gains from missions buffed. Bounties received the heaviest buff. Most went from +5 to +8. Bounties now start at +8 and scale up.
-Pirate system bounty rep gains adjusted. Now scale with fleet size killed. Most noticeable when killing large fleets and stations. Less than 10fp killed at a time rewards no rep (anti- re-engage spamming measures)
-Confiscated commodity, production contract are no longer offered as contact missions.
-Once hartley is a contact, he will permanently offer recurring nanoforge production.
-Dauntless/Illustrious now cannot be sold on markets/custom production at game start.
-Dauntless/Illustrious rep rewards now unlock the sale on markets/custom production as well as a discount on hartley's custom production. No longer offer to sell the ship at half off.
-Caeda Celeste AI core turn in rep 50->200%, payout unchanged
-Contacts now add themselves over-contact-cap automatically.
-Charlotte now only offers Iron Shell missions when recruited as well.

2.0.3

\-Save compat
-Mod ID has changed. This is due to multiple other mods hard-coded disabling of their own dialog options if Iron Shell was present.
-Modified annihilation protocol AI, now does not burn uses for speed under AI control.
-Fixed a sentinel interaction in rules.

2.0.2

\-Fixed a crash on new game with certain cross-mod industries
-Fixed Relentless not having its Gunshield drones
-Fixed a jar size issue (oops)
-Added a fallback recruit option for Hartley if "Operation World Above" is failed (beat him in a duel).
-Fixed some variants

2.0.1

\-Fixed a crash with the pirate bounty contact mission

\-Fixed some missing string issues with various contact missions

2.0.0: ETERNAL IRON SHELL Prerelease

New ship - Dauntless (XIV)
New ship - Illustrious (XIV)

\-Various edits to character writing, dialog, and interactions.
-Contact rewards adjusted:
-Ava now grants a second round of training, granting a reworked elite upgrade to the Iron Heritage skill, as well as a ship reward.
-Charlotte is now finally recruitable, with the new Decisive Strike skill, a hybrid energy weapon mastery, on top of Iron Heritage.
-Hartley now has a "XIV hull conversion" reward, letting you turn Champion and Eradicator into their XIV variants, as well as a ship reward.
-Caeda has a new reward based around a certain set of automated XIV vessels.
-Added an inactive gate to Naraka. (requires new save)
-Chitagupta texture updated. Now with 100% more pink. (requires new save)
-Iron shell comission now has identical functionality for vanilla hegemony comission checks.
-Iron shell now piggybacks nanoforge quality off of the hegemony.

\-Slightly reworked raid response fleets. Can now story point flee all besides Chico response fleet.
-Added new special non-sp and sp flee options to Ava's previously un-sp-able Chico raid response fleet.
-Barracuda Balance Container: weight 100000 -> 1000000 (but also removed mission\_item tag, so it's removable from your cargo hold now)
-Greater Hegemony (perma alliance) toggle, and noEISplayer (portraits) to lunalib settings rather than in settings.json



SHIPS:

Tyrant
-Weapon arcs adjusted
-shield eff 1.2 -> 1.0
-OP 325 -> 310
-gained HBI
-fluxthrower built-in removed
-prow hardpoint -> large composite

Vengence
-2 small ballistic -> medium energy
-Aft med ballistic -> hybrid
-shield eff 1.0 -> 0.8
-Flux diss 450 -> 600
-OP 160 -> 180
-Speed 75->80
-now has missile microforge built in
-Removed debuff for a mis-timed system usage.
-Buff for a successful parry changed, now is a 4 second, 50% ROF boost.
-Revengeance ship system cooldown now benefits from system cooldown buffs such as system expertise.
-No longer grants flux capacity when using neural interface.

Audacious
-3 small ballistic -> hybrid
-Audacious relay hullmod 25% shield bonus -> 10% shield bonus within 1000su of a Vengence
-shield eff 1.1 -> 0.8
-flux cap 6000->5500
-No longer grants flux dissipation when using neural interface

Renown
-"Renown Mounts" hullmod removed
-Prow large energy hardpoint -> large synergy
-Now has a similar "cramped hull" hull mod to the indomitable. Mounting both a large missile and medium missile will incur debuffs.
-Added 1 gunshield wing as a built in fighter
-Speed 75->80

Courageous
-Flux capacity 2100 -> 3000
-Flux dissipation 180 -> 200
-Armor 500 -> 400
-System: now deals HE -> energy damage with values matching termination sequence.

Valorous
-Fixed a major bug that resulted in the shield effectiveness on parry to be an 80% buff (5x less shield damage taken) rather than the displayed 20%.
-Shield damage reduction on parry buffed from 20% to 30% (this is a major functional nerf combined with the bugfix)
-Removed converted hanger option
-Ammo regen now applies without converted hanger
-Rapid ammo feeder buff now is all non-missile weapons (slots unchanged, just now supports "hybrids that count as energy")
-System regen speed buffs are now 100% effective - removed previous sysex debuff
(the bugfix is a major change, the ship may need to be buffed in the future as a result)

Skysplitter (XIV)
-(DP), supplies/rec, supplies/mo 35 -> 40



FIGHTERS:
-All fighter wings have been overhauled
-Iron Shell fighters are now primarily treated as premium variants of their vanilla counterparts



WEAPONS:

Azalean Lance
-added USE\_LESS\_VS\_SHIELDS hint
-adjuststed damage/flux, now has 276 dps @ 1.0 flux eff
-Adjusted coolup/cooldown, now should be more effective at breaking armor

Superheavy needler
-Reworked, no longer an ammo weapon
-Now fires a 60 round burst at double the rate of fire.
-Damage per projectile 65->50
-Refire delay now 6sec
-Flux/dam 0.77->0.8
-Sustained dps now 500
-OP 28->25
-Accuracy very poor -> medium (similar to light/heavy needler)
Note: this weapon was originally made before the vanilla storm needler became an ammo weapon. As a result, it became a worse version of the storm needler. This change aims to return it to being the heavy burst option, while storm needler has signifigantly higher sustained dps on ships with expanded magazines.

Celestial aster/blossom
-OP reduced from 12/28 to 10/22
-Damage per shot increased from 900 to 1000

Lunar rose MIRV
-Range increased from 1500 -> 2000



HULLMODS:

Missile Microforge
-Now no longer pauses when overloaded/venting/high flux
-Removed eradicator-specific microforge nerf, now same for all hulls.

Vanagloria Ionized Armor
-Remade into a magic subsystem
-Now may be installed on civilian/frigates, no longer can be installed on phase ships
-Removed a formula adjusting recharge time, now a fixed 20 seconds.
-Duration is now 3s for all hull sizes
-Removed smod bonus of -25% recharge, now has smod penalty of +25% recharge
-Adjusted cost to 8/12/20/30 OP

Gula Tandom Warheads
-Completely reworked. Now buffs non-guided missile rof, speed, regen.
-Smod effect now applies these bonuses to fighters regardless of guidance, and increases speed of autoforge.

Avaritia Capacity Overhaul
-S-mod bonus changed to 10% vent rate
-Buff duration is now 3s for all hull sizes, previously 2/2.25/2.5/3s
-Now may be mounted on capital ships

Aquila Reactor
-hullmod OP cost adjusted, now matches ITU



SYSTEMS:

Anihihilation protocol (Skysplitter XIV/Renown system)
-Max uses 1->2
-Charge up/down 0.5->0.25s, duration 5s->6s (total duration 6s->6.5s)
-Adjusted effect to match description:
-Ballistic ROF now expires alongside energy damage after 3s (previously remained at half strength for remaining system duration)
-Damage boost now correctly stays on for 3s of the active duration (previously only 2.5s)
-Ballistic flux reduction now properly offsets ROF increase

Damper subfield (XIV mora system)
-System reworked. Now reduces damage taken by 40% for the ship and fighters (was 50% for fighters only)
-No longer uses charges. Cooldown remains 20s
-Active duration now 3s (was 6s)
-Visual effect adjusted, now more closely matches damper field.

Jump thruster (audacious/endeavor system)
-No longer has a 0.5s delay. SFX adjusted.
-Jump adjusted to approximately 1.5x the strength
-Forward movement now matches lateral movement. Reverse movement is still less effective.



MISC:
-Fixed the Indomitable supership start not correctly giving free built-in Vanagloria Ionized Armor
-Updated main menu mission descriptions to make it more clear what the custom starts they grant are.



1.183.5b: Patch Notes (discord)

\-Fixed version checker files. Maybe. idkkkk

\-\[Buff] Switched Rampage Drive system to Burn Drive AI; decision-making \& survivability is improved

* Affects: Vanguard (XIV), Relentless, Indomitable



Indomitable

\-\[Buff] Adjusted AI to encourage missile use



Champion (XIV)

\-\[Buff] Ordnance points increased from 170 to 190

\-\[Buff] Flux dissipation increased from 550 to 650

\-now matches upcoming vanilla Champ buffs



Renown

\-\[Buff] Top speed increased from 65 to 75

\-\[Buff] Ordnance points increased from 155 to 165

\-\[Buff] Flux dissipation increased from 450 to 550

\-this ship is heavily based off of Champion, so she gets some buffs as well. Speed increased to (partially..) compensate for the loss of built-in Aquila.



1.183.5a: Patch Notes (discord)

Flagellator

\-replaced with Relentless-class heavy destroyer

\-The updated ship is too far removed from the original Flagellator to really be considered a reskin

\-Old flagellator (XIV) sprites may be freely used by anyone for any starsector project



Relentless

\-\[Buff] mounts \& layout drastically improved

\-\[Buff] Shield arc raised from 90 to 120

\-\[Buff] flux dissipation increased from 300 to 350

\-\[Nerf] DP raised from 10 to 12

\-\[Nerf] Removed modular fighter bay

\-\[Nerf] Removed built-in PD drones

\-Adjusted variants



Vanguard

\-\[Buff] Added built-in Armored Weapon Mounts

\-\[Note] As the baseline Vanguard is being reduced to 4 DP in the upcoming 0.98.5 update, the Iron Shell variant is being treated as a more premium option with drastically improved survivability



Tyrant

\-Adjusted variants

\-\[Buff] Ordnance Points increased from 310 to 325

\-Removed built-in Aquila Reactor Protocol hullmod

\-should be more flexible re: fleet composition



Renown

\-Adjusted variants

\-\[Buff] Ordnance Points increased from 145 to 155

\-Removed built-in Aquila Reactor Protocol hullmod



\-\[Nerf] Cooldown added to Rampage drive

\-\[Nerf] Rampage Drive charge count reduced from 2 to 1

\-\[Buff] Rampage Drive can now be cancelled

\-Added Rugged Construction to Indomitable-class cruiser

\-god's most suicidal soldier

\-Gunblade-class PD replacement time reduced from 18 to 10 seconds to match 0.98 terminator drone changes

\-Updated Celestial's Aster weapon sprite

\-Fixed Amity fighter engine \& weapon visuals

