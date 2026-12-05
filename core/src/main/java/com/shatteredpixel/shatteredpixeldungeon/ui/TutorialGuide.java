/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.levels.TutorialLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.ui.Component;

/** A passive HUD caption and a world-space marker. Neither intercepts map input. */
public class TutorialGuide extends Component {
    private final TutorialLevel level;
    private final Toolbar toolbar;
    private final Image marker = Icons.get(Icons.TARGET);
    private final ColorBlock buttonGlow = new ColorBlock(1, 1, 0xFFFFCE53);
    private final Image buttonArrow = Icons.get(Icons.CHEVRON);
    private final NinePatch panel = Chrome.get(Chrome.Type.TOAST_TR);
    private final RenderedTextBlock caption = PixelScene.renderTextBlock(7);
    private String shown;
    private Component highlightedButton;
    private float elapsed;

    public TutorialGuide(TutorialLevel level, Group mapMarkers, Toolbar toolbar) {
        this.level = level;
        this.toolbar = toolbar;
        marker.hardlight(0xFFDC75);
        mapMarkers.add(marker);
        buttonArrow.originToCenter();
        buttonArrow.angle = 180;
        buttonArrow.tint(0xFFCE53, 0.65f);
        buttonGlow.visible = buttonArrow.visible = false;
        panel.visible = caption.visible = marker.visible = false;
        add(buttonGlow);
        add(buttonArrow);
        add(panel);
        add(caption);
    }

    @Override public void update() {
        super.update();
        if (level.soulIntroComplete()) {
            visible = marker.visible = false;
            return;
        }
        Component button = null;
        String key = level.hint();
        int cell = level.marker();
        String aim = GameScene.practiceTargetHint();
        if (GameScene.showingWindow() && level.inventoryHint() != null) {
            // The inventory and item windows display their own instruction beside the controls.
            key = null;
            cell = -1;
        } else if (aim != null) {
            key = aim;
            cell = level.aimMarker(aim);
            if (QuickSlotButton.showsTargetAt(cell) || InventoryPane.showsTargetAt(cell)) cell = -1;
        } else if (level.promptingArmor()) {
            cell = -1;
            if (GameScene.showingWindow()) {
                key = null;
            } else {
                button = toolbar.armorButton();
                if (button == null) {
                    key = "lesson_armor_in_bag";
                    button = toolbar.inventoryButton();
                }
            }
        } else if (level.promptingChain()) {
            cell = -1;
            if (GameScene.showingWindow()) {
                key = null;
            } else if (SoulOrb.showingSoulSkillShortcut() && ActionIndicator.instance != null && ActionIndicator.instance.visible) {
                button = ActionIndicator.instance;
            } else {
                key = "lesson_chain_orb";
                if (!GameScene.inventoryOpen()) button = toolbar.inventoryButton();
            }
        } else if (level.promptingOrders()) {
            cell = -1;
            if (!GameScene.inventoryOpen() && !GameScene.showingWindow()) button = toolbar.inventoryButton();
        } else if (level.promptingWait()) {
            if (!GameScene.showingWindow()) button = toolbar.waitButton();
        } else if (level.promptingSearch()) {
            button = toolbar.searchButton();
            if (toolbar.examining) key = "lesson_search_again";
        } else if (level.promptingInspection()) {
            if (toolbar.examining) {
                key = "lesson_inspect_boards";
            } else {
                button = toolbar.searchButton();
                cell = -1;
            }
        } else if (level.guidedBagItem() != null && !GameScene.inventoryOpen()) {
            button = toolbar.inventoryButton();
            float position = (button.centerX() - x) / width;
            if (position < 0.35f) key = "lesson_open_bag_left";
            else if (position > 0.65f) key = "lesson_open_bag";
            else key = "lesson_open_bag_middle";
        }
        Component highlight = null;
        if (button != null && button.visible && (button == ActionIndicator.instance || toolbar.visible)) {
            highlight = button;
        }
        if (key != shown || highlight != highlightedButton) {
            shown = key;
            highlightedButton = highlight;
            panel.visible = caption.visible = key != null;
            if (key != null) {
                caption.text(Messages.get(GameScene.class, key), (int)Math.min(width - 12, 190));
                layout();
            }
        }
        elapsed += Game.elapsed;
        float pulse = (float)Math.sin(elapsed * 4);
        marker.visible = cell >= 0 && level.heroFOV[cell];
        if (marker.visible) {
            marker.point(DungeonTilemap.tileToWorld(cell));
            marker.alpha(0.73f + 0.22f * pulse);
        }
        buttonGlow.visible = buttonArrow.visible = highlight != null;
        if (highlight != null) {
            if (buttonGlow.x != button.left() + 1 || buttonGlow.y != button.top() + 1) layout();
            buttonGlow.x = button.left() + 1;
            buttonGlow.y = button.top() + 1;
            buttonGlow.size(button.width() - 2, button.height() - 2);
            buttonGlow.alpha(button == toolbar.waitButton() ? 0.35f + 0.30f * pulse : 0.28f + 0.15f * pulse);
            buttonArrow.x = button.centerX() - buttonArrow.width() / 2;
            buttonArrow.y = button.top() - buttonArrow.height() - 3 + 2 * pulse;
            PixelScene.align(buttonArrow);
        }
    }

    @Override protected void layout() {
        if (shown == null) return;
        panel.size(caption.width() + 10, caption.height() + 6);
        panel.x = x + (width - panel.width()) / 2;
        panel.y = y;
        if (highlightedButton != null) {
            panel.x = Math.max(x, Math.min(right() - panel.width(), highlightedButton.centerX() - panel.width() / 2));
            panel.y = highlightedButton.top() - buttonArrow.height() - 6 - panel.height();
        }
        PixelScene.align(panel);
        caption.setPos(panel.x + 5, panel.y + 3);
        PixelScene.align(caption);
    }

    public static Component inventoryPrompt(Item selected, int width) {
        if (!(Dungeon.level instanceof TutorialLevel)) return null;
        TutorialLevel level = (TutorialLevel) Dungeon.level;
        String key = level.inventoryHint();
        if (key == null) return null;
        String message;
        Class<? extends Item> target = level.guidedBagItem();
        if (selected != null && target != null && selected.getClass() != target) {
            message = Messages.get(GameScene.class, "lesson_back_to_bag");
        } else if (selected != null && target != null && (selected instanceof Potion || selected instanceof Food)) {
            String action = selected instanceof Potion ? Potion.AC_DRINK : Food.AC_EAT;
            message = Messages.get(GameScene.class, "lesson_press_action", selected.actionName(action, Dungeon.hero));
        } else {
            message = Messages.get(GameScene.class, key);
        }
        RenderedTextBlock text = PixelScene.renderTextBlock(7);
        text.text(message, width);
        text.hardlight(0xFFDC75);
        Component prompt = new Component() {
            @Override protected void layout() { text.setPos(x, y); }

            @Override public void update() {
                super.update();
                visible = parent == GameScene.frontWindow();
            }
        };
        prompt.add(text);
        return prompt.setSize(text.width(), text.height());
    }
}
