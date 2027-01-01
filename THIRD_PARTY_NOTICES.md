# Third-party notices

## theSVG

Selected SVG resources are synchronized from `@thesvg/icons` 3.3.8
(https://github.com/glincker/thesvg). Tooling/package license: MIT, copied to
`app/src/main/assets/contact_logos/thesvg/LICENSE.txt`. Individual brand marks remain the
property of their owners. `thesvg/sources.json` identifies package and local overrides;
the upstream icon modules also include per-icon license and source metadata.

## Official exchange marks

Toobit, BloFin, Tapbit and XT.COM marks were obtained from their public websites or
official media assets linked by those websites. The exact source URLs and monochrome
adaptations are recorded in `tools/icon-sync/brands.json` and
`app/src/main/assets/contact_logos/thesvg/sources.json`. Their trademarks and artwork
remain the property of their respective owners. They are used solely to identify
mail senders visually; an icon does not establish sender authenticity or endorsement.

Additional sender marks for Hang Seng, Fosun Wealth, GetBlock, Maya Bank, EleBank and
Ping An come from the respective brands' public sites or media kits. The Tmall cat mark
comes from the Tmall vector published by Worldvectorlogo. Source URLs, retained paths
and monochrome adaptations are recorded in the same brand registry and sources.json.
All marks remain the property of their respective owners and identify senders only.

## Thunderbird Android / K-9 Mail

BondMail v0.2.14.0 studied and adapted architectural ideas from the Thunderbird Android source tree supplied for comparison, especially the message WebView configuration, local-first message loading, and partial body download flow. BondMail's Compose/Room/JavaMail implementation was written for this project rather than copied as a complete module.

Thunderbird Android / K-9 Mail is distributed under the Apache License, Version 2.0.

K-9 Mail

Copyright 2008-2016, K-9 Mail Developers

Copyright 2005-2016, The Android Open Source Project

The full Apache License 2.0 text is included at `licenses/Apache-2.0.txt`.

## Microsoft Authentication Library (MSAL) for Android

BondMail v0.2.24.0 uses `com.microsoft.identity.client:msal` for Microsoft public-client OAuth sign-in and service-managed token caching.

MSAL for Android is distributed under the MIT License.

Copyright (c) Microsoft Corporation

The full MIT License text is included at `licenses/MSAL-MIT.txt`.

## Simple Icons

BondMail bundles selected monochrome brand SVGs from Simple Icons. Simple Icons is
released under CC0 1.0 Universal; this does not override any individual icon's
license or brand guidelines. Brand names and trademarks remain the property of
their respective owners. These marks identify senders and do not indicate endorsement
or authenticated sender identity.

The bundled CC0 text is included at
`app/src/main/assets/contact_logos/simpleicons/LICENSE.txt`.

Epic Games, Riot Games, Ubisoft, Battle.net and GOG.com SVGs were added from
Simple Icons commit `4d29a35c954699b389a834aacc97dd6e7e74143c`, unchanged. BondMail
applies theme tint and size only when rendering. Per-icon upstream sources are
recorded in `app/src/main/assets/contact_logos/simpleicons/gaming-sources.json`.
See the upstream [disclaimer](https://github.com/simple-icons/simple-icons/blob/4d29a35c954699b389a834aacc97dd6e7e74143c/DISCLAIMER.md).

## Material Symbols (contact_mail icon)

BondMail bundles the `contact_mail` icon from Google Material Symbols as the generic
"Email contacts" sender category (`app/src/main/assets/contact_logos/mailcontact.svg`).
The path is used unchanged from `fonts.gstatic.com/s/i/short-term/release/materialsymbolsoutlined/contact_mail/default/24px.svg`.
Material Symbols is distributed under the Apache License, Version 2.0; the license text is
included at `licenses/Apache-2.0.txt`.

## Google Play services authentication / Google Identity Services

BondMail v0.2.24.0 uses `com.google.android.gms:play-services-auth` for the Android Google Identity Services authorization flow. The dependency is obtained from Google's Maven repository and is governed by the applicable Android SDK / Google APIs terms. BondMail does not redistribute a Google Client Secret.

## CircularRevealSwitch

BondMail's Compose theme transition is adapted from
[YenalyLiew/CircularRevealSwitch](https://github.com/YenalyLiew/CircularRevealSwitch).

MIT License

Copyright (c) 2024 YenalyLiew

Permission is hereby granted, free of charge, to any person obtaining a copy of this
software and associated documentation files (the "Software"), to deal in the
Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the
Software, and to permit persons to whom the Software is furnished to do so,
subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

## MaterialKolor

BondMail uses `com.materialkolor:material-kolor-material3:6.1.0` to generate a complete Material 3
tonal color scheme from the user-selected theme seed.

MaterialKolor is distributed under the MIT License. Its Material Color Utilities
implementation is derived from Google's Apache License 2.0 Material Color Utilities.
The complete upstream license texts are included in the dependency artifacts; the
Apache License 2.0 text is also included at `licenses/Apache-2.0.txt`.

## MIUIX

BondMail uses the `miuix-ui-android`, `miuix-preference-android`, `miuix-icons-symbol-android` and
`miuix-glass-android` modules from `top.yukonga.miuix.kmp`, version
`0.9.5-rc03` (source commit `9620ddbad3d8d23e25eb3bfc314545ba7bad595e`),
for the optional MIUIX interface theme, native controls and glass navigation.
The modules include their transitive core, squircle, material, blur and symbol-icon dependencies.

MIUIX is distributed under the Apache License, Version 2.0. The full license
text is included at `licenses/Apache-2.0.txt`.


## AndroidLiquidGlass / Backdrop and Catalog examples

BondMail's Liquid Glass style uses source from [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass),
version `1.0.6`, commit `896a94a3ade1cc1a940b92365f942a34971fecda` (Apache-2.0).
Android rendering fixes are backported from the Backdrop `2.0.1` source at
`eb4a0ea2e17542ea28c2e71088f7dd9acf77aad5`: centered per-corner shader coordinates,
clearing stale coordinates when replacing recorded/exported backdrops, and the Android 13
runtime-shader guard for highlights. This is an adapted Android source integration,
not a binary dependency on the multiplatform 2.0.1 artifact.
Copyright 2025 Kyant.
The Backdrop core is under `app/src/main/java/com/kyant/backdrop`. Adapted official Catalog
examples (LiquidButton, LiquidToggle, LiquidBottomTabs/Tab and their interaction helpers) are
under `app/src/main/java/com/bond/mail/ui/glass`. Dialog optics follow Catalog's DialogContent.
The complete upstream license is at `licenses/AndroidLiquidGlass-Apache-2.0.txt`.

Local adaptations: replace the context parameter with an explicit node argument for Kotlin 2.1;
use Compose CornerBasedShape instead of the optional Kyant Shapes dependency; draw the recorded
layer once instead of traversing content twice; use screen coordinates across popup windows;
respect app light/dark mode, disabled controls and reduced effects; add switch accessibility
semantics and full-height touch targets; avoid activating cancelled drags; consume horizontal
drags after touch slop so navigation does not also open the drawer; share app dock optics; route callbacks through
current Compose state; expose bounded optical settings and continuous chromatic aberration.
Additional UI adaptations remove button cast shadows during transitions, separate adjacent
actions and filter controls, and apply the app's glass surfaces to service dialogs and menus.
BondMail's rounded-line glyphs are original app code, not Apple assets.
No Catalog wallpaper, sample mail, screenshot or binary APK is redistributed.

The unmodified upstream license, including its disclaimer of warranty and limitation of
liability, is bundled in the APK at `assets/licenses/AndroidLiquidGlass-Apache-2.0.txt`
and can be read offline under Settings → About → Open-source licenses → Liquid Glass.
This implementation is not affiliated with or endorsed by Apple. BondMail's MIT license
does not replace the Apache-2.0 terms for these third-party sources.

## Offline license documents

The build copies this notice and the canonical `licenses/` documents into `assets/licenses/`.
BondMail's own MIT license is bundled as `assets/licenses/BondMail-MIT.txt` and displayed
under App license. Third-party copyrights and licenses remain applicable independently.
