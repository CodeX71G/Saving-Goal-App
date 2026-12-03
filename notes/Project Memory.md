Last updated: 2026-12-03

# প্রজেক্ট মেমোরি: Goal Tracker (প্র্যাকটিস অ্যান্ড্রয়েড অ্যাপ #১)

## Start here (নতুন চ্যাট / নতুন অ্যাকাউন্ট / নতুন কম্পিউটারে)
ইউজার শুধু বলবেন: "repo কপি করে notes/ পড়ে কাজ চালিয়ে যাও"। তখন:
1. repo clone করো, `notes/` এর সব ফাইল পড়ো (Project Memory, Chat History, Design Decisions) আর `git log --oneline | head -40` দেখো।
2. পুরনো সহকর্মীর মতো চলো: ইউজারকে কিছু আবার জিজ্ঞেস করবে না, নিচের "ইউজারের কাজের নিয়ম" মানবে।
3. কাজ শুরুর আগে একটা ছোট লাইনে বলো কোথা থেকে চালাচ্ছ (শেষ commit + পরের ধাপ)।

**এখনকার অবস্থা (২০২৬-১২-০৩ রাত):** ১৮ ধাপের প্ল্যান শেষ (ধাপ ১৮ ফাইনাল রিভিউ বাকি)। এখন ইউজার ফোনে চালিয়ে পলিশ করাচ্ছেন, একটা "ফিক্স" থ্রেডে। শেষ commit: `bf0c584 Popup when reminders are turned off`। সব commit লোকাল, GitHub push ইউজার নিজের পিসি থেকে করবেন। ইউজার কম্পিউটার হারালে git-এর এই notes/ থেকেই চালাতে হবে।
**পরের ধাপ:** ইউজারের ফিডব্যাকের অপেক্ষা। নিচের "খোলা কাজ" থেকে নিজে কিছু শুরু করবে না, ইউজার বললে করবে।

## ইউজারের কাজের নিয়ম (কঠিন, ভাঙা যাবে না)
- ইউজার বাংলায় (কখনো Banglish) লেখেন। উত্তর সহজ বাংলায়। কিন্তু অ্যাপের সব UI লেখা ইংরেজিতে।
- আমি (AI) বিল্ড চালাতে পারি না। ইউজার Gradle Sync + ফোনে Run করেন, এরর পেস্ট করেন (প্রায়ই শুধু `file:///...NewGoalSheet.kt:404:41` লিংক পাঠান, ওই লাইন পড়ে ঠিক করো)। প্রতিটি বদলের পর বলবে ফোনে কী কী টেস্ট করতে হবে।
- **note-first-then-start:** ইউজার যখন বাগ/আইডিয়ার তালিকা দেন ("নোট করো"), শুধু নোট করো, কোড বদলাবে না। "start" বা স্পষ্ট আদেশ ("এখনই ঠিক করো") পেলে তবেই কাজ।
- ছোট, আলাদা commit (প্রতিটি বদল আলাদা), কারণ ইউজার প্রায়ই "আগেরটা ফেরত দাও" বলেন। ফেরানোর সময় `git show <commit>:<file> > <file>` ব্যবহার করো (এই ডিভাইসের মাউন্টে `git checkout`/`revert` ফাইল মুছতে না পেরে ব্যর্থ হয়)।
- Git workaround: সবসময় repo root থেকে `git add app && git commit`। প্রতি commit-এর পর `.git`-এর `*.lock` ফাইল (stale- দিয়ে শুরু নয় এমন) `stale-<নাম>.<random>` নামে mv করো (মুছতে পারবে না)। ফাইল মুছো না। push করো না। Commit মেসেজের শেষে Co-Authored-By লাইন।
- ডিজাইন: "AI-বানানো" লাগলে চলবে না। সরল কিন্তু সুন্দর। বেশি Bold নয়, বেশি রঙিন নয়, বেশি উপাদান নয়। সব স্ক্রিন একই পরিবারের (Add money শিট ইউজারের সবচেয়ে প্রিয় ডিজাইন)। ফন্ট সাইজ/ওজন অ্যাপের বাকি জায়গার সাথে মেলাবে। ফর্ম এক স্ক্রিনে আঁটবে, মূল বাটন (Create goal) নিচে স্থির।
- ইউজার ঘন ঘন "কোনটা ভালো?" জিজ্ঞেস করেন, সুপারিশসহ স্পষ্ট মত দাও। প্রোটোটাইপ চাইলে HTML Artifact (লাইট মোডে, ফোনের ফ্রেমে) বানিয়ে দেখাও।
- ইমোজি-রিঅ্যাকশন নিয়ে ইউজার একবার ভুল বুঝেছিলেন: 👀 আসে প্রজেক্ট চ্যাট থেকে, আমি দিই না।
- মডেল: ডিফল্ট Sonnet 5.5 Medium। effort বদলাবে শুধু ইউজার নিজের কথায় বললে। টোকেন সীমিত, অকারণে Opus নয়।

