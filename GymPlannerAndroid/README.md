# Gym Planner – Android app with home-screen widgets

Your planner page, wrapped in a real Android app, plus four home-screen widgets:

| Widget | Shows |
|---|---|
| Today's workout | today's focus and exercise list (✓ when you marked it done) |
| Week plan & streak | Mon–Sun with done / missed / planned dots, workouts done this week, streak, best streak |
| Skin & hair care | today's morning, night and hair routine |
| Plank timer | one tap opens the app on the plank timer |

Tapping any widget opens the app. Long-press the home screen → Widgets → "Gym Planner" to add them.

## How the widgets get their data
Every time you open the app or change something (plan, calendar, care routine), the page sends a
small copy of the data to the widgets. The widgets work out "today" themselves and refresh about
every 30 minutes and at midnight, so they stay correct even if you don't open the app.
You must **open the app once** after installing so the widgets have something to show.
Widgets are read-only: mark workouts done inside the app.

## Build the APK (pick one way)

### A) Without a computer setup – GitHub builds it for you
1. Create a free account at github.com and a new empty repository.
2. Upload everything from this folder (keep the `.github` folder).
3. Open the **Actions** tab → "Build APK" → wait for the green tick (a few minutes).
4. Open the finished run → **Artifacts** → download `gym-planner-apk` → unzip → `app-debug.apk`.
5. Copy the APK to your phone and install it (allow "install unknown apps" when asked).

### B) Android Studio (PC / Mac)
1. Install Android Studio, choose **Open**, select this folder, let Gradle sync.
2. Plug in your phone (USB debugging on) and press ▶ Run, or
   **Build → Build APK(s)** and copy `app/build/outputs/apk/debug/app-debug.apk` to your phone.

## Moving your existing data
The app keeps its own storage, separate from the browser/web version. In the old version use
☰ → **Export plan**, then in the Android app use ☰ → **Import plan**.
In the Android app, Export saves the backup file into your phone's **Downloads** folder.

## Notes
* Needs Android 10 or newer.
* The page file lives in `app/src/main/assets/index.html`.
* This project was written without being compiled in the authoring environment; if the build
  reports an error, copy the message and ask for a fix.
