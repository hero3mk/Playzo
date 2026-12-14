# Playzo

ألعاب بتلعبها مع صحابك من تليفونك. تطبيق أندرويد، عربي وإنجليزي.

Games you play with your friends on your phones. Android app, Arabic and English.

**الحالي / Current:** الأساس كامل — اللوجو والأيقونة، الألوان، شاشة البداية، الهوم، مكتبة الألعاب بالتصنيفات،
والرومات الأونلاين بكود ٤ حروف. أول لعبة شغالة: **اسم حيوان نبات** (`stop`) أونلاين + جولة تدريب لوحدك.

## البنية / Structure

```
app/src/main/java/com/hero3mk/playzo/
  MainActivity.kt         نقطة البداية
  AppViewModel.kt         الحالة: الشاشة، الروم، الاسم، اللغة
  Models.kt               Room / Player / RoomStore (قراءة وكتابة Firebase)
  RoomStore.kt            كل كتابة على قاعدة البيانات + التشخيص
  Txt.kt                  كل نص في التطبيق، عربي وإنجليزي
  ui/
    Theme.kt              ألوان PLAYZO
    Brand.kt              المارك، الوردمارك، الأفاتار
    Splash.kt             شاشة البداية
    Home.kt               الهوم
    Library.kt            مكتبة الألعاب بالتصنيفات
    Lobby.kt              الروم قبل ما اللعبة تبدأ
    App.kt                التوجيه بين الشاشات
    StopScreen.kt         شاشة لعبة اسم حيوان نبات
    Solo.kt               جولة تدريب لوحدك
  games/
    GameSpec.kt           GameInfo / PlayzoGame / GameRegistry
    ludo/                 Ludo, the one game the app shows
    stop/StopGame.kt      built and hidden (see GAMES.md)
```

إضافة لعبة = مجلد + سطر واحد في `GameRegistry`. التفاصيل في [GAMES.md](GAMES.md).

لودو هي اللعبة الوحيدة الظاهرة في التطبيق. باقي الألعاب موجودة في الكود لكن مخفية من
`GameRegistry.hidden`، وترجع واحدة واحدة لما تتبني لنفس المستوى.

Ludo is the only game the app shows. Every other game is still in the repo but listed in
`GameRegistry.hidden`, and comes back one at a time as each is rebuilt to the same standard.

## البيانات / Backend

Firebase Realtime Database على الخطة المجانية (Spark): مفيش سيرفر بتاعنا، مفيش كارت على الحساب،
ومفيش طريقة التطبيق يعمل فاتورة. القواعد في `firebase-rules.json` والتجهيز في `FIREBASE.md`.

## البناء / Build

GitHub Actions بيبني ويوقّع الـ APK على كل push لـ `main`، والاختبارات بتشتغل قبل البناء.
أحدث نسخة من صفحة [Releases](https://github.com/hero3mk/Playzo/releases).

## الجاي / Next

لودو، وبعده ورق (أونو)، وكل لعبة تظهر في المكتبة لما تبقى جاهزة ومتجرّبة.

Built by [uv.rs](https://instagram.com/uv.rs).
