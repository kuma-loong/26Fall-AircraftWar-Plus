import argparse
import http.client
import json
import socket
import uuid
from contextlib import ExitStack


class Player:
    def __init__(self, address):
        self.socket = socket.create_connection((address, 8888), timeout=5)
        self.reader = self.socket.makefile(encoding='utf-8')

    def __enter__(self):
        return self

    def __exit__(self, *exc_info):
        self.reader.close()
        self.socket.close()

    def send(self, message_type, **data):
        packet = json.dumps({'type': message_type, **data}, ensure_ascii=False)
        self.socket.sendall((packet + '\n').encode('utf-8'))

    def expect(self, message_type):
        line = self.reader.readline()
        assert line, f'连接已结束，仍在等待 {message_type}'
        packet = json.loads(line)
        assert packet['type'] == message_type, packet
        return packet


def enter_match(first, second):
    first.send('JOIN', version=1, difficulty='NORMAL')
    assert 'opponent' not in first.expect('ROOM')['room']
    second.send('JOIN', version=1, difficulty='HARD')
    assert first.expect('ROOM')['room']['difficulty'] == 'NORMAL'
    assert second.expect('ROOM')['room']['difficulty'] == 'NORMAL'
    first.send('READY')
    assert first.expect('ROOM')['room']['self']['ready']
    assert second.expect('ROOM')['room']['opponent']['ready']
    second.send('READY')
    first.expect('START')
    second.expect('START')


def check_match(host):
    with ExitStack() as stack:
        first, second, visitor = [stack.enter_context(Player(host)) for _ in range(3)]
        enter_match(first, second)
        visitor.send('JOIN', version=1, difficulty='NORMAL')
        assert visitor.expect('REJECTED')['reason'] == 'FULL'
        first.send('SCORE', score=20)
        assert first.expect('ROOM')['room']['self']['score'] == 20
        assert second.expect('ROOM')['room']['opponent']['score'] == 20

        first.send('FINISH', score=20)
        assert first.expect('ROOM')['room']['self']['finished']
        assert second.expect('ROOM')['room']['opponent']['finished']
        first.send('SPECTATE_REQUEST')
        first.expect('SPECTATE_START')
        second.expect('SPECTATE_START')

        frame = {'backgroundTop': 128, 'score': 18, 'hp': 35, 'combo': 0,
                 'poses': [{'sprite': 'HERO', 'x': 200, 'y': 600}]}
        second.send('SPECTATE_FRAME', frame=frame)
        assert first.expect('SPECTATE_FRAME')['frame'] == frame
        first.send('SPECTATE_STOP')
        second.expect('SPECTATE_STOP')
        first.send('SPECTATE_REQUEST')
        first.expect('SPECTATE_START')
        second.expect('SPECTATE_START')

        second.send('SCORE', score=20)
        assert first.expect('ROOM')['room']['opponent']['score'] == 20
        assert second.expect('ROOM')['room']['self']['score'] == 20
        second.send('FINISH', score=20)
        for player in first, second:
            result = player.expect('RESULT')['room']
            assert result['outcome'] == 'DRAW'
            assert result['self']['score'] == result['opponent']['score'] == 20

    with Player(host) as remaining:
        with Player(host) as leaving:
            enter_match(remaining, leaving)
        remaining.expect('INTERRUPTED')
    with Player(host) as next_player:
        next_player.send('JOIN', version=1, difficulty='HARD')
        assert next_player.expect('ROOM')['room']['difficulty'] == 'HARD'
    print('TCP 对战、观战、平局、断线及房间释放通过')


def request(host, method, path, body=None):
    connection = http.client.HTTPConnection(host, 8080, timeout=5)
    try:
        connection.request(method, path, body, {'Content-Type': 'application/json'})
        response = connection.getresponse()
        return response.status, json.loads(response.read())
    finally:
        connection.close()


def check_rank(host):
    assert request(host, 'GET', '/health')[0] == 200
    assert request(host, 'POST', '/api/ranks', '{}')[0] == 400
    entries = [
        {'roundId': str(uuid.uuid4()), 'name': '验收甲', 'score': 4100, 'difficulty': 'EASY'},
        {'roundId': str(uuid.uuid4()), 'name': '验收乙', 'score': 4200, 'difficulty': 'EASY'},
        {'roundId': str(uuid.uuid4()), 'name': '验收丙', 'score': 4300, 'difficulty': 'HARD'},
    ]
    for entry in (*entries, entries[1]):
        assert request(host, 'POST', '/api/ranks', json.dumps(entry))[0] == 200
    status, ranks = request(host, 'GET', '/api/ranks?difficulty=EASY')
    ids = [entry['roundId'] for entry in ranks]
    assert status == 200 and ids.count(entries[1]['roundId']) == 1
    assert ids.index(entries[1]['roundId']) < ids.index(entries[0]['roundId'])
    assert entries[2]['roundId'] not in ids
    print('HTTP 成绩校验、上传去重、按难度查询及排序通过')


def main():
    parser = argparse.ArgumentParser(description='针对独立测试服务运行实验五协议验收')
    parser.add_argument('--host', default='127.0.0.1')
    arguments = parser.parse_args()
    check_match(arguments.host)
    check_rank(arguments.host)


if __name__ == '__main__':
    main()
