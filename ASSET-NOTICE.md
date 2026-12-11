# PetCraft beta.6 — Resource provenance / procedencia de recursos

PetCraft is a modified GPL-3.0-only fork of Redomesticate 2.2.1, itself based on Domestication Innovation. See LICENSE and NOTICE.md for attribution and modification history. Upstream documentation and historical credits are preserved. No additional permission from upstream is represented here.

## Resources shipped in this revision

- Home marker, whistle, training ball and the provisional ball-based mod icon: existing PetCraft assets from previous development revisions.
- Command drum (three top states, sides and bottom), unbound/bound deed: new pixel sprites created programmatically for PetCraft beta.6.
- Legacy renderer and villager overlay PNGs: newly generated transparent compatibility placeholders, not original artwork. Legacy bed and lantern model files use simple references to the installed Minecraft resources, and hidden item models and particle definitions reference vanilla textures. No Minecraft textures are bundled.
- Custom sound event IDs are retained but their sound definitions reference sound events in the installed Minecraft game. No inherited OGG files are bundled.
- All 50 inherited structure NBT templates and Repurposed Structures pool additions were removed; inactive vanilla village insertion was disconnected. Legacy registry keys and some data files remain to avoid unnecessary registry changes and preserve compatibility.

New PetCraft resource contributions in this source revision are provided under GPL-3.0-only; references to Minecraft assets do not license those assets. Original source code and historical attributions remain under their applicable terms.

A byte-hash comparison with the supplied Redomesticate 2.2.1 JAR found no remaining identical PNG, OGG or NBT files. This is a technical check, not a legal certification. It does not establish ownership of every inherited code/data contribution, validate all upstream license notices, or guarantee platform approval. Review source and dependency notices before distribution. The full corresponding source of each released JAR must be made available under GPLv3.

Beta.7: feather-on-a-stick item and its sprite/model were removed. The container marker uses only the built-in Minecraft WAX_ON particle.
