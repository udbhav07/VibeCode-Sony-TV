# Run `make help`. TV_HOST and BRAVIA_PSK come from .env (copy .env.example); keep the TV's IP fixed,
# because the restore record is keyed by it.
-include .env
export TV_HOST BRAVIA_PSK GREETING_NAME
LIST ?= my-tv/debloat.txt
STOCK_LAUNCHER ?= com.google.android.tvlauncher
CYT = vendor/cleanyourtv
PY = $(CYT)/tools/venv/bin/python

.PHONY: help setup probe debloat apk launcher theme youtube restore adb-closed
help:
	@echo "make setup       one-time: Python envs"
	@echo "make probe       check the ADB connection to the TV"
	@echo "make debloat     switch off everything listed in $(LIST) (saves a restore record first)"
	@echo "make launcher    build the clean home screen in podman and make it the TV's Home"
	@echo "make theme       push my-tv/theme (dock apps, Live TV) to the home screen"
	@echo "make youtube     install/update SmartTube (YouTube without ads) for this TV's CPU"
	@echo "make restore     undo debloat and give Home back to Sony's launcher"
	@echo "make adb-closed  after switching USB debugging off, confirm port 5555 is closed"
	@echo "uv run bravia.py remote control through Sony's IP control (run it bare for the command list)"

setup:
	uv sync
	python3 -m venv $(CYT)/tools/venv && $(PY) -m pip install -q -r $(CYT)/tools/requirements.txt

probe:     ; $(PY) $(CYT)/tools/tv.py --probe
debloat:   ; $(CYT)/tools/disable.sh $(LIST)
# Builds the launcher APK in a container (no JDK/SDK here); tools/docker runs it with podman.
apk:
	podman image exists docker.io/library/eclipse-temurin:17-jdk || podman pull -q docker.io/library/eclipse-temurin:17-jdk
	# localhost/: podman otherwise asks which registry to pull the short name from; the image is only ever built here.
	IMAGE=localhost/cleanyourtv-android-build PATH="$(CURDIR)/tools:$$PATH" $(CYT)/tools/docker-build.sh
launcher: apk ; SKIP_BUILD=1 $(CYT)/launcher/build-and-install.sh
# Pushes a temp copy of my-tv/theme with GREETING_NAME from .env added, so the name stays out of git.
theme:
	@t=$$(mktemp -d) && cp -r my-tv/theme/. $$t && python3 tools/greeting.py $$t/config.json \
	  && $(CYT)/tools/theme.sh $$t; s=$$?; rm -rf $$t; exit $$s
youtube:   ; tools/smarttube.sh
# Back to stock: re-enables what debloat disabled and hands Home back to Sony's launcher.
restore:   ; $(CYT)/tools/restore.sh $(LIST) $(STOCK_LAUNCHER)
adb-closed: ; $(PY) $(CYT)/tools/adb-closed.py $(TV_HOST)
