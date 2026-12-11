"""Upload store listing assets and text to Google Play Console.

Uses the Play Developer API edits.images and edits.listings endpoints
to set the app icon, feature graphic, and store listing text.

Usage:
    python scripts/play_store_listing.py --assets-only  # generate local artwork
    python scripts/play_store_listing.py              # preview only
    python scripts/play_store_listing.py --commit      # actually publish
"""

import argparse
import os
import sys

from PIL import Image, ImageOps

SOCKET_TIMEOUT_SECONDS = 120
PACKAGE = "com.junewiregames.starborn.prealpha"
SERVICE_ACCOUNT_FILE = os.environ.get("GOOGLE_APPLICATION_CREDENTIALS", "play-service-account.json")
SCOPES = ["https://www.googleapis.com/auth/androidpublisher"]

# Paths relative to project root
LAUNCHER_ICON = os.path.join("app", "src", "main", "res", "drawable-nodpi", "hold_the_stars_launcher_art.webp")
TITLE_LOGO = os.path.join("app", "src", "main", "res", "drawable-nodpi", "title_logo_hold_the_stars.webp")
FEATURE_ART = os.path.join("scripts", "play_assets", "source", "nova_chime.webp")

# Output paths for generated assets
OUT_DIR = os.path.join("scripts", "play_assets")
ICON_512 = os.path.join(OUT_DIR, "hold_the_stars_icon_512.png")
FEATURE_GRAPHIC = os.path.join(OUT_DIR, "hold_the_stars_feature_graphic.png")

TITLE = "Hold the Stars"
SHORT_DESC = "A cinematic sci-fi RPG. Explore alien worlds and uncover the Chime."
FULL_DESC = """\
Hold the Stars is a story-driven sci-fi RPG set aboard a mysterious deep-space relay station and the alien worlds beyond it.

⚔️ TACTICAL TURN-BASED COMBAT
Engage in strategic battles with a party of unique characters. Master guard breaks, exploit elemental weaknesses, and chain devastating skill combos to overcome powerful enemies.

🌌 EXPLORE ALIEN WORLDS
Venture through atmospheric environments brought to life with hand-crafted illustrations, ambient soundscapes, and cinematic storytelling. Every world holds secrets waiting to be discovered.

🎒 DEEP EQUIPMENT & CRAFTING
Collect weapons, armor, and accessories. Cook restorative meals, craft medical supplies, tinker with upgrades, and equip your party for the challenges ahead.

🎣 FISHING & SIDE ACTIVITIES
Take a break from combat to fish in alien waters, gather rare ingredients, and discover hidden recipes. The worlds of Hold the Stars reward curiosity.

📖 A MYSTERY WORTH SOLVING
An ancient signal called the Chime has drawn you to the edge of known space. Something is waking up in the dark between the stars — and it knows you're coming.

🔄 NEW GAME PLUS
Complete the story and carry your party, equipment, and skills into an enhanced-difficulty Master Protocol run with new challenges.

Hold the Stars is a premium experience with no ads, no microtransactions, and no energy timers. Just a handcrafted RPG built for players who love a great story.\
"""


def generate_icon_512():
    """Export the store icon from the launcher master."""
    os.makedirs(OUT_DIR, exist_ok=True)
    img = Image.open(LAUNCHER_ICON).convert("RGBA")
    inset = img.width // 6
    img = img.crop((inset, inset, img.width - inset, img.height - inset))
    img = img.resize((512, 512), Image.Resampling.LANCZOS)
    img.save(ICON_512, "PNG")
    print("  Generated: %s (512x512)" % ICON_512)


