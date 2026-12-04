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

package com.shatteredpixel.shatteredpixeldungeon;

import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.soulcaster.BondLeap;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.IsolatedSoldierPresets;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.watabou.utils.FileUtils;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Locale;

/**
 * Prepares explicitly requested state for one fresh game in an isolated test session.
 * Normal initialization remains native, and this service never allocates talents.
 */
public final class IsolatedTestState {

	public static final String PROGRESSION_SCENARIO_ID = "soulcaster-progression-v1";
	public static final String SOLDIER_SCENARIO_ID = "soulbinder-soldier-v1";

	private static final Object LOCK = new Object();

	private static final int PROGRESSION_PRESET_LEVEL = 30;
	private static final int PROGRESSION_PRESET_STRENGTH = 20;
	private static final int PROGRESSION_PRESET_ARMOR_LEVEL = 5;
	private static final int PROGRESSION_PRESET_ORB_LEVEL = 10;

	private static PendingRequest pending;
	private static FailureContext failureContext;
	private static long failureArtifactSequence;
	private static FreshSoldierPermit activeSoldierPermit;

	private IsolatedTestState() {
	}

	public static void queueTargetLevel( IsolatedTestMode.Session session, int targetLevel ) {
		if (targetLevel < 1 || targetLevel > Hero.MAX_LEVEL) {
			throw new IllegalArgumentException(
					"target level must be between 1 and " + Hero.MAX_LEVEL);
		}
		if (!IsolatedTestMode.runSessionAction(session, () -> {
			synchronized (LOCK) {
				pending = new PendingRequest(session, targetLevel, -1, null, null);
				failureContext = null;
			}
		})) {
			throw new IllegalStateException("target level requires the live isolated test session");
		}
	}

	/** Queues the approved level-30 Soulcaster progression fixture for one exact fresh slot. */
	public static void queueProgressionPreset( IsolatedTestMode.Session session, int slot,
			HeroSubClass subClass, Class<? extends ArmorAbility> abilityClass,
			String seedText, long seed, int challenges, String checkoutIdentity ) {
		queueProgressionPreset(session, slot, subClass, abilityClass, seedText, seed,
				challenges, checkoutIdentity, null);
	}

	public static void queueProgressionPreset( IsolatedTestMode.Session session, int slot,
			HeroSubClass subClass, Class<? extends ArmorAbility> abilityClass,
			String seedText, long seed, int challenges, String checkoutIdentity,
			IsolatedSoldierPresets.Preset soldier ) {
		validateProgressionChoice(subClass, abilityClass);
		validateSoldierChoice(subClass, soldier);
		validateSeed(seedText, seed);

		if (!IsolatedTestMode.runSessionAction(session, () -> {
			if (SPDSettings.challenges() != challenges) {
				throw new IllegalArgumentException(
						"progression preset challenges do not match current settings");
			}
			if (!IsolatedTestMode.checkoutIdentity(session).equals(checkoutIdentity)) {
				throw new IllegalArgumentException(
						"progression preset checkout identity changed");
			}
			if (!GamesInProgress.slotPathUnused(slot)) {
				throw new IllegalArgumentException("progression preset requires an unused save slot");
			}
			FileHandle failureDirectory = FileUtils.getFileHandle("test-failures");
			synchronized (LOCK) {
				pending = new PendingRequest(session, PROGRESSION_PRESET_LEVEL, slot,
						subClass, abilityClass, seedText, seed, challenges, checkoutIdentity,
						failureDirectory, soldier);
				failureContext = null;
			}
		})) {
			throw new IllegalStateException("progression preset requires the live isolated test session");
		}
	}

	public static boolean isProgressionPresetChoice( HeroSubClass subClass,
			Class<? extends ArmorAbility> abilityClass ) {
		try {
			validateProgressionChoice(subClass, abilityClass);
			return true;
		} catch (IllegalArgumentException ignored) {
			return false;
		}
	}

