# Changelog

## 0.3.0-rc1

First public release candidate.

- Plays video through an external DirectShow renderer (madVR, FrankyRenderer) in the SageTV Windows client.
- Two player classes: `ExternalRendererTVPlayer` and `ExternalRendererMediaPlayer`.
- Fixes for UI hangs, dropped mouse clicks and video sizing with external renderers.
- Known limitation: closed captions do not work with an external renderer.
