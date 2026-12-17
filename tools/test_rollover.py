# SPDX-License-Identifier: MPL-2.0
import gzip, tempfile, sys
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from qa_session import capture_logs
with tempfile.TemporaryDirectory() as tmp:
    game=Path(tmp)/'game'
    logs=game/'logs'
    logs.mkdir(parents=True)
    name='2026-12-17-1.log.gz'
    (logs/name).write_bytes(gzip.compress(b'[23:59:59] [worker/FATAL] [TrustManager/]: unknown'))
    (logs/'latest.log').write_bytes(b'[00:00:00] [thread/ERROR] [jei]: test\n[00:00:01] [thread/INFO] [jei]: text FATAL\n')
    for case in ('full','single','invalid'):
        d=Path(tmp)/case
        d.mkdir()
        if case=='invalid':
            try:capture_logs(game,d,'../'+name)
            except ValueError:continue
            raise AssertionError('unsafe archive')
        files,c=capture_logs(game,d,name if case=='full' else None)
        assert c['ERROR']==1 and c['FATAL']==int(case=='full')
        assert ('session.log' in files)==(case=='full')
        assert (d/'latest.log').read_bytes()==(logs/'latest.log').read_bytes()
print('PASS midnight rollover, preserved originals, single log, traversal, severity counts')
