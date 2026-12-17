# Prison of Raeun

A RuneLite plugin for the Prison of Raeun agility course on The Graveyard (65 Agility). It outlines what to click, with the click count on each charged jump, and times your laps.

## Outlines

| | |
| --- | --- |
| ![Start outlined in amber](images/start.png) | ![Charged jumps in cyan with their click counts](images/charged.png) |
| ![Real stepping stones in green](images/stones.png) | ![Reward chest in pink](images/chest.png) |

Drawn from the game's map and models with the default colours.

| Colour | What it marks |
| --- | --- |
| Amber | Obstacles every lap uses. The first is labelled Start |
| Green | The fast route. In each row of three stepping stones only the real one is outlined |
| Cyan | Charged jumps, with the number of clicks |
| Red | Where the slow route starts |
| Pink | The reward chest until you loot it (65 Thieving) |

Charged jumps take 2-4-3-2 clicks in the first section and 2-4-2 in the last. While you charge one, marks on the game's charge bar show each click and where to stop.

You can outline everything, the fast route only, or the slow route only. Slow route outlines just the clicks a lap can't be finished without.

If you use the Agility plugin too, "Hide Agility plugin outlines" stops obstacles being outlined twice. It only applies inside the prison.

## Chest

The final jump is held back until you loot the chest, so a left click won't skip it. Jump stays in the right-click menu. You get a warning if you start a lap without a lockpick.

## Info box

Current, last and best lap, lap count, XP per hour and sunken treasure. Lap times and your personal best are read from the game's own lap message.

Shift + right-click the box to reset the session or your best lap.

## Settings

Colours, outline style (clickbox, hull or labels only), outline width, labels, the charge bar and every line of the info box can be changed or switched off in the plugin settings.
