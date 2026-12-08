# Backup of the classic splash screen

Copy of the splash screen used up to version 1.9.2.5 (purple background, BQ and Zowi logos,
diagram on the right, Continue / Exit buttons, auto-continue after 1.5 s), kept when the
splash was redesigned after ZowiDesktop's.

| File | Where it goes |
|---|---|
| `activity_splash_view.xml` | `app/src/main/res/layout/activity_splash_view.xml` |
| `SplashViewActivity.java` | `app/src/main/java/edu/millanet/zowi/views/splash/SplashViewActivity.java` |

Its drawables (`diagram_splash`, `zowi_logo`, `bq_logo`), the dimen `splash_logo_margin`, the
colour `purple` and the strings `splash_continue_button` / `splash_exit_button` are still in
`res/`, so restoring is just copying the two files back. These files are not part of the build.
