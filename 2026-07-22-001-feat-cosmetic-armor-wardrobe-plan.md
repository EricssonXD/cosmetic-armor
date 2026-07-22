---
title: "feat: Add server-side cosmetic armor wardrobe"
type: feat
status: active
date: 2026-07-22
---

# feat: Add server-side cosmetic armor wardrobe

## Overview

Add a server-only, vanilla-client-compatible cosmetic armor system to the Fabric
mod. Players keep their real armor in the normal armor slots for protection,
enchantments, durability, and gameplay. A separate wardrobe stores cosmetic
armor sets. The server presents a vanilla chest-style wardrobe UI and sends
per-viewer fake equipment packets so cosmetic armor is rendered without
mutating the player's real armor.

The implementation must not require clients to install this mod. A server
resource pack may enhance cosmetic models later, but vanilla armor items must
remain a working fallback.

---

## Problem Frame

Vanilla clients have no protocol for an independent cosmetic armor layer and
cannot load a new custom screen type from a server-only mod. They can,
however:

- render armor received in the normal entity equipment packet;
- open known vanilla container screens such as generic chest screens; and
- load optional server resource-pack assets.

The feature therefore separates **authoritative gameplay state** from
**client-facing visual state**:

- authoritative armor remains in the player's normal inventory;
- cosmetic sets are server-owned persistent data;
- the wardrobe is a vanilla generic container menu;
- outgoing equipment packets are rewritten per viewer.

This is a Hypixel-like experience, not an implementation of Hypixel's private
server code. Hypixel's public Wardrobe documentation describes armor-set
swapping; its exact packet implementation is not public.

---

## Requirements Trace

- **R1. Server-only installation:** vanilla clients can join without installing
a mod jar.
- **R2. Cosmetic storage:** each player can store multiple cosmetic armor sets
with four armor slots: head, chest, legs, and feet.
- **R3. Cosmetic equip:** selecting a set changes what clients render without
changing the player's real armor or gameplay stats.
- **R4. Vanilla-compatible UI:** `/wardrobe` opens a custom-looking wardrobe
using a supported vanilla container screen; no custom client screen type.
- **R5. Packet resynchronization:** cosmetic visuals survive equipment updates,
joining, respawning, dimension changes, and entity tracking.
- **R6. Safe item handling:** invalid slots, invalid item types, stale clicks,
duplicates, disconnects, and menu closes cannot create or lose items.
- **R7. Verification:** server GameTests cover state and server behavior; a
small real-client manual acceptance pass covers packet rendering because a
server GameTest cannot render a client screen.

---

## Scope Boundaries

- No required client mod.
- No replacement of the vanilla player inventory screen.
- No spoofing of the player's interactive armor inventory slots in the MVP;
the wardrobe screen is the source of truth for cosmetic slots.
- No custom `MenuType` or client-registered screen handler.
- No database or new external dependency.
- No bundled custom armor art in the first implementation; vanilla armor items
are the visual fallback.
- No combat/stat reimplementation. Real armor remains authoritative.
- No arbitrary non-armor cosmetics in the first implementation (for example,
backpacks, wings, particles, or hats made from non-armor items).
- Cosmetic sets are captured as visual-only copies of the player's currently
worn vanilla armor. The MVP does not move physical items into a wardrobe editor.

### Deferred to Follow-Up Work

- Direct wardrobe editing/import from inventory with a durable item-ownership
transaction.
- Configurable wardrobe capacity or permissions.
- Server-hosted resource-pack URL and custom equipment-model assets.
- Cosmetic hats/back items using fake head equipment or passenger entities.
- Packet-level spoofing of the vanilla inventory screen.
- Per-player visibility rules beyond the server's normal tracking/visibility
rules.

---

## Context & Research

### Repository and version constraints

- `Minecraft 26.2`
- `Fabric API 0.155.2+26.2`
- `Fabric Loader 0.19.3+`
- Java 25
- Mojang mappings are used for 26.2; do not copy older Yarn names such as
`EntityEquipmentUpdateS2CPacket` into this project.
- The project has `src/main` and `src/client` source sets but does not yet
configure a `src/gametest` source set. Add the minimal Fabric GameTest setup
when the first server test is introduced; the feature itself belongs in
`src/main` and `src/gametest`.
- This repository has no existing server GameTests. Use Fabric GameTest and
`CustomTestMethodInvoker` once the test source set is configured.

