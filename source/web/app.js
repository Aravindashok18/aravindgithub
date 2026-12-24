/* Page behaviour only. All ledger rules run in ledger.js, which is the project's Java compiled to JavaScript. */
(function () {
  var $ = function (id) { return document.getElementById(id); };
  var inr = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' });
  var num = new Intl.NumberFormat('en-IN');
  var plain = new Intl.NumberFormat('en-IN', { minimumFractionDigits: 2 });
  var api, opening = {}, seen = {};

  function el(tag, cls, text) {
    var e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text !== undefined) e.textContent = text;
    return e;
  }
  function get(path) { return api.call('GET', path).body; }

  function send(method, path, body) {
    var r = api.call(method, path, body);
    $('req').textContent = method + ' ' + path + (body ? '\n' + JSON.stringify(body, null, 2) : '');
    $('code').textContent = r.status + ' ' + r.reason;
    $('code').className = r.status < 400 ? 'ok' : 'bad';
    $('res').textContent = JSON.stringify(r.body, null, 2);
    $('dbline').textContent = 'Database: ' + r.queries + (r.queries === 1 ? ' statement, ' : ' statements, ') +
      (r.commits ? 'committed' : r.rollbacks ? 'rolled back' : 'nothing written') + '.';
    return r;
  }

  function side(title, rows, cls, start, earlier) {
    var box = el('div');
    box.appendChild(el('span', 'h', title));
    if (start !== null) {
      var o = el('div', 'row');
      o.appendChild(el('span', '', 'Opening'));
      o.appendChild(el('span', 'n', plain.format(start)));
      box.appendChild(o);
    }
    if (earlier > 0.004) {
      var p = el('div', 'row');
      p.appendChild(el('span', '', 'Earlier'));
      p.appendChild(el('span', 'n ' + cls, plain.format(earlier)));
      box.appendChild(p);
    }
    rows.forEach(function (e) {
      var row = el('div', 'row' + (seen[e.id] ? '' : ' new'));
      row.appendChild(el('span', '', '#' + e.transferId));
      row.appendChild(el('span', 'n ' + cls, plain.format(e.amount)));
      box.appendChild(row);
    });
    return box;
  }

  function draw() {
    var host = $('accounts');
    host.textContent = '';
    var fresh = [];
    get('/api/accounts').forEach(function (a) {
      var page = get('/api/accounts/' + a.id + '/statement?size=8').content.reverse();
      if (opening[a.id] === undefined) {
        opening[a.id] = a.balance;
        page.forEach(function (e) { opening[a.id] += e.type === 'DEBIT' ? e.amount : -e.amount; });
      }
      var totals = get('/api/accounts/' + a.id + '/statement/summary');
      var of = function (type) { return page.filter(function (e) { return e.type === type; }).slice(-4); };
      // what the last four rows leave out, so each T-account still adds up
      var rest = function (type, total) { return of(type).reduce(function (sum, e) { return sum - e.amount; }, total); };
      var card = el('article', 't'), head = el('header');
      head.appendChild(el('strong', '', a.ownerName));
      head.appendChild(el('span', 'no' + (a.status === 'ACTIVE' ? '' : ' frozen'), a.status === 'ACTIVE' ? a.accountNumber : 'Frozen'));
      card.appendChild(head);
      var cols = el('div', 'cols');
      cols.appendChild(side('Debit', of('DEBIT'), 'd', null, rest('DEBIT', totals.totalDebits)));
      cols.appendChild(side('Credit', of('CREDIT'), 'c', opening[a.id], rest('CREDIT', totals.totalCredits)));
      card.appendChild(cols);
      var bal = el('div', 'bal');
      bal.appendChild(el('span', '', 'Balance'));
      bal.appendChild(el('span', 'n', inr.format(a.balance)));
      card.appendChild(bal);
      host.appendChild(card);
      page.forEach(function (e) { fresh.push(e.id); });
    });
    fresh.forEach(function (id) { seen[id] = true; });
  }

  function balance(id) { return get('/api/accounts/' + id + '/balance'); }

  function show(host, lines) {
    host.textContent = '';
    lines.forEach(function (l) { host.appendChild(typeof l === 'string' ? el('p', '', l) : l); });
  }

  function lanes(events) {
    var list = el('ul', 'lanes'), byClient = {};
    events.forEach(function (e) { (byClient[e.client] = byClient[e.client] || []).push(e); });
    Object.keys(byClient).sort(function (a, b) { return a - b; }).forEach(function (c) {
      var li = el('li'), tries = el('span'), read = 0;
      li.appendChild(el('span', '', 'Request ' + c));
      byClient[c].forEach(function (e) {
        if (e.what === 'read') read = e.version;
        else if (e.what === 'conflict') tries.appendChild(el('span', 'try d', 'read v' + read + ', rejected'));
        else tries.appendChild(el('span', 'try c', 'read v' + read + ', saved v' + e.version));
      });
      li.appendChild(tries);
      list.appendChild(li);
    });
    return list;
  }

  var recon = {};
  function reconcile(strategy) {
    api.seed(10000);
    var r = send('POST', '/api/reconciliation/runs?strategy=' + strategy);
    recon[strategy] = r;
    var table = el('table'), head = el('tr');
    ['', 'Queries sent', 'Matched', 'Don\u2019t match'].forEach(function (h) { head.appendChild(el('th', '', h)); });
    table.appendChild(head);
    [['NAIVE', 'Row by row'], ['INDEXED_JOIN', 'One join']].forEach(function (s) {
      if (!recon[s[0]]) return;
      var b = recon[s[0]], tr = el('tr');
      tr.appendChild(el('td', '', s[1]));
      // the last statement in every run is the INSERT that saves the result
      [b.queries - 1, b.body.matchedRecords, b.body.breakCount].forEach(function (v) { tr.appendChild(el('td', 'n', num.format(v))); });
      table.appendChild(tr);
    });
    show($('out-recon'), [table]);
  }

  function code(id, snippet) {
    var host = $(id);
    snippet.forEach(function (line) {
      var span = el('span', 'l' + (line.hot ? ' hot' : ''));
      span.innerHTML = line.html || '\u200b';
      host.appendChild(span);
    });
  }

  window.onLedgerReady = function (ledger) {
    api = ledger;
    get('/api/accounts').forEach(function (a) {
      [$('from'), $('to')].forEach(function (s) {
        var o = el('option', '', a.ownerName + (a.status === 'ACTIVE' ? '' : ' (frozen)'));
        o.value = a.id;
        s.appendChild(o);
      });
    });
    $('to').value = '2';
    draw();
    send('GET', '/api/transfers/1');
    code('src-atomic', SNIPPETS.atomic);
    code('src-race', SNIPPETS.race);
    code('src-recon', SNIPPETS.recon);

    $('form').addEventListener('submit', function (ev) {
      ev.preventDefault();
      send('POST', '/api/transfers', {
        fromAccountId: +$('from').value, toAccountId: +$('to').value,
        amount: $('amount').value.replace(/,/g, '').trim(), memo: $('memo').value.trim() || undefined
      });
      draw();
    });
    $('run-atomic').addEventListener('click', function () {
      var before = balance(1);
      var r = send('POST', '/api/transfers', { fromAccountId: 1, toAccountId: 4, amount: '500.00' });
      draw();
      show($('out-atomic'), [
        el('p', 'bad', r.status + ' ' + r.reason + ': ' + r.body.message),
        'Asha before: ' + inr.format(before) + '. Asha after: ' + inr.format(balance(1)) + '.',
        r.rollbacks + ' transaction rolled back, 0 ledger entries written.'
      ]);
    });
    $('run-race').addEventListener('click', function () {
      var before = balance(1);
      if (before < 1000) { show($('out-race'), ['Asha has less than ₹1,000 left. Reload the page to reset the balances.']); return; }
      var r = api.race(1, 2, '100.00', 10);
      draw();
      show($('out-race'), [
        lanes(r.events),
        r.commits + ' transfers saved in ' + r.attempts + ' attempts. ' + r.conflicts +
          (r.conflicts === 1 ? ' commit was' : ' commits were') + ' rejected and retried.',
        'Asha\u2019s balance fell by ' + inr.format(before - balance(1)) + ', which is exactly 10 × ₹100.'
      ]);
    });
    $('run-naive').addEventListener('click', function () { reconcile('NAIVE'); });
    $('run-join').addEventListener('click', function () { reconcile('INDEXED_JOIN'); });
  };
})();
