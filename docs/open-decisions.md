# Open decisions
Stopped here, need the author's call. Provisional defaults in brackets; the code uses them until decided.
- Food need: villagers wanted food items per villager before "short of food" [4; `VillageNeeds.FOOD_PER_VILLAGER`].
- Town Hall: what is it physically — a new block, a vanilla block (bell + lectern), or the bell itself? [none yet; `/villagers donate` stands in]
- Stock container: linked chest/barrel next to the board vs. a virtual stock filled only through the board GUI. [virtual, via donate]
- Location marking: command only for now; wand or marker block later? Who may mark (ops only now)? Are locations tied to a village or global per level [per level, matched to a village by centre]?
- Destination weights per type [market 3, town_square 3, park 2, tavern 2]; should they live in a datapack?
- Traits/family/age (req 1): which traits, what they change (work speed, chat, prices?), how family links are stored (parent UUIDs from breeding events), is age shown in calendar years? Cosmetic traits alone were judged not worth building.
- Birth and death (req 10): config scope — only a breeding on/off switch, or also natural death/ageing and population caps tied to beds?
- Reputation and trades (req 8, 9): per player per village? Which actions change it (donating, killing villagers, raids)? Do prices follow stock (scarce = dearer)?
- Construction (req 6, 14, 19, 20): blueprint format (vanilla structure NBT vs own JSON), which buildings first (house, farm), who builds (villagers placing blocks, or the player helps), the tick budget per village, and what "repair" restores (snapshot at adoption vs blueprint).
- Catch-up (req 15): nothing produces goods yet, so it waits for farm output or construction; first candidate is farm production into the stock.