## অ্যাপ
- Goal Tracker: সঞ্চয়ের লক্ষ্যের অ্যাপ (টার্গেট অ্যামাউন্ট, শুরু-শেষ তারিখ বা N দিন; প্রতিটি লক্ষ্য একটি জার, যাতে সোনার কয়েন জমে)। জীবন/টাকার লক্ষ্য, টাস্ক নয়।
- Package: com.practice.goaltracker, Kotlin + Jetpack Compose (Material3), AGP 9.0.1, compileSdk/targetSdk 36, minSdk 24।
- SDK 36 এর সাথে মেলাতে লাইব্রেরি নামানো: coreKtx 1.17.0, lifecycle 2.9.4, activityCompose 1.11.0। AGP/compileSdk না বাড়ালে এগুলো বাড়াবে না।
- Repo: https://github.com/CodeX71G/Saving-Goal-App.git (branch main)। লোকাল পথ: D:\Claude\Claude Practice App\Goal App। পুশ ইউজার নিজের পিসি থেকে করেন।
- GitHub repo private কি না নিশ্চিত নয়; ইউজার GitHub Settings-এ দেখে নেবেন। Private না হলে notes/ গোপন তথ্য ছাড়া রাখবে।

## আর্কিটেকচার
- একটাই module, MVVM। Room + DataStore। Repository interface (GoalRepository), domain package, AppContainer (Hilt নেই)।
- টাকা Long cents হিসেবে। id হলো UUID string, প্রতি row-তে updatedAt ও soft `deleted` flag, যাতে পরে Google অ্যাকাউন্টে ব্যাকআপ যোগ করা যায়। Google sign-in/Drive ব্যাকআপ "পরে", কিন্তু আর্কিটেকচারে জায়গা রাখা আছে।

## প্যাকেজ নাম বদলানোর নিয়ম (কঠিন নিয়ম)
- প্যাকেজ নাম বদলাতে হবে IDE-র Refactor > Rename package দিয়ে, যাতে কোডের ভেতরের package/import সব নতুন নাম দেখায়। শুধু namespace বদলালে কোডে পুরনো নাম থেকে যায়।
- তারপর namespace আর applicationId একই নতুন নামে সেট করবে।
- অ্যাপের দৃশ্যমান নাম থাকে strings.xml-এ (app_name)।
- কোডে প্যাকেজ নাম hard-code করা স্ট্রিং রাখবে না। বিস্তারিত ধাপ README-তে আছে।

## ডিজাইন
- ফাইনাল ক্যানভাস: https://claude.ai/artifact/KouhWXSHV2xsajuGYF3RAo (কনসেপ্ট "savings jars"; Home = পরিষ্কার লিস্ট)।
- নেভ বার D: গাঢ় সবুজ, উঁচু সাদা + বৃত্ত বাটন; ট্যাব Goals | Insights | + | Calendar | Settings।
- ধাপ ১৪-তে Calendar ডিজাইন হয়েছে ও অনুমোদিত।

## কঠিন নিয়ম
- UI দেখে যেন কখনো AI-বানানো মনে না হয়: কোনো উপদেশ/ব্যাখ্যার বাক্য নয়, stat chip নয়, শুভেচ্ছা নয়, সাধারণ চার্ট নয়। নেটিভ অনুভূতি, হাতে বানানো, তবু ইউনিক ও প্রিমিয়াম, ফ্যাকাশে নয়।
- অ্যাপের সব লেখা ইংরেজিতে (অ্যাপ গ্লোবাল), কখনো বাংলায় নয়।
- হেডার ও বটম বার আসল system insets একবারই প্রয়োগ করবে; লিস্ট পুরো প্রস্থে চলবে এবং বারের নিচ দিয়ে স্ক্রল করবে।
- প্যাকেজ নাম এক জায়গা থেকে বদলানো যাবে।