def generate_feature_graphic():
    """Place the original transparent game logo beside Nova and the Chime."""
    os.makedirs(OUT_DIR, exist_ok=True)
    with Image.open(FEATURE_ART) as art, Image.open(TITLE_LOGO) as original:
        banner = ImageOps.fit(art.convert("RGB"), (1024, 500), method=Image.Resampling.LANCZOS)
        logo = original.convert("RGBA")
        logo = logo.crop(logo.getchannel("A").getbbox())
        logo.thumbnail((475, 160), Image.Resampling.LANCZOS)
        shade = Image.new("RGBA", banner.size, (4, 10, 25))
        ramp = Image.linear_gradient("L").rotate(90).resize(banner.size)
        shade.putalpha(ramp.point(lambda alpha: round((255 - alpha) * 0.82)))
        banner = Image.alpha_composite(banner.convert("RGBA"), shade).convert("RGB")
        banner.paste(logo, (32, (500 - logo.height) // 2), logo)
        banner.save(FEATURE_GRAPHIC)
    print("  Generated: %s (1024x500)" % FEATURE_GRAPHIC)


def main():
    parser = argparse.ArgumentParser()
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--assets-only", action="store_true", help="Generate local assets and exit.")
    mode.add_argument("--commit", action="store_true",
                        help="Commit the edit, actually publishing the listing changes.")
    args = parser.parse_args()

    print("=== Generating Play Store assets ===")
    generate_icon_512()
    generate_feature_graphic()
    if args.assets_only:
        return

    import google_auth_httplib2
    import httplib2
    from google.oauth2 import service_account
    from googleapiclient.discovery import build
    from googleapiclient.errors import HttpError
    from googleapiclient.http import MediaFileUpload

    print()
    print("=== Store Listing Text ===")
    print("  Title: %s" % TITLE)
    print("  Short: %s" % SHORT_DESC[:60] + "...")
    print("  Full:  %d chars" % len(FULL_DESC))
    print("  Mode:  %s" % ("COMMIT" if args.commit else "PREVIEW ONLY"))
    print()

    creds = service_account.Credentials.from_service_account_file(
        SERVICE_ACCOUNT_FILE, scopes=SCOPES)
    base_http = httplib2.Http(timeout=SOCKET_TIMEOUT_SECONDS)
    base_http.follow_redirects = False
    authed_http = google_auth_httplib2.AuthorizedHttp(creds, http=base_http)
    service = build("androidpublisher", "v3", http=authed_http, cache_discovery=False)
    edits = service.edits()

    print("Creating edit...")
    edit_id = edits.insert(body={}, packageName=PACKAGE).execute()["id"]
    print("  edit id: %s" % edit_id)

    try:
        # 1. Upload app icon (512x512)
        print("Uploading app icon...")
        edits.images().deleteall(
            packageName=PACKAGE, editId=edit_id, language="en-US", imageType="icon"
        ).execute()
        media_icon = MediaFileUpload(ICON_512, mimetype="image/png")
        edits.images().upload(
            packageName=PACKAGE, editId=edit_id,
            language="en-US", imageType="icon",
            media_body=media_icon
        ).execute()
        print("  [OK] Icon uploaded")

        # 2. Upload feature graphic (1024x500)
        print("Uploading feature graphic...")
        edits.images().deleteall(
            packageName=PACKAGE, editId=edit_id, language="en-US", imageType="featureGraphic"
        ).execute()
        media_fg = MediaFileUpload(FEATURE_GRAPHIC, mimetype="image/png")
        edits.images().upload(
            packageName=PACKAGE, editId=edit_id,
            language="en-US", imageType="featureGraphic",
            media_body=media_fg
        ).execute()
        print("  [OK] Feature graphic uploaded")

        # 3. Update store listing text
        print("Updating store listing text...")
        edits.listings().update(
            packageName=PACKAGE, editId=edit_id,
            language="en-US",
            body={
                "language": "en-US",
                "title": TITLE,
                "shortDescription": SHORT_DESC,
                "fullDescription": FULL_DESC,
            }
        ).execute()
        print("  [OK] Listing text updated")

        # 4. Upload Phone Screenshots
        screenshots = [
            ("01-tactical-combat.png", "Tactical Turn-Based Combat"),
            ("02-world-map-homestead.png", "Homestead Quarter World Map"),
            ("03-exploration-resonant-canopy.png", "Atmospheric Exploration"),
            ("04-workshop-crafting-tinker.png", "Workshop Crafting & Tuning"),
            ("screenshot_astra_crew.png", "The Astra crew"),
        ]
        # Replace the screenshot set only when all replacement images are available.
        missing = [filename for filename, _ in screenshots if not os.path.isfile(os.path.join(OUT_DIR, filename))]
        if missing:
            raise FileNotFoundError(f"Missing replacement screenshots: {', '.join(missing)}")
        edits.images().deleteall(
            packageName=PACKAGE, editId=edit_id,
            language="en-US", imageType="phoneScreenshots"
        ).execute()

        print("Uploading phone screenshots...")
        for file_name, label in screenshots:
            shot_path = os.path.join(OUT_DIR, file_name)
            media_shot = MediaFileUpload(shot_path, mimetype="image/png")
            edits.images().upload(
                packageName=PACKAGE, editId=edit_id,
                language="en-US", imageType="phoneScreenshots",
                media_body=media_shot
            ).execute()
            print("  [OK] Uploaded %s (%s)" % (label, file_name))

        if args.commit:
            print()
            print("Committing edit...")
            edits.commit(packageName=PACKAGE, editId=edit_id).execute()
            print("COMMITTED. Check Play Console for review and publishing status.")
        else:
            edits.delete(packageName=PACKAGE, editId=edit_id).execute()
            print()
            print("PREVIEW ONLY. Edit deleted. Run with --commit to publish.")

    except HttpError as err:
        print()
        print("ERROR from Google Play API:")
        print("  HTTP %s" % err.resp.status)
        detail = err.content.decode("utf-8", "replace") if err.content else str(err)
        print("  %s" % detail.strip()[:2000])
        try:
            edits.delete(packageName=PACKAGE, editId=edit_id).execute()
            print("\nEdit deleted.")
        except Exception:
            pass
        sys.exit(1)
    except Exception:
        try:
            edits.delete(packageName=PACKAGE, editId=edit_id).execute()
            print("\nEdit deleted after error.")
        except Exception:
            pass
        raise


if __name__ == "__main__":
    main()
