# SerGram — دليل الخطوات اليدوية

آخر تحديث: 2026-12-20 · الحزمة النهائية بعد إصلاح كامل سلسلة الباتشات وتغيير معرّف الحزمة إلى `com.sersegmd.sergram`.

هذا الملف يشرح: ما الذي **نُفِّذ بالفعل** داخل الملفات (لا تحتاج تعيد أي شيء منه)، وما الذي تبقى **تعمله يدوياً** بالترتيب: فحص المتطلبات ← التجهيز ← Firebase ← البناء ← الرفع إلى GitHub بالـ force.

---

## 1) ما الذي نُفِّذ بالفعل (منجَز — لا تعدّله)

### 1.1 سبب فشل `branding.patch` سابقاً وكيف أُصلح

نظام البناء (`cargo sergram`) يطبّق الباتشات بالترتيب عبر `git apply --cached`، وهذه الأداة صارمة: **أسطر السياق (context) داخل كل hunk يجب أن تطابق محتوى الملف الحقيقي حرفياً**، وإلا يُرفض الباتش كاملاً. كان `branding.patch` يحتوي سياقاتٍ من شجرة قديمة (جيل inugram) لا تطابق شجرة الـ commit المثبّت `4a0740dc` + الباتشات التي قبله:

| الموقع | ما كان يتوقعه الباتش | الواقع | الإصلاح المنفَّذ |
|---|---|---|---|
| `TMessagesProj_App/build.gradle:33` | سياق `applicationId = "desu.inugram"` | السطر يُضاف أصلاً في `inu-build-support.patch` قبله | حُذف الهانك الزائد من `branding.patch`، و`inu-build-support.patch` يضع المعرّف النهائي مباشرة `com.sersegmd.sergram` |
| `values-nl/strings.xml:1` | سياق `AppNameBeta = SerGram Beta` | الملف الحقيقي فيه `Telegram-bèta` | أُعيد بناء الهانك بسياق صحيح + زوج `-/+` يغيّر الاسم إلى `SerGram Beta` |
| `BuildVars.java:28` | بيانات API قديمة (`24432768`) | — | الباتش يكتب الآن بياناتك: `APP_ID = 32842137` و `APP_HASH = "83038f4ae8f7d7bfe6ce73b7cfe02ad4"` |
| توافق عام | مراجع `com.sergram.messenger` / `desu.inugram` متفرقة | إعادة تسمية ناقصة | اكتملت إعادة التسمية (40 موقعاً في 3 باتشات + regex أداة البناء) وتم توحيد `SERGRAM_BUILD_TYPE` مع ما يضبطه CI |

### 1.2 التحقق الشامل المنفَّذ

- أُعيد بناء **كامل السلسلة (771 باتش)** هنا بالترتيب نفسه الذي يستخدمه `cargo sergram`، على نسخة Telegram الرسمية بت Commit المثبّت `4a0740dc2a41e53bbb563eee9dafdcf3999bb8d7` — **النتيجة: كل الباتشات تُطبَّق بنجاح من أولها لآخرها**.
- تم التحقق من الشجرة الناتجة: `applicationId = com.sersegmd.sergram`، نوع حساب AccountManager = `com.sersegmd.sergram`، أسماء التطبيق `SerGram` بكل اللغات (شملت الهولندية)، **وصفر مراجع قديمة** (`com.sergram.messenger` / `desu.inugram` / `ua.entaytion.entinygram` / معرّفات API القديمة).

### 1.3 قرارات نهائية منفَّذة داخل الباتشات

- بيانات API مثبتة مباشرة داخل الكود كما طلبت: `BuildVars.java` ← `APP_ID = 32842137`، `APP_HASH = "83038f4ae8f7d7bfe6ce73b7cfe02ad4"`.
- مفاتيح خرائط Google الأجنبية (مفتاح طرف ثالث) أُفرغت من كل الـ manifests ← خرائط OSM (osmdroid) هي المستخدمة فعلياً.
- الـ CLI اسمه الآن `cargo sergram` (وليس `cargo entiny` القديم).

---

## 2) فحص المتطلبات (أول خطوة تعملها)

من داخل مجلد المستودع بعد فك الضغط، في PowerShell:

