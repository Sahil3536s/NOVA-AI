import comtypes
from comtypes import CLSCTX_ALL
from pycaw.pycaw import AudioUtilities, IAudioEndpointVolume

def execute(args: dict) -> dict:
    """Sets master volume level (0 to 100) using Windows Core Audio API (pycaw)."""
    vol_val = args.get("volume")

    if vol_val is None:
        return {"success": False, "error": "Missing required 'volume' parameter"}

    try:
        level = int(vol_val)
    except (ValueError, TypeError):
        return {"success": False, "error": "Volume level must be a valid integer between 0 and 100"}

    if level < 0 or level > 100:
        return {"success": False, "error": f"Volume level {level} is out of bounds. Must be between 0 and 100."}

    try:
        try:
            comtypes.CoInitialize()
        except Exception:
            pass

        scalar = max(0.0, min(1.0, level / 100.0))

        speakers = AudioUtilities.GetSpeakers()

        # pycaw 2025+ API check
        if hasattr(speakers, "EndpointVolume"):
            speakers.EndpointVolume.SetMasterVolumeLevelScalar(scalar, None)
        else:
            interface = speakers.Activate(IAudioEndpointVolume._iid_, CLSCTX_ALL, None)
            volume_ctrl = interface.QueryInterface(IAudioEndpointVolume)
            volume_ctrl.SetMasterVolumeLevelScalar(scalar, None)

        return {"success": True, "result": f"Master volume set to {level}%", "volume": level}
    except Exception as e:
        return {"success": False, "error": f"Failed to adjust volume: {str(e)}"}
    finally:
        try:
            comtypes.CoUninitialize()
        except Exception:
            pass
