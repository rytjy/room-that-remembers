from playwright.sync_api import sync_playwright
url = "file:///root/.openclaw/workspace/outreach/pico_2026/prototype/index.html?auto=1"
with sync_playwright() as p:
    b = p.chromium.launch(headless=True)
    page = b.new_page(viewport={"width": 1920, "height": 1080}, device_scale_factor=1)
    page.goto(url)
    page.wait_for_timeout(3600)
    page.screenshot(path="/root/.openclaw/workspace/outreach/pico_2026/prototype/shots/morning_v2.png")
    page.evaluate("""() => {
      const s = document.getElementById('scene');
      s.classList.add('evening');
      document.getElementById('a1').classList.add('placed','replay');
      document.getElementById('a2').classList.add('placed');
      document.getElementById('a3').classList.add('placed');
      document.getElementById('p1').classList.add('on');
      document.getElementById('caption').classList.remove('show');
    }""")
    page.wait_for_timeout(1200)
    page.screenshot(path="/root/.openclaw/workspace/outreach/pico_2026/prototype/shots/evening_v2.png")
    page.evaluate("""() => {
      document.getElementById('titlecard').classList.add('show');
    }""")
    page.wait_for_timeout(900)
    page.screenshot(path="/root/.openclaw/workspace/outreach/pico_2026/prototype/shots/title_v2.png")
    b.close()
print("done")
