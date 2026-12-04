"""Set greeting_name in a theme config.json from $GREETING_NAME (Home then shows GOOD EVENING, <NAME>)."""
import json
import os
import sys

path = sys.argv[1]
with open(path) as f:
    config = json.load(f)
name = os.environ.get("GREETING_NAME", "").strip().strip("\"'")
if name:
    config["greeting_name"] = name
with open(path, "w") as f:
    json.dump(config, f, indent=2, ensure_ascii=False)
