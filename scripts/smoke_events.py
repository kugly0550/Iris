"""카카오톡 발송 없이 자연 수신된 WebSocket 프레임을 검증한다."""
import asyncio
import json
import sys
import websockets


async def check(port):
    async with websockets.connect(f"ws://127.0.0.1:{port}/ws") as ws:
        try:
            raw = await asyncio.wait_for(ws.recv(), timeout=40)
        except asyncio.TimeoutError:
            print(port, "connected; no natural message in observation window")
            return
        frame = json.loads(raw)
        assert {"msg", "room", "sender", "json"} <= frame.keys()
        assert {"_id", "chat_id", "user_id", "type", "v"} <= frame["json"].keys()
        print(port, "natural event received; legacy frame shape OK; type", frame["json"]["type"])


async def main():
    await asyncio.gather(*(check(int(port)) for port in sys.argv[1:]))


asyncio.run(main())