### Relevant code and patterns

- `src/main/java/com/ericsson/cosmeticarmor/CosmeticArmor.java`
  - existing `ModInitializer`, logger, and identifier helper;
  - register wardrobe commands/lifecycle from here unless a dedicated main
    initializer is required by the implementation.
- `src/main/resources/cosmetic-armor.mixins.json`
  - existing server mixin registration; add only the narrow packet mixin(s)
    needed for resynchronization.
- `build.gradle`
  - configure the Fabric GameTest source set before adding `src/gametest` tests.
- `src/main/resources/fabric.mod.json`
  - current main/client entrypoint and mod metadata to preserve.
- `README.md`
  - update with dedicated-server deployment and the real-server GameTest
    workflow once those are added.

No existing inventory, persistence, command, packet, or player-data abstraction
was found. Keep the new boundary small; do not create generic registries or
frameworks for one wardrobe feature.

### Institutional learnings

No `docs/solutions/` entries or project memory relevant to this feature exist.
The current README is the default Fabric template and does not yet document
server-only installation or GameTests; update it in U5.

### External references

- Fabric custom screens:
  <https://docs.fabricmc.net/develop/rendering/gui/custom-screens>
- Fabric Data Attachments:
  <https://docs.fabricmc.net/develop/serialization/data-attachments>
- Fabric networking:
  <https://docs.fabricmc.net/develop/networking>
- Fabric automated testing:
  <https://docs.fabricmc.net/develop/automatic-testing>
- Fabric mappings migration for 26.1+:
  <https://docs.fabricmc.net/develop/porting/mappings/>
- Current protocol packet index:
  <https://minecraft.wiki/w/Java_Edition_protocol/Packets>
- Inventory slot and synchronization reference:
  <https://minecraft.wiki/w/Java_Edition_protocol/Inventory>
- Equipment model resource-pack reference:
  <https://minecraft.wiki/w/Equipment_model>
- Hypixel Wardrobe reference:
  <https://wiki.hypixel.net/Wardrobe>
- Server-side packet prior art:
  <https://github.com/sinbte/ArmorHide>
- Server-side cosmetic prior art using fake equipment:
  <https://modrinth.com/mod/dex-cosmetics>
- Polymer server-side entity rendering documentation:
  <https://polymer.pb4.eu/polymer/entities/>
- Client-mod cosmetic armor contrast:
  <https://github.com/zlainsama/CosmeticArmorReworked>

The prior-art projects are evidence that the packet approach is practical, not
proof that their version-specific APIs can be copied into this repository.

---

## Key Technical Decisions

- **Use a generic chest menu, not a custom screen handler.** A vanilla client
can construct a known generic container screen from server data. A new menu
screen type requires client code.
- **Use Data Attachments for player-owned persistence.** This is the current
Fabric API for persistent player data. Use a codec/serializer for the set
contents and active-set index; do not inject ad hoc player NBT unless the
26.2 API proves unusable during implementation.
- **Keep real armor authoritative.** Cosmetic items never enter the real armor
slots when equipped cosmetically. This preserves vanilla armor calculations and
makes the server the only authority over item ownership.
- **Rewrite `ClientboundSetEquipmentPacket` per recipient.** 26.2's Mojang-
mapped packet is the canonical wire surface. A central outgoing packet mixin is
preferred over scattered refresh calls because it also covers newly tracked
viewers and vanilla equipment updates.
- **Send an explicit refresh after cosmetic selection.** Packet rewriting only
changes packets that already exist; selecting a cosmetic set does not itself
cause vanilla to emit an equipment packet.
- **Use 18 sets as the initial fixed capacity.** This matches the Hypixel-like
reference and fits one 3-row generic chest layout. Keep the value as one local
constant, not a configuration system.
- **Capture copies instead of moving items in the MVP.** `/wardrobe save <slot>`
copies the player's current vanilla armor into server-owned visual state. The
physical armor never leaves the real inventory, eliminating editor transaction,
duplication, and crash-recovery complexity.
- **Validate captured items server-side.** Only vanilla humanoid armor items are
accepted for the corresponding slot, with count one and bounded component data.
- **Do not spoof inventory contents in the MVP.** Spoofing armor slots in the
player inventory screen would require rewriting bulk/per-slot packets and
handling click correction without desynchronizing the real inventory. The
wardrobe screen displays cosmetic sets separately.