	/**
	 * Runs the native fresh-game initialization and consumes at most one matching fixture.
	 * This method is only valid at the existing fresh-run seam, never during live gameplay.
	 */
	public static PreparedState initializeFreshGame() {
		if (Dungeon.hero != null) {
			throw new IllegalStateException("test state can only initialize a fresh game");
		}

		if (FusionTestState.initializeFreshGame()) return new PreparedState(Dungeon.hero, true);
		if (BuildTestState.initializeFreshGame()) return new PreparedState(Dungeon.hero, true);

		PendingRequest request;
		synchronized (LOCK) {
			request = pending;
			pending = null;
			failureContext = request != null && request.isProgressionPreset()
					? new FailureContext(request, true)
					: null;
		}

		if (request != null) {
			PreparedState[] result = new PreparedState[1];
			if (IsolatedTestMode.runSessionAction(request.session, () -> {
				if (request.isProgressionPreset()) validateFreshPresetRequest(request);
				Dungeon.init();
				if (request.isProgressionPreset()) validateInitializedPresetRequest(request);
				applyTargetLevel(Dungeon.hero, request.targetLevel);
				if (request.isProgressionPreset()) applyProgressionPreset(Dungeon.hero, request);
				if (request.isProgressionPreset()) {
					synchronized (LOCK) {
						if (failureContext != null && failureContext.request == request) {
							failureContext = new FailureContext(request, false);
						}
					}
				}
				result[0] = new PreparedState(Dungeon.hero, true);
			})) {
				return result[0];
			}
			if (request.isProgressionPreset()) {
				throw new IllegalStateException("progression preset session is no longer active");
			}
		}

		Dungeon.init();
        if (PracticeSession.exchangeTest()) {
            Hero hero = Dungeon.hero;
            applyTargetLevel(hero, 30);
            prepareSoulcaster(hero, HeroSubClass.SOULBINDER, BondLeap.class);
            ((ClassArmor) hero.belongings.armor).charge = 100;
            Dungeon.quickslot.setSlot(0, hero.belongings.armor);
            return new PreparedState(hero, true);
        }
		if (PracticeSession.deathTest()) {
			new Ankh().collect();
			Ankh blessed = new Ankh();
			blessed.bless();
			blessed.collect();
			return new PreparedState(Dungeon.hero, true);
		}
		return new PreparedState(Dungeon.hero, false);
	}

	static void discard( IsolatedTestMode.Session session ) {
		synchronized (LOCK) {
			if (pending != null && pending.session == session) pending = null;
			if (failureContext != null && failureContext.request.session == session) {
				failureContext = null;
			}
		}
	}

	/** Prevents metadata from a prior isolated run being attached to an ordinary loaded save. */
	public static void discardForSavedGameNavigation() {
		synchronized (LOCK) {
			pending = null;
			failureContext = null;
		}
	}

	/**
	 * Best-effort failure capture for the existing interlevel worker exception boundary.
	 * Reporting failures are suppressed onto the original exception and never replace it.
	 */
	public static void reportInterlevelFailure( Exception original ) {
		if (original == null) throw new NullPointerException("original failure must not be null");
		FailureContext context;
		synchronized (LOCK) {
			context = failureContext;
		}
		if (context == null) return;

		IsolatedTestMode.runSessionAction(context.request.session, () -> {
			synchronized (LOCK) {
				if (failureContext != context) return;
			}
			if (!context.attempted && !context.matchesCurrentRun()) return;

			try {
				writeFailureArtifact(context, original);
			} catch (RuntimeException reportingFailure) {
				original.addSuppressed(reportingFailure);
			}
		});
	}

	static void applyTargetLevel( Hero hero, int targetLevel ) {
		while (hero.lvl < targetLevel) {
			int experienceToNextLevel = hero.maxExp() - hero.exp;
			if (experienceToNextLevel <= 0) {
				throw new IllegalStateException("native hero experience did not advance safely");
			}
			hero.earnExp(experienceToNextLevel, IsolatedTestState.class);
		}
		if (hero.lvl != targetLevel || hero.exp < 0) {
			throw new IllegalStateException("native hero progression exceeded the requested level");
		}
	}