```powershell
powershell -ExecutionPolicy Bypass -File .\check-requirements.ps1
# أو مع تحديد المسار صراحة:
powershell -ExecutionPolicy Bypass -File .\check-requirements.ps1 -Root "C:\Houssam\SerGram"
```

السكربت **فحص فقط — لا يعدّل أي ملف**، ويعرض كل بند بحالة `[OK] / [WARN] / [FAIL]` مع أمر الإصلاح. المقصود بكل قسم:

| القسم | ماذا يفحص |
|---|---|
| 1) repository structure | اكتمال ملفات المشروع + أن `branding.patch` يحمل بيانات API والمعرّف الجديد + عدم بقاء أي مرجع قديم |
| 2) core tools | git (+ `core.longpaths`)، Rust 1.99.1 + هدفَي أندرويد، `cargo sergram` |
| 3) JDK | جافا 21 و `JAVA_HOME` |
| 4) Android SDK | platform 36، build-tools 36.0.0، NDK 27.2.12479018، CMake 3.31.6 |
| 5) system capabilities | صلاحية إنشاء symlinks، مساحة القرص (≥20GB)، وصول لـ github.com |
| 6) optional files | `google-services.json` وتوافق حزمته مع `com.sersegmd.sergram` |

**عالج بنود `[FAIL]` كلها قبل المتابعة.** بنود `[WARN]` يمكنك المتابعة معها لكن راجعها.

---

## 3) تثبيت المتطلبات (ما نقص من الفحص)

1. **Git** → https://git-scm.com/download/win ثم:
   ```powershell
   git config --global core.longpaths true
   ```
2. **Rust (pinned 1.99.1)** → https://rustup.rs ثم:
   ```powershell
   rustup install 1.99.1
   rustup target add aarch64-linux-android armv7-linux-androideabi --toolchain 1.99.1
   ```
3. **أداة المشروع**: أمر `cargo sergram` متاح مباشرة من جذر المستودع بفضل الملف `.cargo\config.toml` المرفق (alias جاهز) — لا تحتاج تثبيتاً إضافياً. وإن أردت تثبيته كأمر عام (اختياري):
   ```powershell
   cargo install --path tools/sergram
   ```
4. **JDK 21** → https://adoptium.net ثم:
   ```powershell
   setx JAVA_HOME "C:\Program Files\Eclipse Adoptium\jdk-21"
   ```
5. **Android SDK** (أسهل طريقة: Android Studio → SDK Manager، أو `sdkmanager`):
   - SDK Platform: **Android 36**
   - Build-Tools: **36.0.0**
   - NDK: **27.2.12479018**
   - CMake: **3.31.6**
   ```powershell
   setx ANDROID_HOME "C:\Android\Sdk"
   ```
6. **Windows Developer Mode** (Settings ← Privacy & security ← For developers) — لأن `setup` ينشئ روابط رمزية (symlinks) لربط كود الشوكة بشجرة تيليجرام.

---

## 4) تجهيز المستودع محلياً وبناء الشجرة

```powershell
# 1) استبدل المجلد القديم بالكامل بمحتوى SerGram.zip الجديد
Remove-Item -Recurse -Force C:\Houssam\SerGram      # إن وجد
# فك SerGram.zip إلى  C:\Houssam\SerGram

cd C:\Houssam\SerGram

# 2) فحص المتطلبات (قسم 2 أعلاه)
powershell -ExecutionPolicy Bypass -File .\check-requirements.ps1

# 3) بناء شجرة العمل من الـ commit المثبّت + تطبيق الـ 771 باتش + ربط كود الشوكة
cargo sergram setup
```

ملاحظات مهمة على هذه الخطوة:

- إذا ظهرت رسالة `Local stack differs from patches.toml` (لأن لديك شجرة قديمة من محاولات سابقة) نفّذ:
  ```powershell
  cargo sergram setup --force
  ```
