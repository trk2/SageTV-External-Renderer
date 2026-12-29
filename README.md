# SageTV External Renderer

Play selected file types in the SageTV Windows client with an external DirectShow video renderer
such as [madVR](https://madshi.net/) or [FrankyRenderer](https://github.com/mryx007/FrankyRenderer).

> Draft. Early test release.

SageTV's own EVR, VMR9 and Overlay renderers are untouched. File types you map to this plugin are
played with the external renderer; everything else keeps using the renderer you have configured.

## Compatibility

| Renderer | Version | Result |
| --- | --- | --- |
| madVR | 0.92.17 | Works. 64-bit and 32-bit clients. |
| [FrankyRenderer](https://github.com/mryx007/FrankyRenderer) | 1.2.8 | Works. 64-bit client only; no 32-bit build was found. |
| MPC Video Renderer | | Not working. SageTV shows no video. |
| Other renderers | | Untested. See [Trying another renderer](#trying-another-renderer). |

For madVR and FrankyRenderer, recordings (`.ts`) and imported files (`.mkv`, `.avi`) played correctly, and
mouse clicks, navigation, resizing and the on-screen display all worked. Both worked with the
default settings, apart from setting `externalrenderer/filter_name` for FrankyRenderer.

The plugin works with renderers that create their own video window and accept the standard
DirectShow video window interface. A renderer that doesn't can't be used this way.

## Tested with

- SageTV V9.2.19, 64-bit Windows client, with madVR and FrankyRenderer
- SageTV V9.2.19, 32-bit Windows client, with madVR and the large-address-aware flag set (see
  [32-bit client](#32-bit-client))
- Windows 11 and LAV Filters 0.83
- Embedded SRT subtitles in an `.mkv`, with XySubFilter with libass, madVR and FrankyRenderer

DVD playback, live TV playback and time-shifted playback are untested.

## Requirements

- The renderer installed and registered, and a current LAV Filters (or another DirectShow decoder)
  installed. The SageTV installer installs an old LAV Filters (0.73), which must be updated for HDR
  rendering; see [LAV Filters](#lav-filters).
- The renderer configured and working in MPC-BE or MPC-HC first. The renderer's own settings (scaling,
  HDR and so on) apply in SageTV too, and SageTV has no way to change them, so set them up in another
  player:
  - **madVR:** its settings are in the madVR icon in the Windows system tray. In Windows 11 that icon
    is hidden by default; click the arrow to show hidden icons.
  - **FrankyRenderer:** its settings can be changed only from MPC-BE or MPC-HC, or by editing its
    settings file, `%APPDATA%\FrankyRenderer\Settings.ini`.
- The 64-bit SageTV Windows client, or the 32-bit client with the extra step described below.

## Required setting: SageTV's stream demuxer

SageTV's own stream demuxer must be turned off. Set this registry value, a DWORD, to `0`:

- 64-bit client:
  `HKLM\SOFTWARE\Frey Technologies\Common\DirectShow\EnableSageTVStreamDemux = 0`
- 32-bit client on 64-bit Windows:
  `HKLM\SOFTWARE\Wow6432Node\Frey Technologies\Common\DirectShow\EnableSageTVStreamDemux = 0`

SageTV reads the value each time a file is loaded, so a restart isn't needed.

With the value at its default of `1`, recorded `.ts` files play but imported `.mkv` files fail to
load, and the debug log shows something like:

```
NATIVE setting up the SageTV Stream Demuxer
AUDIO not rendered. No source pin found!
Exception from line: 791
Built:sage.PlaybackException: ERROR (-4,0x80004005): There was a problem rendering the video
portion of the content for playback.
```

Everything was tested with the value at `0`, for both recordings and imported files.

## Install

1. Close SageTV.
2. Copy `sagetv-external-renderer.jar` and `jna-5.19.1.jar` into the `JARs` folder of the SageTV
   install (for example `C:\Program Files\SageTV\SageTV\JARs`). SageTV loads every jar in that
   folder.
3. Add these lines to the client properties file (`sageclient.properties`). Map each file type you
   want played with the external renderer, and set the default renderer used for everything else.
   **EVR is recommended** for the default; VMR9 or Overlay also work.

   The file types shown (`mkv`, `mp4`, `mpg`, `ts`) are suggestions. Tested types are `ts` and `mkv`
   with the TV player class, and `avi` and `mkv` with the generic player class. Add a line for any
   other type you want played with the external renderer.

   There are two player classes, because SageTV plays different kinds of file with different players:

   - `externalrenderer.ExternalRendererTVPlayer` is for the types SageTV plays with its TV player:
     MPEG-2 program and transport streams (`mpg`, `ps`, `ts`) and Blu-ray, and, as seen in testing,
     `mkv`.
   - `externalrenderer.ExternalRendererMediaPlayer` is for the types SageTV plays with its generic
     player, such as `avi`. It has been tested with `avi` and `mkv`, but not with a wide range of files.

   If a type fails to load with one class, try the other, or remove its line.

   ```
   media_player_plugin_class/mkv=externalrenderer.ExternalRendererTVPlayer
   media_player_plugin_class/mp4=externalrenderer.ExternalRendererTVPlayer
   media_player_plugin_class/mpg=externalrenderer.ExternalRendererTVPlayer
   media_player_plugin_class/ts=externalrenderer.ExternalRendererTVPlayer
   videoframe/video_render_filter=EVR
   ```

   The default renderer can also be set in SageTV's video setup menu.

4. To use a renderer other than madVR, also set `externalrenderer/filter_name` (see
   [Settings](#settings)). For FrankyRenderer:

   ```
   externalrenderer/filter_name=FrankyRenderer
   ```

5. Start SageTV.
6. Play a file of a mapped type and press **Ctrl+J**. Both madVR and FrankyRenderer then show a
   statistics display over the video. If it appears, SageTV is using the external renderer. If it
   doesn't, SageTV is using another renderer; check the debug log for `[external-renderer]` lines.

Edit the properties file only while SageTV is closed; SageTV rewrites it when it exits.

### How the renderer setting is handled

SageTV chooses a renderer from `videoframe/video_render_filter` when it builds a playback graph.
To let the external renderer be used, the plugin changes that setting to `Default` while a file of a
mapped type is loading, so SageTV doesn't pick a renderer itself, and changes it back to your value as
soon as loading finishes. The setting is not changed at any other time, so file types you haven't
mapped always use your configured renderer.

## 32-bit client

madVR needs more memory than a 32-bit program normally gets. With the stock 32-bit
`SageTVClient.exe`, madVR crashed the moment playback started (in its shader setup, with a write to
address 0), even though 32-bit MPC-HC played the same video with madVR. Setting the **large address
aware** flag on `SageTVClient.exe`, which lets a 32-bit program use 4 GB of address space on 64-bit
Windows, fixed it. Check the flag with PowerShell:

```powershell
$p = "C:\Program Files (x86)\SageTV\SageTV\SageTVClient.exe"
$b = [IO.File]::ReadAllBytes($p)
$pe = [BitConverter]::ToInt32($b, 0x3C)
$ch = [BitConverter]::ToUInt16($b, $pe + 22)
"Large address aware: " + (($ch -band 0x20) -ne 0)
```

If it says `False`, close SageTV and set the flag from an administrator PowerShell, keeping a backup:

```powershell
Copy-Item $p "$p.bak"
$b[$pe + 22] = $b[$pe + 22] -bor 0x20
[IO.File]::WriteAllBytes($p, $b)
```

This changes one bit in SageTV's own program file. To undo it, close SageTV and copy the `.bak` file
back. A SageTV update may replace the file and drop the flag. If the file is digitally signed, the
signature will no longer verify.

With the flag set, madVR worked with the client's default Java heap (a 779 MB maximum on the test
system) and with it reduced to 512 MB, so no heap change is needed.

## LAV Filters

Use a current LAV Filters release. The SageTV installer installs LAV Filters 0.73, which did
not pass HDR content to the renderer correctly. That made HDR content look washed out in SageTV,
MPC-BE and other players alike. Updating to 0.83 fixed it.

## LAV Video hardware acceleration

If madVR crashes in `dxcore.dll` the first time a 4K HEVC file is played after SageTV starts, set LAV
Video's hardware acceleration to **DXVA2 (copy-back)** instead of D3D11 (native). That is what was
seen on the test system, and copy-back avoided it.

## Audio tracks

SageTV's own audio track selection does not work with LAV Splitter. Set the preferred audio language
(or languages) in LAV Splitter's configuration instead, so the right track is chosen when a file
starts.

In LAV Splitter's configuration, also turn on:

- **Enable System Tray Icon.** Right-click the icon in the Windows system tray to change the audio or
  subtitle track during playback. As with madVR's icon, the tray icon is hidden by default in
  Windows 11; click the arrow to show hidden icons.
- **Reselect Subtitles on every Audio Switch.** The subtitle choice is re-evaluated whenever the audio
  track changes.

With the preferred audio language, the subtitle rules below, and these two options, most files get
the audio and subtitle tracks you prefer automatically.

## Subtitles

Embedded subtitles, such as SRT in an `.mkv`, display with no plugin setting, using three standard
pieces:

- **LAV Splitter** as the splitter. With `EnableSageTVStreamDemux = 0` (see
  [Required setting](#required-setting-sagetvs-stream-demuxer)), `.mkv` files already go through it.
  SageTV's own demuxers drop subtitle streams.
- **A subtitle renderer**, such as [XySubFilter with libass](https://github.com/Masaiki/xy-VSFilter/releases),
  installed and registered. It draws the subtitles through the external renderer.
- **LAV Splitter's subtitle settings**, so that it passes the subtitle stream on. See below.

Tested with embedded SRT subtitles in an `.mkv`, XySubFilter with libass, and both madVR and
FrankyRenderer. Playback, seeking and resizing worked, and the debug log's `DShowGraphFilters=` line
listed XySubFilter in the graph.

SageTV has no subtitle track selection. Which subtitles show, and whether they show at all, is decided
by LAV Splitter's and XySubFilter's own settings. Styled ASS/SSA subtitles, image subtitles (PGS) and
containers other than `.mkv` are untested.

### Choosing subtitles in LAV Splitter

The simplest setting is a preferred subtitle language, for example `eng`; separate several languages
with commas. For more control, set LAV Splitter's subtitle mode to **Advanced** and enter a set of
rules, separated by commas. For example:

```
eng:eng|f,eng:off,*:eng|d!f,*:eng
```

Each rule is `audio language:subtitle language`, optionally followed by `|` and flags. `*` means any
language, `off` turns subtitles off, and the flags are `d` for default, `f` for forced and `!` to
negate. LAV Splitter tries the rules from left to right and uses the first one that matches. The
example means:

1. `eng:eng|f`: if the audio is English, use an English subtitle track that is flagged forced (for
   example, subtitles only for foreign-language dialogue or on-screen text).
2. `eng:off`: otherwise, if the audio is English, show no subtitles.
3. `*:eng|d!f`: for any other audio language, use an English subtitle track that is flagged default
   and not forced. This helps with files where the default and forced flags are set together.
4. `*:eng`: for any other audio language, use any English subtitle track.

For the full syntax, including more flags and matching on a track's title, see the "Automatic Stream
Selection" section of the
[LAV Filters readme](https://github.com/Nevcairiel/LAVFilters/blob/master/README.md).

## Settings

All of these are optional and go in the client properties file, in this order. Change one only to
choose a different renderer or to troubleshoot.

| Property | Default | Effect |
| --- | --- | --- |
| `externalrenderer/add_filter` | `true` | Add the renderer to the playback graph explicitly. If `false`, the renderer is used only if its DirectShow merit is higher than the other renderers. |
| `externalrenderer/filter_name` | `madVR` | The renderer to use: its DirectShow friendly name (`madVR`, `FrankyRenderer`), or its own CLSID in braces. See [Trying another renderer](#trying-another-renderer). |
| `externalrenderer/message_pump` | `true` | Process Windows messages on SageTV's UI thread so the renderer's window keeps responding. |
| `externalrenderer/mouse_fix` | `true` | Correct the coordinates of mouse presses on the video. |
| `externalrenderer/window_class` | `auto` | The window class of the renderer's video window, used by the mouse fix. `auto` finds it from the window under the pointer. Set a class name only if `auto` doesn't work. |

## Notes

- Closed captions do not work with an external renderer. SageTV normally displays them through its
  own renderer. This has not been investigated further.
- Video thumbnails for HEVC files can fill the debug log with ffmpeg messages. That comes from
  SageTV's old bundled ffmpeg, not this plugin. `video_thumbnail_generation=false` turns off thumbnail
  generation, for all videos.
- With an external renderer, SageTV treats the video as opaque, so the on-screen display is drawn in
  cut-out regions over the video, not blended into it.
- If you use EVR on a full-range RGB display (most monitors and modern televisions), set the registry
  value `EVRModeIndex` (a DWORD) to `1` for correct color range rendering. The default, `0`, outputs
  limited range. The value picks which of EVR's video processing modes SageTV uses, and the debug log
  lists them (`EVR VideoProcMode n - ...`), so the numbering can differ between systems. Check the
  result on yours.
  - 64-bit client:
    `HKLM\SOFTWARE\Frey Technologies\Common\DirectShow\EVRModeIndex = 1`
  - 32-bit client on 64-bit Windows:
    `HKLM\SOFTWARE\Wow6432Node\Frey Technologies\Common\DirectShow\EVRModeIndex = 1`

## Trying another renderer

1. List the registered DirectShow filters with their names and CLSIDs. In PowerShell (the second
   command is for 32-bit filters on 64-bit Windows):

   ```powershell
   Get-ChildItem "HKLM:\SOFTWARE\Classes\CLSID\{083863F1-70DE-11D0-BD40-00A0C911CE86}\Instance" |
     ForEach-Object { $p = Get-ItemProperty $_.PSPath; "{0}   {1}" -f $p.FriendlyName, $p.CLSID } | Sort-Object

   Get-ChildItem "HKLM:\SOFTWARE\Wow6432Node\Classes\CLSID\{083863F1-70DE-11D0-BD40-00A0C911CE86}\Instance" |
     ForEach-Object { $p = Get-ItemProperty $_.PSPath; "{0}   {1}" -f $p.FriendlyName, $p.CLSID } | Sort-Object
   ```

   Use the renderer's friendly name if you can. If you use a CLSID, use the one on the renderer's own
   line. Don't use `{083863F1-70DE-11D0-BD40-00A0C911CE86}`, the long ID in the registry path: it
   names the category of all DirectShow filters, not a renderer.

2. Set `externalrenderer/filter_name` to that name. If the mouse fix misplaces or loses clicks on the
   video, check the `[external-renderer]` log lines described below; they name the renderer's window
   class, which you can set in `externalrenderer/window_class` if the default `auto` fails.
3. Play a recording and an imported file and check: the picture appears at the right size, follows
   resizing and full screen, the on-screen display shows, clicking anywhere on the video brings up
   the UI, and SageTV stays responsive.
4. The plugin writes messages to SageTV's debug log with an `[external-renderer]` prefix. For the first
   few mouse clicks on the video it logs the class of the window under the pointer, which names the
   renderer's window class. A renderer that can't be found makes playback fail with a "problem
   rendering the video" error and an `[external-renderer] ERROR could not add video renderer filter`
   line.

If you try a renderer, please report the result with the versions involved, so the table above can
grow.

## Build

Needs a JDK (8 or newer), SageTV's `Sage.jar`, and JNA 5.x (from Maven Central).

```
SAGE_JAR=/path/to/Sage.jar JNA_JAR=/path/to/jna-5.19.1.jar ./build.sh
```

On Windows, set the two variables and run `build.bat`. The result is
`dist/sagetv-external-renderer.jar`.

## What it does

An external renderer creates its window on SageTV's AWT event thread. SageTV was not written for that,
which causes a few problems the plugin works around:

- `Pump`: the event thread never processes Windows messages by itself, so the renderer's window stops
  responding. It dispatches the pending messages every few milliseconds.
- `ResizeGate`: SageTV resizes the video from its render thread while holding a lock, which
  deadlocks against the event thread. Resizes are handed to the event thread instead.
- `MouseFix`: renderers can forward mouse presses with shifted coordinates (madVR and
  FrankyRenderer both did), so clicks on part of the video are lost. Each press gets the pointer's
  real position.
- `RendererSwitch`: switches `videoframe/video_render_filter` to `Default` only while a mapped file
  loads, so other file types keep your renderer.
- `ExternalRendererTVPlayer` and `ExternalRendererMediaPlayer`: the two player classes. Each
  builds the playback graph with the renderer setting at `Default`, adds the renderer to the graph,
  and stops SageTV from skipping video resizing for the Default renderer.

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE).
Copyright 2026 Tyler Kennedy.

The release download also contains JNA, which is available under the Apache License 2.0 or the
LGPL 2.1; see `THIRD-PARTY.txt`.
