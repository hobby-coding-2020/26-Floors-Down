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

package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.services.ads.StartingSupplies;
import com.shatteredpixel.shatteredpixeldungeon.services.ads.RewardedRevival;
import com.shatteredpixel.shatteredpixeldungeon.services.ads.AdFormPause;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.SparseArray;

import java.util.HashSet;

public abstract class Actor implements Bundlable {
	
	public static final float TICK	= 1f;

	private float time;

	private int id = 0;

	//default priority values for general actor categories
	//note that some specific actors pick more specific values
	//e.g. a buff acting before all normal buffs might have priority BUFF_PRIO + 1
	protected static final int VFX_PRIO    = 100;   //visual effects take priority
	protected static final int HERO_PRIO   = 0;     //positive is before hero, negative after
	protected static final int BLOB_PRIO   = -10;   //blobs act after hero, before mobs
	protected static final int MOB_PRIO    = -20;   //mobs act between buffs and blobs
	protected static final int BUFF_PRIO   = -30;   //buffs act last in a turn
	private static final int   DEFAULT     = -100;  //if no priority is given, act after all else

	//used to determine what order actors act in if their time is equal. Higher values act earlier.
	protected int actPriority = DEFAULT;

	public int actPriority(){
		return actPriority;
	}

	protected abstract boolean act();

	//Always spends exactly the specified amount of time, regardless of time-influencing factors
	protected void spendConstant( float time ){
		this.time += time;
		//if time is very close to a whole number, round to a whole number to fix errors
		float ex = Math.abs(this.time % 1f);
		if (ex < .001f){
			this.time = Math.round(this.time);
		}
	}

	//sends time, but the amount can be influenced
	protected void spend( float time ) {
		spendConstant( time );
	}

	public void spendToWhole(){
		time = (float)Math.ceil(time);
	}
	
	protected void postpone( float time ) {
		if (this.time < now + time) {
			this.time = now + time;
			//if time is very close to a whole number, round to a whole number to fix errors
			float ex = Math.abs(this.time % 1f);
			if (ex < .001f){
				this.time = Math.round(this.time);
			}
		}
	}
	
	public float cooldown() {
		return time - now;
	}

	public void clearTime() {
		spendConstant(-Actor.now());
		if (this instanceof Char){
			for (Buff b : ((Char) this).buffs()){
				b.spendConstant(-Actor.now());
			}
		}
	}

	public void timeToNow() {
		time = now;
	}

	//used when now is being cleared as a part of static fixTime()
	public void fixTime(float decrement){
		time -= decrement;
	}
	
	protected void diactivate() {
		time = Float.MAX_VALUE;
	}
	
	protected void onAdd() {}
	
	protected void onRemove() {}

