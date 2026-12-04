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

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.IsolatedTestMode;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.Soundtrack;
import com.shatteredpixel.shatteredpixeldungeon.services.ads.RewardedAds;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.IsolatedSoldierPresets;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.watabou.noosa.ui.Component;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.effects.BannerSprites;
import com.shatteredpixel.shatteredpixeldungeon.effects.Fireball;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSaveNotice;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndVictoryCongrats;
import com.watabou.glwrap.Blending;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.GameMath;
import com.watabou.utils.PlatformSupport.PracticeMode;
import com.watabou.utils.RectF;


public class TitleScene extends PixelScene {

	private static final boolean SHOW_DEVELOPER_BUTTONS = false;

	private Image title;
	private Fireball leftFB;
	private Fireball rightFB;
	private Image signs;

	private StyledButton btnPlay;
	private StyledButton btnSkills;
    private StyledButton btnBuild;
    private StyledButton btnFusion;
	private StyledButton btnExchange;
	private StyledButton btnTest;
	private StyledButton btnRankings;
	private StyledButton btnJournal;
	private StyledButton btnMusic;
	private StyledButton btnSettings;
	private StyledButton btnAbout;
	private IsolatedTestMode.Session testSession;
	private TestPresetFlow testFlow;
	private boolean practiceEntry;
	private Window practiceWait;

	private BitmapText version;
	private IconButton btnFade;
	private ExitButton btnExit;

    /** Shared native entry button: no intermediate mode chooser. */
    protected StyledButton createPracticeButton(int textSize) {
        return new StyledButton(Chrome.Type.GREY_BUTTON_TR, Messages.get(TitleScene.class, "practice"), textSize) {
				@Override protected void onClick() {
					if (Game.scene() == TitleScene.this && !Game.switchingScene()
							&& Game.platform.supportsPractice(com.watabou.utils.PlatformSupport.PracticeMode.TUTORIAL)) {
                        Game.platform.startPractice(com.watabou.utils.PlatformSupport.PracticeMode.TUTORIAL);
					}
				}
			};
    }

    private static boolean buildEntryAvailable() {
        return SHOW_DEVELOPER_BUTTONS && DeviceCompat.isDebug()
                && Game.platform.supportsPractice(com.watabou.utils.PlatformSupport.PracticeMode.BUILD_TEST);
    }

    protected StyledButton createBuildButton() {
        return createTestButton("build_test", PracticeMode.BUILD_TEST);
    }

    protected StyledButton createFusionButton() {
        return createTestButton("fusion_test", PracticeMode.FUSION_TEST);
    }

    private StyledButton createTestButton(String label, PracticeMode mode) {
        return new StyledButton(Chrome.Type.GREY_BUTTON_TR, Messages.get(TitleScene.class, label), 7) {
            @Override protected void onClick() {
                if (active && Game.scene() == TitleScene.this && !Game.switchingScene()
                        && practiceWait == null && !Game.platform.practiceActive()
                        && DeviceCompat.isDebug()
                        && Game.platform.supportsPractice(mode)) {
                    Game.platform.startPractice(mode);
                }
            }
        };
    }

	/** Display-only route, owned by this live title and blocked while practice owns input. */
	protected StyledButton createSkillsButton(int textSize) {
		return new StyledButton(Chrome.Type.GREY_BUTTON_TR, Messages.get(TitleScene.class, "skills"), textSize) {
			@Override protected void onClick() {
				if (active && Game.scene() == TitleScene.this && !Game.switchingScene()
						&& practiceWait == null && !Game.platform.practiceActive()) {
					ShatteredPixelDungeon.switchNoFade(SkillReviewScene.class);
				}
			}
		};
	}

	protected StyledButton createMusicButton() {
		return new StyledButton(Chrome.Type.GREY_BUTTON_TR, Messages.get(TitleScene.class, "music"), 7) {
			@Override protected void onClick() {
				if (active && Game.scene() == TitleScene.this && !Game.switchingScene()
						&& practiceWait == null && !Game.platform.practiceActive()) {
					ShatteredPixelDungeon.switchNoFade(MusicScene.class);
				}
			}
		};
	}

