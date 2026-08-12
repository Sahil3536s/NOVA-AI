"""
NOVA Windows Desktop Agent — Stage 1
Lightweight Python application connecting to NOVA Spring Boot Backend via WebSocket.

Stage 1 Responsibilities:
- Persistent WebSocket connection to ws://localhost:8080/ws/desktop
- Registration handshake (DESKTOP_REGISTER)
- Auto-reconnect on connection drop
- Responds to 'ping' with 'pong'
- Responds to 'get_device_info' with device metadata
- STRICT SECURITY: Rejects all unapproved command types. ZERO shell/arbitrary code execution.
"""

import asyncio
import json
import logging
import platform
import socket
import sys
import websockets

from tool_registry import ToolRegistry

# Configure clean logging
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(message)s",
    datefmt="%Y-%m-%d %H:%M:%S",
)
logger = logging.getLogger("NOVA-DesktopAgent")

BACKEND_WS_URL = "ws://localhost:8080/ws/desktop"
AGENT_VERSION = "1.0.0"


def get_device_name() -> str:
    """Returns hostname or friendly device name."""
    try:
        hostname = socket.gethostname()
        return hostname if hostname else "Windows Laptop"
    except Exception:
        return "Windows Laptop"


def get_operating_system() -> str:
    """Returns OS description."""
    try:
        os_name = platform.system()
        release = platform.release()
        return f"{os_name} {release}".strip()
    except Exception:
        return "Windows"


class DesktopAgent:

    def __init__(self, server_url: str):
        self.server_url = server_url
        self.device_name = get_device_name()
        self.os_info = get_operating_system()
        self.agent_version = AGENT_VERSION
        self.tool_registry = ToolRegistry()
        self.is_running = True

    async def connect_and_run(self):
        """Main connection and reconnect loop."""
        logger.info("Starting NOVA Windows Desktop Agent v%s (Stage 2)", self.agent_version)
        logger.info("Target Backend WebSocket: %s", self.server_url)
        logger.info("Device Name: %s | OS: %s", self.device_name, self.os_info)

        while self.is_running:
            try:
                logger.info("Connecting to NOVA backend at %s...", self.server_url)
                async with websockets.connect(self.server_url) as websocket:
                    logger.info("Connected to WebSocket server!")

                    # Step 1: Send registration handshake
                    await self._send_registration(websocket)

                    # Step 2: Main message listening loop
                    await self._listen_messages(websocket)

            except (websockets.exceptions.ConnectionClosedError, ConnectionRefusedError, OSError) as e:
                if not self.is_running:
                    break
                logger.warning("Connection failed or lost (%s). Reconnecting in 3 seconds...", type(e).__name__)
                await asyncio.sleep(3)
            except Exception as e:
                if not self.is_running:
                    break
                logger.error("Unexpected WebSocket error: %s. Retrying in 5s...", str(e))
                await asyncio.sleep(5)

    async def _send_registration(self, websocket):
        """Sends DESKTOP_REGISTER message to backend."""
        reg_payload = {
            "type": "DESKTOP_REGISTER",
            "deviceName": self.device_name,
            "operatingSystem": self.os_info,
            "agentVersion": self.agent_version,
        }
        logger.info("Sending DESKTOP_REGISTER handshake: %s", self.device_name)
        await websocket.send(json.dumps(reg_payload))

    async def _listen_messages(self, websocket):
        """Listens for incoming messages from Spring Boot backend."""
        async for raw_msg in websocket:
            try:
                data = json.loads(raw_msg)
                msg_type = data.get("type")

                if msg_type == "DESKTOP_REGISTER_RESULT":
                    success = data.get("success", False)
                    msg = data.get("message", "")
                    if success:
                        logger.info("✅ Registration successful: %s", msg)
                    else:
                        logger.warning("Registration rejected: %s", msg)

                elif msg_type == "COMMAND":
                    await self._handle_command(websocket, data)

                else:
                    logger.debug("Received message: %s", data)

            except json.JSONDecodeError:
                logger.warning("Received invalid non-JSON message from server")
            except Exception as e:
                logger.error("Error processing incoming message: %s", str(e))

    async def _handle_command(self, websocket, data: dict):
        """Handles incoming command requests safely via ToolRegistry."""
        cmd_id = data.get("id", "unknown-id")
        command = data.get("command", "")
        arguments = data.get("arguments", {})

        logger.info("Received command request [id=%s]: '%s' args=%s", cmd_id, command, arguments)

        exec_res = self.tool_registry.execute_command(command, arguments)

        response = {
            "id": cmd_id,
            "type": "COMMAND_RESULT",
            "success": exec_res.get("success", False),
        }
        if "result" in exec_res:
            response["result"] = exec_res["result"]
        if "error" in exec_res:
            response["error"] = exec_res["error"]
        if "volume" in exec_res:
            response["volume"] = exec_res["volume"]

        await websocket.send(json.dumps(response))


    def stop(self):
        """Clean shutdown handler."""
        logger.info("Shutting down desktop agent cleanly...")
        self.is_running = False


async def main():
    agent = DesktopAgent(BACKEND_WS_URL)
    try:
        await agent.connect_and_run()
    except (KeyboardInterrupt, asyncio.CancelledError):
        agent.stop()
        logger.info("NOVA Desktop Agent stopped by user.")


if __name__ == "__main__":
    try:
        asyncio.run(main())
    except KeyboardInterrupt:
        logger.info("NOVA Desktop Agent exited.")
        sys.exit(0)
