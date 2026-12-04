package com.shatteredpixel.shatteredpixeldungeon.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.PracticeSession;
import com.watabou.utils.FilePreferences;
import com.watabou.utils.PersistenceIsolation;
import com.watabou.utils.PlatformSupport.PracticeMode;

import java.io.File;
import java.nio.file.Files;
import java.util.GregorianCalendar;

import org.junit.Test;

public class TutorialHolidayTest {

	@Test
	public void tutorialAlwaysUsesEverydayItems() throws Exception {
		File root = Files.createTempDirectory("tutorial-holiday").toFile().getCanonicalFile();
		Holiday.clearCachedHoliday();
		try (PersistenceIsolation.Scope scope = PersistenceIsolation.install(root, FilePreferences::new)) {
			PracticeSession.installResult(scope, PracticeMode.TUTORIAL, result -> { });
			assertTrue(PracticeSession.tutorialRuntime());
			assertEquals(Holiday.NONE, Holiday.getCurrentHoliday());
		}
		// After the tutorial runtime ends, the date decides again.
		Holiday.clearCachedHoliday();
		assertEquals(Holiday.getHolidayForDate((GregorianCalendar) GregorianCalendar.getInstance()),
				Holiday.getCurrentHoliday());
	}

	@Test
	public void birthdayWeekStillAppliesOutsideTutorial() {
		assertEquals(Holiday.PD_BIRTHDAY, Holiday.getHolidayForDate(new GregorianCalendar(2026, 11, 1)));
	}
}
