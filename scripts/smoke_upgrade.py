"""Iris 업데이트 읽기 전용 점검. 대화 원문/닉네임/토큰은 출력하지 않는다."""
import json
import sys
import urllib.request


def check(port):
    base = f"http://127.0.0.1:{port}"

    def api(path, body=None):
        data = json.dumps(body).encode() if body is not None else None
        req = urllib.request.Request(base + path, data=data,
                                     headers={"Content-Type": "application/json"})
        with urllib.request.urlopen(req, timeout=25) as response:
            return json.load(response)

    status = api("/process-status")
    print(port, "status", {k: status.get(k) for k in
                            ("server_running", "db_observing", "bot_id_resolved", "ws_subscribers")})
    assert status.get("server_running"), "server not running"
    assert status.get("db_observing"), "observer not running"
    print(port, "sqlcipher", {k: (status.get("sqlcipher") or {}).get(k) for k in
                              ("loaded", "crypto_database_readable", "crypto_user_database_readable")})
    spec = api("/openapi.json")
    print(port, "openapi_paths", len(spec.get("paths", {})))
    rooms = api("/rooms?limit=3").get("rooms", [])
    print(port, "rooms", len(rooms))
    assert rooms, "rooms empty"
    rows = api("/query", {"query": "SELECT * FROM chat_logs WHERE type=1 ORDER BY _id DESC LIMIT 1"})
    assert not rows.get("error"), "query error"
    row = rows["data"][0]
    rid, lid = row["chat_id"], row["_id"]
    msgs = api(f"/chat/{rid}/messages?limit=2")
    assert not msgs.get("error"), "message lookup error"
    msgs = msgs.get("payload", msgs)
    print(port, "messages", len(msgs.get("items", [])))
    assert msgs.get("items"), "messages empty"
    members = api(f"/room/{rid}/members")
    reactions = api(f"/reactions/{lid}")
    print(port, "members_shape", type(members).__name__, "reactions_shape", type(reactions).__name__)
    known = api("/query", {"query": "SELECT log_id FROM db2.chat_log_meta WHERE type=2 ORDER BY log_id DESC LIMIT 1"})
    if known.get("data"):
        reaction_id = known["data"][0]["log_id"]
        found = api(f"/reactions/{reaction_id}")
        print(port, "known_reaction_groups", len((found.get("payload") or {}).get("reactions", [])))
    for payload in (members, reactions):
        if isinstance(payload, dict):
            assert not payload.get("error"), "lookup error"
    # 원문을 출력하지 않고 실제 검색어로 색인 접근을 점검한다.
    term = str(row.get("message") or "테스트")[:2]
    hits = api("/search", {"query": term, "limit": 2})
    print(port, "search_hits", len(hits.get("hits", [])), "search_error", bool(hits.get("error")))
    assert not hits.get("error"), "search error"
    print(port, "OK")


for arg in sys.argv[1:]:
    check(int(arg))
