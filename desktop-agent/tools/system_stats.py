import psutil

def execute(args: dict) -> dict:
    """Returns safe CPU usage and memory metrics."""
    try:
        cpu_pct = psutil.cpu_percent(interval=0.2)
        mem = psutil.virtual_memory()

        return {
            "success": True,
            "result": {
                "cpuUsage": cpu_pct,
                "memoryUsage": mem.percent,
                "memoryTotal": round(mem.total / (1024 ** 3), 2),  # in GB
                "memoryAvailable": round(mem.available / (1024 ** 3), 2)  # in GB
            }
        }
    except Exception as e:
        return {"success": False, "error": f"Failed to read system stats: {str(e)}"}
