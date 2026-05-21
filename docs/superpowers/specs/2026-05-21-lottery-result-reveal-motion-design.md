# Lottery Result Reveal Motion Design

## Goal

Make the lottery result reveal feel like a blind-box surprise instead of an abrupt modal appearance.

The motion should feel smooth, warm, and playful. It should create anticipation and payoff without flashing the full screen or delaying the user.

## Approved Direction

Use a stronger blind-box reveal sequence:

1. The box briefly gathers energy after the draw starts.
2. A soft warm reveal effect appears around the box area.
3. The result modal rises out of the reveal and settles into focus.

The motion should feel surprising but not harsh.

## Timing

The full reveal transition should stay around `700ms` to `900ms`.

- The box anticipation runs first and stays short.
- The warm reveal glow overlaps the handoff into the result.
- The result modal settles quickly enough that the user can read and act without waiting.

## Motion Sequence

### 1. Box Anticipation

When the user starts a draw:

- The action button switches into its drawing state.
- The blind box compresses slightly, then makes a small shake.
- The gift mark inside the box gains a subtle lift/opening accent.

This should feel like the box is about to reveal something, not like an error vibration.

### 2. Soft Reveal

Before the result modal becomes readable:

- A warm glow blooms around the box area.
- A few small decorative spark marks can expand or fade around the box.
- The effect stays localized to the central stage.
- Avoid a full-screen white flash, high-opacity glare, or long particle trails.

### 3. Result Settle

When the draw result is ready:

- The backdrop fades in.
- The result modal starts slightly smaller and lower than its final state.
- The modal eases upward and settles with a small soft overshoot.
- The card content appears with the card rather than through many separate staggered animations.

## Technical Shape

Keep the reveal page-local inside `frontend-MiniProgram/pages/lottery/index.vue`.

The draw flow should separate:

- drawing/loading state
- reveal stage state
- result modal visibility

The existing backend draw request and result action handlers stay unchanged.

The animation can be implemented with:

- CSS keyframes for box anticipation, glow bloom, backdrop fade, and modal settle
- transient page state classes that mark the reveal stage

## Error Behavior

- If the draw request fails, stop the reveal state and leave the clean blind-box page usable.
- Do not open the result modal without a result payload.
- Error toasts should continue to use the existing draw failure path.

## Verification

Verify:

1. The modal no longer appears abruptly after a successful draw.
2. The whole reveal feels short enough to keep the draw responsive.
3. The glow remains warm and localized rather than flashing the whole screen.
4. A failed draw leaves no reveal glow or modal stuck on screen.
5. Existing random, conditional, and favorite draw paths still open the same result modal actions after the transition.