- أول تشغيل ينزّل Telegram-Android بت الـ commit المثبّت (لاحظ: تنزيل بمئات الميغابايت).
- **أي تعديل يدوي داخل `worktree\` يضيع مع كل `setup`** — المكان الدائم لأي تعديل هو ملفات `patches\` + `patches.toml`.
- باتشات `patches-native\` (submodules مثل lsplant وwallet) تُطبَّق تلقائياً خلال `setup` على الـ submodules التي ينزّلها.

---

## 5) google-services.json (Firebase) — إلزامي للبناء

بلوجن `google-services` مفعّل في Gradle، وبدون الملف **يفشل البناء**، وبدونه لا تعمل إشعارات FCM:

1. افتح https://console.firebase.google.com ← أضف مشروعاً (أو استعمل موجوداً).
2. أضف تطبيق Android باسم الحزمة: **`com.sersegmd.sergram`** (الاسم الجديد — وليس `com.sergram.messenger` القديم).
3. أضف بصمة SHA-1 الخاص بمفتاح التوقيع (مطلوب لتسجيل الدخول بجوجل والـ FCM):
   ```powershell
   keytool -list -v -keystore C:\Houssam\sergram.jks -alias sergram
   ```
4. حمّل `google-services.json` وضعه في **أحد** الموضعين:
   - `src\google-services.json` ← (الأفضل) يقوم `setup` بربطه تلقائياً داخل الشجرة في كل مرة.
   - أو `worktree\TMessagesProj_App\google-services.json` (يبقى لأنه ملف غير متتبَّع، لكن يجب إعادته لو أعادت `setup` بناء الشجرة من الصفر).

---

## 6) مفتاح التوقيع (Keystore)

```powershell
# إنشاء مفتاح جديد (مرة واحدة فقط — احتفظ به جيداً، فقدانه = لا تحديثات فوق نفس التطبيق):
keytool -genkeypair -v -keystore C:\Houssam\sergram.jks -alias sergram -keyalg RSA -keysize 2048 -validity 10000
```

التوقيع في Gradle يقرأ متغيرات البيئة (انظر `TMessagesProj_App/build.gradle` بعد الـ setup):

```powershell
$env:RELEASE_KEYSTORE_PATH    = "C:\Houssam\sergram.jks"
$env:RELEASE_STORE_PASSWORD   = "كلمة سر المخزن"
$env:RELEASE_KEY_ALIAS        = "sergram"
$env:RELEASE_KEY_PASSWORD     = "كلمة سر المفتاح"
```

بدونها سيُستخدم المسار الافتراضي `TMessagesProj\config\release.keystore` (غير موجود لديك عادةً → خطأ توقيع عند بناء release فقط).

---

## 7) البناء المحلي وتجربة التطبيق

```powershell
cd C:\Houssam\SerGram

# الطريقة المعتمدة (تحضّر bridge وتحقق من APK تلقائياً) — تعمل عبر Git Bash:
bash scripts/build-apk.sh

