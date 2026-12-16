package com.prisonofraeun;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.DecorativeObject;
import net.runelite.api.GameObject;
import net.runelite.api.GroundObject;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.TileObject;
import net.runelite.api.WallObject;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

class RaeunSceneOverlay extends Overlay
{
	private static final Color FAKE_STONE = new Color(170, 170, 170, 110);
	private static final int CHEST_REACH = 60;
	// How far past the edge of the view an obstacle's centre may sit and still be drawn.
	private static final int OFFSCREEN_MARGIN = 250;

	private final Client client;
	private final RaeunPlugin plugin;
	private final RaeunConfig config;

	@Inject
	RaeunSceneOverlay(Client client, RaeunPlugin plugin, RaeunConfig config)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		Player me = client.getLocalPlayer();
		if (me == null || plugin.objects.isEmpty())
		{
			return null;
		}
		boolean obstacles = config.highlight() != RaeunConfig.Highlight.NONE;
		boolean chestWanted = config.highlightChest() && !plugin.chestLooted && plugin.lapStartTick >= 0 && plugin.chestLootable();
		if (!obstacles && !chestWanted)
		{
			return null;
		}
		WorldPoint here = me.getWorldLocation();
		Point mouse = client.getMouseCanvasPosition();
		// Hovered outlines get a little thicker, and the chest is always the boldest thing on screen.
		int width = Math.max(1, config.outlineWidth());
		final BasicStroke THIN = new BasicStroke(width);
		final BasicStroke THICK = new BasicStroke(width + 1f);
		final BasicStroke HEAVY = new BasicStroke(width + 2f);
		final int FILL = Math.max(0, Math.min(255, config.fillOpacity()));
		final int CHEST_FILL = Math.min(255, FILL * 2);
		int reach = Math.max(1, config.highlightDistance());
		RaeunConfig.Highlight mode = config.highlight();
		RaeunConfig.OutlineStyle style = config.outlineStyle();
		// While the final jump is held back for the chest, an outline on it would only mislead.
		boolean jumpHeldBack = plugin.hideFinalJump();
		boolean noLockpick = plugin.lapStartTick < 0 && plugin.lockpickMissing();
		int left = client.getViewportXOffset() - OFFSCREEN_MARGIN;
		int top = client.getViewportYOffset() - OFFSCREEN_MARGIN;
		int right = client.getViewportXOffset() + client.getViewportWidth() + OFFSCREEN_MARGIN;
		int bottom = client.getViewportYOffset() + client.getViewportHeight() + OFFSCREEN_MARGIN;
		g.setFont(config.labelSize().font());
		int charges = plugin.charges();

