#!/usr/bin/env python3
"""Manage iOS Simulator listing, booting, building, installing, and launching."""

from __future__ import annotations

from dataclasses import dataclass
import json
import os
from pathlib import Path
import re
import subprocess
import sys

ROOT_DIR = Path.cwd()
IOS_DIR = os.environ.get("IOS_DIR") or "apps/ios"
IOS_PROJECT = os.environ.get("IOS_PROJECT") or f"{IOS_DIR}/BitOS.xcodeproj"
IOS_SCHEME = os.environ.get("IOS_SCHEME") or "BitOS"
IOS_APP_ID = os.environ.get("IOS_APP_ID") or "space.bitos.app"
IOS_DERIVED_DATA = Path(
    os.environ.get("IOS_DERIVED_DATA") or (ROOT_DIR / "build" / "ios-derived-data")
).resolve()
IOS_APP_PATH = Path(
    os.environ.get("IOS_APP_PATH")
    or (IOS_DERIVED_DATA / "Build" / "Products" / "Debug-iphonesimulator" / f"{IOS_SCHEME}.app")
).resolve()
REQUESTED_SIMULATOR = (os.environ.get("IOS_SIMULATOR") or "").strip()


@dataclass(frozen=True)
class Simulator:
    name: str
    udid: str
    state: str
    runtime: str
    runtime_id: str
    last_used_at: str


def format_runtime(runtime_id: str) -> str:
    match = re.search(r"iOS-(\d+)-(\d+)", runtime_id)
    if match:
        return f"iOS {match.group(1)}.{match.group(2)}"
    cleaned = re.sub(r"^com\.apple\.CoreSimulator\.SimRuntime\.", "", runtime_id)
    return cleaned.replace("-", " ")


def list_available_simulators() -> list[Simulator]:
    try:
        raw = subprocess.check_output(
            ["xcrun", "simctl", "list", "devices", "available", "--json"],
            text=True,
        )
    except (OSError, subprocess.CalledProcessError) as exc:
        print(f"Error: failed to list iOS simulators: {exc}", file=sys.stderr)
        sys.exit(1)

    parsed = json.loads(raw)
    devices_by_runtime = parsed.get("devices") or {}
    simulators: list[Simulator] = []

    for runtime_id, devices in devices_by_runtime.items():
        if "SimRuntime.iOS-" not in runtime_id:
            continue
        for device in devices:
            if not device.get("isAvailable"):
                continue
            simulators.append(
                Simulator(
                    name=device["name"],
                    udid=device["udid"],
                    state=device.get("state") or "Shutdown",
                    runtime=format_runtime(runtime_id),
                    runtime_id=runtime_id,
                    last_used_at=device.get("lastUsedAt") or "",
                )
            )

    simulators.sort(key=lambda s: s.name.lower())
    simulators.sort(key=lambda s: s.last_used_at, reverse=True)
    simulators.sort(key=lambda s: 0 if s.state == "Booted" else 1)
    return simulators


def print_simulators(simulators: list[Simulator]) -> None:
    if not simulators:
        print("  No available iOS simulators found.")
        return
    for idx, sim in enumerate(simulators, start=1):
        print(f"  {idx}) {sim.name} ({sim.runtime}) [{sim.state}] — {sim.udid}")