## ইউজারের পছন্দ
- ইউজার বাংলায় লেখেন: চ্যাটের উত্তর সহজ বাংলায়। notes/ ফাইলও বাংলায় (নিজে পড়ে মেলাতে পারার জন্য)। কোড নাম, ফাইল নাম, কমান্ড, ভার্সন, লিংক যেমন আছে তেমন।
- টোকেন সীমিত: প্রতি ধাপে একটা থ্রেড; এরর ও ছোট বদল ওই ধাপের থ্রেডে; অকারণে Opus নয়।
- মডেল: ডিফল্ট Sonnet 5.5 Medium, কঠিন ধাপে (৭, ১২, ১৪, ১৮) Opus 5.5 High। প্রতিটি ধাপ কোন মডেল ও effort-এ চলছে ইউজারকে বলবে।
- ইউজার চ্যাটে "next" বললে পরের ধাপ শুরু; তারপর Gradle Sync + ফোনে Run।
- লক্ষ্য: AI দিয়ে ৫-৭টি পূর্ণ অ্যান্ড্রয়েড অ্যাপ বানানো শেখা, পরে organization Play Console-এ প্রকাশ।
- স্কিল "android-compose-app-rules" ইউজারের স্কিলে আছে। নতুন অ্যাপে ওই স্কিলে প্যাকেজ নাম বদলানোর নিয়ম (উপরে) যোগ করা বাকি।
- দরকার হলে pending কাজ, নোট বা .md ফাইল বানানো যাবে।

## বিল্ড প্ল্যান
- Claude Doc, ১৮ ধাপ: https://claude.ai/artifact/1m3FqJG5Zb6VKaGdjVgxAE
- git log অনুযায়ী সম্পন্ন ও কমিট: ধাপ ১-১৩ ও ১৫-১৭ (ধাপ ১৪ ছিল Calendar ডিজাইন, ধাপ ১৫-তে Calendar স্ক্রিন বানানো), সাথে ফিক্স: layout insets ও bottom bar, edge-to-edge লিস্ট, ইউজার-নির্বাচিত reminder সময়, প্যাকেজ রিনেম নোটসহ README। ধাপ ৭-এ দুটো ছোট ফিক্স ছিল।
- পরবর্তী: ধাপ ১৮, ফাইনাল রিভিউ (Opus 5.5 High)। ইউজার এখনো ফোনে ধাপ ৬-১৭ যাচাই করছেন।

## খোলা বিষয়
- পিসি থেকে GitHub-এ পুশ।
- অকমিটেড: .idea/gradle.xml ও .idea/misc.xml (IDE-র বদল, গুরুত্বহীন)।

## বাগ ফিক্স (২০২৬-১২-০৩)
- রিমাইন্ডার: WorkManager সরিয়ে AlarmManager exact alarm (ReminderReceiver), বুট/টাইম বদলে আবার সেট, নতুন high-importance চ্যানেল "reminders_high", Android 12+ এ exact alarm অনুমতির পেজ খোলে।
- Currency: শুধু symbol (MoneyFormat.symbol/currencyFormatter), BDT = ৳।
- New Goal: placeholder "Your Goal Name"/"Target Amount", ১২টা রং।
- Add Money: note সবসময় খোলা, coin sound (res/raw), coin সংখ্যা পরিমাণ অনুযায়ী, withdraw-এ coin বেরিয়ে যায়।
- Detail বাটন: Add সবুজ, Withdraw লাল (জারের রঙ মেশানো), Add Money সেভ বাটনও একই।

## বাগ ফিক্স ২ (২০২৬-১২-০৩)
- DB v2 (migration 1→2): goals-এ note ও sortOrder। নতুন গোল সবার উপরে, লং-প্রেস করে টেনে সাজানো যায়।
- New Goal: লেবেল "Goal Name"/"Goal Amount", ঐচ্ছিক Note ঘর।
- History: Add সবুজ, Withdraw লাল। বটম বারের + বৃত্তে গাঢ় সবুজ রিং।
- Currency তালিকা ৩৯টা প্রচলিত। Insights: compact অ্যামাউন্ট, রেঞ্জ 1/3/6/12/Custom, ৬ মাসের বেশি হলে পাশে স্ক্রল।
- জারের coin গোনা হয় পুরো coin হিসেবে (ছোট অ্যামাউন্টেও অন্তত ১টা বাড়ে)। Sound নিজে synthesize (CC0 সাইট এখান থেকে খোলে না): coin_drop, coin_ching, money_out।

