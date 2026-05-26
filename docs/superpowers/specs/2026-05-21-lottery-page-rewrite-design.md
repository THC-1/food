# Lottery Page Rewrite Design

## Goal

Rewrite the mini program lottery page into a focused blind-box experience while preserving the existing lottery capabilities behind lighter interactions.

The new first screen should match the provided reference direction:

- Keep the page visually clean and centered on one blind box.
- Use the screenshot structure for spacing and hierarchy.
- Borrow the warmer polish and subtle motion from the supplied HTML concept.
- Leave the bottom native tab bar unchanged.

## Current Context

The existing page at `frontend-MiniProgram/pages/lottery/index.vue` already supports:

- Random draw, conditional draw, and favorite draw modes.
- Conditional inputs for maximum price and minimum score.
- Lottery result rendering for dishes and posts.
- Result actions for redraw, favorite, coupon claim, accept/view, and order creation.

The rewrite should preserve these behaviors unless a behavior is explicitly moved to a new surface.

The current backend does not expose a daily remaining draw quota for the student lottery page, so the new UI will not show the reference mockup's remaining-chances capsule.

## Approved Product Decisions

### Main Page

- The page opens in random draw mode by default.
- The main screen shows a custom title area with title, subtitle, and a right-side rules entry.
- The title area does not include a back button.
- The visual center of the page is a blind-box illustration with sparse decorative accents.
- The primary action is `开启美食盲盒`.
- Existing mode cards and conditional controls are removed from the main screen.
- The bottom tab bar remains the existing native tab bar.

### Rules Surfaces

The rules entry is split into two surfaces.

The rules settings panel:

- Opens over the lottery page without fully covering the page.
- Keeps the blind-box page visible behind it.
- Lets the user choose among random, conditional, and favorite draw modes.
- Shows maximum price and minimum score controls only when conditional draw is selected.
- Includes a small right-bottom `?` button with a short helper sentence so the rules detail entry is discoverable.

The rules detail page:

- Is a new page registered in `pages.json`.
- Explains the draw modes and the lottery flow.
- Contains explanatory content only; it does not replace the settings panel.

### Draw Result

- Successful draws open a modal result card instead of replacing the blind-box main screen.
- The result card continues to support both dish and post results.
- Existing result actions remain available:
  - redraw
  - favorite or unfavorite
  - coupon claim for eligible dish results
  - accept or view result
  - order for eligible dish results
- Primary and secondary actions should be visually re-ranked so the modal stays readable on a mobile viewport.

## Visual Direction

The design direction is `screenshot structure + HTML polish`.

- Use a warm, light food-oriented palette that stays consistent with the current app.
- Keep generous empty space around the blind box.
- Use a soft raised box surface, light ambient glow, subtle floating motion, and a short tap/draw bounce.
- Decorative accents should stay sparse: a small mascot/avatar accent and a few light spark or star marks are enough.
- Avoid rebuilding the richer HTML concept as a busy decorated scene.

## Technical Shape

### Lottery Page

`frontend-MiniProgram/pages/lottery/index.vue` remains the main implementation surface.

The page state should separate:

- settings panel visibility
- rules-selected draw mode
- conditional parameters
- drawing/loading state
- result modal visibility
- current result and its existing favorite/coupon state

The draw request continues to call the existing `drawLottery(mode, condition)` service:

- Random draw sends the random mode by default.
- Conditional draw sends the current conditional values.
- Favorite draw uses the existing favorite endpoint mapping.

### Navigation

The lottery page should use page-controlled title content so the rules entry can match the approved reference effect. The bottom native tab bar configuration remains unchanged.

The rules detail page should be added as a normal mini program page and navigated to from the settings panel helper entry.

### Result Handling

The current result data helpers and result action methods should be reused where possible:

- `resultImage`
- favorite state loading and toggling
- redraw/skip recording
- accept/view routing
- coupon claim
- order navigation

The rewrite changes presentation and state surfaces, not the backend contract.

## Error And Empty Handling

- Login checks remain before draw and result actions.
- Draw failures continue to show a toast and leave the blind-box screen usable.
- Favorite and coupon failures continue to show a toast.
- Favorite draw empty-pool or backend errors should use the existing draw error path.
- Result modal should not open until a draw result exists.

## Verification Plan

Verify the rewrite with the following flows:

1. Enter the lottery page and draw immediately in default random mode.
2. Open rules settings, switch to conditional draw, adjust maximum price and score, and draw with the updated request values.
3. Open rules settings, switch to favorite draw, and confirm the existing favorite draw path is still reachable.
4. Open the rules detail page from the settings panel helper entry.
5. Render a dish draw result modal and verify redraw, favorite, coupon claim, accept, and order actions still map to existing handlers.
6. Render a post draw result modal and verify post-specific navigation/actions still work.
7. Check that the native bottom tab bar is unchanged.
8. Check the mini program layout on compact mobile height so modal buttons and title content do not collide.

## Out Of Scope

- Adding a real daily draw quota or a fake remaining-chances badge.
- Reworking the native tab bar.
- Changing backend lottery contracts.
- Rebuilding unrelated homepage or mine-page lottery history surfaces.
