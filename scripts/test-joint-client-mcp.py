"""End-to-end MCP acceptance for joint-client (direct Joint usage) after :client-desktop:prepareClientMcp."""
import asyncio
import json
import os
from pathlib import Path
import secrets
import socket
import subprocess
import tempfile
import urllib.request

from mcp import ClientSession, StdioServerParameters
from mcp.client.stdio import stdio_client

ROOT = Path(__file__).resolve().parents[1]
CLIENT_ARGS = ROOT / "client-desktop/build/joint-client-mcp.args"
SERVER_JAR = ROOT / "server/build/libs/joint-server.jar"
TOOLS = set(
    "list_profiles probe_server trust_server connect disconnect status list_users set_user_role "
    "list_chats get_messages send_message mark_read wait_events open_direct_chat create_group "
    "add_group_member list_boards get_board my_cards manage_board manage_column manage_card".split()
)


def free_port():
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


def find_server_jar():
    assert SERVER_JAR.is_file(), "Server bootJar not found. Run ./gradlew :server:bootJar :client-desktop:prepareClientMcp"
    return SERVER_JAR


async def start_temp_server(data_dir, port):
    jar = find_server_jar()
    proc = await asyncio.create_subprocess_exec(
        "java", "-Xmx256m", "-XX:+UseSerialGC", "-jar", str(jar),
        "--server.address=127.0.0.1",
        f"--server.port={port}",
        f"--joint.data-dir={data_dir}",
        "--joint.tls.enabled=false",
        "--joint.mdns-enabled=false",
        "--joint.beacon.enabled=false",
        stdout=asyncio.subprocess.PIPE,
        stderr=asyncio.subprocess.STDOUT,
    )
    async with asyncio.timeout(45):
        while True:
            line = (await proc.stdout.readline()).decode("utf-8", errors="replace")
            if not line:
                raise RuntimeError("Temp Joint server exited before startup")
            if "Started JointServerApplication" in line:
                return proc


