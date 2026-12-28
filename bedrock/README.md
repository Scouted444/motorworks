# Motorworks for Bedrock

`python3 build.py 1.2.3` writes the add-ons to `dist/`. It needs Python with numpy and Pillow, and ffmpeg.

- `data/` holds the vehicles as exported from the Java models. After changing a model there, run `tools/BedrockExport.java`
  in a dev client and then `tools/pack_models.py <export folder>`.
- `vehicles.py` makes the vehicle entities, `blocks.py` the blocks, `build.py` everything else (items, recipes, names, sounds).
- `scripts/` is the add-on's own script. `physics.js` is a port of `CarPhysics.java`.
