package com.prisonofraeun;

import com.prisonofraeun.RaeunConfig.Highlight;
import com.prisonofraeun.RaeunPlugin.Kind;
import java.util.Map;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class HighlightTest
{
	private static final int SHARED_GAP = 63928;
	private static final int FAST_GAP = 63930;
	private static final int NEEDED_SLOW_GAP = 63573;
	private static final int SLOW_GAP = 63577;
	private static final int BOARDS = 63584;
	private static final int CHARGED = 63586;
	private static final int PILLAR_SHORTCUT = 63936;
	private static final int MAST = 63616;
	private static final int STONE = 63486;
	private static final int LINE_STONE = 63596;
	private static final int LINE_END = 63572;

	@Test
	public void allOutlinesEverything()
	{
		for (Kind kind : Kind.values())
		{
			assertTrue(RaeunPlugin.outlined(Highlight.ALL, kind, SHARED_GAP, false));
		}
	}

	@Test
	public void fastHidesOnlyTheSlowGaps()
	{
		assertFalse(RaeunPlugin.outlined(Highlight.FAST, Kind.SLOW, SLOW_GAP, false));
		assertTrue(RaeunPlugin.outlined(Highlight.FAST, Kind.FAST, BOARDS, false));
		assertTrue(RaeunPlugin.outlined(Highlight.FAST, Kind.CHARGED, CHARGED, false));
		assertTrue(RaeunPlugin.outlined(Highlight.FAST, Kind.OBSTACLE, SHARED_GAP, false));
		assertTrue(RaeunPlugin.outlined(Highlight.FAST, Kind.STONE, STONE, false));
	}

	@Test
	public void slowKeepsSharedAndSlowOnly()
	{
		assertTrue(RaeunPlugin.outlined(Highlight.SLOW, Kind.SLOW, NEEDED_SLOW_GAP, false));
		// Gaps that only speed the slow route up are left out.
		assertFalse(RaeunPlugin.outlined(Highlight.SLOW, Kind.SLOW, SLOW_GAP, false));
		assertFalse(RaeunPlugin.outlined(Highlight.SLOW, Kind.FAST, FAST_GAP, false));
		assertTrue(RaeunPlugin.outlined(Highlight.SLOW, Kind.OBSTACLE, SHARED_GAP, false));
		// Only the first stone of the line needs a click on the slow route.
		assertTrue(RaeunPlugin.outlined(Highlight.SLOW, Kind.OBSTACLE, LINE_STONE, true));
		assertFalse(RaeunPlugin.outlined(Highlight.SLOW, Kind.OBSTACLE, LINE_STONE, false));
		assertFalse(RaeunPlugin.outlined(Highlight.SLOW, Kind.FAST, LINE_END, false));
		assertTrue(RaeunPlugin.outlined(Highlight.FAST, Kind.OBSTACLE, LINE_STONE, false));
		assertTrue(RaeunPlugin.outlined(Highlight.ALL, Kind.FAST, LINE_END, false));
		assertFalse(RaeunPlugin.outlined(Highlight.SLOW, Kind.STONE, STONE, false));
		assertFalse(RaeunPlugin.outlined(Highlight.SLOW, Kind.FAST, BOARDS, false));
		assertFalse(RaeunPlugin.outlined(Highlight.SLOW, Kind.FAST, PILLAR_SHORTCUT, false));
		assertFalse(RaeunPlugin.outlined(Highlight.SLOW, Kind.CHARGED, CHARGED, false));
		// Charged jumps away from the course are not part of either route.
		assertTrue(RaeunPlugin.outlined(Highlight.SLOW, Kind.CHARGED, MAST, false));
	}

	@Test
	public void anUnknownSavedChoiceFallsBackToAll()
	{
		assertTrue(RaeunPlugin.outlined(null, Kind.SLOW, SLOW_GAP, false));
	}

	@Test
	public void tracksEveryPieceOfDebrisAndTheShipwrecks()
	{
		Map<Integer, Kind> kinds = RaeunPlugin.courseKinds();
		for (int id = 63486; id <= 63569; id++)
		{
			assertEquals(Kind.STONE, kinds.get(id));
		}
		assertEquals(Kind.OBSTACLE, kinds.get(63928));
		assertEquals(Kind.FAST, kinds.get(63930));
		assertEquals(Kind.FAST, kinds.get(63931));
		assertEquals(Kind.OBSTACLE, kinds.get(63932));
		assertEquals(Kind.FAST, kinds.get(63933));
		assertEquals(Kind.FAST, kinds.get(63934));
		assertEquals(Kind.FAST, kinds.get(63936));
	}

	@Test
	public void ignoresIdsNowUsedByTheChristmasEvent()
	{
		Map<Integer, Kind> kinds = RaeunPlugin.courseKinds();
		for (int id : new int[]{63574, 63575, 63576, 63578, 63579, 63580, 63589, 63595})
		{
			assertFalse(kinds.containsKey(id));
		}
	}

	@Test
	public void onlyThePrisonCounts()
	{
		assertTrue(RaeunPlugin.inPrison(2722, 10489));
		assertTrue(RaeunPlugin.inPrison(2746, 10561));
		assertTrue(RaeunPlugin.inPrison(2680, 10545));
		assertTrue(RaeunPlugin.inPrison(2760, 10514));
		// Varrock
		assertFalse(RaeunPlugin.inPrison(3210, 3438));
	}
}
