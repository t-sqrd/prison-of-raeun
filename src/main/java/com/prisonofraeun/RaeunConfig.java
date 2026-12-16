package com.prisonofraeun;

import java.awt.Color;
import java.awt.Font;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;
import net.runelite.client.ui.FontManager;

@ConfigGroup(RaeunConfig.GROUP)
public interface RaeunConfig extends Config
{
	String GROUP = "prisonofraeun";

	enum LabelSize
	{
		SMALL("Small"), REGULAR("Regular"), BOLD("Bold");

		private final String name;

		LabelSize(String name)
		{
			this.name = name;
		}

		Font font()
		{
			switch (this)
			{
				case SMALL:
					return FontManager.getRunescapeSmallFont();
				case BOLD:
					return FontManager.getRunescapeBoldFont();
				default:
					return FontManager.getRunescapeFont();
			}
		}

		@Override
		public String toString()
		{
			return name;
		}
	}

	enum ChargeStyle
	{
		OFF("Off"), GAME_BAR("Marks on game bar"), STEPS("Own bar");

		private final String name;

		ChargeStyle(String name)
		{
			this.name = name;
		}

		@Override
		public String toString()
		{
			return name;
		}
	}

	enum OutlineStyle
	{
		CLICKBOX("Clickbox"), HULL("Hull"), LABELS("Labels only");

		private final String name;

		OutlineStyle(String name)
		{
			this.name = name;
		}

		@Override
		public String toString()
		{
			return name;
		}
	}

	enum Highlight
	{
		ALL("All"), FAST("Fast route"), SLOW("Slow route"), NONE("Off");

		private final String name;

		Highlight(String name)
		{
			this.name = name;
		}

		@Override
		public String toString()
		{
			return name;
		}
	}

	@ConfigSection(name = "Chest", description = "Reminders for the reward chest", position = 10, closedByDefault = true)
	String chest = "chest";

	@ConfigSection(name = "Style", description = "How the outlines look", position = 15, closedByDefault = true)
	String style = "style";

	@ConfigSection(name = "Info box", description = "Choose what the info box shows", position = 20, closedByDefault = true)
	String infoBox = "infoBox";

	@ConfigSection(name = "Colours", description = "Outline colours", position = 30, closedByDefault = true)
	String colours = "colours";

	@ConfigItem(keyName = "highlightChest", name = "Outline chest until looted", description = "Outline the reward chest during a lap until you have looted it (needs 65 Thieving)", section = chest, position = 0)
	default boolean highlightChest()
	{
		return true;
	}

	@ConfigItem(keyName = "highlight", name = "Obstacles to outline", description = "Off: no outlines. All: both routes. Fast route: hides the gaps that start the slow way round. Slow route: hides the shortcuts, charged jumps and rows of three stepping stones, and outlines only the first stone of the long line", position = 0)
	default Highlight highlight()
	{
		return Highlight.ALL;
	}

	@ConfigItem(keyName = "chargeBar", name = "Charge bar", description = "Shows where to stop clicking while you charge a jump. Marks on game bar: a tick every click and a stop line on the game's own bar. Own bar: a separate bar of five blocks that replaces the game's bar while you charge. Its height and size are under Style", position = 1)
	default ChargeStyle chargeBar()
	{
		return ChargeStyle.GAME_BAR;
	}

	@ConfigItem(keyName = "showLabels", name = "Show labels", description = "Show the click counts on charged jumps and the Start and Loot chest labels. Turn off for outlines only", position = 2)
	default boolean showLabels()
	{
		return true;
	}

	@ConfigItem(keyName = "outlineStyle", name = "Outline style", description = "Clickbox: the area you can click. Hull: follows the shape of the object. Labels only: no outlines on obstacles, just the click counts and labels. The chest keeps its outline", section = style, position = 0)
	default OutlineStyle outlineStyle()
	{
		return OutlineStyle.CLICKBOX;
	}

	@Range(min = 1, max = 6)
	@ConfigItem(keyName = "outlineWidth", name = "Outline width", description = "How thick the outlines are", section = style, position = 1)
	default int outlineWidth()
	{
		return 2;
	}

	@Range(max = 255)
	@ConfigItem(keyName = "fillOpacity", name = "Fill opacity", description = "How solid the colour inside each outline is. 0 for outlines only, 255 for solid", section = style, position = 2)
	default int fillOpacity()
	{
		return 35;
	}

	@ConfigItem(keyName = "labelSize", name = "Label size", description = "Text size for the click counts and labels", section = style, position = 3)
	default LabelSize labelSize()
	{
		return LabelSize.BOLD;
	}

	@Range(min = 5, max = 60)
	@ConfigItem(keyName = "highlightDistance", name = "Highlight distance", description = "How many tiles away obstacles are outlined", section = style, position = 4)
	default int highlightDistance()
	{
		return 30;
	}

	@Range(min = -100, max = 300)
	@Units(Units.PIXELS)
	@ConfigItem(keyName = "ownBarOffset", name = "Own bar height", description = "How far above your head the charge bar sits when it is set to Own bar. Raise it to clear your name or overhead text", section = style, position = 5)
	default int ownBarOffset()
	{
		return 40;
	}