async def exercise(address, config_a, config_b):
    password = secrets.token_urlsafe(20)
    env_a = dict(os.environ, JOINT_CONFIG_DIR=str(config_a))
    env_b = dict(os.environ, JOINT_CONFIG_DIR=str(config_b))
    params_a = StdioServerParameters(command="java", args=["@" + str(CLIENT_ARGS)], env=env_a)
    params_b = StdioServerParameters(command="java", args=["@" + str(CLIENT_ARGS)], env=env_b)

    async with stdio_client(params_a) as sa, ClientSession(*sa) as alice, \
               stdio_client(params_b) as sb, ClientSession(*sb) as bob:
        init = await alice.initialize()
        await bob.initialize()
        assert init.instructions and "joint-client" in init.instructions
        tools = (await alice.list_tools()).tools
        assert {t.name for t in tools} == TOOLS
        assert all(t.annotations is not None for t in tools)
        resources = (await alice.list_resources()).resources
        assert {str(r.uri) for r in resources} == {
            "joint://status", "joint://chats", "joint://boards", "joint://cards/assigned"
        }
        prompts = (await alice.list_prompts()).prompts
        assert {p.name for p in prompts} == {"unread-digest", "my-tasks", "triage-board"}

        async def call(mcp, name, *, failure=None, **args):
            reply = await mcp.call_tool(name, args)
            assert password not in str(reply)
            assert "token" not in str(reply).lower() or '"token"' not in str(reply).lower()
            data = reply.structuredContent
            assert data and data == json.loads(reply.content[0].text)
            assert reply.isError == (failure is not None) and data.get("error") == failure, (name, data)
            return data

        # Clean profile store & not_connected guard
        assert (await call(alice, "list_profiles"))["data"]["profiles"] == []
        await call(alice, "list_chats", failure="not_connected")

        # Anonymous probe
        probed = (await call(alice, "probe_server", address=address))["data"]
        assert probed["reachable"] is True and probed["decision"] == "CONFIRM_HTTP"
        assert "boards" in probed["server"]["features"]

        # Register alice (remember=True) and bob (remember=False)
        st_a = (await call(alice, "connect", address=address, username="alice", password=password, register=True, remember=True))["data"]
        assert st_a["connected"] is True and st_a["role"] == "owner"
        st_b = (await call(bob, "connect", address=address, username="bob", password=password, register=True, remember=False))["data"]
        assert st_b["connected"] is True and st_b["role"] == "member"

        # Verify saved profile reconnect without password
        profiles = (await call(alice, "list_profiles"))["data"]["profiles"]
        assert len(profiles) == 1 and profiles[0]["username"] == "alice" and profiles[0]["usable"] is True
        await call(alice, "disconnect")
        st_a2 = (await call(alice, "connect", username="alice"))["data"]
        assert st_a2["connected"] is True and st_a2["username"] == "alice"
        print("PASS probe, register, saved-profile reconnect and secret protection", flush=True)

        # Users and role management
        users = (await call(alice, "list_users"))["data"]["users"]
        assert any(u["username"] == "bob" and u["role"] == "member" for u in users)
        await call(alice, "set_user_role", username="bob", role="guest")
        chats_b = (await call(bob, "list_chats"))["data"]["chats"]
        general_id = next(c["id"] for c in chats_b if c["kind"] == "general")
        await call(bob, "send_message", chatId=general_id, text="blocked", failure="forbidden")
        await call(alice, "set_user_role", username="bob", role="member")

        # Live messaging + wait_events + mark_read + direct + group
        seq_before = (await call(alice, "status"))["data"]["lastEventSeq"]
        sent = (await call(bob, "send_message", chatId=general_id, text="Привет из joint-client MCP"))["data"]["message"]
        assert sent["delivery"] == "DELIVERED"
        events = (await call(alice, "wait_events", sinceSeq=seq_before, timeoutMs=10000))["data"]["events"]
        assert any(ev["type"] == "message" and ev.get("chatId") == general_id for ev in events)
        history = (await call(alice, "get_messages", chatId=general_id, limit=10))["data"]["messages"]
        assert any(m["text"] == "Привет из joint-client MCP" for m in history)
        await call(alice, "mark_read", chatId=general_id)

        dm = (await call(alice, "open_direct_chat", username="bob"))["data"]["chat"]
        assert dm["kind"] == "direct"
        grp = (await call(alice, "create_group", title="MCP Squad", members=[]))["data"]["chat"]
        await call(alice, "add_group_member", chatId=grp["id"], username="bob")
        print("PASS users, roles, live messaging, wait_events, direct and group chats", flush=True)

        # Full Kanban board lifecycle
        created = (await call(alice, "manage_board", action="create", chatId=grp["id"], title="Release Board"))["data"]["patch"]
        board_id = created["boardId"]
        col_todo = created["columns"][0]["id"]
        await call(alice, "manage_board", action="update", boardId=board_id, title="Release Board v2")
        col_qa = (await call(alice, "manage_column", action="create", boardId=board_id, title="QA", done=False))["data"]["patch"]["columns"][0]["id"]
        await call(alice, "manage_column", action="update", columnId=col_qa, title="QA Review", done=True)
        await call(alice, "manage_column", action="move", columnId=col_qa, beforeColumnId=col_todo)

        card1 = (await call(alice, "manage_card", action="create", boardId=board_id, columnId=col_todo, title="Ship MCP", description="End-to-end test", assignee="bob"))["data"]["patch"]["cards"][0]["id"]
        await call(alice, "manage_card", action="update", cardId=card1, title="Ship Joint MCP", assignee="alice")
        await call(alice, "manage_card", action="move", cardId=card1, columnId=col_qa)

        boards = (await call(alice, "list_boards", chatId=grp["id"]))["data"]["boards"]
        assert len(boards) == 1 and boards[0]["title"] == "Release Board v2" and boards[0]["doneCount"] == 1
        full = (await call(alice, "get_board", boardId=board_id))["data"]["board"]
        assert full["columns"][0]["id"] == col_qa and full["columns"][0]["cards"][0]["id"] == card1
        mine = (await call(alice, "my_cards"))["data"]["cards"]
        assert any(c["card"]["id"] == card1 and c["done"] is True for c in mine)

        # Resources read while connected
        res_status = json.loads((await alice.read_resource("joint://status")).contents[0].text)
        res_chats = json.loads((await alice.read_resource("joint://chats")).contents[0].text)
        res_boards = json.loads((await alice.read_resource("joint://boards")).contents[0].text)
        res_cards = json.loads((await alice.read_resource("joint://cards/assigned")).contents[0].text)
        assert res_status["connected"] is True and len(res_chats["chats"]) >= 3
        assert len(res_boards["boards"]) >= 1 and len(res_cards["cards"]) >= 1

        # Cleanup board objects
        await call(alice, "manage_card", action="delete", cardId=card1)
        await call(alice, "manage_column", action="delete", columnId=col_qa)
        await call(alice, "manage_board", action="delete", boardId=board_id)
        await call(alice, "disconnect")
        await call(bob, "disconnect")
        print("PASS Kanban boards, columns, cards, resources and clean disconnect", flush=True)


async def main():
    with tempfile.TemporaryDirectory(prefix="joint-client-mcp-test-") as root:
        root_path = Path(root)
        data_dir = root_path / "server-data"
        config_a = root_path / "cfg-a"
        config_b = root_path / "cfg-b"
        data_dir.mkdir()
        port = free_port()
        server = await start_temp_server(data_dir, port)
        try:
            await exercise(f"127.0.0.1:{port}", config_a, config_b)
        finally:
            server.terminate()
            try:
                await asyncio.wait_for(server.wait(), 15)
            except asyncio.TimeoutError:
                server.kill()
                await server.wait()


if __name__ == "__main__":
    asyncio.run(main())
