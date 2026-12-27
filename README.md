# Compass

A single-screen, offline Android magnetic compass. Shows heading in degrees and cardinal/intercardinal direction, a rotating compass rose, north needle and calibration guidance. Hold the phone flat, away from metal and magnets. Magnetic north is not geographic true north; accuracy depends on the device's sensors. No internet, location, account or other permissions. No ads or telemetry.

## Install

Add `https://github.com/classicfoo/compass` to Obtainium, or download `app-debug.apk` from the latest GitHub release. Android 10+.

All APK compilation and signing validation run on GitHub-hosted runners. Releases use a persistent dedicated debug signing key, stored only as an Actions secret and on the maintainer's server. Heading normalisation, compass directions and wraparound smoothing are checked automatically. Physical sensor accuracy must be tested on a real device.