	@Range(min = 50, max = 400)
	@Units(Units.PERCENT)
	@ConfigItem(keyName = "ownBarSize", name = "Own bar size", description = "How big the charge bar is when it is set to Own bar", section = style, position = 6)
	default int ownBarSize()
	{
		return 100;
	}

	@ConfigItem(keyName = "showFakeStones", name = "Show fake stones faintly", description = "Give the fake stepping stones a faint grey outline instead of hiding them", position = 3)
	default boolean showFakeStones()
	{
		return false;
	}

	@ConfigItem(keyName = "hideAgilityOutlines", name = "Hide Agility plugin outlines", description = "Hide the Agility plugin's own outlines while you are in the prison, so obstacles are not outlined twice. They come back when you leave. Does nothing while outlines here are off or set to Labels only", position = 4)
	default boolean hideAgilityOutlines()
	{
		return false;
	}

	@ConfigItem(keyName = "hideJumpUntilLooted", name = "Loot chest before final jump", description = "Until you have looted the chest this lap, a left click on the last obstacle no longer jumps and it is not outlined, so you can't leave by accident. Jump stays in the right-click menu (needs 65 Thieving)", section = chest, position = 1)
	default boolean hideJumpUntilLooted()
	{
		return true;
	}

	@ConfigItem(keyName = "warnNoLockpick", name = "Warn when no lockpick", description = "Warn in the info box and on the first obstacle when you have no lockpick for the chest (needs 65 Thieving)", section = chest, position = 2)
	default boolean warnNoLockpick()
	{
		return true;
	}

	@ConfigItem(keyName = "showPanel", name = "Show info box", description = "Turn the whole info box on or off", section = infoBox, position = 0)
	default boolean showPanel()
	{
		return true;
	}

	@ConfigItem(keyName = "showTitle", name = "Title", description = "The \"Prison of Raeun\" heading", section = infoBox, position = 1)
	default boolean showTitle()
	{
		return true;
	}

	@ConfigItem(keyName = "showLap", name = "Current lap", description = "Time on the lap you are running", section = infoBox, position = 2)
	default boolean showLap()
	{
		return true;
	}

	@ConfigItem(keyName = "showLastLap", name = "Last lap", description = "Time of your last finished lap", section = infoBox, position = 3)
	default boolean showLastLap()
	{
		return true;
	}

	@ConfigItem(keyName = "showBestLap", name = "Best lap", description = "Your personal best", section = infoBox, position = 4)
	default boolean showBestLap()
	{
		return true;
	}

	@ConfigItem(keyName = "showLaps", name = "Laps", description = "Laps finished this session", section = infoBox, position = 5)
	default boolean showLaps()
	{
		return true;
	}

	@ConfigItem(keyName = "showXpHr", name = "XP/hr", description = "Agility XP per hour this session", section = infoBox, position = 6)
	default boolean showXpHr()
	{
		return true;
	}

	@ConfigItem(keyName = "showTreasure", name = "Treasure", description = "Sunken treasure picked up this session, and per hour", section = infoBox, position = 7)
	default boolean showTreasure()
	{
		return true;
	}

	@ConfigItem(keyName = "showChest", name = "Chest", description = "Reminder while the chest is still unlooted this lap", section = infoBox, position = 8)
	default boolean showChest()
	{
		return true;
	}

	@Alpha
	@ConfigItem(keyName = "obstacleColor", name = "Shared", description = "Obstacles every lap passes, and the gaps only the fast route clicks unless the switch below is on", section = colours, position = 0)
	default Color obstacleColor()
	{
		return new Color(0xFF, 0xC8, 0x3D);
	}

	@Alpha
	@ConfigItem(keyName = "fastColor", name = "Fast route", description = "Fast route obstacles, and the one real stone in each row of three", section = colours, position = 1)
	default Color fastColor()
	{
		return new Color(0x5E, 0xE0, 0x7A);
	}

	@ConfigItem(keyName = "fastOnlyColour", name = "Fast-only gaps as fast route", description = "Use the fast route colour for the gaps and line stones that only the fast route clicks. Off, they keep the shared colour", section = colours, position = 2)
	default boolean fastOnlyColour()
	{
		return false;
	}

	@Alpha
	@ConfigItem(keyName = "chargedColor", name = "Charged jump", description = "Stones that need more than one click", section = colours, position = 3)
	default Color chargedColor()
	{
		return new Color(0x5C, 0xE1, 0xFF);
	}

	@Alpha
	@ConfigItem(keyName = "slowColor", name = "Slow route", description = "Gaps that start the slow way round", section = colours, position = 4)
	default Color slowColor()
	{
		return new Color(0xFF, 0x4D, 0x4D);
	}

	@Alpha
	@ConfigItem(keyName = "chestColor", name = "Chest", description = "The reward chest", section = colours, position = 5)
	default Color chestColor()
	{
		return new Color(0xFF, 0x5F, 0xD2);
	}
}
