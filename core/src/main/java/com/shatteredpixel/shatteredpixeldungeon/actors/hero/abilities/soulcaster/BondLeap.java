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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.soulcaster;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.TutorialLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulBound;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulImprint;
import com.shatteredpixel.shatteredpixeldungeon.services.exchange.SoulExchange;
import com.shatteredpixel.shatteredpixeldungeon.services.exchange.ExchangeLanding;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSoulOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import java.util.ArrayList;
import java.util.List;

public class BondLeap extends ArmorAbility {

	{
		baseChargeUse = 62.5f;
	}

	@Override
	public void use(ClassArmor armor, Hero hero) {
		showExchangeManagement(armor, hero, SoulOrb.ownedAnchorOrb(hero));
	}

	@Override public String desc() { return Messages.get(this, "desc"); }

	@Override
	public int targetedPos( Char user, int dst ) {
		return dst;
	}

	@Override
	protected void activate( ClassArmor armor, Hero hero, Integer target ) {
		if (target == null || hero == null || hero != Dungeon.hero || Dungeon.level == null) {
			return;
		}

		// Retained for older callers; ordinary use opens the armor menu directly.
		if (target == hero.pos) {
			activateAnchor(armor, hero);
			return;
		}

		Mob soldier = ownedSoldierAt(hero, target);
		if (soldier == null) {
			GLog.w(Messages.get(this, "invalid_target"));
			return;
		}

		int heroPos = hero.pos;
		int soldierPos = soldier.pos;

		if (ExchangeLanding.resolve(Dungeon.level, hero, soldierPos, soldier) < 0) {
			GLog.w(Messages.get(this, "no_landing"));
			return;
		}
		if (!canOccupy(soldier, heroPos) || !occupiedOnlyBy(heroPos, hero)) {
			GLog.w(Messages.get(this, "bad_location"));
			return;
		}

		float charge = chargeUse(hero);
		if (armor.charge < charge) {
			GLog.w(Messages.get(ClassArmor.class, "low_charge"));
			return;
		}
		armor.charge -= charge;
		armor.updateQuickslot();

		// Set both positions before either cell is occupied so no intermediate state overlaps them.
		Char.swapPositions(hero, soldier);
		SoulBound bound = soldier.buff(SoulBound.class);
		if (bound != null && bound.order() == SoulBound.Order.HOLD) bound.defendHere(heroPos);
		appearAtCurrentPosition(hero);
		appearAtCurrentPosition(soldier);

		int cover = hero.pointsInTalent(Talent.LEAP_COVER);
		if (cover > 0) {
			int shielding = 4 * cover;
			Buff.affect(hero, Barrier.class).setShield(shielding);
			Buff.affect(soldier, Barrier.class).setShield(shielding);
		}

		int swift = hero.pointsInTalent(Talent.SWIFT_REORGANIZATION);
		if (swift > 0) {
			Buff.prolong(hero, Haste.class, swift);
			Buff.prolong(soldier, Haste.class, swift);
		}

		Invisibility.dispel();
		refreshFieldOfView(soldier);
		Dungeon.observe();
		GameScene.updateFog();
		if (Dungeon.level instanceof TutorialLevel) {
			((TutorialLevel) Dungeon.level).exchangedWith(soldier, heroPos, soldierPos);
		}
		hero.spendAndNext(Actor.TICK);
	}

	// The exchange decision, expressed so a headless test can drive it. The window
	// only ever dispatches to plantSoulAnchor/moveSoulAnchor through these methods.
	public enum AnchorExchange {
		REFUSED_CHARGE,
		REFUSED_BLOCKED,
		// A safe decision; deferred travel commits charge and the point together.
		SAME_FLOOR,
		CROSS_FLOOR
	}

	// Self-target manages the exact bound imprint (or a retained legacy marker).
	private void activateAnchor(ClassArmor armor, Hero hero) {
		showExchangeManagement(armor, hero, SoulOrb.ownedAnchorOrb(hero));
	}

	/** The armor owns the only player-facing Exchange entry, available at any charge. */
	public void showExchangeManagement(ClassArmor armor, Hero hero, final SoulOrb orb) {
		if (!managementValid(armor, hero, orb)) return;
		GameScene.show(new WndSoulOptions(
				hero.sprite == null ? null : new Image(hero.sprite), Messages.titleCase(name()),
				exchangePrompt("menu_desc", "lesson_pick_exchange"),
				Messages.get(this, "menu_station"),
				Messages.get(this, "menu_exchange", Messages.decimalFormat("#.###", chargeUse(hero))),
				Messages.get(this, "menu_release")) {
			private boolean resolved;
			@Override protected boolean enabled(int index) {
				return index == 1 || !(Dungeon.level instanceof TutorialLevel) || !((TutorialLevel) Dungeon.level).hasCourse();
			}
			@Override protected boolean hasIcon(int index) { return index == 1 && practicingExchange(); }
			@Override protected Image getIcon(int index) { return Icons.TARGET.get(); }
			@Override public void onBackPressed() { resolved = true; super.onBackPressed(); }
			@Override protected boolean boundedLayout() { return true; }
			@Override protected boolean hasInfo(int index) { return index < 2 && enabled(index); }
			@Override protected void onInfo(int index) {
				GameScene.show(new WndMessage(
						Messages.get(BondLeap.this, index == 0 ? "station_help" : "exchange_help")));
			}
			@Override protected void onSelect(int index) {
				if (resolved || !enabled(index)) return;
				resolved = true;
				if (!managementValid(armor, hero, orb)) return;
				if (index == 0) orb.showParkSelection(hero);
				else if (index == 1 || index == 2) showTargets(armor, hero, orb, index == 2);
			}
		});
	}

