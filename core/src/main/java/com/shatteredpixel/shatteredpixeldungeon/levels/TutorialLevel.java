/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Alchemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulBound;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulFusion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulFusionTraitState;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.soulcaster.BondLeap;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.soulcaster.SoulAuthority;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.soulcaster.SoulGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulcasterArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulFusionTrait;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MeatPie;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Pasty;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.Guidebook;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ToxicGasRoom.ToxicVent;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.entrance.EntranceRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BurningTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The same disposable course is used for first entry and title-menu practice. */
public class TutorialLevel extends SewerLevel {
    private static final int WIDTH = 11;
    private static int centre(int row) { return 5 + row * WIDTH; }

    private static final int FRONT_ROWS = 18, COMMANDER_HEIGHT = 79, FULL_HEIGHT = 100;
    // Rows relative to the healing room in each version of the kitchen wing.
    private static final int RATION_GATE_ROW = 3, KITCHEN_GATE_ROW = 8, KITCHEN_EXIT_ROW = 15;
    private static final int OLD_SEARCH_GATE = centre(FRONT_ROWS + 4);
    private static final int RAT_ROOM_TOP = 0, HEALING_ROOM_TOP = 6;
    private static final int BOOK_ROOM_LEFT = 6, BOOK_GATE = centre(3) + 1;
    private static final int ORDER_GATE = centre(57), BINDER_GATE = centre(60), COMMANDER_GATE = centre(68);
    private static final int SKELETON_CELL = centre(75) - 2;
    private static final int EXCHANGE_GATE = centre(77), GUARD_GATE = centre(84), AUTHORITY_GATE = centre(91);
    private static final int EXCHANGE_SCORPIO = centre(82), GUARD_SCORPIO = centre(86) + 1;
    private static final int EXCHANGE_FIRE = centre(80);
    private static final int OLD_AUTHORITY_TRAP = centre(95) + 2;
    private static final int[] BOMB_CORNERS = {-WIDTH - 1, -WIDTH + 1, WIDTH - 1, WIDTH + 1};
    private static final String CORNER_BOMBS = "tutorial_corner_bombs";
    private boolean cornerBombs = true;
    private int burningTrap = centre(96), scoutCell = burningTrap - WIDTH;
    // The practice scout can survive the starting dagger and take damage from ordinary bombs.
    private static final int PRACTICE_SCOUT_HP = 14;
    private static final int DEFEATED = -1;
    private static final String COMMANDER_SLIME = "tutorial_commander_slime";
    private static final int SUBCLASS_LEVEL = 30, CHAIN_RAT_HP = 2;
    private static final Route SHORT_ROUTE = new Route(0), FULL_ROUTE = new Route(FRONT_ROWS);
    private Route route = SHORT_ROUTE;

    /** The earlier course used the same survival rooms without the kitchen and subclass wings. */
    private static final class Route {
        final int book, secret, flameShelf, boards, frostShelf, fireWall, purityShelf, gasDoor, gas, ambushDoor;
        Route(int offset) {
            book = centre(offset == 0 ? 5 : offset + 3);
            secret = centre(8 + offset);
            flameShelf = centre(10 + offset);
            boards = centre(14 + offset);
            frostShelf = centre(17 + offset);
            fireWall = centre(21 + offset);
            purityShelf = centre(24 + offset);
            gasDoor = centre(27 + offset);
            gas = centre(30 + offset);
            ambushDoor = centre(37 + offset);
        }
    }

    // FINISH_SCOUT is the saved stage name for finishing the target after a successful pull.
    private enum Lesson {
        OPENING_BOOK, BOOK, SEARCH, INSPECT, FLAME, FROST, PURITY, LEAVE_GAS, CROSS_GAS, AMBUSH, SOUL,
        HEAL, TO_RATION, RATION, COOK, PIE, TO_BINDER, CHAIN, FINISH_SCOUT, TO_COMMANDER, SCORPIOS, ORDERS, FIGHT, DONE,
        TO_EXCHANGE, EXCHANGE, TO_GUARD, GUARD, TO_AUTHORITY, AUTHORITY, TRAP_SPRUNG,
        TURN_INTRO, OPENING_RAT, RATION_BOOK, TO_RAT_ROOM
    }
    private enum Ingredient {
        MEAT(MysteryMeat.class, -WIDTH-1), RATION(Food.class, -WIDTH), PASTY(Pasty.class, WIDTH);
        final Class<? extends Food> type;
        final int potOffset;
        Ingredient(Class<? extends Food> type, int potOffset) { this.type = type; this.potOffset = potOffset; }
    }
    // An older, one-room practice save has no course and finishes using its original rules.
    private Lesson lesson;
    private boolean guideDismissed, aimedThrow;
    private int practiceTarget;
    private volatile String hint;
    private volatile int marker = -1;

    public boolean hasCourse() { return lesson != null; }
    public String hint() { return hint; }
    public int marker() { return marker; }
    public boolean promptingSearch() { return "lesson_search".equals(hint); }
    public boolean promptingInspection() { return "lesson_inspect".equals(hint); }
    public boolean promptingWait() {
        String key = hint;
        return "lesson_wait_fire".equals(key) || "lesson_wait_frost".equals(key)
                || "lesson_wait_rat".equals(key) || "lesson_fight_enemies".equals(key)
                || "lesson_wait_bombs".equals(key);
    }
    public boolean promptingChain() { return "lesson_cast_chain".equals(hint); }
    public boolean promptingOrders() { return "lesson_order_one".equals(hint) || "lesson_order_two".equals(hint); }
    public String orderAimHint() { return promptingOrders() ? "lesson_aim_skeleton" : null; }
    public boolean guidePending() {
        return (lesson == null || lesson == Lesson.OPENING_BOOK || lesson == Lesson.BOOK || lesson == Lesson.RATION_BOOK)
                && !guideDismissed && !soulIntroAfterBook();
    }
    public void dismissGuide() { guideDismissed = true; }

    public boolean turnIntroPending() { return lesson == Lesson.TURN_INTRO; }

    public void dismissTurnIntro() {
        if (turnIntroPending() && this == soulIntroLevel()) {
            lesson = Lesson.OPENING_RAT;
            // Rat-first checkpoints already contain their opponent.
            if (practiceTarget == 0) {
                Rat rat = new Rat();
                rat.HP = rat.HT / 2;
                rat.pos = BOOK_GATE - 2;
                if (rat.pos == Dungeon.hero.pos) rat.pos--;
                rat.state = rat.HUNTING;
                practiceTarget = rat.id();
                GameScene.add(rat, Actor.TICK);
            }
            updateLesson();
        }
    }

