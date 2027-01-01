# Android combat art and private beta feedback · December 31, 2026

**Android 1.3.247 (331) on top of [330](CLOSED_ALPHA_330_2026-12-31.md) at `f006f518`.** This first pass used an isolated Pixel 8a playtest package. The [subsequent release pass](CLOSED_ALPHA_331_2026-12-31.md) verified signed installs, submitted 331 to Closed Alpha and updated the local invitation. No site deployment, invitation send, balance, combat clock or save format change.

## What players see

![Arc Tether before and after, then Basic Attack before and after, at 96 ms](evidence/alpha331/impact.jpg)

The left pair shows the old angular Arc Tether and its painted lightning replacement. The right pair shows the narrower painted Basic Attack trail. The earlier frames are from the [December 31 impact comparison](IMPACT_TIMING_AND_MISSES_2026-12-31.md). Framing and image resolution differ slightly. The Welder Bot, damage amount and sample time are matched.

- Nine traveling effects now animate [painted textures](../../app/src/main/assets/images/combat/trails) between the acting character and target. Orion and Source follow curves. Solar still comes from above. The 220 ms animation and 280 ms disposal, impact art and damage events stay separate. Reduced motion skips travel. Flash suppression dims it.
- The Firewall badges indicate the element to **use**. The resistance ID `ring_frequency_shock` gets the flame and “Weak to Burn”. The opposite ID gets the bolt and “Weak to Shock”. The rail, effect details and application text use the same rule. A stat buff keeps its label without a generic ring.
- Removed the extra ground ring, missing-hit placeholder circle and unused zero-size Android burst. The [earlier measurement](IMPACT_TIMING_AND_MISSES_2026-12-31.md) found no visible second burst on Android. Preserve light, fades, small expiry particles and emergency condition fallbacks. Break, prevented damage, Smoke Guard and boss relationships remain distinct. Desktop stays separate.
- The [generation prompts](evidence/alpha331/prompts.md) document both transparent sheets. The eleven individual PNGs add about 1.1 MiB to source assets.

![Inspect, reduced motion and simultaneous Firewall weaknesses in a staged Sector 9 encounter](evidence/alpha331/status.jpg)

## Pixel and regression checks

- **202 focused host tests passed** with no skips. Coverage included saves, migrations, backup, interruption, launch checkpoints, progression, combat, Ring mechanics and clarity.
- **15 Pixel checks passed together.** Five feedback cases, two painted effects tests, condition motion, an ordinary fight with three competing conditions, two compact label tests and four Iron Warden cases covering both outcomes and large text. One earlier run started while the old isolated APK was being replaced. Discarded that interrupted run and ran all fifteen again after installation.
- **Four additional Pixel test executions passed** in the final gallery run, including the two repeated effects tests with a taller travel area. The [asset test](../../app/src/androidTest/java/com/example/starborn/PaintedCombatEffectsTest.kt) checked all 41 catalog IDs. 39 use condition art and two use Firewall badges. All 46 files in the three art folders decoded on the Pixel and matched the local APK byte for byte. The [gallery](evidence/alpha331/gallery.jpg) shows the shared illustrations, Opening and the two badges. [Nine travel samples](evidence/alpha331/trails.png) were visible at 96 ms, clear at 288 ms, dimmed with flashes disabled and absent with reduced motion.
- **Staged timing comparison.** Replayed the screen portion of the [archived Android probe](evidence/impact_2026-12-31/AndroidImpactObservation.kt) with controlled logs. All twelve cases matched the [prior event trace](evidence/impact_2026-12-31/events.txt) byte for byte, including misses, blocks, a tick, multiple strikes and shield interactions. This verifies event delivery separately from the phone screenshots. It does not measure player preference or performance on slower hardware.
- **Test maintenance.** Updated an older single-slot test to fill both ordinary slots and verify that Erosion returns when Freeze expires. Checked names and durations against the current Inspect layout. No changes to status priority or combat rules.
- **Cleanup.** Removed only the isolated QA app and its test package. The Pixel’s original package list and the main app’s ID, version and installation time matched before and after. Retained 330, HTS Local and the pre-existing 5g test package. No personal save was opened. Local logs and full-size screenshots are in `playtests/artifacts/qa331/`.