	private static final String TIME    = "time";
	private static final String ID      = "id";

	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( TIME, time );
		bundle.put( ID, id );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		time = bundle.getFloat( TIME );
		int incomingID = bundle.getInt( ID );
		if (Actor.findById(incomingID) == null){
			id = incomingID;
		} else {
			id = nextID++;
		}
	}

	public int id() {
		if (id > 0) {
			return id;
		} else {
			return (id = nextID++);
		}
	}

	// **********************
	// *** Static members ***
	// **********************
	
	private static HashSet<Actor> all = new HashSet<>();
	private static HashSet<Char> chars = new HashSet<>();
	private static volatile Actor current;
	// Unlike current, this is false when a ready hero retains ownership while waiting for input.
	private static boolean actionInFlight;

	public static synchronized boolean atAdFormBoundary() {
		// act() may yield to an attack/operate animation whose completion spends time or deals damage.
		// A ready hero is the one legitimate owner which waits for input instead of a completion callback.
		return !actionInFlight && (current == null || current == Dungeon.hero && Dungeon.hero.ready
				&& Dungeon.hero.curAction == null && !Dungeon.hero.resting);
	}

	private static SparseArray<Actor> ids = new SparseArray<>();
	private static int nextID = 1;

	private static float now = 0;
	
	public static float now(){
		return now;
	}
	
	public static synchronized void clear() {
		
		now = 0;

		all.clear();
		chars.clear();

		ids.clear();
	}

	public static synchronized void fixTime() {
		
		if (all.isEmpty()) return;
		
		float min = Float.MAX_VALUE;
		for (Actor a : all) {
			if (a.time < min) {
				min = a.time;
			}
		}

		//Only pull everything back by whole numbers
		//So that turns always align with a whole number
		min = (int)min;
		for (Actor a : all) {
			a.fixTime(min);
		}
		TargetedCell.fixTime(min);

		if (Dungeon.hero != null && all.contains( Dungeon.hero )) {
			Statistics.duration += min;
		}
		now -= min;
	}
	
	public static void init() {
		
		add( Dungeon.hero );
		
		for (Mob mob : Dungeon.level.mobs) {
			add( mob );
		}

		//mobs need to remember their targets after every actor is added
		for (Mob mob : Dungeon.level.mobs) {
			mob.restoreEnemy();
		}
		
		for (Blob blob : Dungeon.level.blobs.values()) {
			add( blob );
		}
		
		current = null;
	}

	private static final String NEXTID = "nextid";

	public static void storeNextID( Bundle bundle){
		bundle.put( NEXTID, nextID );
	}

	public static void restoreNextID( Bundle bundle){
		nextID = bundle.getInt( NEXTID );
	}

	public static void resetNextID(){
		nextID = 1;
	}

	/*protected*/public void next() {
		if (current == this) {
			current = null;
		}
	}

	//used to cancel a prior next call to ensure that acting does not progress while something is happening
	//(which we'll then call next() again at the end of)
	//Currently this is only used to solve a weird interaction between fury and time freeze
	//because fury spends time at the start of the hit chain instead of at the end.
	public void cancelNext(){
		if (current == null){
			current = this;
		}
	}

	public static boolean processing(){
		return current != null;
	}

	public static int curActorPriority() {
		return current != null ? current.actPriority() : HERO_PRIO;
	}
	
	public static boolean keepActorThreadAlive = true;
	
	public static void process() {
		
		boolean doNext;
		boolean interrupted = false;

		do {
			
			Actor acting = null;
			boolean completed = false;
			synchronized (Actor.class) {
				// Preserve pending animation ownership even if this waiting thread is notified spuriously.
				if (!AdFormPause.blocksGameplay()) {
					current = null;
					if (!interrupted && !Game.switchingScene() && !Dungeon.exchangeInProgress
                            && !StartingSupplies.blocksGameplay() && !RewardedRevival.blocksGameplay()) {
						float earliest = Float.MAX_VALUE;
						for (Actor actor : all) {
							// Higher priorities act first when their times are equal.
							if (actor.time < earliest || actor.time == earliest
                                    && (current == null || actor.actPriority() > current.actPriority())) {
								earliest = actor.time;
								current = actor;
							}
						}
					}
					acting = current;
				}
				actionInFlight = acting != null;
			}

			try {
				if  (acting != null) {

					now = acting.time;

					if (acting instanceof Char && ((Char) acting).sprite != null) {
						// If it's character's turn to act, but its sprite
						// is moving, wait till the movement is over
						try {
							synchronized (((Char)acting).sprite) {
								if (((Char)acting).sprite.isMoving) {
									((Char) acting).sprite.wait();
								}
							}
						} catch (InterruptedException e) {
							interrupted = true;
						}
					}
				
					interrupted = interrupted || Thread.interrupted();
				
					if (interrupted){
						doNext = false;
						current = null;
					} else {
						doNext = completed = acting.act();
						if (doNext && (Dungeon.hero == null || !Dungeon.hero.isAlive())) {
							doNext = false;
							current = null;
						}
					}
				} else {
					doNext = false;
				}
			} finally {
				synchronized (Actor.class) {
					// A synchronous action need not call next(). Release it before acknowledging a
					// pause, even if the token is published after this action has returned.
					if (completed && current == acting) current = null;
					actionInFlight = false;
				}
			}

			if (!doNext){
				synchronized (Thread.currentThread()) {
					
					interrupted = interrupted || Thread.interrupted();
					
					if (interrupted){
						current = null;
						interrupted = false;
					}

					//signals to the gamescene that actor processing is finished for now
					Thread.currentThread().notify();
					
					try {
						Thread.currentThread().wait();
					} catch (InterruptedException e) {
						interrupted = true;
					}
				}
			}

		} while (keepActorThreadAlive);
	}
	
	public static void add( Actor actor ) {
		add( actor, now );
	}
	
	public static void addDelayed( Actor actor, float delay ) {
		add( actor, now + Math.max(delay, 0) );
	}
	
	private static synchronized void add( Actor actor, float time ) {
		
		if (all.contains( actor )) {
			return;
		}

		ids.put( actor.id(),  actor );

		all.add( actor );
		actor.time += time;
		actor.onAdd();
		
		if (actor instanceof Char) {
			Char ch = (Char)actor;
			chars.add( ch );
			for (Buff buff : ch.buffs()) {
				add(buff);
			}
		}
	}
	
	public static synchronized void remove( Actor actor ) {
		
		if (actor != null) {
			all.remove( actor );
			chars.remove( actor );
			actor.onRemove();

			//IDs are unique in normal play, but a malformed save can restore
			//several actors sharing one. Only clear this actor's own mapping,
			//never one which still points at a different actor.
			if (actor.id > 0 && ids.get( actor.id ) == actor) {
				ids.remove( actor.id );
			}
		}
	}

	//'freezes' a character in time for a specified amount of time
	//USE CAREFULLY! Manipulating time like this is useful for some gameplay effects but is tricky
	public static void delayChar( Char ch, float time ){
		ch.spendConstant(time);
		for (Buff b : ch.buffs()){
			b.spendConstant(time);
		}
	}
	
	public static synchronized Char findChar( int pos ) {
		for (Char ch : chars){
			if (ch.pos == pos)
				return ch;
		}
		return null;
	}

	public static synchronized Actor findById( int id ) {
		return ids.get( id );
	}

	/**
	 * Restores the ID lookup for an actor which is already scheduled. This is
	 * deliberately separate from add(), as adding the actor again would also
	 * alter its scheduled time. Refuses to bind an ID that is still shared by
	 * another scheduled actor.
	 */
	public static synchronized boolean rebindId( Actor actor ) {
		if (actor == null || actor.id <= 0 || !all.contains(actor)) {
			return false;
		}
		for (Actor other : all) {
			if (other != actor && other.id == actor.id) {
				return false;
			}
		}
		ids.put(actor.id, actor);
		return true;
	}

	/**
	 * Gives an unscheduled, unregistered actor a fresh ID when its restored ID is
	 * already claimed by a scheduled actor. This is an actor-thread-only repair
	 * seam for nested held actors restored separately from the current level; it
	 * changes only the held actor's ID and never registers or schedules it.
	 */
	public static synchronized boolean reidentifyUnscheduled(Actor actor) {
		return reidentifyUnscheduled(actor, false);
	}

	/** Held imprint duplicates also need distinct IDs when neither one is registered. */
	public static synchronized boolean reidentifyUnscheduled( Actor actor, boolean forceFresh ) {
		if (actor == null || actor.id <= 0 || all.contains(actor)
				|| ids.get(actor.id) == actor) {
			return false;
		}
		Actor claimant = ids.get(actor.id);
		if (claimant == null && !forceFresh) {
			return true;
		}
		if (claimant != null && !all.contains(claimant)) return false;

		int freshId = Math.max(1, nextID);
		while (ids.get(freshId) != null || isScheduledId(freshId)) {
			freshId++;
		}
		actor.id = freshId;
		nextID = freshId + 1;
		return true;
	}

	private static boolean isScheduledId( int id ) {
		for (Actor actor : all) {
			if (actor.id == id) return true;
		}
		return false;
	}

	/**
	 * Repairs the ID lookup for every scheduled actor which is no longer
	 * resolvable, e.g. after a malformed save restored several actors sharing
	 * one ID and the duplicates were discarded. A mapping which still points at
	 * a scheduled actor is left untouched, and rebindId()'s refusal to bind an
	 * ID which several scheduled actors still share continues to apply.
	 */
	public static synchronized void rebindOrphanedIds() {
		for (Actor actor : all) {
			if (actor.id > 0 && !isResolvable(actor.id)) {
				rebindId(actor);
			}
		}
	}

	private static boolean isResolvable( int id ) {
		Actor mapped = ids.get(id);
		return mapped != null && all.contains(mapped);
	}

	public static synchronized HashSet<Actor> all() {
		return new HashSet<>(all);
	}

	public static synchronized HashSet<Char> chars() { return new HashSet<>(chars); }
}