---

## Open Questions

### Resolved during planning

- **Can this be server-only?** Yes, for vanilla-compatible container UI and
fake entity equipment rendering.
- **Can cosmetics preserve real armor stats?** Yes, if real armor stays in the
normal armor slots and only outgoing visual equipment is replaced.
- **Can the UI be a genuinely new client screen?** No; the MVP uses a generic
chest screen instead.
- **Which equipment packet name applies?** Use the 26.2 Mojang-mapped
`ClientboundSetEquipmentPacket`, verified against the compiled mappings.

### Deferred to implementation

- Whether the local client applies a fake equipment packet to its own player
model consistently in third-person view on 26.2. Resolve in U1 with a two-
player manual proof of concept; do not hide this uncertainty behind tests.
- The exact Fabric tracking callback or narrow server mixin point for newly
tracked player entities. Prefer Fabric's entity-tracking API; fall back to a
small `ServerEntity` pairing mixin if needed.
- The exact Data Attachment codec signatures in Fabric API 0.155.2. Confirm
against the compile-time API rather than copying a different Minecraft version.
- The exact vanilla armor item allowlist and component-size bound. Keep it
explicit and reject unknown/modded item IDs in the server-only MVP.
- Whether a future resource-pack equipment model is needed for custom art;
that work is outside this plan.

---

## High-Level Technical Design

> This illustrates the intended approach and is directional guidance for review,
> not implementation specification. The implementing agent should treat it as
> context, not code to reproduce.

```mermaid
sequenceDiagram
    participant P as Player
    participant S as Server mod
    participant V as Viewer client
    participant M as Real armor state
    participant C as Cosmetic attachment

    P->>S: /wardrobe
    S->>P: Generic chest menu
    P->>S: Click set / edit slot
    S->>C: Validate and persist cosmetic set
    S->>S: Select active set
    S->>V: Fake ClientboundSetEquipmentPacket
    Note over M: Real armor remains unchanged

    V->>S: Starts tracking player / receives armor update
    S->>S: Rewrite visual armor for this viewer
    S->>V: Cosmetic equipment packet
```

The packet rewrite must preserve main-hand/off-hand and non-armor equipment
pairs, replace only head/chest/legs/feet, and send an empty stack when the
active cosmetic slot is empty. The server must never trust the client-provided
cosmetic item stack without validating its armor slot and ownership.

---

## Implementation Units

- [x] U1. **Prove 26.2 packet rendering and refresh path**

**Goal:** Establish the smallest working server-only visual override before
building persistence or a UI around an unverified assumption.

**Requirements:** R1, R3, R5

**Dependencies:** None

**Files:**
- Create: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/CosmeticEquipmentService.java`
- Create: `src/gametest/java/com/ericsson/cosmeticarmor/CosmeticEquipmentGameTest.java`
- Modify: `build.gradle` to configure the Fabric GameTest source set
- Create: `src/gametest/resources/fabric.mod.json`
- Modify: `src/main/java/com/ericsson/cosmeticarmor/CosmeticArmor.java`
- Modify: `src/main/resources/cosmetic-armor.mixins.json` only if a
  packet-send mixin is required
- Create if required:
  `src/main/java/com/ericsson/cosmeticarmor/mixin/EquipmentPacketMixin.java`

**Approach:**
- Use the exact 26.2 Mojang-mapped equipment packet.
- Build a pure mapping/override path that takes a target player, active
  cosmetic slots, and an outgoing equipment list and returns the visual list.
- Keep a service method that explicitly refreshes the target for currently
  tracked viewers after selection.
- Add one central packet rewrite point in the per-connection send path, not in
  the packet constructor. The hook has both the recipient connection and the
  packet's target entity; it must clone/replace the packet for that recipient
  only, preserve normal visibility checks, and leave packets for players
  without an active cosmetic set untouched.
- Keep the pure equipment-list mapping separate from recipient lookup and the
  tracked-viewer refresh method so each concern can be tested independently.
- Handle self-view only after testing it; if the local client ignores the
  override, record the limitation rather than spoofing interactive inventory
  slots prematurely.

**Patterns to follow:** The existing narrow mixin in
`src/main/java/com/ericsson/cosmeticarmor/mixin/ExampleMixin.java`; keep packet
logic in one service instead of spreading it across event handlers.

**Test scenarios:**
- Happy path: a target with four cosmetic stacks produces head/chest/legs/feet
  visual replacements while main-hand and off-hand remain unchanged.
- Edge case: an empty cosmetic slot produces an empty equipment stack and does
  not accidentally retain real armor in that slot.
- Edge case: a target with no active cosmetic set receives the original
  equipment list unchanged.
- Error path: a malformed or unsupported equipment list is rejected or passed
  through without mutating server inventory state.
- Integration: selecting a cosmetic set sends an immediate visual refresh to
  existing viewers; a later vanilla equipment update is rewritten again.
- Manual acceptance: two vanilla clients observe cosmetic armor while the
  target's real protection remains active. Lifecycle scenarios are verified in
  U4.

**Verification:** The packet path compiles against 26.2 mappings, GameTests
cover deterministic mapping behavior, and the focused manual check confirms
that the visual packet does not alter real armor.

---

- [x] U2. **Add persistent wardrobe state and validation**

**Goal:** Store 18 cosmetic sets per player and provide one server-authoritative
API for capturing, selecting, and clearing them.

**Requirements:** R2, R3, R6

**Dependencies:** U1 for the equipment-service input contract

**Files:**
- Create: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeState.java`
- Create: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeService.java`
- Create: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeAttachment.java`
- Create: `src/gametest/java/com/ericsson/cosmeticarmor/WardrobeStateGameTest.java`
- Modify: `src/gametest/resources/fabric.mod.json`
- Modify: `src/main/java/com/ericsson/cosmeticarmor/CosmeticArmor.java`