	private static void validateFreshPresetRequest( PendingRequest request ) {
		validateProgressionChoice(request.subClass, request.abilityClass);
		validateSoldierChoice(request.subClass, request.soldier);
		validateSeed(request.seedText, request.seed);
		if (GamesInProgress.curSlot != request.slot) {
			throw new IllegalStateException("progression preset save slot changed before initialization");
		}
		if (GamesInProgress.selectedClass != HeroClass.SOULCASTER) {
			throw new IllegalStateException("progression preset requires Soulcaster initialization");
		}
		if (!GamesInProgress.slotPathUnused(request.slot)) {
			throw new IllegalStateException("progression preset save slot became occupied");
		}
		if (Dungeon.seed != request.seed
				|| !request.seedText.equals(Dungeon.customSeedText)) {
			throw new IllegalStateException("progression preset seed changed before initialization");
		}
		if (SPDSettings.challenges() != request.challenges) {
			throw new IllegalStateException(
					"progression preset challenges changed before initialization");
		}
	}

	private static void validateInitializedPresetRequest( PendingRequest request ) {
		if (Dungeon.seed != request.seed
				|| !request.seedText.equals(Dungeon.customSeedText)) {
			throw new IllegalStateException("native initialization changed the progression preset seed");
		}
		if (Dungeon.challenges != request.challenges) {
			throw new IllegalStateException(
					"native initialization changed the progression preset challenges");
		}
	}

	private static void applyProgressionPreset( Hero hero, PendingRequest request ) {
        prepareSoulcaster(hero, request.subClass, request.abilityClass);
        SoulOrb orb = (SoulOrb)hero.belongings.artifact;
        if (request.soldier != null) {
            FreshSoldierPermit permit = new FreshSoldierPermit(request, hero, orb);
            activeSoldierPermit = permit;
            try { orb.initializeIsolatedSoldier(permit); }
            finally { activeSoldierPermit = null; }
        }
    }

    /** Native mask/crown transitions shared by the two independently guarded fresh fixtures. */
    static void prepareSoulcaster(Hero hero, HeroSubClass subClass,
            Class<? extends ArmorAbility> abilityClass) {
		if (hero.heroClass != HeroClass.SOULCASTER
				|| !(hero.belongings.artifact instanceof SoulOrb)) {
			throw new IllegalStateException("native Soulcaster initialization did not provide its fixture base");
		}

		hero.STR = PROGRESSION_PRESET_STRENGTH;
		TengusMask.applySubclassState(hero, subClass);

		PlateArmor plate = new PlateArmor();
		plate.identify();
		plate.upgrade(PROGRESSION_PRESET_ARMOR_LEVEL);
		hero.belongings.armor = plate;
		plate.activate(hero);

		ClassArmor classArmor = KingsCrown.createClassArmorState(hero, plate);
		hero.belongings.armor = classArmor;
		classArmor.activate(hero);

		ArmorAbility ability = matchingArmorAbility(abilityClass);
		KingsCrown.applyArmorAbilityState(hero, ability);

		SoulOrb orb = (SoulOrb)hero.belongings.artifact;
		orb.level(PROGRESSION_PRESET_ORB_LEVEL);
		orb.charge(hero, 40f);
	}

	public static void validateSoldierChoice( HeroSubClass subClass,
			IsolatedSoldierPresets.Preset soldier ) {
		if (soldier != null && (subClass != HeroSubClass.SOULBINDER
				|| IsolatedSoldierPresets.require(soldier.id()) != soldier)) {
			throw new IllegalArgumentException("soldier fixture requires Soulbinder and an exact catalog entry");
		}
	}

	/** Unforgeable, one-use authority existing only during this exact native fresh initialization. */
	public static final class FreshSoldierPermit {
		private final PendingRequest request;
		private final Hero hero;
		private final SoulOrb orb;
		private boolean consumed;

		private FreshSoldierPermit( PendingRequest request, Hero hero, SoulOrb orb ) {
			this.request = request;
			this.hero = hero;
			this.orb = orb;
		}

