/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.PracticeSession;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulBound;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulFusion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulFusionTraitState;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulFusionBleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulDomainMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.SoulDomain;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SoulSoldiers;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.SoulTether;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.ExchangeTestLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SoulRemnant;
import com.shatteredpixel.shatteredpixeldungeon.levels.TutorialLevel;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.services.exchange.StationRules;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSoulOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSoulInfo;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.noosa.Visual;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SoulOrb extends Artifact {

	public static final String AC_HELP = "HELP";

	public static final String AC_HARVEST = "HARVEST";
	public static final String AC_SUMMON = "SUMMON";
	public static final String AC_PARK = "PARK";
	public static final String AC_MANAGE_EXCHANGE = "MANAGE_EXCHANGE";
	public static final String AC_RECALL = "RECALL";
	public static final String AC_DIRECT = "DIRECT";
	public static final String AC_ABSORB = "ABSORB";
	public static final String AC_MERGE = "MERGE";
	public static final String AC_FUSE = "FUSE";
	public static final String AC_UNFUSE = "UNFUSE";
	public static final String AC_SOUL_SKILL = "SOUL_SKILL";

	private static final int INITIAL_CHARGE = 3;
	private static final int MAX_CHARGE = 10;
	private static final int TURNS_PER_CHARGE = 30;
	private static final int HARVEST_COST = 1;
	private static final int NO_REPLACEMENT = -1;
	private static final int BASE_ATTEMPT_XP = 2;
	private static final int BASE_SUCCESS_XP = 4;
	private static final int BASE_XP_TO_LEVEL = 10;
	private static final int XP_STEP_PER_LEVEL = 3;
	private static final int FUSION_COST = 1;

	private static final String ITEM_LEVEL = "level";
	private static final String EXP = "exp";
	private static final String CHARGE = "charge";
	private static final String PARTIAL_CHARGE = "partialcharge";
	private static final String SOUL_IMPRINTS = "soul_imprints";
	private static final String RESTORE_ALLOWANCE = "restore_allowance";
	private static final String ACTIVE_RESTORE_ALLOWANCE = "active_restore_allowance";
	private static final String SOUL_ANCHOR = "soul_anchor";
	private static final String SOUL_ANCHOR_DEPTH = "soul_anchor_depth";
	private static final String SOUL_ANCHOR_BRANCH = "soul_anchor_branch";
	private static final String SOUL_ANCHOR_POS = "soul_anchor_pos";

	private final ArrayList<SoulImprint> soulImprints = new ArrayList<>();
	private final SoulSkillAction soulSkillAction = new SoulSkillAction();

	// The cross-floor Bond Leap anchor is pure data: at most one exists, it occupies
	// one storage slot while present, and it never occupies an active-soldier slot.
	private boolean hasSoulAnchor = false;
	private transient long anchorRevision;
	private int soulAnchorDepth = 0;
	private int soulAnchorBranch = 0;
	private int soulAnchorPos = 0;

	{
		image = ItemSpriteSheet.ARTIFACT_SOUL_ORB;

		levelCap = 10;
		chargeCap = INITIAL_CHARGE;
		charge = INITIAL_CHARGE;
		partialCharge = 0;
		exp = 0;

		levelKnown = true;
		cursedKnown = true;
		cursed = false;
		unique = true;
		bones = false;

		defaultAction = AC_HARVEST;
	}

	enum HarvestResult {
		INVALID,
		SUCCESS,
		FAILURE,
		FAILURE_EXHAUSTED
	}

	enum SoulActionResult {
		INVALID,
		SUCCESS,
		NO_SPACE,
		// A pick which the roster no longer supports, as opposed to a roster which
		// has nothing to offer at all. Only the selection windows produce it.
		CONDITIONS_CHANGED
	}

	enum DirectResult {
		SUCCESS,
		INVALID_TARGET,
		CONDITIONS_CHANGED
	}

	enum FusionResult {
		SUCCESS,
		INVALID,
		CONDITIONS_CHANGED,
		NO_CHARGE,
		COOLDOWN,
		OTHER_ACTIVE,
		TOO_FAR
	}

	enum SoulSkillResult {
		SUCCESS,
		CANCELLED,
		INVALID,
		CONDITIONS_CHANGED,
		COOLDOWN,
		NO_RESOURCE
	}

	public int currentCharge() {
		return charge;
	}

	public int maxCharge() {
		return chargeCap;
	}

	// Exact practice-item authority follows this Orb through native unequip, drops and restores.
    private com.shatteredpixel.shatteredpixeldungeon.PracticeSession.Session fusionPracticeOwner;

    private boolean fusionPracticeOrb() {
        return com.shatteredpixel.shatteredpixeldungeon.FusionTestState.active(fusionPracticeOwner);
    }

	public int soulCapacity() {
		return fusionPracticeOrb() ? 20
                : baseSoulCapacity() + broadVesselBonus();
	}

	private int baseSoulCapacity() {
		return 1 + level() / 3;
	}

	private int broadVesselBonus() {
		Hero hero = Dungeon.hero;
		if (hero == null) {
			return 0;
		}
		// The raw iterator covers equipped items and every nested backpack item and
		// intentionally ignores Lost Inventory. Only this exact owned Orb benefits.
		for (Item item : hero.belongings) {
			if (item == this) {
				return hero.pointsInTalent(Talent.BROAD_VESSEL);
			}
		}
		return 0;
	}

	public int storedSoulCount() {
		return soulImprints.size();
	}

	public List<SoulImprint> soulImprints() {
		return Collections.unmodifiableList(soulImprints);
	}

	/** Append only through the one-shot authority held by native isolated fresh initialization. */
	public void initializeIsolatedSoldier(
			com.shatteredpixel.shatteredpixeldungeon.IsolatedTestState.FreshSoldierPermit permit ) {
		if (permit == null) throw new IllegalArgumentException("fresh soldier permit required");
        addFreshSoldier(permit.consume(this));
    }

    /** Only the build lab's one-use fresh initialization can create its two READY imprints. */
    public void initializeBuildSoldiers(com.shatteredpixel.shatteredpixeldungeon.BuildTestState.FreshSoldiers permit) {
        if (permit == null) throw new IllegalArgumentException("fresh build permit required");
        IsolatedSoldierPresets.Preset preset = permit.consume(this);
        addFreshSoldier(preset);
        addFreshSoldier(preset);
    }

    public void initializeFusionSoldiers(com.shatteredpixel.shatteredpixeldungeon.FusionTestState.FreshSoldiers permit) {
        java.util.List<IsolatedSoldierPresets.Preset> presets = permit.consume(this);
        fusionPracticeOwner = com.shatteredpixel.shatteredpixeldungeon.PracticeSession.capture();
        for (IsolatedSoldierPresets.Preset preset : presets) addFreshSoldier(preset);
    }

	/** Swap the loaned roster only on arrival in the corresponding tutorial room. */
	public void prepareTutorialRoster(TutorialLevel course) {
		Hero hero = Dungeon.hero;
		if (course == null || course != RegularLevel.soulIntroLevel() || !isEquipped(hero)
				|| !course.preparingSubclass(hero.subClass)) return;
		endFusionInternal(hero);
		discardAllOwnedSoldiers();
		if (hero.subClass == HeroSubClass.SOULBINDER) {
			addFreshSoldier(IsolatedSoldierPresets.require(Guard.class, 0));
		} else {
			Buff.detach(hero, SoulFusion.Cooldown.class);
			level(Math.max(3, level())); // two ordinary storage slots
			IsolatedSoldierPresets.Preset scorpio = IsolatedSoldierPresets.require(Scorpio.class, 0);
			addFreshSoldier(scorpio);
			addFreshSoldier(scorpio);
		}
		charge = chargeCap;
		updateQuickslot();
	}

    public void clearArmorPracticeRoster(TutorialLevel course) {
        if (course != null && course.teachingArmor() && isEquipped(Dungeon.hero)) {
            discardAllOwnedSoldiers();
        }
    }

    /** Place one owned soldier during generation, before switchLevel registers the floor's actors. */
    public void placeExchangeTestBat(ExchangeTestLevel arena) {
        if (!PracticeSession.exchangeTest() || Dungeon.level != null || Dungeon.depth != 1
                || Dungeon.branch != 0 || !isEquipped(Dungeon.hero) || !soulImprints.isEmpty()) return;
        addFreshSoldier(IsolatedSoldierPresets.require(Bat.class, 0));
        SoulImprint imprint = soulImprints.get(0);
        Mob bat = imprint.heldSoldier();
        bat.pos = arena.batCell();
        SoulSoldiers.defendPos(bat, bat.pos);
        bat.buff(SoulBound.class).arriveAtDefendPos();
        imprint.activate(bat);
        arena.mobs.add(bat);
    }

    public Mob lendPracticeScorpio(TutorialLevel course, int post) {
        if (course == null || !course.teachingArmor() || !isEquipped(Dungeon.hero)) return null;
        boolean hadParkedSoldier = parkedImprint() != null;
        discardAllOwnedSoldiers();
        if (hadParkedSoldier) refreshParkedSight();
        if (!isValidSpawnCell(Dungeon.hero, post)) return null;
        addFreshSoldier(IsolatedSoldierPresets.require(Scorpio.class, 0));
        SoulImprint imprint = soulImprints.get(0);
        Mob scorpio = imprint.heldSoldier();
        addSoldier(scorpio, post, Actor.TICK);
        imprint.activate(scorpio);
        SoulBound bound = scorpio.buff(SoulBound.class);
        bound.defendPos(post);
        bound.arriveAtDefendPos();
        updateQuickslot();
        return scorpio;
    }

    private void addFreshSoldier(IsolatedSoldierPresets.Preset preset) {
		boolean previousDisplays = GameScene.updateItemDisplays;
		Random.pushGenerator(0x534F554CL);
		try {
			SoulImprint imprint = new SoulImprint(preset.species(), preset.sourceName(),
					SoulSoldiers.soulPower(preset.species()), SoulImprint.State.READY);
			for (int rank = 1; rank <= preset.rank(); rank++) {
				for (int duplicate = 0; duplicate < rank; duplicate++) imprint.bankDuplicateForRankUp();
			}
			Mob soldier = SoulSoldiers.create(preset.species(), imprint.rank());
			if (soldier == null) throw new IllegalStateException("Cannot initialize " + preset.id());
			imprint.recall(soldier);
			soulImprints.add(imprint);
		} finally {
			Random.popGenerator();
			GameScene.updateItemDisplays = previousDisplays;
		}
	}

	// Imprint growth is the Soulbinder's subclass identity. This deliberately ignores hero and Orb
	// levels as well as the Soulcaster progression version: an old Soulbinder may still grow souls,
	// while a fresh uncommitted Soulcaster and every Soul Commander may not. Existing rank and banked
	// progress remain data on the imprint and are never reduced by this permission check.
	public static boolean canAdvanceSoulImprintRank( Hero hero ) {
		return hero != null
				&& hero.heroClass == HeroClass.SOULCASTER
				&& hero.subClass == HeroSubClass.SOULBINDER;
	}

	// A live anchor consumes exactly one storage slot, so the space available for a
	// stored imprint is the capacity minus the stored souls minus that slot. This is
	// the single definition every storage check below defers to, and it is pure.
	private boolean storageFull() {
		return storedSoulCount() + (hasSoulAnchor ? 1 : 0) >= soulCapacity();
	}

	public long soulAnchorRevision() { return anchorRevision; }

	public boolean hasSoulAnchor() {
		return hasSoulAnchor || parkedImprint() != null;
	}

	public int soulAnchorDepth() {
		SoulImprint parked = parkedImprint();
		return parked == null ? soulAnchorDepth : parked.parkedDepth();
	}

	public int soulAnchorBranch() {
		SoulImprint parked = parkedImprint();
		return parked == null ? soulAnchorBranch : parked.parkedBranch();
	}

	public int soulAnchorPos() {
		SoulImprint parked = parkedImprint();
		return parked == null ? soulAnchorPos : parked.parkedPos();
	}

	// Plants the single cross-floor anchor as pure data. It never touches a soldier,
	// an active slot, charge or a cooldown. It is refused when there is no free
	// storage slot and when an anchor already exists, so at most one ever lives.
	public boolean plantSoulAnchor( int depth, int branch, int pos ) {
		if (hasSoulAnchor() || !isValidAnchor(depth, branch, pos) || storageFull()) {
			return false;
		}
		anchorRevision++;
		hasSoulAnchor = true;
		soulAnchorDepth = depth;
		soulAnchorBranch = branch;
		soulAnchorPos = pos;
		return true;
	}

	// Rewrites the existing anchor in place. Only ever called on an exchange, so it
	// requires an anchor already present and never grows storage.
	public boolean moveSoulAnchor( int depth, int branch, int pos ) {
		if (!hasSoulAnchor() || !isValidAnchor(depth, branch, pos)) {
			return false;
		}
		anchorRevision++;
		SoulImprint parked = parkedImprint();
		if (parked != null) parked.moveParkedPoint(depth, branch, pos);
		else {
			soulAnchorDepth = depth;
			soulAnchorBranch = branch;
			soulAnchorPos = pos;
		}
		refreshParkedSight();
		return true;
	}

	public void clearSoulAnchor() {
		// Compatibility API denotes the first point, never every parked soldier.
		releaseExchangePoint(parkedImprint());
	}

	private static boolean isValidAnchor( int depth, int branch, int pos ) {
		return depth >= 1 && depth <= 30 && branch >= 0 && pos >= 0;
	}

	public SoulImprint parkedImprint() {
		for (SoulImprint imprint : soulImprints)
			if (imprint.state() == SoulImprint.State.PARKED) return imprint;
		return null;
	}

	/** Parked limits never alter the combat cap or discard restored soldiers. */
	public int parkedLimit(Hero hero) { return 1 + hero.pointsInTalent(Talent.EXTENDED_BOND); }
	public List<SoulImprint> parkedImprints() {
		List<SoulImprint> result = new ArrayList<>();
		for (SoulImprint imprint : soulImprints) if (imprint.state() == SoulImprint.State.PARKED) result.add(imprint);
		return result;
	}
	public boolean hasLegacySoulAnchor() { return hasSoulAnchor; }
	public int legacyAnchorDepth() { return soulAnchorDepth; }
	public int legacyAnchorBranch() { return soulAnchorBranch; }
	public int legacyAnchorPos() { return soulAnchorPos; }
	public boolean ownsParked(SoulImprint imprint) {
		return imprint != null && soulImprints.contains(imprint) && imprint.state() == SoulImprint.State.PARKED;
	}
	public boolean moveExchangePoint(SoulImprint imprint, int depth, int branch, int pos) {
		if (!isValidAnchor(depth, branch, pos) || (imprint == null ? !hasSoulAnchor : !ownsParked(imprint))) return false;
		anchorRevision++;
		if (imprint == null) { soulAnchorDepth = depth; soulAnchorBranch = branch; soulAnchorPos = pos; }
		else imprint.moveParkedPoint(depth, branch, pos);
		refreshParkedSight();
		return true;
	}
	public boolean releaseExchangePoint(SoulImprint imprint) {
		if (imprint == null ? !hasSoulAnchor : !ownsParked(imprint)) return false;
		anchorRevision++;
		if (imprint == null) { hasSoulAnchor = false; soulAnchorDepth = soulAnchorBranch = soulAnchorPos = 0; }
		else imprint.releaseParked();
		refreshParkedSight();
		updateQuickslot();
		return true;
	}
	private static void refreshParkedSight() {
		GameScene.refreshParkedSoul();
		if (Dungeon.level != null && Dungeon.hero != null) {
			Dungeon.observe(); GameScene.updateFog();
		}
	}
	/** Radius-one scouting uses native shadow casting, including opaque doors and corners. */
	public static void addParkedSight(Level level, boolean[] sight) {
		if (level != Dungeon.level) return;
		SoulOrb orb = ownedAnchorOrb(Dungeon.hero);
		if (orb == null) return;
		boolean[] local = new boolean[9], blocking = new boolean[9];
		for (SoulImprint imprint : orb.parkedImprints()) {
			if (imprint.parkedDepth() != Dungeon.depth || imprint.parkedBranch() != Dungeon.branch
					|| !level.insideMap(imprint.parkedPos())) continue;
			int point = imprint.parkedPos();
			for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++)
				blocking[(dy + 1) * 3 + dx + 1] = level.losBlocking[point + dy * level.width() + dx];
			com.shatteredpixel.shatteredpixeldungeon.mechanics.ShadowCaster.castShadow(1, 1, 3, local, blocking, 1);
			for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++)
				if (local[(dy + 1) * 3 + dx + 1]) {
					int cell = point + dy * level.width() + dx;
					sight[cell] = true; level.visited[cell] = true;
				}
		}

	}

	public String parkedDescription() {
		SoulImprint imprint = parkedImprint();
		return parkedDescription(imprint);
	}

	public String parkedDescription(SoulImprint imprint) {
		return imprint == null ? "" : rankedRosterName(imprint) + " — " + stateDescription(imprint);
	}

	private boolean canPark(Hero hero) {
		return hero != null && hero == Dungeon.hero && isEquipped(hero)
				&& hero.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.soulcaster.BondLeap
				&& hero.belongings.armor() instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
	}

	public void showParkSelection(Hero hero) {
		if (!StationRules.allowed(Dungeon.level, Dungeon.depth, Dungeon.branch)) {
			GLog.w(Messages.get(this, "park_floor_blocked"));
			return;
		}
		if (!canPark(hero) || parkedImprints().size() >= parkedLimit(hero)) {
			GLog.w(Messages.get(this, "park_unavailable"));
			return;
		}
		if (((com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor) hero.belongings.armor()).charge < 5f) {
			GLog.w(Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor.class, "low_charge")); return;
		}
		final ParkChoices choices = new ParkChoices(hero);
		GameScene.show(new WndSoulOptions(new ItemSprite(this), Messages.get(this, "ac_park"),
				Messages.get(this, "park_prompt"), choices.rows.options()) {
			@Override protected boolean boundedLayout() { return true; }
			@Override public void onBackPressed() { choices.consumed = true; super.onBackPressed(); }
			@Override protected boolean enabled(int index) { return choices.rows.enabled(index); }
			@Override protected void onSelect(int index) {
				boolean success = choices.select(index);
				if (!choices.rows.isCancelRow(index)) {
					GLog.i(Messages.get(SoulOrb.this, success ? "park_success" : "conditions_changed"));
				}
			}
		});
	}

	class ParkChoices {
		final Hero hero;
		final Level level;
		final Object armor, ability;
		final int depth, branch, pos, slot = GamesInProgress.curSlot;
		final RecallChoices rows = recallChoices();
		final Map<SoulImprint, Mob> soldiers = new HashMap<>();
		final Map<SoulImprint, Integer> positions = new HashMap<>();
		boolean consumed;
		ParkChoices(Hero hero) {
			this.hero = hero; level = Dungeon.level;
			armor = hero.belongings.armor(); ability = hero.armorAbility;
			depth = Dungeon.depth; branch = Dungeon.branch; pos = hero.pos;
			for (SoulImprint imprint : rows.rows) {
				Mob soldier = displayedSoldier(imprint);
				soldiers.put(imprint, soldier);
				if (soldier != null) positions.put(imprint, soldier.pos);
			}
		}
		boolean select(int index) {
			if (consumed) return false;
			consumed = true;
			if (slot != GamesInProgress.curSlot || !StationRules.allowed(level, depth, branch)
					|| !canPark(hero) || parkedImprints().size() >= parkedLimit(hero) || Dungeon.level != level
					|| armor != hero.belongings.armor() || ability != hero.armorAbility
					|| depth != Dungeon.depth || branch != Dungeon.branch || pos != hero.pos) return false;
			SoulImprint imprint = rows.selectedImprint(index);
			Mob soldier = currentSoldier(imprint);
			if (imprint == null || soldier == null || !isValidAnchor(depth, branch, soldier.pos)
					|| !level.insideMap(soldier.pos) || soldiers.get(imprint) != soldier
					|| positions.get(imprint) != soldier.pos || !level.mobs.contains(soldier)
					|| !SoulSoldiers.isValidSoulSoldier(soldier)) return false;
			com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor equipped =
					(com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor) armor;
			if (equipped.charge < 5f) return false;
			equipped.charge -= 5f; equipped.updateQuickslot();
			int point = soldier.pos;
			preserveOffLevel(soldier);
			imprint.park(soldier, depth, branch, point);
			anchorRevision++;
			refreshParkedSight();
			updateQuickslot();
			hero.spendAndNext(Actor.TICK);
			return true;
		}
	}

	/**
	 * Seeds one full-health READY soul for a dedicated generated Orb variant. This is protected so
	 * quest rewards can be initialized without exposing roster mutation to ordinary game code.
	 */
	protected final boolean seedReadySoul( Class<? extends Mob> mobClass, String mobName ) {
		if (soulImprints.size() >= baseSoulCapacity() || !SoulSoldiers.isAudited(mobClass)) {
			return false;
		}
		Mob soldier = SoulSoldiers.create(mobClass);
		if (soldier == null || !SoulSoldiers.isValidSoulSoldier(soldier)) {
			return false;
		}
		SoulImprint imprint = new SoulImprint(
				mobClass, mobName, SoulSoldiers.soulPower(mobClass), SoulImprint.State.READY);
		imprint.recall(soldier);
		if (!imprint.isAdmissible()) {
			discardSoldier(soldier);
			return false;
		}
		soulImprints.add(imprint);
		return true;
	}

	/** Removes every live or held soldier owned by a generated Orb which is about to be discarded. */
	protected final void discardAllOwnedSoldiers() {
		LinkedHashSet<Mob> soldiers = new LinkedHashSet<>();
		for (SoulImprint imprint : soulImprints) {
			Mob onLevel = currentSoldier(imprint);
			if (onLevel != null) soldiers.add(onLevel);
			Mob held = imprint.heldSoldier();
			if (held != null) soldiers.add(held);
		}
		for (Mob soldier : soldiers) {
			discardSoldier(soldier);
		}
		soulImprints.clear();
		clearSoulAnchor();
		updateQuickslot();
	}

	public int currentExperience() {
		return exp;
	}

	// The Soul Orb is displayed and persisted at +10 at most. Absorb uses this same predicate for
	// both its warning window and its mutation seam, so a maxed Orb never accumulates hidden XP.
	boolean isAtLevelCap() {
		return level() >= levelCap;
	}

	// Read-only: item windows build their action list on the render thread, so
	// this must never touch Actor.all(), Dungeon.level.mobs, or imprint state.
	// A stale entry is harmless because attemptSummon()/attemptRecall() both
	// reconcile and revalidate on the actor thread before consuming anything.
	private boolean trainingOrb( Hero hero ) {
		RegularLevel intro = RegularLevel.soulIntroLevel();
		return hero == Dungeon.hero && intro != null && intro.soulIntroNeedsOrb() && isEquipped(hero);
	}

	private boolean trainingRemnant( SoulRemnant remnant ) {
		RegularLevel intro = RegularLevel.soulIntroLevel();
		return intro != null && intro.isSoulIntroRemnant(remnant);
	}

	int harvestChance( Hero hero, SoulRemnant remnant ) {
		return trainingRemnant(remnant) ? 100 : SoulHarvestPolicy.chance(
				hero.lvl, remnant.soulPower(), level(), remnant.attemptIndex());
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions(hero);
		if (trainingOrb(hero)) {
			actions.remove(AC_DROP);
			actions.remove(AC_THROW);
			actions.remove(AC_UNEQUIP);
		}
		if (isEquipped(hero)) {
			actions.add(AC_HARVEST);
			if (activeImprintCount() > 0) {
				if (!trainingOrb(hero)) actions.add(AC_RECALL);
				actions.add(AC_DIRECT);
			}
			if (occupiedActiveSlotCount() < activeSoldierLimit(hero) && readyImprint() != null) {
				actions.add(AC_SUMMON);
			}
			// A stored soul that is not standing on the grid is a legal absorb sacrifice. Pure count,
			// no reconcile, no actor-thread lookup; the absorb path revalidates before consuming.
			if (!trainingOrb(hero) && absorbableImprintCount() > 0) {
				actions.add(AC_ABSORB);
			}
			// Merge needs a legal donor/target pair to exist. Pure roster scan, corrected on the
			// actor thread before anything is consumed, exactly like the summon/recall entries.
			if (hasAnyMergePair(hero)) {
				actions.add(AC_MERGE);
			}
			SoulImprint fused = fusedImprint();
			if (fused != null) {
				actions.add(AC_UNFUSE);
				SoulFusionTrait fusedTrait = SoulFusionTrait.forClass(fused.mobClass());
				if (isManualSoulSkill(fusedTrait)
						&& hero.buff(SoulFusionTraitState.class) != null) {
					actions.add(AC_SOUL_SKILL);
				}
			} else if (canUseSoulFusion(hero) && hero.buff(SoulFusion.Cooldown.class) == null
					&& hasFusionCandidateSnapshot()) {
				actions.add(AC_FUSE);
			}
		}
		actions.add(AC_HELP);
		return actions;
	}

	private static boolean isManualSoulSkill( SoulFusionTrait trait ) {
		return trait == SoulFusionTrait.BONE_SHARD_BURST
				|| trait == SoulFusionTrait.HUNTING_LEAP
				|| trait == SoulFusionTrait.SOUL_CHAIN
				|| trait == SoulFusionTrait.DISCARDED_SHELL
				|| trait == SoulFusionTrait.CURSE_HARVEST;
	}

	// Read-only, for the same reason as actions(): item info windows render this
	// on the render thread. It never reconciles, never mutates an imprint, and
	// never walks Dungeon.level.mobs. Whatever the roster currently says is shown
	// as it stands, and the next actor-thread seam corrects it.
	@Override
	public String desc() {
		Hero hero = Dungeon.hero;
		String result = super.desc() + " " + Messages.get(this,
				activeSoldierLimit(hero) == 2 ? "desc_limit_two" : "desc_limit_one");
		result += "\n\n" + rosterDescription();
		SoulFusion.Cooldown cooldown = isSoulbinder(hero) ? hero.buff(SoulFusion.Cooldown.class) : null;
		if (cooldown != null) {
			result += "\n\n" + Messages.get(this, "fusion_cooldown",
					Math.max(0, (int)Math.ceil(cooldown.cooldown())));
		}
		return result;
	}

	// All topic text is captured before opening a window; inspecting it never revalidates or
	// reconciles the roster. The menu stays underneath details for repeated browsing.
	class HelpTopics {
		private final ArrayList<String> titles = new ArrayList<>();
		private final ArrayList<String> bodies = new ArrayList<>();

		HelpTopics(Hero hero) {
			add("basic", Messages.get(SoulOrb.this, "help_basic_desc"));
			add("recovery", Messages.get(SoulOrb.this, "desc_recovery"));
			if (isSoulbinder(hero)) {
				add("growth", Messages.get(SoulOrb.this, "help_growth_desc"));
				add("fusion", Messages.get(SoulOrb.this, "help_fusion_desc"));
			}
			if (hero != null && hero.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.soulcaster.BondLeap
					&& hero.belongings.armor() instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor) {
				add("exchange", Messages.get(SoulOrb.this, "desc_exchange"));
			}
		}

		private void add(String key, String body) {
			titles.add(Messages.get(SoulOrb.this, "help_" + key));
			bodies.add(body);
		}

		String[] options() { return titles.toArray(new String[0]); }
		String title(int index) { return titles.get(index); }
		String body(int index) { return bodies.get(index); }
	}

	private WndSoulOptions helpWindow(Hero hero) {
		final HelpTopics topics = new HelpTopics(hero);
		return new WndSoulOptions(new ItemSprite(this), Messages.get(this, "ac_help"),
				"", topics.options()) {
			@Override protected boolean boundedLayout() { return true; }
			@Override protected boolean closeOnSelect() { return false; }
			@Override protected void onSelect(int index) {
				GameScene.show(new WndSoulInfo(new ItemSprite(SoulOrb.this),
						topics.title(index), topics.body(index)));
			}
		};
	}

	private String rosterDescription() {
		if (soulImprints.isEmpty()) {
			return Messages.get(this, "roster_empty", soulCapacity());
		}

		StringBuilder roster = new StringBuilder(Messages.get(this, "roster_header",
				soulImprints.size(), soulCapacity()));
		for (int i = 0; i < soulImprints.size(); i++) {
			SoulImprint imprint = soulImprints.get(i);
			// A ranked or banking soul carries its rank and progress in its listed name through the
			// single marker authority, so the roster and every choice row that reuses it agree; a
			// rank-0 soul with an empty bank reads exactly as before. Pure read of the imprint.
			String name = rankedRosterName(imprint);
			roster.append("\n").append(Messages.get(this, "roster_entry", i + 1,
					name, stateDescription(imprint)));
		}
		return roster.toString();
	}

	// Shared by the roster block and the replacement window. Every stale state is
	// tolerated rather than repaired: an unresolvable soldier simply drops back to
	// the bare state word instead of guessing at numbers.
	private String stateDescription( SoulImprint imprint ) {
		SoulImprint.State state = imprint == null ? null : imprint.state();
		if (state == SoulImprint.State.PARKED) {
			Mob held = imprint.heldSoldier();
			return Messages.get(this, "state_parked", held.HP, held.HT, imprint.parkedDepth());
		}
		if (state == SoulImprint.State.ACTIVE) {
			return healthDescription(displayedSoldier(imprint),
					"state_active", "state_active_health");
		}
		if (state == SoulImprint.State.FUSED) {
			return healthDescription(displayedSoldier(imprint),
					"state_fused", "state_fused_health");
		}
		if (state == SoulImprint.State.RESTING) {
			return Messages.get(this, "state_resting", imprint.recoveryPercent());
		}
		if (state == SoulImprint.State.READY) {
			return readyDescription(imprint);
		}
		return Messages.get(this, "state_ready");
	}

	// Every READY imprint which can actually summon reports the health the soldier
	// would arrive with, so two copies of the same soul never read differently.
	// An imprint holding nothing has never been summoned and forms a fresh soldier
	// at its class's full health, which is a prediction rather than an invented
	// number. That value is read from the audited registry, which snapshotted it
	// once at class load: desc() runs on the render thread and building a monster
	// here to ask it would be actor work on the wrong thread.
	private String readyDescription( SoulImprint imprint ) {
		if (imprint.heldSoldier() == null && imprint.actorId() == 0) {
			int fullHealth = SoulSoldiers.rankedHT(imprint.mobClass(), imprint.rank());
			return Messages.get(this, "state_ready_health", fullHealth, fullHealth);
		}
		// It claims an identity, so what it would summon is that soldier and
		// nothing else. Dead or unresolvable, attemptSummon returns INVALID, and
		// promising full health for a soul which cannot form up would be a lie.
		return healthDescription(recalledSoldier(imprint),
				"state_ready", "state_ready_health");
	}

	// Health is shown as absolute values only, never as a percentage: with a fixed
	// prototype HT the percentages were coarse, and once other monsters become
	// harvestable a percentage would hide the difference in scale between souls.
	// HP and HT are still each read exactly once, so the rendered pair is one
	// snapshot rather than two reads the actor thread could land a hit between.
	private String healthDescription( Mob soldier, String bareKey, String healthKey ) {
		if (soldier == null) {
			return Messages.get(this, bareKey);
		}
		int hp = soldier.HP;
		int ht = soldier.HT;
		return Messages.get(this, healthKey, hp, ht);
	}

	// recall() keeps the soldier and its preserved HP on a READY imprint, and
	// attemptSummon() puts that same soldier back, so a recalled soul reports what
	// would really return. A fallen one summons nothing at all and keeps the bare
	// word rather than claiming a number. HP is read directly rather than through
	// isValidSoulSoldier(), which reaches Actor.id() and assigns an ID as a side
	// effect; this stays a pure query.
	private static Mob recalledSoldier( SoulImprint imprint ) {
		Mob soldier = displayedSoldier(imprint);
		return soldier != null && soldier.HP > 0 ? soldier : null;
	}

	// Actor.findById is synchronized, while Dungeon.level.mobs is a plain HashSet
	// the actor thread walks constantly, so a display lookup uses the former only.
	private static Mob displayedSoldier( SoulImprint imprint ) {
		Mob held = imprint.heldSoldier();
		if (held != null) {
			return held;
		}
		Actor actor = Actor.findById(imprint.actorId());
		return isSoldierOf(actor, imprint) ? (Mob)actor : null;
	}

	// An actor claimed by an imprint counts only when it is a Soul Soldier of that
	// imprint's own monster. Char.buff is synchronized, so this is safe from the
	// render thread; SoulSoldiers.isValidSoulSoldier is not used here because its
	// Actor.id() call assigns from the shared counter.
	private static boolean isSoldierOf( Actor actor, SoulImprint imprint ) {
		return actor instanceof Mob
				&& actor.getClass() == imprint.mobClass()
				&& SoulSoldiers.isSoulSoldier((Mob)actor);
	}

	@Override
	public void execute( Hero hero ) {
		// Decide once from the current cell. A refused or cancelled harvest must
		// never turn into a summon, even if the remnant disappears afterward.
		if (authoritativeRemnant(hero) != null) {
			execute(hero, AC_HARVEST);
			return;
		}
		if (!isEquipped(hero)) {
			super.execute(hero, AC_SUMMON);
			GLog.i(Messages.get(Artifact.class, "need_to_equip"));
			return;
		}
		// Match the summon mutation's reconciliation before checking occupied
		// slots, including Fusion, so a full roster never opens a choice window.
		reconcileSoldiers();
		if (occupiedActiveSlotCount() >= activeSoldierLimit(hero)) {
			super.execute(hero, AC_SUMMON);
			reportSummonResult(SoulActionResult.INVALID);
			return;
		}
		execute(hero, AC_SUMMON);
	}

	@Override
	public void execute( Hero hero, String action ) {
		// Help is presentation only: do not change Item curUser/curItem or run actor work.
		if (AC_HELP.equals(action)) {
			GameScene.show(helpWindow(hero));
			return;
		}
		if (AC_PARK.equals(action) || AC_MANAGE_EXCHANGE.equals(action)) return;
		// A stale queued merge action must stop before Item.execute touches scene state or any merge
		// window can be opened. The mutation seam below independently repeats this policy check.
		if (action.equals(AC_MERGE) && !canAdvanceSoulImprintRank(hero)) {
			GLog.i(Messages.get(this, "conditions_changed"));
			return;
		}
		if (action.equals(AC_FUSE) && !canUseSoulFusion(hero)) {
			GLog.i(Messages.get(this, "fusion_soulbinder_only"));
			return;
		}
		super.execute(hero, action);

		if (action.equals(AC_SUMMON)) {
			showSummonSelection(hero);
			return;
		} else if (action.equals(AC_RECALL)) {
			showRecallSelection(hero);
			return;
		} else if (action.equals(AC_DIRECT)) {
			showDirectSelection(hero);
			return;
		} else if (action.equals(AC_ABSORB)) {
			showAbsorbSelection(hero);
			return;
		} else if (action.equals(AC_MERGE)) {
			showMergeDonorSelection(hero);
			return;
		} else if (action.equals(AC_FUSE)) {
			showFusionSelection(hero);
			return;
		} else if (action.equals(AC_SOUL_SKILL)) {
			showSoulSkillSelection(hero);
			return;
		} else if (action.equals(AC_UNFUSE)) {
			reportFusionEndResult(attemptEndFusion(hero, true));
			return;
		}

		if (!action.equals(AC_HARVEST)) {
			return;
		}
		if (!isEquipped(hero)) {
			GLog.i(Messages.get(Artifact.class, "need_to_equip"));
			return;
		}

		SoulRemnant remnant = authoritativeRemnant(hero);
		if (remnant == null || !remnant.isHarvestable()) {
			GLog.i(Messages.get(this, "no_remnant"));
			return;
		}
		if (charge < HARVEST_COST) {
			GLog.i(Messages.get(this, "no_charge"));
			return;
		}

		if (offersRankUpChoice(remnant.mobClass())) {
			// A duplicate of an owned, rankable soul: the player chooses to store it separately or
			// rank up the one already owned. The window only dispatches to the pure decision above.
			showDuplicateChoice(remnant);
		} else {
			routeStoreHarvest(remnant);
		}
	}

	// ---- imprint rank (locked decision 8) ----

	// Every owned imprint a duplicate of this class could rank up, in roster order, provided the
	// current hero is a Soulbinder: the class must already be stored and each such imprint must be
	// below MAX_RANK. Empty when permission is locked, the class is not owned, or every owned copy is
	// maxed. Pure query, no mutation or RNG, headless-callable for the full candidate set.
	ArrayList<Integer> rankUpCandidateIndices( Class<? extends Mob> mobClass ) {
		ArrayList<Integer> candidates = new ArrayList<>();
		if (!canAdvanceSoulImprintRank(Dungeon.hero) || mobClass == null) {
			return candidates;
		}
		for (int i = 0; i < soulImprints.size(); i++) {
			SoulImprint imprint = soulImprints.get(i);
			if (imprint.mobClass() == mobClass && imprint.state() != SoulImprint.State.FUSED
					&& imprint.canRankUp()) {
				candidates.add(i);
			}
		}
		return candidates;
	}

	// The index of the owned imprint a duplicate of this class could rank up, or NO_REPLACEMENT if
	// none. When several copies of the class can rank up the player chooses which; this returns the
	// first only as the single-candidate convenience and the validity fallback. Pure query.
	int rankUpTargetIndex( Class<? extends Mob> mobClass ) {
		ArrayList<Integer> candidates = rankUpCandidateIndices(mobClass);
		return candidates.isEmpty() ? NO_REPLACEMENT : candidates.get(0);
	}

	// Whether harvesting a soul of this class should offer the store-or-rank-up choice: exactly when
	// a rankable owned duplicate exists. Pure query the choice window dispatches to.
	boolean offersRankUpChoice( Class<? extends Mob> mobClass ) {
		return rankUpTargetIndex(mobClass) != NO_REPLACEMENT;
	}

	// Whether feeding one more duplicate into this imprint completes its next rank rather than only
	// banking progress. Exactly when the bank plus this one duplicate meets the next rank's cost;
	// false at MAX_RANK (cost 0), where nothing can be banked or completed. Pure read of the
	// imprint, headless-callable so the offer copy and a test agree on which of the two it will do.
	boolean rankUpWouldComplete( SoulImprint imprint ) {
		int cost = imprint.duplicatesForNextRank();
		return cost > 0 && imprint.bankedDuplicates() + 1 >= cost;
	}

	// The single-target rank-up option line: it says "raise now" when this one duplicate completes
	// the rank and "bank toward" when it only adds progress, decided by rankUpWouldComplete, so it
	// never promises a rank a single duplicate may not deliver nor hides one it will. Pure read of
	// the imprint, headless-callable so a test can assert the exact wording.
	String rankUpOptionLabel( SoulImprint imprint ) {
		String key = rankUpWouldComplete(imprint) ? "rankup_option_complete" : "rankup_option";
		return Messages.get(this, key, imprint.rank() + 1, imprint.bankedDuplicates(),
				imprint.duplicatesForNextRank(), Messages.titleCase(imprint.displayName()));
	}

	// The duplicate-harvest prompt, keyed the same way: it states that this duplicate completes the
	// rank versus only advancing toward it, against the representative eligible imprint. Pure read
	// of the imprint, headless-callable so a test can assert the exact wording.
	String duplicatePromptMessage( SoulRemnant remnant, SoulImprint imprint ) {
		String key = rankUpWouldComplete(imprint) ? "duplicate_prompt_complete" : "duplicate_prompt";
		return Messages.get(this, key, Messages.titleCase(remnant.displayName()),
				imprint.rank() + 1, imprint.duplicatesForNextRank(), imprint.bankedDuplicates());
	}

	// The multi-candidate choice-row line: it marks a candidate one duplicate away from a rank as
	// completing that rank, and otherwise reports its banked progress, so the player can see which
	// copy the duplicate finishes. Pure read of the imprint, headless-callable for a test.
	String rankUpChoiceOptionLabel( int rowNumber, SoulImprint imprint ) {
		String key = rankUpWouldComplete(imprint)
				? "rankup_choice_option_complete" : "rankup_choice_option";
		return Messages.get(this, key, rowNumber, rosterName(imprint), imprint.rank() + 1,
				imprint.bankedDuplicates(), imprint.duplicatesForNextRank(),
				stateDescription(imprint));
	}

	private void showDuplicateChoice( SoulRemnant expectedRemnant ) {
		final ArrayList<Integer> candidates = rankUpCandidateIndices(expectedRemnant.mobClass());
		if (candidates.isEmpty()) {
			// The roster moved since the harvest action was chosen; fall back to the ordinary path.
			routeStoreHarvest(expectedRemnant);
			return;
		}
		// The prompt and the option state what this one duplicate will actually do against a
		// representative eligible imprint (the first): whether it completes the next rank or only
		// banks progress toward it, so they never promise a rank a single duplicate may not deliver
		// nor hide one it will. When several copies can rank up, banking opens a target choice
		// showing each one's own cost and progress; a single candidate keeps the one-tap flow.
		final SoulImprint target = soulImprints.get(candidates.get(0));
		String[] options = new String[]{
				rankUpOptionLabel(target),
				Messages.get(this, "store_separately_option"),
				Messages.get(this, "cancel")
		};
		GameScene.show(new WndSoulOptions(new ItemSprite(this),
				Messages.get(this, "duplicate_title"),
				duplicatePromptMessage(expectedRemnant, target),
				options) {
			@Override
			protected void onSelect( int index ) {
				if (index == 0) {
					// Revalidate against the live roster: the candidate count may have moved since
					// this window opened, so recompute rather than trusting the snapshot.
					ArrayList<Integer> live =
							rankUpCandidateIndices(expectedRemnant.mobClass());
					if (live.isEmpty()) {
						GLog.i(Messages.get(SoulOrb.this, "conditions_changed"));
					} else if (live.size() == 1) {
						showRankUpConfirmation(expectedRemnant, soulImprints.get(live.get(0)));
					} else {
						showRankUpTargetSelection(expectedRemnant);
					}
				} else if (index == 1) {
					routeStoreHarvest(expectedRemnant);
				}
			}
		});
	}

	// The rank-up target window, a pure render-thread snapshot for a duplicate of an owned class the
	// player owns several rankable copies of: every eligible same-class imprint is listed with its
	// rank and banked progress, a pick is remapped by object identity onto the live roster, and the
	// harvest is revalidated on the actor thread before anything is consumed. It only dispatches; the
	// candidate enumeration is the pure query a test asserts.
	private void showRankUpTargetSelection( final SoulRemnant expectedRemnant ) {
		final RankUpChoices choices = rankUpChoices(expectedRemnant.mobClass());
		if (!choices.hasTargetRow()) {
			// The roster moved to leave no eligible copy; fall back rather than opening a dead window.
			routeStoreHarvest(expectedRemnant);
			return;
		}
		GameScene.show(new WndSoulOptions(new ItemSprite(this),
				Messages.get(this, "rankup_choice_title"),
				Messages.get(this, "rankup_choice_prompt",
						Messages.titleCase(expectedRemnant.displayName())),
				choices.options()) {
			@Override
			protected boolean enabled( int index ) {
				return choices.enabled(index);
			}

			@Override
			protected void onSelect( int index ) {
				if (choices.isCancelRow(index)) {
					return;
				}
				SoulImprint chosen = choices.selectedImprint(index);
				if (chosen == null) {
					GLog.i(Messages.get(SoulOrb.this, "conditions_changed"));
					return;
				}
				showRankUpConfirmation(expectedRemnant, chosen);
			}
		});
	}

	RankUpChoices rankUpChoices( Class<? extends Mob> mobClass ) {
		return new RankUpChoices(mobClass);
	}

	// A pure render-thread snapshot of every eligible same-class rank-up target, built like the
	// merge windows: rows are the candidate imprints, each labelled with its rank and banked
	// progress, and a pick is remapped by identity onto the live roster before use. It reconciles
	// nothing, mutates nothing and never walks Dungeon.level.mobs.
	class RankUpChoices {

		private final ArrayList<SoulImprint> rows;
		private final String[] options;

		private RankUpChoices( Class<? extends Mob> mobClass ) {
			rows = new ArrayList<>();
			for (int index : rankUpCandidateIndices(mobClass)) {
				rows.add(soulImprints.get(index));
			}
			options = new String[rows.size() + 1];
			for (int i = 0; i < rows.size(); i++) {
				options[i] = rankUpChoiceOptionLabel(i + 1, rows.get(i));
			}
			options[rows.size()] = Messages.get(SoulOrb.this, "cancel");
		}

		String[] options() {
			return options.clone();
		}

		boolean enabled( int index ) {
			return index < 0 || index >= rows.size()
					|| (canAdvanceSoulImprintRank(Dungeon.hero) && rows.get(index).canRankUp());
		}

		boolean isCancelRow( int index ) {
			return index < 0 || index >= rows.size();
		}

		boolean hasTargetRow() {
			return canAdvanceSoulImprintRank(Dungeon.hero) && !rows.isEmpty();
		}

		SoulImprint selectedImprint( int index ) {
			if (!canAdvanceSoulImprintRank(Dungeon.hero) || isCancelRow(index)) {
				return null;
			}
			SoulImprint chosen = rows.get(index);
			// Remap by identity onto the live roster and re-check eligibility: a stale row after the
			// roster moved is refused, never acted on.
			return soulImprints.contains(chosen) && chosen.canRankUp() ? chosen : null;
		}
	}

	// The store-separately branch, identical to a harvest with no rank-up in play: it still obeys
	// storageFull(), so a full Orb offers replacement and a Orb with room adds a fresh imprint.
	private void routeStoreHarvest( SoulRemnant expectedRemnant ) {
		if (storageFull()) {
			showReplacementSelection(expectedRemnant);
		} else {
			showHarvestConfirmation(expectedRemnant, NO_REPLACEMENT);
		}
	}

	private void showRankUpConfirmation( SoulRemnant expectedRemnant, final SoulImprint target ) {
		Hero hero = Dungeon.hero;
		int rankUpIndex = target == null ? NO_REPLACEMENT : soulImprints.indexOf(target);
		if (!isValidRankUpAttempt(hero, expectedRemnant, rankUpIndex)) {
			GLog.i(Messages.get(this, "conditions_changed"));
			return;
		}
		int chance = harvestChance(hero, expectedRemnant);
		GameScene.show(new WndSoulOptions(new ItemSprite(this),
				Messages.get(this, "harvest_title"),
				Messages.get(this, "harvest_confirm",
						Messages.titleCase(expectedRemnant.displayName()), chance,
						expectedRemnant.attemptsRemaining(), HARVEST_COST)
						+ (trainingRemnant(expectedRemnant) ? "\n\n" + Messages.get(GameScene.class, "tutorial_soul_guarantee") : ""),
				Messages.get(this, "confirm"),
				Messages.get(this, "cancel")) {
			@Override
			protected void onSelect( int index ) {
				if (index != 0) {
					return;
				}
				// Remap the chosen target by identity onto the live roster; a stale pick after the
				// roster moved is refused rather than acted on.
				int liveIndex = soulImprints.contains(target)
						? soulImprints.indexOf(target) : NO_REPLACEMENT;
				int rankBefore = liveIndex == NO_REPLACEMENT
						? 0 : soulImprints.get(liveIndex).rank();
				HarvestResult result = attemptRankUpHarvest(
						Dungeon.hero, expectedRemnant, liveIndex);
				reportRankUpResult(result, expectedRemnant, target, rankBefore);
			}
		});
	}

	// The GLog channel each Soul Orb outcome uses. Rank events (a rank-up harvest or a merge) go out
	// on the highlight channel so they never look like an ordinary harvest, which stays on the
	// positive channel. Exposed as pure package-visible values so a headless test can assert the
	// channel itself, not just the wording; logOnChannel is the single dispatch both routes use.
	static final char RANK_OUTCOME_CHANNEL = 'h';
	static final char HARVEST_OUTCOME_CHANNEL = 'p';

	private static void logOnChannel( char channel, String message ) {
		switch (channel) {
			case 'h':
				GLog.h(message);
				break;
			case 'p':
			default:
				GLog.p(message);
				break;
		}
	}

	// Reports a rank-up harvest distinctly from an ordinary one: a success that completed a rank says
	// so, a success that only banked progress reports the new "X of Y", and a failure or invalid
	// reuses the shared harvest reporter. rankBefore is captured before the bank, and the target's
	// live rank/bank after tell the two apart. Read of the imprint only, from the actor thread.
	void reportRankUpResult( HarvestResult result, SoulRemnant remnant,
			SoulImprint target, int rankBefore ) {
		if (result != HarvestResult.SUCCESS || target == null || !soulImprints.contains(target)) {
			reportHarvestResult(result, remnant);
			return;
		}
		// Highlight channel: a rank event is not an ordinary harvest, so it reads distinctly.
		logOnChannel(RANK_OUTCOME_CHANNEL, rankUpOutcomeMessage(target, rankBefore));
	}

	// The exact outcome line a successful rank-up harvest shows: a completed rank names the new rank,
	// while progress that only banked reports the exact number of further harvests still needed (and
	// the "X of Y" fraction) toward the next rank. Pure read of the imprint so a headless test can
	// assert the wording; the reporter only pushes it to the log.
	String rankUpOutcomeMessage( SoulImprint target, int rankBefore ) {
		String name = Messages.titleCase(target.displayName());
		if (target.rank() > rankBefore) {
			return Messages.get(this, "rankup_advanced", name, target.rank());
		}
		int banked = target.bankedDuplicates();
		int cost = target.duplicatesForNextRank();
		int remaining = cost - banked;
		String key = remaining == 1 ? "rankup_banked_one" : "rankup_banked";
		return Messages.get(this, key, name, target.rank() + 1, banked, cost, remaining);
	}

	private void showReplacementSelection( SoulRemnant expectedRemnant ) {
		final ReplacementChoices choices = replacementChoices();
		// Every stored soul is in play, so no row could ever be picked. Opening a
		// window offering only "cancel" reads like a bug; say why instead and
		// leave the turn, the charge, and the roster untouched.
		if (!choices.hasReplaceableRow()) {
			GLog.i(Messages.get(this, "no_replaceable_soul"));
			return;
		}

		GameScene.show(new WndSoulOptions(new ItemSprite(this),
				Messages.get(this, "replacement_title"),
				Messages.get(this, "replacement_prompt",
						Messages.titleCase(expectedRemnant.displayName())),
				choices.options()) {
			@Override
			protected boolean enabled( int index ) {
				return choices.enabled(index);
			}

			@Override
			protected void onSelect( int index ) {
				int imprintIndex = choices.selectedImprintIndex(index);
				if (imprintIndex == NO_REPLACEMENT) {
					return;
				}
				if (!isValidAttempt(Dungeon.hero, expectedRemnant, imprintIndex)) {
					GLog.i(Messages.get(SoulOrb.this, "conditions_changed"));
					return;
				}
				showHarvestConfirmation(expectedRemnant, imprintIndex);
			}
		});
	}

	ReplacementChoices replacementChoices() {
		return new ReplacementChoices();
	}

	// The replacement window is laid out on the render thread, so building its
	// rows is a pure snapshot query. Non-replaceable imprints are listed too, and
	// only disabled, so a soul which is in play is visibly occupying its slot
	// rather than silently missing from the list. Every state has exactly one
	// name, so a row reads the same as its roster line and the disabled button is
	// the only cue that it cannot be picked.
	class ReplacementChoices {

		private final ArrayList<SoulImprint> rows;
		private final String[] options;

		private ReplacementChoices() {
			rows = new ArrayList<>(soulImprints);
			options = new String[rows.size() + 1];
			for (int i = 0; i < rows.size(); i++) {
				SoulImprint imprint = rows.get(i);
				options[i] = Messages.get(SoulOrb.this, "replace_option",
						i + 1, Messages.titleCase(imprint.displayName()),
						stateDescription(imprint));
			}
			options[rows.size()] = Messages.get(SoulOrb.this, "cancel");
		}

		String[] options() {
			return options.clone();
		}

		boolean enabled( int index ) {
			return index < 0 || index >= rows.size() || rows.get(index).isReplaceable();
		}

		boolean hasReplaceableRow() {
			for (SoulImprint imprint : rows) {
				if (imprint.isReplaceable()) {
					return true;
				}
			}
			return false;
		}

		// Rows are a snapshot, so a pick is mapped back onto the live roster by
		// identity. The cancel row, a disabled row, and a row whose imprint has
		// since left the roster all select nothing.
		int selectedImprintIndex( int index ) {
			if (index < 0 || index >= rows.size() || !rows.get(index).isReplaceable()) {
				return NO_REPLACEMENT;
			}
			return soulImprints.indexOf(rows.get(index));
		}
	}

	private void showSummonSelection( Hero hero ) {
		final SummonChoices choices = summonChoices();
		// One summonable soul is not a choice, and none at all keeps the message it
		// always had. Both hand the decision straight to the summon path, which
		// reconciles and revalidates before consuming anything.
		if (!choices.needsSelectionWindow()) {
			try (RegularLevel.SoulIntroFeedback feedback = Dungeon.level instanceof TutorialLevel
					? RegularLevel.deferSoulIntroHint() : null) {
				reportSummonResult(attemptSummon(hero, choices.firstSummonableImprint()));
			}
			return;
		}

		GameScene.show(new WndSoulOptions(new ItemSprite(this),
				Messages.get(this, "summon_title"),
				Messages.get(this, "summon_prompt"),
				choices.options()) {
			@Override
			protected boolean enabled( int index ) {
				return choices.enabled(index);
			}

			@Override
			protected void onSelect( int index ) {
				if (choices.isCancelRow(index)) {
					return;
				}
				try (RegularLevel.SoulIntroFeedback feedback = Dungeon.level instanceof TutorialLevel
						? RegularLevel.deferSoulIntroHint() : null) {
					reportSummonResult(summonSelectedRow(choices, index));
				}
			}
		});
	}

	// Resolves one picked row; the cancel row is filtered by the caller and stays
	// silent. A row which maps onto nothing is the roster having moved while the
	// window stood open — a harvest took that slot, or the soul stopped being
	// ready — and not a roster with nothing to summon: the other ready souls are
	// still listed in front of the player, so "no ready soul" would contradict the
	// very window being looked at. Nothing is consumed either way.
	SoulActionResult summonSelectedRow( SummonChoices choices, int index ) {
		SoulImprint chosen = choices.selectedImprint(index);
		return chosen == null
				? SoulActionResult.CONDITIONS_CHANGED
				: attemptSummon(Dungeon.hero, chosen);
	}

	SummonChoices summonChoices() {
		return new SummonChoices();
	}

	// The twin of ReplacementChoices, for choosing which stored soul takes form.
	// Built on the render thread, so it is a pure snapshot query: it reconciles
	// nothing, mutates nothing, and never walks Dungeon.level.mobs. Every stored
	// imprint is listed and a resting one is only disabled, so an occupied slot is
	// visibly occupied rather than silently missing, and a row reads exactly like
	// its roster line.
	class SummonChoices {

		private final ArrayList<SoulImprint> rows;
		private final String[] options;

		private SummonChoices() {
			rows = new ArrayList<>(soulImprints);
			options = new String[rows.size() + 1];
			for (int i = 0; i < rows.size(); i++) {
				SoulImprint imprint = rows.get(i);
				options[i] = Messages.get(SoulOrb.this, "summon_option",
						i + 1, Messages.titleCase(imprint.displayName()),
						stateDescription(imprint));
			}
			options[rows.size()] = Messages.get(SoulOrb.this, "cancel");
		}

		String[] options() {
			return options.clone();
		}

		boolean enabled( int index ) {
			return index < 0 || index >= rows.size() || rows.get(index).isSummonable();
		}

		boolean isCancelRow( int index ) {
			return index < 0 || index >= rows.size();
		}

		int summonableRowCount() {
			int count = 0;
			for (SoulImprint imprint : rows) {
				if (imprint.isSummonable()) {
					count++;
				}
			}
			return count;
		}

		boolean hasActiveRow() {
			for (SoulImprint imprint : rows) {
				if (imprint.state() == SoulImprint.State.ACTIVE) {
					return true;
				}
			}
			return false;
		}

		boolean needsSelectionWindow() {
			return summonableRowCount() >= 2;
		}

		SoulImprint firstSummonableImprint() {
			for (SoulImprint imprint : rows) {
				if (imprint.isSummonable() && soulImprints.contains(imprint)) {
					return imprint;
				}
			}
			return null;
		}

		// Rows are a snapshot, so a pick is mapped back onto the live roster by
		// identity: SoulImprint does not override equals, so contains() is an
		// identity test. The cancel row, a disabled row, and a row whose imprint has
		// since left the roster or stopped being READY all select nothing, and
		// attemptSummon revalidates the survivor again on the actor thread.
		SoulImprint selectedImprint( int index ) {
			if (isCancelRow(index) || !rows.get(index).isSummonable()) {
				return null;
			}
			SoulImprint chosen = rows.get(index);
			return soulImprints.contains(chosen) ? chosen : null;
		}
	}

	private void showRecallSelection( Hero hero ) {
		final RecallChoices choices = recallChoices();
		if (!choices.needsSelectionWindow()) {
			reportRecallResult(attemptRecall(hero, choices.firstActiveImprint()));
			return;
		}

		GameScene.show(new WndSoulOptions(new ItemSprite(this),
				Messages.get(this, "recall_title"),
				Messages.get(this, "recall_prompt"),
				choices.options()) {
			@Override
			protected boolean enabled( int index ) {
				return choices.enabled(index);
			}

			@Override
			protected void onSelect( int index ) {
				if (!choices.isCancelRow(index)) {
					reportRecallResult(recallSelectedRow(choices, index));
				}
			}
		});
	}

	SoulActionResult recallSelectedRow( RecallChoices choices, int index ) {
		SoulImprint chosen = choices.selectedImprint(index);
		return chosen == null
				? SoulActionResult.CONDITIONS_CHANGED
				: attemptRecall(Dungeon.hero, chosen);
	}

	RecallChoices recallChoices() {
		return new RecallChoices();
	}

	class RecallChoices {

		private final ArrayList<SoulImprint> rows;
		private final String[] options;

		private RecallChoices() {
			rows = new ArrayList<>(soulImprints);
			options = new String[rows.size() + 1];
			for (int i = 0; i < rows.size(); i++) {
				SoulImprint imprint = rows.get(i);
				options[i] = Messages.get(SoulOrb.this, "recall_option",
						i + 1, Messages.titleCase(imprint.displayName()), stateDescription(imprint));
			}
			options[rows.size()] = Messages.get(SoulOrb.this, "cancel");
		}

		String[] options() {
			return options.clone();
		}

		boolean enabled( int index ) {
			return index < 0 || index >= rows.size()
					|| rows.get(index).state() == SoulImprint.State.ACTIVE;
		}

		boolean isCancelRow( int index ) {
			return index < 0 || index >= rows.size();
		}

		int activeRowCount() {
			int count = 0;
			for (SoulImprint imprint : rows) {
				if (imprint.state() == SoulImprint.State.ACTIVE) count++;
			}
			return count;
		}

		boolean needsSelectionWindow() {
			return activeRowCount() >= 2;
		}

		SoulImprint firstActiveImprint() {
			for (SoulImprint imprint : rows) {
				if (imprint.state() == SoulImprint.State.ACTIVE
						&& soulImprints.contains(imprint)) {
					return imprint;
				}
			}
			return null;
		}

		SoulImprint selectedImprint( int index ) {
			if (isCancelRow(index) || rows.get(index).state() != SoulImprint.State.ACTIVE) {
				return null;
			}
			SoulImprint chosen = rows.get(index);
			return soulImprints.contains(chosen) ? chosen : null;
		}
	}

	// Direction mirrors the Dried Rose's free cell-selection action, with one extra roster choice
	// when a Soul Commander has two soldiers in play. Reconcile before taking the snapshot, then
	// carry the exact imprint, actor and level through the asynchronous cell selector so a soldier
	// which died, was recalled, or was replaced while it stood open can never inherit the order.
	private void showDirectSelection( Hero hero ) {
		if (hero == null || hero != Dungeon.hero || Dungeon.level == null || !isEquipped(hero)) {
			GLog.i(Messages.get(this, "conditions_changed"));
			return;
		}
		reconcileSoldiers();
		final DirectChoices choices = directChoices();
		if (choices.activeRowCount() == 0) {
			GLog.i(Messages.get(this, "no_directable_soul"));
			return;
		}
		if (!choices.needsSelectionWindow()) {
			startDirecting(directSelection(hero, choices.firstActiveImprint()));
			return;
		}

		GameScene.show(new WndSoulOptions(new ItemSprite(this),
				Messages.get(this, "direct_title"),
				Messages.get(this, "direct_soldier_prompt"),
				choices.options()) {
			@Override
			protected boolean enabled( int index ) {
				return choices.enabled(index);
			}

			@Override
			protected void onSelect( int index ) {
				if (!choices.isCancelRow(index)) {
					startDirecting(directSelectedRow(choices, index));
				}
			}
		});
	}

	private void startDirecting( DirectSelection selection ) {
		if (selection == null) {
			GLog.i(Messages.get(this, "conditions_changed"));
			return;
		}
		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public void onSelect( Integer cell ) {
				if (cell != null) {
					reportDirectResult(attemptDirect(Dungeon.hero, selection, cell), selection);
				}
			}

			@Override
			public String prompt() {
				return Messages.get(SoulOrb.this, "direct_target_prompt");
			}

			@Override public String practiceHint() {
				return Dungeon.level instanceof TutorialLevel ? ((TutorialLevel) Dungeon.level).orderAimHint() : null;
			}
		});
	}

	private void reportDirectResult( DirectResult result, DirectSelection selection ) {
		if (result == DirectResult.SUCCESS) {
			SoulBound bound = selection.soldier.buff(SoulBound.class);
			String key;
			switch (bound.order()) {
				case HOLD: key = "direct_hold"; break;
				case FOCUS: key = "direct_attack"; break;
				default: key = "direct_follow"; break;
			}
			GLog.i(Messages.get(this, key, selection.soldier.name()));
		} else if (result == DirectResult.INVALID_TARGET) {
			GLog.i(Messages.get(this, "invalid_direct_target"));
		} else if (result == DirectResult.CONDITIONS_CHANGED) {
			GLog.i(Messages.get(this, "conditions_changed"));
		}
	}

	DirectResult attemptDirect( Hero hero, DirectSelection selection, int cell ) {
		if (selection == null || hero == null || hero != Dungeon.hero
				|| selection.hero != hero || selection.level != Dungeon.level
				|| Dungeon.level == null || !isEquipped(hero)) {
			return DirectResult.CONDITIONS_CHANGED;
		}
		reconcileSoldiers();
		SoulImprint imprint = liveActiveImprint(selection.imprint);
		Mob soldier = currentSoldier(imprint);
		if (imprint == null || imprint.actorId() != selection.actorId
				|| soldier != selection.soldier || !SoulSoldiers.isValidSoulSoldier(soldier)) {
			return DirectResult.CONDITIONS_CHANGED;
		}
		if (!SoulSoldiers.directToCell(soldier, cell)) return DirectResult.INVALID_TARGET;
		RegularLevel intro = RegularLevel.soulIntroLevel();
		if (intro != null) intro.soulIntroDirected();
		return DirectResult.SUCCESS;
	}

	private DirectSelection directSelection( Hero hero, SoulImprint requested ) {
		if (hero == null || hero != Dungeon.hero || Dungeon.level == null
				|| !isEquipped(hero) || requested == null) {
			return null;
		}
		reconcileSoldiers();
		SoulImprint imprint = liveActiveImprint(requested);
		Mob soldier = currentSoldier(imprint);
		if (imprint == null || !SoulSoldiers.isValidSoulSoldier(soldier)) {
			return null;
		}
		return new DirectSelection(hero, Dungeon.level, imprint, imprint.actorId(), soldier);
	}

	DirectSelection directSelectedRow( DirectChoices choices, int index ) {
		SoulImprint chosen = choices == null ? null : choices.selectedImprint(index);
		return chosen == null ? null : directSelection(Dungeon.hero, chosen);
	}

	DirectChoices directChoices() {
		return new DirectChoices();
	}

	static class DirectSelection {

		private final Hero hero;
		private final Level level;
		private final SoulImprint imprint;
		private final int actorId;
		private final Mob soldier;

		private DirectSelection( Hero hero, Level level, SoulImprint imprint,
				int actorId, Mob soldier ) {
			this.hero = hero;
			this.level = level;
			this.imprint = imprint;
			this.actorId = actorId;
			this.soldier = soldier;
		}
	}

	// Render-safe snapshot: like RecallChoices, this reads only the roster and the synchronized
	// display lookup reached by stateDescription. Row identity is revalidated on the actor thread.
	class DirectChoices {

		private final ArrayList<SoulImprint> rows;
		private final String[] options;

		private DirectChoices() {
			rows = new ArrayList<>(soulImprints);
			options = new String[rows.size() + 1];
			for (int i = 0; i < rows.size(); i++) {
				SoulImprint imprint = rows.get(i);
				options[i] = Messages.get(SoulOrb.this, "direct_option",
						i + 1, Messages.titleCase(imprint.displayName()), stateDescription(imprint));
			}
			options[rows.size()] = Messages.get(SoulOrb.this, "cancel");
		}

		String[] options() {
			return options.clone();
		}

		boolean enabled( int index ) {
			return index < 0 || index >= rows.size()
					|| rows.get(index).state() == SoulImprint.State.ACTIVE;
		}

		boolean isCancelRow( int index ) {
			return index < 0 || index >= rows.size();
		}

		int activeRowCount() {
			int count = 0;
			for (SoulImprint imprint : rows) {
				if (imprint.state() == SoulImprint.State.ACTIVE) count++;
			}
			return count;
		}

		boolean needsSelectionWindow() {
			return activeRowCount() >= 2;
		}

		SoulImprint firstActiveImprint() {
			for (SoulImprint imprint : rows) {
				if (imprint.state() == SoulImprint.State.ACTIVE
						&& soulImprints.contains(imprint)) {
					return imprint;
				}
			}
			return null;
		}

		SoulImprint selectedImprint( int index ) {
			if (isCancelRow(index) || rows.get(index).state() != SoulImprint.State.ACTIVE) {
				return null;
			}
			SoulImprint chosen = rows.get(index);
			return soulImprints.contains(chosen) ? chosen : null;
		}
	}

	private void showHarvestConfirmation( SoulRemnant expectedRemnant, int replacementIndex ) {
		Hero hero = Dungeon.hero;
		if (!isValidAttempt(hero, expectedRemnant, replacementIndex)) {
			GLog.i(Messages.get(this, "conditions_changed"));
			return;
		}

		int chance = harvestChance(hero, expectedRemnant);
		GameScene.show(new WndSoulOptions(new ItemSprite(this),
				Messages.get(this, "harvest_title"),
				Messages.get(this, "harvest_confirm",
						Messages.titleCase(expectedRemnant.displayName()), chance,
						expectedRemnant.attemptsRemaining(), HARVEST_COST)
						+ (trainingRemnant(expectedRemnant) ? "\n\n" + Messages.get(GameScene.class, "tutorial_soul_guarantee") : ""),
				Messages.get(this, "confirm"),
				Messages.get(this, "cancel")) {
			@Override
			protected void onSelect( int index ) {
				if (index != 0) {
					return;
				}
				try (RegularLevel.SoulIntroFeedback feedback = Dungeon.level instanceof TutorialLevel
						? RegularLevel.deferSoulIntroHint() : null) {
					HarvestResult result = attemptHarvest(
							Dungeon.hero, expectedRemnant, replacementIndex);
					reportHarvestResult(result, expectedRemnant);
				}
			}
		});
	}

	void reportHarvestResult( HarvestResult result, SoulRemnant remnant ) {
		switch (result) {
			case SUCCESS:
				logOnChannel(HARVEST_OUTCOME_CHANNEL,
						Messages.get(this, "harvest_success", Messages.titleCase(remnant.displayName())));
				break;
			case FAILURE:
				GLog.w(Messages.get(this, "harvest_failure", remnant.attemptsRemaining()));
				break;
			case FAILURE_EXHAUSTED:
				GLog.w(Messages.get(this, "harvest_exhausted"));
				break;
			case INVALID:
				GLog.i(Messages.get(this, "conditions_changed"));
				break;
		}
	}

	HarvestResult attemptHarvest( Hero hero, SoulRemnant expectedRemnant, int replacementIndex ) {
		if (!isValidAttempt(hero, expectedRemnant, replacementIndex)) {
			return HarvestResult.INVALID;
		}

		int attemptIndex = expectedRemnant.attemptIndex();
		int chance = SoulHarvestPolicy.chance(
				hero.lvl, expectedRemnant.soulPower(), level(), attemptIndex);
		boolean success = trainingRemnant(expectedRemnant) || SoulHarvestPolicy.succeeds(
				expectedRemnant.rollSeed(), attemptIndex, chance);
		SoulImprint harvested = success ? SoulImprint.from(expectedRemnant) : null;
		if (success && harvested == null) {
			return HarvestResult.INVALID;
		}

		boolean replacing = storageFull();
		if (!expectedRemnant.consumeAttempt()) {
			return HarvestResult.INVALID;
		}
		charge -= HARVEST_COST;
		if (success) {
			if (replacing) {
				soulImprints.set(replacementIndex, harvested);
			} else {
				soulImprints.add(harvested);
			}
			Talent.onSoulHarvestSuccess(hero);
		}
		gainHarvestExperience(hero.lvl, expectedRemnant.soulPower(), success);

		HarvestResult result;
		if (success) {
			RegularLevel intro = RegularLevel.soulIntroLevel();
			if (intro != null) intro.soulIntroHarvested(expectedRemnant);
			Dungeon.level.removeSoulRemnant(hero.pos);
			result = HarvestResult.SUCCESS;
		} else if (expectedRemnant.attemptsRemaining() == 0) {
			Dungeon.level.removeSoulRemnant(hero.pos);
			result = HarvestResult.FAILURE_EXHAUSTED;
		} else {
			result = HarvestResult.FAILURE;
		}

		updateQuickslot();
		hero.spendAndNext(Actor.TICK);
		return result;
	}

	private boolean isValidAttempt( Hero hero, SoulRemnant expectedRemnant, int replacementIndex ) {
		if (trainingOrb(hero) && !trainingRemnant(expectedRemnant)) return false;
		if (hero == null || hero != Dungeon.hero || !isEquipped(hero)
				|| expectedRemnant == null || !expectedRemnant.isHarvestable()
				|| authoritativeRemnant(hero) != expectedRemnant
				|| charge < HARVEST_COST) {
			return false;
		}

		boolean full = storageFull();
		return full
				? replacementIndex >= 0 && replacementIndex < soulImprints.size()
						&& soulImprints.get(replacementIndex).isReplaceable()
				: replacementIndex == NO_REPLACEMENT;
	}

	// The rank-up half of a duplicate harvest. On a successful roll it banks one duplicate toward
	// the targeted owned imprint's next rank, advancing it when the cost is met, and consumes no
	// storage slot at all. A failed roll consumes the attempt, the charge and the turn exactly as
	// the store path does, and banks nothing. Never changes the active cap or any active claim.
	HarvestResult attemptRankUpHarvest( Hero hero, SoulRemnant expectedRemnant, int rankUpIndex ) {
		if (!isValidRankUpAttempt(hero, expectedRemnant, rankUpIndex)) {
			return HarvestResult.INVALID;
		}

		int attemptIndex = expectedRemnant.attemptIndex();
		int chance = SoulHarvestPolicy.chance(
				hero.lvl, expectedRemnant.soulPower(), level(), attemptIndex);
		boolean success = SoulHarvestPolicy.succeeds(
				expectedRemnant.rollSeed(), attemptIndex, chance);

		if (!expectedRemnant.consumeAttempt()) {
			return HarvestResult.INVALID;
		}
		charge -= HARVEST_COST;
		if (success) {
			soulImprints.get(rankUpIndex).bankDuplicateForRankUp();
			Talent.onSoulHarvestSuccess(hero);
		}
		gainHarvestExperience(hero.lvl, expectedRemnant.soulPower(), success);

		HarvestResult result;
		if (success) {
			Dungeon.level.removeSoulRemnant(hero.pos);
			result = HarvestResult.SUCCESS;
		} else if (expectedRemnant.attemptsRemaining() == 0) {
			Dungeon.level.removeSoulRemnant(hero.pos);
			result = HarvestResult.FAILURE_EXHAUSTED;
		} else {
			result = HarvestResult.FAILURE;
		}

		updateQuickslot();
		hero.spendAndNext(Actor.TICK);
		return result;
	}

	// The rank-up attempt is legal only when the same authoritative harvest conditions hold and the
	// named index still points at an owned, rankable imprint of the remnant's own class. No storage
	// slot is required, since ranking up consumes the duplicate rather than storing it.
	private boolean isValidRankUpAttempt( Hero hero, SoulRemnant expectedRemnant, int rankUpIndex ) {
		if (!canAdvanceSoulImprintRank(hero) || hero != Dungeon.hero || !isEquipped(hero)
				|| expectedRemnant == null || !expectedRemnant.isHarvestable()
				|| authoritativeRemnant(hero) != expectedRemnant
				|| charge < HARVEST_COST) {
			return false;
		}
		if (rankUpIndex < 0 || rankUpIndex >= soulImprints.size()) {
			return false;
		}
		SoulImprint target = soulImprints.get(rankUpIndex);
		return target.mobClass() == expectedRemnant.mobClass()
				&& target.state() != SoulImprint.State.FUSED && target.canRankUp();
	}

	// ---- Soul Fusion (NEC-095) ----

	private static boolean canUseSoulFusion( Hero hero ) {
		return hero == Dungeon.hero && isSoulbinder(hero);
	}

	private static boolean isSoulbinder( Hero hero ) {
		return hero != null && hero.heroClass == HeroClass.SOULCASTER
				&& hero.subClass == HeroSubClass.SOULBINDER;
	}

	private boolean hasFusionCandidateSnapshot() {
		boolean hasActive = activeImprintCount() > 0;
		for (SoulImprint imprint : soulImprints) {
			if (SoulFusionRole.forClass(imprint.mobClass()) == null) continue;
			if (imprint.state() == SoulImprint.State.ACTIVE
					|| !hasActive && imprint.state() == SoulImprint.State.READY) {
				return true;
			}
		}
		return false;
	}

	private void showFusionSelection( Hero hero ) {
		final FusionChoices choices = fusionChoices();
		if (!choices.hasCandidateRow()) {
			reportFusionResult(FusionResult.INVALID);
			return;
		}
		GameScene.show(new WndSoulOptions(new ItemSprite(this),
				Messages.get(this, "fusion_title"), Messages.get(this, "fusion_prompt"),
				choices.options()) {
			@Override protected boolean boundedLayout() { return true; }
			@Override
			protected boolean enabled( int index ) {
				return choices.enabled(index);
			}

			@Override protected boolean hasInfo(int index) { return !choices.isCancelRow(index); }
			@Override protected void onInfo(int index) {
				GameScene.show(new WndSoulInfo(new ItemSprite(SoulOrb.this),
						choices.infoTitle(index), choices.info(index)));
			}

			@Override
			protected void onSelect( int index ) {
				if (!choices.isCancelRow(index)) {
					reportFusionResult(fusionSelectedRow(choices, index));
				}
			}
		});
	}

	FusionChoices fusionChoices() {
		return new FusionChoices();
	}

	FusionResult fusionSelectedRow( FusionChoices choices, int index ) {
		SoulImprint selected = choices.selectedImprint(index);
		return selected == null ? FusionResult.CONDITIONS_CHANGED
				: attemptFusion(Dungeon.hero, selected);
	}

	class FusionChoices {
		private final ArrayList<SoulImprint> rows = new ArrayList<>(soulImprints);
		private final String[] options = new String[rows.size() + 1];
		private final String[] infoTitles = new String[rows.size()];
		private final String[] details = new String[rows.size()];
		private final boolean activeAtSnapshot = activeImprintCount() > 0;
		private final Hero heroAtSnapshot = Dungeon.hero;
		private final Level levelAtSnapshot = Dungeon.level;
		private final SoulImprint.State[] states = new SoulImprint.State[rows.size()];
		private final int[] actorIds = new int[rows.size()];
		private final Mob[] soldiers = new Mob[rows.size()];

		private FusionChoices() {
			for (int i = 0; i < rows.size(); i++) {
				SoulImprint imprint = rows.get(i);
				states[i] = imprint.state();
				actorIds[i] = imprint.actorId();
				soldiers[i] = displayedSoldier(imprint);
				SoulFusionRole role = SoulFusionRole.forClass(imprint.mobClass());
				String effect = role == null ? Messages.get(SoulOrb.this, "fusion_effect_unknown")
						: Messages.get(SoulOrb.this,
						"fusion_effect_" + role.name().toLowerCase(Locale.ENGLISH),
						role.value(imprint.rank()));
				SoulFusionTrait trait = SoulFusionTrait.forClass(imprint.mobClass());
				if (trait != null && trait.implemented()) {
					effect = Messages.get(SoulOrb.this, "fusion_effect_with_trait", effect,
							Messages.get(SoulOrb.this, "fusion_trait_"
									+ trait.name().toLowerCase(Locale.ENGLISH)),
							fusionTraitEffect(trait, imprint.rank(), heroAtSnapshot));
					if (!isManualSoulSkill(trait)) {
						effect += "\n\n" + Messages.get(SoulOrb.this, "fusion_skill_automatic");
					}
				}
				String name = rosterName(imprint);
				String state = stateDescription(imprint);
				String rankedName = imprint.rank() == 0 ? name
						: Messages.get(SoulOrb.this, "rank_marker", name, imprint.rank());
				options[i] = Messages.get(SoulOrb.this, "fusion_option_compact", rankedName, state);
				infoTitles[i] = name;
				details[i] = Messages.get(SoulOrb.this, "fusion_detail_header", imprint.rank(), state)
						+ "\n\n" + effect;
			}
			options[rows.size()] = Messages.get(SoulOrb.this, "cancel");
		}

		String infoTitle(int index) { return isCancelRow(index) ? "" : infoTitles[index]; }
		String info(int index) { return isCancelRow(index) ? "" : details[index]; }

		private String fusionTraitEffect( SoulFusionTrait trait, int rank, Hero hero ) {
			int r = Math.max(0, Math.min(3, rank));
			int h = hero == null ? 0 : hero.HT;
			int level = hero == null ? 1 : hero.lvl;
			int p = SoulFusionTraitState.powerFor(level, r);
			switch (trait) {
				case ISOLATED_HUNT:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_isolated_hunt",
							new int[]{15, 20, 25, 30}[r]);
				case OPENING_WOUND:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_opening_wound",
							new int[]{20, 30, 40, 50}[r]);
				case HUNTERS_EYE:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_hunters_eye",
							new int[]{25, 35, 45, 55}[r]);
				case BONE_SHARD_BURST:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_bone_shard_burst", p);
				case NOT_DONE_YET:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_not_done_yet",
							new int[]{15, 20, 25, 30}[r],
							Math.max(1, Math.round(h * new int[]{15, 20, 25, 30}[r] / 100f)));
				case HUNTING_LEAP:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_hunting_leap",
							new int[]{50, 60, 70, 80}[r]);
				case SWALLOWED_IMPACT:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_swallowed_impact",
							new int[]{40, 45, 50, 55}[r], 2 * p);
				case ACIDIC_HIDE:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_acidic_hide",
							new int[]{2, 3, 4, 5}[r]);
				case SOUL_CHAIN:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_soul_chain",
							SoulFusionTraitState.soulChainRootsDuration(r));
				case DISCARDED_SHELL:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_discarded_shell",
							new int[]{4, 6, 8, 10}[r]);
				case SIDE_STEP:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_side_step",
							new int[]{35, 40, 45, 50}[r]);
				case BLOOD_RETURN:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_blood_return",
							new int[]{15, 20, 25, 30}[r],
							Messages.decimalFormat("#.##", h * new int[]{10, 15, 20, 25}[r] / 100f),
							Messages.decimalFormat("#.##", h * 0.04f));
				case ONE_PERFECT_BLOCK:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_one_perfect_block",
							new int[]{10, 9, 8, 7}[r]);
				case DEFLECT_AND_RETURN:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_deflect_and_return",
							new int[]{50, 60, 70, 80}[r], new int[]{30, 40, 50, 60}[r]);
				case POISON_STING:
					int turns = 4 + r;
					return Messages.get(SoulOrb.this, "fusion_trait_effect_poison_sting", turns, Poison.damageForDuration(turns));
				case CRUMBLING_DEFENSE:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_crumbling_defense",
							new int[]{2, 3, 4, 5}[r]);
				case MELTING_VENOM:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_melting_venom",
							new int[]{3, 4, 5, 6}[r]);
				case SPREADING_WEAKNESS:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_spreading_weakness");
				case ERRANT_FATE:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_errant_fate",
							new int[]{2, 3, 4, 5}[r]);
				case CURSE_HARVEST:
					return Messages.get(SoulOrb.this, "fusion_trait_effect_curse_harvest", p,
							Math.max(1, Math.round(h * 0.10f)));
				default:
					return "";
			}
		}

		String[] options() {
			return options.clone();
		}

		boolean isCancelRow( int index ) {
			return index < 0 || index >= rows.size();
		}

		boolean enabled( int index ) {
			return isCancelRow(index) || isCandidate(rows.get(index));
		}

		boolean hasCandidateRow() {
			for (SoulImprint imprint : rows) if (isCandidate(imprint)) return true;
			return false;
		}

		SoulImprint selectedImprint( int index ) {
			if (isCancelRow(index) || !matchesSnapshot(index)
					|| !isCandidate(rows.get(index))) return null;
			SoulImprint selected = rows.get(index);
			return soulImprints.contains(selected) ? selected : null;
		}

		private boolean matchesSnapshot( int index ) {
			SoulImprint imprint = rows.get(index);
			return Dungeon.hero == heroAtSnapshot && Dungeon.level == levelAtSnapshot
					&& imprint.state() == states[index]
					&& imprint.actorId() == actorIds[index]
					&& displayedSoldier(imprint) == soldiers[index];
		}

		private boolean isCandidate( SoulImprint imprint ) {
			if (SoulFusionRole.forClass(imprint.mobClass()) == null) return false;
			return imprint.state() == SoulImprint.State.ACTIVE
					|| !activeAtSnapshot && imprint.state() == SoulImprint.State.READY;
		}
	}

	FusionResult attemptFusion( Hero hero, SoulImprint requested ) {
		if (!canUseSoulFusion(hero) || Dungeon.level == null || !isEquipped(hero)) {
			return FusionResult.INVALID;
		}
		if (hero.buff(SoulFusion.class) != null || fusedImprint() != null) {
			return FusionResult.CONDITIONS_CHANGED;
		}
		if (hero.buff(SoulFusion.Cooldown.class) != null) return FusionResult.COOLDOWN;
		if (charge < FUSION_COST) return FusionResult.NO_CHARGE;

		reconcileSoldiers();
		if (!soulImprints.contains(requested)
				|| SoulFusionRole.forClass(requested.mobClass()) == null) {
			return FusionResult.CONDITIONS_CHANGED;
		}

		Mob soldier;
		if (requested.state() == SoulImprint.State.ACTIVE) {
			if (activeImprintCount() != 1) return FusionResult.OTHER_ACTIVE;
			soldier = currentSoldier(requested);
			if (!isFusionRangeValid(hero, soldier)) return FusionResult.TOO_FAR;
		} else if (requested.state() == SoulImprint.State.READY) {
			if (activeImprintCount() != 0) return FusionResult.OTHER_ACTIVE;
			soldier = requested.heldSoldier();
			if (soldier == null) soldier = SoulSoldiers.create(requested.mobClass(), requested.rank());
		} else {
			return FusionResult.CONDITIONS_CHANGED;
		}
		if (soldier == null || soldier.getClass() != requested.mobClass()
				|| !SoulSoldiers.isValidSoulSoldier(soldier) || !soldier.isAlive()) {
			return FusionResult.CONDITIONS_CHANGED;
		}

		// Re-check every mutable prerequisite immediately before the first mutation.
		if (!canUseSoulFusion(hero) || !isEquipped(hero) || charge < FUSION_COST
				|| hero.buff(SoulFusion.class) != null
				|| hero.buff(SoulFusion.Cooldown.class) != null
				|| !soulImprints.contains(requested)) {
			return FusionResult.CONDITIONS_CHANGED;
		}
		if (requested.state() == SoulImprint.State.ACTIVE) {
			if (currentSoldier(requested) != soldier || !isFusionRangeValid(hero, soldier)) {
				return FusionResult.CONDITIONS_CHANGED;
			}
			preserveOffLevel(soldier);
		} else if (requested.state() != SoulImprint.State.READY || activeImprintCount() != 0) {
			return FusionResult.CONDITIONS_CHANGED;
		}

		requested.reconcileSoldierRank(soldier);
		requested.fuse(soldier);
		SoulFusionRole role = SoulFusionRole.forClass(requested.mobClass());
		SoulFusion fusion = Buff.affect(hero, SoulFusion.class, SoulFusion.DURATION)
				.set(soldier.id(), role, requested.rank());
		SoulFusionTrait trait = SoulFusionTrait.forClass(requested.mobClass());
		if (trait != null && trait.implemented()) {
			SoulFusionTraitState state = Buff.affect(hero, SoulFusionTraitState.class).set(
					fusion.actorId(), trait, requested.rank(), hero.HT, hero.lvl);
			state.triggerGhoulShield(hero);
		}
		Buff.affect(hero, SoulFusion.Cooldown.class, SoulFusion.COOLDOWN);
		charge -= FUSION_COST;
		reconcileDomainMarks();
		reconcileSoulSkillAction(hero);
		updateQuickslot();
		hero.spendAndNext(Actor.TICK);
		return FusionResult.SUCCESS;
	}

	private static boolean isFusionRangeValid( Hero hero, Mob soldier ) {
		return hero != null && soldier != null && Dungeon.level != null
				&& Dungeon.level.heroFOV != null && soldier.pos >= 0
				&& soldier.pos < Dungeon.level.heroFOV.length
				&& Dungeon.level.heroFOV[soldier.pos]
				&& Dungeon.level.distance(hero.pos, soldier.pos) <= 2;
	}

	private void reportFusionResult( FusionResult result ) {
		switch (result) {
			case SUCCESS:
				GLog.p(Messages.get(this, "fusion_success"));
				break;
			case NO_CHARGE:
				GLog.i(Messages.get(this, "no_charge"));
				break;
			case COOLDOWN:
				GLog.i(Messages.get(this, "fusion_on_cooldown"));
				break;
			case OTHER_ACTIVE:
				GLog.i(Messages.get(this, "fusion_other_active"));
				break;
			case TOO_FAR:
				GLog.i(Messages.get(this, "fusion_too_far"));
				break;
			case CONDITIONS_CHANGED:
				GLog.i(Messages.get(this, "conditions_changed"));
				break;
			case INVALID:
			default:
				GLog.i(Messages.get(this, "no_fusion_soul"));
				break;
		}
	}

	void reportFusionEndResult( FusionResult result ) {
		if (result == FusionResult.SUCCESS) {
			GLog.p(Messages.get(this, "fusion_ended"));
		} else {
			reportFusionResult(result);
		}
	}

	FusionResult attemptEndFusion( Hero hero, boolean spendTurn ) {
		if (hero == null || hero != Dungeon.hero || !isEquipped(hero)
				|| fusedImprint() == null) {
			return FusionResult.INVALID;
		}
		endFusionInternal(hero);
		if (spendTurn) hero.spendAndNext(Actor.TICK);
		return FusionResult.SUCCESS;
	}

	private boolean endFusionInternal( Hero hero ) {
		boolean ended = false;
		for (SoulImprint imprint : soulImprints) {
			if (imprint.state() != SoulImprint.State.FUSED) continue;
			Mob held = imprint.heldSoldier();
			if (held != null && held.getClass() == imprint.mobClass()
					&& held.id() == imprint.actorId()
					&& SoulSoldiers.isValidSoulSoldier(held) && held.isAlive()) {
				imprint.endFusion();
			} else {
				imprint.beginRecovery();
			}
			ended = true;
		}
		if (hero != null) {
			ActionIndicator.clearAction(soulSkillAction);
			Buff.detach(hero, SoulFusion.class);
			Buff.detach(hero, SoulFusion.HexCooldown.class);
			SoulFusionTraitState.detachAll(hero);
		}
		if (ended) updateQuickslot();
		return ended;
	}

	// ---- Manual Soul Skills (NEC-100) ----

	private void showSoulSkillSelection( Hero hero ) {
		SoulSkillSnapshot snapshot = new SoulSkillSnapshot(hero);
		if (!snapshot.validBase()) {
			reportSoulSkillResult(SoulSkillResult.CONDITIONS_CHANGED);
			return;
		}
		if (hero.buff(SoulFusionTraitState.SoulSkillCooldown.class) != null) {
			reportSoulSkillResult(SoulSkillResult.COOLDOWN);
			return;
		}
		if (snapshot.trait == SoulFusionTrait.BONE_SHARD_BURST
				&& snapshot.state.boneShards() <= 0
				|| snapshot.trait == SoulFusionTrait.CURSE_HARVEST
				&& hero.buff(SoulFusionTraitState.CurseHarvestMark.class) == null) {
			reportSoulSkillResult(SoulSkillResult.NO_RESOURCE);
			return;
		}
		if (snapshot.trait == SoulFusionTrait.DISCARDED_SHELL) {
			reportSoulSkillResult(commitSoulSkill(snapshot, hero.pos));
			return;
		}
		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public void onSelect( Integer cell ) {
				if (cell != null) reportSoulSkillResult(commitSoulSkill(snapshot, cell));
			}

			@Override
			public String prompt() {
				return Messages.get(SoulOrb.this, "soul_skill_prompt_"
						+ snapshot.trait.name().toLowerCase(Locale.ENGLISH));
			}

			@Override public String practiceHint() {
				return snapshot.trait == SoulFusionTrait.SOUL_CHAIN && Dungeon.level instanceof TutorialLevel
						&& ((TutorialLevel) Dungeon.level).promptingChain() ? "lesson_aim_chain" : null;
			}
		});
	}

	public static boolean showingSoulSkillShortcut() {
		SoulOrb orb = ownedOrb();
		return orb != null && ActionIndicator.action == orb.soulSkillAction;
	}

	SoulSkillResult commitSoulSkill( SoulSkillSnapshot snapshot, int cell ) {
		if (snapshot == null || snapshot.committed || !snapshot.validBase()) {
			return SoulSkillResult.CONDITIONS_CHANGED;
		}
		Hero hero = snapshot.hero;
		SoulFusionTraitState state = snapshot.state;
		if (hero.buff(SoulFusionTraitState.SoulSkillCooldown.class) != null) {
			return SoulSkillResult.COOLDOWN;
		}

		Char chainTarget = null;
		int chainDestination = -1;
		Char harvestTarget = null;
		int harvestStage = 0;
		int committedShards = 0;
		switch (snapshot.trait) {
			case BONE_SHARD_BURST:
				committedShards = state.boneShards();
				if (committedShards <= 0) return SoulSkillResult.NO_RESOURCE;
				if (!validVisibleLinePoint(hero, cell, 4)) return SoulSkillResult.INVALID;
				break;
			case HUNTING_LEAP:
				if (!validHuntingLeap(hero, cell)) return SoulSkillResult.INVALID;
				break;
			case SOUL_CHAIN:
				chainTarget = validSoulChainTarget(hero, cell);
				if (chainTarget == null) return SoulSkillResult.INVALID;
				chainDestination = Guard.chainDestination(hero, chainTarget);
				if (chainDestination < 0) return SoulSkillResult.INVALID;
				break;
			case DISCARDED_SHELL:
				break;
			case CURSE_HARVEST:
				harvestTarget = validCurseHarvestTarget(hero, state, cell);
				if (harvestTarget == null) return SoulSkillResult.INVALID;
				harvestStage = state.curseHarvestStage(hero, harvestTarget.id());
				if (harvestStage <= 0) return SoulSkillResult.INVALID;
				break;
			default:
				return SoulSkillResult.INVALID;
		}

		// Final authoritative validation immediately before the first mutation. A repeated selector
		// callback cannot pass this guard after the cooldown/resource mutation below.
		if (!snapshot.validBase() || hero.buff(SoulFusionTraitState.SoulSkillCooldown.class) != null) {
			return SoulSkillResult.CONDITIONS_CHANGED;
		}
		snapshot.committed = true;
		state.beginManualSkillCooldown(hero);
		ActionIndicator.clearAction(soulSkillAction);

		switch (snapshot.trait) {
			case BONE_SHARD_BURST:
				state.consumeBoneShards();
				break;
			case HUNTING_LEAP:
				state.beginHuntingLeapWindow(hero);
				break;
			case DISCARDED_SHELL:
				state.beginDiscardedShell(hero);
				break;
			case CURSE_HARVEST:
				state.consumeCurseHarvestMark(hero);
				break;
			default:
				break;
		}

		SoulSkillCast cast = new SoulSkillCast(snapshot, cell, committedShards,
				chainTarget, chainDestination, harvestTarget, harvestStage);
		// Cost and short-lived preparations begin at confirmation, never at a later visual callback.
		hero.spend(Actor.TICK);
		hero.busy();
		// The pull is decided here, with the target it was validated against. Left to the
		// animation callback, a turn that advanced meanwhile could cancel it after the
		// target's sprite had already slid, leaving that sprite on a cell it did not occupy.
		if (snapshot.trait == SoulFusionTrait.SOUL_CHAIN) cast.pullChainTarget();
		launchSoulSkillVisual(cast);
		return SoulSkillResult.SUCCESS;
	}

	private void launchSoulSkillVisual( SoulSkillCast cast ) {
		Hero hero = cast.snapshot.hero;
		if (!hasSoulSkillVisuals(hero)) {
			cast.call();
			return;
		}
		switch (cast.snapshot.trait) {
			case BONE_SHARD_BURST:
				hero.sprite.attack(cast.cell, cast);
				break;
			case HUNTING_LEAP:
				hero.sprite.jump(hero.pos, cast.cell, cast);
				break;
			case SOUL_CHAIN:
				if (cast.chainTarget.sprite != null && cast.chainTarget.sprite.parent != null) {
					Guard.animateChainPull(hero, cast.chainTarget, cast.chainOrigin,
							cast.chainDestination, cast);
				} else {
					cast.call();
				}
				break;
			case DISCARDED_SHELL:
				hero.sprite.operate(hero.pos, cast);
				break;
			case CURSE_HARVEST:
				MagicMissile.boltFromChar(hero.sprite.parent, MagicMissile.SHADOW,
						hero.sprite, cast.cell, cast);
				hero.sprite.zap(cast.cell);
				Sample.INSTANCE.play(Assets.Sounds.ZAP);
				break;
			default:
				cast.call();
				break;
		}
	}

	private static boolean hasSoulSkillVisuals( Hero hero ) {
		return hero != null && hero.sprite != null && hero.sprite.parent != null;
	}

	private final class SoulSkillCast implements Callback {
		final SoulSkillSnapshot snapshot;
		final int cell;
		final int shards;
		final Char chainTarget;
		final int chainOrigin;
		final int chainDestination;
		final Char harvestTarget;
		final int harvestOrigin;
		final int harvestStage;
		boolean resolved;

		SoulSkillCast( SoulSkillSnapshot snapshot, int cell, int shards,
				Char chainTarget, int chainDestination, Char harvestTarget, int harvestStage ) {
			this.snapshot = snapshot;
			this.cell = cell;
			this.shards = shards;
			this.chainTarget = chainTarget;
			this.chainOrigin = chainTarget == null ? -1 : chainTarget.pos;
			this.chainDestination = chainDestination;
			this.harvestTarget = harvestTarget;
			this.harvestOrigin = harvestTarget == null ? -1 : harvestTarget.pos;
			this.harvestStage = harvestStage;
		}

		@Override
		public void call() {
			if (resolved) return;
			resolved = true;
			Hero hero = snapshot.hero;
			SoulFusionTraitState state = snapshot.state;
			try {
				if (!snapshot.validBase()) {
					clearUnresolvedPreparation(hero);
					return;
				}
				switch (snapshot.trait) {
					case BONE_SHARD_BURST:
						if (!validVisibleLinePoint(hero, cell, 4)) return;
						if (hasSoulSkillVisuals(hero)) {
							CellEmitter.get(cell).burst(Speck.factory(Speck.RATTLE), 5);
							Sample.INSTANCE.play(Assets.Sounds.BONES);
						}
						int rawPhysicalDamage = shards * state.power();
						for (Char target : boneShardTargets(cell)) {
							applyBoneShardDamage(hero, target, rawPhysicalDamage);
						}
						break;
					case HUNTING_LEAP:
						if (!validHuntingLeap(hero, cell)) {
							clearUnresolvedPreparation(hero);
							return;
						}
						hero.move(cell, false);
						if (hero.sprite != null) hero.sprite.place(hero.pos);
						Dungeon.observe();
						GameScene.updateFog();
						break;
					case SOUL_CHAIN:
						// The pull itself happened at commit; the finally block lands the sprite.
						break;
					case DISCARDED_SHELL:
						// The stance itself began at commit; reaching this callback only validates it.
						break;
					case CURSE_HARVEST:
						if (harvestTarget == null || harvestTarget.pos != harvestOrigin
								|| Actor.findChar(harvestOrigin) != harvestTarget
								|| !harvestTarget.isAlive()
								|| harvestTarget.alignment != Char.Alignment.ENEMY
								|| !validVisibleLinePoint(hero, harvestOrigin, 4)) return;
						harvestTarget.damage((harvestStage + 1) * state.power(),
								new CurseHarvestDamage(hero, state));
						break;
					default:
						break;
				}
			} finally {
				// Wherever the slide ended, the target is drawn on the cell it occupies.
				if (chainTarget != null && chainTarget.sprite != null && chainTarget.isAlive()) {
					chainTarget.sprite.place(chainTarget.pos);
				}
				if (hero.sprite != null) {
					hero.sprite.place(hero.pos);
					hero.sprite.idle();
				}
				// Practice never waits on a Soul Skill, so no lesson can stall on its cooldown.
				if (Dungeon.level instanceof TutorialLevel) {
					Buff.detach(hero, SoulFusionTraitState.SoulSkillCooldown.class);
				}
				hero.next();
			}
		}

		void pullChainTarget() {
			chainTarget.pos = chainDestination;
			onCharacterPositionChanged(chainTarget, chainOrigin);
			Dungeon.level.occupyCell(chainTarget);
			if (!chainTarget.isImmune(Roots.class)) {
				Buff.prolong(chainTarget, Roots.class, snapshot.state.soulChainRootsDuration());
			}
			Dungeon.observe();
			GameScene.updateFog();
			if (Dungeon.level instanceof TutorialLevel) {
				((TutorialLevel) Dungeon.level).pulledWithChain(chainTarget);
			}
		}

		private void clearUnresolvedPreparation( Hero hero ) {
			if (snapshot.trait == SoulFusionTrait.HUNTING_LEAP) {
				Buff.detach(hero, SoulFusionTraitState.HuntingLeapWindow.class);
			} else if (snapshot.trait == SoulFusionTrait.DISCARDED_SHELL) {
				Buff.detach(hero, SoulFusionTraitState.DiscardedShellStance.class);
			}
		}
	}

	private static boolean validVisibleLinePoint( Hero hero, int cell, int range ) {
		return hero != null && Dungeon.level != null && Dungeon.level.heroFOV != null
				&& cell >= 0 && cell < Dungeon.level.length() && Dungeon.level.heroFOV[cell]
				&& Dungeon.level.distance(hero.pos, cell) <= range
				&& new Ballistica(hero.pos, cell,
				Ballistica.STOP_TARGET | Ballistica.STOP_SOLID).collisionPos == cell;
	}

	private static boolean clearLine( int from, int to ) {
		return Dungeon.level != null && new Ballistica(from, to,
				Ballistica.STOP_TARGET | Ballistica.STOP_SOLID).collisionPos == to;
	}

	private static ArrayList<Char> boneShardTargets( int center ) {
		ArrayList<Char> result = new ArrayList<>();
		for (Char ch : Actor.chars()) {
			if (ch.isAlive() && ch.alignment == Char.Alignment.ENEMY
					&& Dungeon.level.distance(center, ch.pos) <= 1
					&& clearLine(center, ch.pos)) result.add(ch);
		}
		result.sort(Comparator.comparingInt(ch -> ch.pos));
		while (result.size() > 3) result.remove(result.size() - 1);
		return result;
	}

	private static void applyBoneShardDamage( Hero hero, Char target, int rawDamage ) {
		if (target == null || !target.isAlive() || rawDamage <= 0) return;
		int damage = target.defenseProc(hero, rawDamage);
		if (damage < 0 || !target.isAlive()) return;
		damage = Math.max(0, damage - Math.round(
				target.drRoll() * AscensionChallenge.statModifier(target)));
		target.damage(damage, BoneShardDamage.INSTANCE);
	}

	private static boolean validHuntingLeap( Hero hero, int cell ) {
		if (hero == null || hero.rooted || !validVisibleLinePoint(hero, cell, 3)
				|| cell == hero.pos || Actor.findChar(cell) != null
				|| !(Dungeon.level.passable[cell] || Dungeon.level.avoid[cell])
				|| Dungeon.level.pit[cell]) return false;
		Ballistica path = new Ballistica(hero.pos, cell, Ballistica.STOP_TARGET);
		if (path.collisionPos != cell) return false;
		for (int pathCell : path.subPath(1, path.dist)) {
			if (!(Dungeon.level.passable[pathCell] || Dungeon.level.avoid[pathCell])
					|| Dungeon.level.pit[pathCell]
					|| Actor.findChar(pathCell) != null) return false;
		}
		return true;
	}

	private static Char validSoulChainTarget( Hero hero, int cell ) {
		if (hero == null || cell < 0 || cell >= Dungeon.level.length() || !Dungeon.level.heroFOV[cell]) return null;
		Char target = Actor.findChar(cell);
		return target != null && target.isAlive() && target.alignment == Char.Alignment.ENEMY ? target : null;
	}

	private static Char validCurseHarvestTarget( Hero hero, SoulFusionTraitState state,
			int cell ) {
		if (!validVisibleLinePoint(hero, cell, 4)) return null;
		Char target = Actor.findChar(cell);
		return target != null && target.isAlive() && target.alignment == Char.Alignment.ENEMY
				&& state.curseHarvestStage(hero, target.id()) > 0 ? target : null;
	}

	private void reportSoulSkillResult( SoulSkillResult result ) {
		if (result == SoulSkillResult.SUCCESS || result == SoulSkillResult.CANCELLED) return;
		String key = result == SoulSkillResult.COOLDOWN ? "soul_skill_cooldown"
				: result == SoulSkillResult.NO_RESOURCE ? "soul_skill_no_resource"
				: result == SoulSkillResult.CONDITIONS_CHANGED ? "conditions_changed"
				: "soul_skill_invalid";
		GLog.i(Messages.get(this, key));
	}

	class SoulSkillSnapshot {
		final Hero hero;
		final Level level;
		final int depth;
		final int branch;
		final HeroSubClass subClass;
		final int heroLevel;
		final SoulImprint imprint;
		final Mob soldier;
		final int actorId;
		final SoulFusionTrait trait;
		final SoulFusionTraitState state;
		boolean committed;

		SoulSkillSnapshot( Hero hero ) {
			this.hero = hero;
			this.level = Dungeon.level;
			this.depth = Dungeon.depth;
			this.branch = Dungeon.branch;
			this.subClass = hero == null ? null : hero.subClass;
			this.heroLevel = hero == null ? -1 : hero.lvl;
			this.imprint = fusedImprint();
			this.soldier = imprint == null ? null : imprint.heldSoldier();
			this.actorId = imprint == null ? 0 : imprint.actorId();
			this.trait = imprint == null ? null : SoulFusionTrait.forClass(imprint.mobClass());
			this.state = hero == null ? null : hero.buff(SoulFusionTraitState.class);
		}

		boolean validBase() {
			return hero != null && hero == Dungeon.hero && level != null && level == Dungeon.level
					&& depth == Dungeon.depth && branch == Dungeon.branch
					&& hero.subClass == subClass && hero.lvl == heroLevel
					&& isSoulbinder(hero) && isEquipped(hero) && soulImprints.contains(imprint)
					&& imprint != null && imprint.state() == SoulImprint.State.FUSED
					&& soldier != null && imprint.heldSoldier() == soldier
					&& soldier.id() == actorId && imprint.actorId() == actorId
					&& isManualSoulSkill(trait)
					&& state != null && state == hero.buff(SoulFusionTraitState.class)
					&& state.actorId() == actorId && state.trait() == trait
					&& activeTraitState(hero) == state;
		}
	}

	/** Presentation-only mapping; NONE keeps the Orb visual for unknown or passive traits. */
	static int soulSkillIcon(SoulFusionTrait trait) {
		if (trait == null) return HeroIcon.NONE;
		switch (trait) {
			case BONE_SHARD_BURST: return HeroIcon.BONE_SHARDS;
			case HUNTING_LEAP: return HeroIcon.HUNTING_LEAP;
			case SOUL_CHAIN: return HeroIcon.SOUL_CHAIN;
			case DISCARDED_SHELL: return HeroIcon.DISCARDED_SHELL;
			case CURSE_HARVEST: return HeroIcon.CURSE_HARVEST;
			default: return HeroIcon.NONE;
		}
	}

	private class SoulSkillAction implements ActionIndicator.Action {
		@Override
		public String actionName() {
			return Messages.get(SoulOrb.this, "ac_soul_skill");
		}

		@Override
		public Visual primaryVisual() {
			// Rendering reads only the hero's existing trait snapshot. Ownership/readiness
			// stays on the actor thread in reconcileSoulSkillAction.
			Hero hero = Dungeon.hero;
			SoulFusionTraitState state = hero == null ? null : hero.buff(SoulFusionTraitState.class);
			int icon = soulSkillIcon(state == null ? null : state.trait());
			return icon == HeroIcon.NONE ? new ItemSprite(SoulOrb.this) : new HeroIcon(icon);
		}

		@Override
		public int indicatorColor() {
			return 0x007f7f;
		}

		@Override
		public void doAction() {
			Hero hero = Dungeon.hero;
			if (hero != null) execute(hero, AC_SOUL_SKILL);
		}
	}

	private void reconcileSoulSkillAction( Hero hero ) {
		SoulFusionTraitState state = activeTraitState(hero);
		boolean ready = state != null && state.isManualTrait()
				&& hero.buff(SoulFusionTraitState.SoulSkillCooldown.class) == null
				&& (state.trait() != SoulFusionTrait.BONE_SHARD_BURST || state.boneShards() > 0)
				&& (state.trait() != SoulFusionTrait.CURSE_HARVEST
				|| hero.buff(SoulFusionTraitState.CurseHarvestMark.class) != null);
		if (ready) ActionIndicator.trySetAction(soulSkillAction);
		else ActionIndicator.clearAction(soulSkillAction);
	}

	/** Actor-thread timer transition hook; invalid ownership can only clear this Orb's action. */
	public static void onSoulSkillReadinessChanged( Hero hero ) {
		if (hero == null || hero != Dungeon.hero) return;
		SoulOrb orb = ownedOrb();
		if (orb != null) orb.reconcileSoulSkillAction(hero);
	}

	/** Idempotent common landing for expiry, death, transition and loss of Orb availability. */
	public static boolean endFusion( Hero hero ) {
		boolean ended = false;
		if (hero != null) {
			for (Item item : hero.belongings) {
				if (item instanceof SoulOrb) {
					ended |= ((SoulOrb)item).endFusionInternal(hero);
				}
			}
			if (!ended) {
				Buff.detach(hero, SoulFusion.class);
				Buff.detach(hero, SoulFusion.HexCooldown.class);
				SoulFusionTraitState.detachAll(hero);
			}
		}
		return ended;
	}

	// ---- absorb and merge (NEC-082) ----

	// A stored imprint is a legal absorb sacrifice exactly when it is not ACTIVE: an ACTIVE soul is
	// standing on the grid, so dissolving it would silently kill a soldier. RESTING and READY souls
	// are both legal. Pure query, no reconcile, no actor-thread lookup.
	private static boolean isAbsorbable( SoulImprint imprint ) {
		return imprint != null && imprint.state() != SoulImprint.State.ACTIVE
				&& imprint.state() != SoulImprint.State.FUSED && imprint.state() != SoulImprint.State.PARKED;
	}

	private int absorbableImprintCount() {
		int count = 0;
		for (SoulImprint imprint : soulImprints) {
			if (isAbsorbable(imprint)) count++;
		}
		return count;
	}

	// The absorb decision as a pure, headless-drivable predicate: the hero owns this equipped Orb
	// and the named index points at a non-ACTIVE stored imprint. It never touches charge, the active
	// cap, an active claim or the anchor. An empty Orb has no such index, so absorbing one is refused
	// here rather than by a separate check.
	boolean isValidAbsorb( Hero hero, int index ) {
		if (trainingOrb(hero)) return false;
		if (hero == null || hero != Dungeon.hero || !isEquipped(hero)) {
			return false;
		}
		return index >= 0 && index < soulImprints.size() && isAbsorbable(soulImprints.get(index));
	}

	// Dissolves one stored, non-ACTIVE imprint into the Orb: removes it, freeing its storage slot,
	// and below the level cap converts its soulPower into strictly-reduced Orb XP through
	// absorbExperienceGain. At the cap level and XP both stay unchanged. Never spends charge (absorb
	// is not a harvest), never adds persistent state, and never touches the active-soldier cap, an
	// active claim or the Bond Leap anchor. On any refusal nothing is mutated and no turn is spent;
	// on success it spends exactly one turn.
	SoulActionResult attemptAbsorb( Hero hero, int index ) {
		if (!isValidAbsorb(hero, index)) {
			return SoulActionResult.INVALID;
		}
		SoulImprint sacrifice = soulImprints.remove(index);
		discardHeldSoldierOf(sacrifice);
		gainAbsorbExperience(hero.lvl, sacrifice.soulPower());
		updateQuickslot();
		hero.spendAndNext(Actor.TICK);
		return SoulActionResult.SUCCESS;
	}

	private void gainAbsorbExperience( int heroLevel, int soulPower ) {
		if (isAtLevelCap()) {
			return;
		}
		exp += absorbExperienceGain(heroLevel, soulPower);
		while (level() < levelCap && exp >= experienceToNextLevel()) {
			exp -= experienceToNextLevel();
			upgrade();
		}
	}

	// A dissolved sacrifice may carry a held (recalled) soldier off the level. It is never ACTIVE
	// here — absorb and merge both refuse an ACTIVE donor — so there is no on-level soldier to
	// remove, only the held actor to release. This never reaches an ACTIVE claim or the anchor.
	private static void discardHeldSoldierOf( SoulImprint imprint ) {
		Mob held = imprint == null ? null : imprint.heldSoldier();
		if (held != null) {
			discardSoldier(held);
		}
	}

	// Whether one stored imprint may be merged into another: the donor is non-ACTIVE, the two are
	// distinct imprints of the exact same audited monster class, and the target is below MAX_RANK.
	// Exact class equality deliberately keeps parent/rare variants and the three shaman masks
	// separate. Soul power is irrelevant because a merge never transfers another kind's traits.
	// Pure over the two imprints, safe from any thread.
	static boolean isValidMergePair( SoulImprint donor, SoulImprint target ) {
		if (donor == null || target == null || donor == target) {
			return false;
		}
		if (donor.state() == SoulImprint.State.PARKED || target.state() == SoulImprint.State.PARKED
				|| donor.state() == SoulImprint.State.ACTIVE
				|| donor.state() == SoulImprint.State.FUSED
				|| target.state() == SoulImprint.State.FUSED) {
			return false;
		}
		if (donor.mobClass() != target.mobClass()) {
			return false;
		}
		return target.canRankUp();
	}

	// Whether the given imprint is a legal merge donor for any stored target.
	private boolean hasMergeTargetFor( SoulImprint donor ) {
		for (SoulImprint candidate : soulImprints) {
			if (isValidMergePair(donor, candidate)) {
				return true;
			}
		}
		return false;
	}

	// Whether the hero has merge permission and any legal pair exists. Pure roster scan for actions.
	private boolean hasAnyMergePair( Hero hero ) {
		if (!canAdvanceSoulImprintRank(hero)) {
			return false;
		}
		for (SoulImprint donor : soulImprints) {
			if (hasMergeTargetFor(donor)) {
				return true;
			}
		}
		return false;
	}

	// The merge decision as a pure, headless-drivable predicate: the hero is a Soulbinder, owns this
	// equipped Orb, and both indices point at stored imprints forming a legal merge pair. It never
	// touches charge, the active cap, an active claim or the anchor.
	boolean isValidMerge( Hero hero, int donorIndex, int targetIndex ) {
		if (!canAdvanceSoulImprintRank(hero) || hero != Dungeon.hero || !isEquipped(hero)) {
			return false;
		}
		if (donorIndex < 0 || donorIndex >= soulImprints.size()
				|| targetIndex < 0 || targetIndex >= soulImprints.size()
				|| donorIndex == targetIndex) {
			return false;
		}
		return isValidMergePair(soulImprints.get(donorIndex), soulImprints.get(targetIndex));
	}

	// Dissolves one stored imprint to bank exactly one duplicate toward the same class's next rank
	// through NEC-081's bankDuplicateForRankUp, so there is only one rank progression in the codebase.
	// The rank advances only when NEC-081's 1/2/3 cost is met; the donor is removed and its slot
	// freed. Never spends charge, never adds persistent state, and never touches the active-soldier
	// cap, an active claim or the anchor. On any refusal nothing is consumed and no turn is spent;
	// on success it spends exactly one turn. The target index is captured before the removal, so it
	// is resolved against the live roster after the donor is gone to stay pointing at the target.
	SoulActionResult attemptMerge( Hero hero, int donorIndex, int targetIndex ) {
		if (!isValidMerge(hero, donorIndex, targetIndex)) {
			return SoulActionResult.INVALID;
		}
		SoulImprint target = soulImprints.get(targetIndex);
		SoulImprint donor = soulImprints.remove(donorIndex);
		discardHeldSoldierOf(donor);
		// The imprint is the single authority for rank (locked decision 8): banking here advances the
		// rank only when the 1/2/3 cost is met and re-pins a held soldier's ceiling with no free heal.
		// A live ACTIVE target on the grid is re-pinned by the Orb reconcile on its next tick.
		target.bankDuplicateForRankUp();
		updateQuickslot();
		hero.spendAndNext(Actor.TICK);
		return SoulActionResult.SUCCESS;
	}

	private void showAbsorbSelection( Hero hero ) {
		final AbsorbChoices choices = absorbChoices();
		// Every stored soul is standing on the grid, or the Orb is empty: no row could be picked, so
		// opening a window offering only "cancel" reads like a bug. Say why instead and leave the
		// turn, the charge and the roster untouched.
		if (!choices.hasAbsorbableRow()) {
			GLog.i(Messages.get(this, "no_absorbable_soul"));
			return;
		}
		GameScene.show(new WndSoulOptions(new ItemSprite(this),
				Messages.get(this, "absorb_title"),
				Messages.get(this, "absorb_prompt"),
				choices.options()) {
			@Override
			protected boolean enabled( int index ) {
				return choices.enabled(index);
			}

			@Override
			protected void onSelect( int index ) {
				if (choices.isCancelRow(index)) {
					return;
				}
				SoulImprint selected = choices.selectedImprint(index);
				if (selected == null) {
					reportAbsorbResult(SoulActionResult.CONDITIONS_CHANGED);
				} else if (isAtLevelCap()) {
					showMaxLevelAbsorbConfirmation(selected);
				} else {
					reportAbsorbResult(absorbSelectedRow(choices, index));
				}
			}
		});
	}

	// At +10 absorb remains the explicit way to clear an unwanted imprint, but the otherwise
	// immediate selection gets a second destructive-action confirmation because no Orb XP can be
	// gained. The chosen object, not its old row number, is carried into the confirmation callback.
	private void showMaxLevelAbsorbConfirmation( final SoulImprint expected ) {
		if (!isAtLevelCap() || absorbableSnapshotIndex(Dungeon.hero, expected) == NO_REPLACEMENT) {
			reportAbsorbResult(SoulActionResult.CONDITIONS_CHANGED);
			return;
		}
		GameScene.show(new WndSoulOptions(new ItemSprite(this),
				Messages.get(this, "absorb_title"),
				maxLevelAbsorbPrompt(expected),
				Messages.get(this, "confirm"),
				Messages.get(this, "cancel")) {
			@Override
			protected void onSelect( int index ) {
				if (index == 0) {
					reportAbsorbResult(confirmMaxLevelAbsorb(expected));
				}
			}
		});
	}

	String maxLevelAbsorbPrompt( SoulImprint imprint ) {
		return Messages.get(this, "absorb_max_confirm", rosterName(imprint));
	}

	// Revalidates the exact snapshot identity after the warning window. A removed imprint, a row
	// which became ACTIVE, lost ownership/equipment, or a no-longer-maxed Orb all mean the warned
	// action is stale; none may fall through to whatever imprint inherited the old list index.
	SoulActionResult confirmMaxLevelAbsorb( SoulImprint expected ) {
		if (!isAtLevelCap()) {
			return SoulActionResult.CONDITIONS_CHANGED;
		}
		int imprintIndex = absorbableSnapshotIndex(Dungeon.hero, expected);
		return imprintIndex == NO_REPLACEMENT
				? SoulActionResult.CONDITIONS_CHANGED
				: attemptAbsorb(Dungeon.hero, imprintIndex);
	}

	private int absorbableSnapshotIndex( Hero hero, SoulImprint expected ) {
		int imprintIndex = soulImprints.indexOf(expected);
		return imprintIndex != NO_REPLACEMENT && isValidAbsorb(hero, imprintIndex)
				? imprintIndex : NO_REPLACEMENT;
	}

	SoulActionResult absorbSelectedRow( AbsorbChoices choices, int index ) {
		int imprintIndex = choices.selectedImprintIndex(index);
		return imprintIndex == NO_REPLACEMENT
				? SoulActionResult.CONDITIONS_CHANGED
				: attemptAbsorb(Dungeon.hero, imprintIndex);
	}

	AbsorbChoices absorbChoices() {
		return new AbsorbChoices();
	}

	// The absorb selection window, built on the render thread, so it is a pure snapshot query: it
	// reconciles nothing, mutates nothing, and never walks Dungeon.level.mobs. Every stored imprint
	// is listed and an ACTIVE one is only disabled, so a soul in play is visibly occupying its slot
	// rather than silently missing, and a row reads exactly like its roster line. A pick is remapped
	// onto the live roster by identity and revalidated on the actor thread before anything is consumed.
	class AbsorbChoices {

		private final ArrayList<SoulImprint> rows;
		private final String[] options;

		private AbsorbChoices() {
			rows = new ArrayList<>(soulImprints);
			options = new String[rows.size() + 1];
			for (int i = 0; i < rows.size(); i++) {
				SoulImprint imprint = rows.get(i);
				options[i] = Messages.get(SoulOrb.this, "absorb_option",
						i + 1, rosterName(imprint), stateDescription(imprint));
			}
			options[rows.size()] = Messages.get(SoulOrb.this, "cancel");
		}

		String[] options() {
			return options.clone();
		}

		boolean enabled( int index ) {
			return index < 0 || index >= rows.size() || isAbsorbable(rows.get(index));
		}

		boolean isCancelRow( int index ) {
			return index < 0 || index >= rows.size();
		}

		boolean hasAbsorbableRow() {
			for (SoulImprint imprint : rows) {
				if (isAbsorbable(imprint)) {
					return true;
				}
			}
			return false;
		}

		int selectedImprintIndex( int index ) {
			SoulImprint selected = selectedImprint(index);
			return selected == null ? NO_REPLACEMENT : soulImprints.indexOf(selected);
		}

		SoulImprint selectedImprint( int index ) {
			if (isCancelRow(index) || !isAbsorbable(rows.get(index))) {
				return null;
			}
			SoulImprint selected = rows.get(index);
			return soulImprints.contains(selected) && isAbsorbable(selected) ? selected : null;
		}
	}

	private void showMergeDonorSelection( Hero hero ) {
		if (!canAdvanceSoulImprintRank(hero)) {
			GLog.i(Messages.get(this, "conditions_changed"));
			return;
		}
		final MergeDonorChoices choices = mergeDonorChoices();
		if (!choices.hasDonorRow()) {
			GLog.i(Messages.get(this, "no_merge_pair"));
			return;
		}
		GameScene.show(new WndSoulOptions(new ItemSprite(this),
				Messages.get(this, "merge_title"),
				Messages.get(this, "merge_donor_prompt"),
				choices.options()) {
			@Override
			protected boolean enabled( int index ) {
				return choices.enabled(index);
			}

			@Override
			protected void onSelect( int index ) {
				if (choices.isCancelRow(index)) {
					return;
				}
				SoulImprint donor = choices.selectedImprint(index);
				if (donor == null || !soulImprints.contains(donor)) {
					reportMergeResult(SoulActionResult.CONDITIONS_CHANGED);
					return;
				}
				showMergeTargetSelection(donor);
			}
		});
	}

	private void showMergeTargetSelection( final SoulImprint donor ) {
		final MergeTargetChoices choices = mergeTargetChoices(donor);
		if (!choices.hasTargetRow()) {
			reportMergeResult(SoulActionResult.CONDITIONS_CHANGED);
			return;
		}
		GameScene.show(new WndSoulOptions(new ItemSprite(this),
				Messages.get(this, "merge_title"),
				mergeTargetPrompt(donor),
				choices.options()) {
			@Override
			protected boolean enabled( int index ) {
				return choices.enabled(index);
			}

			@Override
			protected void onSelect( int index ) {
				if (choices.isCancelRow(index)) {
					return;
				}
				// Resolve the target and snapshot its rank before the merge banks, so the outcome
				// can report a completed rank distinctly from progress that only banked.
				SoulImprint target = choices.selectedImprint(index);
				int rankBefore = target == null ? 0 : target.rank();
				SoulActionResult result = mergeSelectedRow(donor, choices, index);
				reportMergeResult(result, target, rankBefore);
			}
		});
	}

	SoulActionResult mergeSelectedRow( SoulImprint donor, MergeTargetChoices choices,
			int index ) {
		SoulImprint target = choices.selectedImprint(index);
		if (donor == null || target == null) {
			return SoulActionResult.CONDITIONS_CHANGED;
		}
		int donorIndex = soulImprints.indexOf(donor);
		int targetIndex = soulImprints.indexOf(target);
		SoulActionResult result = attemptMerge(Dungeon.hero, donorIndex, targetIndex);
		return result == SoulActionResult.INVALID ? SoulActionResult.CONDITIONS_CHANGED : result;
	}

	MergeDonorChoices mergeDonorChoices() {
		return new MergeDonorChoices();
	}

	MergeTargetChoices mergeTargetChoices( SoulImprint donor ) {
		return new MergeTargetChoices(donor);
	}

	// The selected donor is named with the same rank/bank marker as its donor row, so the second
	// window cannot hide accumulated growth immediately before the destructive choice. Pure read for
	// render-thread use and headless coverage.
	String mergeTargetPrompt( SoulImprint donor ) {
		return Messages.get(this, "merge_target_prompt", rankedRosterName(donor));
	}

	// The merge donor window, a pure render-thread snapshot: every stored imprint is listed, and a
	// row that can be no legal donor for any target is only disabled. A pick is remapped by
	// identity onto the live roster and revalidated on the actor thread before anything is consumed.
	class MergeDonorChoices {

		private final ArrayList<SoulImprint> rows;
		private final String[] options;

		private MergeDonorChoices() {
			rows = canAdvanceSoulImprintRank(Dungeon.hero)
					? new ArrayList<>(soulImprints) : new ArrayList<>();
			options = new String[rows.size() + 1];
			for (int i = 0; i < rows.size(); i++) {
				SoulImprint imprint = rows.get(i);
				options[i] = Messages.get(SoulOrb.this, "merge_donor_option",
						i + 1, rankedRosterName(imprint), stateDescription(imprint));
			}
			options[rows.size()] = Messages.get(SoulOrb.this, "cancel");
		}

		String[] options() {
			return options.clone();
		}

		boolean enabled( int index ) {
			return index < 0 || index >= rows.size()
					|| (canAdvanceSoulImprintRank(Dungeon.hero)
					&& hasMergeTargetFor(rows.get(index)));
		}

		boolean isCancelRow( int index ) {
			return index < 0 || index >= rows.size();
		}

		boolean hasDonorRow() {
			if (!canAdvanceSoulImprintRank(Dungeon.hero)) {
				return false;
			}
			for (SoulImprint imprint : rows) {
				if (hasMergeTargetFor(imprint)) {
					return true;
				}
			}
			return false;
		}

		SoulImprint selectedImprint( int index ) {
			if (!canAdvanceSoulImprintRank(Dungeon.hero) || isCancelRow(index)
					|| !hasMergeTargetFor(rows.get(index))) {
				return null;
			}
			SoulImprint chosen = rows.get(index);
			return soulImprints.contains(chosen) ? chosen : null;
		}
	}

	// The merge target window, a pure render-thread snapshot built for one chosen donor: every
	// stored imprint is listed, and a row that is not a legal target for that donor is only
	// disabled. A pick is remapped by identity and the merge is revalidated on the actor thread.
	class MergeTargetChoices {

		private final SoulImprint donor;
		private final ArrayList<SoulImprint> rows;
		private final String[] options;

		private MergeTargetChoices( SoulImprint donor ) {
			this.donor = donor;
			rows = canAdvanceSoulImprintRank(Dungeon.hero)
					? new ArrayList<>(soulImprints) : new ArrayList<>();
			options = new String[rows.size() + 1];
			for (int i = 0; i < rows.size(); i++) {
				SoulImprint imprint = rows.get(i);
				options[i] = Messages.get(SoulOrb.this, "merge_target_option",
						i + 1, rankedRosterName(imprint), imprint.rank() + 1,
						stateDescription(imprint));
			}
			options[rows.size()] = Messages.get(SoulOrb.this, "cancel");
		}

		String[] options() {
			return options.clone();
		}

		boolean enabled( int index ) {
			return index < 0 || index >= rows.size()
					|| (canAdvanceSoulImprintRank(Dungeon.hero)
					&& isValidMergePair(donor, rows.get(index)));
		}

		boolean isCancelRow( int index ) {
			return index < 0 || index >= rows.size();
		}

		boolean hasTargetRow() {
			if (!canAdvanceSoulImprintRank(Dungeon.hero)) {
				return false;
			}
			for (SoulImprint imprint : rows) {
				if (isValidMergePair(donor, imprint)) {
					return true;
				}
			}
			return false;
		}

		SoulImprint selectedImprint( int index ) {
			if (!canAdvanceSoulImprintRank(Dungeon.hero) || isCancelRow(index)
					|| !isValidMergePair(donor, rows.get(index))) {
				return null;
			}
			SoulImprint chosen = rows.get(index);
			return soulImprints.contains(chosen) ? chosen : null;
		}
	}

	// The bare title-cased imprint name a row shows, matching the summon/recall rows.
	private static String rosterName( SoulImprint imprint ) {
		return Messages.titleCase(imprint.displayName());
	}

	// The imprint name carrying its rank marker and banked progress when it has any, matching the
	// roster block; a rank-0 soul with an empty bank reads exactly as its bare name, and a MAX_RANK
	// soul shows only its rank. Pure read of the imprint, safe from the render thread.
	private String rankedRosterName( SoulImprint imprint ) {
		return rankMarker(rosterName(imprint), imprint);
	}

	// The single formatting authority for a rank-and-progress marker, so the roster, every selection
	// row and the tooltip agree. Renders nothing extra at rank 0 with an empty bank or at MAX_RANK
	// (cost 0); shows "+r (b/c)" while ranked and banking, "+r" while ranked and not, and "(b/c)"
	// while still rank 0 but banking toward rank 1. Pure read of the imprint.
	private String rankMarker( String name, SoulImprint imprint ) {
		int rank = imprint.rank();
		int banked = imprint.bankedDuplicates();
		int cost = imprint.duplicatesForNextRank();
		boolean showBank = cost > 0 && banked > 0;
		if (rank > 0 && showBank) {
			return Messages.get(this, "rank_marker_banked", name, rank, banked, cost);
		}
		if (rank > 0) {
			return Messages.get(this, "rank_marker", name, rank);
		}
		if (showBank) {
			return Messages.get(this, "rank_progress", name, banked, cost);
		}
		return name;
	}

	private void reportAbsorbResult( SoulActionResult result ) {
		switch (result) {
			case SUCCESS:
				GLog.p(Messages.get(this, "absorb_success"));
				break;
			case CONDITIONS_CHANGED:
				GLog.i(Messages.get(this, "conditions_changed"));
				break;
			case INVALID:
			default:
				GLog.i(Messages.get(this, "no_absorbable_soul"));
				break;
		}
	}

	private void reportMergeResult( SoulActionResult result ) {
		switch (result) {
			case SUCCESS:
				GLog.p(Messages.get(this, "merge_success"));
				break;
			case CONDITIONS_CHANGED:
				GLog.i(Messages.get(this, "conditions_changed"));
				break;
			case INVALID:
			default:
				GLog.i(Messages.get(this, "no_merge_pair"));
				break;
		}
	}

	// Reports a merge distinctly from a rank-completing one: a merge that only banked progress says
	// so, one that advanced a rank names the new rank, and a non-success reuses the plain reporter.
	// rankBefore is snapshotted before the merge banks; the target's live rank/bank after tell the
	// two apart. Read of the imprint only, from the actor thread.
	void reportMergeResult( SoulActionResult result, SoulImprint target, int rankBefore ) {
		if (result != SoulActionResult.SUCCESS || target == null
				|| !soulImprints.contains(target)) {
			reportMergeResult(result);
			return;
		}
		// Highlight channel: a rank event is not an ordinary harvest, so it reads distinctly.
		logOnChannel(RANK_OUTCOME_CHANNEL, mergeOutcomeMessage(target, rankBefore));
	}

	// The exact outcome line a successful merge shows: a completed rank names the new rank, while
	// progress that only banked reports the exact number of further harvests still needed (and the
	// "X of Y" fraction) toward the next rank. Pure read of the imprint so a headless test can assert
	// the wording; the reporter only pushes it to the log.
	String mergeOutcomeMessage( SoulImprint target, int rankBefore ) {
		String name = Messages.titleCase(target.displayName());
		if (target.rank() > rankBefore) {
			return Messages.get(this, "merge_advanced", name, target.rank());
		}
		int banked = target.bankedDuplicates();
		int cost = target.duplicatesForNextRank();
		int remaining = cost - banked;
		String key = remaining == 1 ? "merge_banked_one" : "merge_banked";
		return Messages.get(this, key, name, target.rank() + 1, banked, cost, remaining);
	}

	private void reportSummonResult( SoulActionResult result ) {
		switch (result) {
			case SUCCESS:
				GLog.p(Messages.get(this, "summon_success"));
				break;
			case NO_SPACE:
				GLog.i(Messages.get(this, "no_summon_space"));
				break;
			case CONDITIONS_CHANGED:
				GLog.i(Messages.get(this, "conditions_changed"));
				break;
			case INVALID:
			default:
				// A full active roster can have no READY imprint at all. Report the
				// binding constraint before suggesting that another imprint is needed.
				boolean atLimit = Dungeon.hero != null && isEquipped(Dungeon.hero)
						&& occupiedActiveSlotCount() >= activeSoldierLimit(Dungeon.hero);
				String key = !atLimit ? "no_ready_soul"
						: fusedImprint() != null ? "summon_limit_fused" : "summon_limit";
				GLog.i(Messages.get(this, key));
				break;
		}
	}

	private void reportRecallResult( SoulActionResult result ) {
		switch (result) {
			case SUCCESS:
				GLog.p(Messages.get(this, "recall_success"));
				break;
			case CONDITIONS_CHANGED:
				GLog.i(Messages.get(this, "conditions_changed"));
				break;
			case INVALID:
			default:
				GLog.i(Messages.get(this, "no_active_soul"));
				break;
		}
	}

	// Summons whichever soul the roster offers first. No production path calls this
	// form any more — the summon window uses the explicit form below on both of its
	// branches — so it survives as the shorthand the tests summon through.
	SoulActionResult attemptSummon( Hero hero ) {
		return summonImprint(hero, null);
	}

	// Summons one named soul. A null request is a row which mapped onto nothing —
	// cancel, a disabled row, or an imprint which left the roster — and consumes
	// neither a turn nor any state.
	SoulActionResult attemptSummon( Hero hero, SoulImprint requested ) {
		return requested == null ? SoulActionResult.INVALID : summonImprint(hero, requested);
	}

	private SoulActionResult summonImprint( Hero hero, SoulImprint requested ) {
		if (hero == null || hero != Dungeon.hero || Dungeon.level == null || !isEquipped(hero)) {
			return SoulActionResult.INVALID;
		}
		reconcileSoldiers();
		int activeCountBefore = validActiveSoldierCount();
		if (occupiedActiveSlotCount() >= activeSoldierLimit(hero)) {
			return SoulActionResult.INVALID;
		}

		SoulImprint imprint = requested == null
				? readyImprint() : liveSummonableImprint(requested);
		if (imprint == null) {
			return SoulActionResult.INVALID;
		}
		int spawnCell = selectSpawnCell(hero);
		if (spawnCell == -1 || !isValidSpawnCell(hero, spawnCell)) {
			return SoulActionResult.NO_SPACE;
		}

		Mob soldier = imprint.heldSoldier();
		if (soldier == null) {
			soldier = SoulSoldiers.create(imprint.mobClass(), imprint.rank());
		}
		if (soldier == null || !SoulSoldiers.isValidSoulSoldier(soldier)) {
			return SoulActionResult.INVALID;
		}
		if (occupiedActiveSlotCount() >= activeSoldierLimit(hero)
				|| !isValidSpawnCell(hero, spawnCell)) {
			return SoulActionResult.INVALID;
		}

		addSoldier(soldier, spawnCell, Actor.TICK);
		imprint.activate(soldier);
		RegularLevel intro = RegularLevel.soulIntroLevel();
		if (intro != null) intro.soulIntroSummoned(imprint.mobClass());
		Talent.onSoulSoldierSummoned(hero, soldier,
				activeCountBefore, validActiveSoldierCount());
		updateQuickslot();
		hero.spendAndNext(Actor.TICK);
		return SoulActionResult.SUCCESS;
	}

	SoulActionResult attemptRecall( Hero hero ) {
		if (hero == null || hero != Dungeon.hero || Dungeon.level == null || !isEquipped(hero) || trainingOrb(hero)) {
			return SoulActionResult.INVALID;
		}
		reconcileSoldiers();
		return recallImprint(hero, firstActiveImprint());
	}

	SoulActionResult attemptRecall( Hero hero, SoulImprint requested ) {
		return requested == null ? SoulActionResult.INVALID : recallImprint(hero, requested);
	}

	private SoulActionResult recallImprint( Hero hero, SoulImprint requested ) {
		if (hero == null || hero != Dungeon.hero || Dungeon.level == null || !isEquipped(hero) || trainingOrb(hero)) {
			return SoulActionResult.INVALID;
		}
		reconcileSoldiers();
		SoulImprint imprint = liveActiveImprint(requested);
		Mob soldier = currentSoldier(imprint);
		if (imprint == null || soldier == null || !SoulSoldiers.isValidSoulSoldier(soldier)) {
			return SoulActionResult.INVALID;
		}

		preserveOffLevel(soldier);
		imprint.recall(soldier);
		SoulOrbRecharge recharge = hero.buff(SoulOrbRecharge.class);
		if (recharge != null && recharge.cooldown() <= 0f) {
			imprint.deferRecoveryAdvance();
		}
		Talent.onSoulSoldierRecalled(hero);
		updateQuickslot();
		hero.spendAndNext(Actor.TICK);
		return SoulActionResult.SUCCESS;
	}

	private int selectSpawnCell( Hero hero ) {
		ArrayList<Integer> cells = new ArrayList<>();
		for (int offset : PathFinder.NEIGHBOURS8) {
			int cell = hero.pos + offset;
			if (isValidSpawnCell(hero, cell)) {
				cells.add(cell);
			}
		}
		return cells.isEmpty() ? -1 : Random.element(cells);
	}

	// Mirrors Mob.restoreAllies: avoided cells hold traps and similar hazards, so
	// an ally is never placed onto one.
	private static boolean isValidSpawnCell( Hero hero, int cell ) {
		return hero != null && Dungeon.level != null && Dungeon.level.passable != null
				&& Dungeon.level.avoid != null
				&& cell >= 0 && cell < Dungeon.level.length()
				&& Dungeon.level.passable[cell] && !Dungeon.level.avoid[cell]
				&& Actor.findChar(cell) == null;
	}

	private static void addSoldier( Mob soldier, int cell, float delay ) {
		soldier.pos = cell;
		SoulSoldiers.followHero(soldier);
		GameScene.add(soldier, delay);
		Actor.addDelayed(soldier, delay);
		Dungeon.level.occupyCell(soldier);
	}

	private static void preserveOffLevel( Mob soldier ) {
		LinkedHashSet<Buff> buffs = soldier.buffs();
		for (Buff buff : buffs) {
			soldier.remove(buff);
		}
		Actor.remove(soldier);
		Dungeon.level.mobs.remove(soldier);
		if (soldier.sprite != null) {
			soldier.sprite.killAndErase();
			soldier.sprite = null;
		}
		for (Buff buff : buffs) {
			soldier.add(buff);
		}
		soldier.clearTime();
		SoulSoldiers.followHero(soldier);
	}

	// Actor-thread revalidation of a render-thread pick, run after reconciliation
	// and before anything is consumed. The match is by identity, so an imprint
	// which was replaced, dropped, or has stopped being READY since the window
	// opened summons nothing.
	private SoulImprint liveSummonableImprint( SoulImprint requested ) {
		for (SoulImprint imprint : soulImprints) {
			if (imprint == requested && imprint.isSummonable()) {
				return imprint;
			}
		}
		return null;
	}

	private SoulImprint readyImprint() {
		for (SoulImprint imprint : soulImprints) {
			if (imprint.isSummonable()) {
				return imprint;
			}
		}
		return null;
	}

	private SoulImprint activeImprint() {
		for (SoulImprint imprint : soulImprints) {
			if (imprint.state() == SoulImprint.State.ACTIVE) {
				return imprint;
			}
		}
		return null;
	}

	private SoulImprint firstActiveImprint() {
		return activeImprint();
	}

	private ArrayList<SoulImprint> activeImprints() {
		ArrayList<SoulImprint> active = new ArrayList<>();
		for (SoulImprint imprint : soulImprints) {
			if (imprint.state() == SoulImprint.State.ACTIVE) active.add(imprint);
		}
		return active;
	}

	private int activeImprintCount() {
		int count = 0;
		for (SoulImprint imprint : soulImprints) {
			if (imprint.state() == SoulImprint.State.ACTIVE) count++;
		}
		return count;
	}

	private int occupiedActiveSlotCount() {
		int count = 0;
		for (SoulImprint imprint : soulImprints) {
			if (imprint.state() == SoulImprint.State.ACTIVE
					|| imprint.state() == SoulImprint.State.FUSED) count++;
		}
		return count;
	}

	private SoulImprint fusedImprint() {
		for (SoulImprint imprint : soulImprints) {
			if (imprint.state() == SoulImprint.State.FUSED) return imprint;
		}
		return null;
	}

	private static int activeSoldierLimit( Hero hero ) {
		return hero != null && hero.heroClass == HeroClass.SOULCASTER
				&& hero.soulcasterProgressionVersion() != Hero.SOULCASTER_PROGRESSION_LEGACY
				&& hero.subClass == HeroSubClass.SOULCOMMANDER ? 2 : 1;
	}

	private SoulImprint liveActiveImprint( SoulImprint requested ) {
		for (SoulImprint imprint : soulImprints) {
			if (imprint == requested && imprint.state() == SoulImprint.State.ACTIVE) {
				return imprint;
			}
		}
		return null;
	}

	private int validActiveSoldierCount() {
		int count = 0;
		for (SoulImprint imprint : activeImprints()) {
			Mob soldier = currentSoldier(imprint);
			if (SoulSoldiers.isValidSoulSoldier(soldier) && soldier.isAlive()) count++;
		}
		return count;
	}

	/**
	 * Keeps exactly one {@link SoulDomainMark} on the hero per active soldier, and rebuilds the status
	 * bar when any of them changed side.
	 *
	 * <p>Runs on the actor thread from the Orb's own tick, so it may use the live
	 * {@link #activeOwnedSoldiers} lookup. Reconciling from the imprint list every turn rather than
	 * hooking summon, recall and death separately means there is one place this can be wrong instead
	 * of four, and a mark left behind by an old save is cleaned up by the same pass.
	 */
	private void reconcileDomainMarks() {
		Hero hero = Dungeon.hero;
		// activeOwnedSoldiers resolves through the hero's own equipped Orb, so a second Orb that
		// somehow ticked must not adopt its marks.
		if (hero == null || ownedOrb() != this) {
			return;
		}
		boolean rebuild = false;

		List<Mob> soldiers = activeOwnedSoldiers(hero);
		HashSet<Integer> live = new HashSet<>();
		for (Mob soldier : soldiers) {
			live.add(soldier.id());
		}

		HashSet<Integer> marked = new HashSet<>();
		for (SoulDomainMark mark : hero.buffs(SoulDomainMark.class)) {
			boolean present = !mark.isStale() && live.contains(mark.soldierId())
					&& marked.add(mark.soldierId());
			boolean changed = present && mark.refreshState();
			SoulTether.Action action =
					SoulTether.actionFor(present, present && mark.isInside(), changed);
			mark.recordTetherAction(action);
			applyTether(hero, mark.soldier(), mark.soldierId(), action);
			if (!present) {
				// Gone, not ours, or a duplicate for the same soldier: a recalled or fallen soldier
				// takes its icon with it, and is not reported as having walked out.
				mark.detach();
				rebuild = true;
			} else if (changed) {
				rebuild = true;
			}
		}

		for (Mob soldier : soldiers) {
			if (!marked.contains(soldier.id())) {
				SoulDomainMark mark = Buff.append(hero, SoulDomainMark.class);
				mark.track(soldier);
				SoulTether.Action action = SoulTether.actionFor(
						true, SoulDomain.containsForSoldier(hero, soldier), false);
				mark.recordTetherAction(action);
				applyTether(hero, soldier, soldier.id(), action);
				rebuild = true;
			}
		}

		// BuffIndicator only re-tints during layout, which nothing triggers on its own, so a soldier
		// crossing the edge would otherwise keep the colour it had on the turn it was summoned.
		if (rebuild) {
			BuffIndicator.refreshHero();
		}
	}

	private static void applyTether( Hero hero, Mob soldier, int soldierId,
			SoulTether.Action action ) {
		switch (action) {
			case CONNECT:
				SoulTether.connect(hero, soldier, soldierId);
				break;
			case BREAK_AWAY:
				SoulTether.breakAway(hero, soldier, soldierId);
				break;
			case DISCONNECT:
			default:
				SoulTether.disconnect(soldierId);
				break;
		}
	}

	private Mob currentSoldier( SoulImprint imprint ) {
		if (imprint == null || Dungeon.level == null || Dungeon.level.mobs == null) {
			return null;
		}
		for (Mob mob : Dungeon.level.mobs) {
			if (mob.getClass() == imprint.mobClass() && SoulSoldiers.isSoulSoldier(mob)
					&& mob.id() == imprint.actorId() && mob.isAlive()) {
				return mob;
			}
		}
		return null;
	}

	/** Whether this exact on-level soldier is claimed ACTIVE by any Orb the hero owns. */
	public static boolean ownsActiveSoldier( Mob soldier ) {
		if (soldier == null || Dungeon.hero == null) {
			return false;
		}
		for (Item item : Dungeon.hero.belongings) {
			if (item instanceof SoulOrb && ((SoulOrb)item).ownsActive(soldier)) {
				return true;
			}
		}
		return false;
	}

	/** Actor-thread lookup for the exact living on-level soldier owned by this hero's Orb. */
	public static Mob activeOwnedSoldier( Hero hero ) {
		List<Mob> soldiers = activeOwnedSoldiers(hero);
		return soldiers.isEmpty() ? null : soldiers.get(0);
	}

	/** Actor-thread lookup for every exact living on-level soldier owned by this hero's Orb. */
	public static List<Mob> activeOwnedSoldiers( Hero hero ) {
		if (hero == null || hero != Dungeon.hero) {
			return Collections.emptyList();
		}
		SoulOrb orb = ownedOrb();
		if (orb == null) {
			return Collections.emptyList();
		}
		ArrayList<Mob> soldiers = new ArrayList<>();
		for (SoulImprint imprint : orb.activeImprints()) {
			Mob soldier = orb.currentSoldier(imprint);
			if (SoulSoldiers.isValidSoulSoldier(soldier) && soldier.isAlive()) {
				soldiers.add(soldier);
			}
		}
		return Collections.unmodifiableList(soldiers);
	}

	private boolean ownsActive( Mob soldier ) {
		for (SoulImprint imprint : activeImprints()) {
			if (imprint.mobClass() == soldier.getClass()
					&& imprint.actorId() == soldier.id()
					&& currentSoldier(imprint) == soldier
					&& SoulSoldiers.isValidSoulSoldier(soldier)) {
				return true;
			}
		}
		return false;
	}

	/** Whether an exact living active soldier ID is currently owned by the hero's Orb. */
	public static boolean ownsActiveSoldierId( int actorId ) {
		if (actorId <= 0) return false;
		Actor actor = Actor.findById(actorId);
		return actor instanceof Mob && actor.id() == actorId
				&& ownsActiveSoldier((Mob)actor) && ((Mob)actor).isAlive();
	}

	/** Heals one eligible permanent soldier, breaking equal-health ties by roster order. */
	public static void healWeakestOwnedSoldier( Hero hero, int percent ) {
		if (hero == null || hero != Dungeon.hero || percent <= 0) {
			return;
		}
		SoulOrb orb = ownedOrb();
		if (orb == null) {
			return;
		}

		Mob weakest = null;
		SoulImprint weakestImprint = null;
		for (SoulImprint imprint : orb.soulImprints) {
			Mob candidate = orb.livingSoldier(imprint);
			if (candidate != null && (weakest == null
					|| (long)candidate.HP * weakest.HT < (long)weakest.HP * candidate.HT)) {
				weakest = candidate;
				weakestImprint = imprint;
			}
		}
		if (weakest == null) {
			return;
		}

		int oldHP = weakest.HP;
		int healing = (weakest.HT * percent + 99) / 100;
		weakest.HP = Math.min(weakest.HT, weakest.HP + healing);
		if (weakest.HP == weakest.HT) {
			weakestImprint.clearLivingRecoveryProgress();
			weakestImprint.clearDomainCommunionProgress();
		}
		if (weakest.HP > oldHP && weakest.sprite != null) {
			weakest.sprite.showStatusWithIcon(CharSprite.POSITIVE,
					Integer.toString(weakest.HP - oldHP), FloatingText.HEALING);
		}
	}

	/** Advances every resting soul of the owned Orb by whole rest turns at once. */
	public static void restOwnedSouls( Hero hero, int turns ) {
		if (hero == null || hero != Dungeon.hero || turns <= 0) {
			return;
		}
		SoulOrb orb = ownedOrb();
		if (orb == null) {
			return;
		}
		// Out-of-band rest, so it neither consumes nor sets the deferred advance the
		// ordinary tick uses: a soul which rests to READY here simply has nothing
		// left for the tick to advance.
		for (SoulImprint imprint : orb.soulImprints) {
			if (imprint.advanceRecovery(turns)) {
				GLog.p(Messages.get(SoulOrb.class, "soul_recovered",
						Messages.titleCase(imprint.displayName())));
			}
		}
		orb.updateQuickslot();
	}

	/** Heals every eligible permanent active or living recalled soldier. */
	public static void healAllLivingOwnedSoldiers( Hero hero, int percent ) {
		if (hero == null || hero != Dungeon.hero || percent <= 0) {
			return;
		}
		SoulOrb orb = ownedOrb();
		if (orb == null) {
			return;
		}
		for (SoulImprint imprint : orb.soulImprints) {
			Mob soldier = orb.livingSoldier(imprint);
			if (soldier == null) {
				continue;
			}
			int oldHP = soldier.HP;
			int healing = (soldier.HT * percent + 99) / 100;
			soldier.HP = Math.min(soldier.HT, soldier.HP + healing);
			if (soldier.HP == soldier.HT) {
				imprint.clearLivingRecoveryProgress();
				imprint.clearDomainCommunionProgress();
			}
			if (soldier.HP > oldHP && soldier.sprite != null) {
				soldier.sprite.showStatusWithIcon(CharSprite.POSITIVE,
						Integer.toString(soldier.HP - oldHP), FloatingText.HEALING);
			}
		}
	}

	private Mob livingSoldier( SoulImprint imprint ) {
		if (imprint == null) {
			return null;
		}
		if (imprint.state() == SoulImprint.State.ACTIVE) {
			Mob active = currentSoldier(imprint);
			return SoulSoldiers.isValidSoulSoldier(active) ? active : null;
		}
		if (imprint.state() == SoulImprint.State.READY) {
			Mob held = imprint.heldSoldier();
			if (held != null && held.getClass() == imprint.mobClass()
					&& held.id() == imprint.actorId()
					&& SoulSoldiers.isValidSoulSoldier(held)) {
				return held;
			}
		}
		return null;
	}

	// Reached from Mob.destroy through SoulSoldiers, so an ordinary death and every
	// scripted despawn both rest the imprint immediately rather than waiting for the
	// next reconciliation to notice the soldier is gone.
	public static void notifySoldierDeath( Mob soldier ) {
		SoulOrb orb = ownedOrb();
		if (orb != null) {
			orb.onSoldierDeath(soldier);
		}
	}

	public void onSoldierDeath( Mob soldier ) {
		SoulImprint imprint = activeImprintClaimingDeath(soldier);
		if (imprint == null) {
			return;
		}
		imprint.beginRecovery();
		SoulOrbRecharge recharge = Dungeon.hero == null
				? null : Dungeon.hero.buff(SoulOrbRecharge.class);
		if (recharge != null && recharge.cooldown() <= 0f) {
			imprint.deferRecoveryAdvance();
		}
		updateQuickslot();
	}

	// currentSoldier deliberately remains a live on-level query. At the death seam HP is already
	// zero, so match the still-bound dying object against the ACTIVE claim before destroy removes
	// its actor mapping and buffs. A same-ID callback for any other object is never authoritative.
	private SoulImprint activeImprintClaimingDeath( Mob soldier ) {
		if (soldier == null || !SoulSoldiers.isSoulSoldier(soldier)) {
			return null;
		}
		for (SoulImprint imprint : soulImprints) {
			if (imprint.state() == SoulImprint.State.ACTIVE
					&& imprint.actorId() == soldier.id()
					&& imprint.mobClass() == soldier.getClass()
					&& (imprint.heldSoldier() == soldier
					|| Actor.findById(imprint.actorId()) == soldier)) {
				return imprint;
			}
		}
		return null;
	}

	void prepareForTransition() {
		reconcileSoldiers();
		for (SoulImprint imprint : activeImprints()) {
			Mob soldier = currentSoldier(imprint);
			if (soldier != null) {
				preserveOffLevel(soldier);
				imprint.holdActive(soldier);
			}
		}
	}

	// The City vault quest stores the hero's whole inventory, the Orb with it, before
	// the transition runs, so prepareForTransition() finds no owned Orb and the soldier
	// would be abandoned on the level being left. Recalling here puts the soul back in
	// the Orb as READY instead: it travels inside the stored inventory and is re-summoned
	// on the far side by the player, rather than following the hero into the vault.
	// Unlike attemptRecall this is not a player action, so it costs no turn and ignores
	// the visible-hostile rule; the alternative is losing the soldier outright. The
	// return value says whether one was recalled, leaving the announcement to the caller
	// which already owns the player-facing half of the exchange.
	boolean recallForStorage() {
		endFusionInternal(Dungeon.hero);
		reconcileSoldiers();
		boolean recalledAny = false;
		for (SoulImprint imprint : activeImprints()) {
			Mob soldier = currentSoldier(imprint);
			if (soldier == null || !SoulSoldiers.isValidSoulSoldier(soldier)) continue;
			preserveOffLevel(soldier);
			imprint.recall(soldier);
			SoulOrbRecharge recharge = Dungeon.hero == null
					? null : Dungeon.hero.buff(SoulOrbRecharge.class);
			if (recharge != null && recharge.cooldown() <= 0f) {
				imprint.deferRecoveryAdvance();
			}
			recalledAny = true;
		}
		if (recalledAny) updateQuickslot();
		return recalledAny;
	}

	void reconcileSoldiers() {
		if (Dungeon.level == null || Dungeon.level.mobs == null) {
			return;
		}

		ArrayList<SoulImprint> active = normalizeActiveImprints();
		normalizeHeldIdentityCollisions();
		active = normalizeActiveImprints();
		Map<SoulImprint, Mob> authoritative = new HashMap<>();
		for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (!SoulSoldiers.isSoulSoldier(mob)) {
				continue;
			}
			SoulImprint owner = null;
			for (SoulImprint imprint : active) {
				if (imprint.heldSoldier() == null && mob.getClass() == imprint.mobClass()
						&& mob.id() == imprint.actorId()
						&& SoulSoldiers.isValidSoulSoldier(mob)
						&& !authoritative.containsKey(imprint)) {
					owner = imprint;
					break;
				}
			}
			if (owner != null) {
				authoritative.put(owner, mob);
			} else {
				discardSoldier(mob);
			}
		}
		active = normalizeActiveImprints();

		for (SoulImprint imprint : active) {
			Mob onLevel = authoritative.get(imprint);
			if (onLevel != null) {
				if (!Actor.rebindId(onLevel)) {
					discardSoldier(onLevel);
					imprint.beginRecovery();
				} else {
					// The imprint is authoritative for rank (locked decision 8): force the live
					// soldier's binding rank to match and re-pin its ceiling here, so a rank bought
					// while it was out takes effect without a recall, and a hand-edited binding can
					// never disagree with the imprint or inflate the soldier past rankedHT.
					imprint.reconcileSoldierRank(onLevel);
					imprint.activate(onLevel);
				}
				continue;
			}

			Mob held = imprint.heldSoldier();
			if (held != null) {
				if (!SoulSoldiers.isValidSoulSoldier(held)
						|| held.getClass() != imprint.mobClass()
						|| held.id() != imprint.actorId()) {
					imprint.beginRecovery();
					continue;
				}
				Actor collision = Actor.findById(imprint.actorId());
				if (collision != null && collision != held) {
					imprint.beginRecovery();
					continue;
				}
				int cell = selectSpawnCell(Dungeon.hero);
				if (cell != -1 && isValidSpawnCell(Dungeon.hero, cell)) {
					// Same authority as the live case: a held soldier's binding rank is forced to
					// match the imprint before it re-enters play.
					imprint.reconcileSoldierRank(held);
					addSoldier(held, cell, Actor.TICK);
					imprint.activate(held);
				}
				continue;
			}

			Actor actor = Actor.findById(imprint.actorId());
			if (actor instanceof Mob && SoulSoldiers.isSoulSoldier((Mob)actor)) {
				Mob claimed = (Mob)actor;
				if (claimed.getClass() == imprint.mobClass()
						&& SoulSoldiers.isValidSoulSoldier(claimed)
						&& Mob.isHeldAlly(claimed)) {
					continue;
				}
				discardSoldier(claimed);
			}
			imprint.beginRecovery();
		}
	}

	// Discarding a soldier also clears its own ID lookup and those of its
	// buffs. A malformed save can restore other actors sharing those IDs, so
	// every survivor which is still scheduled is made resolvable again.
	private static void discardSoldier( Mob soldier ) {
		SoulSoldiers.discardForReconciliation(soldier);
		Actor.rebindOrphanedIds();
	}

	private ArrayList<SoulImprint> normalizeActiveImprints() {
		return normalizeActiveImprints(activeSoldierLimit(Dungeon.hero));
	}

	private ArrayList<SoulImprint> normalizeActiveImprints( int limit ) {
		ArrayList<SoulImprint> active = new ArrayList<>();
		HashSet<Integer> actorIds = new HashSet<>();
		limit = Math.max(1, Math.min(2, limit));
		for (SoulImprint imprint : soulImprints) {
			if (imprint.state() == SoulImprint.State.ACTIVE
					|| imprint.state() == SoulImprint.State.FUSED) {
				if (actorIds.size() < limit && actorIds.add(imprint.actorId())) {
					if (imprint.state() == SoulImprint.State.ACTIVE) active.add(imprint);
				} else {
					if (imprint.state() == SoulImprint.State.FUSED
							&& imprint.heldSoldier() != null
							&& SoulSoldiers.isValidSoulSoldier(imprint.heldSoldier())) {
						imprint.endFusion();
					} else {
						imprint.beginRecovery();
					}
				}
			}
		}
		return active;
	}

	/**
	 * Completes nested Hero restoration without consulting Dungeon.hero, which is deliberately null
	 * until Bundle.get(HERO) has returned. The raw iterator includes equipped and nested inventory
	 * items, including items hidden by Lost Inventory.
	 */
	public static void normalizeRestoredActiveClaims( Hero hero ) {
		if (hero == null) {
			return;
		}
		SoulFusion fusion = hero.buff(SoulFusion.class);
		SoulFusion.Cooldown cooldown = hero.buff(SoulFusion.Cooldown.class);
		SoulFusion.HexCooldown hexCooldown = hero.buff(SoulFusion.HexCooldown.class);
		if (fusion != null && !fusion.hasValidRemainingDuration()) {
			Buff.detach(hero, SoulFusion.class);
			Buff.detach(hero, SoulFusion.HexCooldown.class);
		}
		if (cooldown != null && !cooldown.hasValidRemainingDuration()) {
			Buff.detach(hero, SoulFusion.Cooldown.class);
		}
		if (hexCooldown != null && !hexCooldown.hasValidRemainingDuration()) {
			Buff.detach(hero, SoulFusion.HexCooldown.class);
		}
		int limit = activeSoldierLimit(hero);
		SoulOrb validFusionOrb = null;
		for (Item item : hero.belongings) {
			if (item instanceof SoulOrb) {
				SoulOrb orb = (SoulOrb)item;
				orb.normalizeActiveImprints(limit);
				SoulImprint fused = orb.fusedImprint();
				if (fused != null && validFusionOrb == null && orb.isEquipped(hero)
						&& isSoulbinder(hero) && orb.matchesFusionBuff(hero, fused)) {
					validFusionOrb = orb;
				} else if (fused != null) {
					orb.endFusionInternal(hero);
				}
			}
		}
		if (validFusionOrb == null) {
			Buff.detach(hero, SoulFusion.class);
			Buff.detach(hero, SoulFusion.HexCooldown.class);
			SoulFusionTraitState.detachAll(hero);
		}
	}

	private boolean matchesFusionBuff( Hero hero, SoulImprint imprint ) {
		SoulFusion fusion = hero.buff(SoulFusion.class);
		SoulFusion.Cooldown cooldown = hero.buff(SoulFusion.Cooldown.class);
		SoulFusionRole role = SoulFusionRole.forClass(imprint.mobClass());
		SoulFusionTrait trait = SoulFusionTrait.forClass(imprint.mobClass());
		SoulFusionTraitState traitState = hero.buff(SoulFusionTraitState.class);
		boolean traitClaimValid = traitState == null
				? !SoulFusionTraitState.hasAnyHelpers(hero)
				: trait != null && trait.implemented() && traitState.matches(fusion, trait)
				&& traitState.helpersValid(hero);
		return fusion != null && fusion.hasValidClaim() && fusion.hasValidRemainingDuration()
				&& cooldown != null && cooldown.hasValidRemainingDuration() && role != null
				&& imprint.heldSoldier() != null
				&& SoulSoldiers.isValidSoulSoldier(imprint.heldSoldier())
				&& imprint.heldSoldier().id() == imprint.actorId()
				&& fusion.actorId() == imprint.actorId()
				&& fusion.role() == role && fusion.rank() == imprint.rank()
				&& traitClaimValid;
	}

	private void normalizeHeldIdentityCollisions() {
		HashMap<Integer, Mob> heldById = new HashMap<>();
		for (SoulImprint imprint : soulImprints) {
			Mob held = imprint.heldSoldier();
			if (held == null) {
				continue;
			}
			int claimedActorId = imprint.actorId();
			Mob priorHeld = heldById.get(claimedActorId);
			Actor collision = Actor.findById(claimedActorId);
			if ((priorHeld != null && imprint.preservesParkedIdentity()
					|| priorHeld == null && collision != null && collision != held)
					&& (imprint.state() == SoulImprint.State.READY
					|| imprint.state() == SoulImprint.State.FUSED || imprint.state() == SoulImprint.State.PARKED)
					&& imprint.isAdmissible() && Actor.reidentifyUnscheduled(held, priorHeld != null)
					&& imprint.adoptHeldSoldierId(held)) {
				heldById.put(claimedActorId, held);
				heldById.put(imprint.actorId(), held);
				if (imprint.state() == SoulImprint.State.FUSED) {
					endFusionInternal(Dungeon.hero);
				}
				continue;
			}
			heldById.put(imprint.actorId(), held);
			if (priorHeld != null || collision != null && collision != held) {
				if (imprint.state() == SoulImprint.State.ACTIVE
						|| imprint.state() == SoulImprint.State.FUSED) {
					imprint.beginRecovery();
				} else {
					imprint.resetReady();
				}
			}
		}
	}

	private void advanceSoulRecovery() {
		float fallenRecoveryMultiplier = 1f;
		if (Dungeon.hero != null && Dungeon.hero.hasTalent(Talent.RAPID_REFORMATION)) {
			fallenRecoveryMultiplier += 0.25f
					* Dungeon.hero.pointsInTalent(Talent.RAPID_REFORMATION);
		}
		boolean commanderReserve = Dungeon.hero != null
				&& Dungeon.hero.heroClass == HeroClass.SOULCASTER
				&& Dungeon.hero.subClass == HeroSubClass.SOULCOMMANDER
				&& Dungeon.hero.hasTalent(Talent.RESERVE_MAINTENANCE)
				&& validActiveSoldierCount() >= 2;
		for (SoulImprint imprint : soulImprints) {
			if (imprint.consumeDeferredRecoveryAdvance()) {
				continue;
			}
			if (imprint.advanceRecovery(fallenRecoveryMultiplier)) {
				GLog.p(Messages.get(this, "soul_recovered",
						Messages.titleCase(imprint.displayName())));
			} else {
				float livingRecoveryMultiplier = 1f;
				if (Dungeon.hero != null && Dungeon.hero.hasTalent(Talent.SUBSTANTIAL_REST)) {
					livingRecoveryMultiplier += 0.25f
							* Dungeon.hero.pointsInTalent(Talent.SUBSTANTIAL_REST);
				}
				if (commanderReserve) {
					livingRecoveryMultiplier += 0.25f
							* Dungeon.hero.pointsInTalent(Talent.RESERVE_MAINTENANCE);
				}
				imprint.advanceLivingRecovery(livingRecoveryMultiplier);
			}
		}
		advanceDomainCommunion();
	}

	// DOMAIN_COMMUNION: a Soulbinder's owned, living, active soldier standing inside the domain
	// recovers 1%/2%/3% of its maximum health on each ordinary equipped-Orb tick. It reuses this
	// per-tick seam rather than a new Actor and accumulates fractional health on the imprint, so
	// small soldiers receive the advertised percentage over time rather than at least 1 HP every
	// turn. It only ever touches an ACTIVE soldier: a RESTING (fallen) or READY (recalled) soul is
	// never healed here, and because it runs on the tick it grants no instant heal on summon. It is
	// deliberately NOT scaled by domainEffectScale — the talent's own numbers already carry it.
	private void advanceDomainCommunion() {
		Hero hero = Dungeon.hero;
		if (hero == null || ownedOrb() != this
				|| hero.heroClass != HeroClass.SOULCASTER
				|| hero.subClass != HeroSubClass.SOULBINDER
				|| !hero.hasTalent(Talent.DOMAIN_COMMUNION)) {
			return;
		}
		int percent = hero.pointsInTalent(Talent.DOMAIN_COMMUNION);
		if (percent <= 0) {
			return;
		}
		for (SoulImprint imprint : soulImprints) {
			if (imprint.state() != SoulImprint.State.ACTIVE) {
				continue;
			}
			Mob soldier = currentSoldier(imprint);
			if (!SoulSoldiers.isValidSoulSoldier(soldier) || !soldier.isAlive()) {
				imprint.clearDomainCommunionProgress();
				continue;
			}
			if (soldier.HP >= soldier.HT) {
				imprint.clearDomainCommunionProgress();
				continue;
			}
			if (!SoulDomain.containsForSoldier(hero, soldier)) {
				continue;
			}
			int healing = imprint.advanceDomainCommunion(soldier, percent);
			if (healing > 0 && soldier.sprite != null) {
				soldier.sprite.showStatusWithIcon(CharSprite.POSITIVE,
						Integer.toString(healing), FloatingText.HEALING);
			}
		}
	}

	private static SoulOrb ownedOrb() {
		if (Dungeon.hero != null) {
			for (Item item : Dungeon.hero.belongings) {
				if (item instanceof SoulOrb) {
					return (SoulOrb)item;
				}
			}
		}
		return null;
	}

	private static SoulFusion activeFusion( Hero hero ) {
		if (!canUseSoulFusion(hero)) return null;
		SoulFusion fusion = hero.buff(SoulFusion.class);
		if (fusion == null) return null;
		for (Item item : hero.belongings) {
			if (!(item instanceof SoulOrb)) continue;
			SoulOrb orb = (SoulOrb)item;
			SoulImprint imprint = orb.fusedImprint();
			if (orb.isEquipped(hero) && imprint != null && orb.matchesFusionBuff(hero, imprint)) {
				return fusion;
			}
		}
		return null;
	}

	private static SoulFusionTraitState activeTraitState( Hero hero ) {
		SoulFusion fusion = activeFusion(hero);
		if (fusion == null) return null;
		SoulFusionTraitState state = hero.buff(SoulFusionTraitState.class);
		return state != null && state.matches(fusion, state.trait()) && state.helpersValid(hero)
				? state : null;
	}

	/** Observes full health before Hero.damage can reduce it or reject the damage. */
	public static void onHeroDamageStarted( Hero hero ) {
		SoulFusionTraitState state = activeTraitState(hero);
		if (state != null && state.trait() == SoulFusionTrait.BLOOD_RETURN) {
			state.discardBloodReturnFractionAtFullHealth(hero);
		}
	}

	/** Additive term for the hero's ordinary melee, unarmed, thrown and Soul Authority attacks. */
	public static float fusionAttackDamageBonus( Char attacker ) {
		return fusionAttackDamageBonus(attacker, null);
	}

	/** Adds the role bonus and Rat's isolated-target bonus to the existing single accumulator. */
	public static float fusionAttackDamageBonus( Char attacker, Char target ) {
		if (!(attacker instanceof Hero)) return 0f;
		Hero hero = (Hero)attacker;
		SoulFusion fusion = activeFusion(hero);
		if (fusion == null || !hero.isSoulFusionEligibleAttack()) return 0f;
		float bonus = fusion.role() == SoulFusionRole.ATTACK ? fusion.value() / 100f : 0f;
		SoulFusionTraitState state = activeTraitState(hero);
		if (state != null && state.trait() == SoulFusionTrait.ISOLATED_HUNT
				&& isSoleNearbyVisibleEnemy(hero, target)) {
			bonus += state.rankValue(15, 20, 25, 30) / 100f;
		}
		if (state != null && state.trait() == SoulFusionTrait.DEFLECT_AND_RETURN
				&& hero.buff(SoulFusionTraitState.DeflectReturnWindow.class) != null) {
			bonus += state.deflectReturnBonusPercent() / 100f;
		}
		return bonus;
	}

	public static boolean huntersEyeReady( Char attacker, Char target ) {
		if (!(attacker instanceof Hero) || target == null
				|| target.alignment != Char.Alignment.ENEMY) return false;
		Hero hero = (Hero)attacker;
		if (!hero.isSoulFusionEligibleAttack()) return false;
		SoulFusionTraitState state = activeTraitState(hero);
		return state != null && state.trait() == SoulFusionTrait.HUNTERS_EYE
				&& state.huntersEyeReady(hero, target.id());
	}

	public static int reduceArmorByHuntersEye( Char attacker, int armor,
			boolean committed ) {
		if (!committed || !(attacker instanceof Hero)) return armor;
		SoulFusionTraitState state = activeTraitState((Hero)attacker);
		return state == null || state.trait() != SoulFusionTrait.HUNTERS_EYE ? armor
				: Math.round(armor * (1f - state.huntersEyeArmorIgnorePercent() / 100f));
	}

	private static boolean isSoleNearbyVisibleEnemy( Hero hero, Char target ) {
		if (target == null || target.alignment != Char.Alignment.ENEMY || !target.isAlive()
				|| Dungeon.level == null || Dungeon.level.heroFOV == null
				|| target.pos < 0 || target.pos >= Dungeon.level.heroFOV.length
				|| !Dungeon.level.heroFOV[target.pos]
				|| Dungeon.level.distance(hero.pos, target.pos) > 2) return false;
		int enemies = 0;
		for (Char ch : Actor.chars()) {
			if (ch.alignment == Char.Alignment.ENEMY && ch.isAlive()
					&& ch.pos >= 0 && ch.pos < Dungeon.level.heroFOV.length
					&& Dungeon.level.heroFOV[ch.pos]
					&& Dungeon.level.distance(hero.pos, ch.pos) <= 2
					&& ++enemies > 1) return false;
		}
		return enemies == 1;
	}

	/** Multiplicative reduction used only from Char.attack's explicit direct-hit calculation. */
	public static float fusionDirectAttackDamageTakenMultiplier( Char defender ) {
		if (!(defender instanceof Hero)) return 1f;
		SoulFusion fusion = activeFusion((Hero)defender);
		return fusion != null && fusion.role() == SoulFusionRole.GUARD
				? 1f - fusion.value() / 100f : 1f;
	}

	public static float fusionMovementSpeedMultiplier( Hero hero ) {
		SoulFusion fusion = activeFusion(hero);
		return fusion != null && fusion.role() == SoulFusionRole.MOBILITY
				? 1f + fusion.value() / 100f : 1f;
	}

	public static boolean swallowedImpactReady( Char attacker, Char defender ) {
		if (!(defender instanceof Hero) || attacker == null
				|| attacker.alignment == defender.alignment) return false;
		Hero hero = (Hero)defender;
		SoulFusionTraitState state = activeTraitState(hero);
		return state != null && state.trait() == SoulFusionTrait.SWALLOWED_IMPACT
				&& hero.buff(SoulFusionTraitState.SlimeDefenseCooldown.class) == null;
	}

	public static boolean deflectAndReturnReady( Char attacker, Char defender,
			boolean meleeAtAccuracyHit ) {
		if (!(defender instanceof Hero) || attacker == null || !meleeAtAccuracyHit
				|| attacker.alignment == defender.alignment) return false;
		Hero hero = (Hero)defender;
		SoulFusionTraitState state = activeTraitState(hero);
		return state != null && state.trait() == SoulFusionTrait.DEFLECT_AND_RETURN
				&& hero.buff(SoulFusionTraitState.DeflectCooldown.class) == null
				&& hero.paralysed <= 0 && hero.buff(MagicalSleep.class) == null
				&& hero.buff(Sleep.class) == null;
	}

	public static int reduceByDeflectAndReturn( Char defender, int roundedDamage,
			boolean committed ) {
		if (!committed || !(defender instanceof Hero)) return roundedDamage;
		SoulFusionTraitState state = activeTraitState((Hero)defender);
		return state == null || state.trait() != SoulFusionTrait.DEFLECT_AND_RETURN
				? roundedDamage : Math.round(roundedDamage
				* (1f - state.deflectReductionPercent() / 100f));
	}

	public static void onConfirmedDeflectAndReturn( Char defender, boolean committed ) {
		if (!committed || !(defender instanceof Hero)) return;
		Hero hero = (Hero)defender;
		SoulFusionTraitState state = activeTraitState(hero);
		if (state != null && state.trait() == SoulFusionTrait.DEFLECT_AND_RETURN) {
			state.beginDeflect(hero);
		}
	}

	/** Called after the Guard multiplier and before defenseProc/DR. */
	public static int reduceBySwallowedImpact( Char defender, int roundedDamage,
			boolean committed ) {
		if (!committed) return roundedDamage;
		SoulFusionTraitState state = activeTraitState((Hero)defender);
		if (state == null || state.trait() != SoulFusionTrait.SWALLOWED_IMPACT) {
			return roundedDamage;
		}
		return Math.round(roundedDamage
				* (1f - state.rankValue(40, 45, 50, 55) / 100f));
	}

	/** Commits Slime's resource only after defenseProc accepts the real accuracy hit. */
	public static void onConfirmedSwallowedImpact( Char defender, int removedDamage,
			boolean committed ) {
		if (!committed) return;
		Hero hero = (Hero)defender;
		SoulFusionTraitState state = activeTraitState(hero);
		if (state != null && state.trait() == SoulFusionTrait.SWALLOWED_IMPACT) {
			state.beginSlimeDefense(hero, removedDamage);
		}
	}

	/** Monk's readiness is consumed only after a real adjacent accuracy hit. */
	public static boolean blockWithOnePerfectBlock( Char attacker, Char defender ) {
		if (!(defender instanceof Hero) || attacker == null || Dungeon.level == null
				|| attacker.alignment == defender.alignment
				|| !Dungeon.level.adjacent(attacker.pos, defender.pos)) return false;
		Hero hero = (Hero)defender;
		SoulFusionTraitState state = activeTraitState(hero);
		if (state == null || state.trait() != SoulFusionTrait.ONE_PERFECT_BLOCK
				|| hero.buff(SoulFusionTraitState.MonkRecharge.class) != null
				|| hero.paralysed > 0 || hero.buff(MagicalSleep.class) != null
				|| hero.buff(Sleep.class) != null) return false;
		Buff.affect(hero, SoulFusionTraitState.MonkRecharge.class,
				state.rankValue(10, 9, 8, 7));
		return true;
	}

	/** Commits accurate-hit preparation resources only after defenseProc accepts the attack. */
	public static void onConfirmedFusionAttack( Char attacker, Char target,
			boolean huntersEyeWasReady ) {
		if (!(attacker instanceof Hero) || target == null
				|| target.alignment != Char.Alignment.ENEMY) return;
		Hero hero = (Hero)attacker;
		if (!hero.isSoulFusionEligibleAttack()) return;
		SoulFusionTraitState state = activeTraitState(hero);
		if (state == null) return;
		switch (state.trait()) {
			case HUNTERS_EYE:
				if (huntersEyeWasReady) {
					state.consumeHuntersEye(hero);
				} else if (hero.buff(SoulFusionTraitState.HuntersEyeCooldown.class) == null) {
					state.beginHuntersEye(hero, target.id());
				}
				break;
			case SIDE_STEP:
				state.beginSideStep(hero, target.id());
				break;
			case DEFLECT_AND_RETURN:
				if (hero.buff(SoulFusionTraitState.DeflectReturnWindow.class) != null) {
					Buff.detach(hero, SoulFusionTraitState.DeflectReturnWindow.class);
				}
				break;
			case HUNTING_LEAP:
				if (hero.buff(SoulFusionTraitState.HuntingLeapWindow.class) != null) {
					Buff.detach(hero, SoulFusionTraitState.HuntingLeapWindow.class);
					state.armHuntingLeapHit(target.id());
				}
				break;
			default:
				break;
		}
	}

	/** Resolves ordinary-hit resources after the base hit, without entering attackProc again. */
	public static void applyFusionTraitAfterOrdinaryHit( Char attacker, Char target,
			boolean successfulDirectHit ) {
		if (!(attacker instanceof Hero) || target == null || !successfulDirectHit
				|| target.alignment != Char.Alignment.ENEMY) return;
		Hero hero = (Hero)attacker;
		if (!hero.isSoulFusionEligibleAttack()) return;
		SoulFusionTraitState state = activeTraitState(hero);
		if (state == null) return;
		if (state.trait() == SoulFusionTrait.HUNTING_LEAP) {
			state.clearHuntingLeapHit();
		}
		if (state.trait() != SoulFusionTrait.SWALLOWED_IMPACT
				|| hero.buff(SoulFusionTraitState.SlimeReturnWindow.class) == null) return;
		int stored = state.consumeSlimeStored();
		Buff.detach(hero, SoulFusionTraitState.SlimeReturnWindow.class);
		if (stored <= 0 || !target.isAlive()) return;
		int damage = target.defenseProc(hero, stored);
		if (damage < 0 || !target.isAlive()) return;
		damage = Math.max(0, damage - Math.round(
				target.drRoll() * AscensionChallenge.statModifier(target)));
		target.damage(damage, FusionTraitDamage.SWALLOWED_IMPACT);
	}

	/** Defense procs may end an accurate attack before its main hit reaches Char.damage. */
	public static void onFusionAttackAborted( Char attacker ) {
		if (!(attacker instanceof Hero)) return;
		SoulFusionTraitState state = activeTraitState((Hero)attacker);
		if (state != null && state.trait() == SoulFusionTrait.HUNTING_LEAP) {
			state.clearHuntingLeapHit();
		}
	}

	/** Char.damage calls this immediately after the base hit reaches HP, before Grim. */
	public static void onMainAttackHealthDamage( Hero hero, Char target, int actualHealthDamage ) {
		if (hero == null || target == null || actualHealthDamage <= 0
				|| target.alignment != Char.Alignment.ENEMY
				|| !hero.isSoulFusionEligibleMainHit(target)) return;
		SoulFusionTraitState state = activeTraitState(hero);
		if (state == null) return;
		if (state.trait() == SoulFusionTrait.BLOOD_RETURN) {
			state.healFromBloodReturn(hero, actualHealthDamage);
		} else if (state.trait() == SoulFusionTrait.BONE_SHARD_BURST) {
			SoulOrb orb = ownedOrb();
			if (state.gainBoneShard(hero) && orb != null) orb.reconcileSoulSkillAction(hero);
		} else if (state.trait() == SoulFusionTrait.HUNTING_LEAP
				&& state.isHuntingLeapHit(target.id())) {
			int budget = Math.round(actualHealthDamage * state.huntingLeapBleedPercent() / 100f);
			SoulFusionBleeding.apply(target, state.actorId(), budget, false);
		} else if (state.trait() == SoulFusionTrait.OPENING_WOUND
				&& hero.buff(SoulFusionTraitState.OpeningWoundCooldown.class) == null) {
			int budget = Math.round(actualHealthDamage * state.openingWoundPercent() / 100f);
			if (SoulFusionBleeding.apply(target, state.actorId(), budget)) {
				Buff.affect(hero, SoulFusionTraitState.OpeningWoundCooldown.class,
						SoulFusionTraitState.OPENING_WOUND_COOLDOWN);
			}
		}
	}

	/** Called from Char.damage after shields and HP subtraction for every hero damage source. */
	public static void onHeroHealthDamage( Hero hero, Object source, int actualHealthDamage ) {
		if (hero == null || actualHealthDamage <= 0) return;
		SoulFusionTraitState state = activeTraitState(hero);
		if (state == null) return;
		if (state.trait() == SoulFusionTrait.NOT_DONE_YET) {
			state.triggerGhoulShield(hero);
		} else if (state.trait() == SoulFusionTrait.ACIDIC_HIDE
				&& source instanceof Char && hero.isSoulFusionIncomingMeleeHit((Char)source)
				&& ((Char)source).alignment != hero.alignment
				&& hero.buff(SoulFusionTraitState.AcidicHideCooldown.class) == null
				&& applyOoze((Char)source, state.acidicHideDuration())) {
			Buff.affect(hero, SoulFusionTraitState.AcidicHideCooldown.class,
					SoulFusionTraitState.ACIDIC_HIDE_COOLDOWN);
		}
	}

	private static void evaluatePassiveFusionTraits( Hero hero ) {
		SoulFusionTraitState state = activeTraitState(hero);
		if (state != null && state.trait() == SoulFusionTrait.NOT_DONE_YET) {
			state.triggerGhoulShield(hero);
		}
	}

	public static float fusionVoluntaryStepTimeMultiplier( Hero hero, int from, int to ) {
		if (hero == null || Dungeon.level == null || from == to) return 1f;
		SoulFusionTraitState state = activeTraitState(hero);
		if (state == null || state.trait() != SoulFusionTrait.SIDE_STEP) return 1f;
		SoulFusionTraitState.SideStepOpportunity opportunity =
				hero.buff(SoulFusionTraitState.SideStepOpportunity.class);
		if (opportunity == null) return 1f;
		Actor actor = Actor.findById(opportunity.targetId());
		if (!(actor instanceof Char)) return 1f;
		Char target = (Char)actor;
		if (!target.isAlive() || target.alignment != Char.Alignment.ENEMY
				|| Dungeon.level.distance(from, target.pos)
				!= Dungeon.level.distance(to, target.pos)) return 1f;
		state.consumeSideStep(hero);
		return 1f - state.sideStepReductionPercent() / 100f;
	}

	/** Hermit Crab's stance is an extra flat reduction after the role multiplier. */
	public static int reduceByDiscardedShell( Char defender, int roundedDamage ) {
		if (!(defender instanceof Hero)) return roundedDamage;
		Hero hero = (Hero)defender;
		SoulFusionTraitState state = activeTraitState(hero);
		return state != null && state.trait() == SoulFusionTrait.DISCARDED_SHELL
				&& hero.buff(SoulFusionTraitState.DiscardedShellStance.class) != null
				? Math.max(0, roundedDamage - state.discardedShellReduction()) : roundedDamage;
	}

	/** Called by every authoritative hero relocation seam; out-and-back still breaks the stance. */
	public static void onHeroPositionChanged( Hero hero, int oldPos ) {
		if (hero != null && oldPos != hero.pos) {
			Buff.detach(hero, SoulFusionTraitState.DiscardedShellStance.class);
		}
	}

	public static void onCharacterPositionChanged( Char ch, int oldPos ) {
		if (ch instanceof Hero) onHeroPositionChanged((Hero)ch, oldPos);
	}

	public enum FusionTraitDamage {
		SWALLOWED_IMPACT
	}

	public static final class BoneShardDamage {
		private static final BoneShardDamage INSTANCE = new BoneShardDamage();
		private BoneShardDamage() {}
	}

	/** Dedicated magic source: its class alone is registered with magic defenses. */
	public static final class CurseHarvestDamage {
		private final Hero hero;
		private final SoulFusionTraitState state;
		private boolean observed;

		private CurseHarvestDamage( Hero hero, SoulFusionTraitState state ) {
			this.hero = hero;
			this.state = state;
		}

		public void onHealthDamage( Char target, int actualHealthDamage ) {
			if (observed) return;
			observed = true;
			if (target != null && actualHealthDamage > 0 && activeTraitState(hero) == state) {
				state.grantCurseHarvestShield(hero, actualHealthDamage);
			}
		}
	}

	public static boolean isFusionTraitDamage( Object source ) {
		return source instanceof FusionTraitDamage || source instanceof BoneShardDamage
				|| source instanceof CurseHarvestDamage;
	}

	private static boolean applyOoze( Char target, float duration ) {
		if (target == null || target.isImmune(Ooze.class)) return false;
		Ooze ooze = Buff.affect(target, Ooze.class);
		if (target.buff(Ooze.class) != ooze) return false;
		ooze.prolong(duration);
		return true;
	}

	/** HEX resolves after the complete successful ordinary attack and never shortens Weakness. */
	public static void applyFusionHexAfterAttack( Char attacker, Char target,
			boolean successfulDirectHit ) {
		if (!(attacker instanceof Hero) || !successfulDirectHit || target == null
				|| !target.isAlive() || target.alignment != Char.Alignment.ENEMY) return;
		Hero hero = (Hero)attacker;
		SoulFusion fusion = activeFusion(hero);
		if (fusion == null || fusion.role() != SoulFusionRole.HEX
				|| !hero.isSoulFusionEligibleAttack()
				|| hero.buff(SoulFusion.HexCooldown.class) != null) return;
		boolean appliedAny = false;
		if (!target.isImmune(Weakness.class)) {
			Weakness applied = Buff.prolong(target, Weakness.class, fusion.value());
			appliedAny = target.buff(Weakness.class) == applied;
		}
		SoulFusionTraitState state = activeTraitState(hero);
		if (state != null && state.trait() == SoulFusionTrait.POISON_STING
				&& !target.isImmune(Poison.class)) {
			Poison poison = Buff.affect(target, Poison.class);
			poison.set(state.rankValue(4, 5, 6, 7));
			appliedAny |= target.buff(Poison.class) == poison;
		} else if (state != null && state.trait() == SoulFusionTrait.CRUMBLING_DEFENSE
				&& !target.isImmune(Vulnerable.class)) {
			Vulnerable vulnerable = Buff.prolong(target, Vulnerable.class,
					state.rankValue(2, 3, 4, 5));
			appliedAny |= target.buff(Vulnerable.class) == vulnerable;
		} else if (state != null && state.trait() == SoulFusionTrait.MELTING_VENOM) {
			appliedAny |= applyOoze(target, state.meltingVenomDuration());
		} else if (state != null && state.trait() == SoulFusionTrait.ERRANT_FATE
				&& !target.isImmune(Hex.class)) {
			Hex hex = Buff.prolong(target, Hex.class, state.errantFateDuration());
			appliedAny |= target.buff(Hex.class) == hex;
		} else if (state != null && state.trait() == SoulFusionTrait.SPREADING_WEAKNESS) {
			ArrayList<Char> nearby = new ArrayList<>();
			for (Char ch : Actor.chars()) {
				if (ch != target && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY
						&& Dungeon.level.distance(target.pos, ch.pos) <= 1) nearby.add(ch);
			}
			nearby.sort(Comparator.comparingInt(ch -> ch.pos));
			for (int i = 0; i < Math.min(2, nearby.size()); i++) {
				Char spreadTarget = nearby.get(i);
				if (spreadTarget.isImmune(Weakness.class)) continue;
				Weakness spread = Buff.prolong(spreadTarget, Weakness.class, fusion.value());
				appliedAny |= spreadTarget.buff(Weakness.class) == spread;
			}
		} else if (state != null && state.trait() == SoulFusionTrait.CURSE_HARVEST) {
			state.beginCurseHarvestMark(hero, target.id());
			appliedAny = true;
		}
		if (appliedAny) {
			Buff.affect(hero, SoulFusion.HexCooldown.class, SoulFusion.HEX_COOLDOWN);
			if (state != null && state.trait() == SoulFusionTrait.CURSE_HARVEST) {
				SoulOrb orb = ownedOrb();
				if (orb != null) orb.reconcileSoulSkillAction(hero);
			}
		}
	}

	/** BOND_PROTECTION alone treats the fused soldier as being beside the Soulbinder. */
	public static boolean hasFusedSoulForBondProtection( Hero hero ) {
		return activeFusion(hero) != null;
	}

	// The exact owned Orb that carries the cross-floor anchor, resolved through the
	// hero's own belongings like every other owned-Orb seam. Bond Leap dispatches to
	// the pure anchor API on this instance and never touches a second Orb.
	public static SoulOrb ownedAnchorOrb( Hero hero ) {
		if (hero == null || hero != Dungeon.hero) {
			return null;
		}
		return ownedOrb();
	}

	public static void prepareOwnedSoldierForTransition() {
		SoulOrb orb = ownedOrb();
		if (orb != null) {
			orb.prepareForTransition();
		}
	}

	public static boolean recallOwnedSoldierForStorage() {
		SoulOrb orb = ownedOrb();
		return orb != null && orb.recallForStorage();
	}

	public static void reconcileOwnedSoldiers() {
		SoulOrb orb = ownedOrb();
		if (orb != null) {
			orb.reconcileSoldiers();
		} else if (Dungeon.level != null && Dungeon.level.mobs != null) {
			for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (SoulSoldiers.isSoulSoldier(mob)) {
					discardSoldier(mob);
				}
			}
		}
	}

	private static SoulRemnant authoritativeRemnant( Hero hero ) {
		if (hero == null || Dungeon.level == null || Dungeon.level.soulRemnants == null) {
			return null;
		}
		return Dungeon.level.soulRemnants.get(hero.pos);
	}

	private void gainHarvestExperience( int heroLevel, int soulPower, boolean success ) {
		exp += harvestExperienceGain(heroLevel, soulPower, success);

		while (level() < levelCap && exp >= experienceToNextLevel()) {
			exp -= experienceToNextLevel();
			upgrade();
		}
	}

	// The one Orb XP formula, pure so a headless test can read it. Equal-strength souls award 3 XP
	// per attempt and 5 more on success. Once outleveled they fall to 2 XP per attempt and a 4 XP
	// success bonus, which is the floor the whole curve is tuned against: the registry tops out well
	// below the hero's level at the depths those classes live on, so an outleveled harvest is the
	// ordinary case rather than the punished one.
	int harvestExperienceGain( int heroLevel, int soulPower, boolean success ) {
		int relevance = Math.max(0, soulPower - heroLevel + 1);
		return BASE_ATTEMPT_XP + relevance + (success ? BASE_SUCCESS_XP + relevance : 0);
	}

	// The Orb XP that absorbing a soul of this power grants: the single attempt award of the harvest
	// curve with no success bonus. It is derived from the one harvest formula rather than a second
	// one, and it is strictly less than what harvesting that soul granted, because a successful
	// harvest always added BASE_SUCCESS_XP + relevance (at least 4) on top of the same attempt award.
	// That gap is what stops absorbing and re-harvesting a soul from ever farming Orb levels. Pure,
	// headless-drivable, and never spends charge — absorb is not a harvest.
	int absorbExperienceGain( int heroLevel, int soulPower ) {
		return harvestExperienceGain(heroLevel, soulPower, false);
	}

	private int experienceToNextLevel() {
		return BASE_XP_TO_LEVEL + XP_STEP_PER_LEVEL * level();
	}

	@Override
	public Item upgrade() {
		if (level() < levelCap) {
			super.upgrade();
		}
		chargeCap = chargeCapForLevel(level());
		charge = Math.min(charge, chargeCap);
		return this;
	}

	@Override
	public Item level( int value ) {
		super.level(Math.max(0, Math.min(value, levelCap)));
		chargeCap = chargeCapForLevel(level());
		charge = Math.min(charge, chargeCap);
		return this;
	}

	@Override
	protected ArtifactBuff passiveBuff() {
		return new SoulOrbRecharge();
	}

	@Override
	public void doDrop( Hero hero ) {
		if (!trainingOrb(hero)) super.doDrop(hero);
	}

	@Override
	public void doThrow( Hero hero ) {
		if (!trainingOrb(hero)) super.doThrow(hero);
	}

	@Override
	public void cast( Hero hero, int cell ) {
		if (!trainingOrb(hero)) super.cast(hero, cell);
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		if (trainingOrb(hero)) return false;
		if (!super.doUnequip(hero, collect, single)) return false;
		endFusionInternal(hero);
		return true;
	}

	@Override
	public void charge( Hero target, float amount ) {
		if (cursed || target.buff(MagicImmune.class) != null) {
			return;
		}
		gainCharge(0.25f * amount);
	}

	private void gainCharge( float amount ) {
		if (charge >= chargeCap) {
			charge = chargeCap;
			partialCharge = 0;
			return;
		}

		partialCharge += amount;
		while (partialCharge >= 1f && charge < chargeCap) {
			charge++;
			partialCharge--;
		}
		if (charge >= chargeCap) {
			charge = chargeCap;
			partialCharge = 0;
		}
		updateQuickslot();
	}

	@Override
	public Item random() {
		cursed = false;
		cursedKnown = true;
		levelKnown = true;
		return this;
	}

	@Override
	public int value() {
		return 0;
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
        fusionPracticeOwner = null;
		boolean validShellState = hasValidShellState(bundle);
		if (validShellState) {
			super.restoreFromBundle(bundle);
		} else {
			resetShellState();
		}

		int restoreAllowance = validShellState ? restoreAllowance(bundle) : baseSoulCapacity();
		soulImprints.clear();
		if (validShellState && bundle.contains(SOUL_IMPRINTS)) {
			for (Bundlable saved : bundle.getCollection(SOUL_IMPRINTS)) {
				if (saved instanceof SoulImprint
						&& ((SoulImprint)saved).isAdmissible()
						&& soulImprints.size() < restoreAllowance) {
					soulImprints.add((SoulImprint)saved);
				}
			}
		}
		normalizeActiveImprints(activeRestoreAllowance(bundle));
		restoreSoulAnchor(bundle);
		// Resolve recovered PARKED identities before an immediate resave can lose the transient
		// recovery provenance. Ordinary READY duplicate handling remains unchanged.
		HashSet<Integer> heldIds = new HashSet<>();
		for (SoulImprint imprint : soulImprints) {
			Mob held = imprint.heldSoldier();
			if (held == null) continue;
			boolean duplicate = heldIds.contains(imprint.actorId());
			Actor collision = Actor.findById(imprint.actorId());
			if (imprint.preservesParkedIdentity() && (duplicate || collision != null && collision != held)
					&& Actor.reidentifyUnscheduled(held, duplicate)) imprint.adoptHeldSoldierId(held);
			heldIds.add(imprint.actorId());
		}

		quantity(1);
		levelKnown = true;
		cursedKnown = true;
		cursed = false;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		int baseCapacity = baseSoulCapacity();
		int allowance = Math.max(soulCapacity(), soulImprints.size());
		bundle.put(RESTORE_ALLOWANCE, fusionPracticeOrb()
                ? 20 : Math.min(baseCapacity + 3, allowance));
		bundle.put(ACTIVE_RESTORE_ALLOWANCE, storedActiveRestoreAllowance());
		bundle.put(SOUL_IMPRINTS, soulImprints);
		if (hasSoulAnchor) {
			bundle.put(SOUL_ANCHOR, true);
			bundle.put(SOUL_ANCHOR_DEPTH, soulAnchorDepth);
			bundle.put(SOUL_ANCHOR_BRANCH, soulAnchorBranch);
			bundle.put(SOUL_ANCHOR_POS, soulAnchorPos);
		}
	}

	// Absent-tolerant: an Orb saved before this slice, or one saved without an
	// anchor, restores with none. A malformed or out-of-range record also restores
	// as no anchor rather than throwing, so it can never occupy a phantom slot.
	private void restoreSoulAnchor( Bundle bundle ) {
		hasSoulAnchor = false;
		soulAnchorDepth = soulAnchorBranch = soulAnchorPos = 0;
		if (!bundle.getBoolean(SOUL_ANCHOR)
				|| !containsInt(bundle, SOUL_ANCHOR_DEPTH)
				|| !containsInt(bundle, SOUL_ANCHOR_BRANCH)
				|| !containsInt(bundle, SOUL_ANCHOR_POS)) {
			return;
		}
		int depth = bundle.getInt(SOUL_ANCHOR_DEPTH);
		int branch = bundle.getInt(SOUL_ANCHOR_BRANCH);
		int pos = bundle.getInt(SOUL_ANCHOR_POS);
		if (isValidAnchor(depth, branch, pos)) {
			hasSoulAnchor = true;
			soulAnchorDepth = depth;
			soulAnchorBranch = branch;
			soulAnchorPos = pos;
		}
	}

	private int storedActiveRestoreAllowance() {
		Hero hero = Dungeon.hero;
		if (activeSoldierLimit(hero) < 2 || !isRawlyOwnedBy(hero)) {
			return 1;
		}
		HashSet<Integer> claimedActorIds = new HashSet<>();
		int validClaims = 0;
		for (SoulImprint imprint : soulImprints) {
			if (imprint.state() == SoulImprint.State.ACTIVE && imprint.isAdmissible()
					&& claimedActorIds.add(imprint.actorId()) && hasExactActiveClaim(imprint)
					&& ++validClaims == 2) {
				return 2;
			}
		}
		return 1;
	}

	private boolean isRawlyOwnedBy( Hero hero ) {
		if (hero == null) {
			return false;
		}
		for (Item item : hero.belongings) {
			if (item == this) {
				return true;
			}
		}
		return false;
	}

	private boolean hasExactActiveClaim( SoulImprint imprint ) {
		Mob held = imprint.heldSoldier();
		if (held != null) {
			return held.getClass() == imprint.mobClass()
					&& held.id() == imprint.actorId()
					&& SoulSoldiers.isValidSoulSoldier(held);
		}
		Actor claimed = Actor.findById(imprint.actorId());
		return claimed instanceof Mob && claimed.getClass() == imprint.mobClass()
				&& SoulSoldiers.isValidSoulSoldier((Mob)claimed)
				&& currentSoldier(imprint) == claimed;
	}

	private int activeRestoreAllowance( Bundle bundle ) {
		if (bundle.contains(ACTIVE_RESTORE_ALLOWANCE)
				&& containsInt(bundle, ACTIVE_RESTORE_ALLOWANCE)) {
			int savedAllowance = bundle.getInt(ACTIVE_RESTORE_ALLOWANCE);
			if (savedAllowance >= 1 && savedAllowance <= 2) {
				return savedAllowance;
			}
		}
		return 1;
	}

	private int restoreAllowance( Bundle bundle ) {
		int baseCapacity = baseSoulCapacity();
		if (bundle.contains(RESTORE_ALLOWANCE)
				&& containsInt(bundle, RESTORE_ALLOWANCE)) {
			int savedAllowance = bundle.getInt(RESTORE_ALLOWANCE);
            if (com.shatteredpixel.shatteredpixeldungeon.PracticeSession.fusionTest() && savedAllowance == 20) {
                fusionPracticeOwner = com.shatteredpixel.shatteredpixeldungeon.PracticeSession.capture();
                return 20;
            }
			if (savedAllowance >= baseCapacity && savedAllowance <= baseCapacity + 3) {
				return savedAllowance;
			}
		}
		return baseCapacity;
	}

	private boolean hasValidShellState( Bundle bundle ) {
		if (!bundle.contains(ITEM_LEVEL) || !bundle.contains(EXP)
				|| !bundle.contains(CHARGE) || !bundle.contains(PARTIAL_CHARGE)
				|| !containsInt(bundle, ITEM_LEVEL) || !containsInt(bundle, EXP)
				|| !containsInt(bundle, CHARGE) || !containsFloat(bundle, PARTIAL_CHARGE)) {
			return false;
		}

		int savedLevel = bundle.getInt(ITEM_LEVEL);
		int savedExp = bundle.getInt(EXP);
		int savedCharge = bundle.getInt(CHARGE);
		float savedPartialCharge = bundle.getFloat(PARTIAL_CHARGE);
		int savedChargeCap = chargeCapForLevel(savedLevel);
		return savedLevel >= 0 && savedLevel <= levelCap
				&& savedExp >= 0
				&& savedCharge >= 0 && savedCharge <= savedChargeCap
				&& isFinite(savedPartialCharge)
				&& savedPartialCharge >= 0f && savedPartialCharge < 1f
				&& (savedCharge < savedChargeCap || savedPartialCharge == 0f);
	}

	private static boolean containsInt( Bundle bundle, String key ) {
		try {
			Integer.parseInt(bundle.getString(key));
			return true;
		} catch (NumberFormatException e) {
			return false;
		}
	}

	private static boolean containsFloat( Bundle bundle, String key ) {
		try {
			return isFinite(Float.parseFloat(bundle.getString(key)));
		} catch (NumberFormatException e) {
			return false;
		}
	}

	private static boolean isFinite( float value ) {
		return !Float.isNaN(value) && !Float.isInfinite(value);
	}

	private void resetShellState() {
		level(0);
		exp = 0;
		chargeCap = INITIAL_CHARGE;
		charge = INITIAL_CHARGE;
		partialCharge = 0;
	}

	private static int chargeCapForLevel( int level ) {
		return Math.min(INITIAL_CHARGE + Math.max(0, level), MAX_CHARGE);
	}

	public class SoulOrbRecharge extends ArtifactBuff {

		@Override
		public boolean act() {
			if (target instanceof Hero) {
				Hero hero = (Hero)target;
				if (!isEquipped(hero)) {
					endFusionInternal(hero);
				} else {
					SoulImprint fused = fusedImprint();
					if (fused != null && (!isSoulbinder(hero)
							|| !matchesFusionBuff(hero, fused))) {
						endFusionInternal(hero);
					}
				}
			}
			reconcileSoldiers();
			reconcileDomainMarks();
			if (target instanceof Hero) {
				evaluatePassiveFusionTraits((Hero)target);
				reconcileSoulSkillAction((Hero)target);
			}
			// Every imprint advances independently on an ordinary equipped-Orb tick.
			// Living recalled soldiers heal at 1% HT, while fallen ones complete 100
			// resting ticks. Neither path shares harvest charge or partialCharge.
			advanceSoulRecovery();
			if (!cursed && target.buff(MagicImmune.class) == null) {
				gainCharge(1f / TURNS_PER_CHARGE);
			} else {
				partialCharge = 0;
			}

			spend(TICK);
			return true;
		}
	}
}
