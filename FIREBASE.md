# تشغيل اللعب أونلاين (مرة واحدة بس)

التطبيق بيستخدم Firebase Realtime Database على الخطة المجانية. مفيش فلوس ومفيش كارت.
محتاجين ٤ قيم بس من حسابك في جوجل، وبعدها كل حاجة تلقائي.

## الخطوات (من تليفونك)

1. افتح `console.firebase.google.com` وسجّل دخول بحساب جوجل.
2. **Create a project** → الاسم `playzo` → Continue → اقفل Google Analytics → **Create project**.
3. من القائمة: **Build → Realtime Database → Create Database**
   - Location: `europe-west1` (أقرب واحد لمصر)
   - **Start in test mode**
4. تبويب **Rules**: امسح اللي موجود والصق محتوى `firebase-rules.json` من الريبو، وبعدها **Publish**.
5. ⚙️ **Project settings → Your apps → Add app → Android**
   - Android package name: `com.hero3mk.playzo`
   - Register app.
6. هتلاقي في الصفحة: **App ID** و **API key** و **Project ID**.
   وفي صفحة Realtime Database فوق: **Database URL** (زي `https://playzo-xxxx-default-rtdb.europe-west1.firebasedatabase.app`).
7. ابعت الأربعة دول.

مش أسرار: القيم دي بتتحط جوه كل نسخة من التطبيق، والأمان كله جاي من الـ Rules.

## بعد كده

القيم بتتحط في GitHub كـ Variables في الريبو (`FB_API_KEY`, `FB_APP_ID`, `FB_PROJECT_ID`, `FB_DB_URL`)
والـ build الجاي هيطلع نسخة اللعب فيها شغال.
