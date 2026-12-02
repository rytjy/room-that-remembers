from playwright.sync_api import sync_playwright
import os, glob, shutil, sys

outdir = "/tmp/pico_video"
shutil.rmtree(outdir, ignore_errors=True)
os.makedirs(outdir, exist_ok=True)
url = "file:///root/.openclaw/workspace/outreach/pico_2026/prototype/index.html?auto=1"

with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    context = browser.new_context(
        viewport={"width": 1920, "height": 1080},
        record_video_dir=outdir,
        record_video_size={"width": 1920, "height": 1080},
    )
    page = context.new_page()
    page.goto(url, wait_until="load")
    page.wait_for_timeout(91500)
    page.close()
    context.close()
    browser.close()

files = sorted(glob.glob(os.path.join(outdir, "*.webm")))
if not files:
    print("NO_VIDEO")
    sys.exit(1)
src = files[0]
dst = "/tmp/pico_raw.webm"
os.replace(src, dst)
print("VIDEO", dst, os.path.getsize(dst))
