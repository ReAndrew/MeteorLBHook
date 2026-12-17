"""Local Discord IPC peer for the network-isolated Minecraft test profile."""
from pathlib import Path
import json
import os
import select
import socket
import struct


def frame(stream):
    header = stream.read(8)
    if not header:
        return 2, {}
    code, length = struct.unpack('<II', header)
    assert length <= 1 << 20
    return code, json.loads(stream.read(length))


def serve(listener):
    connection, _ = listener.accept()
    with connection, connection.makefile('rb') as stream:
        opcode, handshake = frame(stream)
        assert opcode == 0 and handshake == {'v': 1, 'client_id': '443472046031110144'}
        print('LiquidBounce handshake received')
        ready = b'{"cmd":"DISPATCH","evt":"READY"}'
        connection.sendall(struct.pack('<II', 1, len(ready)) + ready)
        original = None
        while True:
            assert not select.select([listener], [], [], 0)[0], 'Second Discord connection'
            opcode, message = frame(stream)
            if opcode == 2:
                return
            assert opcode == 1 and message['cmd'] == 'SET_ACTIVITY'
            current = message['args'].get('activity')
            if not current:
                continue
            if original is None:
                original = current
                assert 'LiquidBounce' in original['details']
                print('Initial LiquidBounce activity received')
            if current.get('details') == 'MCL test 1' and current.get('state') == 'MCL test 2':
                for key in ('buttons', 'assets', 'timestamps', 'type'):
                    assert current[key] == original[key], 'Unexpected override of ' + key
                print('Both strings from ClickGUI received, LB assets and timestamps intact')
                Path('rpc.changed').touch()
            elif (Path('rpc.changed').exists() and not Path('rpc.restored').exists()
                  and current.get('details') == original['details']):
                assert 'modules' in current.get('state', '')
                print('LiquidBounce activity restored on the same connection')
                Path('rpc.restored').touch()


if __name__ == '__main__':
    if Path.cwd() != Path('/test') or os.environ.get('HOME') != '/test':
        raise SystemExit('Only run through the isolated client test')
    with socket.socket(socket.AF_UNIX, socket.SOCK_STREAM) as listener:
        listener.bind('/tmp/discord-ipc-0')
        listener.listen(1)
        serve(listener)