    @Override public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put("tutorial_guide_dismissed", guideDismissed);
        if (lesson != null) {
            bundle.put("tutorial_lesson", lesson);
            bundle.put("tutorial_aimed_throw", aimedThrow);
            bundle.put("tutorial_practice_target", practiceTarget);
            bundle.put(CORNER_BOMBS, cornerBombs);
        }
    }

    @Override public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        route = height() >= COMMANDER_HEIGHT ? FULL_ROUTE : SHORT_ROUTE;
        guideDismissed = bundle.getBoolean("tutorial_guide_dismissed");
        // The previous BATTLE stage began as soon as the second scorpio was summoned.
        if ("BATTLE".equals(bundle.getString("tutorial_lesson"))) lesson = Lesson.ORDERS;
        else lesson = bundle.contains("tutorial_lesson") ? bundle.getEnum("tutorial_lesson", Lesson.class) : null;
        aimedThrow = bundle.getBoolean("tutorial_aimed_throw");
        practiceTarget = bundle.getInt("tutorial_practice_target");
        if (lesson == Lesson.FIGHT && practiceTarget == 0) lesson = Lesson.ORDERS;
        if (bundle.contains(COMMANDER_SLIME) && (lesson == Lesson.ORDERS || lesson == Lesson.FIGHT)) {
            restoreCommanderOrders(bundle.getInt(COMMANDER_SLIME));
        }
        // Keep the landing, bombs and pending blast together in earlier armor-room checkpoints.
        boolean easternTrap = traps.get(OLD_AUTHORITY_TRAP) instanceof BurningTrap;
        boolean bombsAlreadyPlaced = lesson == Lesson.TO_AUTHORITY || lesson == Lesson.AUTHORITY
                || lesson == Lesson.TRAP_SPRUNG || lesson == Lesson.DONE;
        cornerBombs = !easternTrap && (bundle.contains(CORNER_BOMBS)
                ? bundle.getBoolean(CORNER_BOMBS) : !bombsAlreadyPlaced);
        burningTrap = easternTrap ? OLD_AUTHORITY_TRAP : centre(96);
        scoutCell = burningTrap - WIDTH;
        if (!cornerBombs) scoutCell = easternTrap ? centre(95) - 2 : centre(92) - 2;
        if (traps.get(burningTrap) instanceof PracticeStormTrap) {
            Trap trap = new BurningTrap().set(burningTrap);
            trap.visible = true;
            traps.put(burningTrap, trap);
            Level.set(burningTrap, Terrain.TRAP, this);
        }
        if (lesson == Lesson.CHAIN || lesson == Lesson.FINISH_SCOUT) {
            restoreChainRat();
        } else if (lesson == Lesson.AUTHORITY || lesson == Lesson.TRAP_SPRUNG) {
            Mob target = practiceMob(practiceTarget);
            if (target instanceof Guard) {
                Gnoll scout = new Gnoll();
                scout.HT = PRACTICE_SCOUT_HP;
                restoreTargetAs(target, scout);
                scout.state = scout.PASSIVE;
            }
        }
    }

    private void restoreCommanderOrders(int slimeId) {
        // The floor is not registered with Actor yet. Only discard the former lesson opponent.
        Mob slime = practiceMob(slimeId);
        if (slime instanceof Slime) mobs.remove(slime);
        for (Mob mob : mobs) {
            if (!(mob instanceof Scorpio)) continue;
            SoulBound order = mob.buff(SoulBound.class);
            if (order == null) continue;
            if (lesson == Lesson.FIGHT && practiceTarget > 0) {
                order.focusTarget(practiceTarget);
            } else if (slimeId > 0 && order.focusTargetId() == slimeId) {
                order.followHero();
            }
        }
    }

    private void restoreChainRat() {
        Mob target = practiceMob(practiceTarget);
        if (target == null) return;
        if (target.getClass() == Gnoll.class || target.getClass() == Skeleton.class) {
            Rat rat = new Rat();
            restoreTargetAs(target, rat);
            target = rat;
        }
        if (target.getClass() == Rat.class) target.HP = Math.min(target.HP, CHAIN_RAT_HP);
    }

    // Change species before Actor.init registers the floor. Keep the actor ID, tile, effects and turn time.
    private void restoreTargetAs(Mob target, Mob replacement) {
        Bundle saved = new Bundle();
        target.storeInBundle(saved);
        int maxHP = replacement.HT, maxLevel = replacement.maxLvl;
        replacement.restoreFromBundle(saved);
        replacement.HT = maxHP;
        replacement.HP = Math.min(replacement.HP, maxHP);
        replacement.maxLvl = maxLevel;
        mobs.remove(target);
        mobs.add(replacement);
        practiceTarget = replacement.id();
    }

    @Override protected boolean build() {
        route = FULL_ROUTE;
        setSize(WIDTH, FULL_HEIGHT);
        Arrays.fill(map, Terrain.WALL);
        // The guidebook room opens west into the rat room, then south to the chest.
        roomEntrance = new EntranceRoom();
        roomEntrance.set(BOOK_ROOM_LEFT, RAT_ROOM_TOP, WIDTH - 1, HEALING_ROOM_TOP);
        Painter.fill(this, roomEntrance, 1, Terrain.EMPTY);
        Painter.fill(this, 1, RAT_ROOM_TOP + 1, BOOK_ROOM_LEFT - 1, roomEntrance.height() - 2, Terrain.EMPTY);
        map[BOOK_GATE] = map[centre(HEALING_ROOM_TOP)] = Terrain.LOCKED_DOOR;
        Painter.fill(this, 3, openingRow(-1), 5, 4, Terrain.EMPTY);
        Painter.fill(this, 3, openingRow(4), 5, 4, Terrain.EMPTY_SP);
        Painter.fill(this, 2, openingRow(9), 7, 6, Terrain.EMPTY);
        Painter.fill(this, 5, openingRow(KITCHEN_EXIT_ROW + 1), 1, 2, Terrain.EMPTY);
        Painter.fill(this, 2, 61, 7, 7, Terrain.EMPTY_SP);
        Painter.fill(this, 2, 69, 7, 8, Terrain.EMPTY);
        Painter.fill(this, 2, 78, 7, 6, Terrain.EMPTY_SP);
        Painter.fill(this, 2, 85, 7, 6, Terrain.EMPTY);
        Painter.fill(this, 2, 92, 7, 6, Terrain.EMPTY_SP);
        map[EXCHANGE_GATE] = map[GUARD_GATE] = map[AUTHORITY_GATE] = Terrain.LOCKED_DOOR;
        map[burningTrap] = Terrain.TRAP;
        setTrap(new BurningTrap().reveal(), burningTrap);
        map[openingCell(RATION_GATE_ROW)] = map[openingCell(KITCHEN_GATE_ROW)] = map[openingCell(KITCHEN_EXIT_ROW)] = Terrain.LOCKED_DOOR;
        map[BINDER_GATE] = map[COMMANDER_GATE] = Terrain.LOCKED_DOOR;
        // Each threshold is one tile wide. The shelves are far enough away for a safe throw.
        Painter.fill(this, 3, FRONT_ROWS + 9, 5, 5, Terrain.EMPTY);
        Painter.fill(this, 2, FRONT_ROWS + 15, 7, 6, Terrain.EMPTY_SP);
        Painter.fill(this, 3, FRONT_ROWS + 22, 5, 5, Terrain.EMPTY);
        Painter.fill(this, 3, FRONT_ROWS + 28, 5, 4, Terrain.EMPTY_SP);
        Painter.fill(this, 3, FRONT_ROWS + 33, 5, 3, Terrain.EMPTY);
        Painter.fill(this, 3, FRONT_ROWS + 39, 5, 3, Terrain.EMPTY);
        map[centre(FRONT_ROWS + 11)-1] = map[centre(FRONT_ROWS + 11)+1] = Terrain.WATER;
        map[potCell()] = Terrain.ALCHEMY;
        Blob.seed(potCell(), 1, Alchemy.class, this);
        map[route.secret] = Terrain.SECRET_DOOR;
        map[route.boards] = Terrain.BARRICADE;
        map[route.fireWall] = Terrain.EMPTY_SP;
        map[route.gasDoor] = map[centre(FRONT_ROWS + 32)] = map[route.ambushDoor] = Terrain.DOOR;
        map[route.ambushDoor-WIDTH] = map[route.ambushDoor+WIDTH] = Terrain.EMPTY;
        // Leave room to pass the newly summoned rat on either side of the doorway.
        Painter.fill(this, 4, 56, 3, 1, Terrain.EMPTY);
        Painter.fill(this, 3, 57, 5, 1, Terrain.WALL);
        map[ORDER_GATE] = Terrain.LOCKED_DOOR;
        map[route.flameShelf] = map[route.frostShelf] = map[route.purityShelf] = Terrain.PEDESTAL;
        map[route.gas] = Terrain.INACTIVE_TRAP;
        setTrap(new ToxicVent().reveal(), route.gas);
        Blob.seed(route.fireWall, 1, EternalFire.class, this);

        map[centre(FRONT_ROWS + 32)] = Terrain.LOCKED_DOOR;
        rooms = new ArrayList<>();
        rooms.add(roomEntrance);
        roomExit = null;
        itemsToSpawn.clear();
        lesson = Lesson.OPENING_BOOK;
        beginSoulIntro();
        return true;
    }

    @Override protected void createMobs() { }
    @Override protected void createItems() {
        Document.ADVENTURERS_GUIDE.deletePage(Document.GUIDE_INTRO);
        drop(new PotionOfHealing().identify(), openingCell(1)).type = Heap.Type.CHEST;
        int book = entrance() + WIDTH;
        drop(new Guidebook(), book);
        soulIntroBookCell(book);
    }

    private boolean hasRatRoom() { return route == FULL_ROUTE && roomEntrance.top == RAT_ROOM_TOP; }
    private int openingRow(int fromHealingRoom) {
        return (hasRatRoom() ? HEALING_ROOM_TOP : roomEntrance.top) + 2 + fromHealingRoom;
    }
    private int openingCell(int fromHealingRoom) { return centre(openingRow(fromHealingRoom)); }
    private int potCell() { return openingCell(12) + 2; }
    private boolean inRationRoom(int cell) { return inRoom(cell, openingRow(4), openingRow(7)); }
    private boolean hasShortKitchenPassage() {
        return hasRatRoom() || route == FULL_ROUTE && roomEntrance.top == HEALING_ROOM_TOP;
    }

    @Override public int entrance() {
        if (route == FULL_ROUTE) return (roomEntrance.left + roomEntrance.right) / 2 + (roomEntrance.top + 2) * WIDTH;
        return hasCourse() ? centre(3) : centre(7);
    }
    @Override public Actor addRespawner() { return null; }
    @Override public boolean spawnMob(int distanceLimit) { return false; }

    @Override public void continueSoulIntro() {
        if (!hasCourse()) {
            super.continueSoulIntro();
        } else if (this == soulIntroLevel()) {
            if (lesson == Lesson.OPENING_BOOK && hasRatRoom()) {
                lesson = Lesson.TO_RAT_ROOM;
                openGate(BOOK_GATE);
            } else if (lesson == Lesson.OPENING_BOOK) {
                lesson = Lesson.HEAL;
                Hero hero = Dungeon.hero;
                hero.HP = Math.min(hero.HP, Math.max(1, hero.HT / 2));
                new PotionOfHealing().identify().collect(hero.belongings.backpack);
            } else if (lesson == Lesson.RATION_BOOK) {
                lesson = Lesson.TO_RATION;
            } else if (lesson == Lesson.BOOK) {
                beginSearchLesson();
            }
            updateLesson();
        }
    }

    private void beginSearchLesson() {
        lesson = Lesson.SEARCH;
        if (route == FULL_ROUTE && !hasShortKitchenPassage()) openGate(OLD_SEARCH_GATE);
    }

    @Override public void showSoulIntroHint() {
        if (!hasCourse()) super.showSoulIntroHint();
        else if (lesson == Lesson.SOUL) guideSoul(Dungeon.hero);
    }

    public boolean requiresActiveSearch(int cell) {
        return hasCourse() && cell == route.secret;
    }

    public boolean hasPracticePot() { return route == FULL_ROUTE; }

    public boolean canOpenPracticePot(Hero hero) {
        return !hasPracticePot() || (teachingCooking() && nextPieIngredient(hero.belongings) == null);
    }

    public boolean acceptsPieIngredient(Item item, Iterable<Item> inputs) {
        if (!teachingCooking() || item == null || item.quantity() <= 0) return false;
        for (Ingredient ingredient : Ingredient.values()) {
            if (item.getClass() == ingredient.type) return !hasExact(inputs, ingredient.type);
        }
        return false;
    }

    public ArrayList<Recipe> practiceRecipes(ArrayList<Item> inputs) {
        ArrayList<Recipe> recipes = new ArrayList<>();
        if (!teachingCooking() || inputs.size() != 3 || nextPieIngredient(inputs) != null) return recipes;
        for (Item item : inputs) if (item.quantity() != 1) return recipes;
        recipes.add(new MeatPie.Recipe());
        return recipes;
    }

    public boolean teachingCooking() { return lesson == Lesson.COOK; }
    public boolean pieReady() { return lesson == Lesson.PIE; }

    public Class<? extends Item> guidedBagItem() {
        if (promptingOrders()) return SoulOrb.class;
        if (marker >= 0) return null;
        if (lesson == Lesson.HEAL) return PotionOfHealing.class;
        if (lesson == Lesson.RATION) return Food.class;
        if (lesson == Lesson.PIE) return MeatPie.class;
        return null;
    }

    public String inventoryHint() {
        String key = hint;
        if (key == null) return null;
        if (guidedBagItem() != null) return key;
        switch (key) {
            case "lesson_throw_flame":
            case "lesson_throw_frost":
            case "lesson_drink":
            case "tutorial_soul_direct":
            case "lesson_fuse_guard":
            case "lesson_summon_first":
            case "lesson_summon_second":
                return key;
            default:
                return null;
        }
    }

    public static Class<? extends Food> nextPieIngredient(Iterable<Item> inputs) {
        for (Ingredient ingredient : Ingredient.values()) {
            if (!hasExact(inputs, ingredient.type)) return ingredient.type;
        }
        return null;
    }

    public void cookedPie() {
        if (lesson == Lesson.COOK) lesson = Lesson.PIE;
    }

    public void ate(Food food) {
        if (lesson == Lesson.RATION && food.getClass() == Food.class && inRationRoom(Dungeon.hero.pos)) {
            lesson = Lesson.COOK;
            openGate(openingCell(KITCHEN_GATE_ROW));
        } else if (lesson == Lesson.PIE && food instanceof MeatPie) {
            openGate(openingCell(KITCHEN_EXIT_ROW));
            if (guideDismissed) {
                beginSearchLesson();
            } else {
                // Earlier courses introduce the guidebook after cooking.
                lesson = Lesson.BOOK;
                drop(new Guidebook(), route.book);
            }
        } else return;
        updateLesson();
    }

    public void examined(int cell) {
        if (lesson == Lesson.INSPECT && cell == route.boards) {
            lesson = Lesson.FLAME;
            updateLesson();
        }
    }

    public static boolean blocksItemAction(Item item, String action) {
        if (!Potion.AC_DRINK.equals(action)) return false;
        TutorialLevel level = (TutorialLevel) soulIntroLevel();
        return level != null && ((level.lesson == Lesson.FLAME && item instanceof PotionOfLiquidFlame)
                || (level.lesson == Lesson.FROST && item instanceof PotionOfFrost));
    }

    public void potionThrown(Potion potion, int impact) {
        if ((lesson == Lesson.FLAME && potion instanceof PotionOfLiquidFlame && distance(impact, route.boards) <= 1)
                || (lesson == Lesson.FROST && potion instanceof PotionOfFrost && distance(impact, route.fireWall) <= 1)) {
            aimedThrow = true;
        }
    }

    public void drank(Potion potion) {
        if (lesson == Lesson.HEAL && potion.getClass() == PotionOfHealing.class) {
            openGate(openingCell(RATION_GATE_ROW));
            // Only the earlier rat-first course still has an unread book in the ration room.
            lesson = hasRatRoom() && !guideDismissed ? Lesson.RATION_BOOK : Lesson.TO_RATION;
            if (lesson == Lesson.RATION_BOOK) GameScene.showIntroGuide();
        } else if (lesson == Lesson.PURITY && potion instanceof PotionOfPurity) {
            lesson = insideGasRoom(Dungeon.hero.pos) ? Lesson.LEAVE_GAS : Lesson.CROSS_GAS;
        } else return;
        updateLesson();
    }

    public void surprised(Mob mob, Char attacker) {
        if (lesson == Lesson.AMBUSH && mob == soulIntroRat() && mob.pos == route.ambushDoor
                && attacker == Dungeon.hero && adjacent(mob.pos, attacker.pos)
                && !(Dungeon.hero.belongings.attackingWeapon() instanceof MissileWeapon)) {
            lesson = Lesson.SOUL;
        }
    }

    @Override public void recordSoulIntroDeath(Mob mob, SoulRemnant remnant) {
        if ((lesson == Lesson.OPENING_RAT && mob.id() == practiceTarget)
                || (lesson == Lesson.AMBUSH && mob == soulIntroRat())) {
            removeSoulRemnant(remnant.cell());
        } else {
            super.recordSoulIntroDeath(mob, remnant);
        }
    }

    /** Runs on hero turns, after visibility is up to date. No timers advance while reading. */
    public void updateLesson() {
        Hero hero = Dungeon.hero;
        if (lesson == null || this != soulIntroLevel() || !hero.isAlive()) return;
        if (lesson == Lesson.TO_RATION && inRationRoom(hero.pos)) {
            lesson = Lesson.RATION;
            Hunger hunger = Buff.affect(hero, Hunger.class);
            hunger.affectHunger(hunger.hunger() - Hunger.HUNGRY);
        }
        if (lesson == Lesson.SEARCH && map[route.secret] != Terrain.SECRET_DOOR) {
            lesson = Lesson.INSPECT;
            if (hasShortKitchenPassage() && map[route.secret] == Terrain.DOOR) Door.enter(route.secret);
        }
        if (lesson == Lesson.FLAME && aimedThrow && map[route.boards] != Terrain.BARRICADE) {
            lesson = Lesson.FROST;
            aimedThrow = false;
        }
        if (lesson == Lesson.FROST && aimedThrow && Blob.volumeAt(route.fireWall, EternalFire.class) == 0) {
            lesson = Lesson.PURITY;
            aimedThrow = false;
        }
        if ((lesson == Lesson.LEAVE_GAS || lesson == Lesson.CROSS_GAS)
                && hero.buff(BlobImmunity.class) == null) lesson = Lesson.PURITY;
        switch (lesson) {
            case TO_RAT_ROOM:
                if (hero.pos % WIDTH >= BOOK_ROOM_LEFT) {
                    cue("lesson_next_room", hero.pos == BOOK_GATE ? BOOK_GATE - 1 : BOOK_GATE);
                } else {
                    hero.interrupt();
                    lesson = Lesson.TURN_INTRO;
                    cue(null, -1);
                    GameScene.showTurnIntro(this);
                }
                break;
            case OPENING_RAT:
                Mob rat = practiceMob(practiceTarget);
                if (rat != null) cue("lesson_attack_rat", rat.pos);
                break;
            case TO_RATION:
                cue("lesson_next_room", openingCell(5));
                break;
            case HEAL:
            case RATION:
                if (lesson == Lesson.RATION && !inRationRoom(hero.pos)) {
                    cue("lesson_next_room", openingCell(5));
                    break;
                }
                Class<? extends Item> item = lesson == Lesson.HEAL ? PotionOfHealing.class : Food.class;
                int supply = supplyLocation(hero, item, openingCell(lesson == Lesson.HEAL ? 1 : 5));
                if (supply < 0) cue(lesson == Lesson.HEAL ? "lesson_heal" : "lesson_ration", -1);
                else if (heaps.get(supply).type == Heap.Type.CHEST) cue("lesson_open_chest", supply);
                else cue("lesson_get_supply", supply);
                break;
            case COOK:
                guideCooking(hero);
                break;
            case PIE:
                if (hasExact(hero.belongings, MeatPie.class)) cue("lesson_eat_pie", -1);
                else {
                    int pie = findOnFloor(MeatPie.class);
                    if (pie >= 0) cue("lesson_get_supply", pie);
                    else {
                        lesson = Lesson.COOK;
                        guideCooking(hero);
                    }
                }
                break;
            case OPENING_BOOK:
            case RATION_BOOK:
            case BOOK:
                int book = findOnFloor(Guidebook.class);
                if (book >= 0) cue("lesson_get_book", book);
                else cue(null, -1); // the native journal flashes after pickup
                break;
            case SEARCH:
                if (adjacent(hero.pos, route.secret)) cue("lesson_search", -1);
                else cue("lesson_wall", route.secret-WIDTH);
                break;
            case INSPECT:
                if (hero.pos / WIDTH < route.secret / WIDTH) cue("lesson_enter_door", route.secret);
                else cue("lesson_inspect", route.boards);
                break;
            case FLAME:
                if (hasBlobNear(route.boards, Fire.class)) {
                    cue("lesson_wait_fire", route.boards);
                } else {
                    // A bad throw can still spread fire to the boards. Rebuild them for the next try.
                    aimedThrow = false;
                    if (map[route.boards] != Terrain.BARRICADE && hero.pos != route.boards) {
                        Level.set(route.boards, Terrain.BARRICADE);
                        GameScene.updateMap(route.boards);
                        Dungeon.observe();
                    }
                    supply(hero, PotionOfLiquidFlame.class, route.flameShelf, route.boards, "lesson_throw_flame");
                }
                break;
            case FROST:
                if (hasBlobNear(route.fireWall, Freezing.class)) {
                    cue("lesson_wait_frost", route.fireWall);
                } else {
                    aimedThrow = false;
                    if (Blob.volumeAt(route.fireWall, EternalFire.class) == 0) {
                        GameScene.add(Blob.seed(route.fireWall, 1, EternalFire.class));
                    }
                    supply(hero, PotionOfFrost.class, route.frostShelf, route.fireWall, "lesson_throw_frost");
                }
                break;
            case PURITY:
            case LEAVE_GAS:
            case CROSS_GAS:
                if (Blob.volumeAt(route.gas, ToxicGas.class) < 8) {
                    GameScene.add(Blob.seed(route.gas, 24, ToxicGas.class));
                }
                if (lesson == Lesson.PURITY) {
                    supply(hero, PotionOfPurity.class, route.purityShelf, -1, "lesson_drink");
                } else if (lesson == Lesson.LEAVE_GAS) {
                    cue("lesson_step_out", route.gasDoor);
                } else {
                    cue("lesson_cross", route.gas);
                }
                break;
            case AMBUSH:
                guideAmbush(hero);
                break;
            case SOUL:
                guideSoul(hero);
                break;
            case TO_BINDER:
            case CHAIN:
            case FINISH_SCOUT:
            case TO_COMMANDER:
            case SCORPIOS:
            case ORDERS:
            case FIGHT:
                guideSubclass(hero);
                break;
            case TO_EXCHANGE:
            case EXCHANGE:
                guideArmor(hero, Lesson.EXCHANGE, EXCHANGE_GATE, "lesson_exchange_room");
                break;
            case TO_GUARD:
            case GUARD:
                guideArmor(hero, Lesson.GUARD, GUARD_GATE, "lesson_guard_room");
                break;
            case TO_AUTHORITY:
            case AUTHORITY:
                guideArmor(hero, Lesson.AUTHORITY, AUTHORITY_GATE, "lesson_authority_room");
                break;
            case TRAP_SPRUNG:
                if (bombsAroundTrap() == 0) {
                    lesson = Lesson.DONE;
                    cue(null, -1);
                    GameScene.finishSoulIntro(this, 1.2f);
                } else if (hasBlobNear(burningTrap, Fire.class)) {
                    cue("lesson_wait_bombs", -1);
                } else {
                    // The fire was put out before the bombs went off.
                    lesson = Lesson.AUTHORITY;
                    guideArmor(hero, Lesson.AUTHORITY, AUTHORITY_GATE, "lesson_authority_room");
                }
                break;
            case DONE:
                cue(null, -1);
                break;
        }
    }

    private boolean hasBlobNear(int cell, Class<? extends Blob> type) {
        for (int offset : PathFinder.NEIGHBOURS9) {
            if (Blob.volumeAt(cell + offset, type) > 0) return true;
        }
        return false;
    }

    @Override public void occupyCell(Char ch) {
        super.occupyCell(ch);
        if (ch != Dungeon.hero || ch.buff(BlobImmunity.class) == null) return;
        if (lesson == Lesson.LEAVE_GAS && !insideGasRoom(ch.pos)) {
            lesson = Lesson.CROSS_GAS;
        } else if (lesson == Lesson.CROSS_GAS && insideGasRoom(ch.pos) && Blob.volumeAt(ch.pos, ToxicGas.class) > 0) {
            lesson = Lesson.AMBUSH;
            if (route == FULL_ROUTE) openGate(centre(FRONT_ROWS + 32));
        }
    }

    private boolean insideGasRoom(int pos) { return pos / WIDTH >= route.gas / WIDTH - 2 && pos / WIDTH <= route.gas / WIDTH + 1; }

    private static boolean inRoom(int cell, int firstRow, int lastRow) {
        return cell / WIDTH >= firstRow && cell / WIDTH <= lastRow;
    }

    private void openGate(int cell) {
        if (map[cell] != Terrain.LOCKED_DOOR) return;
        Level.set(cell, Terrain.DOOR, this);
        GameScene.updateMap(cell);
        Dungeon.observe();
    }

    private void guideCooking(Hero hero) {
        int first = -1;
        for (Ingredient ingredient : Ingredient.values()) {
            int cell = supplyLocation(hero, ingredient.type, potCell() + ingredient.potOffset);
            if (first < 0 && cell >= 0) first = cell;
        }
        Dungeon.energy = Math.max(Dungeon.energy, new MeatPie.Recipe().cost(null));
        if (!inRoom(hero.pos, openingRow(9), openingRow(14))) cue("lesson_next_room", openingCell(10));
        else if (first >= 0) cue("lesson_get_ingredients", first);
        else cue("lesson_open_pot", potCell());
    }

    private int supplyLocation(Hero hero, Class<? extends Item> type, int shelf) {
        if (hasExact(hero.belongings, type)) return -1;
        int cell = findOnFloor(type);
        if (cell >= 0) return cell;
        return drop(Reflection.newInstance(type).identify(), shelf).pos;
    }

    private int findOnFloor(Class<? extends Item> type) {
        for (Heap heap : heaps.valueList()) if (hasExact(heap.items, type)) return heap.pos;
        return -1;
    }

    private static boolean hasExact(Iterable<Item> items, Class<? extends Item> type) {
        for (Item item : items) if (item.getClass() == type && item.quantity() > 0) return true;
        return false;
    }

    private void supply(Hero hero, Class<? extends Potion> type, int shelf, int target, String use) {
        if (hero.belongings.getItem(type) != null) {
            cue(use, target);
        } else {
            Heap heap = heaps.get(shelf);
            if (heap == null || !contains(heap, type)) drop(Reflection.newInstance(type).identify(), shelf);
            cue("lesson_pickup", shelf);
        }
    }

    private static boolean contains(Heap heap, Class<? extends Potion> type) {
        for (Item item : heap.items) if (type.isInstance(item)) return true;
        return false;
    }

    private void guideAmbush(Hero hero) {
        Mob rat = soulIntroRat();
        if (rat == null && hero.pos == route.ambushDoor) {
            Rat next = new Rat();
            next.pos = route.ambushDoor + WIDTH;
            next.HP = 1;
            next.aggro(hero);
            startSoulIntroRat(next);
            if (next.sprite != null) next.beckon(route.ambushDoor);
            hero.interrupt();
            rat = next;
        }
        if (rat == null) {
            cue("lesson_door", route.ambushDoor);
        } else if (rat.pos == route.ambushDoor && adjacent(hero.pos, rat.pos) && rat.surprisedBy(hero)) {
            cue("lesson_strike", rat.pos);
        } else if (hero.pos == route.ambushDoor) {
            cue("lesson_step_back", rat.pos > route.ambushDoor ? route.ambushDoor-WIDTH : route.ambushDoor+WIDTH);
        } else if ((hero.pos < route.ambushDoor) != (rat.pos < route.ambushDoor) && rat.pos != route.ambushDoor) {
            cue("lesson_wait_rat", route.ambushDoor);
        } else {
            cue("lesson_lure", route.ambushDoor);
        }
    }

    private void guideSoul(Hero hero) {
        String key = soulIntroHintKey();
        int cell = -1;
        if ("tutorial_soul_move".equals(key)) cell = soulIntroRemnantCell();
        else if ("tutorial_soul_fight".equals(key) && soulIntroRat() != null) cell = soulIntroRat().pos;
        else if ("tutorial_soul_direct".equals(key)) {
            if (route == FULL_ROUTE && !inRoom(hero.pos, 57, 59)) {
                cue("lesson_direct_room", centre(58));
                return;
            }
            cell = guardPost(hero);
        }
        else if ("tutorial_soul_harvest".equals(key) || "tutorial_soul_summon".equals(key)) {
            if (!Dungeon.quickslot.contains(hero.belongings.getItem(SoulOrb.class))) {
                key = "tutorial_soul_harvest".equals(key) ? "lesson_harvest_bag" : "lesson_summon_bag";
            }
        }
        cue(soulIntroComplete() ? null : key, cell);
    }

    private int guardPost(Hero hero) {
        // Show an actual guard destination, even if the soldier is standing on the nearest tile.
        for (int offset : PathFinder.NEIGHBOURS8) {
            int cell = hero.pos + offset;
            if (heroFOV[cell] && passable[cell] && !avoid[cell] && findMob(cell) == null) return cell;
        }
        return -1;
    }

    @Override public boolean soulIntroComplete() {
        return route == FULL_ROUTE ? lesson == Lesson.DONE : super.soulIntroComplete();
    }

    @Override public boolean soulIntroNeedsOrb() {
        return super.soulIntroNeedsOrb() || route == FULL_ROUTE && lesson != Lesson.DONE && this == soulIntroLevel();
    }

    @Override public void soulIntroSummoned(Class<? extends Mob> mobClass) {
        super.soulIntroSummoned(mobClass);
        if (route == FULL_ROUTE && lesson == Lesson.SOUL && soulIntroSummoned()) openGate(ORDER_GATE);
    }

    @Override public void soulIntroDirected() {
        if (lesson == Lesson.ORDERS) {
            updateLesson(); // Direct is a free action. Check the two actual orders immediately.
            return;
        }
        if (route == FULL_ROUTE && !inRoom(Dungeon.hero.pos, 57, 59)) return;
        super.soulIntroDirected();
    }

    @Override protected void onSoulIntroDirected() {
        if (route != FULL_ROUTE) {
            super.onSoulIntroDirected();
            return;
        }
        lesson = Lesson.TO_BINDER;
        openGate(BINDER_GATE);
        updateLesson();
    }

    public boolean preparingSubclass(HeroSubClass type) {
        return this == soulIntroLevel() && ((lesson == Lesson.TO_BINDER && type == HeroSubClass.SOULBINDER
                && inRoom(Dungeon.hero.pos, 61, 67)) || (lesson == Lesson.TO_COMMANDER && type == HeroSubClass.SOULCOMMANDER
                && inRoom(Dungeon.hero.pos, 69, 76)));
    }

    private void guideSubclass(Hero hero) {
        SoulOrb orb = hero.belongings.getItem(SoulOrb.class);
        if (lesson == Lesson.TO_BINDER || lesson == Lesson.TO_COMMANDER) {
            boolean binder = lesson == Lesson.TO_BINDER;
            HeroSubClass type = binder ? HeroSubClass.SOULBINDER : HeroSubClass.SOULCOMMANDER;
            if (!preparingSubclass(type)) {
                cue(binder ? "lesson_binder_room" : "lesson_commander_room", centre(binder ? 61 : 71));
                return;
            }
            // A new practice role has its own tier-three talents and its own loaned roster.
            if (binder) hero.interrupt();
            else dismissTarget(practiceMob(practiceTarget));
            hero.talents.get(2).clear();
            Talent.initClassTalents(hero);
            TengusMask.applySubclassState(hero, type);
            orb.prepareTutorialRoster(this);
            lesson = binder ? Lesson.CHAIN : Lesson.SCORPIOS;
            practiceTarget = 0;
        }
        // One native XP award updates health, combat skills and talents even on an older checkpoint.
        if (hero.lvl < SUBCLASS_LEVEL) {
            int experience = -hero.exp;
            for (int lvl = hero.lvl; lvl < SUBCLASS_LEVEL; lvl++) experience += Hero.maxExp(lvl);
            hero.earnExp(experience, TutorialLevel.class);
        }
        if (lesson == Lesson.CHAIN) {
            if (!inRoom(hero.pos, 61, 67)) { cue("lesson_binder_room", centre(61)); return; }
            Mob rat = practiceEnemy(Rat.class, chainPracticePosition(hero.pos));
            if (rat == null) { cue("lesson_chain_spot", centre(63)); return; }
            SoulFusionTraitState trait = hero.buff(SoulFusionTraitState.class);
            if (trait == null || trait.trait() != SoulFusionTrait.SOUL_CHAIN) {
                Buff.detach(hero, SoulFusion.Cooldown.class);
                if (orb.currentCharge() == 0) orb.charge(hero, 4);
                cue("lesson_fuse_guard", -1);
            } else if (!heroFOV[rat.pos] || Guard.chainDestination(hero, rat) < 0) {
                cue("lesson_chain_spot", chainPracticePosition(rat.pos));
            } else {
                cue("lesson_cast_chain", rat.pos);
            }
        } else if (lesson == Lesson.FINISH_SCOUT) {
            Mob rat = practiceMob(practiceTarget);
            if (rat != null) cue("lesson_finish_rat", rat.pos);
        } else if (lesson == Lesson.SCORPIOS || lesson == Lesson.ORDERS) {
            if (!inRoom(hero.pos, 69, 76)) { cue("lesson_commander_room", centre(71)); return; }
            guideScorpioOrders(hero);
        }
        if (lesson == Lesson.FIGHT) {
            if (practiceTarget == DEFEATED) {
                finishCommanderRoom(); // Older checkpoint saved after killing the skeleton first.
                return;
            }
            Mob skeleton = practiceEnemy(Skeleton.class, SKELETON_CELL);
            int cell = skeleton != null && heroFOV[skeleton.pos] && distance(hero.pos, skeleton.pos) <= 4
                    ? skeleton.pos : -1;
            cue("lesson_fight_enemies", cell);
        }
    }

    private void guideScorpioOrders(Hero hero) {
        ArrayList<Mob> scorpios = new ArrayList<>();
        for (Mob soldier : SoulOrb.activeOwnedSoldiers(hero)) {
            if (soldier instanceof Scorpio) scorpios.add(soldier);
        }
        if (scorpios.size() < 2) {
            lesson = Lesson.SCORPIOS;
            cue(scorpios.isEmpty() ? "lesson_summon_first" : "lesson_summon_second", -1);
            return;
        }
        lesson = Lesson.ORDERS;
        Mob first = scorpios.get(0), second = scorpios.get(1);
        first.state = first.PASSIVE;
        second.state = second.PASSIVE;
        Mob skeleton = practiceEnemy(Skeleton.class, SKELETON_CELL);
        if (skeleton == null) return;
        // A pre-sleep checkpoint may still have a passive skeleton waiting for orders.
        if (skeleton.state == skeleton.PASSIVE) Buff.affect(skeleton, MagicalSleep.class);
        boolean firstReady = focusesOn(first, skeleton);
        if (!firstReady || !focusesOn(second, skeleton)) {
            cue(firstReady ? "lesson_order_two" : "lesson_order_one", skeleton.pos);
            return;
        }
        lesson = Lesson.FIGHT;
        hunt(first, skeleton);
        hunt(second, skeleton);
    }

    private static boolean focusesOn(Mob soldier, Mob target) {
        SoulBound order = soldier.buff(SoulBound.class);
        return order.order() == SoulBound.Order.FOCUS && order.focusTargetId() == target.id();
    }

    private static void hunt(Mob mob, Char target) {
        mob.state = mob.HUNTING;
        mob.aggro(target);
    }

    private Mob practiceMob(int id) {
        if (id <= 0) return null;
        for (Mob mob : mobs) if (mob.id() == id) return mob;
        return null;
    }

    private static void dismissTarget(Mob mob) {
        if (mob == null) return;
        mob.destroy();
        if (mob.sprite != null) mob.sprite.killAndErase();
    }

    private int chainPracticePosition(int from) {
        // Aim down the room on entry. Leave casting space on retries from the far end.
        int row = from / width();
        int offset = row <= 64 ? Math.min(4, 67 - row) : -4;
        return from + offset * width();
    }

    private Mob practiceEnemy(Class<? extends Mob> type, int spawn) {
        Mob previous = practiceMob(practiceTarget);
        if (previous != null && previous.getClass() == type) return previous;
        dismissTarget(previous);
        int cell = spawn;
        if (Actor.findChar(cell) != null) {
            for (int delta : PathFinder.NEIGHBOURS8) {
                if (passable[spawn + delta] && Actor.findChar(spawn + delta) == null) { cell = spawn + delta; break; }
            }
            if (Actor.findChar(cell) != null) return null;
        }
        Mob enemy = Reflection.newInstance(type);
        enemy.pos = cell;
        if (type == Rat.class) enemy.HP = CHAIN_RAT_HP;
        if (type == Skeleton.class && (lesson == Lesson.ORDERS || lesson == Lesson.FIGHT)) {
            // The commander's skeleton can take more than one scorpio shot.
            enemy.HT *= 2;
            enemy.HP = enemy.HT;
        }
        if (type == Rat.class || type == Skeleton.class) Buff.affect(enemy, MagicalSleep.class);
        else enemy.state = enemy.PASSIVE;
        practiceTarget = enemy.id();
        GameScene.add(enemy, Actor.TICK);
        return enemy;
    }

    public void pulledWithChain(Char target) {
        if (lesson != Lesson.CHAIN || this != soulIntroLevel() || !(target instanceof Rat) || target.id() != practiceTarget) return;
        lesson = Lesson.FINISH_SCOUT;
        Buff.detach(target, MagicalSleep.class);
        hunt((Rat) target, Dungeon.hero);
        updateLesson();
    }

    public void lessonMobDied(Mob mob) {
        if (this != soulIntroLevel()) return;
        if (lesson == Lesson.OPENING_RAT && mob.id() == practiceTarget) {
            practiceTarget = 0;
            lesson = Lesson.HEAL;
            Hero hero = Dungeon.hero;
            hero.HP = Math.min(hero.HP, Math.max(1, hero.HT / 2));
            openGate(centre(HEALING_ROOM_TOP));
            updateLesson();
            return;
        }
        if (lesson == Lesson.FINISH_SCOUT && mob instanceof Rat && mob.id() == practiceTarget) {
            lesson = Lesson.TO_COMMANDER;
            openGate(COMMANDER_GATE);
            updateLesson();
            return;
        }
        if (lesson == Lesson.FIGHT && mob.getClass() == Skeleton.class && mob.id() == practiceTarget) {
            finishCommanderRoom();
        }
    }

    private void finishCommanderRoom() {
        if (height() < FULL_HEIGHT) {
            finishCourse();
        } else {
            advanceArmorRoom(Lesson.TO_EXCHANGE, EXCHANGE_GATE);
        }
    }

    private void advanceArmorRoom(Lesson next, int gate) {
        lesson = next;
        practiceTarget = 0;
        openGate(gate);
        updateLesson();
    }

    private void finishCourse() {
        lesson = Lesson.DONE;
        cue(null, -1);
        GameScene.finishSoulIntro(this);
    }

    public boolean promptingArmor() {
        return "lesson_use_exchange".equals(hint) || "lesson_use_guard".equals(hint)
                || "lesson_use_authority".equals(hint);
    }

    public boolean teachingExchange() { return lesson == Lesson.EXCHANGE; }

    public String authorityAimHint(boolean destination) {
        if (lesson != Lesson.AUTHORITY || !promptingArmor()) return null;
        return destination ? "lesson_aim_trap" : "lesson_aim_scout";
    }

    public int finaleTrapCell() {
        return height() == FULL_HEIGHT && (lesson == Lesson.AUTHORITY || lesson == Lesson.TRAP_SPRUNG || lesson == Lesson.DONE)
                ? burningTrap : -1;
    }

    public int aimMarker(String aim) {
        return "lesson_aim_trap".equals(aim) ? burningTrap : marker;
    }

    /** The Orb may lend a soldier only while setting up one of these isolated rooms. */
    public boolean teachingArmor() {
        return this == soulIntroLevel() && height() == FULL_HEIGHT
                && (lesson == Lesson.EXCHANGE || lesson == Lesson.GUARD || lesson == Lesson.AUTHORITY);
    }

    private void guideArmor(Hero hero, Lesson activity, int gate, String roomHint) {
        int entrance = gate + WIDTH;
        if (!inRoom(hero.pos, entrance / WIDTH, entrance / WIDTH + 5)) {
            cue(roomHint, entrance);
            return;
        }
        SoulOrb orb = hero.belongings.getItem(SoulOrb.class);
        boolean entering = lesson != activity;
        if (entering) {
            hero.interrupt();
            lesson = activity;
            hero.talents.get(3).clear();
            ArmorAbility ability = lesson == Lesson.EXCHANGE ? new BondLeap()
                    : lesson == Lesson.GUARD ? new SoulGuard() : new SoulAuthority();
            KingsCrown.applyArmorAbilityState(hero, ability);
            if (lesson == Lesson.AUTHORITY) {
                hero.talents.get(3).put(Talent.ABSOLUTE_GRIP, Talent.ABSOLUTE_GRIP.maxPoints());
                orb.clearArmorPracticeRoster(this);
            }
        }
        ClassArmor armor = equipPracticeArmor(hero);
        if (entering || armor.charge < hero.armorAbility.chargeUse(hero)) {
            armor.charge = 100;
            Item.updateQuickslot();
        }
        if (lesson == Lesson.AUTHORITY) {
            guideAuthority(hero, entrance);
            return;
        }

        boolean exchange = lesson == Lesson.EXCHANGE;
        // The earlier frost lesson has extinguished its fire by the time this room opens.
        // Also set up an older checkpoint when the hero is still on the entrance side.
        if (exchange && hero.pos / WIDTH < EXCHANGE_FIRE / WIDTH && Blob.volumeAt(EXCHANGE_FIRE, EternalFire.class) == 0) {
            for (int cell = EXCHANGE_FIRE - 3; cell <= EXCHANGE_FIRE + 3; cell++) {
                GameScene.add(Blob.seed(cell, 1, EternalFire.class));
            }
        }
        int post = exchange ? EXCHANGE_SCORPIO : GUARD_SCORPIO;
        Mob soldier = practiceMob(practiceTarget);
        if (soldier == null || soldier.pos != post || !SoulOrb.activeOwnedSoldiers(hero).contains(soldier)) {
            soldier = orb.lendPracticeScorpio(this, post);
            practiceTarget = soldier == null ? 0 : soldier.id();
        }
        if (soldier == null || !exchange && !adjacent(hero.pos, post)) {
            cue(exchange ? roomHint : "lesson_stand_beside", entrance);
        } else {
            hint = exchange ? "lesson_use_exchange" : "lesson_use_guard";
            marker = post;
        }
    }

    private ClassArmor equipPracticeArmor(Hero hero) {
        if (!(hero.belongings.armor instanceof SoulcasterArmor)) {
            SoulcasterArmor armor = hero.belongings.getItem(SoulcasterArmor.class);
            if (armor != null) armor.detach(hero.belongings.backpack);
            else if (hero.belongings.armor != null) armor = (SoulcasterArmor) ClassArmor.upgrade(hero, hero.belongings.armor);
            else armor = new SoulcasterArmor();
            hero.belongings.armor = armor;
            armor.identify();
            armor.activate(hero);
            if (hero.sprite instanceof HeroSprite) ((HeroSprite) hero.sprite).updateArmor();
        }
        ClassArmor armor = (ClassArmor)hero.belongings.armor;
        if (!Dungeon.quickslot.contains(armor)) {
            Dungeon.quickslot.setSlot(1, armor);
            Item.updateQuickslot();
        }
        return armor;
    }

    private void guideAuthority(Hero hero, int entrance) {
        Trap trap = traps.get(burningTrap);
        boolean armed = trap instanceof BurningTrap && trap.active;
        if (!armed || bombsAroundTrap() < 4) {
            if (distance(hero.pos, burningTrap) <= 2) {
                cue("lesson_authority_reset", entrance);
                return;
            }
            if (hasBlobNear(burningTrap, Fire.class)) {
                cue("lesson_wait_bombs", -1);
                return;
            }
            if (!armed) {
                Level.set(burningTrap, Terrain.TRAP);
                setTrap(new BurningTrap().reveal(), burningTrap);
            }
            stockPracticeBombs();
        }
        Mob scout = practiceMob(practiceTarget);
        if (scout != null && (scout.getClass() != Gnoll.class || scout.pos != scoutCell)) {
            dismissTarget(scout);
            scout = null;
        }
        if (scout == null && Actor.findChar(scoutCell) == null) {
            scout = practiceEnemy(Gnoll.class, scoutCell);
        }
        if (scout != null) {
            scout.HP = scout.HT = PRACTICE_SCOUT_HP;
            Buff.affect(scout, MagicalSleep.class);
            scout.state = scout.SLEEPING;
        }
        if (scout == null || !SoulAuthority.validTarget(hero, scout)
                || !SoulAuthority.validDestination(hero, scout, burningTrap)) {
            cue("lesson_authority_spot", entrance);
        } else {
            hint = "lesson_use_authority";
            marker = scout.pos;
        }
    }

    public void exchangedWith(Mob soldier, int departure, int arrival) {
        if (lesson == Lesson.EXCHANGE && this == soulIntroLevel() && inRoom(departure, 78, 83)
                && soldier.id() == practiceTarget && soldier.pos == departure
                && arrival == EXCHANGE_SCORPIO && Dungeon.hero.pos == arrival) {
            if (Blob.volumeAt(EXCHANGE_FIRE, EternalFire.class) > 0) {
                blobs.get(EternalFire.class).clear(EXCHANGE_FIRE);
            }
            advanceArmorRoom(Lesson.TO_GUARD, GUARD_GATE);
        }
    }

    public void guardedSoldiers(List<Mob> protectedSoldiers) {
        if (lesson != Lesson.GUARD || this != soulIntroLevel()) return;
        Mob soldier = practiceMob(practiceTarget);
        if (protectedSoldiers.contains(soldier) && inRoom(Dungeon.hero.pos, 85, 90)
                && adjacent(Dungeon.hero.pos, soldier.pos) && hasBarrier(soldier) && hasBarrier(Dungeon.hero)) {
            stockPracticeBombs();
            advanceArmorRoom(Lesson.TO_AUTHORITY, AUTHORITY_GATE);
        }
    }

    private static boolean hasBarrier(Char ch) {
        Barrier barrier = ch.buff(Barrier.class);
        return barrier != null && barrier.shielding() > 0;
    }

    private int[] bombOffsets() {
        return cornerBombs ? BOMB_CORNERS : PathFinder.NEIGHBOURS4;
    }

    private void stockPracticeBombs() {
        for (int offset : bombOffsets()) {
            int cell = burningTrap + offset;
            if (!hasPracticeBomb(cell)) drop(new Bomb(), cell);
        }
    }

    private boolean hasPracticeBomb(int cell) {
        Heap heap = heaps.get(cell);
        return heap != null && hasExact(heap.items, Bomb.class);
    }

    private int bombsAroundTrap() {
        int count = 0;
        for (int offset : bombOffsets()) {
            if (hasPracticeBomb(burningTrap + offset)) count++;
        }
        return count;
    }

    /** Only count the active trap that the practice scout set off on landing. */
    public void resolveAuthorityLanding(Char target, int destination, Runnable land) {
        Trap trap = traps.get(destination);
        boolean correct = lesson == Lesson.AUTHORITY && this == soulIntroLevel() && target instanceof Gnoll && target.isAlive()
                && target.id() == practiceTarget && target.pos == scoutCell && destination == burningTrap
                && inRoom(Dungeon.hero.pos, 92, 97) && trap instanceof BurningTrap && trap.active
                && bombsAroundTrap() == 4;
        land.run();
        if (correct && target.pos == destination && !trap.active && Blob.volumeAt(destination, Fire.class) > 0) {
            lesson = Lesson.TRAP_SPRUNG;
            cue(null, -1);
            GameScene.showTutorialLanding(this);
        }
    }

    /** Class names stored in earlier armor-room checkpoints. */
    @Deprecated
    public static class PracticeStormTrap extends BurningTrap { }
    @Deprecated
    public static class PracticeGrippingTrap extends PracticeStormTrap { }

    private void cue(String key, int target) {
        // Lead through closed doors and keep the next walking target close on small screens.
        int heroCell = Dungeon.hero.pos;
        if (target >= 0 && (!heroFOV[target] || distance(heroCell, target) > 4)) {
            int row = target / WIDTH;
            int heroRow = heroCell / WIDTH;
            while (row != heroRow && (!heroFOV[centre(row)] || distance(heroCell, centre(row)) > 4)) {
                row += Integer.signum(heroRow - row);
            }
            target = heroFOV[centre(row)] ? centre(row) : -1;
            if (key != null && target >= 0 && target != heroCell
                    && !"lesson_cross".equals(key)) {
                key = lesson == Lesson.ORDERS ? "lesson_move_to_marker" : "lesson_forward";
            }
        }
        marker = target;
        hint = key;
    }
}
