(function () {
  'use strict';

  var scene = document.getElementById('scene');
  var caption = document.getElementById('caption');
  var zh = caption.querySelector('.zh');
  var en = caption.querySelector('.en');
  var titlecard = document.getElementById('titlecard');
  var dust = document.getElementById('dust');
  var anchors = {
    a1: document.getElementById('a1'),
    a2: document.getElementById('a2'),
    a3: document.getElementById('a3')
  };
  var paths = {
    p1: document.getElementById('p1'),
    p2: document.getElementById('p2')
  };
  var her = document.getElementById('her');
  var auto = new URLSearchParams(window.location.search).has('auto');
  var captionTimer = null;
  var replayTimers = {};
  var spaceIdx = 0;

  function setVars(x, y) {
    scene.style.setProperty('--mx', String(x));
    scene.style.setProperty('--my', String(y));
  }

  function setCaption(z, e, hold) {
    if (captionTimer) { clearTimeout(captionTimer); captionTimer = null; }
    zh.textContent = z || '';
    en.textContent = e || '';
    caption.classList.add('show');
    if (hold) {
      captionTimer = setTimeout(function () {
        caption.classList.remove('show');
      }, hold * 1000);
    }
  }

  function clearCaption() {
    caption.classList.remove('show');
  }

  function place(id) {
    var el = anchors[id];
    if (!el) return;
    el.classList.add('placed');
  }

  function replay(id) {
    var el = anchors[id];
    if (!el) return;
    el.classList.add('replay');
    if (replayTimers[id]) clearTimeout(replayTimers[id]);
    replayTimers[id] = setTimeout(function () {
      el.classList.remove('replay');
    }, 6000);
  }

  function makeDust() {
    var n = 54;
    for (var i = 0; i < n; i++) {
      var m = document.createElement('i');
      m.className = 'mote';
      m.style.left = (Math.random() * 100).toFixed(2) + '%';
      m.style.top = (35 + Math.random() * 55).toFixed(2) + '%';
      m.style.animationDuration = (5 + Math.random() * 9).toFixed(2) + 's';
      m.style.animationDelay = (-Math.random() * 12).toFixed(2) + 's';
      m.style.opacity = (0.25 + Math.random() * 0.55).toFixed(2);
      m.style.transform = 'scale(' + (0.5 + Math.random() * 1.4).toFixed(2) + ')';
      dust.appendChild(m);
    }
  }

  function startAutoDrift() {
    var start = performance.now();
    function frame(now) {
      var t = (now - start) / 1000;
      setVars(Math.sin(t * 0.18) * 0.55, Math.cos(t * 0.13) * 0.38);
      requestAnimationFrame(frame);
    }
    requestAnimationFrame(frame);
  }

  function startInteractive() {
    document.getElementById('hint').textContent = '点击窗台 / 桌面 / 门边钉住记忆 · 再点一次回放 · 按空格循环';
  }

  function dist(ax, ay, bx, by) {
    var dx = ax - bx;
    var dy = ay - by;
    return Math.sqrt(dx * dx + dy * dy);
  }

  function nearestAnchor(clientX, clientY) {
    var r = scene.getBoundingClientRect();
    var px = (clientX - r.left) / r.width;
    var py = (clientY - r.top) / r.height;
    var best = null;
    var bestD = 1;
    Object.keys(anchors).forEach(function (id) {
      var el = anchors[id];
      var ar = el.getBoundingClientRect();
      var cx = (ar.left + ar.width / 2 - r.left) / r.width;
      var cy = (ar.top + ar.height / 2 - r.top) / r.height;
      var d = dist(px, py, cx, cy);
      if (d < bestD) { bestD = d; best = id; }
    });
    return bestD < 0.09 ? best : null;
  }

  scene.addEventListener('mousemove', function (e) {
    if (auto) return;
    var r = scene.getBoundingClientRect();
    var x = ((e.clientX - r.left) / r.width - 0.5) * 2;
    var y = ((e.clientY - r.top) / r.height - 0.5) * 2;
    setVars(x.toFixed(3), y.toFixed(3));
  });

  scene.addEventListener('click', function (e) {
    if (auto) return;
    var id = nearestAnchor(e.clientX, e.clientY);
    if (!id) return;
    var el = anchors[id];
    if (el.classList.contains('placed')) {
      replay(id);
      setCaption('房间把它放给你看。', 'THE ROOM PLAYS IT BACK', 3);
    } else {
      place(id);
      setCaption('钉住了。', 'PINNED', 2.4);
    }
  });

  window.addEventListener('keydown', function (e) {
    if (auto) return;
    if (e.code !== 'Space') return;
    e.preventDefault();
    var order = ['a1', 'a2', 'a3'];
    var next = null;
    for (var i = 0; i < order.length; i++) {
      var idx = (spaceIdx + i) % order.length;
      if (anchors[order[idx]].classList.contains('placed')) {
        next = order[idx];
        spaceIdx = (idx + 1) % order.length;
        break;
      }
    }
    if (next) {
      replay(next);
      setCaption('房间把它放给你看。', 'THE ROOM PLAYS IT BACK', 3);
    }
  });

  function init() {
    makeDust();
    scene.classList.add('ready');

    if (auto) {
      scene.classList.add('cinema'); // auto/录屏模式：隐藏交互提示与准星
      startAutoDrift();
      var t = [
        [0, function () { setCaption('你的房间，记得你。', 'YOUR ROOM REMEMBERS YOU', 5); }],
        [7500, function () { setCaption('看一眼 · 捏一下', 'LOOK · PINCH', 4); }],
        [10500, function () { place('a1'); setCaption('第一次在这里醒来', 'THE FIRST MORNING HERE', 4.5); }],
        [17500, function () { setCaption('每段记忆，留在它发生的地方。', 'A MEMORY STAYS WHERE IT HAPPENED', 5); }],
        [22500, function () { place('a2'); setCaption('决定退出的那晚', 'THE NIGHT I DECIDED TO QUIT', 4.5); }],
        [31500, function () { place('a3'); setCaption('她离开的那天', 'THE DAY SHE LEFT', 4.5); }],
        [37500, function () { clearCaption(); }],
        [42000, function () { scene.classList.add('evening'); her.classList.add('show'); setCaption('回来的时候', 'WHEN YOU COME BACK', 5); }],
        [49500, function () { setCaption('摊开手掌', 'OPEN YOUR PALM', 4); replay('a1'); paths.p1.classList.add('on'); }],
        [50000, function () { her.classList.remove('show'); }],
        [62500, function () { replay('a2'); paths.p2.classList.add('on'); }],
        [75500, function () { replay('a3'); setCaption('没有消失，只是留在原地。', 'NOTHING IS LOST. IT WAITS WHERE IT HAPPENED', 6); }],
        [83500, function () { clearCaption(); titlecard.classList.add('show'); scene.classList.add('cinema'); }]
      ];
      t.forEach(function (item) {
        setTimeout(item[1], item[0]);
      });
    } else {
      startInteractive();
    }
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();
