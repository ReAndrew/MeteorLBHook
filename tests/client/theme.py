"""Exercise the stock LB theme against the running game's isolated interop server."""
from pathlib import Path
from subprocess import Popen
import base64
import json
import os
import time
import urllib.request
import urllib.error

session = ''
driver = None
cef = os.environ.get('LB_BROWSER_BACKEND') == 'cef'


def request(method, path, data=None):
    payload = json.dumps(data).encode() if data is not None else None
    req = urllib.request.Request('http://127.0.0.1:4444' + session + path, payload,
                                 {'Content-Type': 'application/json'}, method=method)
    try:
        with urllib.request.urlopen(req, timeout=30) as response:
            return json.load(response)['value']
    except urllib.error.HTTPError as error:
        raise RuntimeError(json.load(error)['value']['message']) from None


def wait_for(check, seconds=12):
    until = time.monotonic() + seconds
    while time.monotonic() < until:
        if check():
            return
        time.sleep(0.1)
    raise TimeoutError('Timed out waiting for a game or browser condition')


def cef_request(data):
    incoming, result = Path('cef.input'), Path('cef.response')
    incoming.write_text(data)
    incoming.rename('cef.request')
    wait_for(result.is_file)
    response = json.loads(result.read_text())
    result.unlink()
    if 'exceptionDetails' in response:
        raise RuntimeError(response['exceptionDetails'])
    return response.get('result', {}).get('value')


def js(script, *args, probe=False):
    if cef:
        expression = '(function(){' + script + '}).apply(null,' + json.dumps(args) + ')'
        return cef_request(('probe:' if probe else '') + expression)
    return request('POST', '/execute/sync', {'script': script, 'args': list(args)})


def capture(name):
    if cef:
        cef_request(name)
        return
    Path('screenshots').mkdir(exist_ok=True)
    Path('screenshots', name + '.png').write_bytes(base64.b64decode(request('GET', '/screenshot')))


def arrange():
    # Use the stock panel drag handlers. Leave the CSS and the client's stored theme alone.
    js("""
       let column = 0;
       for (let title of document.querySelectorAll('.panel>.title')) {
           const name = title.querySelector('.category').textContent.trim();
           let index = ['Numby Hack', 'Meteorist', 'Settings'].indexOf(name);
           let x = index < 0 ? 32 : 32 + 282*(index + 1);
           let y = index < 0 ? 150 + 54*column++ : 150;
           let box = title.getBoundingClientRect();
           title.dispatchEvent(new MouseEvent("mousedown", {bubbles:true, button:0, clientX:box.left, clientY:box.top}));
           window.dispatchEvent(new MouseEvent("mousemove", {clientX:x,clientY:y}));
           window.dispatchEvent(new MouseEvent("mouseup", {clientX:x,clientY:y}));
       }
    """)
    time.sleep(.3)


def control(name, action, module=None):
    print(action, name, flush=True)
    wait_for(lambda: js('''
        let clean = text => text.toLowerCase().replace(/[ -]/g, "");
        let scope = !arguments[2] ? document : [...document.querySelectorAll('.module.expanded>.name')]
            .find(el => clean(el.textContent) === clean(arguments[2]))?.parentElement;
        if (!scope) return false;
        let item = [...scope.querySelectorAll(".panel>.title>.category,.head>.title,.switch-container>.name,.module>.name")]
            .find(el => clean(el.textContent) === clean(arguments[0]));
        if (!item) return false;
        item.scrollIntoView({block:"center"});
        if (arguments[1] === "expand" || arguments[1] === "open") {
            let target = item.closest(".head") || item.closest(".title") || item;
            if (arguments[1] === "open" &&
                (target.classList.contains("expanded") || target.querySelector('.icon.expanded'))) return true;
            target.dispatchEvent(new MouseEvent("contextmenu", {bubbles:true, cancelable:true, button:2}));
        } else (item.closest("label") || item).click();
        return true;
    ''', name, action, module))
    time.sleep(.45)


def after_reload():
    if not cef:
        signal = Path('firefox.reload')
        wait_for(signal.exists)
        signal.unlink()
        request('POST', '/refresh', {})
    time.sleep(.8)
    wait_for(lambda: js('return !!document.querySelector(".panel .category")', probe=True))


