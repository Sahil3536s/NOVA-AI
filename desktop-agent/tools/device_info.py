import platform
import socket

def execute(args: dict) -> dict:
    """Returns safe, non-destructive device & OS information."""
    try:
        dev_name = socket.gethostname()
    except Exception:
        dev_name = "Windows Laptop"

    return {
        "success": True,
        "result": {
            "deviceName": dev_name,
            "operatingSystem": "Windows",
            "osVersion": platform.version(),
            "architecture": platform.architecture()[0],
            "agentVersion": "1.0.0"
        }
    }
