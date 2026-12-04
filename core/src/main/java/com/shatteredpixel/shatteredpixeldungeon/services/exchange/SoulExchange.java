/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.services.exchange;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.soulcaster.BondLeap;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulImprint;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.services.ads.AdCheckpoint;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;
import java.io.IOException;

/** One-shot capability captured when the management window opens. */
public final class SoulExchange {
    public final Hero hero;
    public final SoulOrb orb;
    public final ClassArmor armor;
    public final BondLeap ability;
    public final Level source;
    public final int slot, sourceDepth, sourceBranch, sourcePos, destDepth, destBranch, destPos;
    public final float cost;
    private final SoulImprint parked;
    private final int parkedActorId;
    private boolean consumed, queued, executed;
    private final long anchorRevision;
    public SoulExchange(SoulOrb orb, ClassArmor armor, Hero hero, BondLeap ability) {
        this(orb, armor, hero, ability, orb.parkedImprint());
    }
    public SoulExchange(SoulOrb orb, ClassArmor armor, Hero hero, BondLeap ability, SoulImprint target) {
        this.hero = hero; this.orb = orb; this.armor = armor; this.ability = ability;
        source = Dungeon.level; slot = GamesInProgress.curSlot;
        sourceDepth = Dungeon.depth; sourceBranch = Dungeon.branch; sourcePos = hero.pos;
        parked = target; parkedActorId = target == null ? 0 : target.actorId();
        destDepth = target == null ? orb.legacyAnchorDepth() : target.parkedDepth();
        destBranch = target == null ? orb.legacyAnchorBranch() : target.parkedBranch();
        destPos = target == null ? orb.legacyAnchorPos() : target.parkedPos();
        anchorRevision = orb.soulAnchorRevision(); cost = ability.chargeUse(hero);
    }
    public boolean sameFloor() { return sourceDepth == destDepth && sourceBranch == destBranch; }
    public boolean valid() {
        return !consumed && hero == Dungeon.hero && Dungeon.level == source
                && slot == GamesInProgress.curSlot && sourceDepth == Dungeon.depth && sourceBranch == Dungeon.branch
                && hero.pos == sourcePos && hero.isAlive() && hero.armorAbility == ability
                && hero.belongings.armor() == armor && SoulOrb.ownedAnchorOrb(hero) == orb && orb.isEquipped(hero)
                && orb.soulAnchorRevision() == anchorRevision
                && (parked == null ? orb.hasLegacySoulAnchor()
                    && orb.legacyAnchorDepth() == destDepth && orb.legacyAnchorBranch() == destBranch && orb.legacyAnchorPos() == destPos
                    : orb.ownsParked(parked) && parked.actorId() == parkedActorId && parked.parkedDepth() == destDepth && parked.parkedBranch() == destBranch && parked.parkedPos() == destPos)
                && Float.compare(cost, ability.chargeUse(hero)) == 0;
    }
    public enum Check { READY, FLOOR_BLOCKED, NO_LANDING }
    public Check queue() {
        if (queued || sameFloor() || !permitted()) return Check.NO_LANDING;
        if (!sourceAllowsStation()) return Check.FLOOR_BLOCKED;
        try {
            Check check = checkDestination(readDestination());
            queued = check == Check.READY;
            return check;
        } catch (IOException | RuntimeException failure) { return Check.NO_LANDING; }
    }
    public boolean clear() {
        if (queued) return false;
        if (!valid() || armor.charge < 5f) return false;
        consumed = true;
        armor.charge -= 5f; armor.updateQuickslot();
        return orb.releaseExchangePoint(parked);
    }
    public boolean sourceAllowsStation() {
        return parked == null || StationRules.allowed(source, sourceDepth, sourceBranch);
    }
    private boolean permitted() {
        return valid() && armor.charge >= cost && (sameFloor() || Dungeon.interfloorTeleportAllowed());
    }
    private Bundle readDestination() throws IOException {
        return FileUtils.bundleFromFile(GamesInProgress.depthFile(slot, destDepth, destBranch));
    }
    private Check checkDestination(Bundle floor) {
        Bundle level = floor.getBundle("level");
        if (level.isNull() || !level.contains("__className")) return Check.NO_LANDING;
        if (parked != null && !StationRules.allowed(level.getString("__className"), destDepth, destBranch)) {
            return Check.FLOOR_BLOCKED;
        }
        return ExchangeLanding.resolve(floor, hero, destPos) < 0 ? Check.NO_LANDING : Check.READY;
    }
    public boolean exchangeSameFloor() {
        if (!sameFloor() || !permitted() || !sourceAllowsStation() || sourcePos == destPos) return false;
        int landing = ExchangeLanding.resolve(source, hero, destPos);
        if (landing < 0 || !permitted()) return false;
        consumed = true;
        armor.charge -= cost; armor.updateQuickslot();
        orb.moveExchangePoint(parked, sourceDepth, sourceBranch, sourcePos);
        if (hero.sprite != null && hero.sprite.parent != null) ScrollOfTeleportation.appear(hero, landing);
        else hero.move(landing, false);
        applyExchangeEffects();
        hero.spendAndNext(Actor.TICK);
        Invisibility.dispel(); Dungeon.observe();
        com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.updateFog();
        if (hero.fieldOfView != null) hero.checkVisibleMobs();
        if (hero.sprite != null && hero.sprite.parent != null)
            com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator.updateState();
        return true;
    }
    /** Called only by the Exchange interlevel mode. Native RETURN never uses this path. */
    public boolean execute() throws IOException {
        if (executed) return false;
        executed = true;
        if (sameFloor() || !permitted() || !sourceAllowsStation()) return false;
        AdCheckpoint.recover(slot);
        ExchangeCheckpoint.recover(slot);
        if (!permitted()) return false;
        Bundle destination;
        try {
            destination = readDestination();
            if (checkDestination(destination) != Check.READY) return false;
        } catch (IOException | RuntimeException invalidDestination) { return false; }
        // Commit a current rollback baseline before deserializing any destination actors.
        Actor.fixTime();
        Dungeon.exchangeSequence++;
        try {
            ExchangeCheckpoint.save(slot, Dungeon.gameBundle(), Dungeon.levelBundle(), sourceDepth, sourceBranch,
                    destination, destDepth, destBranch);
        } catch (IOException failure) {
            // No live graph has changed. Finish a durable baseline receipt before refusing.
            try { ExchangeCheckpoint.recover(slot); }
            catch (IOException recoveryFailure) { Dungeon.exchangeInProgress = true; throw recoveryFailure; }
            return false;
        }
        Dungeon.exchangeInProgress = true;
        java.util.List<com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell> sourceTargets =
                new java.util.ArrayList<>(com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell.cells.valueList());
        boolean sourceMutated = false;
        boolean safeToResume = true;
        try {
            Actor.clear(); Dungeon.level = null;
            Level target = (Level)destination.get("level");
            int landing = ExchangeLanding.resolve(target, hero, destPos);
            java.util.List<com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell> destinationTargets =
                    new java.util.ArrayList<>(com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell.cells.valueList());
            // Destination restoration touches global actor maps. Reinstall the actual source before
            // validating the exact deferred capability and running normal transition cleanup.
            setTargets(sourceTargets);
            Actor.clear(); Dungeon.level = source;
            com.watabou.utils.PathFinder.setMapSize(source.width(), source.height());
            Actor.init();
            if (landing < 0 || !permitted() || !sourceAllowsStation()
                    || parked != null && !StationRules.allowed(target, destDepth, destBranch)
                    || !Mob.alliesFitForExchange(source, target, sourcePos, landing)) return false;
            sourceMutated = true;
            Level.beforeTransition();
            Invisibility.dispel();
            Mob.holdAllies(source);
            if (!permitted()) throw new IOException("Exchange ownership changed during cleanup");
            Bundle departedFloor = Dungeon.levelBundle();
            consumed = true;
            armor.charge -= cost; armor.updateQuickslot();
            orb.moveExchangePoint(parked, sourceDepth, sourceBranch, sourcePos);
            Actor.clear(); Dungeon.depth = destDepth; Dungeon.branch = destBranch;
            // Check again immediately before native ally restoration/switchLevel. Source hero index
            // does not occupy a cell on this different map.
            if (ExchangeLanding.resolve(target, hero, destPos) != landing)
                throw new IOException("Exchange destination changed");
            setTargets(destinationTargets);
            Dungeon.switchLevelForExchange(target, landing);
            applyExchangeEffects();
            hero.spend(Actor.TICK);
            hero.busy();
            for (Mob mob : target.mobs) if (mob.pos == hero.pos)
                throw new IOException("Exchange arrival occupied after ally restoration");
            if (Dungeon.hero != hero || GamesInProgress.curSlot != slot || Dungeon.level != target
                    || hero.belongings.armor() != armor || SoulOrb.ownedAnchorOrb(hero) != orb)
                throw new IOException("Exchange arrival identity changed");
            Dungeon.exchangeSequence++;
            ExchangeCheckpoint.save(slot, Dungeon.gameBundle(), departedFloor, sourceDepth, sourceBranch,
                    Dungeon.levelBundle(), destDepth, destBranch);
            GamesInProgress.set(slot);
            return true;
        } catch (IOException | RuntimeException failure) {
            if (sourceMutated) {
                // A durable post-image receipt wins. Otherwise the preflight baseline wins.
                // Never resume a mixed graph after a failed canonical write.
                safeToResume = false;
                ExchangeCheckpoint.recover(slot);
                restoreCanonical();
                safeToResume = true;
                return Dungeon.depth == destDepth && Dungeon.branch == destBranch;
            }
            return false;
        } finally {
            if (!sourceMutated) {
                setTargets(sourceTargets);
                Dungeon.depth = sourceDepth; Dungeon.branch = sourceBranch; Dungeon.level = source;
                com.watabou.utils.PathFinder.setMapSize(source.width(), source.height());
                Actor.clear(); Actor.init(); source.addRespawner();
            }
            Dungeon.exchangeInProgress = !safeToResume;
        }
    }
    private void applyExchangeEffects() {
        int cover = hero.pointsInTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.LEAP_COVER);
        int swift = hero.pointsInTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.SWIFT_REORGANIZATION);
        if (cover > 0) com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(hero,
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier.class).setShield(4 * cover);
        if (swift > 0) com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(hero,
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class, swift);
        // Parked conditions remain frozen; only the hero receives new combat effects.
    }
    private static void setTargets(java.util.List<com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell> cells) {
        com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell.cells.clear();
        for (com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell cell : cells)
            com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell.cells.put(cell.pos, cell);
    }
    private void restoreCanonical() throws IOException {
        Mob.clearHeldAllies();
        Dungeon.loadGame(slot);
        Level restored = Dungeon.loadLevel(slot);
        Dungeon.switchLevelForExchange(restored, Dungeon.hero.pos);
    }
}
