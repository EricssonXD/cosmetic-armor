---
title: "feat: Add per-piece cosmetic armor visibility"
type: feat
status: active
date: 2026-07-22
---

# feat: Add per-piece cosmetic armor visibility

## Overview

Change cosmetic armor empty-slot behavior and add per-piece visibility controls.
An active set renders its saved cosmetic piece when one exists; otherwise it
falls back to the player's real armor. Each armor piece can be explicitly
hidden from viewers through the vanilla wardrobe UI. A red control means the
piece is hidden entirely; a green control means it is visible using the saved
cosmetic piece or the real armor fallback.

This is a follow-up to the repository-root plan `2026-07-22-001-feat-cosmetic-armor-wardrobe-plan.md`.

---

## Problem Frame

The current packet rewrite treats an empty cosmetic slot as an empty equipment
stack, so selecting a set with no saved helmet, chestplate, leggings, or boots
makes that real armor disappear visually. Empty saved slots should instead
show the player's actual armor by default. Players still need an intentional
way to show skin for only selected pieces without changing authoritative armor
or requiring a client mod.

The server remains authoritative for gameplay. The UI changes only the visual
projection sent to viewers; real armor, attributes, enchantments, durability,
and inventory contents remain untouched.

---

## Requirements Trace

- R1. Empty cosmetic slots render the player's actual armor by default.
- R2. Players can toggle helmet, chest, legs, and feet visibility independently.
- R3. A hidden piece sends an empty equipment stack and reveals the player's skin.
- R4. Visibility preferences persist per wardrobe set across reconnect, respawn,
dimension changes, and server restart/reload.
- R5. The existing vanilla-client-compatible menu and packet lifecycle behavior
remain intact.
- R6. Invalid, stale, or foreign menu clicks cannot change another set or move
physical items.
- R7. Other normal viewers receive the same active-set visibility mask; this is
not a per-viewer preference. Self-view behavior is verified manually and any
26.2 client limitation is documented.

---

## Scope Boundaries

- No client mod, custom screen type, or resource pack.
- No editing or transferring physical armor through the wardrobe menu.
- No new non-armor cosmetic types.
- No per-viewer visibility preferences; the active set's visibility mask is the
same for the target and every normal viewer connection. Self-view remains a
client-behavior verification item, not a second state model.
- No change to real armor slots or gameplay calculations.

### Deferred to Follow-Up Work

- Per-viewer cosmetic visibility rules.
- Independent cosmetic-piece import from arbitrary inventory slots.
- Custom controls or art beyond vanilla item and stained-glass-pane icons.

---

## Context & Research

### Relevant Code and Patterns

- `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeState.java`
  currently stores four cosmetic stacks per set and normalizes empty slots.
- `src/main/java/com/ericsson/cosmeticarmor/wardrobe/CosmeticEquipmentService.java`
  currently rewrites an empty cosmetic stack over real armor and is the central
  place to apply the new fallback/hidden decision.
- `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeMenu.java`
  owns the generic `GENERIC_9x3` display and rejects item-transfer actions.
- `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeService.java`
  is the write-through attachment mutation boundary.
- `src/gametest/java/com/ericsson/cosmeticarmor/`
  contains the existing packet, state, menu, lifecycle, and integrity tests.

The repository has no relevant `docs/solutions/` learnings. Existing local
patterns are sufficient; no new dependency or external framework is needed.

---

## Key Technical Decisions

- **Store a four-bit hidden mask on each wardrobe set.** Use one canonical
mapping: bit 0 = HEAD/helmet, bit 1 = CHEST/chestplate, bit 2 = LEGS/leggings,
and bit 3 = FEET/boots. Mask unknown bits during decode.
- **Keep empty cosmetic stacks distinct from hidden pieces.** With the hidden
bit clear, an empty saved piece passes through the real equipment stack. With
the bit set, the packet contains an empty stack. A non-empty saved piece still
renders as the cosmetic item when visible.
- **Default new and legacy sets to visible.** Add the mask as an optional
serialized field with a zero default so existing attachment data remains
readable without an empty-wardrobe reset.
- **Use a fixed bottom-row control map.** Keep set buttons in slots 0–17;
reserve slots 18–21 for helmet, chestplate, leggings, and boots visibility;
slot 22 for active-set status; slot 23 for off; slot 24 for the usage hint; and
slots 25–26 as filler. Use green/red stained-glass panes with state-first text.
Controls operate on the active set only; selecting a set continues to activate
it first.
- **Apply one mask to every normal viewer.** Packet rewriting remains
recipient-specific for tracking/visibility, but it does not vary the selected
piece by recipient.
- **Preserve visibility preferences when `/wardrobe save` replaces stacks.**
Saving changes the visual copies, not the player's preference to hide a piece.
A new set starts with all four pieces visible.
- **Refresh through the existing service boundary.** Every toggle persists
before sending the same targeted equipment refresh used by select, save, clear,
and off. The central outgoing-packet rewrite remains unchanged in purpose.

