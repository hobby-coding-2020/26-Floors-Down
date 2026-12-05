/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.PracticeSession;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndGame;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;

/** Entry only for the early isolated platform bootstrap, bypassing welcome and class selection. */
public class PracticeStartScene extends PixelScene {
    @Override public void create() {
        super.create();
        PracticeSession.Session session = PracticeSession.capture();
        if (PracticeSession.selectingBuild(session)) Game.switchScene(BuildTestScene.class);
        else if (PracticeSession.exchangeTest()) {
            addToFront(new WndOptions(Messages.get(TitleScene.class, "exchange_test"), Messages.get(this, "exchange_prompt"),
                    Messages.get(this, "exchange_floor"), Messages.get(this, "exchange_pit"),
                    Messages.get(this, "exchange_trap"), Messages.get(WndGame.class, "practice_exit")) {
                @Override protected void onSelect(int index) {
                    PracticeSession.ExchangeGround[] grounds = PracticeSession.ExchangeGround.values();
                    if (index == grounds.length) PracticeSession.leave(session, false);
                    else if (PracticeSession.prepareExchange(session, grounds[index])) Game.switchScene(InterlevelScene.class);
                }
                @Override public void onBackPressed() { PracticeSession.leave(session, false); }
            });
        } else if (PracticeSession.prepare(session)) Game.switchScene(InterlevelScene.class);
        else if (session != null) PracticeSession.leave(session, false);
        else Game.instance.finish();
    }
}
