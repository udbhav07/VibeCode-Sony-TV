# Vibe coding my Sony Bravia

This repo is how I cleaned up and took control of my Sony BRAVIA X9000H.
It puts two open-source projects together:

| Project | What it does here | How it reaches the TV |
|---|---|---|
| [cleanyourtv](https://github.com/Gathin23/cleanyourtv) | Switches off ads, tracking and preloaded junk, then replaces the home screen with a clean launcher | ADB over Wi-Fi |
| [pybravia](https://github.com/Drafteed/pybravia) | Power, volume, inputs, apps, picture settings and remote buttons from your computer | Sony's IP control (REST and IRCC) |

Both are copied into `vendor/` and committed here, with my own changes to the launcher's dock (see below). Everything specific to my TV is in `my-tv/`.

Nothing here roots the TV or uninstalls system apps. Packages are disabled, the original state is recorded first, and `make restore` puts it all back.

On my set, the debloat switched off 25 packages, the new home screen replaced Sony's launcher, and the remote, apps and HDMI inputs kept working.

## What you need on your computer

You do not need the `adb` binary. cleanyourtv ships a pure Python ADB client.

The first launcher build downloads about 1.5 GB (a JDK 17 image plus Android SDK 34). Later builds reuse it.

## Get the repo

```sh
git clone https://github.com/<you>/VibeCode-sony-tv.git
cd VibeCode-sony-tv
make setup
cp .env.example .env
```

Open `.env` and fill in two values once you've done the TV steps below:

```sh
TV_HOST=192.168.1.50      # your TV's IP address
BRAVIA_PSK=1234           # the Pre-Shared Key you set on the TV
```

`.env` is in `.gitignore`, so your IP and key stay on your machine. `make` and `bravia.py` both read it.

## Set up the TV

Use the remote. Sony renames menus between firmware versions, so if a name doesn't match, look for the one in brackets.

### 1. Turn on developer options and ADB

1. Open Settings, then System, then About.
2. Scroll down to **Android TV OS build** and press OK on it seven times. The TV says "You are now a developer".
3. Go back to Settings, then System, and open **Developer options** (on some firmware it sits under Device Preferences).
4. Turn on **USB debugging** (sometimes called ADB debugging). You don't need a cable: once it's on, the TV accepts ADB over your network on port 5555. If you also see **Network debugging**, turn that on too.
5. The first time your computer connects, the TV asks "Allow USB debugging?". Tick "Always allow from this computer" and press OK.

### 2. Turn on Sony IP control

This is what `bravia.py` uses. It keeps working after you switch ADB off again.

1. Open Settings, then **Network & Internet**.
2. Set **Remote start** to "On (Powered on by apps)". "On (Networked standby)" also works. Both keep the network alive in standby so the TV can be woken up. Off means `bravia.py turn_on` can't wake it.
3. Open **Home network setup**, then **IP control**.
4. Set **Authentication** to "Normal and Pre-Shared Key".
5. Open **Pre-Shared Key** and type a short key, 4 to 16 characters. This is `BRAVIA_PSK` in your `.env`.
6. If you see **Remote device settings**, turn on **Control remotely**.

### 3. Find the TV's IP address

Settings, then Network & Internet, then your Wi-Fi network. The IP address is listed there. Put it in `.env` as `TV_HOST`.

## Give the TV a fixed IP in your router

Do this before you debloat. The restore record is saved under the TV's IP address, so if the router hands the TV a new address later, `make restore` won't find it. A fixed IP also means you never have to edit `.env` again.

Routers call this a DHCP reservation, a static lease or address reservation. The steps are the same everywhere:

1. Open the router's admin page in a browser. It's usually the gateway address: `http://192.168.1.1`, `http://192.168.0.1`, or `http://192.168.29.1` on JioFiber. The address and the login are normally printed on a sticker on the router.
2. Find the list of connected devices. The TV usually shows up as `BRAVIA` or by its IP. Note its MAC address. The TV also shows it under Settings, then System, then About, then Status.
3. Find the reservation page. Look under LAN, DHCP, or Network. On JioFiber it's usually Network, then LAN, then the static IP lease list. Menu names vary by router model.
4. Add an entry with the TV's MAC address and the IP it has now, then save. Some routers need a reboot to apply it.
5. Restart the TV and check in its network settings that it still has the same IP.

## Decide what to switch off: my-tv/debloat.txt

`my-tv/debloat.txt` is the list of packages `make debloat` will disable. It started as cleanyourtv's tested list for the BRAVIA VH1 platform (`examples/sony-bravia-4k-vh1`). That list has been used on EU, UK and US units of this TV for weeks.

How the file works:

- One package name per line. Every line that isn't a comment gets disabled.
- Anything after `#` is a comment. To keep a package, put `#` in front of it.
- Lines starting `# KEPT:` are packages the original author chose to keep. Leave them alone unless you know you don't need them.
- A package that isn't on your TV is harmless. The TV just reports it as unknown and moves on.

What the active lines switch off:

| Group | Examples | What you'll notice |
|---|---|---|
| Tracking | Samba TV (`tv.samba.ssm`, which fingerprints what's on screen), Sony IDD and DA agents, bug report and feedback services | Nothing, apart from less data leaving the TV |
| Ads and promos | Sony promos, Sony Select, Sony tab, auto-installed partner apps, Google TV recommendations | No sponsored rows, no surprise app installs |
| Shop and hotel modes | demo support, hotel mode, RS-232C | Nothing; these are for showrooms and hotels |
| Extras | Living Fit, OSAT music, gesture app, accessibility tutorial, print spooler | Nothing for most people |
| Optional | Backdrop (the photo screensaver), TalkBack (screen reader), Play Games | Comment these out if you use them |

What the list leaves on, and why it matters:

- Remote start and IP control (`com.sony.dtv.seeds.iot.remotestart`, `com.sony.dtv.b2b.ipcontrolsettings`), which `bravia.py` needs.
- Chromecast built-in, firmware updates, Google Assistant and Netflix.
- Sony's TV input services, the tuner app (`com.sony.dtv.tvx`), Bravia Sync and everything `com.mediatek.*`. These drive HDMI, the tuner and the remote.

Before you run it, read through the file and comment out anything you use. To see what's actually installed on your TV:

```sh
vendor/cleanyourtv/tools/venv/bin/python vendor/cleanyourtv/tools/tv.py 'pm list packages -e --user 0'
```

The commented blocks at the bottom (Sony IoT, B2B Node.js stack, DLNA) were tested on a US unit. They stay off unless you uncomment them.

## Run it

Check that ADB works first. This changes nothing on the TV:

```sh
make probe
```

You should see `BRAVIA VH1`, Android 12 and your firmware build. If it hangs for two minutes, the TV is waiting for you to accept "Allow USB debugging?" (see troubleshooting).

Then, in this order:

```sh
make debloat     # records the TV's current state, then disables the list
make launcher    # builds the clean home screen in podman and makes it Home
make theme       # pushes my-tv/theme: dock apps and the Live TV input
```

Restart the TV after `make debloat` and check that Home, your apps, HDMI inputs, casting and the remote's buttons still work. Most of what debloat switches off runs in the background, so the home screen looks the same until you run `make launcher`.

`make launcher` only disables Sony's launcher after the new one is installed and the TV confirms it as Home. If anything fails before that, Sony's launcher stays as it was.

### The dock: my-tv/theme/config.json

```json
{
  "dock_apps": ["org.smarttube.stable", "in.startv.hotstar", "com.netflix.ninja", "..."],
  "hidden_apps": ["com.sony.dtv.tvx"],
  "live_tv_package": "com.sony.dtv.tvx"
}
```

`dock_apps` is the row along the bottom, in order. Apps that aren't installed are skipped. `com.sony.dtv.tvx` is Sony's tuner app; it's hidden from the grid and offered in the Inputs menu instead. Edit the file and run `make theme` again. Every key is documented in `vendor/cleanyourtv/themes/README.md`.

### If the TV is short on storage

This TV has only 4 GB for apps, and mine was 96% full. Android refuses to install anything when it's that tight, which is what stopped my first `make launcher`. Two things helped:

```sh
TV="vendor/cleanyourtv/tools/venv/bin/python vendor/cleanyourtv/tools/tv.py"
$TV 'df -h /data'                         # how full it is
$TV 'pm trim-caches 999G'                 # clears app caches; apps rebuild them
$TV 'pm uninstall com.example.unused'     # only for apps you installed from Play Store
```

Uninstall only apps you installed yourself (`pm list packages -3` lists them). You can reinstall those from the Play Store. System apps should only ever be disabled.

## YouTube without ads: SmartTube

[SmartTube](https://github.com/yuliskov/SmartTube) is an open-source YouTube app for Android TV with no ads. It also skips sponsor segments (SponsorBlock). It isn't on the Play Store, so install it from here:

```sh
make youtube
```

This asks the TV what CPU it has, downloads the matching APK from SmartTube's latest stable release on GitHub (`armeabi-v7a` for this TV), and installs it. It needs ADB on and about 30 MB free. Run the same command later to update, or use the updater inside the app.

On the TV:

1. Open SmartTube. My dock has it first, in place of YouTube (`org.smarttube.stable` in `my-tv/theme/config.json`).
2. Sign in: Settings, then Accounts, then Add account. It shows a code; enter it at youtube.com/activate on your phone.
3. Optional: Settings, then SponsorBlock, to pick which segments it skips.

The official YouTube app stays installed and is still what your phone casts to. To cast to SmartTube instead, open SmartTube's Settings, then Remote control, then Link with phone.

## Control the TV from your computer: bravia.py

`bravia.py` calls any pybravia command. Run it with no arguments to list all of them.

```sh
uv run bravia.py get_system_info
uv run bravia.py volume_level 0.2
uv run bravia.py turn_off
uv run bravia.py turn_on
uv run bravia.py get_app_list
uv run bravia.py set_active_app <uri from get_app_list>
uv run bravia.py set_play_content "extInput:hdmi?port=2"
uv run bravia.py send_command Netflix          # any remote button; get_command_list shows them
uv run bravia.py set_text_form "interstellar"  # types into the focused search box
uv run bravia.py set_power_saving_mode pictureOff
```

Arguments are read as Python values where they look like one (`0.2`, `True`), and as plain text otherwise. A PIN like `0123` stays text.

This is the piece to build on for automation: a "movie night" script, a cron job that switches the TV off at night, or Home Assistant, whose Bravia integration runs on pybravia.

## Going back to stock

```sh
make restore
```

This re-enables everything `make debloat` disabled and gives Home back to Sony's launcher. Packages that were already off from the factory stay off.

It works from the record `make debloat` saved on your computer in `~/.cleanyourtv/`, not from the list, so editing `debloat.txt` afterwards doesn't change what restore brings back. The record is matched by the TV's IP and the list's full path, so restore from the same computer, with the TV at the same IP and the repo in the same folder. Without a matching record, restore still turns every listed package back on, but it also turns on any that were off from the factory, so copy `~/.cleanyourtv/` along if you move computers. ADB has to be switched on.

Restore doesn't reinstall apps you uninstalled yourself. Get those from the Play Store again. The new launcher stays installed but is no longer Home. SmartTube stays too; remove it like any app (Settings, then Apps) or with `$TV 'pm uninstall org.smarttube.stable'`.

To drop only the dock settings and go back to the launcher's defaults:

```sh
TV_HOST=<tv ip> vendor/cleanyourtv/tools/theme.sh --reset
```

If something goes badly wrong, a factory reset (Settings, then System, then Reset) always brings the TV back. You'd have to sign in and set it up again.

## Close ADB when you're done

ADB on port 5555 is unencrypted, and anyone on your network who gets their computer approved could control the TV. When you've finished:

1. Settings, then System, then Developer options: turn off USB debugging (and Network debugging if you turned it on).
2. Restart the TV.
3. Run `make adb-closed`. It should say the port is closed.

`bravia.py` keeps working, because it uses IP control. To run `make restore`, `make theme` or `make launcher` later, switch USB debugging back on first.

## Troubleshooting

**`make probe` hangs, then says ADB "did not finish the handshake".** The TV wants you to approve this computer. Look for "Allow USB debugging?" on the screen. If nothing appears, switch USB debugging off and on again, run `make probe`, and watch the TV. Once approved, a probe takes about a second.

**`bravia.py` says `set BRAVIA_PSK` or `set TV_HOST`.** `.env` is missing, or the value is empty. `bravia.py` loads `.env` from the repo folder itself, so plain `uv run bravia.py` is enough.

**`make launcher` fails with "Requested internal only, but not enough space".** The TV's storage is nearly full. See the storage section above.

**The container build fails on Fedora.** `tools/docker` stands in for the `docker` command that cleanyourtv's build script calls. It runs podman with three fixes I needed: `--userns=keep-id` so files in the repo belong to you, `--security-opt label=disable` so SELinux lets the container read the repo, and IPv4 for Java, because Gradle's download (hosted on GitHub, which has no IPv6) timed out in the container.

**A held volume button only moves one step.** That's a known side effect of the launcher's optional key helper. See `vendor/cleanyourtv/docs/TROUBLESHOOTING.md`.

## What's in the repo

| Path | What it is |
|---|---|
| `Makefile` | Every step above. `make help` lists them. |
| `bravia.py` | Command line for pybravia |
| `my-tv/debloat.txt` | The packages to switch off on this TV |
| `my-tv/theme/config.json` | Dock apps and Live TV input for the new home screen |
| `tools/docker` | podman wrapper used to build the launcher |
| `tools/smarttube.sh` | Downloads and installs SmartTube (`make youtube`) |
| `.env.example` | Template for `.env` (TV IP and key) |
| `pyproject.toml`, `uv.lock` | Python dependencies (pybravia, installed from `vendor/`) |
| `vendor/cleanyourtv`, `vendor/pybravia` | Copies of the upstream projects, with my launcher changes |

Things that stay on your computer and never get committed: `.env`, the ADB key in `vendor/cleanyourtv/tools/adbkey/`, the restore records in `~/.cleanyourtv/`, and the built APK.

## My changes to the launcher

`vendor/cleanyourtv` started from upstream commit `b3ba652` and `vendor/pybravia` from `4ebf2da`. On top of that, the launcher's dock holds 1 to 7 apps (with `columns: 7` and `fill_dock: false` in my theme): "Add to dock" fills a free slot without asking which app to replace, and a dock app's menu has "Remove from dock". The code is in `DockSlots.java` and `MainActivity.java`.

Upstream updates are no longer pulled automatically. To take one, copy the newer upstream files over `vendor/` and check that the dock changes are still there.

## Credits

cleanyourtv is by Gathin and contributors, and pybravia is by Artem Dordzhiev. Both are MIT licensed. SmartTube is by Yuriy Liskov (MIT) and is downloaded from its releases, not copied into this repo. The device notes in `vendor/cleanyourtv/docs/devices/sony-kd-55x9000h.md` cover the same firmware as this TV.