---

## Open Questions

### Resolved During Planning

- **What does green mean for an empty saved slot?** The piece is visible and
falls back to the player's actual armor.
- **What does red mean?** The piece is hidden entirely, regardless of whether a
saved cosmetic stack exists.
- **Which set do piece controls modify?** The currently active set; inactive sets
are edited by selecting them first.
- **Should saving reset toggles?** No. Existing set preferences survive a save;
new sets default to visible.
- **What does clearing a set do to its mask?** Clear the four cosmetic stacks and
reset the mask to visible. `/wardrobe clear` removes the whole set's visual
configuration; `/wardrobe off` only disables the active set and preserves its
mask for the next selection.
- **What happens with no active set?** The four visibility controls are disabled
and labeled `Select a set first`; selecting any set activates it and enables the
controls.
- **How are controls interpreted?** Accept only the normal pickup action with
button 0. Reject quick-move, drag, player-inventory, unsupported-button, and
stale actions without mutation.
- **How is state made accessible?** Use translatable, state-first names and lore;
color is supplemental. Include the current render source: saved cosmetic or
real-armor fallback.

### Deferred to Implementation

- Whether the format-version field needs a migration bump after verifying the
attachment codec's handling of optional fields in the current Fabric API.
- Whether the local client applies self-view equipment overrides consistently in
first- and third-person view; verify manually rather than adding inventory-slot
spoofing.

---

## High-Level Technical Design

> This illustrates the intended approach and is directional guidance for review,
> not implementation specification. The implementing agent should treat it as
> context, not code to reproduce.

| Active set state | Hidden bit | Saved cosmetic piece | Rendered equipment |
|---|---:|---|---|
| off | n/a | any | real armor |
| on | clear | present | saved cosmetic piece |
| on | clear | empty | real armor |
| on | set | present or empty | empty stack / skin |

The menu displays four display-only controls for the active set. Slots 18–21
are always the armor-piece controls in helmet, chestplate, leggings, boots order;
slots 22–24 are status, off, and hint. With no active set, slots 18–21 are
disabled and explain that a set must be selected first. A valid pickup/button-0
click flips one hidden bit, writes the attachment, refreshes the target's normal
viewers, and redraws the menu. All menu stacks remain display-only and cannot
enter the player inventory.

---

## Implementation Units

- [ ] U1. **Separate empty-slot fallback from explicit hiding**

**Goal:** Make packet projection preserve real armor for empty cosmetic slots
unless the corresponding hidden bit is set.

**Requirements:** R1, R3, R5

**Dependencies:** None

**Files:**
- Modify: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeState.java`
- Modify: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/CosmeticEquipmentService.java`
- Test: `src/gametest/java/com/ericsson/cosmeticarmor/CosmeticEquipmentGameTest.java`
- Test: `src/gametest/java/com/ericsson/cosmeticarmor/WardrobeLifecycleGameTest.java`

**Approach:**
- Add a per-set hidden mask with visible-by-default semantics.
- Make the equipment rewrite choose among real armor, saved cosmetic armor, and
empty equipment using the decision matrix above.
- Leave inactive wardrobes and non-armor equipment unchanged.

**Patterns to follow:**
- Keep projection logic pure and centralized in
`CosmeticEquipmentService.rewrite`.
- Return copies for replacement stacks and never mutate the player's inventory.

**Test scenarios:**
- Happy path: for HEAD, CHEST, LEGS, and FEET, an empty cosmetic slot with a
real equipped item passes through that real item.
- Happy path: for each armor slot, a saved cosmetic item renders instead of the
real item.
- Edge case: toggling an empty slot to hidden renders an empty stack/AIR.
- Edge case: hidden state hides a saved cosmetic piece as well as an empty slot.
- Error path: malformed/unknown hidden bits are ignored without changing real
armor state.
- Integration: inactive and off states continue passing canonical equipment
through unchanged.

**Verification:** The projection tests prove all four render outcomes and show
that real armor stacks are not mutated.

---

- [ ] U2. **Persist per-set visibility preferences**

**Goal:** Serialize, validate, copy, and mutate the hidden mask safely for all
18 wardrobe sets.

**Requirements:** R2, R4, R6

**Dependencies:** U1