		public IsolatedSoldierPresets.Preset consume( SoulOrb target ) {
			if (activeSoldierPermit != this || consumed || target != orb
					|| Dungeon.hero != hero || hero.belongings.artifact != orb
					|| hero.heroClass != HeroClass.SOULCASTER
					|| hero.subClass != HeroSubClass.SOULBINDER
					|| hero.soulcasterProgressionVersion() != Hero.SOULCASTER_PROGRESSION_CURRENT
					|| Dungeon.depth != 1 || Dungeon.branch != 0 || !Dungeon.generatedLevels.isEmpty()
					|| orb.level() != 10 || orb.currentCharge() != 10 || orb.maxCharge() != 10
					|| orb.storedSoulCount() != 0 || orb.hasSoulAnchor()) {
				throw new IllegalStateException("soldier fixture is outside its fresh Orb initialization");
			}
			if (!IsolatedTestMode.runSessionAction(request.session, () -> {
				validateFreshPresetRequest(request);
				validateInitializedPresetRequest(request);
				consumed = true;
			})) throw new IllegalStateException("soldier fixture session expired");
			return request.soldier;
		}
	}

	private static void validateProgressionChoice( HeroSubClass subClass,
			Class<? extends ArmorAbility> abilityClass ) {
		boolean validSubclass = false;
		for (HeroSubClass candidate : HeroClass.SOULCASTER.subClasses()) {
			if (candidate == subClass) {
				validSubclass = true;
				break;
			}
		}
		if (!validSubclass) throw new IllegalArgumentException("invalid Soulcaster subclass");
		matchingArmorAbility(abilityClass);
	}

	private static void validateSeed( String seedText, long seed ) {
		if (seedText == null || seedText.trim().isEmpty() || seedText.length() > 20
				|| !seedText.equals(DungeonSeed.formatText(seedText))
				|| seed < 0 || seed >= DungeonSeed.TOTAL_SEEDS
				|| seed != DungeonSeed.convertFromText(seedText)
				|| seedText.replaceAll("\\s", "").matches("-\\d+")) {
			throw new IllegalArgumentException("invalid progression preset seed");
		}
	}

	private static ArmorAbility matchingArmorAbility(
			Class<? extends ArmorAbility> abilityClass ) {
		if (abilityClass != null) {
			for (ArmorAbility ability : HeroClass.SOULCASTER.armorAbilities()) {
				if (ability.getClass() == abilityClass) return ability;
			}
		}
		throw new IllegalArgumentException("invalid Soulcaster armor ability");
	}

	private static void writeFailureArtifact( FailureContext context, Exception failure ) {
		PendingRequest request = context.request;
		FileHandle directory = request.failureDirectory;
		directory.mkdirs();

		FileHandle artifact;
		do {
			long sequence;
			synchronized (LOCK) {
				sequence = ++failureArtifactSequence;
			}
			artifact = directory.child(request.scenarioId() + "-slot" + request.slot
					+ "-" + Long.toUnsignedString(System.currentTimeMillis()) + "-"
					+ Long.toUnsignedString(sequence) + ".txt");
		} while (artifact.exists());

		StringWriter trace = new StringWriter();
		failure.printStackTrace(new PrintWriter(trace));
		StringBuilder contents = new StringBuilder();
		contents.append("artifact_type=isolated-preset-failure\n");
		contents.append("lifecycle=").append(context.attempted ? "attempted" : "active")
				.append('\n');
		contents.append("scenario_id=").append(request.scenarioId()).append('\n');
		contents.append("preset_id=").append(request.presetId()).append('\n');
		if (request.soldier != null) {
			contents.append("soldier_id=").append(request.soldier.id()).append('\n');
			contents.append("soldier_species=").append(request.soldier.species().getName()).append('\n');
			contents.append("soldier_rank=").append(request.soldier.rank()).append('\n');
			contents.append("soldier_initialization=held READY, full health; fixture, not earned growth\n");
		}
		contents.append("checkout_at_launch=").append(safeValue(request.checkoutIdentity))
				.append('\n');
		contents.append("expected_slot=").append(request.slot).append('\n');
		contents.append("observed_slot=").append(GamesInProgress.curSlot).append('\n');
		contents.append("hero_class=SOULCASTER\n");
		contents.append("subclass=").append(request.subClass.name()).append('\n');
		contents.append("armor_ability=").append(request.abilityClass.getSimpleName()).append('\n');
		contents.append("level=30\nstrength=20\n");
		contents.append("armor=PlateArmor+5 -> SoulcasterArmor (charge 50/100)\n");
		contents.append("orb=SoulOrb+10 (charge 10/10)\n");
		contents.append("weapon=WornDagger+0 (native, identified, equipped)\n");
		contents.append("talents=unallocated\nfloor=1\n");
		contents.append("expected_seed_text=").append(safeValue(request.seedText)).append('\n');
		contents.append("expected_seed_numeric=").append(request.seed).append('\n');
		contents.append("observed_seed_text=").append(safeValue(Dungeon.customSeedText))
				.append('\n');
		contents.append("observed_seed_numeric=").append(Dungeon.seed).append('\n');
		contents.append("expected_challenges=").append(challengeValue(request.challenges))
				.append('\n');
		contents.append("observed_challenges_dungeon=")
				.append(challengeValue(Dungeon.challenges)).append('\n');
		contents.append("failure=").append(failure.getClass().getName()).append('\n');
		contents.append("trace:\n").append(trace);
		artifact.writeString(contents.toString(), false, "UTF-8");
	}