## Feedback during the private beta

**Keep the existing [public form](https://starborn-beta-feedback.jasonthomas-dev.chatgpt.site/) for January.** The title screen, exploration settings and combat pause already point there. The invitation offers the same link and a reply option. Only a description is required. As of January 1, players can attach one PNG, JPEG or WebP up to 10 MB directly, provide an HTTPS image link or reply to the invitation with an attachment. A reply address on the form is optional.

1. Check the [private inbox](https://starborn-beta-feedback.jasonthomas-dev.chatgpt.site/inbox) and the email reply mailbox after invitations and at least daily during the beta. The form has no automatic email alert or sync to Junewire Console. Check all builds first so direct-link reports without versions are visible.
2. Treat launch failures, inaccessible saves and blocked progression as urgent. Retain the build, device, room, quest, action and observed result. If context is missing, ask only if the tester provided a reply address.
3. Export CSV privately and import into **Junewire Console → Beta**. Filter by build or category if an import exceeds 500 reports or 512 KiB. The export can contain email addresses and screenshot URLs. Keep it out of Git. Console copies the description and game context, leaving contact, screenshot and source fields in the inbox and export. Free text can still contain personal details.
4. Move reports through New, Triaged, Ready to retest and Verified. Record the build to retest. Reimporting the same file should preserve triage. Exclude `HTS-330-DEC31` and `HTS-331-UPLOAD-QA` from player counts.

### January 1 upload verification

Jason approved one additional live report for version 6 of the feedback site, published from `8d8b0e78`. The live form displayed **Add screenshot** with game details collapsed. A direct multipart submission at 08:32:51 EST returned HTTP 200 and `sent: true`. The database and signed-in inbox each showed exactly one `HTS-331-UPLOAD-QA` entry with combat context, build 331 and no email. **Details → View screenshot** opened the 720 × 1600 Scrap Yard image. A signed-out request to the same image returned 401.

The browser picker, preview, removal, offline retry and resizing passed locally. The live test used a JPEG prepared from the emulator screenshot. The physical phone picker remains unverified. No repeat submission is needed.

### Delivery evidence

- **Live, with permission.** One clearly labeled synthetic report submitted directly to the form as build 1.3.246 (330) with no personal data. It returned a 303 redirect and “Feedback sent”. The signed-in [filtered inbox](https://starborn-beta-feedback.jasonthomas-dev.chatgpt.site/inbox?category=Uncategorized&build=1.3.246+%28330%29) contained one matching QA entry with Combat pause, Pod Bay, w1_mq05 and the synthetic device. Anonymous requests for the inbox and export returned 401. No further live posts or production imports.
- **Android.** [FeedbackLinkTest](../../app/src/androidTest/java/com/example/starborn/FeedbackLinkTest.kt) intercepts the browser launch on the Pixel. Verified the three entry variants, exact destination, build, model, Android version, omitted blank fields and encoded room and quest. No save, email or device identifier is attached. A missing or blocked browser now gives an explicit unsent message and instructions to reply with the build. A network failure after the browser opens remains under browser control.
- **Local.** Ran [the intake and import check](../../scripts/check_beta_feedback.mjs) with the December 28 site source at `cd071f6` and the local checkout. In-memory tests covered all categories, missing or invalid input, spam field, denied access, failed storage with retained text, retry, confirmation, filters, quoted and multiline CSV, import and duplicate import. Junewire Console’s four tests also passed, including preservation of triage on reimport. No private data was used. For a repeat, install the Console dependencies and run `node scripts/check_beta_feedback.mjs /path/to/feedback-source` with Node 22.13+ from the game root. The site source is a separate checkout.
- **Launch check.** The live submission and Android link tests were separate. On the eligible Play install, open the form from a paused encounter, check the prefilled details and use Back to resume. No second test submission is needed. Email delivery, attachments and a real tester’s return from their default browser remain unverified.
