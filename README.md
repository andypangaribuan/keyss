# Keyss

A custom **Android developer keyboard** built with Kotlin and Jetpack Compose, featuring hardware modifier keys (`Esc`, `Tab`, `Ctrl`, `Opt`, `Shift`, Arrows), a unified multi-touch typing engine, offline English word suggestions, clipboard history, split layout for foldables, and a built-in MacBook-style **Touch Panel (Trackpad)**.

---

## Features

### Developer Keyboard Layouts
- **Letters (`ABC`)**: 4-row QWERTY layout with Samsung-style subtle corner hints (`1–0` on `q–p`, common symbols on `a–m`) accessible via long-press.
- **Symbols Page 1 (`!#1`)**: Full number row and common symbols.
- **Symbols Page 2 (`2/2`)**: Dedicated developer keys — `Esc`, `Tab`, `Ctrl`, `⇧` (Shift modifier), `Opt` (Alt), directional arrows (`↑`, `←`, `↓`, `→`), `⤒` (Move UI to Top), and `⌨` (Input Method Picker).
- **Split Keyboard Mode**: Optional toggle for wide/unfolded foldable screens that splits all keyboard pages into comfortable left and right thumb halves with dual Spacebars.

### Typing Engine & Ergonomics
- **Zero-Dead-Zone Multi-Touch Surface**: Unified touch surface across keys, gaps, and margins with nearest-key snapping, two-thumb rollover commit, and slide-to-correct.
- **Physical Modifier Chording**: Hold `Shift`, `Ctrl`, or `Opt` with one thumb while tapping keys with the other, or tap once to toggle. Armed `CTRL` / `OPT` pills stay visible in the top bar across pages.
- **Floating Key Preview Popups**: Magnified key bubbles above pressed keys (with transparent IME headroom insets so top-row popups never clip or shift the app).
- **Gestures**:
  - **Spacebar Cursor Slide**: Swipe left/right across Spacebar to move the text cursor.
  - **Long-Press Spacebar**: Enter Touch Panel (Trackpad) mode.
  - **Swipe-Left on Backspace**: Delete whole words at a time (swipe back right before lifting to restore).
  - **Long-Press `.`**: Horizontal slide-to-pick punctuation strip (`[ / - _ : ; ! ? , . ]`).
  - **Long-Press `,`**: Open the Emoji Picker.
  - **Double-Space for Period**: Inserts `". "` in prose fields (automatically disabled in code/SQL editors).
  - **Editor-Aware Auto-Capitalization & Contextual Enter Icon**: Respects `EditorInfo` (`Return`, `Search`, `Go`, `Send`, `Next`, `Done`).

### Offline English Word Suggestions & Smart Top Bar
- **English-Only Frequency Dictionary**: 15,975 frequency-ranked English words (`app/src/main/assets/en_words.txt`) with sub-millisecond prefix lookup, contractions (`dont` → `don't`, `im` → `I'm`), 1-edit typo/transposition correction, smart punctuation (`"keyboard "` + `,` → `"keyboard, "`), and next-word bigrams.
- **Personal Learned Words**: Remembers frequently typed words and identifiers (never in password/URI/email fields), with a toggle and clear option in Configuration.
- **Smart Utility & Clipboard Bar**: When idle, switches to a 1-tap **Paste** chip for newly copied text or quick actions (**Clipboard History**, **Emoji**, **Copy**, **Paste**, **Undo**, **All**, **Settings**).
- **Clipboard History & Emoji Picker**: Pin frequent code/SQL snippets across restarts, manage recent clips, and browse categorized + recently used emojis.

### Built-in Touch Panel (Trackpad)
Activated by **long-pressing Spacebar** from any keyboard page (powered by `KeyssAccessibilityService`).

#### Corner & Edge Buttons
| Position | Control | Action |
| :--- | :--- | :--- |
| **Top-Left** | Dot | Switch back to `ABC` letter keyboard |
| **Top-Center** | Gear (`⚙`) | Open **Keyss Configuration** |
| **Top-Right** | Dot | Hide keyboard completely |
| **Mid-Left** | Shift (`⇧`) | Toggle sticky `Shift + Click` text selection (shows a blue `⇧` badge on the cursor until toggled OFF) |
| **Mid-Right** | Lock (`🔒`) | Lock / Unlock keyboard open so apps cannot dismiss the trackpad |
| **Bottom-Left** | Dot | Toggle **Move UI to Top** ON/OFF (lights up blue when active) |
| **Bottom-Center** | Quick Dock | 1-tap `Copy`, `Paste`, `Undo`, `Esc`, and `↵` (Enter) strip (toggleable) |
| **Bottom-Right** | Dot | Minimize keyboard into a thin bottom bar (tap bar to restore) |

