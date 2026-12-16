package com.prisonofraeun;

import com.google.inject.Provides;
import java.awt.Color;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Player;
import net.runelite.api.Renderable;
import net.runelite.api.Point;
import net.runelite.api.Scene;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.TileObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.DecorativeObjectDespawned;
import net.runelite.api.events.DecorativeObjectSpawned;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.GroundObjectDespawned;
import net.runelite.api.events.GroundObjectSpawned;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.WallObjectDespawned;
import net.runelite.api.events.WallObjectSpawned;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.callback.Hooks;
import net.runelite.client.chat.ChatColorType;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.PluginChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.agility.AgilityPlugin;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@PluginDescriptor(
	name = "Prison of Raeun",
	description = "Shows you the quickest way through the Prison of Raeun, tells you how many clicks each charged jump needs, and keeps track of your laps, XP and loot",
	tags = {"agility", "raeun", "graveyard", "prison", "course", "lap", "marks"}
)
public class RaeunPlugin extends Plugin
{
	private static final Logger LOG = LoggerFactory.getLogger(RaeunPlugin.class);
	static final int START = 63570;
	static final int FINAL_JUMP = 63583;
	// The line of stones after the second gap. Clicking the first one carries you across the whole line.
	static final int LINE_STONE = 63596;
	// Obstacles both routes pass. The shipwrecks (63928 and up) go away once you are past them.
	private static final int[] SHARED = {START, 63928, 63932, FINAL_JUMP, LINE_STONE, 63597};
	private static final int[] SLOW_GAPS = {63573, 63577, 63581, 63582};
	// Slow route gaps that save a little time but are never needed to finish a lap.
	private static final int[] OPTIONAL_GAPS = {63577, 63581};
	// Obstacles only the fast route uses.
	private static final int[] FAST_GAPS = {63571, 63572, 63930, 63931, 63933, 63934, 63584, 63936, 63593, 63594};
	// The prison itself. Jagex hands old object ids to new scenery, so an id only counts in here.
	private static final int WEST = 2670;
	private static final int EAST = 2770;
	private static final int SOUTH = 10480;
	private static final int NORTH = 10570;
	static final String VERSION = "1.5.1";
	private static final String VERSION_KEY = "lastSeenVersion";
	// The first version to record what you last ran. Before it, an update and a new install look the same.
	private static final String FIRST_RECORDED = "1.4.1";
	private static final String UPDATE_NOTE = ": new setting to hide the Agility plugin's outlines while you are in the prison, so obstacles are not outlined twice.";
	private static final int OFF_COURSE_TICKS = 5;
	// Played while a jump is being charged. The charge shows on your own health bar, one fifth a click.
	private static final int CHARGE_ANIM = 15256;
	// The jump itself, while the game's bar drains back down.
	private static final int RELEASE_ANIM = 15257;
	static final int MAX_CHARGES = 5;
	// Charged jumps on the course itself, which only the fast route uses.
	private static final int[] COURSE_CHARGED = {63585, 63592};
	private static final String OLD_SLOW_KEY = "showSlowRoute";
	private static final String HIGHLIGHT_KEY = "highlight";
	private static final Pattern LAP_DURATION = Pattern.compile("Lap duration: (?:@\\w+@)?([\\d:.]+)");
	private static final Pattern PERSONAL_BEST = Pattern.compile("Personal best: (?:@\\w+@)?([\\d:.]+)");
	private static final int[][] CHARGED_GAPS = {{63585, 63588}, {63590, 63592}};
	private static final int FIRST_CHARGED_GAP = 63585;
	private static final int[] CHARGED_CLICKS = {2, 4, 3, 2, 0, 2, 4, 2};
	// Three pieces of debris a row, each with its own id. Each one turns into a safe or a fake piece.
	private static final int FIRST_DEBRIS = 63486;
	private static final int LAST_DEBRIS = 63569;
	private static final int SAFE_DEBRIS = 63484;
	private static final int CHEST = 63481;
	private static final int LINE_FIRST_X = 2733;
	private static final int LINE_FIRST_Y = 10512;
	static final int CHEST_THIEVING = 65;