def walker_queue():
    control('walkerist', 'expand')
    control('Meteor Widgets', 'expand', 'walkerist')
    control('auto-play', 'click', 'walkerist')
    wait_for(lambda: Path('walker.ready').exists())
    check = '''
        const module = [...document.querySelectorAll('.module.expanded>.name')]
            .find(el => el.textContent.trim().toLowerCase() === 'walkerist')?.parentElement;
        if (!module || module.querySelector(':scope > .name.enabled')) return false;
        const fields = [...module.querySelectorAll('.setting>.name')];
        const pos = fields.find(el => el.textContent.trim() === 'Position');
        const rows = fields.filter(el => el.textContent.trim().startsWith('Pending'));
        if (!pos || rows.length !== arguments[0]) return false;
        (rows[0] || pos).scrollIntoView({block:'center'});
        return true;
    '''
    control('Add', 'click', 'walkerist')
    after_reload()
    wait_for(lambda: js(check, 1))
    time.sleep(.6)
    wait_for(lambda: js(check, 1))
    time.sleep(.35)
    capture('clickgui-walker')
    control('Remove', 'click', 'walkerist')
    after_reload()
    wait_for(lambda: js(check, 0))
    control('auto-play', 'click', 'walkerist')
    control('walkerist', 'expand')
    print('Walkerist queue Add / Remove visible in the theme', flush=True)


def check_cached_screen():
    Path('shared.done').touch()
    for marker, expected in (('cached.open', True), ('cached.late', True), ('cached.reopen', False)):
        wait_for(lambda: Path(marker).exists())
        time.sleep(.9)
        control('Settings', 'open')
        control('Meteor HUD', 'open')
        wait_for(lambda: js('''
            const name = [...document.querySelectorAll(".switch-container>.name")].find(el =>
                el.textContent.toLowerCase().replace(/[ -]/g, "") === "lagnotifier");
            if (!name) return false;
            name.scrollIntoView({block:"center"});
            return name.closest("label").querySelector("input").checked === arguments[0];
        ''', expected), 5)
        print('Native cached ClickGUI lag-notifier', expected, flush=True)
        if marker == 'cached.open':
            Path('cached.read').touch()
        if marker == 'cached.late':
            wait_for(lambda: js('''
                const row = [...document.querySelectorAll(".switch-container>.name")].find(el =>
                    el.textContent.toLowerCase().replace(/[ -]/g, "") === "batchprobe");
                return !!row && !row.closest("label").querySelector("input").checked;
            '''), 5)
            print('Late HUD visible while disabled', flush=True)
            Path('cached.command').touch()


def bind_confetti():
    print('bind confetti Ctrl+G', flush=True)
    button = '''
        const row = [...document.querySelectorAll('.module.expanded>.name')]
            .find(el => el.textContent.trim().toLowerCase() === 'confetti');
        const button = [...(row?.parentElement.querySelectorAll('.change-bind') || [])]
            .find(el => el.querySelector('.name')?.textContent.trim() === 'Bind');
        if (!button) return false;
    '''
    wait_for(lambda: js(button + '''
        button.scrollIntoView({block:'center'});
        button.click();
        return true;
    '''))
    wait_for(lambda: js(button + "return button.textContent.includes('Press any key');"))
    Path('bind.request').touch()
    wait_for(lambda: Path('bind.changed').exists())
    wait_for(lambda: js(button + '''
        const key = button.querySelector('.boundKey')?.textContent.trim().toUpperCase();
        const mode = button.querySelector('.action button');
        if (key !== 'G' || !button.querySelector('.modifier') || mode?.textContent.trim() !== 'Toggle') return false;
        mode.click();
        return true;
    '''))
    wait_for(lambda: js(button + "return button.querySelector('.action button')?.textContent.trim() === 'Hold';"))
    print('confetti Ctrl+G Hold displayed', flush=True)


def message_line(number):
    field = 'line-' + str(number) + '-messages'
    print('edit', field, flush=True)
    wait_for(lambda: js('''
        const title = [...document.querySelectorAll('.setting>.name')]
            .find(el => el.textContent.trim() === arguments[0]);
        if (!title) return false;
        const row = title.parentElement;
        if (!row.querySelector('input')) row.querySelector('button.setting-button').click();
        return true;
    ''', field))
    time.sleep(.35)
    wait_for(lambda: js('''
        const input = document.querySelector('input[placeholder="' + arguments[0] + '"]');
        if (!input) return false;
        input.scrollIntoView({block:"center"});
        input.value = arguments[1];
        input.dispatchEvent(new Event('input', {bubbles:true}));
        return true;
    ''', field, 'MCL test ' + str(number)))
    time.sleep(.4)


