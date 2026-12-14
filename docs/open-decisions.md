# Open decisions
Stopped here, need the author's call. Provisional defaults in brackets; the code uses them until decided.
- Food need: villagers wanted food items per villager before "short of food" [4; `VillageNeeds.FOOD_PER_VILLAGER`].
- Town Hall board decided: wooden task board with post-its (needs) and a chest on its side; own block. Open: look/recipe.
- Location marking: command only for now; wand or marker block later? Who may mark (ops only now)? Are locations tied to a village or global per level [per level, matched to a village by centre]?
- Destination weights per type [market 3, town_square 3, park 2, tavern 2]; should they live in a datapack?
- Death: growth is done (growthDays); natural death/ageing not decided.
- Reputation (village-wide, decided) needs its actions defined (donating raises it; what lowers it?) and the price hook (special price diff on trade open).
- Construction (req 6, 14, 19, 20): blueprint format (vanilla structure NBT vs own JSON), which buildings first (house, farm), who builds (villagers placing blocks, or the player helps), the tick budget per village, and what "repair" restores (snapshot at adoption vs blueprint).
- Catch-up (req 15): nothing produces goods yet, so it waits for farm output or construction; first candidate is farm production into the stock.
- Board look: placeholder model (bookshelf sides, oak planks) and a 3x3 recipe; real texture with post-its and a facing direction later. The screen is unverified in a real client.
- Repair (req 20) idea chosen to propose: a damage log (record blocks broken/exploded inside a village, rebuild only those from the stock) — cheap and works on vanilla buildings; awaiting your OK.