	private static final int SUNKEN_TREASURE = 35033;
	// Lockpick, hair clip, strange old lockpick and its fully charged form.
	private static final int[] LOCKPICK = {1523, 11682, 24738, 24740};
	static final Color WARN = new Color(0xFF, 0x4D, 0x4D);
	private static final int INVENTORY = 93;
	private static final int LAP_FINISH_XP = 900;
	private static final int WHOLE_LAP_XP = 1500;
	private static final int MAX_XP_DROP = 5000;
	private static final int IDLE_TICKS = 300;
	// Old key held game ticks; the new one holds hundredths of a second.
	private static final String BEST_KEY = "bestLap";
	private static final String BEST_CS_KEY = "bestLapCs";

	enum Kind
	{
		OBSTACLE, FAST, SLOW, CHARGED, STONE, CHEST
	}

	static final class Tracked
	{
		final Kind kind;
		boolean lineFirst;

		Tracked(Kind kind)
		{
			this.kind = kind;
		}
	}

	@Inject
	private Client client;
	@Inject
	private ClientThread clientThread;
	@Inject
	private OverlayManager overlayManager;
	@Inject
	private ConfigManager configManager;
	@Inject
	private RaeunConfig config;
	@Inject
	private RaeunSceneOverlay sceneOverlay;
	@Inject
	private RaeunPanelOverlay panelOverlay;
	@Inject
	private RaeunChargeOverlay chargeOverlay;
	@Inject
	private ChatMessageManager chatMessageManager;
	@Inject
	private Hooks hooks;

	private final Hooks.RenderableDrawListener drawListener = this::shouldDraw;

	final Map<TileObject, Tracked> objects = new IdentityHashMap<>();
	private final Map<Integer, Kind> kinds = courseKinds();
	private int offCourseTicks;
	private boolean pendingStart;
	private boolean lapFromStart;
	// Checked on the first game tick, so it also runs when the plugin starts before you log in.
	private boolean updateCheckDue = true;
	// The Agility plugin's outlines while they are hidden, so they can be put back.
	private Overlay agilityOutlines;

	private int lastAgilityXp;
	private int lastThievingXp;
	private int treasureHeld = -1;
	// -1 until the inventory has been seen.
	private int lockpicks = -1;

	int sessionXp;
	int activeTicks;
	int lastXpTick = -1;
	int laps;
	int treasure;

	int lapStartTick = -1;
	// Clicks the jump being charged needs, 0 if unknown.
	int chargeTarget;
	int chargeTargetId;
	int lapXp;
	boolean chestLooted;

	int lastLapCs;
	boolean lastLapWasBest;
	int bestLapCs;

	private int gameLapTick = -1;
	private int ownFinishTick = -1;
	private int bestBeforeFinishCs;
	private int gameLapCs;
	private int gameBestCs;
	private boolean gameNewBest;

	static Map<Integer, Kind> courseKinds()
	{
		Map<Integer, Kind> kinds = new HashMap<>();
		for (int id : SHARED)
		{
			kinds.put(id, Kind.OBSTACLE);
		}
		for (int id : SLOW_GAPS)
		{
			kinds.put(id, Kind.SLOW);
		}
		for (int id : FAST_GAPS)
		{
			kinds.put(id, Kind.FAST);
		}
		for (int[] r : CHARGED_GAPS)
		{
			for (int id = r[0]; id <= r[1]; id++)
			{
				kinds.put(id, Kind.CHARGED);
			}
		}
		for (int id = FIRST_DEBRIS; id <= LAST_DEBRIS; id++)
		{
			kinds.put(id, Kind.STONE);
		}
		kinds.put(CHEST, Kind.CHEST);
		return kinds;
	}

	@Provides
	RaeunConfig provideConfig(ConfigManager manager)
	{
		return manager.getConfig(RaeunConfig.class);
	}

