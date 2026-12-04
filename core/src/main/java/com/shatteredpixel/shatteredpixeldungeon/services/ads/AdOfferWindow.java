/* 26 Floors Down. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.services.ads;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.services.ads.RewardedAdProvider.Readiness;

/** Keeps the same modal and touch targets mounted as the provider and checkpoint change state. */
final class AdOfferWindow extends WndOptions {
    private RenderedTextBlock body;
    private RedButton primary, secondary;
    private Runnable primaryAction, secondaryAction;

    AdOfferWindow(String title) { super(title, ""); }

    @Override protected void layoutBody(float pos, String message, String... options) {
        body = PixelScene.renderTextBlock(6);
        body.setPos(0, pos);
        add(body);
        primary = button(true);
        secondary = button(false);
    }

    private RedButton button(boolean first) {
        RedButton button = new RedButton("") {
            // A press that began on Reload must never open an ad if readiness changes before release.
            @Override public void text(String label) {
                if (!text().equals(label)) clickReady = false;
                super.text(label);
            }
            @Override public void enable(boolean value) {
                if (active != value) clickReady = false;
                super.enable(value);
            }
            @Override protected void onClick() {
                Runnable current = first ? primaryAction : secondaryAction;
                if (active && AdOfferWindow.this.parent != null && current != null) current.run();
            }
        };
        button.multiline = true;
        add(button);
        return button;
    }

    void refresh(String message, String first, Runnable firstAction, String second, Runnable secondAction) {
        int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;
        body.text(message, width);
        primaryAction = firstAction;
        secondaryAction = secondAction;
        primary.setRect(0, body.bottom() + 2*MARGIN, width, BUTTON_HEIGHT);
        primary.text(first);
        primary.enable(primaryAction != null);
        secondary.visible = second != null;
        secondary.enable(secondAction != null);
        if (secondary.visible) {
            secondary.setRect(0, primary.bottom() + MARGIN, width, BUTTON_HEIGHT);
            secondary.text(second);
        }
        resize(width, (int)(secondary.visible ? secondary.bottom() : primary.bottom()));
    }

    @Override public void onBackPressed() { }

    static String detail(Readiness readiness, String lastEvent) {
        switch (readiness) {
            case NO_INVENTORY: return "no_inventory";
            case NETWORK_UNAVAILABLE: return "network";
            case ERROR: return "load_failed";
            default:
                if (readiness == Readiness.READY && (lastEvent.equals("network") || lastEvent.equals("no_inventory"))) return "ready";
                if (!lastEvent.isEmpty()) return lastEvent;
                if (readiness == Readiness.LOADING) return "loading";
                if (readiness == Readiness.DISABLED) return "disabled";
                return "ready";
        }
    }
}