**Files:**
- Modify: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeState.java`
- Modify: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeService.java`
- Test: `src/gametest/java/com/ericsson/cosmeticarmor/WardrobeStateGameTest.java`
- Test: `src/gametest/java/com/ericsson/cosmeticarmor/WardrobeIntegrityGameTest.java`

**Approach:**
- Add state operations to query and toggle one armor slot without exposing
mutable `ItemStack` or mutable set internals.
- Keep hidden bits inside each set so inactive sets retain their own choices.
- Decode missing masks as zero for existing saved data and sanitize out-of-range
bits.
- Preserve a set's hidden mask when `/wardrobe save` replaces its captured
stacks. `/wardrobe clear` resets the cleared set's mask to visible; select and
off preserve stored masks.

**Patterns to follow:**
- Use immutable state replacement and write-through attachment mutation as in
`WardrobeService.capture`, `select`, and `clear`.
- Continue quarantining invalid item data per slot.

**Test scenarios:**
- Happy path: toggling each armor slot changes only that slot's hidden bit.
- Happy path: hidden masks survive codec round-trip for all four pieces.
- Edge case: missing mask decodes as visible for all pieces.
- Edge case: unknown mask bits are discarded and do not create an invalid slot.
- Integration: saving over an existing set preserves its visibility preferences
while updating only the copied armor stacks.
- Error path: invalid armor slot input returns failure and leaves the prior state
unchanged.

**Verification:** State and integrity tests prove independent per-set toggles,
backward-compatible decoding, and no shared mutable stacks.

---

- [ ] U3. **Add vanilla UI visibility toggles**

**Goal:** Let players toggle each piece from the existing generic chest menu with
clear visible/hidden feedback and no item-transfer paths.

**Requirements:** R2, R3, R5, R6

**Dependencies:** U2

**Files:**
- Modify: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeMenu.java`
- Modify: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeCommands.java`
  only if menu refresh/feedback integration requires it
- Create or modify: `src/main/resources/assets/cosmetic-armor/lang/en_us.json`
- Test: `src/gametest/java/com/ericsson/cosmeticarmor/WardrobeMenuGameTest.java`

**Approach:**
- Reserve slots 18–21 for helmet, chestplate, leggings, and boots in that fixed
left-to-right order; keep status/off/hint in slots 22–24 and filler in 25–26.
- Render a green stained-glass pane for shown and a red stained-glass pane for
hidden. Use translatable, state-first names/lore such as `Helmet visibility:
Shown — using real armor fallback` and `Helmet visibility: Hidden — skin shown`.
- When no set is active, render disabled controls labeled `Select a set first`.
- Restrict toggles to the active set and accept only pickup/button 0. On a valid
click, toggle through `WardrobeService`, persist first, refresh equipment, redraw
the menu, and send concise success feedback. On failure or disabled/no-op input,
leave state unchanged and send feedback where appropriate.
- Reject filler, player-inventory, drag, quick-move, unsupported-button, and
stale/foreign actions without changing state or physical inventory.

**Patterns to follow:**
- Reuse `WardrobeMenu`'s existing display-only `SimpleContainer`,
`quickMoveStack`, `canDragTo`, and feedback conventions.
- Keep the UI in `src/main`, not `src/client`.

**Test scenarios:**
- Happy path: opening with no active set shows four disabled controls labeled
`Select a set first`.
- Happy path: selecting a set enables four green shown controls; an empty piece
is labeled as real-armor fallback.
- Happy path: pickup/button-0 on each of the four controls changes only that
piece to red/hidden, immediately refreshes equipment, and gives confirmation
feedback.
- Happy path: reopening or switching sets shows each set's own mask and a new
or legacy set starts with four green/shown controls.
- Edge case: clear resets all four controls for that set to shown/green, while
off preserves the stored mask.
- Error path: clicks on filler, player inventory, drag, quick-move, unsupported
buttons, or stale/foreign menu actions do not mutate state.
- Integration: a valid click persists the toggle and triggers the same visual
refresh contract as selecting a set; reconnecting or re-tracking restores the
same mask.

**Verification:** A vanilla client sees explicit per-piece visible/hidden state,
and no menu action can move or duplicate a physical item.

---

- [ ] U4. **Harden lifecycle and documentation coverage**

**Goal:** Ensure toggled visibility remains correct across all existing packet
refresh paths and document the new behavior.

**Requirements:** R4, R5, R6

**Dependencies:** U1, U2, U3

