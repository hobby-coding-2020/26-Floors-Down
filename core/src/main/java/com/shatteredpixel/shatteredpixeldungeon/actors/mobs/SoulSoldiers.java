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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulBound;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.SoulDomain;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Reflection;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The audited registry of monsters a Soul Soldier may be made from, and the factory which turns one
 * of them into a hero-aligned ally.
 *
 * <p>A Soul Soldier is the real monster class, not a hand-written copy of it: it keeps its own
 * damage roll, accuracy, defence, speed and sprite. What converts it is {@link SoulBound}, a
 * {@link AllyBuff} which pins the ally alignment, strips every enemy reward, and swaps in the
 * following/directable AI states below.
 *
 * <p>Upstream already audits which monsters may become allies at all — {@code BOSS}, {@code
 * MINIBOSS} and {@code STATIC} chars are immune to {@link AllyBuff}, which is what
 * {@code WandOfCorruption} gates on — and that audit keeps working as upstream adds mobs. It is
 * necessary but not sufficient here: boss minions, quest and summon spawns, and mobs which never
 * award experience all pass it. {@link #AUDITED} is therefore the final authority. A class which is
 * not listed can never be harvested, however permissive upstream is about corrupting it.
 */
public final class SoulSoldiers {

	/**
	 * The soldier's own XP cutoff. It is not the harvested soul's power — that is snapshotted onto
	 * the remnant from the live monster — but the value which makes the soldier itself worthless as
	 * a kill, belt and braces behind the ally alignment.
	 */
	public static final int SOLDIER_MAX_LVL = -1;

	/**
	 * Phase two of the eligibility rule: every class a human has actually read and cleared. Each is
	 * an ordinary early-depth spawn with an explicit positive XP cutoff whose combat properties and
	 * scripted effects have been checked in its Soul-bound form. Adding to this list is an audit
	 * decision, never a consequence of an upstream merge; the classes read and turned down are
	 * recorded in {@code SoulSoldiersTest.EXPLICITLY_REJECTED}.
	 */
	private static final Class<?>[] AUDITED = {
			Rat.class,      // maxLvl 5; act() only reacts to Ratmogrify, and skips allies outright
			Gnoll.class,    // maxLvl 8; plain melee
			Crab.class,     // maxLvl 9; plain melee, baseSpeed 2
			Slime.class,    // maxLvl 9; damage() only softens large hits, loot is roll-gated only
			Skeleton.class, // maxLvl 10; Soul-bound death blast damages enemies only
			Guard.class,    // maxLvl 14; UNDEAD as Skeleton/Monk/Warlock already are, and keeps
			                // its one-use chain; armour drop is rollToDropLoot-gated, which an ALLY never reaches
			Bat.class,      // maxLvl 15; flying double-speed melee with on-hit healing
			Monk.class,     // maxLvl 21; half-delay melee with Focus and parry
			Ghoul.class,    // maxLvl 20; Soul-bound form is solitary and has no life-link
			Scorpio.class,      // maxLvl 27; ranged attack with Cripple, and kites what it hunts
			RipperDemon.class,  // maxLvl -2; audited power, and keeps its own leap
			// The Caves debuffers. maxLvl 16, one class per mask, since the registry matches the
			// exact class and Shaman itself is abstract. Their bolt lives in canAttack/doAttack
			// rather than in a hunting state, so SoulHunting takes nothing away: a blocked line
			// simply fails canAttack and the ordinary hunt walks it into melee range. debuff()
			// prolongs an ordinary buff on whatever was struck rather than on the hero
			// specifically, so a bound Shaman really does weaken, expose or hex the hero's enemies
			// — including bosses, which the human approved on 2026-09-18 as the point of admitting
			// them.
			Shaman.RedShaman.class,     // Weakness
			Shaman.BlueShaman.class,    // Vulnerable
			Shaman.PurpleShaman.class,  // Hex
			// maxLvl 21; the City's ranged attacker, and UNDEAD as Skeleton and Monk already are.
			// Same melee-fallback bolt structure as Shaman. Its Degrade is gated on the victim
			// being the hero — equipment is the only thing Degrade acts on — so a bound Warlock is
			// a plain 12-18 ranged damage dealer with no debuff, which is the whole of the loss.
			Warlock.class,
			// The rare variants of five audited monsters. Each is the same monster with better
			// numbers, and three of them add one ordinary on-hit buff, inheriting its parent's
			// audited behaviour: Albino keeps Rat's ally-skipping act(), Acidic keeps Scorpio's
			// sting and sidestep, Senior keeps Monk's Focus. None declares its own AI state or
			// player-addressed text, and each draws from its parent's sheet at a frame offset, so
			// it derives its own cyan copy of that shared sheet without writing to it and no sprite
			// sheet is added. Their guaranteed drops live in rollToDropLoot, which an ALLY never
			// reaches. GnollExile is the sixth variant and stays out: its PASSIVE state logs
			// player-facing sighting hints, the same reason Snake is rejected.
			Albino.class,       // Rat + Bleeding on hit
			HermitCrab.class,   // Crab, +67% HP and 2-6 DR at half speed
			CausticSlime.class, // Slime + Ooze on hit
			Senior.class,       // Monk, 16-25 damage and double Focus recovery
			Acidic.class        // Scorpio + Ooze on hit and on being hit
	};

	/**
	 * The narrow audited modifier the power rule reserves for outliers. A class listed here takes its
	 * power from this table instead of {@code maxLvl - 4}, for one of exactly two reasons.
	 *
	 * <p>The first is a missing XP cutoff. {@code DemonSpawner} makes {@code RipperDemon} rather than
	 * the floor, so it carries the "never awards experience" sentinel and has no cutoff to read. 22
	 * puts it in the Halls band its stats and depth belong to, between Succubus at 21 and Scorpio at
	 * 23, and a notch under the Scorpio it is plainly weaker than.
	 *
	 * <p>The second is a rare variant. Upstream gives a variant its parent's {@code maxLvl}, so the
	 * ordinary formula would price a strictly better monster's soul exactly like its parent's — a Soul
	 * Senior would cost what a Soul Monk costs while hitting harder. Each variant therefore takes its
	 * parent's power plus one, and that is the whole of the adjustment: one point of power is eight
	 * points of harvest chance, so a variant soul is a little harder to land and nothing else changes.
	 * Human decision 2026-09-18.
	 */
	private static final Map<Class<? extends Mob>, Integer> AUDITED_POWERS = auditedPowers();

	private static Map<Class<? extends Mob>, Integer> auditedPowers() {
		LinkedHashMap<Class<? extends Mob>, Integer> powers = new LinkedHashMap<>();
		powers.put(RipperDemon.class, 22);
		// parent power + 1; the parents are Rat 1, Crab 5, Slime 5, Monk 17 and Scorpio 23
		powers.put(Albino.class, 2);
		powers.put(HermitCrab.class, 6);
		powers.put(CausticSlime.class, 6);
		powers.put(Senior.class, 18);
		powers.put(Acidic.class, 24);
		return Collections.unmodifiableMap(powers);
	}

	private static final Map<Class<? extends Mob>, Prototype> PROTOTYPES = buildPrototypes();

	/**
	 * The narrow audited override for a class whose own name resource cannot tell one soul from
	 * another. Upstream deliberately calls all three gnoll shamans "gnoll shaman" and distinguishes
	 * them only by the mask described in their flavour text, which is fine for a monster the hero
	 * fights once and reads once. A harvested soul is a permanent roster entry chosen from a list,
	 * so three identically named rows with three different debuffs would be unusable.
	 *
	 * <p>The override is ours and lives in our own resource: the wild monster's name resource is
	 * never touched, so a wild shaman is still called exactly what upstream calls it.
	 */
	private static final Map<Class<? extends Mob>, String> SOURCE_NAME_KEYS = sourceNameKeys();

	private static Map<Class<? extends Mob>, String> sourceNameKeys() {
		LinkedHashMap<Class<? extends Mob>, String> keys = new LinkedHashMap<>();
		keys.put(Shaman.RedShaman.class, "source_name_red_shaman");
		keys.put(Shaman.BlueShaman.class, "source_name_blue_shaman");
		keys.put(Shaman.PurpleShaman.class, "source_name_purple_shaman");
		return Collections.unmodifiableMap(keys);
	}

	private SoulSoldiers() {
	}

	/**
	 * The values a soldier of one audited class is pinned to. They are read once from a freshly
	 * built monster rather than written down a second time, so upstream retuning a monster retunes
	 * its Soul Soldier and cannot silently disagree with this table.
	 */
	private static final class Prototype {

		private final int ht;
		private final int defenseSkill;
		private final int maxLvl;
		private final Class<? extends CharSprite> spriteClass;

		private Prototype( Mob mob ) {
			ht = mob.HT;
			defenseSkill = mob.defenseSkill;
			maxLvl = mob.maxLvl;
			spriteClass = mob.spriteClass;
		}
	}

	private static Map<Class<? extends Mob>, Prototype> buildPrototypes() {
		LinkedHashMap<Class<? extends Mob>, Prototype> prototypes = new LinkedHashMap<>();
		for (Class<?> candidate : AUDITED) {
			if (candidate == null || !Mob.class.isAssignableFrom(candidate)) {
				continue;
			}
			@SuppressWarnings("unchecked")
			Class<? extends Mob> mobClass = (Class<? extends Mob>)candidate;
			Mob prototype = Reflection.newInstance(mobClass);
			// A registry entry which no longer satisfies the audit is dropped rather than trusted.
			// Only the exclusion sweep can decide whether that is a regression or a deliberate
			// upstream change, so the running game simply stops offering it.
			if (prototype != null && prototype.getClass() == mobClass && satisfiesAudit(prototype)) {
				prototypes.put(mobClass, new Prototype(prototype));
			}
		}
		return Collections.unmodifiableMap(prototypes);
	}

	/**
	 * The class-level half of the audit, applied to a freshly built monster. Every clause here is
	 * about what the class is, never about what one live instance has become.
	 */
	private static boolean satisfiesAudit( Mob mob ) {
		return !(mob instanceof NPC)
				&& mob.alignment == Char.Alignment.ENEMY
				&& mob.spriteClass != null
				&& mob.HT > 0
				&& hasAuditedSoulPower(mob)
				&& !mob.isImmune(AllyBuff.class)
				&& !Char.hasProp(mob, Char.Property.BOSS)
				&& !Char.hasProp(mob, Char.Property.MINIBOSS)
				&& !Char.hasProp(mob, Char.Property.BOSS_MINION);
	}

	/**
	 * {@code Mob.maxLvl} is the XP cutoff a soul's power is snapshotted from. Non-positive values
	 * are sentinels for "never awards experience" — quest spawns, summons and boss minions carry
	 * {@code -2} — and {@code Hero.MAX_LEVEL - 1} is simply the field's untouched default, which
	 * says nothing about the monster at all. Neither is accepted as a power.
	 */
	public static boolean hasSaneMaxLvl( int maxLvl ) {
		return maxLvl > 0 && maxLvl < Hero.MAX_LEVEL - 1;
	}

	public static boolean isAudited( Class<?> mobClass ) {
		return mobClass != null && PROTOTYPES.containsKey(mobClass);
	}

	public static Collection<Class<? extends Mob>> auditedClasses() {
		return PROTOTYPES.keySet();
	}

	/** The full health a soldier of this class forms up at, or 0 for an unaudited class. */
	public static int prototypeHT( Class<?> mobClass ) {
		Prototype prototype = PROTOTYPES.get(mobClass);
		return prototype == null ? 0 : prototype.ht;
	}

	/**
	 * The highest imprint rank a soul may reach (locked decision 8). Rank runs 0..3, each rank
	 * granting +15% maximum health and +10% direct attack damage.
	 */
	public static final int MAX_RANK = 3;

	/** Fraction of maximum health each rank adds, applied additively to the base prototype HT. */
	public static final float RANK_HT_BONUS = 0.15f;

	/** Fraction of direct attack damage each rank adds, joined additively to the one accumulator. */
	public static final float RANK_DAMAGE_BONUS = 0.10f;

	/** Clamps any stored or hand-edited rank into the legal 0..3 range. */
	public static int clampRank( int rank ) {
		if (rank < 0) {
			return 0;
		}
		return Math.min(MAX_RANK, rank);
	}

	/**
	 * The one rounding authority for a ranked soldier's maximum health, so summon, restore and the
	 * validity check never disagree and a ranked soldier's HP neither drifts nor free-heals. Rank 0
	 * is exactly the prototype HT; each rank adds 15% of that base, rounded once here. An unaudited
	 * class has no health at all.
	 */
	public static int rankedHT( Class<?> mobClass, int rank ) {
		int base = prototypeHT(mobClass);
		if (base == 0) {
			return 0;
		}
		return Math.round(base * (1f + RANK_HT_BONUS * clampRank(rank)));
	}

	public static int prototypeDefenseSkill( Class<?> mobClass ) {
		Prototype prototype = PROTOTYPES.get(mobClass);
		return prototype == null ? 0 : prototype.defenseSkill;
	}

	public static Class<? extends CharSprite> prototypeSpriteClass( Class<?> mobClass ) {
		Prototype prototype = PROTOTYPES.get(mobClass);
		return prototype == null ? null : prototype.spriteClass;
	}

	/**
	 * The locked power formula, applied to the class rather than to a live monster, so a remnant, an
	 * imprint and a restored bundle can never disagree about how strong one soul is.
	 */
	public static int soulPower( Class<?> mobClass ) {
		Prototype prototype = PROTOTYPES.get(mobClass);
		if (prototype == null) {
			return 0;
		}
		Integer audited = AUDITED_POWERS.get(mobClass);
		return audited != null ? audited : Math.max(1, prototype.maxLvl - 4);
	}

	/**
	 * Resolves the power which may be snapshotted from this live monster at death. An exact audited
	 * modifier takes precedence over the live XP cutoff; every ordinary class must still carry a
	 * sane cutoff at the moment it dies. Returns 0 when neither source can be trusted.
	 */
	public static int soulPowerAtDeath( Mob mob ) {
		if (mob == null) {
			return 0;
		}
		Integer audited = AUDITED_POWERS.get(mob.getClass());
		if (audited != null) {
			return audited;
		}
		return hasSaneMaxLvl(mob.maxLvl) ? Math.max(1, mob.maxLvl - 4) : 0;
	}

	/**
	 * Whether this mob's power can be trusted. Ordinarily that means a real XP cutoff, since
	 * {@code maxLvl - 4} is read from it; a class in the audited modifier table carries its own
	 * instead, and is the only way past the sentinel check.
	 */
	public static boolean hasAuditedSoulPower( Mob mob ) {
		return soulPowerAtDeath(mob) > 0;
	}

	// ---- player-facing identity ----

	/**
	 * What the player is told this mob is, or {@code null} for a mob which is not a Soul Soldier. A
	 * soldier is the real monster class, so its own name resource would call it the wild monster it
	 * was in life; naming it for the soul the hero is fielding is what {@code Mob.name()} shows in
	 * the target-info window and in every log line. One resource carries every audited class, with
	 * the monster's own name inside it, rather than a hand-written string per monster.
	 */
	public static String soldierName( Mob mob ) {
		return isSoulSoldier(mob) ? Messages.get(SoulSoldiers.class, "name", sourceName(mob)) : null;
	}

	/** The same for the description below that name, or {@code null} for an ordinary mob. */
	public static String soldierDescription( Mob mob ) {
		return isSoulSoldier(mob) ? Messages.get(SoulSoldiers.class, "desc", sourceName(mob)) : null;
	}

	// The monster's own name, read from its class rather than through name(), which is the method
	// being decorated. A class whose displayed name depends on live state is not audited, so the
	// class resource is the whole of it — except for the audited override above, which exists for
	// classes upstream leaves sharing one name.
	private static String sourceName( Mob mob ) {
		return sourceName(mob.getClass());
	}

	/**
	 * The name one audited soul is listed under, which is the wild monster's own name unless the
	 * audit overrides it. Public because a remnant snapshots this at the moment of death and an
	 * imprint then carries the snapshot for the rest of the run.
	 */
	public static String sourceName( Class<? extends Mob> mobClass ) {
		String key = SOURCE_NAME_KEYS.get(mobClass);
		return key != null
				? Messages.get(SoulSoldiers.class, key)
				: Messages.get(mobClass, "name");
	}

	/**
	 * The name to record on the remnant of this dying monster. Identical to {@code mob.name()} for
	 * every class without an audited override, which is every class but the shamans.
	 */
	public static String harvestedName( Mob mob ) {
		if (mob == null) {
			return "";
		}
		return SOURCE_NAME_KEYS.containsKey(mob.getClass())
				? sourceName(mob.getClass())
				: mob.name();
	}

	/**
	 * Builds a Soul Soldier of one audited class, or {@code null} if the class is not audited, could
	 * not be built, or refused the soul binding. The returned mob is not placed on the level.
	 */
	public static Mob create( Class<? extends Mob> mobClass ) {
		return create(mobClass, 0);
	}

	/**
	 * Builds a Soul Soldier of one audited class at the given imprint rank, or {@code null} if the
	 * class is not audited, could not be built, or refused the soul binding. The rank is clamped
	 * into 0..3 and carried on the {@link SoulBound} binding, so {@link #normalize} pins the
	 * soldier's maximum health to {@link #rankedHT}. The returned mob is not placed on the level.
	 */
	public static Mob create( Class<? extends Mob> mobClass, int rank ) {
		if (!isAudited(mobClass)) {
			return null;
		}
		Mob soldier = Reflection.newInstance(mobClass);
		if (soldier == null || soldier.getClass() != mobClass) {
			return null;
		}
		SoulBound bound = new SoulBound();
		bound.setRank(clampRank(rank));
		if (!bound.attachTo(soldier)) {
			return null;
		}
		// A freshly formed soldier arrives at full health. normalize pins HT to the ranked ceiling
		// but never heals, so that the restore path it shares cannot free-heal; a brand-new ranked
		// soldier therefore has its HP topped up here, on the creation path only.
		soldier.HP = soldier.HT;
		return isValidSoulSoldier(soldier) ? soldier : null;
	}

	/** Whether this mob is one of the hero's Soul Soldiers, however malformed. */
	public static boolean isSoulSoldier( Char mob ) {
		return mob != null && mob.buff(SoulBound.class) != null;
	}

	/**
	 * Whether this mob can be put on the grid as a Soul Soldier. Every bound is the audited class's
	 * own, so a hand-edited save which inflates one is rejected rather than summoned; a soldier
	 * persisted dead fails here too, which is what rests its imprint.
	 */
	public static boolean isValidSoulSoldier( Mob soldier ) {
		if (soldier == null || !isSoulSoldier(soldier)) {
			return false;
		}
		Prototype prototype = PROTOTYPES.get(soldier.getClass());
		return prototype != null
				&& soldier.isAlive()
				&& soldier.id() > 0
				&& soldier.alignment == Char.Alignment.ALLY
				&& soldier.HP > 0
				&& soldier.HT == rankedHT(soldier.getClass(), soldierRank(soldier))
				&& soldier.HP <= soldier.HT
				&& soldier.defenseSkill == prototype.defenseSkill
				&& soldier.EXP == 0
				&& soldier.maxLvl == SOLDIER_MAX_LVL
				&& soldier.spriteClass == prototype.spriteClass;
	}

	/**
	 * The imprint rank carried by a soldier's own {@link SoulBound} binding, clamped into 0..3, or 0
	 * for a mob which is not a Soul Soldier. This is the single reader every HT and damage decision
	 * defers to, so a hand-edited rank cannot inflate the bounds past what {@link #rankedHT} allows.
	 */
	public static int soldierRank( Mob soldier ) {
		SoulBound bound = bound(soldier);
		return bound == null ? 0 : clampRank(bound.rank());
	}

	/**
	 * Converts one audited monster into a Soul Soldier. Called by {@link SoulBound} both when a
	 * soldier is first formed and every time one is restored from a bundle, because
	 * {@code Char.restoreFromBundle} re-attaches its buffs after reading HP and HT and before
	 * {@code Mob.restoreFromBundle} resolves the AI state, so this is the one seam every restored
	 * soldier passes through.
	 */
	public static void normalize( Mob soldier ) {
		Prototype prototype = soldier == null ? null : PROTOTYPES.get(soldier.getClass());
		if (prototype == null) {
			return;
		}

		soldier.alignment = Char.Alignment.ALLY;
		soldier.intelligentAlly = true;

		// No enemy rewards, by three independent routes: Mob.die and Mob.destroy pay out only for
		// an ENEMY, rollToDropLoot has nothing to drop, and the XP cutoff is the never-award value.
		soldier.EXP = 0;
		soldier.maxLvl = SOLDIER_MAX_LVL;
		soldier.loot = null;
		soldier.lootChance = 0f;

		if (soldier instanceof Ghoul) {
			((Ghoul)soldier).normalizeSoulState();
		}

		// Char restores HP and HT verbatim, so a hand-edited bundle could otherwise summon a vastly
		// overpowered monster. The bound rank pins the ceiling through the one rounding authority,
		// so a rank-0 soldier is exactly the prototype and a ranked one is exactly rankedHT, never
		// drifting and never healing for free. A soldier persisted dead keeps its non-positive HP
		// so reconciliation still rests its imprint rather than reviving it.
		soldier.HT = rankedHT(soldier.getClass(), soldierRank(soldier));
		soldier.defenseSkill = prototype.defenseSkill;
		if (soldier.HP > soldier.HT) {
			soldier.HP = soldier.HT;
		}

		if (!(soldier.WANDERING instanceof SoulWandering)) {
			// Mob.add already forced HUNTING, which is how upstream wakes a corrupted enemy up to
			// fight. A soldier which has only just formed has nothing to hunt yet, so it follows
			// instead; one re-bound mid-fight keeps its quarry. An ally never sleeps or idles.
			boolean hunting = soldier.state == soldier.HUNTING && soldier.enemy != null;
			soldier.WANDERING = new SoulWandering(soldier);
			// A class whose hunt is its identity keeps it. Directing one to a position still runs through
			// SoulWandering for travel and waiting, while a directed enemy enters the class's own hunt;
			// replacing that hunt would make RipperDemon's leap and Guard's one-use chain vanish.
			if (!keepsOwnHunting(soldier)) {
				soldier.HUNTING = new SoulHunting(soldier);
			}
			soldier.state = hunting ? soldier.HUNTING : soldier.WANDERING;
		}
	}

	/** Audited classes whose own {@code HUNTING} state carries a signature move worth keeping. */
	static boolean keepsOwnHunting( Mob soldier ) {
		return soldier instanceof RipperDemon || soldier instanceof Guard;
	}

	// ---- direction, mirroring DirectableAlly ----

	public static void followHero( Mob soldier ) {
		SoulBound bound = bound(soldier);
		if (bound == null) {
			return;
		}
		bound.followHero();
		soldier.clearEnemy();
		soldier.state = soldier.WANDERING;
	}

	public static void defendPos( Mob soldier, int cell ) {
		SoulBound bound = bound(soldier);
		if (bound == null) {
			return;
		}
		bound.defendPos(cell);
		soldier.clearEnemy();
		soldier.state = soldier.WANDERING;
	}

	public static void clearDefendPos( Mob soldier ) {
		SoulBound bound = bound(soldier);
		if (bound != null) {
			bound.clearDefendPos();
		}
	}

	public static void targetChar( Mob soldier, Char ch ) {
		SoulBound bound = bound(soldier);
		if (bound == null || ch == null || !ch.isAlive()
				|| ch.alignment != Char.Alignment.ENEMY) {
			return;
		}
		if (soldier instanceof RipperDemon) {
			((RipperDemon)soldier).cancelPreparedLeap();
		}
		bound.focusTarget(ch.id());
		soldier.aggro(ch);
		soldier.target = ch.pos;
	}

	/**
	 * Sends every following Soul Soldier after what the hero just attacked. The hero picking a
	 * target is an automatic assist, not a replacement for an explicit hold or focus order. A
	 * following soldier does not need to see the target, which is the point — {@code Mob.Hunting}
	 * keeps walking to a target cell it cannot see, where {@code SoulWandering} would have turned it
	 * straight back to the hero. Anything which is not a live enemy is ignored, so healing or
	 * striking an ally orders nothing.
	 */
	public static void orderAttack( Char target ) {
		if (target == null || !target.isAlive()
				|| target.alignment != Char.Alignment.ENEMY
				|| Dungeon.level == null || Dungeon.level.mobs == null) {
			return;
		}
		for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (mob != target && mob.isAlive() && isSoulSoldier(mob)) {
				prepareForAct(mob);
				SoulBound bound = bound(mob);
				if (bound != null && bound.order() == SoulBound.Order.FOLLOW) {
					assistHeroAttack(mob, target);
				}
			}
		}
	}

	private static void assistHeroAttack( Mob soldier, Char target ) {
		soldier.aggro(target);
		soldier.target = target.pos;
	}

	/**
	 * Reasserts an explicit focus before {@link Mob} chooses its enemy for the turn. This is the
	 * narrow seam which prevents the ordinary ally chooser from silently replacing a directed
	 * quarry. A missing, dead, friendly or invulnerable quarry ends the order cleanly and returns
	 * the soldier to follow mode.
	 */
	public static Char prepareForAct( Mob soldier ) {
		SoulBound bound = bound(soldier);
		if (bound == null || bound.order() != SoulBound.Order.FOCUS) return null;

		Actor actor = Actor.findById(bound.focusTargetId());
		Char focus = actor instanceof Char ? (Char)actor : null;
		if (focus == null || focus == soldier || !focus.isAlive()
				|| focus.alignment != Char.Alignment.ENEMY
				|| focus.isInvulnerable(soldier.getClass())) {
			followHero(soldier);
			return null;
		}
		assistHeroAttack(soldier, focus);
		return focus;
	}

	static boolean hasFocusOrder(Mob soldier) {
		SoulBound bound = bound(soldier);
		return bound != null && bound.order() == SoulBound.Order.FOCUS;
	}

	/** Applies success-only marks and resolves subclass procs snapshotted before defense. */
	public static void onDirectAttackHit( Char attacker, Char target,
			Talent.SoulSoldierDirectAttack soulSoldierAttack ) {
		if (attacker instanceof Mob && soulSoldierAttack != null) {
			soulSoldierAttack.onSuccess();
		}
		if (target == null || !target.isAlive()
				|| target.alignment != Char.Alignment.ENEMY || Dungeon.hero == null) {
			return;
		}
		if (attacker == Dungeon.hero && Dungeon.hero.heroClass == HeroClass.SOULCASTER
				&& Dungeon.hero.subClass == HeroSubClass.SOULBINDER
				&& Dungeon.hero.hasTalent(Talent.UNITED_STRIKE)
				&& Talent.isOrdinaryWeaponAttack(Dungeon.hero)) {
			Buff.prolong(target, Talent.UnitedStrikeMark.class, 5f);
		} else if (attacker instanceof Mob && Dungeon.hero.hasTalent(Talent.CROSS_STRIKE)
				&& SoulOrb.ownsActiveSoldier((Mob)attacker)) {
			Buff.prolong(target, Talent.CrossStrikeMark.class, 5f);
		}

		// DOMAIN_AWE: an owned, active soldier landing a direct hit on an enemy inside the domain
		// terrifies it. 20-turn internal cooldown on the hero, gated only inside the domain, and it
		// reuses upstream Terror rather than any new fear effect. Additive with every other mark.
		if (attacker instanceof Mob && SoulOrb.ownsActiveSoldier((Mob)attacker)
				&& Dungeon.hero.hasTalent(Talent.DOMAIN_AWE)
				&& Dungeon.hero.buff(Talent.DomainAweCooldown.class) == null
				&& SoulDomain.containsForSoldier(Dungeon.hero, attacker)) {
			float duration = (Dungeon.hero.pointsInTalent(Talent.DOMAIN_AWE) == 1 ? 3f : 5f)
					* Talent.domainEffectScale(Dungeon.hero);
			Terror terror = Buff.prolong(target, Terror.class, duration);
			terror.object = attacker.id();
			// Char.damage makes Terror recover from every hit. This Terror is created by the
			// triggering hit itself, so preserve its full advertised duration through that one hit,
			// just as Succubus preserves the Charm applied by its own attack.
			terror.ignoreNextHit = true;
			Buff.affect(Dungeon.hero, Talent.DomainAweCooldown.class, 20f);
		}

		// DOMAIN_ANCHOR: the Soulcaster's own ordinary weapon hit on an enemy inside the domain
		// cripples it. Same 20-turn internal cooldown, same inside-the-domain gate, and it never
		// favours a weapon type — isOrdinaryWeaponAttack is the no-favoured-type check.
		if (attacker == Dungeon.hero && Dungeon.hero.hasTalent(Talent.DOMAIN_ANCHOR)
				&& Talent.isOrdinaryWeaponAttack(Dungeon.hero)
				&& Dungeon.hero.buff(Talent.DomainAnchorCooldown.class) == null
				&& SoulDomain.contains(Dungeon.hero, target)) {
			float duration = (Dungeon.hero.pointsInTalent(Talent.DOMAIN_ANCHOR) == 1 ? 5f : 8f)
					* Talent.domainEffectScale(Dungeon.hero);
			Buff.prolong(target, Cripple.class, duration);
			Buff.affect(Dungeon.hero, Talent.DomainAnchorCooldown.class, 20f);
		}
	}

	/**
	 * The Soul Soldier form of {@code DirectableAlly.directTocell}, with validation kept at the
	 * mutation seam. Unlike the Rose's legacy helper, an unseen or blocked cell is not silently
	 * accepted as a defend order: the caller can report the invalid pick while preserving the
	 * soldier's previous command.
	 */
	public static boolean directToCell( Mob soldier, int cell ) {
		if (!isValidSoulSoldier(soldier) || Dungeon.level == null
				|| Dungeon.level.heroFOV == null || cell < 0
				|| cell >= Dungeon.level.length() || cell >= Dungeon.level.heroFOV.length
				|| !Dungeon.level.heroFOV[cell]) {
			return false;
		}

		Char occupant = Actor.findChar(cell);
		if (occupant == Dungeon.hero && occupant.isAlive()) {
			followHero(soldier);
			return true;
		}
		if (occupant != null) {
			if (!occupant.isAlive() || occupant.alignment != Char.Alignment.ENEMY) {
				return false;
			}
			targetChar(soldier, occupant);
			return true;
		}
		if (isValidDefendCell(soldier, cell)) {
			defendPos(soldier, cell);
			return true;
		}
		return false;
	}

	private static boolean isValidDefendCell( Mob soldier, int cell ) {
		return Dungeon.level.passable != null && Dungeon.level.avoid != null
				&& cell < Dungeon.level.passable.length && cell < Dungeon.level.avoid.length
				&& (Dungeon.level.passable[cell] || soldier.flying && Dungeon.level.avoid[cell])
				&& (!Char.hasProp(soldier, Char.Property.LARGE)
				|| Dungeon.level.openSpace != null && cell < Dungeon.level.openSpace.length
				&& Dungeon.level.openSpace[cell]);
	}

	// ---- removal ----

	/**
	 * Removes a duplicate or malformed soldier without telling the orb one of its souls fell.
	 * Detaching the binding first is what makes {@link #notifyDeath} a no-op for it, and leaves the
	 * ally alignment in place so the removal still pays out no experience or loot.
	 */
	public static void discardForReconciliation( Mob soldier ) {
		if (soldier == null) {
			return;
		}
		SoulBound bound = bound(soldier);
		if (bound != null) {
			bound.detach();
		}
		if (soldier.sprite != null) {
			soldier.sprite.killAndErase();
			soldier.sprite = null;
		}
		soldier.destroy();
	}

	/**
	 * The single death seam, called from {@code Mob.destroy} so both ordinary death and every
	 * scripted despawn route through it. Anything which is not a Soul Soldier returns immediately.
	 */
	public static void notifyDeath( Mob mob ) {
		if (isSoulSoldier(mob)) {
			SoulOrb.notifySoldierDeath(mob);
		}
	}

	private static SoulBound bound( Mob soldier ) {
		return soldier == null ? null : soldier.buff(SoulBound.class);
	}

	// ---- AI ----

	/**
	 * {@code DirectableAlly.Wandering} for a mob which cannot extend it. An ally which sees nothing
	 * worth attacking walks back to the hero, or to the cell it was told to hold.
	 */
	private static class SoulWandering extends Mob.Wandering {

		private final Mob owner;

		SoulWandering( Mob owner ) {
			owner.super();
			this.owner = owner;
		}

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			SoulBound bound = bound(owner);
			int defendingPos = bound == null ? -1 : bound.defendingPos();
			boolean movingToDefendPos = bound != null && bound.isMovingToDefendPos();

			if (enemyInFOV && owner.enemy != null && !movingToDefendPos
					&& (!isHeroVisible(defendingPos) || owner.canAttack(owner.enemy))) {
				return noticeEnemy();
			}

			owner.target = defendingPos != -1 ? defendingPos : heroPos();
			boolean acted = continueWandering();
			if (bound != null && movingToDefendPos && owner.pos == defendingPos) {
				bound.arriveAtDefendPos();
			}
			return acted;
		}

		// Reached only when the ally could not get closer to where it was heading. Giving up on an
		// unreachable defend position and holding the current cell instead is what DirectableAlly
		// does in the same situation.
		@Override
		protected int randomDestination() {
			SoulBound bound = bound(owner);
			if (bound != null) {
				if (bound.isMovingToDefendPos()) {
					bound.defendHere(owner.pos);
				}
				if (bound.defendingPos() != -1) {
					return bound.defendingPos();
				}
			}
			return heroPos();
		}

		private int heroPos() {
			return Dungeon.hero == null ? owner.pos : Dungeon.hero.pos;
		}
	}

	/** {@code DirectableAlly.Hunting}: an ally holding a visible cell does not chase off it. */
	private static class SoulHunting extends Mob.Hunting {

		private final Mob owner;

		SoulHunting( Mob owner ) {
			owner.super();
			this.owner = owner;
		}

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			if (returnToDefendPos(owner, enemyInFOV)) {
				return true;
			}
			return super.act(enemyInFOV, justAlerted);
		}
	}

	/**
	 * Returns a soldier holding a visible post to it before a class-specific hunt can pull the
	 * soldier away or prepare a signature move. Guard and Ripper keep their native hunting states,
	 * so their states call this same transition before their chain/leap branches.
	 */
	static boolean returnToDefendPos( Mob soldier, boolean enemyInFOV ) {
		SoulBound bound = bound(soldier);
		int defendingPos = bound == null ? -1 : bound.defendingPos();
		if (soldier != null && soldier.isAlive() && enemyInFOV
				&& defendingPos != -1 && isHeroVisible(defendingPos)
				&& (soldier.enemy == null || !soldier.canAttack(soldier.enemy))) {
			soldier.target = defendingPos;
			soldier.state = soldier.WANDERING;
			return true;
		}
		return false;
	}

	private static boolean isHeroVisible( int cell ) {
		return cell != -1 && Dungeon.level != null && Dungeon.level.heroFOV != null
				&& cell >= 0 && cell < Dungeon.level.heroFOV.length
				&& Dungeon.level.heroFOV[cell];
	}
}
