import logging
from tools import device_info, system_stats, applications, browser, media, volume, lock

logger = logging.getLogger("NOVA-DesktopAgent")

class ToolRegistry:
    """Registry mapping safe allowed command names to tool execution functions."""

    def __init__(self):
        self._handlers = {
            "ping": self._ping_handler,
            "get_device_info": device_info.execute,
            "get_system_stats": system_stats.execute,
            "open_application": applications.execute,
            "open_website": browser.execute,
            "media_play_pause": media.execute,
            "set_volume": volume.execute,
            "lock_laptop": lock.execute,
        }

    def _ping_handler(self, args: dict) -> dict:
        return {"success": True, "result": "pong"}

    def execute_command(self, command_name: str, arguments: dict) -> dict:
        """Executes a command ONLY if it is in the registered allowlist."""
        if not command_name or command_name not in self._handlers:
            logger.warning("Security Rejection: Command '%s' is not in approved tool registry", command_name)
            return {
                "success": False,
                "error": f"Command '{command_name}' is not supported or allowed on Desktop Agent."
            }

        handler = self._handlers[command_name]
        logger.info("Executing safe tool '%s' with arguments: %s", command_name, arguments)
        try:
            return handler(arguments or {})
        except Exception as e:
            logger.error("Error executing tool '%s': %s", command_name, str(e))
            return {"success": False, "error": f"Tool execution failed: {str(e)}"}
