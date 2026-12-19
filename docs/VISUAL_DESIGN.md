# SKYREN Browser — Visual and Interaction Direction

This document is a product requirement, not optional polish. All browser screens and components must follow it as they are implemented.

## Product identity
- Product name: SKYREN Browser.
- Positioning: a premium, minimalist browser with an integrated AI assistant.
- The interface should feel deliberate, calm, fast and refined.
- Avoid generic template layouts, visual clutter, oversized cards, excessive gradients, noisy decoration and "AI-generated app" styling.

## Core visual language
- Default appearance: deep near-black surfaces, restrained graphite/gray layers, clean high-contrast text and dark crimson accents.
- Crimson is an accent, not a background flood. Reserve it for selected states, key actions, progress and subtle emphasis.
- Use consistent spacing, alignment, typography, icon weight, corner radii and elevation.
- Prefer subtle borders and tonal separation over heavy shadows.
- Keep the web page itself visually neutral; browser chrome should frame content without competing with it.
- The browser controls should remain compact and reachable, with a clear hierarchy between address/search, page content and navigation actions.

## Themes and personalization
The theme system must support presets and user customization without fragmenting component styling.

Initial preset direction:
- **Obsidian** — signature dark: black/graphite with crimson accents.
- **Midnight** — cool dark charcoal with a restrained blue-gray accent.
- **Pure** — clean light theme with neutral surfaces and strong contrast.
- **Crimson** — dark theme with a slightly more expressive, still restrained red accent.

Requirements:
- A single semantic color system must drive all screens and components.
- Theme changes must update surfaces, text, outlines, icons, controls, status/navigation bars and feedback states consistently.
- Allow a user-selected accent color and basic typography/component-shape preferences when the settings experience is built.
- Persist visual preferences locally. Do not make theme choice depend on account sign-in.
- Verify contrast and selected/disabled/error states in every preset.
- Theme presets are a direction for the design system; exact color tokens should be validated in implementation rather than guessed inconsistently screen by screen.

## Motion and perceived performance
- Motion should be fluid and restrained, comparable in polish to modern AI/productivity apps, including ChatGPT's interface quality.
- Use short, purposeful transitions for tab switching, menus, sheets, navigation feedback, loading and theme changes.
- Prefer easing and continuity over abrupt state replacement; avoid bouncy or playful motion that weakens the premium tone.
- Keep motion responsive to interaction and respect Android reduced-motion/system animation settings.
- Never delay navigation or input response to finish an animation.
- Use skeleton/progress feedback only when it communicates real work; avoid fake loading animations.
- Profile on the primary Redmi 12 target and avoid dropped frames or unnecessary recomposition.

## Interaction principles
- Few elements per screen; expose secondary actions contextually.
- Search/address field should be the primary focus on the start page.
- Tab switcher, new tab, private mode, bookmarks, history, downloads and settings must be easy to discover without permanently crowding the toolbar.
- Clear browsing data must have an explicit, understandable scope and confirmation.
- Incognito mode must be visually distinct and must not write private session data to normal persistence.
- AI features must be clearly identified and user-initiated when page content is shared.

## Quality gates for visual work
- Review each screen at compact phone widths and with system font scaling.
- Test light and dark presets, selected/disabled/error states and navigation/status bars.
- Check accessibility contrast, touch target sizes, semantics and TalkBack labels.
- Verify transitions at normal and reduced-motion settings.
- Measure frame pacing on a physical device; do not claim "buttery smooth" without testing.
- Use screenshots from actual app builds for visual review; do not treat mockups as implementation evidence.

## Explicit non-goals
- Do not deliver a flashy gaming aesthetic.
- Do not use bright red as the dominant surface color.
- Do not clutter the home screen with promotional cards.
- Do not treat themes, animation and visual refinement as a last-minute reskin.
