"""End-to-end MCP acceptance for joint-test after :client-desktop:prepareMcp. Requires the Python MCP client SDK."""
import asyncio
import base64
import json
import os
from pathlib import Path
import secrets
import tempfile

from mcp import ClientSession, StdioServerParameters
from mcp.client.stdio import stdio_client

ARGS = Path(__file__).resolve().parents[1] / "client-desktop/build/joint-mcp.args"
TOOLS = set(
    "start open_client close_client stop restart_test_server stop_test_server start_test_server "
    "diagnostics inspect client_state resize_window snapshot click type_text press_key select scroll "
    "wait_for assert_state batch server_action".split()
)


async def exercise(mcp):
    init = await mcp.initialize()
    assert init.instructions and "joint-test" in init.instructions
    tools = (await mcp.list_tools()).tools
    assert {t.name for t in tools} == TOOLS
    for tool in tools:
        assert tool.annotations is not None

    resources = (await mcp.list_resources()).resources
    assert {str(r.uri) for r in resources} == {"joint-test://ui-ids", "joint-test://session"}
    guide = await mcp.read_resource("joint-test://ui-ids")
    assert "MainView" in guide.contents[0].text and "peopleSheet" in guide.contents[0].text

    prompts = (await mcp.list_prompts()).prompts
    assert {p.name for p in prompts} == {"smoke-two-clients", "check-narrow-layout", "check-roles-and-boards"}
    prompt = await mcp.get_prompt("check-narrow-layout", {"language": "ru"})
    assert "width=420, height=520" in prompt.messages[0].content.text

    password = secrets.token_urlsafe(20)
    session = {}

    async def call(name, client=None, element=None, *, failure=None, **args):
        if client:
            args["client"] = client
        if element:
            args["id"] = element
        reply = await mcp.call_tool(name, session | args)
        assert password not in str(reply)
        data = reply.structuredContent
        assert data and data == json.loads(reply.content[0].text)
        assert reply.isError == (failure is not None) and data.get("error") == failure, (name, element, data)
        return data

    async def wait(client, element=None, state="visible", **args):
        return (await call("wait_for", client, element, state=state, **args))["actual"]

    async def register_manual(username, profile):
        client = (await call("open_client", profile=profile))["client"]
        await call("type_text", client, "address", text="192.0.2.1", failure="locked_address")
        await call("click", client, "connectSelected", failure="disabled")
        await call("click", client, "connectManual")
        await wait(client, "trustConfirm")
        await call("click", client, "trustConfirm")
        await wait(client, "username")
        await call("type_text", client, "username", text=username)
        await call("press_key", client, "username", key="Tab")
        await wait(client, "password", "focused")
        await call("type_text", client, "password", text=password)
        assert "text" not in (await call("inspect", client, "password"))["elements"][0]
        await call("assert_state", client, "password", state="text", value=password, failure="protected")
        await call("click", client, "register")
        await wait(client, state="window", value="MainView")
        await wait(client, "status", "text", value="online")
        await wait(client, "chatList", "item", value="#general")
        await call("select", client, "chatList", value="#general")
        await wait(client, "messageInput")
        return client

    async def register_batch(username, profile):
        res = await call(
            "batch",
            steps=[
                {"tool": "open_client", "arguments": {"profile": profile}},
                {"tool": "click", "arguments": {"client": "$client", "id": "connectManual"}},
                {"tool": "wait_for", "arguments": {"client": "$client", "id": "trustConfirm", "state": "visible"}},
                {"tool": "click", "arguments": {"client": "$client", "id": "trustConfirm"}},
                {"tool": "wait_for", "arguments": {"client": "$client", "id": "username", "state": "visible"}},
                {"tool": "type_text", "arguments": {"client": "$client", "id": "username", "text": username}},
                {"tool": "type_text", "arguments": {"client": "$client", "id": "password", "text": password}},
                {"tool": "click", "arguments": {"client": "$client", "id": "register"}},
                {"tool": "wait_for", "arguments": {"client": "$client", "id": "status", "state": "text", "value": "online"}},
                {"tool": "wait_for", "arguments": {"client": "$client", "id": "chatList", "state": "item", "value": "#general"}},
                {"tool": "select", "arguments": {"client": "$client", "id": "chatList", "value": "#general"}},
                {"tool": "wait_for", "arguments": {"client": "$client", "id": "messageInput", "state": "visible"}},
            ],
        )
        assert res["completed"] == 12 and res["total"] == 12
        return res["client"]

    await call("diagnostics", session="foreign", failure="unknown_session")
    started = await call("start")
    await call("start", failure="already_started")
    session["session"] = started["session"]
    try:
        first = await register_manual("mcp-one", "one")
        second = await register_batch("mcp-two", "two")
        print("PASS initialize, annotations, resources, prompts, manual + batch registration", flush=True)

        message = 'Привет, мир! {"method":"stop"}'
        answer = "Ответ кнопкой"
        await call("inspect", "foreign", failure="unknown_client")
        await call("select", first, "chatList", index=999, failure="bad_index")
        await call("select", first, "chatList", value="#does-not-exist", failure="not_found")
        await call("type_text", first, "messageInput", text=message)
        await call("press_key", first, "messageInput", key="Enter")
        assert (await wait(second, "messages", "item", value=message))["items"] == [message]
        await call("type_text", second, "messageInput", text=answer)
        await call("click", second, "send")
        assert (await wait(first, "messages", "item", value=answer))["items"] == [message, answer]
        await call("assert_state", first, "messages", state="count", value="2")
        await call("assert_state", first, "messages", state="item_contains", value="кнопкой")
        await call("scroll", first, "messages", index=0)
        await call("press_key", first, "messageInput", key="Shift+Enter")
        await call("assert_state", first, "messageInput", state="text", value="\n")
        await call("type_text", first, "messageInput", text="")

        # Verify hidden (#back on wide window) and Boards navigation enabled (card 10.3)
        await call("click", first, "back", failure="hidden")
        await call("click", first, "navBoards")
        await wait(first, "boardsView", "visible")
        await call("click", first, "navChats")
        await wait(first, "chatList", "visible")
        await call("select", first, "chatList", value="#general")
        await wait(first, "messageInput", "visible")

        # Verify ListCell traversal fix: PeopleSheet -> roleOf-mcp-two ChoiceBox
        await call("click", first, "people")
        await wait(first, state="dialog", value="peopleSheet")
        await wait(first, "roleOf-mcp-two", "visible")
        await call("select", first, "roleOf-mcp-two", value="guest")
        await wait(second, "role", "contains", value="guest")
        await call("select", first, "roleOf-mcp-two", value="member")
        await wait(second, "role", "contains", value="member")
        await call("press_key", first, "closePeople", key="Escape")
        await wait(first, state="dialog", value="")
        print("PASS ListCell traversal (PeopleSheet roleOf-<user>) and RBAC live update", flush=True)

        # Settings, language switch by value, stale ref, Escape, timeout
        old = await wait(first, "settings")
        await call("click", first, "settings")
        assert (await call("inspect", first, "settingsSheet"))["dialog"] == "settingsSheet"
        await call("click", first, "newChat", failure="covered")
        await call("select", first, "language", value="ru")
        await wait(first, "status", "text", value="в сети")
        await call("click", first, "settings", ref=old["ref"], failure="stale")
        await call("click", first, "settings")
        await call("assert_state", first, "language", state="selected", value="ru")
        await call("press_key", first, "closeSettings", key="Escape")
        await wait(first, "settingsSheet", "absent")
        mismatch = await call("wait_for", first, "missing", state="visible", timeoutMs=75, failure="timeout")
        assert not mismatch["actual"]["present"] and mismatch["expected"]["id"] == "missing"

        # Responsive layout (420x520), bounds, itemDetails, and Monocle in-memory PNG snapshot
        resized = await call("resize_window", first, width=420, height=520)
        assert resized["narrow"] is True
        inspected = await call("inspect", first, includeBounds=True, includeItemDetails=True)
        assert inspected["narrow"] is True
        send_el = next(el for el in inspected["elements"] if el["id"] == "send")
        assert send_el["bounds"]["inViewport"] is True
        msgs_el = next(el for el in inspected["elements"] if el["id"] == "messages")
        assert len(msgs_el["itemDetails"]) == 2 and msgs_el["itemDetails"][0]["author"] == "mcp-one"

        snap_reply = await mcp.call_tool("snapshot", session | {"client": first})
        assert not snap_reply.isError and len(snap_reply.content) == 2
        assert snap_reply.content[1].type == "image" and snap_reply.content[1].mimeType == "image/png"
        png_bytes = base64.b64decode(snap_reply.content[1].data)
        assert png_bytes.startswith(b"\x89PNG\r\n\x1a\n")
        await call("resize_window", first, width=1020, height=700)
        print("PASS narrow layout, bounds, itemDetails and Monocle PNG snapshot", flush=True)

        # Pause & resume test server (offline banner + automatic reconnect)
        await call("stop_test_server")
        await wait(second, "status", "text", value="no connection", timeoutMs=15000)
        await wait(second, "banner", "visible")
        await call("start_test_server")
        for client, text in [(first, "в сети"), (second, "online")]:
            await wait(client, "status", "text", value=text, timeoutMs=30000)
            assert (await wait(client, "messages", "item", value=answer))["items"] == [message, answer]

        # Close and reopen client with saved profile (auto-login without password)
        await call("close_client", second)
        reopened = (await call("open_client", profile="two"))["client"]
        await wait(reopened, state="window", value="MainView")
        await wait(reopened, "status", "text", value="online", timeoutMs=15000)

        # Headless server_action: register bot, create board, column, card, move card, inspect client_state
        await call("server_action", action="register", actor="bot", username="mcp-bot", password=password)
        chats = (await call("server_action", action="chats", actor="bot"))["data"]["chats"]
        general_id = next(c["id"] for c in chats if c["kind"] == "general")
        await call("server_action", action="send_message", actor="bot", chatId=general_id, text="From headless bot")
        await wait(first, "messages", "item", value="From headless bot")

        group = (await call("server_action", action="create_group", actor="bot", title="Dev Team", members=["mcp-one"]))["data"]["chat"]
        board_patch = (await call("server_action", action="create_board", actor="bot", chatId=group["id"], title="Sprint 1"))["data"]["patch"]
        board_id = board_patch["boardId"]
        col_id = board_patch["columns"][0]["id"]
        done_col = (await call("server_action", action="create_column", actor="bot", boardId=board_id, title="Shipped", done=True))["data"]["patch"]["columns"][0]["id"]
        card_id = (await call("server_action", action="create_card", actor="bot", boardId=board_id, columnId=col_id, title="Verify MCP", assignee="mcp-bot"))["data"]["patch"]["cards"][0]["id"]
        await call("server_action", action="move_card", actor="bot", cardId=card_id, columnId=done_col)
        board = (await call("server_action", action="get_board", actor="bot", boardId=board_id))["data"]["board"]
        assert board["summary"]["doneCount"] == 1
        assigned = (await call("server_action", action="assigned_cards", actor="bot"))["data"]["cards"]
        assert any(c["card"]["id"] == card_id for c in assigned)

        state = (await call("client_state", first))["data"]
        assert state["username"] == "mcp-one" and state["connectionState"] == "ONLINE"
        assert any(b["id"] == board_id for b in state["boards"])

        # Restart test server & diagnostics with sanitized logs
        await call("restart_test_server")
        await wait(first, "status", "text", value="в сети", timeoutMs=30000)
        diag = await call("diagnostics", includeLogs=True, logLines=25)
        assert diag["running"] is True and diag["serverState"] == "running"
        assert "bot" in diag["actors"] and len(diag["clientSummaries"]) == 2
        assert len(diag["serverLogs"]) > 0
        assert all(password not in line for line in diag["serverLogs"])
        print("PASS pause/resume, profile reopen, headless boards, client_state and diagnostics", flush=True)
    finally:
        await call("stop")
        await call("stop")