	@Override
	public void create() {
		
		super.create();
		schedulePracticeEntry();


		playTitleMusic();

		uiCamera.visible = false;
		
		int w = Camera.main.width;
		int h = Camera.main.height;

		RectF insets = getCommonInsets();

		TitleBackground BG = new TitleBackground( w, h );
		add( BG );

		w -= insets.left + insets.right;
		h -= insets.top + insets.bottom;

		title = BannerSprites.get( landscape() ? BannerSprites.Type.TITLE_LAND : BannerSprites.Type.TITLE_PORT);
		add( title );

		practiceEntry = !IsolatedTestMode.menuAvailable() && Game.platform.supportsPractice(
				com.watabou.utils.PlatformSupport.PracticeMode.TUTORIAL);
		final int rows = practiceEntry || SHOW_DEVELOPER_BUTTONS ? 4 : 3;
		final int BTN_HEIGHT = 20;
		float topRegion = Math.max(title.height - 6, h*0.45f);
		topRegion = Math.max(title.height - 6, Math.min(topRegion, h - rows*BTN_HEIGHT - 24));

		title.x = insets.left + (w - title.width()) / 2f;
		title.y = insets.top + 2 + (topRegion - title.height()) / 2f;

		align(title);

		if (landscape()){
			leftFB = placeTorch(title.x + 30, title.y + 35);
			rightFB = placeTorch(title.x + title.width - 30, title.y + 35);
		} else {
			leftFB = placeTorch(title.x + 16, title.y + 70);
			rightFB = placeTorch(title.x + title.width - 16, title.y + 70);
		}

		signs = new Image(BannerSprites.get( landscape() ? BannerSprites.Type.TITLE_GLOW_LAND : BannerSprites.Type.TITLE_GLOW_PORT)){
			private float time = 0;
			@Override
			public void update() {
				super.update();
				am = Math.max(0f, (float)Math.sin( time += Game.elapsed ));
				am = Math.min(am, title.am);
				if (time >= 1.5f*Math.PI) time = 0;
			}
			@Override
			public void draw() {
				Blending.setLightMode();
				super.draw();
				Blending.setNormalMode();
			}
		};
		signs.x = title.x + (title.width() - signs.width())/2f;
		signs.y = title.y;
		add( signs );

		final Chrome.Type GREY_TR = Chrome.Type.GREY_BUTTON_TR;
		
		boolean exchangeEntry = practiceEntry && Game.platform.supportsPractice(PracticeMode.EXCHANGE_TEST)
				&& DeviceCompat.isDebug();
		int entryTextSize = buildEntryAvailable() ? 7 : 9;
		btnPlay = new StyledButton(GREY_TR, Messages.get(this, "enter"), exchangeEntry ? 7 : entryTextSize){
			@Override
			protected void onClick() {
				enterDungeon(false);
			}
			
			@Override
			protected boolean onLongClick() {
				//making it easier to start runs quickly while debugging
				if (DeviceCompat.isDebug()) {
					enterDungeon(true);
					return true;
				}
				return super.onLongClick();
			}
		};
		btnPlay.icon(Icons.get(Icons.ENTER));
		add(btnPlay);

		testSession = IsolatedTestMode.captureSession();
		if (SHOW_DEVELOPER_BUTTONS && testSession != null) {
			btnTest = new StyledButton(GREY_TR, Messages.get(this, "test_menu")){
				@Override
				protected void onClick() {
					showTestRouteSelection();
				}
			};
			btnTest.icon(Icons.get(Icons.CHALLENGE_GREY));
			add(btnTest);
		}

		if (practiceEntry) {
			btnTest = createPracticeButton(entryTextSize);
			btnTest.icon(Icons.SCROLL_COLOR.get());
			add(btnTest);
		}

		if (SHOW_DEVELOPER_BUTTONS) {
			btnSkills = createSkillsButton(entryTextSize);
			btnSkills.icon(new TalentIcon(TalentIcon.SOUL_ENERGY));
			add(btnSkills);
		}
		if (exchangeEntry) {
			btnExchange = createTestButton("exchange_test", PracticeMode.EXCHANGE_TEST);
			add(btnExchange);
		}
        if (practiceEntry && buildEntryAvailable()) {
            btnBuild = createBuildButton();
            // Text-only labels keep all three routes readable in the minimum portrait width.
            btnTest.icon(null);
            btnSkills.icon(null);
            add(btnBuild);
            btnFusion = createFusionButton();
            add(btnFusion);
        }

		btnRankings = new StyledButton(GREY_TR,Messages.get(this, "rankings"), 7){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade( RankingsScene.class );
			}
		};
		btnRankings.icon(Icons.RANKINGS.get());
		add(btnRankings);
		Dungeon.daily = Dungeon.dailyReplay = false;