	@Override
	protected void startUp()
	{
		migrateSlowRouteSwitch();
		migrateMergedSwitches();
		loadBest();
		resetSession();
		overlayManager.add(sceneOverlay);
		overlayManager.add(panelOverlay);
		overlayManager.add(chargeOverlay);
		hooks.registerRenderableDrawListener(drawListener);
		clientThread.invoke(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				lastAgilityXp = client.getSkillExperience(Skill.AGILITY);
				lastThievingXp = client.getSkillExperience(Skill.THIEVING);
				treasureHeld = count(client.getItemContainer(INVENTORY), SUNKEN_TREASURE);
				lockpicks = count(client.getItemContainer(INVENTORY), LOCKPICK);
				scanScene();
				updateCheckDue = true;
			}
		});
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(sceneOverlay);
		overlayManager.remove(panelOverlay);
		overlayManager.remove(chargeOverlay);
		hooks.unregisterRenderableDrawListener(drawListener);
		showAgilityOutlines();
		objects.clear();
	}

	void resetSession()
	{
		sessionXp = 0;
		activeTicks = 0;
		lastXpTick = -1;
		laps = 0;
		treasure = 0;
		cancelLap();
		lastLapCs = 0;
		lastLapWasBest = false;
	}

	// Everything tracked sits inside the prison.
	boolean onCourse()
	{
		return !objects.isEmpty();
	}

	static boolean inPrison(int x, int y)
	{
		return x >= WEST && x <= EAST && y >= SOUTH && y <= NORTH;
	}

	// Only its course outlines go. The lap counter is a separate overlay and stays, and none of the Agility settings are touched.
	private void hideAgilityOutlines()
	{
		overlayManager.removeIf(o ->
		{
			if (!(o.getPlugin() instanceof AgilityPlugin) || !"AgilityOverlay".equals(o.getName()))
			{
				return false;
			}
			agilityOutlines = o;
			return true;
		});
	}

	private void showAgilityOutlines()
	{
		if (agilityOutlines != null)
		{
			overlayManager.add(agilityOutlines);
			agilityOutlines = null;
		}
	}

	private boolean agilityOutlinesUnwanted()
	{
		return config.hideAgilityOutlines() && onCourse() && config.highlight() != RaeunConfig.Highlight.NONE
			&& config.outlineStyle() != RaeunConfig.OutlineStyle.LABELS;
	}

	@Subscribe
	public void onPluginChanged(PluginChanged e)
	{
		if (!e.isLoaded() && e.getPlugin() instanceof AgilityPlugin)
		{
			// Switched off while hidden, so there is nothing to put back.
			agilityOutlines = null;
		}
	}

	private void cancelLap()
	{
		lapStartTick = -1;
		lapXp = 0;
		chestLooted = false;
		pendingStart = false;
		lapFromStart = false;
	}

	static int clicksNeeded(int id)
	{
		int i = id - FIRST_CHARGED_GAP;
		return i >= 0 && i < CHARGED_CLICKS.length ? CHARGED_CLICKS[i] : 0;
	}

	// Whether an obstacle is outlined under the chosen setting. The chest has its own switch.
	static boolean outlined(RaeunConfig.Highlight mode, Kind kind, int id, boolean lineFirst)
	{
		if (mode == RaeunConfig.Highlight.NONE)
		{
			return false;
		}
		if (mode == RaeunConfig.Highlight.FAST)
		{
			return kind != Kind.SLOW;
		}
		if (mode == RaeunConfig.Highlight.SLOW)
		{
			if (id == LINE_STONE)
			{
				return lineFirst;
			}
			if (id == OPTIONAL_GAPS[0] || id == OPTIONAL_GAPS[1])
			{
				return false;
			}
			// Only the clicks a lap cannot be finished without. The shortcuts, charged jumps and rows of three stepping stones are fast route only.
			return kind != Kind.FAST && kind != Kind.STONE && !(id >= COURSE_CHARGED[0] && id <= COURSE_CHARGED[1]);
		}
		return true;
	}

	// The old on/off switch for the slow route became the "Fast route" choice.
	private void migrateSlowRouteSwitch()
	{
		String old = configManager.getConfiguration(RaeunConfig.GROUP, OLD_SLOW_KEY);
		if (old == null)
		{
			return;
		}
		if ("false".equals(old) && configManager.getConfiguration(RaeunConfig.GROUP, HIGHLIGHT_KEY) == null)
		{
			configManager.setConfiguration(RaeunConfig.GROUP, HIGHLIGHT_KEY, RaeunConfig.Highlight.FAST);
		}
		configManager.unsetConfiguration(RaeunConfig.GROUP, OLD_SLOW_KEY);
	}

	// "Outline obstacles" became the Off choice, and click counts now follow the labels switch.
	private void migrateMergedSwitches()
	{
		if ("false".equals(configManager.getConfiguration(RaeunConfig.GROUP, "highlightObstacles")))
		{
			configManager.setConfiguration(RaeunConfig.GROUP, HIGHLIGHT_KEY, RaeunConfig.Highlight.NONE);
		}
		if ("false".equals(configManager.getConfiguration(RaeunConfig.GROUP, "showClickCounts")))
		{
			configManager.setConfiguration(RaeunConfig.GROUP, "showLabels", false);
		}
		configManager.unsetConfiguration(RaeunConfig.GROUP, "highlightObstacles");
		configManager.unsetConfiguration(RaeunConfig.GROUP, "showClickCounts");
	}

	// The chest needs 65 Thieving and a lockpick in the inventory.
	boolean chestLootable()
	{
		return lockpicks != 0 && client.getRealSkillLevel(Skill.THIEVING) >= CHEST_THIEVING;
	}

	boolean lockpickMissing()
	{
		return config.warnNoLockpick() && lockpicks == 0 && client.getRealSkillLevel(Skill.THIEVING) >= CHEST_THIEVING;
	}

	// What an object looks like right now, or null when it is not there at the moment.
	ObjectComposition current(TileObject o)
	{
		ObjectComposition comp = client.getObjectDefinition(o.getId());
		return comp != null && comp.getImpostorIds() != null ? comp.getImpostor() : comp;
	}

	static boolean safeDebris(ObjectComposition now)
	{
		return now.getId() == SAFE_DEBRIS;
	}

	boolean chestOpenable(TileObject o)
	{
		ObjectComposition comp = current(o);
		if (comp == null || comp.getActions() == null)
		{
			return false;
		}
		for (String action : comp.getActions())
		{
			if ("Open".equals(action))
			{
				return true;
			}
		}
		return false;
	}

	private void scanScene()
	{
		objects.clear();
		WorldView wv = client.getTopLevelWorldView();
		Scene scene = wv == null ? null : wv.getScene();
		if (scene == null)
		{
			return;
		}
		for (Tile[][] plane : scene.getTiles())
		{
			for (Tile[] column : plane)
			{
				for (Tile tile : column)
				{
					if (tile == null)
					{
						continue;
					}
					GameObject[] gameObjects = tile.getGameObjects();
					if (gameObjects != null)
					{
						for (GameObject o : gameObjects)
						{
							track(o);
						}
					}
					track(tile.getGroundObject());
					track(tile.getDecorativeObject());
					track(tile.getWallObject());
				}
			}
		}
	}

	private void track(TileObject o)
	{
		if (o == null)
		{
			return;
		}
		Kind kind = kinds.get(o.getId());
		if (kind == null)
		{
			return;
		}
		WorldPoint p = WorldPoint.fromLocalInstance(client, o.getLocalLocation());
		if (p == null || !inPrison(p.getX(), p.getY()))
		{
			return;
		}
		Tracked t = new Tracked(kind);
		t.lineFirst = o.getId() == LINE_STONE && p.getX() == LINE_FIRST_X && p.getY() == LINE_FIRST_Y;
		objects.put(o, t);
	}

	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned e)
	{
		track(e.getGameObject());
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned e)
	{
		objects.remove(e.getGameObject());
	}

	@Subscribe
	public void onGroundObjectSpawned(GroundObjectSpawned e)
	{
		track(e.getGroundObject());
	}

	@Subscribe
	public void onGroundObjectDespawned(GroundObjectDespawned e)
	{
		objects.remove(e.getGroundObject());
	}

	@Subscribe
	public void onDecorativeObjectSpawned(DecorativeObjectSpawned e)
	{
		track(e.getDecorativeObject());
	}

	@Subscribe
	public void onDecorativeObjectDespawned(DecorativeObjectDespawned e)
	{
		objects.remove(e.getDecorativeObject());
	}

	@Subscribe
	public void onWallObjectSpawned(WallObjectSpawned e)
	{
		track(e.getWallObject());
	}

	@Subscribe
	public void onWallObjectDespawned(WallObjectDespawned e)
	{
		objects.remove(e.getWallObject());
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged e)
	{
		GameState state = e.getGameState();
		if (state == GameState.LOADING || state == GameState.LOGIN_SCREEN || state == GameState.HOPPING)
		{
			objects.clear();
		}
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING)
		{
			lastAgilityXp = 0;
			lastThievingXp = 0;
			treasureHeld = -1;
			lockpicks = -1;
			cancelLap();
			updateCheckDue = true;
		}
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged e)
	{
		loadBest();
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked e)
	{
		MenuAction action = e.getMenuAction();
		boolean object = action == MenuAction.GAME_OBJECT_FIRST_OPTION || action == MenuAction.GAME_OBJECT_SECOND_OPTION
			|| action == MenuAction.GAME_OBJECT_THIRD_OPTION || action == MenuAction.GAME_OBJECT_FOURTH_OPTION
			|| action == MenuAction.GAME_OBJECT_FIFTH_OPTION;
		if (object && kinds.get(e.getId()) == Kind.CHARGED)
		{
			chargeTarget = clicksNeeded(e.getId());
			chargeTargetId = e.getId();
		}
		if (object && e.getId() == START)
		{
			// The lap only starts once you actually reach the gap, see onGameTick.
			pendingStart = true;
			return;
		}
		String name = action.name();
		if (object || action == MenuAction.WALK || name.startsWith("NPC_") || name.startsWith("GROUND_ITEM_") || name.startsWith("PLAYER_"))
		{
			// Clicked away before getting there.
			pendingStart = false;
		}
	}

	// With our own charge bar on, the game's bar above your head is hidden for as long as a charged jump lasts. Anything else drawn over your head goes with it for those few ticks.
	private boolean shouldDraw(Renderable renderable, boolean drawingUI)
	{
		if (!drawingUI || renderable != client.getLocalPlayer())
		{
			return true;
		}
		int anim = client.getLocalPlayer().getAnimation();
		return (anim != CHARGE_ANIM && anim != RELEASE_ANIM) || config.chargeBar() != RaeunConfig.ChargeStyle.STEPS;
	}

	// How many clicks the current jump has been charged with, or -1 when not charging.
	int charges()
	{
		Player me = client.getLocalPlayer();
		if (me == null || me.getAnimation() != CHARGE_ANIM)
		{
			return -1;
		}
		int scale = me.getHealthScale();
		int ratio = me.getHealthRatio();
		return scale > 0 && ratio > 0 ? Math.round(ratio * (float) MAX_CHARGES / scale) : 0;
	}

	private boolean atStart()
	{
		Player me = client.getLocalPlayer();
		if (me == null)
		{
			return false;
		}
		LocalPoint p = me.getLocalLocation();
		for (TileObject o : objects.keySet())
		{
			if (o.getId() != START)
			{
				continue;
			}
			int minX;
			int minY;
			int maxX;
			int maxY;
			if (o instanceof GameObject)
			{
				Point min = ((GameObject) o).getSceneMinLocation();
				Point max = ((GameObject) o).getSceneMaxLocation();
				minX = min.getX();
				minY = min.getY();
				maxX = max.getX();
				maxY = max.getY();
			}
			else
			{
				minX = maxX = o.getLocalLocation().getSceneX();
				minY = maxY = o.getLocalLocation().getSceneY();
			}
			int dx = Math.max(0, Math.max(minX - p.getSceneX(), p.getSceneX() - maxX));
			int dy = Math.max(0, Math.max(minY - p.getSceneY(), p.getSceneY() - maxY));
			if (Math.max(dx, dy) <= 1)
			{
				return true;
			}
		}
		return false;
	}

	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded e)
	{
		if (e.getIdentifier() == FINAL_JUMP && e.getOption().startsWith("Jump") && hideFinalJump())
		{
			// Still in the right-click menu, just no longer what a left click does.
			e.getMenuEntry().setDeprioritized(true);
		}
	}

	// Only hold the jump back when the chest can actually be looted, so a missed XP drop can't leave you stuck.
	boolean hideFinalJump()
	{
		if (!config.hideJumpUntilLooted() || chestLooted || lapStartTick < 0 || !chestLootable())
		{
			return false;
		}
		for (Map.Entry<TileObject, Tracked> en : objects.entrySet())
		{
			if (en.getValue().kind == Kind.CHEST && chestOpenable(en.getKey()))
			{
				return true;
			}
		}
		return false;
	}

	private void startLap(int tick, boolean fromStart)
	{
		lapStartTick = tick;
		lapFromStart = fromStart;
		pendingStart = false;
		lapXp = 0;
		chestLooted = false;
	}

	@Subscribe
	public void onStatChanged(StatChanged e)
	{
		if (e.getSkill() == Skill.THIEVING)
		{
			int gained = xpGain(lastThievingXp, e.getXp());
			lastThievingXp = e.getXp();
			if (gained > 0 && onCourse())
			{
				chestLooted = true;
			}
			return;
		}
		if (e.getSkill() != Skill.AGILITY)
		{
			return;
		}
		int gained = xpGain(lastAgilityXp, e.getXp());
		lastAgilityXp = e.getXp();
		if (gained <= 0 || !onCourse())
		{
			return;
		}
		int tick = client.getTickCount();
		sessionXp += gained;
		lastXpTick = tick;
		if (lapStartTick < 0)
		{
			// The first gap gives its XP before the tick that would spot you there. Anything else is a lap picked up part way round, which is never timed as a whole lap.
			startLap(tick, pendingStart && atStart());
		}
		lapXp += gained;
		if (gained >= LAP_FINISH_XP)
		{
			finishLap(tick);
		}
	}

	private static int xpGain(int before, int now)
	{
		int gained = now - before;
		return before > 0 && gained > 0 && gained <= MAX_XP_DROP ? gained : 0;
	}

	private void finishLap(int tick)
	{
		int ticks = tick - lapStartTick;
		boolean whole = lapFromStart && lapXp >= WHOLE_LAP_XP && ticks > 0;
		laps++;
		// Our own count, in hundredths of a second. Replaced by the game's exact time when its message arrives.
		int cs = ticks * 60;
		bestBeforeFinishCs = bestLapCs;
		ownFinishTick = tick;
		lastLapCs = whole ? cs : 0;
		lastLapWasBest = false;
		if (whole && (bestLapCs <= 0 || cs < bestLapCs))
		{
			lastLapWasBest = bestLapCs > 0;
			saveBest(cs);
		}
		// If the game's lap message already arrived for this finish, it wins over our count.
		if (gameLapTick >= 0 && tick - gameLapTick <= 2)
		{
			applyGameLap();
		}
		cancelLap();
	}

	// The game posts the exact lap time and personal best when a lap ends, so prefer those over our own count.
	@Subscribe
	public void onChatMessage(ChatMessage e)
	{
		if ((e.getType() != ChatMessageType.GAMEMESSAGE && e.getType() != ChatMessageType.SPAM) || !onCourse())
		{
			return;
		}
		String text = Text.removeTags(e.getMessage());
		Matcher duration = LAP_DURATION.matcher(text);
		if (!duration.find())
		{
			return;
		}
		gameLapCs = parseTime(duration.group(1));
		Matcher best = PERSONAL_BEST.matcher(text);
		gameBestCs = best.find() ? parseTime(best.group(1)) : 0;
		gameNewBest = text.toLowerCase().contains("new personal best");
		gameLapTick = client.getTickCount();
		applyGameLap();
	}

	private void applyGameLap()
	{
		if (gameLapCs <= 0)
		{
			return;
		}
		lastLapCs = gameLapCs;
		// Ignore a best that our own, less exact count set for this same finish.
		boolean ownCountRan = ownFinishTick >= 0 && Math.abs(client.getTickCount() - ownFinishTick) <= 2;
		int known = ownCountRan ? bestBeforeFinishCs : bestLapCs;
		int best;
		if (gameBestCs > 0)
		{
			// The game's personal best is the real one, even if it is older than this plugin.
			best = Math.min(gameBestCs, gameLapCs);
			lastLapWasBest = gameLapCs <= gameBestCs;
		}
		else
		{
			// No old best in the message: either a new personal best or the first lap ever.
			// When the game calls it a new best, a lower saved time can only be a wrong one.
			lastLapWasBest = gameNewBest || known <= 0 || gameLapCs <= known;
			best = lastLapWasBest ? gameLapCs : known;
		}
		if (best != bestLapCs)
		{
			saveBest(best);
		}
	}

	// "3:55.20" or "1:02:03.40" to hundredths of a second.
	static int parseTime(String s)
	{
		try
		{
			String[] parts = s.replaceAll("\\.$", "").split(":");
			double seconds = 0;
			for (String part : parts)
			{
				seconds = seconds * 60 + Double.parseDouble(part);
			}
			return (int) Math.round(seconds * 100);
		}
		catch (NumberFormatException ex)
		{
			return 0;
		}
	}

	private void saveBest(int cs)
	{
		bestLapCs = cs;
		configManager.setRSProfileConfiguration(RaeunConfig.GROUP, BEST_CS_KEY, cs);
	}

	// Forgets the saved best, so the next whole lap sets it again.
	void resetBest()
	{
		bestLapCs = 0;
		bestBeforeFinishCs = 0;
		lastLapWasBest = false;
		configManager.unsetRSProfileConfiguration(RaeunConfig.GROUP, BEST_CS_KEY);
		configManager.unsetRSProfileConfiguration(RaeunConfig.GROUP, BEST_KEY);
	}

	@Subscribe
	public void onGameTick(GameTick e)
	{
		if (updateCheckDue)
		{
			updateCheckDue = false;
			announceUpdate();
		}
		if (agilityOutlinesUnwanted())
		{
			hideAgilityOutlines();
		}
		else
		{
			showAgilityOutlines();
		}
		if (onCourse())
		{
			offCourseTicks = 0;
			if (pendingStart && atStart())
			{
				startLap(client.getTickCount(), true);
			}
		}
		else if (++offCourseTicks >= OFF_COURSE_TICKS)
		{
			// Left the prison, so there is no lap to time any more.
			cancelLap();
		}
		if (lastXpTick >= 0 && client.getTickCount() - lastXpTick <= IDLE_TICKS)
		{
			activeTicks++;
		}
	}

	// One chat line the first time you log in after an update. From the next version on, a new install has nothing recorded and is told nothing.
	private void announceUpdate()
	{
		String seen = configManager.getConfiguration(RaeunConfig.GROUP, VERSION_KEY);
		if (VERSION.equals(seen))
		{
			return;
		}
		configManager.setConfiguration(RaeunConfig.GROUP, VERSION_KEY, VERSION);
		if (seen != null || VERSION.equals(FIRST_RECORDED))
		{
			// Only the name and version take the highlight colour, so it follows whatever chat colours you have set.
			String message = new ChatMessageBuilder()
				.append(ChatColorType.HIGHLIGHT)
				.append("Prison of Raeun " + VERSION)
				.append(ChatColorType.NORMAL)
				.append(UPDATE_NOTE)
				.build();
			chatMessageManager.queue(QueuedMessage.builder()
				.type(ChatMessageType.CONSOLE)
				.runeLiteFormattedMessage(message)
				.build());
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged e)
	{
		if (e.getContainerId() != INVENTORY)
		{
			return;
		}
		lockpicks = count(e.getItemContainer(), LOCKPICK);
		int held = count(e.getItemContainer(), SUNKEN_TREASURE);
		if (treasureHeld >= 0 && held > treasureHeld && onCourse())
		{
			treasure += held - treasureHeld;
		}
		treasureHeld = held;
	}

	private static int count(ItemContainer container, int... ids)
	{
		if (container == null)
		{
			return -1;
		}
		int count = 0;
		for (Item item : container.getItems())
		{
			for (int id : ids)
			{
				if (item.getId() == id)
				{
					count += item.getQuantity();
					break;
				}
			}
		}
		return count;
	}

	private double activeHours()
	{
		return activeTicks * 0.6 / 3600.0;
	}

	int xpPerHour()
	{
		double hours = activeHours();
		return hours < 0.002 ? 0 : (int) Math.round(sessionXp / hours);
	}

	double treasurePerHour()
	{
		double hours = activeHours();
		return hours < 0.002 ? 0 : treasure / hours;
	}

	static String formatTicks(int ticks)
	{
		int tenths = ticks * 6;
		int minutes = tenths / 600;
		int seconds = (tenths / 10) % 60;
		return minutes + ":" + (seconds < 10 ? "0" : "") + seconds + "." + (tenths % 10);
	}

	static String formatCs(int cs)
	{
		int minutes = cs / 6000;
		int seconds = (cs / 100) % 60;
		int hundredths = cs % 100;
		return minutes + ":" + (seconds < 10 ? "0" : "") + seconds + "." + (hundredths < 10 ? "0" : "") + hundredths;
	}

	private void loadBest()
	{
		bestLapCs = savedInt(BEST_CS_KEY);
		if (bestLapCs <= 0)
		{
			bestLapCs = savedInt(BEST_KEY) * 60;
		}
	}

	private int savedInt(String key)
	{
		String saved = configManager.getRSProfileConfiguration(RaeunConfig.GROUP, key);
		if (saved == null)
		{
			return 0;
		}
		try
		{
			return Integer.parseInt(saved.trim());
		}
		catch (NumberFormatException ex)
		{
			return 0;
		}
	}
}
