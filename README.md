# Planned Features for First Release (v1.0.0)

> Note: Some features may not function optimally in multiplayer environments and will require further testing and optimization.

## Items
- Cardboard Boxes (Multiple Sizes)
- Cardboard Armor Set
- Cardboard Sword
- Paper Plane
- Large Paper Plane
- Colored Paper Planes
- Colored Paper
- Confetti

## Decorative Blocks
- Confetti Layer
- Paper Layers and Piles
- Cardboard Layers and Piles
- Printer
- Photocopier
- Nightstand (Small Storage, Similar to a Tiny Chest)
- Iron File Cabinet (Small Storage, Similar to a Tiny Chest)
- Chalkboard
- Corkboard

## Future Features (v1.x.x)
> *Note: Features marked with [?] are under consideration and may not be included.*

- Paper Planes Transporting Items [?]
- Explosive Charge Paper Plane
- Throwing Explosive Charges from Large Paper Plane
- Paper Letters
- Paper Plane Letters [?]
- Mailboxes [?]
- Letter Stamps [?]
- Capturing Mobs Inside Cardboard Boxes
- Storing an Entire Block Inside a Cardboard Box [?]
- Paper Boat and Paper Boat Hat
- Drawing on Paper [?]
- Paper Posters [?]
- Adding Logos to Cardboard Boxes [?]

**Full Changelog**: https://github.com/Garkatron/BTA-Paperwork/commits/1.0.0

## Development

Commands run inside the Nix dev shell (see `flake.nix`):

```sh
just check    # source hygiene + tests (what CI and the pre-commit hook run)
just build    # compile, process resources and run the checks
just test     # JUnit tests only
just hooks    # point git at the tracked pre-commit hook (.githooks)
```

The pre-commit hook runs `nix develop --command ./gradlew check -q`.