	private static String challengeValue( int challenges ) {
		return challenges + " (0x" + String.format(Locale.ROOT, "%08X", challenges) + ")";
	}

	private static String safeValue( String value ) {
		if (value == null) return "<null>";
		return value.replace("\\", "\\\\").replace("\r", "\\r").replace("\n", "\\n");
	}

	private static final class PendingRequest {

		private final IsolatedTestMode.Session session;
		private final int targetLevel;
		private final int slot;
		private final HeroSubClass subClass;
		private final Class<? extends ArmorAbility> abilityClass;
		private final String seedText;
		private final long seed;
		private final int challenges;
		private final String checkoutIdentity;
		private final FileHandle failureDirectory;
		private final IsolatedSoldierPresets.Preset soldier;

		private PendingRequest( IsolatedTestMode.Session session, int targetLevel, int slot,
				HeroSubClass subClass, Class<? extends ArmorAbility> abilityClass ) {
			this(session, targetLevel, slot, subClass, abilityClass, null, -1, 0, null, null, null);
		}

		private PendingRequest( IsolatedTestMode.Session session, int targetLevel, int slot,
				HeroSubClass subClass, Class<? extends ArmorAbility> abilityClass,
				String seedText, long seed, int challenges, String checkoutIdentity,
				FileHandle failureDirectory, IsolatedSoldierPresets.Preset soldier ) {
			this.session = session;
			this.targetLevel = targetLevel;
			this.slot = slot;
			this.subClass = subClass;
			this.abilityClass = abilityClass;
			this.seedText = seedText;
			this.seed = seed;
			this.challenges = challenges;
			this.checkoutIdentity = checkoutIdentity;
			this.failureDirectory = failureDirectory;
			this.soldier = soldier;
		}

		private boolean isProgressionPreset() {
			return subClass != null;
		}

		private String scenarioId() {
			return soldier == null ? PROGRESSION_SCENARIO_ID : SOLDIER_SCENARIO_ID;
		}

		private String presetId() {
			return scenarioId() + ":"
					+ subClass.name().toLowerCase(Locale.ROOT) + ":"
					+ abilityClass.getSimpleName() + (soldier == null ? "" : ":" + soldier.id());
		}
	}

	private static final class FailureContext {

		private final PendingRequest request;
		private final boolean attempted;

		private FailureContext( PendingRequest request, boolean attempted ) {
			this.request = request;
			this.attempted = attempted;
		}

		private boolean matchesCurrentRun() {
			return GamesInProgress.curSlot == request.slot
					&& Dungeon.seed == request.seed
					&& request.seedText.equals(Dungeon.customSeedText);
		}
	}

	public static final class PreparedState {

		private final Hero hero;
		private final boolean fixtureApplied;

		private PreparedState( Hero hero, boolean fixtureApplied ) {
			this.hero = hero;
			this.fixtureApplied = fixtureApplied;
		}

		public boolean fixtureApplied() {
			return fixtureApplied;
		}

		public int talentPointsAvailable( int tier ) {
			if (tier < 1 || tier > Talent.MAX_TALENT_TIERS) {
				throw new IllegalArgumentException("invalid talent tier: " + tier);
			}
			return hero.talentPointsAvailable(tier);
		}
	}
}