def resolve_simulator(simulators: list[Simulator]) -> Simulator:
    if not simulators:
        print(
            "Error: No available iOS simulators found. Install an iOS Simulator runtime in Xcode.",
            file=sys.stderr,
        )
        sys.exit(1)

    if REQUESTED_SIMULATOR:
        req_lower = REQUESTED_SIMULATOR.lower()
        for sim in simulators:
            if sim.udid.lower() == req_lower:
                return sim

        by_name = [sim for sim in simulators if sim.name.lower() == req_lower]
        if len(by_name) == 1:
            return by_name[0]
        if len(by_name) > 1:
            print(
                f'Multiple simulators match "{REQUESTED_SIMULATOR}". '
                "Specify a UDID via IOS_SIMULATOR=<udid>:",
                file=sys.stderr,
            )
            print_simulators(by_name)
            sys.exit(1)

        print(
            f'Error: iOS simulator "{REQUESTED_SIMULATOR}" not found. Available simulators:',
            file=sys.stderr,
        )
        print_simulators(simulators)
        sys.exit(1)

    if len(simulators) == 1:
        only = simulators[0]
        print(f"==> Using iOS simulator: {only.name} ({only.runtime}) [{only.udid}]")
        return only

    print("Available iOS simulators:")
    print_simulators(simulators)

    if not sys.stdin.isatty():
        print(
            '\nMultiple iOS simulators available. Re-run with IOS_SIMULATOR="<name or udid>".',
            file=sys.stderr,
        )
        sys.exit(1)

    while True:
        try:
            answer = input(
                f"\nSelect iOS simulator [1-{len(simulators)}] (default 1): "
            ).strip()
        except (EOFError, KeyboardInterrupt):
            print("", file=sys.stderr)
            sys.exit(130)

        if answer == "":
            return simulators[0]

        if answer.isdigit():
            index = int(answer)
            if 1 <= index <= len(simulators):
                return simulators[index - 1]

        print(f"Please enter a number between 1 and {len(simulators)}.")


def run_command(cmd: list[str], cwd: Path | None = None) -> None:
    try:
        result = subprocess.run(cmd, cwd=cwd)
    except OSError as exc:
        print(f"Failed to run {cmd[0]}: {exc}", file=sys.stderr)
        sys.exit(1)
    if result.returncode != 0:
        sys.exit(result.returncode)


def prepare_core() -> None:
    xcframework = ROOT_DIR / "build" / "BusinessCore.xcframework"
    if xcframework.exists():
        return
    print("==> Building BusinessCore.xcframework (first build)")
    run_command(["./scripts/ios-build.sh"], cwd=ROOT_DIR)


def build_app(sim: Simulator) -> None:
    prepare_core()
    run_command(
        [
            "xcodebuild",
            "-project",
            IOS_PROJECT,
            "-scheme",
            IOS_SCHEME,
            "-configuration",
            "Debug",
            "-sdk",
            "iphonesimulator",
            "-destination",
            f"platform=iOS Simulator,id={sim.udid}",
            "-derivedDataPath",
            str(IOS_DERIVED_DATA),
            "CODE_SIGN_IDENTITY=-",
            "CODE_SIGNING_REQUIRED=NO",
            "build",
        ]
    )


def boot_simulator(sim: Simulator) -> None:
    subprocess.run(
        ["xcrun", "simctl", "boot", sim.udid],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
    )
    try:
        dev_dir = subprocess.check_output(["xcode-select", "-p"], text=True).strip()
        sim_app = Path(dev_dir) / "Applications" / "Simulator.app"
        if sim_app.exists():
            subprocess.run(
                ["open", "-a", str(sim_app)],
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
            )
    except (OSError, subprocess.CalledProcessError):
        pass
    run_command(["xcrun", "simctl", "bootstatus", sim.udid, "-b"])


def install_app(sim: Simulator) -> None:
    run_command(["xcrun", "simctl", "install", sim.udid, str(IOS_APP_PATH)])


def launch_app(sim: Simulator) -> None:
    subprocess.run(
        ["xcrun", "simctl", "terminate", sim.udid, IOS_APP_ID],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
    )
    run_command(["xcrun", "simctl", "launch", sim.udid, IOS_APP_ID])


def main() -> None:
    action = sys.argv[1] if len(sys.argv) > 1 else "list"
    simulators = list_available_simulators()

    if action == "list":
        print_simulators(simulators)
        return

    sim = resolve_simulator(simulators)
    print(f"==> Target iOS simulator: {sim.name} ({sim.runtime}) [{sim.udid}]")

    if action == "build":
        build_app(sim)
    elif action == "boot":
        boot_simulator(sim)
    elif action == "install":
        build_app(sim)
        boot_simulator(sim)
        install_app(sim)
    elif action == "run":
        build_app(sim)
        boot_simulator(sim)
        install_app(sim)
        launch_app(sim)
    else:
        print(
            f"Unknown action: {action}. Expected one of: list, build, boot, install, run.",
            file=sys.stderr,
        )
        sys.exit(1)


if __name__ == "__main__":
    main()