**Approach:**
- Represent a set as four one-item vanilla armor stacks. Set names are outside
  the MVP; the UI identifies sets by slot number.
- Register one namespaced persistent attachment key with an explicit format
  version, codec, and copy-on-death behavior. Use the Fabric codec/serializer
  path for `ItemStack` data and registry-aware decoding.
- Store the fixed set list and active-set index in that attachment. Decode each
  armor slot independently so one invalid slot can be quarantined without
  destroying valid sets; never overwrite undecodable raw data with an empty
  attachment automatically.
- Expose operations for read, capture current armor, clear set, select set, and
  clear active set. Every accepted command mutation writes through to the
  attachment before returning success.
- Validate captured items against an explicit vanilla armor allowlist, require
  count one, bound component/NBT size, copy the stack, and reject
  empty/non-armor/wrong-slot items.
- Preserve attachments across respawn/death behavior; cosmetic sets are visual
  copies and are not physical inventory items.

**Patterns to follow:** Keep state mutation in one service, and register its
setup from the existing `CosmeticArmor` initializer. Use immutable snapshots or
copies so callers cannot mutate attached stacks behind the service's back.

**Test scenarios:**
- Happy path: capture four valid vanilla armor stacks, select the set, reload
  the state, and recover equivalent item data and active index.
- Edge case: empty sets and cleared active selection serialize and deserialize
  without null slots or invalid indices.
- Edge case: wrong armor type, count greater than one, modded/unknown item IDs,
  and oversized component data are rejected.
- Error path: invalid attachment data falls back to a safe empty state without
  crashing player login and does not overwrite the raw corrupt data until a
  deliberate recovery action.
- Integration: changing the active set calls the equipment refresh contract
  without changing `Player`'s real armor stacks.
- Integration: capturing an item and then mutating the player's real stack does
  not mutate the stored cosmetic copy.

**Verification:** State survives server save/reload, rejects invalid input, and
never shares mutable `ItemStack` instances with caller-owned inventory data.

---

- [x] U3. **Implement the vanilla wardrobe menu and commands**

**Goal:** Provide a custom-looking, vanilla-compatible menu for selecting
cosmetic sets, without introducing an editable server-side item container.

**Requirements:** R1, R2, R4, R6

**Dependencies:** U2

**Files:**
- Create: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeMenu.java`
- Create: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeCommands.java`
- Create: `src/gametest/java/com/ericsson/cosmeticarmor/WardrobeMenuGameTest.java`
- Modify: `src/gametest/resources/fabric.mod.json`
- Modify: `src/main/java/com/ericsson/cosmeticarmor/CosmeticArmor.java`

**Approach:**
- Register `/wardrobe`, `/wardrobe save <1-18>`, `/wardrobe clear <1-18>`,
  and `/wardrobe off` from the main initializer.
