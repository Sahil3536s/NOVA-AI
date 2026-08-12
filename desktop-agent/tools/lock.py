import ctypes

def execute(args: dict) -> dict:
    """Locks the Windows workstation using Win32 LockWorkStation API."""
    try:
        result = ctypes.windll.user32.LockWorkStation()
        if result != 0:
            return {"success": True, "result": "Laptop locked"}
        else:
            return {"success": False, "error": "LockWorkStation API returned failure code 0"}
    except Exception as e:
        return {"success": False, "error": f"Failed to lock laptop: {str(e)}"}
