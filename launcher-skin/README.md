# Project Aftermath skin for Legacy Launcher 170.2

This Java agent adds the Project Aftermath home screen and a quiet music player.
The supplied Legacy executable, bootstrap, launcher JAR and libraries remain unchanged.
Native account, version, settings and launch controls are reused through their existing
models and listeners. Server advertisements are available through a separate button.

Install aftermath-skin.jar in app/skin and use app/tl.bootargs:
-javaagent:skin/aftermath-skin.jar
-Daftermath.skin=true

MP3 files belong in app/music. Default PCM gain is 12%, capped at 30%.
Pause and volume are saved in app/skin/music.properties. Music suspends while
Legacy is hidden or minimized. The Windows mixer is not modified.

Discord URLs and the displayed server address are in app/skin/community.properties.

Build in PowerShell: ./skin-src/build.ps1
The default JDK is C:/Program Files/Java/jdk-17, overridable with -Jdk.
Compilation targets Java 8. Dependencies are in tools/jlayer.
Audio checks: ./skin-src/test.ps1 -MusicDir <directory with MP3 files>.
The test decodes supplied music and measures PCM attenuation without an audio device.

JLayer 1.0.1 is included unchanged under LGPL 2.1 or later; its source archive and
license are included. All Legacy copyrights and upstream license terms remain.
This package is an unofficial visual customization; attribution does not grant
additional redistribution rights.

Polished interface: the embedded Russo One display face supports the Cyrillic hero
heading. The unchanged font and its SIL OFL license are in skin/fonts.

The player shows cleaned titles/artists, exact scanned MPEG-frame durations,
elapsed time and playlist position. It supports previous/next, a track list,
seeking while playing or paused, mute and a 0..30% volume slider. The last
selected track, pause preference and volume are persisted locally. Seeking
re-decodes preceding MP3 frames to preserve the Layer III bit reservoir.
No system audio settings are modified.

Tests also cover metadata, paused seeking, previous/next wraparound, mute and
restoring saved track/volume/pause settings without an audio device.

Current heading: regular monospace, flat muted amber, no italic transform, gradient or shadow.
