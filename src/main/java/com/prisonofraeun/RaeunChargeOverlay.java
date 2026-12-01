package com.prisonofraeun;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

// Shows how far a jump is charged and where to stop, in the style picked in the settings.
class RaeunChargeOverlay extends Overlay
{
	private static final int STEP = 12;
	private static final int HEIGHT = 8;
	// The game draws its own bars this far above the player.
	private static final int GAME_BAR_HEIGHT = 15;
	// Tall enough to cross the game's bar in both the standard and the taller HD look.
	private static final int MARK_ABOVE = 6;
	private static final int MARK_BELOW = 12;
	private static final Color BACK = new Color(0x1E, 0x1A, 0x14);
	private static final Color READY = new Color(0x5E, 0xE0, 0x7A);

	private final Client client;
	private final RaeunPlugin plugin;
	private final RaeunConfig config;

	@Inject
	RaeunChargeOverlay(Client client, RaeunPlugin plugin, RaeunConfig config)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.UNDER_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		RaeunConfig.ChargeStyle style = config.chargeBar();
		if (style == null || style == RaeunConfig.ChargeStyle.OFF)
		{
			return null;
		}
		int charges = plugin.charges();
		Player me = client.getLocalPlayer();
		if (charges < 0 || me == null)
		{
			return null;
		}
		int target = plugin.chargeTarget;
		boolean own = style == RaeunConfig.ChargeStyle.STEPS;
		Point head = Perspective.localToCanvas(client, me.getLocalLocation(), me.getWorldView().getPlane(), me.getLogicalHeight() + GAME_BAR_HEIGHT);
		if (head == null)
		{
			return null;
		}
		// Green on the click to stop at, red once you have gone past it.
		boolean under = target <= 0 || charges < target;
		Color state = charges == target ? READY : RaeunPlugin.WARN;
		if (own)
		{
			steps(g, head, charges, target, under ? config.chargedColor() : state, under ? Color.WHITE : state);
		}
		else
		{
			gameBar(g, head, me.getHealthScale(), target, under ? Color.WHITE : state);
		}
		return null;
	}

	// Our own bar: one block a click, framed like the game's bars, with the same stop mark.
	private void steps(Graphics2D g, Point head, int charges, int target, Color fill, Color mark)
	{
		int steps = RaeunPlugin.MAX_CHARGES;
		int size = Math.max(50, Math.min(400, config.ownBarSize()));
		int unit = Math.max(1, size / 100);
		int step = Math.max(5, STEP * size / 100);
		int height = Math.max(4, HEIGHT * size / 100);
		int width = steps * step + 1;
		int x = head.getX() - width / 2;
		int y = head.getY() - config.ownBarOffset() - height;

		g.setColor(Color.BLACK);
		g.fillRect(x - 1, y - 1, width + 2, height + 2);
		Color lit = fill.brighter();
		Color wanted = new Color(fill.getRed(), fill.getGreen(), fill.getBlue(), 70);
		int shine = Math.max(1, height / 3);
		for (int i = 0; i < steps; i++)
		{
			int bx = x + 1 + i * step;
			g.setColor(BACK);
			g.fillRect(bx, y, step - 1, height);
			if (i < charges)
			{
				// A lighter strip along the top, the way the game shades its own bars.
				g.setColor(fill);
				g.fillRect(bx, y, step - 1, height);
				g.setColor(lit);
				g.fillRect(bx, y, step - 1, shine);
			}
			else if (target > 0 && i < target)
			{
				// Still to fill. Blocks past the stop mark stay dark.
				g.setColor(wanted);
				g.fillRect(bx, y, step - 1, height);
			}
		}
		if (target > 0 && target <= steps)
		{
			stopMark(g, Math.min(x + width - 1, x + target * step), y - 3 * unit, y + height + 3 * unit, mark, unit);
		}
		if (target > 0 && config.showLabels())
		{
			g.setFont(size >= 150 ? FontManager.getRunescapeBoldFont() : FontManager.getRunescapeSmallFont());
			FontMetrics fm = g.getFontMetrics();
			// Beside the bar, so it never sits under the stop mark.
			OverlayUtil.renderTextLocation(g, new Point(x + width + 5, y + (height + fm.getAscent() - fm.getDescent()) / 2), charges + "/" + target, mark);
		}
	}

	// Nothing of our own but marks on the game's bar: a tick every click and a pointer where to stop.
	private void gameBar(Graphics2D g, Point head, int scale, int target, Color mark)
	{
		int width = scale > 0 ? scale : 50;
		int x = head.getX() - width / 2;
		int y = head.getY() - 3;
		int steps = RaeunPlugin.MAX_CHARGES;
		g.setColor(new Color(0, 0, 0, 220));
		for (int i = 1; i < steps; i++)
		{
			g.fillRect(x + i * width / steps, y - 1, 1, 9);
		}
		if (target > 0 && target <= steps)
		{
			stopMark(g, Math.min(x + width - 1, x + target * width / steps), y - MARK_ABOVE, y + MARK_BELOW, mark, 1);
		}
	}

	// A line on the edge the bar has to reach, with an arrow head above it, outlined in black.
	private static void stopMark(Graphics2D g, int tx, int top, int bottom, Color color, int unit)
	{
		int half = unit;
		int arrow = 4 * unit;
		int tall = 7 * unit;
		g.setColor(Color.BLACK);
		g.fillRect(tx - half - 1, top - 1, 2 * half + 3, bottom - top + 2);
		g.fillPolygon(new int[]{tx - arrow - 2, tx + arrow + 3, tx}, new int[]{top - tall - 1, top - tall - 1, top + 1}, 3);
		g.setColor(color);
		g.fillRect(tx - half, top, 2 * half + 1, bottom - top);
		g.fillPolygon(new int[]{tx - arrow, tx + arrow + 1, tx}, new int[]{top - tall, top - tall, top}, 3);
	}
}