- Open a `GENERIC_9x3` vanilla chest menu through `ServerPlayer.openMenu` and
  `SimpleMenuProvider`. Do not register a custom `MenuType` or client screen.
- Use the top container slots `0-17` as the fixed 18 set buttons; use slots
  `18-20` for the active-set indicator, turn-off control, and usage hint. Leave
  slots `21-26` as inert filler. The player inventory is not exposed as a
  cosmetic editor.
- Use one representative armor icon plus lore listing all four pieces, with
  explicit text for empty, active, and inactive states. Do not rely on color
  alone.
- The flow is fixed: `/wardrobe` opens the list; clicking a set equips it;
  `/wardrobe save <slot>` captures the currently worn armor; `/wardrobe clear
  <slot>` removes a stored visual copy; `/wardrobe off` disables rendering;
  reopening the menu returns to the same list.
- Clicking a populated or empty set button selects that active set and calls
  U1's visual refresh. Empty sets render empty armor and are valid selections.
- `/wardrobe save <slot>` copies the player's currently worn vanilla armor into
  the selected set and immediately persists it. It never removes or duplicates
  physical inventory items.
- `/wardrobe clear <slot>` removes only the visual copy; `/wardrobe off` clears
  the active set without deleting stored sets.
- Reject invalid slot numbers and all clicks that target filler/control slots
  with no defined action. Send a short localized feedback message for success,
  invalid input, denied/stale actions, and persistence failure.

**Patterns to follow:** Keep wardrobe logic in the main source set and avoid
`src/client/**`. Use vanilla `GenericContainer`/chest menu behavior so the
unmodified client can construct the screen.

**Test scenarios:**
- Happy path: `/wardrobe` opens a `GENERIC_9x3` screen and displays all 18 set
  controls to a vanilla-compatible client.
- Happy path: clicking a stored set selects it and refreshes visual equipment;
  real armor remains unchanged.
- Happy path: `/wardrobe save <slot>` captures the current armor without changing
  physical inventory counts or stacks.
- Edge case: empty sets, active-set status, and off state are distinguishable
  through item names/lore and not color alone.
- Error path: invalid slot numbers and stale/foreign menu clicks do not change
  wardrobe state and return feedback.
- Integration: save, select, clear, and off operations persist across reconnect.

**Verification:** A vanilla client opens the exact generic chest screen without a
missing-screen error; the only operation that creates cosmetic data is a
server-validated copy of currently worn vanilla armor.

---

- [x] U4. **Complete lifecycle and tracking resynchronization**

**Goal:** Ensure visual overrides are correct whenever clients begin or resume
tracking a player.

**Requirements:** R3, R5, R6

**Dependencies:** U1, U2, U3

**Files:**
- Modify: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/CosmeticEquipmentService.java`
- Create or modify: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeLifecycleListener.java`
- Create or modify: `src/main/java/com/ericsson/cosmeticarmor/mixin/EquipmentPacketMixin.java`
- Modify: `src/main/resources/cosmetic-armor.mixins.json`
- Create: `src/gametest/java/com/ericsson/cosmeticarmor/WardrobeLifecycleGameTest.java`
- Modify: `src/gametest/resources/fabric.mod.json`

**Approach:**
- Cover join, player load, respawn, dimension change, death, armor changes,
  visibility changes, active-set changes, and reconnect.
- Use the per-connection send-path rewrite for initial pairing and all vanilla
  equipment packets; this is the ordering-sensitive path that prevents a real-
  armor flash during tracking. Add an explicit refresh only after an active-set
  change, slot capture, slot clear, or active-set clear.
- Prefer Fabric entity-tracking callbacks only for the explicit refresh if the
  send-path rewrite does not already cover the lifecycle. If tracking callbacks
  cannot target player pairing reliably in 26.2, use a narrow pairing mixin.
- Refresh only the target entity and its normal tracked viewers. Do not add a
  global per-tick broadcast loop unless runtime testing proves a lifecycle hook
  cannot cover the needed path.
- Preserve server visibility rules: the mod must not reveal a vanished or
  otherwise hidden player by sending an extra packet.

**Patterns to follow:** The current narrow `ExampleMixin` and Fabric lifecycle
APIs; keep lifecycle cleanup adjacent to the wardrobe service rather than
adding a new event framework.

**Test scenarios:**
- Happy path: a player with an active set is tracked by a new viewer and the
  initial equipment packet is cosmetic before any later refresh.
