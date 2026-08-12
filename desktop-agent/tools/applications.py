import os
import ctypes

# Canonical application key mappings
ALIASES = {
    "chrome": "chrome",
    "google chrome": "chrome",
    "edge": "edge",
    "microsoft edge": "edge",
    "msedge": "edge",
    "microsoft-edge": "edge",
    "notepad": "notepad",
    "text editor": "notepad",
    "calculator": "calculator",
    "calc": "calculator",
    "explorer": "explorer",
    "file explorer": "explorer",
    "windows explorer": "explorer",
}

# Candidate target binaries/protocols for each canonical application
APP_CANDIDATES = {
    "chrome": [
        r"C:\Program Files\Google\Chrome\Application\chrome.exe",
        r"C:\Program Files (x86)\Google\Chrome\Application\chrome.exe",
        "chrome.exe",
    ],
    "edge": [
        r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
        r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
        "microsoft-edge:",
        "msedge.exe",
    ],
    "notepad": [
        "notepad.exe",
    ],
    "calculator": [
        "calc.exe",
    ],
    "explorer": [
        "explorer.exe",
    ],
}

def execute(args: dict) -> dict:
    """Launches an application ONLY if it is in NOVA's explicit allowlist."""
    raw_key = str(args.get("application", "")).strip().lower()

    canonical_key = ALIASES.get(raw_key)
    if not canonical_key or canonical_key not in APP_CANDIDATES:
        return {
            "success": False,
            "error": f"Application '{raw_key}' is not in NOVA's approved desktop application allowlist. Allowed: chrome, edge, notepad, calculator, explorer."
        }

    candidates = APP_CANDIDATES[canonical_key]

    for target in candidates:
        try:
            # Protocol handler check (e.g. microsoft-edge:)
            if target.endswith(":"):
                os.startfile(target)
                return {"success": True, "result": f"Opened {canonical_key} via protocol {target}"}

            # File path check
            if os.path.exists(target):
                os.startfile(target)
                return {"success": True, "result": f"Opened {canonical_key} ({target})"}

            # Standard executable in PATH
            os.startfile(target)
            return {"success": True, "result": f"Opened {canonical_key} ({target})"}

        except Exception:
            # Fallback to Win32 ShellExecuteW
            res = ctypes.windll.shell32.ShellExecuteW(None, "open", target, None, None, 1)
            if res > 32:
                return {"success": True, "result": f"Opened {canonical_key} via ShellExecute"}

    return {"success": False, "error": f"Could not locate application binary for '{raw_key}'"}