		btnJournal = new StyledButton(GREY_TR, Messages.get(this, "journal"), 7){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade( JournalScene.class );
			}
		};
		btnJournal.icon(Icons.JOURNAL.get());
		add(btnJournal);
		btnMusic = createMusicButton();
		btnMusic.icon(Icons.AUDIO.get());
		add(btnMusic);

		btnSettings = new SettingsButton(GREY_TR, Messages.get(this, "settings"));
		add(btnSettings);

		btnAbout = new StyledButton(GREY_TR, Messages.get(this, "about")){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchScene( AboutScene.class );
			}
		};
		btnAbout.icon(Icons.INFO.get());
		add(btnAbout);
		
		int GAP = (int)(h - topRegion - rows*BTN_HEIGHT)/rows;
		GAP /= landscape() ? 3 : 5;
		GAP = Math.max(GAP, 2);

		float buttonAreaWidth = landscape() ? PixelScene.MIN_WIDTH_L-6 : PixelScene.MIN_WIDTH_P-2;
		float btnAreaLeft = insets.left + (w - buttonAreaWidth) / 2f;
		float menuTop = insets.top + topRegion + GAP;
		if (btnSkills == null) {
			layoutPlayerMenu(btnAreaLeft, menuTop, buttonAreaWidth, GAP, btnPlay, btnTest,
					btnRankings, btnJournal, btnMusic, btnSettings, btnAbout);
		} else {
			layoutSkillsMenu(practiceEntry, btnAreaLeft, menuTop, buttonAreaWidth, GAP,
					btnPlay, btnTest, btnSkills, btnRankings, btnJournal, btnSettings, btnAbout);
			layoutButtonRow(btnAreaLeft, btnRankings.top(), buttonAreaWidth, btnRankings, btnJournal, btnMusic);
			if (btnBuild != null) {
				layoutBuildRow(btnTest.left(), btnTest.top(), buttonAreaWidth, btnTest, btnSkills, btnBuild);
			}
		}
		if (btnExchange != null || btnFusion != null) {
			btnPlay.icon(null);
			if (btnExchange != null && btnFusion != null) {
				layoutBuildRow(btnAreaLeft, btnPlay.top(), buttonAreaWidth, btnPlay, btnFusion, btnExchange);
			} else {
				layoutButtonRow(btnAreaLeft, btnPlay.top(), buttonAreaWidth, btnPlay,
						btnExchange != null ? btnExchange : btnFusion);
			}
		}

		version = new BitmapText( "v" + Game.version, pixelFont);
		version.measure();
		version.hardlight( 0x888888 );
		version.x = insets.left + w - version.width() - (DeviceCompat.isDesktop() ? 4 : 8);
		version.y = insets.top + h - version.height() - (DeviceCompat.isDesktop() ? 2 : 4);
		add( version );

		btnFade = new IconButton(Icons.CHEVRON.get()){
			@Override
			protected void onClick() {
				enable(false);
				parent.add(new Tweener(parent, 0.5f) {
					@Override
					protected void updateValues(float progress) {
						if (!btnFade.active) {
							uiAlpha = 1 - progress;
							updateFade();
						}
					}
				});
			}
		};
		btnFade.icon().originToCenter();
		btnFade.icon().angle = 180f;
		btnFade.setRect(btnAreaLeft + (buttonAreaWidth-16)/2, camera.main.height - 16 - insets.bottom, 16, 16);
		add(btnFade);

		PointerArea fadeResetter = new PointerArea(0, 0, Camera.main.width, Camera.main.height){
			@Override
			public boolean onSignal(PointerEvent event) {
				if (event != null && event.type == PointerEvent.Type.UP && !btnPlay.active){
					parent.add(new Tweener(parent, 0.5f) {
						@Override
						protected void updateValues(float progress) {
							uiAlpha = progress;
							updateFade();
							if (progress >= 1){
								btnFade.enable(true);
							}
						}
					});
				}
				return false;
			}
		};
		add(fadeResetter);

		if (DeviceCompat.isDesktop()) {
			btnExit = new ExitButton();
			btnExit.setPos( w - btnExit.width(), 0 );
			add( btnExit );
		}

		Badges.loadGlobal();
		if (Badges.isUnlocked(Badges.Badge.VICTORY) && !SPDSettings.victoryNagged()) {
			SPDSettings.victoryNagged(true);
			add(new WndVictoryCongrats());
		}

		showPracticeWait();
		fadeIn();
	}

	void enterDungeon(boolean quickStart) {
		if (Game.platform.usesExpiringIPhoneWebStorage() && !SPDSettings.saveNoticeRead()) {
			addToFront(new WndSaveNotice() {
				@Override
				protected void onSelect(int index) {
					SPDSettings.acknowledgeSaveNotice();
					startDungeon(quickStart);
				}
			});
		} else {
			startDungeon(quickStart);
		}
	}

	private void startDungeon(boolean quickStart) {
		if (quickStart || GamesInProgress.checkAll().isEmpty()) {
			GamesInProgress.selectedClass = null;
			GamesInProgress.curSlot = 1;
			ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
		} else {
			ShatteredPixelDungeon.switchNoFade(StartScene.class);
		}
	}

	/** Restore the title theme after returning from the soundtrack. */
	static void playTitleMusic() {
		Soundtrack.TITLE.loop();
	}

	/** Shared by the real title and headless geometry tests. */
	static void layoutMenu(boolean landscape, float left, float top, float width, float gap,
			Component play, Component test, Component rankings, Component journal,
			Component settings, Component about) {
		final float height = 20;
		float half = (width - 2) / 2;
		play.setRect(left, top, test == null ? width : half, height);
		if (test != null) test.setRect(play.right() + 2, top, half, height);
		float row = play.bottom() + gap;
		rankings.setRect(left, row, half, height);
		journal.setRect(rankings.right() + 2, row, half, height);
		row = rankings.bottom() + gap;
		settings.setRect(left, row, half, height);
		about.setRect(settings.right() + 2, row, half, height);
	}

	/** Keep icon and label together, including at the minimum portrait width. */
	static void layoutPlayerMenu(float left, float top, float width, float gap,
			Component play, Component tutorial, Component rankings, Component journal,
			Component music, Component settings, Component about) {
		if (tutorial != null) {
			play.setRect(left, top, width, 20);
			top = play.bottom() + gap;
		}
		layoutMenu(false, left, top, width, gap, tutorial != null ? tutorial : play,
				rankings, journal, music, settings, about);
	}

	/** Practice gets a full row unless the developer shortcuts share it. */
	static void layoutSkillsMenu(boolean practice, float left, float top, float width, float gap,
			Component play, Component test, Component skills, Component rankings, Component journal,
			Component settings, Component about) {
		if (!practice && skills == null) {
			layoutMenu(false, left, top, width, gap, play, test, rankings, journal, settings, about);
			return;
		}
		layoutMenu(false, left, top + 20 + gap, width, gap,
				practice ? test : skills, practice ? skills : null, rankings, journal, settings, about);
		float half = (width - 2) / 2;
		play.setRect(left, top, test != null && !practice ? half : width, 20);
		if (test != null && !practice) test.setRect(play.right() + 2, top, half, 20);
	}

    static void layoutBuildRow(float left, float top, float width,
            StyledButton practice, StyledButton skills, StyledButton build) {
        float labels = practice.reqWidth() + skills.reqWidth() + build.reqWidth();
        float padding = (width - 4 - labels) / 3;
        practice.setRect(left, top, practice.reqWidth() + padding, 20);
        skills.setRect(practice.right() + 2, top, skills.reqWidth() + padding, 20);
        build.setRect(skills.right() + 2, top, width - (skills.right() + 2 - left), 20);
    }

	/** Share a row in proportion to each button's icon and label width. */
	static void layoutButtonRow(float left, float top, float width, StyledButton... buttons) {
		float required = 0;
		for (StyledButton button : buttons) required += button.reqWidth() + 6;
		float available = width - 2 * (buttons.length - 1);
		float next = left;
		for (StyledButton button : buttons) {
			float share = (button.reqWidth() + 6) / required;
			button.multiline = true;
			button.setRect(next, top, available * share, 20);
			next = button.right() + 2;
		}
	}

	protected void schedulePracticeEntry() {
        if (Game.platform.supportsPractice(com.watabou.utils.PlatformSupport.PracticeMode.TUTORIAL)
                && com.shatteredpixel.shatteredpixeldungeon.TutorialProgress.scheduleInitialEntry()) {
            ShatteredPixelDungeon.runOnRenderThread(() -> Game.platform.startPractice(
                    com.watabou.utils.PlatformSupport.PracticeMode.TUTORIAL));
        } else {
            RewardedAds.controller().setNeeded(true, false);
        }
	}

	/** Called immediately at child launch so queued parent input cannot navigate away. */
	public void showPracticeWait() {
		if (!Game.platform.practiceActive() || practiceWait != null) return;
		practiceWait = new WndMessage(Messages.get(TitleScene.class, "practice_wait")) {
			@Override public void onBackPressed() { }
			@Override public void update() {
				super.update();
				if (!Game.platform.practiceActive()) { hide(); practiceWait = null; }
			}
		};
		addToFront(practiceWait);
	}

	@Override public void update() {
		showPracticeWait();
		super.update();
	}

	private float uiAlpha;

	public void updateFade() {
		float alpha = GameMath.gate(0f, uiAlpha, 1f);

		title.am = alpha;
		leftFB.am = alpha;
		rightFB.am = alpha;
		//signs.am = alpha; handles this itself

		btnPlay.enable(alpha != 0);
		if (btnSkills != null) btnSkills.enable(alpha != 0);
        if (btnFusion != null) btnFusion.enable(alpha != 0 && !Game.platform.practiceActive());
        if (btnExchange != null) btnExchange.enable(alpha != 0 && !Game.platform.practiceActive());
        if (btnBuild != null) btnBuild.enable(alpha != 0 && !Game.platform.practiceActive());
		if (btnTest != null) btnTest.enable(alpha != 0
				&& (practiceEntry ? Game.platform.supportsPractice(
				com.watabou.utils.PlatformSupport.PracticeMode.TUTORIAL)
				: IsolatedTestMode.sessionActive(testSession)));
		btnRankings.enable(alpha != 0);
		btnJournal.enable(alpha != 0);
		btnMusic.enable(alpha != 0);
		btnSettings.enable(alpha != 0);
		btnAbout.enable(alpha != 0);

		btnPlay.alpha(alpha);
		if (btnSkills != null) btnSkills.alpha(alpha);
        if (btnFusion != null) btnFusion.alpha(alpha);
        if (btnExchange != null) btnExchange.alpha(alpha);
        if (btnBuild != null) btnBuild.alpha(alpha);
		if (btnTest != null) btnTest.alpha(alpha);
		btnRankings.alpha(alpha);
		btnJournal.alpha(alpha);
		btnMusic.alpha(alpha);
		btnSettings.alpha(alpha);
		btnAbout.alpha(alpha);

		version.alpha(alpha);
		btnFade.icon().alpha(alpha);
		if (btnExit != null){
			btnExit.enable(alpha != 0);
			btnExit.icon().alpha(alpha);
		}

	}

	static boolean isTestMenuAvailable() {
		return IsolatedTestMode.menuAvailable();
	}

	static boolean runTestMenuAction( Runnable action ) {
		return IsolatedTestMode.runMenuAction(action);
	}

	/** A title-owned flow invalidated by navigation, replacement, cancel, or the first start. */
	final class TestPresetFlow {
		final IsolatedTestMode.Session session = testSession;
		final Hero titleHero = Dungeon.hero;
		int step;
		boolean closed;

		boolean active() {
			return !closed && testFlow == this && Game.scene() == TitleScene.this
					&& !Game.switchingScene() && Dungeon.hero == titleHero
					&& IsolatedTestMode.sessionActive(session);
		}
		void run( Runnable action ) {
			IsolatedTestMode.runSessionAction(session, () -> { if (active()) action.run(); });
		}
		void select( int expectedStep, Runnable action ) {
			run(() -> { if (step == expectedStep) { step++; action.run(); } });
		}
		void cancel() { closed = true; }
	}

	private void showTestRouteSelection() {
		if (testFlow != null) testFlow.cancel();
		TestPresetFlow flow = testFlow = new TestPresetFlow();
		flow.run(() -> showTestOptions(flow, Messages.get(this, "test_menu"),
				Messages.get(this, "test_menu_route_desc"), new String[]{
				Messages.get(this, "test_menu_ordinary"), Messages.get(this, "test_menu_soldier"),
				Messages.get(this, "test_menu_close")}, index -> {
			if (index == 0) showTestSubclassSelection(flow);
			else if (index == 1) showTestAbilitySelection(flow, HeroSubClass.SOULBINDER, true);
			else flow.cancel();
		}));
	}

	private void showTestSubclassSelection( TestPresetFlow flow ) {
		HeroSubClass[] choices = HeroClass.SOULCASTER.subClasses();
		String[] options = new String[choices.length + 1];
		for (int i = 0; i < choices.length; i++) options[i] = choices[i].title();
		options[choices.length] = Messages.get(this, "test_menu_close");
		showTestOptions(flow, Messages.get(this, "test_menu_subclass"),
				Messages.get(this, "test_menu_desc"), options, index -> {
			if (index >= 0 && index < choices.length) showTestAbilitySelection(flow, choices[index], false);
			else flow.cancel();
		});
	}

	private void showTestAbilitySelection( TestPresetFlow flow, HeroSubClass subClass, boolean soldier ) {
		ArmorAbility[] choices = HeroClass.SOULCASTER.armorAbilities();
		String[] options = new String[choices.length + 1];
		for (int i = 0; i < choices.length; i++) options[i] = choices[i].name();
		options[choices.length] = Messages.get(this, "test_menu_close");
		showTestOptions(flow, Messages.get(this, "test_menu_ability"),
				Messages.get(this, "test_menu_ability_desc", subClass.title()), options, index -> {
			if (index < 0 || index >= choices.length) { flow.cancel(); return; }
			if (soldier) showTestSpeciesSelection(flow, choices[index], 0);
			else showTestPresetConfirmation(flow, subClass, choices[index], null);
		});
	}

	static final int TEST_SPECIES_PAGE_SIZE = 5;

	private void showTestSpeciesSelection( TestPresetFlow flow, ArmorAbility ability, int page ) {
		int speciesCount = IsolatedSoldierPresets.presets().size() / 4;
		int first = page * TEST_SPECIES_PAGE_SIZE;
		if (page < 0 || first >= speciesCount) { flow.cancel(); return; }
		int count = Math.min(TEST_SPECIES_PAGE_SIZE, speciesCount - first);
		int pageCount = (speciesCount + TEST_SPECIES_PAGE_SIZE - 1) / TEST_SPECIES_PAGE_SIZE;
		IsolatedSoldierPresets.Preset[] rows = new IsolatedSoldierPresets.Preset[count];
		String[] options = new String[count + 3];
		for (int i = 0; i < count; i++) {
			rows[i] = IsolatedSoldierPresets.presets().get((first + i) * 4);
			options[i] = rows[i].sourceName();
		}
		options[count] = Messages.get(this, "test_menu_previous");
		options[count + 1] = Messages.get(this, "test_menu_next");
		options[count + 2] = Messages.get(this, "test_menu_close");
		showTestOptions(flow, Messages.get(this, "test_menu_species"),
				Messages.get(this, "test_menu_page", page + 1, pageCount),
				options, index -> {
			if (index >= 0 && index < count) showTestRankSelection(flow, ability, rows[index]);
			else if (index == count) showTestSpeciesSelection(flow, ability, (page + pageCount - 1) % pageCount);
			else if (index == count + 1) showTestSpeciesSelection(flow, ability, (page + 1) % pageCount);
			else flow.cancel();
		});
	}

	private void showTestRankSelection( TestPresetFlow flow, ArmorAbility ability,
			IsolatedSoldierPresets.Preset species ) {
		String[] options = new String[5];
		for (int rank = 0; rank <= 3; rank++) options[rank] = Messages.get(this, "test_menu_rank_value", rank);
		options[4] = Messages.get(this, "test_menu_close");
		showTestOptions(flow, Messages.get(this, "test_menu_rank"), species.sourceName(), options, rank -> {
			if (rank >= 0 && rank <= 3) showTestPresetConfirmation(flow, HeroSubClass.SOULBINDER, ability,
					IsolatedSoldierPresets.require(species.species(), rank));
			else flow.cancel();
		});
	}

	private void showTestPresetConfirmation( TestPresetFlow flow, HeroSubClass subClass,
			ArmorAbility ability,
			IsolatedSoldierPresets.Preset soldier ) {
		IsolatedTestPresetController.PresetSelection selection =
				IsolatedTestPresetController.confirmSelection(flow.session, subClass, ability.getClass(),
						IsolatedTestPresetController.parseSeed("26"), soldier);
		String description = Messages.get(this, "test_menu_confirm_desc",
				selection.scenarioId(), selection.presetId(), subClass.title(), ability.name(),
				selection.challengeValue(), selection.checkoutIdentity());
		if (soldier != null) description += "\n\n" + Messages.get(this, "test_menu_soldier_confirm",
				soldier.sourceName(), soldier.rank(), soldier.id());
		showTestOptions(flow, Messages.get(this, "test_menu_confirm"), description,
				new String[]{Messages.get(this, "test_menu_start"), Messages.get(this, "test_menu_close")}, index -> {
			if (index != 0) { flow.cancel(); return; }
			IsolatedTestPresetController.StartResult result =
					IsolatedTestPresetController.prepareStart(flow.session, selection);
			flow.cancel();
			if (result == IsolatedTestPresetController.StartResult.READY) Game.switchScene(InterlevelScene.class);
			else if (result != IsolatedTestPresetController.StartResult.STALE) addToFront(new WndMessage(
					Messages.get(this, result == IsolatedTestPresetController.StartResult.NO_UNUSED_SLOT
							? "test_menu_slots_full" : "test_menu_settings_changed")));
		});
	}

	/** Isolated-only scrolling options keep species pages and full confirmation readable on short screens. */
	private static final class TestOptionsWindow extends Window {
		private final TestPresetFlow flow;
		private ScrollPane scroll;
		private TestOptionsWindow( TestPresetFlow flow ) { this.flow = flow; }
		@Override public void onBackPressed() { flow.cancel(); super.onBackPressed(); }
		@Override public void resize( int width, int height ) {
			super.resize(width, height);
			if (scroll != null) scroll.setRect(0, 0, width, height);
		}
		@Override public void offset( int x, int y ) {
			super.offset(x, y);
			if (scroll != null) scroll.setRect(0, 0, width, height);
		}
	}

	private void showTestOptions( TestPresetFlow flow, String title, String message,
			String[] options, java.util.function.IntConsumer selected ) {
		if (!flow.active()) return;
		int step = ++flow.step;
		TestOptionsWindow window = new TestOptionsWindow(flow);
		int width = Math.max(1, Math.min(200, (int)uiCamera.width - 20));
		Component content = new Component();
		RenderedTextBlock heading = renderTextBlock(title, 9);
		heading.hardlight(Window.TITLE_COLOR);
		heading.maxWidth(width);
		content.add(heading);
		RenderedTextBlock body = renderTextBlock(message, 6);
		body.maxWidth(width);
		body.setPos(0, heading.bottom() + 4);
		content.add(body);
		float y = body.bottom() + 4;
		for (int i = 0; i < options.length; i++) {
			final int index = i;
			RedButton button = new RedButton(options[i]) {
				@Override protected void onClick() {
					flow.select(step, () -> { window.hide(); selected.accept(index); });
				}
			};
			button.multiline = true;
			button.setRect(0, y, width, 20);
			button.setRect(0, y, width, Math.max(20, button.reqHeight()));
			content.add(button);
			y = button.bottom() + 2;
		}
		content.setSize(width, y);
		ScrollPane scroll = new ScrollPane(content);
		window.scroll = scroll;
		window.add(scroll);
		int height = Math.max(1, Math.min((int)y, Math.min(140, (int)uiCamera.height - 30)));
		window.resize(width, height);
		addToFront(window);
	}

	@Override
	public void destroy() {
		if (testFlow != null) testFlow.cancel();
		super.destroy();
	}

	private Fireball placeTorch(float x, float y ) {
		Fireball fb = new Fireball();
		fb.x = x - fb.width()/2f;
		fb.y = y - fb.height();

		align(fb);
		add( fb );
		return fb;
	}

	private static class SettingsButton extends StyledButton {

		public SettingsButton( Chrome.Type type, String label ){
			super(type, label);
			icon(Icons.get(Icons.PREFS));
		}

		@Override
		protected void onClick() {
			ShatteredPixelDungeon.scene().add(new WndSettings());
		}
	}

}