**Files:**
- Modify: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/CosmeticEquipmentService.java`
  only if lifecycle refresh needs adjustment
- Modify: `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeLifecycleListener.java`
  only if lifecycle coverage needs adjustment
- Modify: `src/gametest/java/com/ericsson/cosmeticarmor/WardrobeLifecycleGameTest.java`
- Modify: `src/gametest/java/com/ericsson/cosmeticarmor/WardrobeIntegrityGameTest.java`
- Modify: `README.md`

**Approach:**
- Reuse the existing per-connection rewrite and targeted refresh rather than
adding a polling loop or new packet path. Every normal viewer receives the same
active-set mask; recipient-specific logic only preserves vanilla tracking and
visibility rules.
- Verify hidden/visible state survives join, respawn, dimension change, real
armor updates, reconnect, re-tracking, and server restart/reload. Treat reload
as persistence across a server stop/start, not merely reopening the menu.
- Manually verify self-view in first- and third-person view. If 26.2 ignores the
self packet, document that limitation and do not spoof the interactive armor
inventory.
- Document the fallback rule, red/green controls, per-set persistence, clear/off
semantics, and the fact that real armor remains authoritative.

**Test scenarios:**
- Happy path: a hidden helmet remains hidden after a vanilla real-armor update.
- Happy path: a visible empty cosmetic slot continues rendering newly changed
real armor.
- Edge case: respawn, dimension change, reconnect, re-tracking, and server
restart preserve the active set's mask without a stale real-armor flash.
- Edge case: self-view is checked in first- and third-person; any client-side
limitation is recorded rather than hidden by inventory spoofing.
- Error path: clearing a set resets its mask and safely falls back to real
equipment; corrupt state also falls back safely.
- Integration: repeated toggle/save/select/clear/off cycles preserve physical
inventory counts and the intended visual projection for every normal viewer.

**Verification:** Automated tests cover state transitions and lifecycle
projections, README claims match behavior, and the existing manual two-client
acceptance pass includes per-piece fallback and hiding.

---

## Dependency Graph

```mermaid
flowchart LR
    U1[Projection semantics] --> U2[Persisted hidden mask]
    U2 --> U3[Vanilla UI toggles]
    U1 --> U4[Lifecycle and docs]
    U2 --> U4
    U3 --> U4
```

---

## System-Wide Impact

- **Player state:** every stored set gains a visibility mask; missing data must
remain visible by default.
- **Networking:** packet rewriting now distinguishes an intentionally empty
piece from an empty cosmetic slot; main-hand/off-hand and visibility rules stay
unchanged.
- **Menus:** four more display controls increase click-handler coverage but do
not add an editable inventory or physical item transfer.
- **Persistence:** toggles must write through the existing attachment and remain
independent for all 18 sets.
- **Unchanged invariants:** real armor, player stats, durability, enchantments,
physical inventory, vanilla client compatibility, and normal tracking/visibility
rules remain authoritative.

---

## Risks & Dependencies

| Risk | Mitigation |
|------|------------|
| Existing saved data interprets missing visibility state incorrectly | Default an absent mask to zero and test codec compatibility. |
| A UI color alone is unclear or inaccessible | Include explicit visible/hidden labels and lore. |
| Toggle refresh overwrites state or physical armor | Mutate an immutable attachment snapshot, persist before refresh, and use copies. |
| Controls collide with existing active/off/hint slots | Use the fixed bottom-row map: 18–21 piece toggles, 22 status, 23 off, 24 hint, 25–26 filler; test every defined control/filler slot. |
| Real armor flashes during lifecycle updates | Reuse the central packet rewrite and add lifecycle regression scenarios. |

---

## Success Criteria

- Empty cosmetic pieces show the player's actual armor by default.
- Each armor piece can be independently switched to hidden in the wardrobe UI.
- Green state clearly means visible; red state clearly means hidden and skin is
shown.
- Preferences are stored per set and survive reconnect, server restart/reload,
and lifecycle events.
- Selecting, toggling, saving, clearing, and turning off never changes real
armor or physical inventory.
- Vanilla clients open the existing chest UI and receive the same correct visual
projection for every normal viewer, subject to documented self-view behavior.

---

## Documentation / Operational Notes

Update `README.md` with the default fallback behavior, per-piece toggle meaning,
shown/hidden labels, clear/off semantics, and persistence scope. The existing
manual two-client acceptance procedure should include one set with mixed states:
cosmetic, real-armor fallback, and explicitly hidden pieces, plus self-view in
first- and third-person.

---

## Sources & References

- Related plan: `2026-07-22-001-feat-cosmetic-armor-wardrobe-plan.md`
- `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeState.java`
- `src/main/java/com/ericsson/cosmeticarmor/wardrobe/CosmeticEquipmentService.java`
- `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeMenu.java`
- `src/main/java/com/ericsson/cosmeticarmor/wardrobe/WardrobeService.java`
- `src/gametest/java/com/ericsson/cosmeticarmor/`
