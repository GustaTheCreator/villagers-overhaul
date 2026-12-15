# Town Hall board screen

What the board screen shows and accepts. Right-click a Town Hall board in a village to open it.

**Prerequisites:** the board is part of a village (see the README). The screen needs no client code: the server sends the text and the item slots through the normal container sync.

## Layout

The screen has two parts.

| Part | Content |
|---|---|
| Left panel | Six stat lines, top to bottom (below). |
| Right panel | Up to six needed items in a grid of two columns and three rows, then one donation slot under the grid. |

Slot positions relative to the screen: needed item `i` sits at x = 137 + (i mod 2) × 58 and y = 26 + (i div 2) × 18. The donation slot sits at x = 180, y = 88.

The screen refreshes every 20 ticks (one second), and at once after a donation.

## Stat lines

Line numbers are the order on the panel.

| # | Line | Shows |
|---|---|---|
| 1 | Villagers | Population of the village, and the number of babies within the village radius. |
| 2 | Beds | Missing beds with the shortage when beds are short; spare beds otherwise. |
| 3 | Food | Food in stock, and how many days it lasts: food divided by twice the population. |
| 4 | Reputation | Reputation, and the price change. A positive reputation shows a discount (`-N%`); a negative one shows a surcharge (`+N%`). The change is capped at 25%. |
| 5 | Date | The calendar date. On a rest day, the rest-day label shows instead. |
| 6 | Project | `no project`, or the first site of the village: its blueprint, progress in percent, and `needs <item>` or `blocked by <block>` when the site waits. |

Line 6 shows the first site in the village's list. Sites are sorted by blueprint kind when they start, so beds come first, then food. The daily build order is in [projects.md](projects.md).

## Needed items

The right panel lists what the village needs, in this order:

1. Food, when the stock is below 4 food per villager. Only the food shortfall counts.
2. Materials still missing for each site under way, in site order.
3. Hut materials, when beds are short and no site is under way.

Each item is shown once. Its amount is the need minus the stock of that item. Items with no shortfall do not appear. Only the first six are shown.

Each entry is an item icon with a label `x<amount>` beside it.

## Donating

The donation slot accepts only what the village needs, and only the needed amount.

- A stack placed in the slot is donated at once, up to the needed amount. The rest stays in the slot and goes back to you when you close the screen.
- Any food counts as food. The food need accepts bread, carrots, potatoes, beetroot and baked potatoes alike.
- Shift-click an inventory item to move it into the slot. The same rules apply.
- `/villagers donate` donates the held stack to the village.

Donations raise reputation (1 per 8 items). See the README.

## Sync

Texts travel as named paper stacks in slots off the visible screen. Items travel as display slots that cannot be taken or changed. Players can only put items into the donation slot. This is why the screen needs no custom packets in any loader.

The decision is recorded in [decisions.md](decisions.md). The original layout plan is kept in [board-screen-plan.md](board-screen-plan.md).

## Related

- [projects.md](projects.md): project order shown on line 6.
- Source: `common/src/main/java/io/github/gustathecreator/villagersoverhaul/board/BoardMenu.java`, `BoardScreen.java`, `BoardStock.java`, and `village/VillageNeeds.java`.
