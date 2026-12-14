# إضافة لعبة جديدة / Adding a game

**الظاهر في التطبيق دلوقتي لعبة واحدة بس: لودو.** باقي الألعاب موجودة في الكود وفي الريبو،
بس مخفية من السجل ومن كل قائمة في التطبيق، وكل واحدة هترجع لما تتبني من الأول لنفس مستوى لودو.
الطريقة إنك تشيل الـ id من `GameRegistry.hidden`.

**One game is visible in the app today: Ludo.** The other games are built and kept in the repo,
but hidden from the registry and from every list the app shows. They come back one at a time,
each rebuilt to the same standard as Ludo, by taking the id out of `GameRegistry.hidden`.

كل لعبة في Playzo هي مجلد واحد + سطر واحد في السجل. مش محتاج تلمس الهوم ولا المكتبة ولا الروم:
المكتبة بتقرأ من `GameRegistry`، فأي لعبة تتسجل تظهر لوحدها في التصنيف بتاعها.

Every game is one folder plus one line in the registry. The home screen, the library and the
lobby all read from `GameRegistry`, so a registered game shows up by itself.

## الخطوات / Steps

### 1. اعمل المجلد / Create the folder

```
app/src/main/java/com/hero3mk/playzo/games/<id>/<Name>Game.kt
```

`<id>` هو اللي بيتخزن في قاعدة البيانات (`rooms/<code>/meta/game`)، فخليه حروف صغيرة من غير مسافات: `stop`, `ludo`, `uno`.

### 2. اكتب اللعبة / Write the game

```kotlin
package com.hero3mk.playzo.games.uno

import androidx.compose.runtime.Composable
import com.hero3mk.playzo.AppViewModel
import com.hero3mk.playzo.Room
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameCategory
import com.hero3mk.playzo.games.GameInfo
import com.hero3mk.playzo.games.PlayzoGame
import com.hero3mk.playzo.ui.Cyan

object UnoGame : PlayzoGame {

    override val info = GameInfo(
        id = "uno",
        nameAr = "أونو",
        nameEn = "Uno",
        descAr = "ورق، لون، ورقم. أول واحد يخلص كروته يكسب.",
        descEn = "Cards, colours, numbers. First to empty their hand wins.",
        category = GameCategory.Party,
        minPlayers = 2,
        maxPlayers = 4,
        accent = Cyan,
        ready = false          // خليها false لحد ما اللعبة تتجرب فعلاً
    )

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        // شاشة اللعبة كاملة. اقرأ حالة الروم من room واكتب عن طريق vm.
    }
}
```

`ready = false` معناها اللعبة موجودة في الكود بس مش بتظهر في المكتبة. مش بنشحن لعبة نصف جاهزة.

### 3. سجّلها / Register it

في `games/GameSpec.kt`، جوه `GameRegistry.games`:

```kotlin
val games: List<PlayzoGame> = listOf(
    StopGame,
    UnoGame        // ← السطر الوحيد المطلوب
)
```

### 4. الكلام / Text

أي كلمة بتظهر على الشاشة لازم تكون في `Txt.kt` بالعربي والإنجليزي مع بعض، ومافيش نص مكتوب جوه الشاشة.
لو اللعبة محتاجة تصنيف جديد، ضيفه في `GameCategory` وساعتها ضيف اسمه في `categoryName()` في `ui/Library.kt`.

### 5. البيانات / Data and rules

- الروم فيه: `meta` (host, game, phase, round, letter, endsAt)، `players/<uid>`، `answers`، `marks`.
- اللعبة اللي محتاجة تخزين زيادة (كروت، نرد، أدوار) تضيف عقدة جديدة **وتكتب قاعدة ليها** في `firebase-rules.json`.
- القاعدة الأساسية: كل لاعب يكتب على `players/<uid>` بتاعه بس، والـ host بس هو اللي يكتب على `meta` وعلى نتايج الجولة.
- ممنوع أي كتابة مفتوحة (`".write": true`). لو القاعدة مش موجودة، الكتابة بترجع 401.

### 6. الاختبار / Testing

لعبة مابتتحسبش خلصت غير لما تتلعب فعلاً:

1. اختبار الوحدة للمنطق في `app/src/test/java/...` (بيتشغل مع كل build، ولو وقع الـ build بيقف).
2. روم حقيقي على الجهاز: اعمل روم، ادخل من تاني جهاز/حساب، العب جولة كاملة، وشوف النتيجة اتسجلت.
3. لو اللعبة ليها مسار فردي، ضيفه في `SoloScreen` أو شاشة اللعبة نفسها واختبره من غير نت.

## اللي موجود دلوقتي / What exists today

| id | الاسم | التصنيف | لاعبين |
|----|-------|---------|--------|
| `stop` | اسم حيوان نبات | كلمات | 2-4 |

كل لعبة تانية في قايمة PLAYZO (لودو، أونو، درو، إلخ) بتتضاف بنفس الخطوات دي، واحدة واحدة، وكل واحدة بتتشحن لما تكون جاهزة ومتجرّبة.
