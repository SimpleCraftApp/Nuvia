# F-Droid metadata and packaging

The native listing metadata is under `fastlane/metadata/android/en-US`. Maintain the title, summary, description and images there. The title, summary, full description and version changelog limits are 50, 80, 4,000 and 500 characters respectively. Name changelogs with the literal version code. Keep `changelogs/70.txt` limited to released RC.2 changes. Add a new changelog once a later version code is assigned.

Use PNG or JPEG images. The 512 × 512 Mint Veil icon and 1024 × 500 feature graphic are the approved SimpleCraft listing exports. The phone images are genuine Android captures from the RC.1 preparation, downsampled and encoded as JPEG for the listing. They show the public photo grid, static photo viewer and theme picker using the synthetic Nuvia demonstration library. The capture source and brand, synthetic photography, typography and template provenance are recorded in [third-party notices](../THIRD_PARTY_NOTICES.md). Retain the approved README artwork alongside these standalone captures. Update the phone captures from a later tested build when showing newly added controls.

Run `python tools/verify_fdroid_metadata.py` after editing the metadata.

## Packaging review

The bot on [request #5131](https://gitlab.com/fdroid/rfp/-/work_items/5131) examined RC.2 and reported absent Fastlane metadata, a nonstandard Gradle distribution host and a Gradle 2.10 wrapper JAR paired with an 8.11.1 distribution. The source now includes the listing metadata and the regenerated 8.11.1 wrapper with the Gradle services URL and verified binary distribution, `f397b287023acdba1e9f6fc5ea72d22dd63669d59ed4a289a29b1a76eee151c6`. The official wrapper JAR SHA-256 is `2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046`. The bot's sample command used the checksum for the all distribution. This project uses the binary distribution.

The bot also points to existing GitHub workflows, licensing and an APK report. The upstream F-Droid recipe and reproducibility review are pending. A builder must account for Flutter 3.29.3, the documented offline OCR input preparation, native dependencies and the official release signing guard. F-Droid signing and update compatibility need an explicit packaging decision. An APK signed with a different key cannot update the SimpleCraft-signed APK in place. Keep keys outside the checkout. F-Droid reads source metadata at the version it packages, so the existing RC.2 tag will still reflect the bot's original observations.

See the [F-Droid metadata specification](https://f-droid.org/en/docs/All_About_Descriptions_Graphics_and_Screenshots/) and [Gradle release checksums](https://gradle.org/release-checksums/).
