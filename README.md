<div align="center">
  <img src="app/src/main/res/drawable/ic_launcher.jpg" width="110" height="110" alt="LockHyperClock"/>
  <h1>LockHyperClock</h1>
  <p><b>LSPosed module for Xiaomi HyperOS 3</b> — keeps big lockscreen & Fullscreen AOD clocks big when notifications arrive.</p>
</div>

> [!WARNING] the project is in beta and may have bugs

### Features
* Prevents large lockscreen clocks (`OverSize`, `Rhombus`, `ClassicMax`, `Magazine`, etc.) from shrinking on notifications or media player
* Works on Fullscreen AOD
* Live toggle without reboot (`XSharedPreferences`)
* Quick `↻ SystemUI` restart button in the top corner (Root)
* Built-in cat for moral support

### Notes & Known Issues
* **Requirements:** Root (**Magisk / KernelSU / APatch**) + **LSPosed** installed on **HyperOS 3**.
* **HyperLight recommended:** Pair this with **HyperLight** (*Stacked Notifications* + downward offset), otherwise stock notifications will overlap the big clock.
* If `SystemUI` reloads the lockscreen theme/editor and shrinks the clock once, just tap `↻ SystemUI` in the app.
* Tested on **Xiaomi 14 Ultra (HyperOS 3)**.

### Install
1. Install `LockHyperClock-v1.0.apk` from **Releases**.
2. Enable it in **LSPosed** (make sure **System UI / `com.android.systemui`** is checked).
3. Restart **System UI** and lock the screen.

### Credits
* **nautifell** — idea, coding, reverse-engineering & testing
* **Gemini** — vibe-coding & architecture
* **GitHub Actions** — cloud builds
