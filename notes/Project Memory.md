Last updated: 2026-12-02

# প্রজেক্ট মেমোরি: Goal Tracker (প্র্যাকটিস অ্যান্ড্রয়েড অ্যাপ #১)

## নতুন চ্যাটে কীভাবে চালিয়ে যাবে
এই repo খোলো, notes/ এর দুটো ফাইল আর `git log` পড়ো, তারপর বিল্ড প্ল্যানের পরের ধাপ থেকে চালিয়ে যাও। এখানে যা লেখা আছে তা ইউজারকে আবার জিজ্ঞেস করবে না।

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