	private boolean practicingExchange() {
		return Dungeon.level instanceof TutorialLevel && ((TutorialLevel) Dungeon.level).teachingExchange();
	}

	private String exchangePrompt(String ordinary, String practice) {
		if (practicingExchange()) {
			return Messages.get(GameScene.class, practice);
		}
		return Messages.get(this, ordinary);
	}

	private boolean managementValid(ClassArmor armor, Hero hero, SoulOrb orb) {
		return hero != null && hero == Dungeon.hero && hero.isAlive() && Dungeon.level != null
				&& orb != null && armor != null && SoulOrb.ownedAnchorOrb(hero) == orb && orb.isEquipped(hero)
				&& hero.belongings.armor() == armor && hero.armorAbility == this;
	}

	private void showTargets(ClassArmor armor, Hero hero, SoulOrb orb, boolean release) {
		final ExchangeChoices choices = new ExchangeChoices(armor, hero, orb, release);
		GameScene.show(new WndSoulOptions(
				null, Messages.titleCase(name()), release ? Messages.get(this, "target_prompt")
						: exchangePrompt("target_prompt", "lesson_pick_scorpio"), choices.labels()) {
			@Override protected boolean hasIcon(int index) {
				return !release && index < choices.active.size() && practicingExchange();
			}
			@Override protected Image getIcon(int index) { return Icons.TARGET.get(); }
			@Override public void onBackPressed() { choices.consumed = true; super.onBackPressed(); }
			@Override protected boolean boundedLayout() { return true; }
			@Override protected void onSelect(int index) { choices.select(index); }
		});
	}

	/** Captures exact identities and locations; a closed or stale selector cannot spend twice. */
	public class ExchangeChoices {
		final ClassArmor armor; final Hero hero; final SoulOrb orb; final boolean release;
		final Level level = Dungeon.level; final int pos, depth = Dungeon.depth, branch = Dungeon.branch;
		final long revision; final int slot = GamesInProgress.curSlot;
		final List<Mob> active = new ArrayList<>();
		final List<Integer> positions = new ArrayList<>();
		final List<SoulExchange> parked = new ArrayList<>();
		final List<String> names = new ArrayList<>();
		boolean consumed;
		public ExchangeChoices(ClassArmor armor, Hero hero, SoulOrb orb, boolean release) {
			this.armor = armor; this.hero = hero; this.orb = orb; this.release = release;
			pos = hero.pos; revision = orb.soulAnchorRevision();
			if (!release) for (Mob soldier : SoulOrb.activeOwnedSoldiers(hero)) {
				active.add(soldier); positions.add(soldier.pos);
				names.add(Messages.get(BondLeap.this, "target_active", soldier.name(), depth,
						soldier.pos % level.width(), soldier.pos / level.width()));
			}
			for (SoulImprint imprint : orb.parkedImprints()) {
				parked.add(new SoulExchange(orb, armor, hero, BondLeap.this, imprint));
				names.add(Messages.get(BondLeap.this, "target_parked", imprint.displayName(), orb.soulImprints().indexOf(imprint) + 1, imprint.parkedDepth(),
						imprint.parkedPos() % imprint.parkedWidth(), imprint.parkedPos() / imprint.parkedWidth()));
			}
			if (orb.hasLegacySoulAnchor()) {
				parked.add(new SoulExchange(orb, armor, hero, BondLeap.this, null));
				names.add(Messages.get(BondLeap.this, "target_legacy", orb.legacyAnchorDepth()));
			}
		}
		public String[] labels() {
			List<String> result = new ArrayList<>(names);
			result.add(Messages.get(BondLeap.this, "anchor_window_cancel"));
			return result.toArray(new String[0]);
		}
		public boolean select(int index) {
			if (consumed) return false;
			consumed = true;
			if (slot != GamesInProgress.curSlot || index < 0 || index >= names.size() || !managementValid(armor, hero, orb)
					|| level != Dungeon.level || pos != hero.pos || depth != Dungeon.depth || branch != Dungeon.branch
					|| revision != orb.soulAnchorRevision()) return false;
			if (index < active.size()) {
				Mob soldier = active.get(index);
				if (soldier.pos != positions.get(index) || !SoulOrb.activeOwnedSoldiers(hero).contains(soldier)) return false;
				int old = hero.pos;
				activate(armor, hero, soldier.pos);
				return old != hero.pos;
			}
			SoulExchange request = parked.get(index - active.size());
			if (!request.valid()) return false;
			if (armor.charge < (release ? 5f : request.cost)) {
				GLog.w(Messages.get(ClassArmor.class, "low_charge")); return false;
			}
			if (release) return request.clear();
			if (!request.sourceAllowsStation()) { GLog.w(Messages.get(SoulOrb.class, "park_floor_blocked")); return false; }
			if (request.sameFloor()) {
				boolean exchanged = request.exchangeSameFloor();
				if (!exchanged && request.valid()) GLog.w(Messages.get(BondLeap.this, "no_landing"));
				return exchanged;
			}
			if (!Dungeon.interfloorTeleportAllowed()) { GLog.w(Messages.get(BondLeap.this, "anchor_blocked")); return false; }
			SoulExchange.Check check = request.queue();
			if (check != SoulExchange.Check.READY) {
				if (check == SoulExchange.Check.FLOOR_BLOCKED) GLog.w(Messages.get(SoulOrb.class, "park_floor_blocked"));
				else if (request.valid()) GLog.w(Messages.get(BondLeap.this, "no_landing"));
				return false;
			}
			InterlevelScene.exchange = request; InterlevelScene.mode = InterlevelScene.Mode.EXCHANGE;
			Game.switchScene(InterlevelScene.class);
			return true;
		}
	}

