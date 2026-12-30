# Pad workspace

Compact phone windows retain their existing navigation dock, palette, spacing and page transitions. The Pad layout uses the current window dimensions, so split-screen windows can fall back to the compact layout.

## Three regions

- At least 600dp wide and 480dp tall: a 96dp navigation rail replaces the main bottom dock. Indicators and the compose button are centered within the same 96dp area; the center pane starts at that boundary.
- At least 1000dp wide: the center pane is 360–480dp wide and shows the selected main tab. A 16dp gutter separates it from the persistent reading pane on the right.
- Mail retains the phone folder filters. The rail is icon-only, retaining accessible labels for each tab. Its account switcher shows the active theme’s application foreground logo for the combined inbox, or the configured account avatar with an email-initial fallback for a single account. Its themed menu offers the combined inbox, full account addresses and account setup. Changing account returns to Mail and retains the open message; changing feature tabs also preserves the reader. Only another message selection, explicit close or deletion replaces/clears it. The list header echoes the current scope. The empty-state description is one short sentence.
- The compose button sits below Settings at the bottom of the rail. Both compose and selected tab containers are 56dp with 20dp corners.
- Icon-only reader utilities align right beside the title (wrapping below only in narrow panes with many conditional tools) in this order: optional verification copy, restore original and reset view, followed by the anchored reading settings, translation options and translate/cancel group. Conditional actions retain their arrival order, prepending each new arrival at the left without reserved empty slots. Placement depends on pane capacity rather than the number of currently visible tools. In narrow panes only conditional tools wrap; the common title-row tools retain their position. Reply, forward, share and delete reuse the phone’s icon-only `AppBottomDock`. Pad sets a 360dp maximum width while retaining the shared heights, targets, icons, animations and theme renderers. Only the old floating utility circles are removed. The shared dock floats over the full-height document at the right edge, with the document backdrop available to Glass. Its measured height supplies a scroll tail outside the HTML card so the last line remains reachable; the measured header reserves space for wrapping tools. Forward/share use the same vectors as the overflow menu on phones and tablets.
- Contacts use grouped lists and a concise illustrated empty state. Settings retain their grouped cards within the fixed center width. Neither page replaces the reading pane.

Opening a message updates the independent Pad reader selection. Tab changes and center-pane secondary navigation preserve that selection. Reader close/delete clears the pane; reply/forward opens the composer over the content workspace. Deep links and window resizing transfer between the compact reader route and the Pad reader selection.

## Colors and measurement

All Pad main tabs use the shared theme page canvas without tab-specific overrides. The independent reading pane uses a 28dp rounded content surface with a subtle border and shadow; its native content, HTML canvas and chrome share that surface. Main-tab top chrome uses the same opaque canvas on Pad, so Glass blur cannot shift the title-area background between tabs. The independent reader opts into full-width Glass chrome so the complete title/tool area samples the scrolling document instead of only its buttons. Cards retain the content surface role. Pad Miuix/Glass selections use a light primary tint inset 6dp symmetrically, following the outer grouped corner geometry and MIUIX continuous curves, plus a primary side marker; dividers stay on the plain canvas. Material selection styling is unchanged. Compact windows retain their existing chrome effects and palette.

`LocalMailViewportWidthPx` supplies the reading pane width to native subject measurement and HTML viewport preparation. Both must use the actual pane rather than the full window to avoid clipped long subjects and incorrect HTML scaling.

## Regression checks

- `TabletWindowLayoutTest`: phone, portrait tablet, wide tablet and short-window breakpoints.
- `TabletWorkspaceUiTest`: stable reading-pane placement while the center switches tabs, long-subject measurement at pane width, canvas/header pixel equality across the three themes in light/dark mode, the phone Glass remote-image selector position and menu interaction, and account-switch/add actions in each rail theme. The header fixture does not add messages to the user database.
- `TabletReaderChromeTest`: offline fixtures at 440dp/640dp in all three themes verify tool order, right-edge dock placement, tool/footer separation, translation cancellation and original/result toggling, and reply/forward/share/delete callbacks through the shared dock. No accounts, messages, translation requests or clipboard writes are created.
- `SharedBottomDockTest`: existing compact main/reader dock behavior in all three themes.