#### Touch Panel Gestures
| Gesture | Action |
| :--- | :--- |
| **1-Finger Move** | Move on-screen cursor pointer (Precision Fine-Aim smooths slow micro-moves) |
| **1-Finger Tap** | Left click (or `Shift + Click` selection when Shift is ON) |
| **Double / Triple Tap** | Double-click (select word) / Triple-click (select line) |
| **2-Finger Tap** | Right click (context menu) |
| **2-Finger Drag** | Scroll vertically or horizontally (Natural or Classic scroll direction) |
| **3-Finger Tap** | Middle-click paste (clicks at cursor and pastes clipboard) |
| **3-Finger Swipe → / ←** | Navigate **Back** (swipe right) or **Forward** (swipe left) |
| **1-Finger Hold + 2nd Move** | MacBook-style drag to select text with live blue preview box |

### Live Configuration Page
Accessible from the launcher app, Android Keyboard Settings, or the **Top-Center Gear (`⚙`)** button on the Touch Panel. All settings apply immediately:
- **Touch Feedback**: Touch Vibrate toggle, Vibration Strength (`System`, `Light`, `Medium`, `Strong`), Touch Sound toggle, Sound Volume slider.
- **Typing & Layout**: Word Suggestions (English), Top Utility & Clipboard Bar, Learn Typed Words (+ Clear), Split Keyboard (Unfolded), Swipe Backspace to Delete Words, Double-Space for Period, Key Preview Popup, Secondary Symbols, Long-Press Delay, Auto-Capitalization, Spacebar Cursor Slide, Keyboard Theme (`System`, `Dark`, `AMOLED`, `Light`), Keyboard Height (`Compact`, `Normal`, `Tall`).
- **Trackpad**: Cursor Size (`Small`, `Normal`, `Large`), Cursor Speed, Two-Finger Scroll Speed, Spacebar Hold for Trackpad delay, Scroll Direction (`Natural` / `Classic`), Precision Fine-Aim, Three-Finger Gestures, Trackpad Quick Action Dock.
- **Built-in Docs & Test Sandbox**: Visual Touch Panel Guide and a Live Test Sandbox text box.

---

## Requirements

- **Android**: `minSdk 26` (Android 8.0+), `compileSdk 35`, `targetSdk 35`
- **Build Tools**: JDK 17+, Android SDK, Gradle Wrapper (`./gradlew`)

---

## Building & Installing

### Using `task` (Recommended)
```bash
# Interactive task menu
task

# Build debug APK -> build/apk/keyss-debug.apk
task build

# Build release APK -> build/apk/keyss-release.apk
task build release

# Build and install debug APK directly via ADB
task build --install

# Interactive APK picker from build/apk/ -> installs via ADB
task install
```

### Using the Build Script or Gradle Directly
```bash
# Via helper script
./scripts/build-apk.sh [debug|release] [--install]

# Via Gradle wrapper
./gradlew assembleDebug
./gradlew assembleRelease
```

---

## Device Setup

1. Install the APK onto your Android device.
2. Open the **Keyss** app:
   - Tap **1. Enable Keyss** → enable **Keyss Keyboard** in Android's Virtual Keyboard settings.
   - Tap **2. Select Keyss** → switch the active input method to **Keyss Keyboard**.
3. *(Required for Touch Panel / Trackpad)* Open **Keyss Configuration** → tap **Enable** next to **Trackpad Accessibility Service** and enable **Keyss Keyboard** in Android Accessibility Settings.

---

## Project Structure

```text
keyss/
├── .taskfile                                  # Interactive build & install task runner
├── scripts/
│   └── build-apk.sh                           # APK build & optional ADB install script
└── app/src/main/
    ├── AndroidManifest.xml                    # IME service, Accessibility service, activities & icon
    ├── assets/
    │   └── en_words.txt                       # 15,975 frequency-ranked English dictionary words
    ├── java/com/ark/keyss/
    │   ├── KeyssInputMethodService.kt         # IME service, insets, smart punctuation, word tracking & edit commands
    │   ├── KeyssAccessibilityService.kt       # Trackpad controller, gesture dispatch & floating cursor overlay
    │   ├── KeyboardScreen.kt                  # Unified multi-touch keyboard surface, keycaps, popups & trackpad UI
    │   ├── KeyboardPanels.kt                  # Top utility/suggestion bar, Clipboard history, Emoji picker & popups
    │   ├── KeyboardLayout.kt                  # Key specs & layouts (ABC, !#1, 2/2, Split mode)
    │   ├── EnglishWordSuggester.kt            # Offline English prefix/typo/bigram & learned-word engine
    │   ├── ClipboardManagerStore.kt           # Clipboard history, pinned snippets & recent emoji persistence
    │   ├── KeyssSettings.kt                   # Persistent SharedPreferences + StateFlow settings store
    │   ├── SettingsActivity.kt                # Live Configuration screen & visual Touch Panel Guide
    │   └── MainActivity.kt                    # Quick setup launcher & test sandbox
    └── res/
        ├── drawable/                          # Adaptive app icon layers (background, foreground, monochrome)
        ├── mipmap-anydpi/                     # Adaptive launcher icon configs
        └── xml/                               # IME method.xml & accessibility_service_config.xml
```

---

## License

This project is licensed under the **MIT License** — see [`LICENSE`](LICENSE) for details.