# أو مباشرة (افتراضياً arm64؛ أضف --beta لنسخة بيتا أو --abi armeabi-v7a لمعالجات 32bit):
cargo sergram build-apk
```

- الناتج يظهر في مجلد `out\` باسم يبدأ بـ `sergram-…-arm64-….apk`.
- **لا تشغّل `gradlew` مباشرة داخل `worktree\`** — سير العمل المعتمد هو `cargo sergram build-apk` (لأنه يحضّر bridge/Rust قبل Gradle).
- أول بناء يطول (ترجمة native لكل التبعيات) — طبيعي أن يستغرق ساعات.
- إن أردت نسخة بدون نظام الإضافات (pluginless): `cargo sergram setup --pluginless` ثم `cargo sergram build-apk` من شجرة `worktree-pluginless`.

---

## 8) الرفع إلى GitHub باستخدام force (استبدال محتوى https://github.com/sersegmd/SerGram بالكامل)

الضغط الجديد **يحذف كل المحتوى القديم في المستودع ويضع ملفات هذه الحزمة مكانه** (استبدال كامل للتاريخ أيضاً).

### الطريقة A — سكربت المشروع (يحتاج GitHub CLI)

```powershell
# ثبّت gh إن لم يكن موجوداً: https://cli.github.com
gh auth login          # أو: $env:GH_TOKEN="ghp_xxx"
cd C:\Houssam\SerGram
bash scripts/upload-github.sh            # أصبح يستخدم push --force الآن
PRIVATE=1 bash scripts/upload-github.sh  # PRIVATE=1 يجعل المستودع خاصاً (Private)
```

### الطريقة B — أوامر git يدوية (بدون أدوات إضافية)

```powershell
cd C:\Houssam\SerGram
git init -b main
git add -A
git commit -m "SerGram: final rebrand (com.sersegmd.sergram) + fixed patch stack"
git remote add origin https://github.com/sersegmd/SerGram.git
git push --force -u origin main
```

> `--force` هي التي تحذف الملفات/التاريخ القديم على GitHub وتستبدله بالمحتوى الجديد. بعد الرفع، المستودع = هذا الـ zip حرفياً (مع محرك الإضافات المضمّن داخل `engine\` — لا حاجة لمستودع منفصل).

---

## 9) أسرار GitHub (Secrets) — للبناء الآلي فقط

بعد الرفع: GitHub ← المستودع ← **Settings ← Secrets and variables ← Actions**. البناء المحلي لا يحتاجها.

| السر / المتغير | واجب؟ | ما فائدته |
|---|---|---|
| `GOOGLE_SERVICES_JSON` | **إلزامي للـ CI** | محتوى `google-services.json` (انسخ الملف كنص) — CI يكتبه داخل الشجرة قبل البناء |
| `KEYSTORE_BASE64` | إلزامي للـ release | الـ keystore مشفراً base64: `certutil -encode sergram.jks sergram.b64` ثم انسخ المحتوى |
| `KEYSTORE_PASSWORD` / `KEY_PASSWORD` | إلزامي للـ release | كلمات سر المخزن/المفتاح |
| `TELEGRAM_API_ID` / `TELEGRAM_API_HASH` / `TELEGRAM_BOT_TOKEN` | اختياري | لنشر الإصدارات تلقائياً في قناة @SeerGram عبر MTProto (لا علاقة لها بـ `APP_ID` داخل التطبيق) |
| `TELEGRAM_CHANNEL` = `@SeerGram` (Variables) | اختياري | قناة النشر |
| `ENGINE_SIGNING_KEY` | اختياري | توقيع حزم محرك الإضافات (engines workflow) |
| `ENGINE_MIRROR_BOT_TOKEN` | اختياري | نشر حزم المحرك في القناة |
| `MTPROTO_SESSION` / `GH_VARS_TOKEN` / `CHANGELOG_TOKEN` / `INU_VARS_TOKEN` | اختياري | تدفق النشر/تحديث عدادات الإصدارات |
| `SERGRAM_DAY_STATE` / `SERGRAM_TRACK_STATE` (Variables) | اختياري | تثبيت عدّاد الإصدارات (يُنشأ تلقائياً بدونهما) |

تشغيل أول بناء آلي: **Actions ← Build APK ← Run workflow ← mode: release**. ستجد الـ APK في Releases وفي artifacts.

---

## 10) ملاحظات أخيرة مهمة

1. **تثبيت جديد**: بسبب تغيير `applicationId` إلى `com.sersegmd.sergram`، التطبيق سيُثبَّت كتطبيق جديد بجانب (أو بدل) أي نسخة قديمة — لا يوجد ترقية مباشرة فوق entinyGram/النسخ السابقة، وهذا طبيعي في إعادة الهوية.
2. **بيانات API داخل الكود**: لأنك طلبت دمج `api_id/api_hash` مباشرة في `BuildVars.java`، فهي الآن فعلياً جزء من المستودع. أبقِ المستودع **خاصاً (Private)** حتى لا يطلع عليها أحد؛ الاستعمال المسيء من طرف ثالث قد يؤدي لحظر الـ api_id من تيليجرام.
3. **لا تعدّل `worktree\` يدوياً** — كل تعديل يضيع عند أول `setup`. التعديل الدائم في `patches\` ثم `cargo sergram rebase/export` وفق دليل المساهمة في `docs\README.md`.
4. مساحة الكود الداخلية للشوكة أصبحت `com.sersegmd.sergram.*` بالكامل (الكلاسات التقنية مثل `InuConfig`/`InuHooks` بقيت بأسمائها لأنها مربوطة بمفاتيح إعدادات مستخدمي التطبيق).
5. عند أي مشكلة في أول `setup`: شغّل `check-requirements.ps1` ثم أرسل لنفسك سجل الخطأ — أخطاء الباتشات تعني عادةً ملفات قديمة متبقية؛ الحل: إعادة فك الـ zip من جديد.