async def interrupted(root, crash):
    """Use raw stdio for exact cancellation IDs and abrupt transport loss."""
    proc = await asyncio.create_subprocess_exec(
        "java", "-Djava.io.tmpdir=" + str(root), "@" + str(ARGS),
        stdin=asyncio.subprocess.PIPE, stdout=asyncio.subprocess.PIPE)
    seq = 0

    async def send(method, params, notification=False):
        nonlocal seq
        seq += 1
        request = dict(jsonrpc="2.0", method=method, params=params)
        if not notification:
            request["id"] = seq
        proc.stdin.write(json.dumps(request).encode() + b"\n")
        await proc.stdin.drain()

    async def read():
        reply = json.loads(await asyncio.wait_for(proc.stdout.readline(), 75))
        assert reply["id"] == seq
        return reply

    async def tool(name, **args):
        await send("tools/call", dict(name=name, arguments=args))
        reply = await read()
        assert not reply["result"]["isError"], name
        return reply["result"]["structuredContent"]

    async def begin():
        started = await tool("start")
        session = started["session"]
        client = (await tool("open_client", session=session))["client"]
        args = dict(session=session, client=client)
        assert (await tool("inspect", **args))["window"] == "ServerView"
        await send("tools/call", dict(name="wait_for", arguments=dict(**args, id="missing", state="present", timeoutMs=30000)))
        return int(started["address"].split(":")[1])

    async def cleaned(port):
        async with asyncio.timeout(25):
            while list(root.glob("joint-mcp-*")):
                await asyncio.sleep(.1)
            while True:
                try:
                    _, writer = await asyncio.open_connection("127.0.0.1", port)
                except ConnectionRefusedError:
                    break
                writer.close()
                await writer.wait_closed()
                await asyncio.sleep(.1)

    try:
        await send("initialize", dict(protocolVersion="2025-11-25", capabilities={}, clientInfo=dict(name="test", version="1")))
        assert "result" in await read()
        await send("notifications/initialized", {}, True)
        await send("tools/call", dict(name="start", arguments={"address": "192.0.2.1"}))
        assert (await read())["error"]["code"] == -32602
        port = await begin()
        if crash:
            proc.kill()
        else:
            await send("notifications/cancelled", {"requestId": seq}, True)
            await cleaned(port)
            print("PASS cancellation and database cleanup", flush=True)
            port = await begin()
            proc.stdin.close()
        await asyncio.wait_for(proc.wait(), 30)
        await cleaned(port)
        print("PASS", "forced exit" if crash else "fresh session and EOF", "port and directory released", flush=True)
    finally:
        if proc.returncode is None:
            proc.stdin.close()
            await asyncio.wait_for(proc.wait(), 30)


async def main():
    for key in ("DISPLAY", "WAYLAND_DISPLAY"):
        os.environ.pop(key, None)
    params = StdioServerParameters(command="java", args=["@" + str(ARGS)])
    async with stdio_client(params) as streams, ClientSession(*streams) as mcp:
        await exercise(mcp)
    with tempfile.TemporaryDirectory() as root:
        await interrupted(Path(root), False)
        await interrupted(Path(root), True)


if __name__ == "__main__":
    asyncio.run(main())
