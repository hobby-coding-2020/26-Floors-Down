/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.BuildTestState;
import com.shatteredpixel.shatteredpixeldungeon.PracticeSession;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.RectF;

/** Shared Android/desktop build selection, entirely inside the disposable child. */
public class BuildTestScene extends PixelScene {
    private PracticeSession.Session session;
    private boolean maxed = true;
    @Override public void create() {
        super.create();
        session = PracticeSession.capture();
        if (!PracticeSession.selectingBuild(session)) { Game.instance.finish(); return; }
        uiCamera.visible = false;
        add(new TitleBackground(Camera.main.width, Camera.main.height));
        createSelector();
        fadeIn();
    }
    void createSelector() {
        RectF insets = getCommonInsets();
        float width = Math.min(300, Camera.main.width - insets.left - insets.right - 12);
        float left = insets.left + (Camera.main.width - insets.left - insets.right - width) / 2;
        RenderedTextBlock title = renderTextBlock(Messages.get(this, "title"), 9);
        title.hardlight(Window.TITLE_COLOR);
        title.maxWidth((int)width);
        title.setPos(left, insets.top + 4); add(title);
        Component content = new Component();
        RenderedTextBlock instruction = renderTextBlock(Messages.get(this, "choose"), 6);
        instruction.maxWidth((int)width - 4); instruction.setPos(2, 0); content.add(instruction);
        java.util.List<RedButton> rows = new java.util.ArrayList<>();
        java.util.List<Runnable> actions = new java.util.ArrayList<>();
        RedButton allocation = new RedButton(allocationLabel(), 7) {
            @Override protected void onClick() { toggleAllocation(this); }
        };
        allocation.multiline = true;
        content.add(allocation);
        rows.add(allocation);
        actions.add(() -> toggleAllocation(allocation));

        HeroSubClass[] subclasses = HeroClass.SOULCASTER.subClasses();
        float gap = 6;
        float columnWidth = (width - gap) / 2;
        float headingBottom = 0;
        for (int column = 0; column < subclasses.length; column++) {
            RenderedTextBlock heading = renderTextBlock(subclasses[column].title(), 7);
            heading.hardlight(Window.TITLE_COLOR);
            heading.maxWidth((int)columnWidth - 4);
            heading.setPos(column * (columnWidth + gap) + 2, instruction.bottom() + 6);
            content.add(heading);
            headingBottom = Math.max(headingBottom, heading.bottom());
        }
        float descriptionBottom = 0;
        for (int column = 0; column < subclasses.length; column++) {
            String key = subclasses[column] == HeroSubClass.SOULBINDER ? "binder" : "commander";
            RenderedTextBlock description = renderTextBlock(Messages.get(this, key), 6);
            description.maxWidth((int)columnWidth - 4);
            description.setPos(column * (columnWidth + gap) + 2, headingBottom + 3);
            content.add(description);
            descriptionBottom = Math.max(descriptionBottom, description.bottom());
        }
        float top = 0;
        for (int column = 0; column < subclasses.length; column++) {
            HeroSubClass subClass = subclasses[column];
            top = descriptionBottom + 5;
            for (ArmorAbility ability : HeroClass.SOULCASTER.armorAbilities()) {
                RedButton build = new RedButton(ability.name(), 7) {
                    @Override protected void onClick() { startBuild(subClass, ability); }
                };
                build.multiline = true;
                build.setRect(column * (columnWidth + gap), top, columnWidth, 24);
                content.add(build); top = build.bottom() + 3;
                rows.add(build);
                actions.add(() -> startBuild(subClass, ability));
            }
        }
        allocation.setRect(0, top + 5, width, 24);
        RenderedTextBlock intro = renderTextBlock(Messages.get(this, "intro"), 6);
        intro.maxWidth((int)width - 4);
        intro.setPos(2, allocation.bottom() + 6); content.add(intro);
        top = intro.bottom() + 4;
        content.setSize(width, top);
        RedButton exit = new RedButton(Messages.get(this, "exit"), 8) {
            @Override protected void onClick() { if (selecting()) PracticeSession.leave(session, false); }
        };
        exit.setRect(left, Camera.main.height - insets.bottom - 26, width, 22); add(exit);
        ScrollPane scroll = new ScrollPane(content) {
            @Override public void onClick(float x, float y) {
                // ScrollPane captures touch/drag; forward only a completed click, as in the Skills selector.
                for (int i = 0; i < rows.size(); i++) if (rows.get(i).inside(x, y)) {
                    RedButton row = rows.get(i);
                    if (row.active && row.visible) actions.get(i).run();
                    break;
                }
            }
        }; add(scroll);
        scroll.setRect(left, title.bottom() + 6, width, exit.top() - title.bottom() - 10);
    }
    private void toggleAllocation(RedButton button) {
        if (selecting()) { maxed = !maxed; button.text(allocationLabel()); }
    }
    private void startBuild(HeroSubClass subClass, ArmorAbility ability) {
        if (selecting() && BuildTestState.start(session, subClass, ability.getClass(), maxed)) {
            Game.switchScene(InterlevelScene.class);
        }
    }
    private String allocationLabel() { return Messages.get(this, maxed ? "maxed" : "manual"); }
    private boolean selecting() {
        return active && Game.scene() == this && !Game.switchingScene() && PracticeSession.selectingBuild(session);
    }
    @Override public void onBackPressed() { if (selecting()) PracticeSession.leave(session, false); }
}
