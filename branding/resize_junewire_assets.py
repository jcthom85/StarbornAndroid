from PIL import Image, ImageOps
from pathlib import Path

# Put your source images next to this script and update these filenames if needed.
sources = {
    'horizontal_dark': 'junewire-logo-horizontal-dark-original.png',
    'horizontal_light': 'junewire-logo-horizontal-light-original.png',
    'stacked_dark': 'junewire-logo-stacked-dark-original.png',
    'icon_dark': 'junewire-icon-dark-original.png',
    'social_avatar': 'junewire-social-avatar-original.png',
}

def save_cover(src_path, size, out_path):
    im = Image.open(src_path).convert('RGB')
    im = ImageOps.fit(im, size, method=Image.Resampling.LANCZOS, centering=(0.5, 0.5))
    im.save(out_path, optimize=True)

def save_contain(src_path, size, out_path, bg=None):
    im = Image.open(src_path).convert('RGB')
    if bg is None:
        bg = im.getpixel((0, 0))
    im.thumbnail(size, Image.Resampling.LANCZOS)
    canvas = Image.new('RGB', size, bg)
    canvas.paste(im, ((size[0]-im.width)//2, (size[1]-im.height)//2))
    canvas.save(out_path, optimize=True)

base = Path('.')
for size in [32, 64]:
    save_cover(base/sources['icon_dark'], (size, size), base/f'favicon-{size}.png')
for size in [512, 1024]:
    save_cover(base/sources['social_avatar'], (size, size), base/f'icon-{size}.png')
save_cover(base/sources['social_avatar'], (1080, 1080), base/'social-avatar-1080.png')
save_contain(base/sources['horizontal_dark'], (1500, 500), base/'website-header-horizontal-dark-1500x500.png')
save_contain(base/sources['horizontal_light'], (1500, 500), base/'website-header-horizontal-light-1500x500.png', bg=(255,255,255))
save_contain(base/sources['stacked_dark'], (1080,1080), base/'stacked-logo-dark-1080.png')
save_cover(base/sources['icon_dark'], (1024,1024), base/'icon-only-dark-1024.png')

horizontal = Image.open(base/sources['horizontal_dark']).convert('RGB')
bg = horizontal.getpixel((10,10))
canvas = Image.new('RGB', (1920,1080), bg)
logo = horizontal.copy()
logo.thumbnail((1600,534), Image.Resampling.LANCZOS)
canvas.paste(logo, ((1920-logo.width)//2, (1080-logo.height)//2))
canvas.save(base/'splash-1920x1080.png', optimize=True)