		for (Map.Entry<TileObject, RaeunPlugin.Tracked> en : plugin.objects.entrySet())
		{
			TileObject o = en.getKey();
			RaeunPlugin.Tracked t = en.getValue();
			boolean chest = t.kind == RaeunPlugin.Kind.CHEST;
			if (chest ? !chestWanted : !obstacles)
			{
				continue;
			}
			if (!chest && (!RaeunPlugin.outlined(mode, t.kind, o.getId(), t.lineFirst) || (jumpHeldBack && o.getId() == RaeunPlugin.FINAL_JUMP)))
			{
				continue;
			}
			if (o.getWorldLocation().distanceTo2D(here) > (chest ? CHEST_REACH : reach))
			{
				continue;
			}

			// Working out a clickbox is the costly part, so skip anything behind the camera or well out of view.
			Point centre = Perspective.localToCanvas(client, o.getLocalLocation(), o.getPlane());
			if (centre == null || centre.getX() < left || centre.getX() > right || centre.getY() < top || centre.getY() > bottom)
			{
				continue;
			}

			ObjectComposition now = plugin.current(o);
			if (now == null)
			{
				// A shipwreck you are already past.
				continue;
			}

			Color color;
			String label = null;
			Color labelColor = null;
			boolean faint = false;
			BasicStroke stroke = THIN;
			switch (t.kind)
			{
				case CHEST:
					if (!plugin.chestOpenable(o))
					{
						continue;
					}
					color = config.chestColor();
					label = "Loot chest";
					stroke = HEAVY;
					break;
				case CHARGED:
					int need = RaeunPlugin.clicksNeeded(o.getId());
					if (need > 0 && charges >= 0 && o.getId() == plugin.chargeTargetId)
					{
						// Count down from the real charge, so a click that only walked you over is not counted.
						need = Math.max(0, need - charges);
						color = config.chargedColor();
						label = String.valueOf(need);
						break;
					}
					color = config.chargedColor();
					label = need > 0 ? String.valueOf(need) : null;
					break;
				case STONE:
					if (!RaeunPlugin.safeDebris(now))
					{
						if (!config.showFakeStones())
						{
							continue;
						}
						// Fake stones: a faint grey outline, so the real one still stands out.
						faint = true;
						color = FAKE_STONE;
						break;
					}
					color = config.fastColor();
					break;
				case FAST:
					color = config.fastOnlyColour() ? config.fastColor() : config.obstacleColor();
					break;
				case SLOW:
					color = config.slowColor();
					break;
				default:
					// Past the first stone of the line, the rest are only clicked on the fast route.
					color = o.getId() == RaeunPlugin.LINE_STONE && !t.lineFirst && config.fastOnlyColour() ? config.fastColor() : config.obstacleColor();
					if (o.getId() == RaeunPlugin.START && noLockpick)
					{
						label = "No lockpick";
						labelColor = RaeunPlugin.WARN;
					}
					else if (o.getId() == RaeunPlugin.START && plugin.lapStartTick < 0)
					{
						label = "Start";
					}
					break;
			}

			boolean drawn = chest || style != RaeunConfig.OutlineStyle.LABELS;
			if (!drawn && label == null)
			{
				continue;
			}
			Shape box = style == RaeunConfig.OutlineStyle.HULL ? hull(o) : null;
			if (box == null)
			{
				box = o.getClickbox();
			}
			if (box == null)
			{
				box = o.getCanvasTilePoly();
			}
			if (box == null)
			{
				continue;
			}
			if (drawn)
			{
				boolean hover = !faint && mouse != null && box.contains(mouse.getX(), mouse.getY());
				if (!faint)
				{
					int alpha = chest || hover ? CHEST_FILL : FILL;
					g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha));
					g.fill(box);
				}
				g.setColor(color);
				g.setStroke(hover && stroke != HEAVY ? THICK : stroke);
				g.draw(box);
			}

			boolean labelWanted = config.showLabels();
			// The lockpick warning has its own switch, so it shows even with labels off.
			if (label != null && (labelWanted || labelColor != null))
			{
				if (t.kind == RaeunPlugin.Kind.CHARGED)
				{
					Rectangle b = box.getBounds();
					FontMetrics fm = g.getFontMetrics();
					int x = b.x + (b.width - fm.stringWidth(label)) / 2;
					int y = b.y + (b.height + fm.getAscent() - fm.getDescent()) / 2;
					OverlayUtil.renderTextLocation(g, new Point(x, y), label, Color.WHITE);
					continue;
				}
				Point p = o.getCanvasTextLocation(g, label, 40);
				if (p != null)
				{
					// Chest text sits on its own filled box, so white reads better than pink on pink.
					OverlayUtil.renderTextLocation(g, p, label, chest ? Color.WHITE : labelColor != null ? labelColor : color);
				}
			}
		}
		return null;
	}

	private static Shape hull(TileObject o)
	{
		if (o instanceof GameObject)
		{
			return ((GameObject) o).getConvexHull();
		}
		if (o instanceof GroundObject)
		{
			return ((GroundObject) o).getConvexHull();
		}
		if (o instanceof DecorativeObject)
		{
			return ((DecorativeObject) o).getConvexHull();
		}
		return o instanceof WallObject ? ((WallObject) o).getConvexHull() : null;
	}
}