- Happy path: changing real armor while cosmetics are active changes gameplay
  state but leaves the viewer's rendered armor cosmetic.
- Edge case: respawn, death, dimension change, reconnect, and re-tracking do
  not revert the visual state to real armor after the first tick.
- Edge case: selecting, saving, clearing, or turning off a set immediately
  removes stale cosmetic pieces and shows empty/real fallback equipment.
- Error path: clearing or corrupting wardrobe state causes a safe real-equipment
  fallback and no packet exception.
- Integration: a hidden/vanished target is not exposed to viewers by wardrobe
  refresh logic.

**Verification:** Lifecycle tests cover deterministic state transitions, and the
manual two-client acceptance pass shows no persistent real-armor flash after
join, respawn, dimension change, or re-tracking.

---

- [x] U5. **Harden persistence and failure recovery**

**Goal:** Close item-loss, duplication, and malformed-data paths before calling
the feature complete.

**Requirements:** R2, R6, R7

**Dependencies:** U2, U3, U4

**Files:**
- Modify: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeService.java`
- Modify: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeLifecycleListener.java`
- Create: `src/gametest/java/com/ericsson/cosmeticarmor/WardrobeIntegrityGameTest.java`
- Modify: `README.md`

**Approach:**
- Audit command failure, disconnect, death/respawn, reconnect, server stop,
  invalid attachment decode, and active-set clearing. There is no temporary
  editor inventory in the MVP, so there is no item-transfer transaction to
  reconcile.
- Use write-through attachment mutations and stack copies. A saved cosmetic
  copy is never removed from or returned to the physical player inventory.
- Ensure the active set index is clamped when sets are cleared or data is
  migrated; preserve valid sets when one slot is malformed.
- Keep the test source-set manifest in sync as each new GameTest class lands so
  every planned test actually runs.
- Document the server-only requirement, commands, vanilla-client UI limits,
  and the fact that cosmetics affect rendering only.

**Test scenarios:**
- Happy path: repeated save/select/clear/off cycles preserve exact physical
  inventory counts and stored visual components.
- Edge case: death, respawn, disconnect, reconnect, and server stop/reload
  preserve the active set and cosmetic copies.
- Edge case: one malformed serialized slot is quarantined while other sets
  remain usable; raw corrupt data is not silently overwritten.
- Error path: invalid command input or persistence failure leaves the prior
  active set and physical inventory unchanged.
- Integration: all new GameTest classes are registered and execute as part of
  the configured server GameTest source set.

**Verification:** Integrity tests pass without any physical-item ownership
transaction, the new tests are registered, and README behavior claims match
the actual server-only implementation.

---

## Dependency Graph

```mermaid
flowchart TB
    U1[U1 Packet proof of concept]
    U2[U2 Persistent state and validation]
    U3[U3 Vanilla wardrobe menus]
    U4[U4 Lifecycle and tracking resync]
    U5[U5 Persistence and recovery]

    U1 --> U2
    U2 --> U3
    U1 --> U4
    U2 --> U4
    U3 --> U4
    U2 --> U5
    U3 --> U5
    U4 --> U5
```

---

## System-Wide Impact

- **Player state:** persistent attachments become part of player save/load
  lifecycle and must tolerate malformed or old data.
- **Inventory authority:** the real player inventory remains authoritative;
  menu slots and attachments must never retain duplicate references to the same
  item.
- **Networking:** outgoing equipment packets become recipient-dependent. The
  rewrite must preserve vanilla visibility and tracking behavior.
- **Menus:** generic chest screens add server-side click, drag, shift-click, and
  close handling. Any unhandled action is a potential item-loss or duplication
  path.
- **Rendering:** clients render the cosmetic view only; server-side armor
  attributes, durability, and enchantment logic continue to use real armor.
- **Error propagation:** invalid attachments should degrade to an empty wardrobe;
  packet rewrite failures should pass through canonical equipment rather than
  disconnecting the player.
- **Unchanged invariants:** existing gamerules, raid behavior, villager behavior,
  client source set, and existing mod behavior remain unchanged.

---

## Risks & Dependencies

