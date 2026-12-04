#!/usr/bin/env python3
"""Call any pybravia BraviaClient method on the TV.

    uv run bravia.py                       list the methods
    uv run bravia.py <method> [args...]    call one; args are Python literals (0.2, True) or plain strings

Env: TV_HOST (the TV's IP), BRAVIA_PSK (TV: Network > IP control > Pre-Shared Key); read from .env if not exported.
Examples: get_system_info · get_app_list · volume_level 0.2 · send_command Netflix · set_active_app <uri> · turn_off
"""
import ast
import asyncio
import inspect
import json
import os
import sys

from pybravia import BraviaClient

METHODS = sorted(n for n, f in inspect.getmembers(BraviaClient, inspect.iscoroutinefunction) if not n.startswith("_"))


def parse(arg: str):
    try:
        return ast.literal_eval(arg)  # "0123" fails here and stays a string, so PINs keep their zeros
    except (ValueError, SyntaxError):
        return arg


async def call(method: str, args: list[str]):
    async with BraviaClient(os.environ["TV_HOST"]) as client:
        await client.connect(psk=os.environ["BRAVIA_PSK"])
        return await getattr(client, method)(*map(parse, args))


def load_env(path: str = os.path.join(os.path.dirname(os.path.abspath(__file__)), ".env")) -> None:
    """KEY=value lines from .env, the same file the Makefile includes; exported vars win."""
    if os.path.exists(path):
        for line in open(path):
            key, sep, value = line.strip().partition("=")
            if sep and not key.startswith("#"):
                os.environ.setdefault(key.strip(), value.strip().strip("\"'"))


def main(argv: list[str]) -> int:
    load_env()
    if not argv or argv[0] not in METHODS:
        print(__doc__ + "\nMethods: " + ", ".join(METHODS), file=sys.stderr)
        return 0 if not argv else 2
    for var in ("TV_HOST", "BRAVIA_PSK"):
        if not os.environ.get(var):
            print(f"set {var}", file=sys.stderr)
            return 2
    print(json.dumps(asyncio.run(call(argv[0], argv[1:])), indent=2, default=str))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
