# Implementation progress

The implementation units U1-U5 are present and all 12 Fabric GameTests pass (`./gradlew build`). The plan is not fully finished because the required real-client acceptance pass is still outstanding.

- [x] U1: Packet rendering and refresh path
- [x] U2: Persistent wardrobe state and validation
- [x] U3: Vanilla wardrobe menu and commands
- [x] U4: Lifecycle and tracking resynchronization
- [x] U5: Persistence and failure recovery
- [x] Automated verification: `./gradlew build`
- [ ] Manual two-vanilla-client acceptance test: connect without the mod, open `/wardrobe`, save/select/off a set, and confirm real armor stats remain active
- [ ] Verify self-view behavior in first/third person and document any 26.2 limitation
- [ ] Verify no real-armor flash or stale cosmetics across join, respawn, dimension change, armor changes, disconnect/reconnect, and re-tracking
- [ ] Mark the implementation plan `status: complete` after the manual checks pass

## Planned follow-up

- [ ] Implement `docs/plans/2026-07-22-001-feat-per-piece-cosmetic-visibility-plan.md`
