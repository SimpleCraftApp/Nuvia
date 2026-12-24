# Nuvia · licensing and provenance

The original application source is offered under [GPL-3.0-only](LICENSE). The following components retain their own copyright and license terms. See the [resolved Android inventory](docs/dependencies.md), [Dart lockfile](pubspec.lock) and [OCR input manifest](tools/prepare_ocr_benchmark.py). Build tools and test fixtures are separate from shipped runtime code.

## Distribution checklist

- Keep the GPL, author notices, modification history, warranty disclaimers and third-party notices. For downloadable binaries offer equivalent access at the same location to the exact corresponding source, including necessary build, interface and packaging scripts. Retain access to the relevant dependency sources and exact revisions. Review installation information requirements for any applicable user-product distribution under [GPL §6](https://www.gnu.org/licenses/gpl-3.0.html#section6). Do not include private signing material in a public checkout.
- Preserve Apache license texts, upstream notices and attribution and mark modified files where required. [Apache's compatibility guidance](https://www.apache.org/licenses/GPL-compatibility.html) covers inclusion of Apache-2.0 works in a GPLv3 project. Preserve permissive licenses and disclaimers with source and binary distributions. Do not imply endorsement.
- Keep the precise packaged notices with the binary. Check upstream source availability, changes and exceptions before publishing a new dependency set. The table records the materials examined for this build, without asserting a legal clearance of repository history.

## Components

| Component | Terms and evidence |
|---|---|
| Flutter, Dart runtime and embedding | BSD-3-Clause with third-party exceptions. Preserve the SDK and engine notices, including Skia, ICU and associated native code. The APK includes Flutter's compressed `assets/flutter_assets/NOTICES.Z` with package-specific texts. Match the engine revision in the inventory. |
| Dart packages | Use the individual package texts in NOTICES.Z and the pinned lockfile. Flutter localizations, intl, collection, meta, vector_math and material_color_utilities include BSD or Apache terms. Test and lint tools do not form part of the release UI. |
| AndroidX, Media3, Kotlin, JetBrains annotations, Tink Android and related Java dependencies | [Apache-2.0](assets/licenses/Apache-2.0.txt), as recorded in the resolved inventory. Guava and failureaccess inherit [Guava's Apache license](https://github.com/google/guava/blob/master/COPYING). The empty listenablefuture artifact avoids conflicts. Gradle wrapper is build tooling under Apache-2.0. |
| SQLCipher for Android 4.17.0 and native SQLCipher | Retain both Zetetic BSD notices for the [Android binding](assets/licenses/SQLCipher-Android.txt) and [native library](assets/licenses/SQLCipher.txt). SQLite core is public domain. [Zetetic's 4.17 matrix](https://www.zetetic.net/blog/2026/07/08/sqlcipher-4.17.0-release/) identifies Community Android as based on [LibTomCrypt 1.18.2](https://github.com/libtom/libtomcrypt/blob/v1.18.2/LICENSE), with a public-domain option. |
| Tesseract4Android Standard 4.9.0, Tesseract 5.5.1, tessdata_fast | Apache-2.0. Six bundled models, eng, fra, deu, spa, por and ind. The build prepares the wrapper, engine and data notices under `assets/licenses/tesseract` in the APK. |
| Leptonica, libjpeg, libpng | Preserve the Leptonica BSD-style terms, IJG README and PNG copyright, license and disclaimer in the same directory. This software is based in part on the work of the Independent JPEG Group. |
| App typography | Manrope, Google Sans, Roboto, Varela Round, Fredoka and Plus Jakarta Sans ship with their [individual SIL OFL texts](assets/fonts). Preserve notices and any reserved font names. Material Icons from Flutter use Apache-2.0. System fallback fonts remain on the device. |

## Showcase and identity

The eight WebPs use SimpleCraft's Ethereal Editorial masters. The original project records OpenAI-generated demonstration photography, fictional subjects, a typeset Field Notes fixture and duplicate copies of those fixtures. No stock-photo license or third-party personal library was supplied. The Android device frame is credited to Parth Jadhav under the [MIT notice](docs/assets/editor-template-LICENSE.txt). Instrument Serif and Manrope appear as rendered lettering only, per the [OFL guidance](https://openfontlicense.org/ofl-faq/).

Screens 01, 02 and 04 use signed v69 emulator captures. The others preserve the approved editorial captures, including the normal native Orbit design preview from the reviewed checkpoint. No live Vault contents or security overrides were used. The Mint Veil artwork, original UI drawing and animation code identify Nuvia. See [brand guidance](TRADEMARKS.md).

The owner authorized distribution of this project under GPL-3.0-only. The showcase uses project-generated media, reviewed project branding and attributed assets. No assignment of third-party rights is implied. Retain the original provenance record privately. The code license alone does not establish rights to unrelated artwork.