def start_firefox():
    global session, driver
    wait_for(lambda: Path('firefox.url').exists() and Path('firefox.url').stat().st_size, 110)
    driver = Popen(['/usr/local/bin/geckodriver', '--host', '127.0.0.1', '--port', '4444', '--log', 'error'])
    def ready():
        try:
            return request('GET', '/status')['ready']
        except OSError:
            return False
    wait_for(ready)
    options = {'binary': '/usr/lib/firefox/firefox', 'args': ['-headless'],
               'prefs': {'browser.shell.checkDefaultBrowser': False, 'browser.startup.page': 0}}
    session = '/session/' + request('POST', '/session', {'capabilities':
        {'alwaysMatch': {'moz:firefoxOptions': options}}})['sessionId']
    request('POST', '/window/rect', {'width': 1160, 'height': 1000})
    request('POST', '/url', {'url': Path('firefox.url').read_text()})
    wait_for(lambda: js('return document.readyState==="complete" && !!document.querySelector("#app")'))
    Path('firefox.ready').touch()


try:
    if not cef:
        start_firefox()
    wait_for(lambda: Path('clickgui.open').exists(), 120)
    wait_for(lambda: js('return !!document.querySelector(".panel .category")', probe=True))
    print(js('return [...document.querySelectorAll(".panel .category")].map(el => el.textContent)'), flush=True)
    arrange()
    control('Numby Hack', 'expand')
    meteorist = js('return [...document.querySelectorAll(".category")].some(el => el.textContent==="Meteorist")')
    if meteorist:
        control('Meteorist', 'expand')
    control('confetti', 'click')
    control('confetti', 'expand')
    bind_confetti()
    control('Settings', 'expand')
    control('Meteor HUD', 'expand')
    control('lag-notifier', 'expand')
    control('shadow', 'click')
    control('lag-notifier', 'click')
    wait_for(lambda: Path('hud.hidden').exists())
    control('lag-notifier', 'click')
    control('lag-notifier', 'expand')
    control('numby-text', 'expand')
    control('Presets', 'expand')
    control('Kills', 'click')
    wait_for(lambda: Path('hud.changed').exists())
    after_reload()
    wait_for(lambda: js('''
        const text = document.querySelector('input[placeholder="text"]');
        if (!text || text.value !== 'Kills: #1{numbyhack.kills}') return false;
        text.scrollIntoView({block:'center'});
        return true;
    '''))
    print('Preset visible in the stock text input', flush=True)
    time.sleep(.35)
    capture('clickgui-hud')
    for value in ('Edited preset', 'Kills: #1{numbyhack.kills}'):
        js('''
            const text = document.querySelector('input[placeholder="text"]');
            text.value = arguments[0];
            text.dispatchEvent(new Event('input', {bubbles:true}));
        ''', value)
        if value == 'Edited preset':
            wait_for(lambda: Path('hud.edited').is_file())
        time.sleep(.35)
    control('Meteor HUD', 'expand')
    if meteorist:
        walker_queue()
    control('Meteor / Sample', 'expand')
    control('Sample action', 'click')
    wait_for(lambda: js('''
        const title = [...document.querySelectorAll('.setting>.name')].find(el => el.textContent.trim() === 'Test point');
        const locate = title?.parentElement.querySelector('.locate-btn');
        if (!locate) return false;
        locate.click();
        return true;
    '''))
    time.sleep(.5)
    control('Meteor / Sample', 'expand')
    control('Meteor Tabs', 'expand')
    if Path('mods/mclhontunguitest.jar').is_file():
        control('Hontun', 'expand')
        control('light-mode', 'click')
        capture('clickgui-hontun')
        control('light-mode', 'click')
        control('Hontun', 'expand')
    control('Quick Settings', 'expand')
    control('Toggle Smooth Camera', 'click')
    capture('clickgui-quick')
    control('RichPresence', 'expand')
    control('Meteor', 'expand')
    control('numby-details', 'click')
    message_line(1)
    message_line(2)
    control('Meteor', 'click')
    wait_for(lambda: Path('game.changed').exists())
    wait_for(lambda: Path('rpc.changed').exists())
    js('document.querySelector(\'input[placeholder="line-1-messages"]\').scrollIntoView({block:"center"})')
    time.sleep(.35)
    capture('clickgui-rpc')
    control('Meteor', 'click')
    wait_for(lambda: Path('rpc.restored').exists())
    control('Toggle Smooth Camera', 'click')
    control('confetti', 'click')
    if cef:
        check_cached_screen()
    Path('theme.passed').touch()
    print('Stock LiquidBounce ClickGUI test passed', flush=True)
except Exception:
    try:
        if session or (cef and Path('clickgui.open').exists()):
            capture('clickgui-error')
            print(js('return document.body.innerText.slice(0, 1400)'), flush=True)
    finally:
        Path('theme.failed').touch()
    raise
finally:
    if session:
        request('DELETE', '')
    if driver:
        driver.terminate()
        driver.wait(timeout=4)
