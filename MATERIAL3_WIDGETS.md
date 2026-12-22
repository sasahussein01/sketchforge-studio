# SketchForge — Material 3 widgets, icon library, professional preview

## Widgets (palette: "Material 3 · …" and "Forge Special")

49 new widget types (ids 49–97), defined once in
`pro.sketchware.material3.Material3Widgets`. Each spec drives the palette
entry, the canvas item (`Material3ItemFactory`, real Material views wherever
the library has one) and the generated layout XML (`convert` = view class,
`inject` = Material 3 style/attrs). They require the AppCompat/Material
library, like the existing MaterialButton.

- Buttons: Filled, Tonal, Outlined, Text, Elevated, FAB, Extended FAB, IconButton
- Chips & selection: Assist/Filter/Input/Suggestion chips, Slider,
  Material Switch/Checkbox/Radio, Segmented Button (generates 3 buttons)
- Text fields: Outlined / Filled (generates TextInputLayout + TextInputEditText)
- Cards & surfaces: Elevated/Filled/Outlined card (droppable containers),
  Dialog, Bottom Sheet, Divider, List Item (generates title + supporting text)
- Navigation: Navigation Bar, Navigation Rail, Navigation Drawer, M3 Tabs,
  Top App Bar (MaterialToolbar)
- Communication: Linear/Circular progress, Snackbar, Search Bar, Badge
- Pickers: M3 Date Picker, M3 Time Picker (see limits)
- Forge Special: Glass Card, Gradient Button, Circular Percent, Number
  Counter, Bar Chart, Line Chart, Audio Player, Video Player, QR Code,
  Map Placeholder, Camera Preview

## Honest limits

- Dialog / Bottom Sheet / Snackbar / Date & Time pickers are visual
  placeholders on the canvas; they generate a MaterialCardView with real
  child text views (title/body/actions), not a MaterialAlertDialog /
  BottomSheetDialog / MaterialDatePicker. Showing a real dialog is code.
- Navigation Bar/Rail/Drawer and Tabs generate as empty containers: their
  items come from a menu resource or code. Create a menu, then add
  `app:menu="@menu/…"` in the widget's inject property. The canvas shows
  sample items.
- Charts, QR, map and camera are drawn placeholders in the editor. They
  generate a container/ImageView/TextureView placeholder (Video Player
  generates a real VideoView); drawing real data / scanning / maps / camera
  capture is code or a library.
- Gradient Button is a real gradient on the canvas; the generated layout
  uses a calm gold `backgroundTint` (a gradient needs a drawable resource in
  the built project — add one and point `android:background` at it).
- Circular Percent generates a CircularProgressIndicator; the percent text
  is canvas-only.
- Progress/Slider values: Slider value is in `inject` (`app:value`);
  progress indicators generate determinate with progress 0 (set it in code
  or via inject where supported).

## Material icon library

`pro.sketchware.material3.icons.MaterialIconLibraryActivity` — search,
keyword categories, 5 styles (round/outline/baseline/sharp/two-tone) and
colour choice over the bundled pack (2,191 icons). Opened from the design
palette ("Material Icons Library") in browse mode, and from Manage Image →
Import icon in return mode, where the picked icon is added to the project
resources (same result contract as the old ImportIconActivity) and can be
referenced from ImageView/FAB or a Material button's `app:icon`.

## Professional preview

Layout Preview now shows a phone frame with status bar/notch, Project /
Dark / Light theme, LTR / RTL, and Compact/Phone/Large/Tablet/Landscape
sizes scaled to fit. It renders through the editor's ViewPane, so the new
widgets preview as they appear on the canvas.
