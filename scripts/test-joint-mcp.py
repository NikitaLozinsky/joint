"""End-to-end MCP acceptance after :client-desktop:prepareMcp. Requires the Python MCP client SDK."""
import asyncio
import json
import os
from pathlib import Path
import secrets
import tempfile

from mcp import ClientSession, StdioServerParameters
from mcp.client.stdio import stdio_client

ARGS = Path(__file__).resolve().parents[1] / "client-desktop/build/joint-mcp.args"
TOOLS = set("start open_client stop inspect click type_text press_key select scroll wait_for assert_state restart_test_server diagnostics".split())


async def exercise(mcp):
    await mcp.initialize()
    assert {t.name for t in (await mcp.list_tools()).tools} == TOOLS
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

    async def wait(client, element, state="visible", **args):
        return (await call("wait_for", client, element, state=state, **args))["actual"]

    async def register(username):
        client = (await call("open_client"))["client"]
        await call("type_text", client, "address", text="192.0.2.1", failure="locked_address")
        await call("click", client, "connectSelected", failure="disabled")
        await call("click", client, "connectManual")
        await wait(client, "username")
        await call("type_text", client, "username", text=username)
        await call("press_key", client, "username", key="Tab")
        await wait(client, "password", "focused")
        await call("type_text", client, "password", text=password)
        assert "text" not in (await call("inspect", client, "password"))["elements"][0]
        await call("assert_state", client, "password", state="text", value=password, failure="protected")
        await call("click", client, "register")
        await wait(client, "status", "text", value="online")
        await wait(client, "chatList", "item", value="#general")
        await call("select", client, "chatList", index=0)
        await wait(client, "messageInput")
        return client

    await call("diagnostics", session="foreign", failure="unknown_session")
    started = await call("start")
    await call("start", failure="already_started")
    session["session"] = started["session"]
    try:
        first, second = await register("mcp-one"), await register("mcp-two")
        print("PASS initialize, tools/list, two registrations and isolated clients", flush=True)
        message = 'Привет, мир! {"method":"stop"}'
        answer = "Ответ кнопкой"
        await call("inspect", "foreign", failure="unknown_client")
        await call("select", first, "chatList", index=999, failure="bad_index")
        await call("type_text", first, "messageInput", text=message)
        await call("press_key", first, "messageInput", key="Enter")
        assert (await wait(second, "messages", "item", value=message))["items"] == [message]
        await call("type_text", second, "messageInput", text=answer)
        await call("click", second, "send")
        assert (await wait(first, "messages", "item", value=answer))["items"] == [message, answer]
        await call("scroll", first, "messages", index=0)
        await call("press_key", first, "messageInput", key="Shift+Enter")
        await call("assert_state", first, "messageInput", state="text", value="\n")
        await call("type_text", first, "messageInput", text="")
        old = await wait(first, "settings")
        await call("click", first, "navBoards", failure="hidden")
        await call("click", first, "settings")
        assert (await call("inspect", first, "settingsSheet"))["dialog"] == "settingsSheet"
        await call("click", first, "newChat", failure="covered")
        await call("select", first, "language", index=2)
        await wait(first, "status", "text", value="в сети")
        await call("click", first, "settings", ref=old["ref"], failure="stale")
        await call("click", first, "settings")
        await call("assert_state", first, "language", state="selected", value="ru")
        await call("press_key", first, "closeSettings", key="Escape")
        await wait(first, "settingsSheet", "absent")
        mismatch = await call("wait_for", first, "missing", state="visible", timeoutMs=75, failure="timeout")
        assert not mismatch["actual"]["present"] and mismatch["expected"]["id"] == "missing"
        print("PASS UTF-8, Enter, button, scroll, RU, Escape, refusals and timeout", flush=True)
        await call("restart_test_server")
        for client, text in [(first, "в сети"), (second, "online")]:
            await wait(client, "status", "text", value=text, timeoutMs=30000)
            assert (await wait(client, "messages", "item", value=answer))["items"] == [message, answer]
        assert (await call("diagnostics"))["running"]
        print("PASS restart, reconnect and exactly-once history", flush=True)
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