| Risk | Mitigation |
|------|------------|
| 26.2 mappings differ from older packet examples | Use Mojang-mapped `ClientboundSetEquipmentPacket` and verify against the compiled jar before implementation. |
| A one-shot fake packet is overwritten by vanilla | Rewrite outgoing equipment packets centrally and refresh after active-set changes. |
| New viewers briefly see real armor | Cover entity tracking/pairing and validate with a two-client test. |
| Self-view behaves differently from other viewers | Prove it in U1; do not pretend GameTests validate client rendering. Keep vanilla inventory slots authoritative in MVP. |
| Menu clicks duplicate or lose items | Use server-side slot validation, atomic transfer, copies, and integrity tests for every exit path. |
| Resource-pack custom armor does not use item models when worn | Treat vanilla armor as the required fallback and investigate equipment-model assets in a separate follow-up plan. |
| Packet mixin is brittle across mappings | Keep it narrow, document the target method, and prefer Fabric tracking APIs where they cover the lifecycle. |
| Large viewer refresh cost | Send only to normal tracked viewers; avoid a global polling loop. If a temporary global scan is unavoidable, mark its throughput ceiling with a `ponytail:` comment and replace it with tracking callbacks later. |

---

## Phased Delivery

### Phase 1: Rendering proof

Complete U1 first. If fake equipment does not produce acceptable self/other
views on 26.2, stop and resolve that constraint before building the UI.

### Phase 2: Core server feature

Complete U2 and U3: persistent cosmetic sets, the generic chest UI, secure item
movement, and active-set selection.

### Phase 3: Production lifecycle

Complete U4 and U5: tracking refreshes, respawn/dimension handling, persistence
hardening, and documentation.

Resource-pack custom models remain a separate follow-up after the vanilla
implementation is proven.

---

## Success Criteria

- A vanilla client connects without this mod installed.
- `/wardrobe` opens without a missing-screen or custom-payload error.
- A player can store valid helmet, chestplate, leggings, and boots in a set.
- Selecting a set changes the target's rendered armor for other players.
- The target's real armor, protection, enchantments, durability, and inventory
  remain authoritative and functional.
- Visual state survives join, respawn, dimension change, real armor changes, and
  new entity tracking.
- Invalid clicks and malformed data cannot duplicate or lose items.
- The core feature does not depend on a resource pack.

---

## Documentation / Operational Notes

Update `README.md` with:

- `/wardrobe`, `/wardrobe save`, `/wardrobe clear`, and `/wardrobe off` usage;
- the 18-set limit;
- the distinction between real armor and cosmetic visual copies;
- vanilla-client behavior and the lack of a required resource pack;
- the fact that the custom UI is a `GENERIC_9x3` chest-style screen;
- known self-view limitations found by U1; and
- the existing server-only installation instructions.

Do not advertise this as a true client-side custom armor layer. The accurate
claim is: **server-owned visual copies of vanilla armor rendered through
vanilla equipment packets, with a vanilla-compatible wardrobe menu**.

A future resource-pack/custom-equipment-model effort should be planned
separately after the vanilla packet path is validated.

---

## Sources & References

- Repository entry point: `src/main/java/com/ericsson/cosmeticarmor/CosmeticArmor.java`
- Repository mixin registration: `src/main/resources/cosmetic-armor.mixins.json`
- GameTest source-set configuration: `build.gradle`
- GameTest manifest to create: `src/gametest/resources/fabric.mod.json`
- Fabric custom screens: <https://docs.fabricmc.net/develop/rendering/gui/custom-screens>
- Fabric Data Attachments: <https://docs.fabricmc.net/develop/serialization/data-attachments>
- Fabric networking: <https://docs.fabricmc.net/develop/networking>
- Fabric mappings migration: <https://docs.fabricmc.net/develop/porting/mappings/>
- Fabric automated testing: <https://docs.fabricmc.net/develop/automatic-testing>
- Minecraft protocol packets: <https://minecraft.wiki/w/Java_Edition_protocol/Packets>
- Minecraft inventory synchronization: <https://minecraft.wiki/w/Java_Edition_protocol/Inventory>
- Minecraft equipment models: <https://minecraft.wiki/w/Equipment_model>
- Hypixel Wardrobe: <https://wiki.hypixel.net/Wardrobe>
- ArmorHide packet prior art: <https://github.com/sinbte/ArmorHide>
- Dex Cosmetics prior art: <https://modrinth.com/mod/dex-cosmetics>
- Polymer entity rendering: <https://polymer.pb4.eu/polymer/entities/>
- Client-mod cosmetic armor contrast: <https://github.com/zlainsama/CosmeticArmorReworked>