	// Legacy marker API retained for older callers/saves; the player route now parks a soldier.
	static boolean plantSoulAnchor(SoulOrb orb, Hero hero) {
		return orb.plantSoulAnchor(Dungeon.depth, Dungeon.branch, hero.pos);
	}

	/** Read-only validation used by diagnostics. A deferred cross-floor commit happens only in SoulExchange. */
	public static AnchorExchange resolveAnchorExchange(SoulOrb orb, ClassArmor armor, Hero hero, float cost) {
		if (armor.charge < cost) return AnchorExchange.REFUSED_CHARGE;
		boolean sameFloor = orb.soulAnchorDepth() == Dungeon.depth && orb.soulAnchorBranch() == Dungeon.branch;
		if (!orb.hasSoulAnchor() || !sameFloor && !Dungeon.interfloorTeleportAllowed()) return AnchorExchange.REFUSED_BLOCKED;
		if (sameFloor && (hero.pos == orb.soulAnchorPos()
				|| ExchangeLanding.resolve(Dungeon.level, hero, orb.soulAnchorPos()) < 0))
			return AnchorExchange.REFUSED_BLOCKED;
		return sameFloor ? AnchorExchange.SAME_FLOOR : AnchorExchange.CROSS_FLOOR;
	}

	private static void refreshFieldOfView( Mob soldier ) {
		if (soldier.fieldOfView == null || soldier.fieldOfView.length != Dungeon.level.length()) {
			soldier.fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView(soldier, soldier.fieldOfView);
	}

	private static Mob ownedSoldierAt( Hero hero, int target ) {
		for (Mob soldier : SoulOrb.activeOwnedSoldiers(hero)) {
			if (soldier.pos == target) {
				return soldier;
			}
		}
		return null;
	}

	private static boolean canOccupy( Char ch, int cell ) {
		return cell >= 0 && cell < Dungeon.level.length()
				&& (Dungeon.level.passable[cell] || (ch.flying && Dungeon.level.avoid[cell]))
				&& (!Char.hasProp(ch, Char.Property.LARGE) || Dungeon.level.openSpace[cell]);
	}

	private static boolean occupiedOnlyBy( int cell, Char participant ) {
		for (Mob mob : Dungeon.level.mobs) if (mob.pos == cell && mob != participant) return false;
		for (Char ch : Actor.chars()) {
			if (ch.pos == cell && ch != participant) {
				return false;
			}
		}
		return true;
	}

	private static void appearAtCurrentPosition( Char ch ) {
		// Real actors have scene-attached sprites. The fallback keeps headless callers safe.
		if (ch.sprite != null && ch.sprite.parent != null) {
			ch.sprite.interruptMotion();
			ch.sprite.place(ch.pos);
			ScrollOfTeleportation.appearVFX(ch);
		} else {
			Dungeon.level.occupyCell(ch);
		}
	}

	@Override
	public int icon() {
		return HeroIcon.SOUL_EXCHANGE;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.EXTENDED_BOND, Talent.LEAP_COVER,
				Talent.SWIFT_REORGANIZATION, Talent.HEROIC_ENERGY};
	}
}
