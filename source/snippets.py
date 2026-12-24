"""Cuts the code shown on the page straight out of the project's Java files, so it can't drift from the source."""
import html, json, re, sys
src, out = sys.argv[1:3]
KW = r'\b(public|private|protected|static|final|return|throw|throws|try|catch|for|if|int|null|new|void|this|select|from|left join|on|where)\b'
def cut(path, start, end, hot, drop=()):
    lines = open(f'{src}/com/aravind/ledger/{path}').read().split('\n')
    a = next(i for i, l in enumerate(lines) if start in l)
    if end is None:  # the whole method: count braces
        depth, b = 0, a
        while True:
            depth += lines[b].count('{') - lines[b].count('}')
            if depth == 0 and '}' in lines[b]: break
            b += 1
    else:
        b = next(i for i, l in enumerate(lines) if i >= a and end in l)
    part = lines[a:b + 1]
    pad = min(len(l) - len(l.lstrip()) for l in part if l.strip())
    rows = []
    for l in part:
        l = l[pad:].rstrip()
        if any(d in l for d in drop): continue
        h = html.escape(l, quote=False)
        if h.strip().startswith(('//', '/**', '*')): h = f'<i>{h}</i>'
        else:
            h = re.sub(r'("[^"]*")', r'<u>\1</u>', h) if '"""' not in h else h
            h = re.sub(KW, r'<b>\1</b>', h); h = re.sub(r'(@\w+)', r'<b>\1</b>', h)
        rows.append({'html': h, 'hot': any(x in l for x in hot)})
    assert any(r['hot'] for r in rows), path
    return rows
S = {
 'atomic': cut('service/TransferAttemptExecutor.java', '@Transactional(propagation', 'to.setBalance(', ['@Transactional(', 'from.setBalance(', 'throw new AccountNotActiveException(to.getId()']),
 'race': cut('service/TransferService.java', 'public Transfer transfer(', None, ['return attemptExecutor.attempt', 'catch (ObjectOptimisticLockingFailureException']),
 'recon': cut('repository/LedgerEntryRepository.java', '@Query("select e from LedgerEntry', 'findMatchedIndexedJoin', ['left join']),
}
S['atomic'] += [{'html': '', 'hot': False}, {'html': '    <i>// then saves the transfer and both ledger entries</i>', 'hot': False}, {'html': '}', 'hot': False}]
open(out, 'w').write('var SNIPPETS = ' + json.dumps(S, ensure_ascii=False) + ';\n')
print({k: len(v) for k, v in S.items()})
