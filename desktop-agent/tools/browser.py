import webbrowser
from urllib.parse import urlparse

def execute(args: dict) -> dict:
    """Safely opens a website URL in the default web browser."""
    raw_url = str(args.get("url", "")).strip()

    if not raw_url:
        return {"success": False, "error": "Missing required 'url' parameter"}

    # Automatically prepend http:// if missing scheme
    if not raw_url.startswith("http://") and not raw_url.startswith("https://"):
        url_to_check = "https://" + raw_url
    else:
        url_to_check = raw_url

    parsed = urlparse(url_to_check)

    if parsed.scheme.lower() not in ("http", "https"):
        return {
            "success": False,
            "error": "Security rejection: Only http:// and https:// URL schemes are permitted."
        }

    try:
        webbrowser.open(url_to_check)
        return {"success": True, "result": f"Opened website: {url_to_check}"}
    except Exception as e:
        return {"success": False, "error": f"Failed to open website: {str(e)}"}