## ২০২৬-১২-০৩ পর্যন্ত অ্যাপের বর্তমান অবস্থা (স্ক্রিন ধরে)
- **Home:** হেডারে শুধু অ্যাপের নাম + ডার্ক মোড বাটন (লোগো নেই, ঘণ্টা নেই)। Active/Completed (সবসময়) আর Archived (আর্কাইভ থাকলে) পিল ট্যাব। সারি: জার+কয়েন, নাম, "N days left", জমা/টার্গেট, পাতলা প্রগ্রেস বার (কালো টিক এখন জমার মাথায়, "আজকের দাগ" নয়), "৳X left" (মিউট রঙ)। লং-প্রেস করে যেকোনো জায়গায় টেনে সাজানো (হ্যান্ডেল নেই, স্ক্রল-সহ); না টেনে ছাড়লে Quick Add money। **ডানে সোয়াইপ = Delete, বামে সোয়াইপ = Archive/Unarchive**, দুটোতেই আগে "Are you sure" পপআপ; শেষে নিচে ২.৫ সেকেন্ডের Undo। খালি অবস্থা = জার + "No goals yet"।
- **Bottom bar:** Goals | Insights | + | Calendar | Settings (গাঢ় সবুজ, উঁচু সাদা + বৃত্ত)।
- **Details:** বাঁয়ে জার, ডানে লেজার (উপরে Saved + বড় সংখ্যা, নিচে Goal/Left/Time সারি, জারের উচ্চতা বরাবর)। Rates কার্ড (৩ ঘর) আছে। History: সারির নাম "Add money"/"Withdraw" (Deposit/Withdrawal নয়), তারিখ, নোট আলাদা লাইনে; সারি ট্যাপ = এডিট শিট (type ট্যাগ, বড় অ্যামাউন্ট, নোট, Save, ছোট Delete) — Delete-এ আগে পপআপ, পরে Undo। Add money বাটন সবুজ, Withdraw সলিড লাল। গোল Completed হলে "Goal reached" পিল। মেনুতে Pin/Archive/Delete (Delete ও Archive-এ পপআপ)।
- **Add money শিট:** রঙিন মোড সুইচ (Add money / Withdraw), অ্যামাউন্ট মোডের রঙে, পাতলা গোল বার, এক কার্ডে Date + Note, কীপ্যাড, আইকনসহ Save। "Daily share" সরানো।
- **New goal শিট (ফাইনাল, ইউজার বলেছেন "যেমন আছে তেমনই থাক", commit c4c4e34 + afae6e6):** হেডারে ব্যাক, জার প্রিভিউ, "New goal", "৳X a day"। আলাদা বক্সের ফর্ম: Goal Name (hint "e.g. Wedding fund"), Goal Amount (লিখলে "৳ 50,000" আকারে, সামনে সবসময় চিহ্ন, সবুজ রঙে), Start date, By date / In days সুইচ, End date অথবা Duration (সংখ্যা + "days", নিচে "Ends <তারিখ>"), Note (Optional), Colour (১২ বৃত্ত), Create goal বাটন নিচে স্থির। ফর্ম আলাদা স্ক্রল হয়।
- **পপআপ কার্ড (components/ConfirmDeleteDialog.kt):** ConfirmGoalDialog (Delete / DeleteEntry / Archive / Unarchive; ছোট সাইজ commit a4c1f1d, ইউজার ছোটটা বেছেছেন; খুললে জোরে শেক ~০.৮ সেকেন্ড + হ্যাপটিক; বাটন "Keep" + অ্যাকশন) আর NoticeDialog (সফলতা/ব্যর্থতা, "Got it"): App lock চালু, Reminders চালু/বন্ধ, Backup, Restore, Currency বদল।
- **Settings:** থিম, রিমাইন্ডার (AlarmManager exact, সময় ইউজার বাছেন, টেস্ট নোটিফিকেশন), Currency (৩৯টা, শুধু চিহ্ন), Backup/Restore (JSON), App lock (নিজস্ব লক স্ক্রিন + বায়োমেট্রিক/কিগার্ড)।
- **ফন্ট:** Inter (res/font: regular/medium/semibold/bold, Latin সাবসেট)। ৳ চিহ্ন Inter-এ নেই, সিস্টেম ফন্ট থেকে আসে।
- **পারফরম্যান্স:** `smooth` build type (release-like, debug-signed), Activity-scope tab ViewModel আগে থেকে তৈরি, শেয়ার্ড কয়েন বিটম্যাপ ক্যাশ, NavHost ফেড, লক স্ক্রিন ওভারলে ফেড। ইউজার বলেছেন "স্মুথ মনে হচ্ছে"।
- **ডার্ক মোড:** "richer dark look" রাখা হয়েছে (Night 0xFF0C100E, CardDark 0xFF222925...)। আইকন/সুইচ/লোগোর রঙ ডার্কেও লাইটের মতো।
- অন্যান্য: Home widget, Pin, Insights (Custom From-To), Calendar।

## খোলা কাজ (ইউজার না বললে শুরু নয়)
- AI-vibe তালিকা: #5 রঙের নাম, #10 কাস্টম আইকন, #11 Insights চার্ট বদলানো (বিকল্প: মাসভিত্তিক জার সারি বা সংখ্যার তালিকা)।
- Reminder নোটিফিকেশনের "Deposit" শব্দ ঠিক করা।
- App lock বন্ধ করলে পপআপ (ইউজার শুধু চালুর কথা বলেছেন)।
- Google অ্যাকাউন্টে ব্যাকআপ (বড় আলাদা কাজ)।
- ধাপ ১৮ ফাইনাল রিভিউ (Opus 5.5 High, ইউজার বললে)।
- পিসি থেকে GitHub push (ইউজার করবেন)।
